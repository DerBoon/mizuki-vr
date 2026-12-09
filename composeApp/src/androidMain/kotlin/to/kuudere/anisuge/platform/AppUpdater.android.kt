package com.r3ap3redit.anisurgex.platform

import androidx.core.net.toUri
import com.r3ap3redit.anisurgex.data.services.validateUpdateVersion
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

actual fun createAppUpdater(): AppUpdater = AndroidAppUpdater()

internal class AndroidAppUpdater : AppUpdater {
    private val context get() = androidAppContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val progress = MutableStateFlow(AppUpdateProgress())
    override val state = progress.asStateFlow()
    private val updateRoot = File(context.cacheDir, "app-updates")
    private val directory = File(updateRoot, "$AppBuildNumber/${UUID.randomUUID()}")
    private val apk = File(directory, "update.apk")
    private var job: Job? = null
    private var cleanupJob: Job? = null
    private var call: okhttp3.Call? = null
    private var active = false
    private var awaitingPermission = false
    private var disposed = false
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(45, TimeUnit.SECONDS)
        .followSslRedirects(false).build()

    init {
        // A successful upgrade changes the build directory; remove the old APK on next launch.
        scope.launch(Dispatchers.IO) {
            updateRoot.listFiles()?.filter { it.name != AppBuildNumber.toString() }?.forEach { it.deleteRecursively() }
            directory.parentFile?.listFiles()?.filter { it != directory }?.forEach { it.deleteRecursively() }
        }
    }

    override fun download(artifact: UpdateArtifact) {
        if (disposed || !active || job?.isActive == true) return
        if (apk.exists() && progress.value.phase in setOf(UpdatePhase.Ready, UpdatePhase.PermissionRequired, UpdatePhase.InstallerOpened)) {
            install()
            return
        }
        progress.value = AppUpdateProgress(UpdatePhase.Downloading, total = artifact.size?.takeIf { it > 0 })
        job = scope.launch {
            val partial = File(directory, "update.part")
            try {
                cleanupJob?.join()
                withContext(Dispatchers.IO) {
                    require(artifact.url.startsWith("https://")) { "The update download must use HTTPS." }
                    check(directory.isDirectory || directory.mkdirs()) { "Cannot create update storage. Free some storage and try again." }
                    artifact.size?.takeIf { it > 0 }?.let {
                        val storage = context.getSystemService(android.os.storage.StorageManager::class.java)
                        val available = if (storage != null) {
                            runCatching { storage.getAllocatableBytes(storage.getUuidForPath(directory)) }
                                .getOrElse { directory.usableSpace }
                        } else directory.usableSpace
                        check(available > it + 10L * 1024 * 1024) { "Not enough storage for this update. Free some space and try again." }
                    }
                    val request = client.newCall(Request.Builder().url(artifact.url).build())
                    call = request
                    // Cancel blocked socket reads immediately, including when leaving the screen.
                    val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
                        try { awaitCancellation() } finally { request.cancel() }
                    }
                    try {
                        request.execute().use { response ->
                            check(response.isSuccessful) { "Update server returned ${response.code}. Try again later." }
                            val body = response.body
                            val total = body.contentLength().takeIf { it > 0 } ?: artifact.size?.takeIf { it > 0 }
                            val digest = MessageDigest.getInstance("SHA-256")
                            var count = 0L
                            var lastReported = 0L
                            body.byteStream().use { input ->
                                partial.outputStream().buffered().use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    while (true) {
                                        ensureActive()
                                        val n = input.read(buffer)
                                        if (n < 0) break
                                        output.write(buffer, 0, n)
                                        digest.update(buffer, 0, n)
                                        count += n
                                        val now = android.os.SystemClock.elapsedRealtime()
                                        if (now - lastReported >= 100) {
                                            progress.value = AppUpdateProgress(UpdatePhase.Downloading, count, total)
                                            lastReported = now
                                        }
                                    }
                                }
                            }
                            ensureActive()
                            progress.value = AppUpdateProgress(UpdatePhase.Verifying, count, total)
                            check(count > 0 && (total == null || count == total)) { "The update download is incomplete. Try downloading again." }
                            artifact.size?.takeIf { it > 0 }?.let { check(count == it) { "The update size does not match. Try downloading again." } }
                            artifact.sha256?.takeIf { it.isNotBlank() }?.let { expected ->
                                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                                check(actual.equals(expected.trim(), ignoreCase = true)) { "Update checksum verification failed. Try downloading again." }
                            }
                            validateApk(partial, artifact.version)
                            ensureActive()
                            check(partial.renameTo(apk)) { "Cannot save the update. Free some storage and try again." }
                            progress.value = AppUpdateProgress(UpdatePhase.Ready, count, total)
                        }
                    } finally {
                        watcher.cancel()
                        call = null
                    }
                }
                if (active) install()
            } catch (e: CancellationException) {
                progress.value = AppUpdateProgress()
                throw e
            } catch (e: Exception) {
                // A socket cancellation can surface as IOException; retain cancellation semantics.
                ensureActive()
                apk.delete()
                progress.value = AppUpdateProgress(UpdatePhase.Error, error = when (e) {
                    is java.net.UnknownHostException -> "No internet connection. Reconnect and try again."
                    is java.net.SocketTimeoutException -> "The download timed out. Try again."
                    is java.io.IOException -> "Could not download or save the update. Check your connection and available storage, then try again."
                    else -> e.message ?: "Could not prepare the update. Try again."
                })
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { partial.delete() }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun validateApk(file: File, expectedVersion: String) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val incoming = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: error("The download is not a valid APK. Try again or contact support.")
        check(incoming.packageName == context.packageName) { "This update is for a different app. Contact support." }
        val installed = pm.getPackageInfo(context.packageName, flags)
        validateUpdateVersion(incoming.versionName.orEmpty(), installed.versionName.orEmpty(), expectedVersion)
        if (Build.VERSION.SDK_INT >= 28) {
            val signed = incoming.signingInfo ?: error("The update is unsigned.")
            val current = installed.signingInfo ?: error("Cannot verify the installed app signature.")
            val trusted = current.apkContentsSigners.map { it.toByteArray().toList() }.toSet()
            val compatible = if (signed.hasMultipleSigners() || current.hasMultipleSigners()) {
                signed.apkContentsSigners.map { it.toByteArray().toList() }.toSet() == trusted
            } else {
                // Accept certificate rotation only when the APK proves the installed signer is in its lineage.
                signed.signingCertificateHistory.any { it.toByteArray().toList() in trusted }
            }
            check(compatible) { "This APK has a different signing certificate. Contact support for a compatible update." }
        } else {
            check(incoming.signatures?.toSet() == installed.signatures?.toSet() && !incoming.signatures.isNullOrEmpty()) {
                "This APK has a different signing certificate. Contact support for a compatible update."
            }
        }
    }

