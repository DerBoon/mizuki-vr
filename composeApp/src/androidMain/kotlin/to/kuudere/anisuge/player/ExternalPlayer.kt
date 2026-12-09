package com.r3ap3redit.anisurgex.player

import androidx.core.net.toUri
import android.content.ClipData
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.r3ap3redit.anisurgex.platform.androidAppContext
import java.io.File

actual object ExternalPlayer {
    private val knownApps = listOf(
        "VLC" to "org.videolan.vlc",
        "MX Player" to "com.mxtech.videoplayer.ad",
        "MX Player Pro" to "com.mxtech.videoplayer.pro",
        "mpv" to "is.xyz.mpv",
        "mpvKt" to "live.mehiz.mpvkt",
        "Just Player" to "com.brouken.player",
        "Next Player" to "dev.anilbeesetti.nextplayer",
    )

    actual fun supportedApps(): List<ExternalPlayerApp> {
        val pm = androidAppContext.packageManager
        return knownApps.map { (name, pkg) ->
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
            ExternalPlayerApp(name = name, id = pkg, installed = installed)
        }
    }

    actual fun playbackEnded() {
        com.r3ap3redit.anisurgex.services.ExternalPlaybackService.stop(androidAppContext)
    }

    actual fun open(request: ExternalPlayRequest): Boolean {
        val preferred = request.preferredAppId?.trim().orEmpty()
        if (!request.allowFallback && preferred.isBlank()) return false
        val context = androidAppContext
        val uri = uriFor(request) ?: return false
        val subtitles = request.subtitlePaths.mapNotNull { (path, label) ->
            uriFromPath(path)?.let { it to label }
        }
        val contentUris = (listOf(uri) + subtitles.map { it.first })
            .filter { it.scheme == "content" }
            .distinct()
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, request.mimeType.ifBlank { "video/*" })
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("title", request.title)
            putExtra("position", request.startPositionMs.toInt())
            putExtra("return_result", true)
            putExtra("secure_uri", true)
            if (contentUris.isNotEmpty()) {
                // URI grant propagation does not inspect player-specific subtitle extras.
                clipData = ClipData.newRawUri(request.title, contentUris.first()).apply {
                    contentUris.drop(1).forEach { addItem(ClipData.Item(it)) }
                }
            }
            val subUris = subtitles.map { it.first }.toTypedArray()
            val subNames = subtitles.map { it.second }.toTypedArray()
            if (subUris.isNotEmpty()) {
                putExtra("subs", subUris)
                putExtra("subs.name", subNames)
                putExtra("subs.enable", arrayOf(subUris.first()))
                putExtra("subtitles_location", subUris.first().toString())
            }
            request.headers?.takeIf { it.isNotEmpty() }?.let { headers ->
                val flat = headers.flatMap { listOf(it.key, it.value) }.toTypedArray()
                putExtra("headers", flat)
                putExtra("http-header-fields", headers.entries.joinToString("\r\n") { "${it.key}: ${it.value}" })
            }
        }
        // Streams through our local proxy need Mizuki to stay alive in the background.
        val keepAlive = !request.isLocalFile && uri.host == "127.0.0.1"
        val launched = try {
            if (preferred.isNotBlank()) {
                applyPreferredPackage(intent, preferred)
                contentUris.forEach { contentUri ->
                    runCatching {
                        context.grantUriPermission(preferred, contentUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                context.startActivity(intent)
            } else {
                context.startActivity(chooser(intent))
            }
            true
        } catch (e: Exception) {
            println("[ExternalPlayer] start failed pkg=${preferred.ifBlank { "chooser" }}: ${e.message}")
            if (request.allowFallback && preferred.isNotBlank()) {
                try {
                    intent.component = null
                    intent.setPackage(null)
                    context.startActivity(chooser(intent))
                    true
                } catch (e2: Exception) {
                    println("[ExternalPlayer] chooser fallback failed: ${e2.message}")
                    false
                }
            } else {
                false
            }
        }
        if (launched && keepAlive) {
            com.r3ap3redit.anisurgex.services.ExternalPlaybackService.start(context, request.title)
        }
        return launched
    }

    /** Started from the application context, so the chooser itself needs NEW_TASK. */
    private fun chooser(intent: Intent): Intent =
        Intent.createChooser(intent, "Play with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun applyPreferredPackage(intent: Intent, pkg: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && pkg.contains("vlc")) {
            intent.setPackage(pkg)
            return
        }
        val component = when (pkg) {
            "is.xyz.mpv" -> ComponentName(pkg, "$pkg.MPVActivity")
            "com.mxtech.videoplayer.ad", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer" ->
                ComponentName(pkg, "$pkg.ActivityScreen")
            "org.videolan.vlc" -> ComponentName(pkg, "$pkg.gui.video.VideoPlayerActivity")
            "live.mehiz.mpvkt", "live.mehiz.mpvkt.preview" ->
                ComponentName(pkg, "live.mehiz.mpvkt.ui.player.PlayerActivity")
            "com.brouken.player" -> ComponentName(pkg, "$pkg.PlayerActivity")
            "dev.anilbeesetti.nextplayer" -> ComponentName(pkg, "$pkg.feature.player.PlayerActivity")
            else -> null
        }
        if (component != null) intent.component = component else intent.setPackage(pkg)
    }

    private fun uriFor(request: ExternalPlayRequest): Uri? {
        if (!request.isLocalFile) return (request.url).toUri()
        return uriFromPath(request.url)
    }

    private fun uriFromPath(path: String): Uri? {
        return try {
            when {
                path.startsWith("content://") || path.startsWith("http://") || path.startsWith("https://") ->
                    (path).toUri()
                path.startsWith("file://") -> {
                    val file = File((path).toUri().path ?: return null)
                    FileProvider.getUriForFile(
                        androidAppContext,
                        androidAppContext.packageName + ".fileprovider",
                        file,
                    )
                }
                else -> {
                    val file = File(path)
                    if (!file.exists()) return (path).toUri()
                    FileProvider.getUriForFile(
                        androidAppContext,
                        androidAppContext.packageName + ".fileprovider",
                        file,
                    )
                }
            }
        } catch (e: Exception) {
            println("[ExternalPlayer] uri failed for $path: ${e.message}")
            null
        }
    }
}