    override fun install() {
        if (disposed || !active) return
        if (!apk.isFile) {
            progress.value = AppUpdateProgress(UpdatePhase.Error, error = "The downloaded update is no longer available. Download it again.")
            return
        }
        try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                progress.value = progress.value.copy(phase = UpdatePhase.PermissionRequired, error = null)
                // First show an explanation; the next explicit tap opens Settings.
                if (!awaitingPermission) {
                    awaitingPermission = true
                    return
                }
                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, ("package:${context.packageName}").toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            }
            awaitingPermission = false
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            progress.value = progress.value.copy(phase = UpdatePhase.InstallerOpened, error = null)
        } catch (e: Exception) {
            progress.value = progress.value.copy(phase = UpdatePhase.Ready, error = "Could not open the installer. Check that a package installer is enabled, then try again.")
        }
    }

    fun resume() {
        active = true
        if (progress.value.phase == UpdatePhase.PermissionRequired && context.packageManager.canRequestPackageInstalls()) install()
        else if (progress.value.phase == UpdatePhase.InstallerOpened) progress.value = progress.value.copy(phase = UpdatePhase.Ready)
    }
    fun stop(changingConfiguration: Boolean) {
        if (changingConfiguration) return
        active = false
        if (progress.value.busy) cancel()
    }
    override fun cancel() {
        call?.cancel()
        job?.cancel()
        if (progress.value.busy) progress.value = AppUpdateProgress()
    }
    /** Clear route-owned files, but keep this controller reusable for the next visit. */
    fun leave() {
        active = false
        cancel()
        val pending = job
        progress.value = AppUpdateProgress()
        cleanupJob = scope.launch { pending?.join(); withContext(Dispatchers.IO) { directory.deleteRecursively() } }
        awaitingPermission = false
    }
    override fun dispose() {
        disposed = true
        call?.cancel()
        job?.cancel()
        val pending = job
        CoroutineScope(Dispatchers.IO).launch { pending?.join(); directory.deleteRecursively() }
        scope.cancel()
    }
}

@Composable
actual fun BindAppUpdater(updater: AppUpdater) {
    val owner = LocalLifecycleOwner.current
    val activity = LocalContext.current.findActivity()
    DisposableEffect(owner, updater) {
        val android = updater as AndroidAppUpdater
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> android.resume()
                Lifecycle.Event.ON_STOP -> android.stop(activity?.isChangingConfigurations == true)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) android.resume()
        onDispose {
            owner.lifecycle.removeObserver(observer)
            if (activity?.isChangingConfigurations != true) android.leave()
        }
    }
}
