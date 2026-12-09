package com.r3ap3redit.anisurgex.utils

import android.content.ContentUris
import android.content.ContentValues
import android.os.Environment
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.r3ap3redit.anisurgex.platform.androidAppContext
import com.r3ap3redit.anisurgex.player.StreamProxy
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.core.content.ContextCompat
import okio.buffer
import okio.source
import com.r3ap3redit.anisurgex.platform.KmpFileSystem
import android.provider.MediaStore

actual fun getDownloadsDirectory(): String {
    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Mizuki")
    if (!dir.exists()) {
        try {
            dir.mkdirs()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    return dir.absolutePath
}

actual fun getCacheDirectory(): String {
    return androidAppContext.filesDir.absolutePath
}

actual fun hasStoragePermission(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return true

    val hasRead = ContextCompat.checkSelfPermission(
        androidAppContext,
        Manifest.permission.READ_EXTERNAL_STORAGE
    ) == PackageManager.PERMISSION_GRANTED

    val hasWrite = ContextCompat.checkSelfPermission(
        androidAppContext,
        Manifest.permission.WRITE_EXTERNAL_STORAGE
    ) == PackageManager.PERMISSION_GRANTED

    return hasRead && hasWrite
}

actual fun downloadPathRequiresSafPicker(path: String): Boolean {
    return false
}

actual fun isSharedExternalStoragePath(path: String): Boolean {
    if (path.isBlank() || path.startsWith("content://")) return false
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false

    val extRoot = Environment.getExternalStorageDirectory().absolutePath
    val appExternal = androidAppContext.getExternalFilesDir(null)?.absolutePath
    return path.startsWith(extRoot) && (appExternal == null || !path.startsWith(appExternal))
}

actual fun publishTempDownloadOutput(tempPath: String, outputPath: String): Boolean {
    val tempFile = File(tempPath)
    if (!tempFile.exists() || tempFile.length() == 0L) return false

    return try {
        when {
            outputPath.startsWith("content://") -> {
                KmpFileSystem.sink(outputPath).buffer().use { sink ->
                    tempFile.inputStream().source().use { source ->
                        sink.writeAll(source)
                    }
                }
                true
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isSharedExternalStoragePath(outputPath) -> {
                val mimeType = when {
                    outputPath.endsWith(".mkv", ignoreCase = true) -> "video/x-matroska"
                    outputPath.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
                    else -> "application/octet-stream"
                }
                val displayName = outputPath.substringAfterLast('/').substringAfterLast('\\')
                val relativePath = deriveRelativePath(outputPath)
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val uri = androidAppContext.contentResolver.insert(collection, values) ?: return false
                androidAppContext.contentResolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { input -> input.copyTo(out) }
                } ?: return false

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                androidAppContext.contentResolver.update(uri, values, null, null)
                true
            }

            else -> {
                val destFile = File(outputPath)
                destFile.parentFile?.mkdirs()
                tempFile.copyTo(destFile, overwrite = true)
                destFile.exists() && destFile.length() > 0L
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

actual fun getDownloadWorkDirectory(taskId: String): String {
    val safeId = taskId.replace("[^A-Za-z0-9_.-]".toRegex(), "_")
    val dir = File(androidAppContext.filesDir, "download_work/$safeId")
    if (!dir.exists()) dir.mkdirs()
    return dir.absolutePath
}

/**
 * Offline playback on Android Q+ stores video + subtitles as separate MediaStore content URIs.
 * Parent "directory" of a media URI cannot be listed with DocumentFile — query by RELATIVE_PATH.
 */
actual fun listOfflineSubtitleFiles(videoPath: String): List<String> {
    val n = MediaPaths.normalizeSeparators(videoPath)
    return try {
        when {
            n.startsWith("content://") -> listMediaStoreSiblingSubtitles(n)
            else -> listFilesystemSiblingSubtitles(n)
        }
    } catch (e: Exception) {
        println("[OfflineSubs] list failed for $videoPath: ${e.message}")
        emptyList()
    }
}

private fun isSubtitleFileName(name: String): Boolean {
    val lower = name.lowercase()
    return lower.endsWith(".vtt") || lower.endsWith(".srt") ||
        lower.endsWith(".ass") || lower.endsWith(".ssa")
}

private fun listFilesystemSiblingSubtitles(videoPath: String): List<String> {
    val file = File(videoPath)
    val parent = file.parentFile ?: return emptyList()
    return parent.listFiles()
        ?.filter { it.isFile && isSubtitleFileName(it.name) }
        ?.map { it.absolutePath }
        .orEmpty()
}

private fun listMediaStoreSiblingSubtitles(videoContentUri: String): List<String> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return try {
            val parent = videoContentUri.substringBeforeLast('/')
            KmpFileSystem.listDir(parent)
                .filter(::isSubtitleFileName)
                .map { name -> "$parent/$name" }
        } catch (_: Exception) {
            emptyList()
        }
    }
    val uri = Uri.parse(videoContentUri)
    val resolver = androidAppContext.contentResolver
    val projection = arrayOf(
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.RELATIVE_PATH,
        MediaStore.MediaColumns._ID,
    )
    val relativePathRaw = resolver.query(uri, projection, null, null, null)?.use { c ->
        if (!c.moveToFirst()) return emptyList()
        val pathIdx = c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
        if (pathIdx < 0) return emptyList()
        c.getString(pathIdx)
    } ?: return emptyList()

    // OEMs store RELATIVE_PATH with or without trailing slash — try both + LIKE prefix.
    val base = relativePathRaw.trimEnd('/')
    val pathVariants = listOfNotNull(
        relativePathRaw,
        base,
        if (base.isNotEmpty()) "$base/" else null,
    ).distinct()

    val found = mutableListOf<String>()
    fun queryCollection(collection: Uri, exact: Boolean) {
        pathVariants.forEach { rel ->
            val sel = if (exact) {
                "${MediaStore.MediaColumns.RELATIVE_PATH}=?"
            } else {
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            }
            val args = if (exact) arrayOf(rel) else arrayOf("${rel.trimEnd('/')}%")
            resolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME),
                sel,
                args,
                null,
            )?.use { c ->
                val idIdx = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameIdx = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                while (c.moveToNext()) {
                    val name = c.getString(nameIdx) ?: continue
                    if (!isSubtitleFileName(name)) continue
                    val id = c.getLong(idIdx)
                    found += ContentUris.withAppendedId(collection, id).toString()
                }
            }
        }
    }

    val downloads = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    queryCollection(downloads, exact = true)
    if (found.isEmpty()) queryCollection(downloads, exact = false)
    if (found.isEmpty()) {
        val files = MediaStore.Files.getContentUri("external")
        queryCollection(files, exact = true)
        if (found.isEmpty()) queryCollection(files, exact = false)
    }
    println("[OfflineSubs] MediaStore siblings under '$relativePathRaw': ${found.size}")
    return found.distinct()
}

actual fun publishCompletedDownloadFile(
    tempPath: String,
    fileName: String,
    mimeType: String,
    animeId: String,
    episodeNumber: Int,
    downloadRoot: String,
): String? {
    val tempFile = File(tempPath)
    if (!tempFile.exists() || tempFile.length() == 0L) return null
    val safeId = animeId.replace("[^A-Za-z0-9]".toRegex(), "_")
    val relativeDir = "$safeId/ep_$episodeNumber"
    val isSubtitle = isSubtitleFileName(fileName) ||
        mimeType.startsWith("text/") ||
        mimeType.contains("subrip") ||
        mimeType == "application/x-subrip"

    return try {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                if (isSubtitle) {
                    // Always use app-private storage for subtitles on Q+ — MediaStore
                    // frequently rejects subtitle MIME types (text/vtt, application/x-subrip)
                    // and content:// URIs lack file extensions which breaks discovery.
                    // App-private paths are stable, readable by the player, and survive
                    // across sessions without MediaStore permission issues.
                    publishToAppOfflineFolder(tempFile, fileName, safeId, episodeNumber)
                } else {
                    val media = publishToMediaStoreDownloads(
                        tempFile, fileName, mimeType, safeId, episodeNumber,
                        isSubtitle = false,
                    )
                    media ?: publishToAppOfflineFolder(tempFile, fileName, safeId, episodeNumber)
                }
            }

            downloadRoot.startsWith("content://") -> {
                publishToAppOfflineFolder(tempFile, fileName, safeId, episodeNumber)
            }

            downloadRoot.isBlank() || isSharedExternalStoragePath(downloadRoot) -> {
                val destFile = File(getDownloadsDirectory(), "$relativeDir/$fileName")
                destFile.parentFile?.mkdirs()
                tempFile.copyTo(destFile, overwrite = true)
                destFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath
                    ?: publishToAppOfflineFolder(tempFile, fileName, safeId, episodeNumber)
            }

            else -> {
                val root = downloadRoot.ifBlank { getDownloadsDirectory() }
                val destFile = File(root, "$relativeDir/$fileName")
                destFile.parentFile?.mkdirs()
                tempFile.copyTo(destFile, overwrite = true)
                destFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath
                    ?: publishToAppOfflineFolder(tempFile, fileName, safeId, episodeNumber)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        publishToAppOfflineFolder(tempFile, fileName, safeId, episodeNumber)
    }
}

/** Always-writable location so offline subs survive when MediaStore rejects VTT/SRT/ASS. */
private fun publishToAppOfflineFolder(
    tempFile: File,
    fileName: String,
    safeAnimeId: String,
    episodeNumber: Int,
): String? {
    return try {
        val base = androidAppContext.getExternalFilesDir(null)
            ?: androidAppContext.filesDir
        val dir = File(base, "offline/$safeAnimeId/ep_$episodeNumber")
        if (!dir.exists()) dir.mkdirs()
        val dest = File(dir, fileName)
        tempFile.copyTo(dest, overwrite = true)
        dest.takeIf { it.exists() && it.length() > 0L }?.absolutePath
    } catch (e: Exception) {
        println("[Download] app offline folder publish failed: ${e.message}")
        null
    }
}

private fun publishToMediaStoreDownloads(
    tempFile: File,
    fileName: String,
    mimeType: String,
    safeAnimeId: String,
    episodeNumber: Int,
    isSubtitle: Boolean = false,
): String? {
    // Trailing slash matches what listMediaStoreSiblingSubtitles queries for.
    val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/Mizuki/$safeAnimeId/ep_$episodeNumber/"
    val collection = if (isSubtitle) {
        // Some OEMs reject non-video rows in Downloads — try Files for sidecars.
        MediaStore.Files.getContentUri("external")
    } else {
        MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val uri = try {
        androidAppContext.contentResolver.insert(collection, values)
    } catch (e: Exception) {
        println("[Download] MediaStore insert failed ($fileName): ${e.message}")
        null
    } ?: if (isSubtitle) {
        // Retry Downloads collection for subs
        val dl = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        try {
            androidAppContext.contentResolver.insert(dl, values)
        } catch (_: Exception) {
            null
        }
    } else {
        null
    } ?: return null
    return try {
        androidAppContext.contentResolver.openOutputStream(uri)?.use { out ->
            tempFile.inputStream().use { input -> input.copyTo(out) }
        } ?: run {
            androidAppContext.contentResolver.delete(uri, null, null)
            return null
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        androidAppContext.contentResolver.update(uri, values, null, null)
        uri.toString()
    } catch (e: Exception) {
        runCatching { androidAppContext.contentResolver.delete(uri, null, null) }
        e.printStackTrace()
        null
    }
}

actual fun deleteDownloadedFile(path: String): Boolean {
    if (path.isBlank()) return true
    return try {
        if (path.startsWith("content://")) {
            val uri = Uri.parse(path)
            val deleted = if (DocumentsContract.isTreeUri(uri)) {
                KmpFileSystem.delete(path, mustExist = false)
                true
            } else {
                androidAppContext.contentResolver.delete(uri, null, null) >= 0
            }
            deleted
        } else {
            val file = File(path)
            !file.exists() || file.delete()
        }
    } catch (e: Exception) {
        println("[Download] delete failed for $path: ${e.message}")
        false
    }
}

actual fun deleteDownloadWorkDirectory(path: String): Boolean {
    if (path.isBlank() || path.startsWith("content://")) return true
    return try {
        val root = File(path)
        if (!root.exists()) return true
        root.deleteRecursively()
    } catch (e: Exception) {
        println("[Download] work cleanup failed for $path: ${e.message}")
        false
    }
}

actual fun fileSize(path: String): Long {
    if (path.isBlank()) return 0L
    return try {
        if (path.startsWith("content://")) {
            androidAppContext.contentResolver.openFileDescriptor(Uri.parse(path), "r")?.use {
                it.statSize.takeIf { size -> size >= 0L } ?: 0L
            } ?: 0L
        } else {
            File(path).length()
        }
    } catch (_: Exception) {
        0L
    }
}

@Composable
actual fun rememberDownloadDirectoryPicker(onPicked: (String?) -> Unit): () -> Unit {
    return remember { { onPicked("") } }
}

@Composable
actual fun RequestStoragePermission(onResult: (Boolean) -> Unit) {
    if (hasStoragePermission()) {
        onResult(true)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        onResult(true)
        return
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.entries.all { it.value }
        onResult(allGranted)
    }

    SideEffect {
        launcher.launch(
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            )
        )
    }
}

actual fun hasNotificationPermission(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true

    return ContextCompat.checkSelfPermission(
        androidAppContext,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
}

@Composable
actual fun RequestNotificationPermission(onResult: (Boolean) -> Unit) {
    if (hasNotificationPermission()) {
        onResult(true)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            onResult(isGranted)
        }

        SideEffect {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    } else {
        onResult(true)
    }
}

actual fun openDirectory(path: String) {
    try {
        if (path.startsWith("content://")) {
            val persistedRoot = androidAppContext.contentResolver.persistedUriPermissions
                .map { it.uri.toString() }
                .filter { path.startsWith(it) }
                .maxByOrNull { it.length }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(persistedRoot ?: path)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            androidAppContext.startActivity(intent)
            return
        }

        val file = File(path)
        val dir = if (file.isDirectory) file else file.parentFile ?: file

        val extRoot = Environment.getExternalStorageDirectory().absolutePath
        val relativePath = dir.absolutePath.removePrefix(extRoot).removePrefix("/")
        val encodedPath = relativePath.replace("/", "%2F")
        val documentUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3A$encodedPath")

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(documentUri, DocumentsContract.Document.MIME_TYPE_DIR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        androidAppContext.startActivity(intent)
    } catch (e: Exception) {
        try {
            val uri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload%2FMizuki")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            androidAppContext.startActivity(intent)
        } catch (e2: Exception) {
            e2.printStackTrace()
        }
    }
}

actual fun buildDownloadOutputPath(epDir: String, title: String, episodeNumber: Int): String {
    val safeTitle = title.replace("[^A-Za-z0-9 ]".toRegex(), "")
    return "$epDir/${safeTitle}_Ep_$episodeNumber.mkv"
}

private fun deriveRelativePath(outputPath: String): String {
    val extStorage = Environment.getExternalStorageDirectory().absolutePath
    val relative = outputPath.removePrefix(extStorage).trimStart('/')
    val dir = relative.substringBeforeLast('/', "Download/Mizuki")
    return if (dir.isBlank()) "Download/Mizuki" else dir
}

actual suspend fun muxToMkv(
    videoPath: String,
    audioPath: String?,
    subtitles: List<Pair<String, String>>,
    fonts: List<String>,
    metadataPath: String?,
    outputPath: String,
    inputHeaders: Map<String, String>?,
    masterPlaylistUrl: String?,
    preferLocalTsRemux: Boolean,
    remoteHlsDurationSeconds: Double?,
    onRemoteHlsProgress: ((progressTimeMs: Long, durationSeconds: Double?) -> Unit)?,
): Boolean = withContext(Dispatchers.IO) {
    val proxiedUrls = mutableListOf<Pair<String, String>>() // proxied -> original (for release)
    val context = androidAppContext
    try {
        // Use a temp file in cache dir for ALL export operations, then copy to final
        // destination via MediaStore. This avoids native-permission issues with RxFFmpeg
        // and eliminates the need for MANAGE_EXTERNAL_STORAGE on API 30+.
        val tempExt = if (outputPath.endsWith(".mkv", ignoreCase = true)) "mkv" else "mp4"
        val tempFile = File(context.cacheDir, "mux_temp_${System.currentTimeMillis()}.$tempExt")
        tempFile.parentFile?.mkdirs()
        val tempOutputPath = tempFile.absolutePath

        fun urlForHlsExport(original: String): String {
            if (!original.startsWith("http") || inputHeaders.isNullOrEmpty()) return original
            val proxied = StreamProxy.proxyUrl(original, inputHeaders)
            proxiedUrls.add(proxied to original)
            return proxied
        }

        val localVideoInput = !videoPath.startsWith("http", ignoreCase = true)
        val skipRemoteHlsExport = preferLocalTsRemux ||
                localVideoInput ||
                HlsPngTsStrip.isDisguisedTsCdnHost(videoPath) ||
                masterPlaylistUrl?.let { HlsPngTsStrip.isVibeplayerHlsHost(it) } == true

        var exportOk = false
        val masterUrl = masterPlaylistUrl?.takeIf { it.startsWith("http") }
        if (masterUrl != null && !skipRemoteHlsExport) {
            exportOk = remuxRemoteHlsToMkvWithRxFfmpeg(
                playlistUrl = masterUrl,
                headers = inputHeaders,
                subtitles = subtitles,
                outputPath = tempOutputPath,
                durationSeconds = remoteHlsDurationSeconds,
                onProgress = onRemoteHlsProgress,
            )
        }

        if (masterUrl != null && !skipRemoteHlsExport) {
            if (!exportOk) {
                exportOk = exportHlsPlaylistToFile(
                    context = context,
                    playlistUrl = urlForHlsExport(masterUrl),
                    outputPath = tempOutputPath,
                    headers = inputHeaders,
                )
            }
        }

        if (!exportOk && videoPath.startsWith("http") && !skipRemoteHlsExport) {
            val exportPlaylist = if (videoPath == masterUrl && proxiedUrls.isNotEmpty()) {
                proxiedUrls.last().first
            } else {
                urlForHlsExport(videoPath)
            }
            exportOk = exportHlsPlaylistToFile(
                context = context,
                playlistUrl = exportPlaylist,
                outputPath = tempOutputPath,
                headers = inputHeaders,
            )
        }

        if (!exportOk && localVideoInput) {
            val realVideo = resolveContentUriToFilePath(videoPath)
            val realAudio = audioPath?.let { resolveContentUriToFilePath(it) }

            // Local file: just copy directly. Media3 Transformer re-demuxes via
            // MediaCodec which is very slow for already-downloaded TS segments.
            // The raw TS plays fine in any video player.
            exportOk = finalizeLocalDownload(realVideo, realAudio, tempOutputPath)
        }

        // Remote HLS / FFmpeg failed but we may still have a local segment dump from the
        // download step (preferLocalTsRemux path). Try local finalize as last resort.
        if (!exportOk) {
            val localCandidate = listOfNotNull(
                videoPath.takeIf { !it.startsWith("http", ignoreCase = true) },
                // common work-dir names written by DownloadManager
            ).firstOrNull { p ->
                val f = File(resolveContentUriToFilePath(p))
                f.exists() && f.length() > 1024L
            }
            if (localCandidate != null) {
                println("[Download] remote export failed — falling back to local copy of $localCandidate")
                exportOk = finalizeLocalDownload(
                    resolveContentUriToFilePath(localCandidate),
                    audioPath?.let { resolveContentUriToFilePath(it) },
                    tempOutputPath,
                )
            }
        }

        if (!exportOk) {
            println("[Download] mux/export failed for host=${
                masterPlaylistUrl?.substringAfter("://")?.substringBefore('/')
            } videoPath=${videoPath.take(80)}")
            tempFile.delete()
            return@withContext false
        }

        val copyOk = publishTempDownloadOutput(tempFile.absolutePath, outputPath)
        tempFile.delete()
        if (!copyOk) {
            println("[Download] failed to copy temp result to final path: $outputPath")
        }
        copyOk
    } catch (e: Exception) {
        e.printStackTrace()
        false
    } finally {
        proxiedUrls.forEach { (_, original) -> StreamProxy.release(original) }
    }
}

private const val THEME_DL_CHANNEL = "anisurge_theme_dl"
private const val THEME_DL_NOTIF_ID = 2000

private fun ensureThemeDlChannel(manager: android.app.NotificationManager) {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        if (manager.getNotificationChannel(THEME_DL_CHANNEL) == null) {
            val channel = android.app.NotificationChannel(
                THEME_DL_CHANNEL, "Theme Downloads",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply { setSound(null, null); enableVibration(false) }
            manager.createNotificationChannel(channel)
        }
    }
}

actual fun notifyThemeDownloadProgress(percentage: Int) {
    try {
        val manager = androidAppContext.getSystemService(android.app.NotificationManager::class.java) ?: return
        ensureThemeDlChannel(manager)
        val notification = androidx.core.app.NotificationCompat.Builder(androidAppContext, THEME_DL_CHANNEL)
            .setSmallIcon(com.r3ap3redit.anisurgex.R.mipmap.ic_launcher_foreground)
            .setContentTitle("Downloading theme...")
            .setContentText("$percentage%")
            .setProgress(100, percentage, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        manager.notify(THEME_DL_NOTIF_ID, notification)
    } catch (_: Exception) { }
}

actual fun notifyThemeDownloadComplete(title: String, filePath: String) {
    try {
        val manager = androidAppContext.getSystemService(android.app.NotificationManager::class.java) ?: run {
            openDirectory(filePath); return
        }
        ensureThemeDlChannel(manager)
        val file = java.io.File(filePath)
        val dir = if (file.isDirectory) file else file.parentFile ?: file
        val extRoot = android.os.Environment.getExternalStorageDirectory().absolutePath
        val relativePath = dir.absolutePath.removePrefix(extRoot).removePrefix("/")
        val encodedPath = relativePath.replace("/", "%2F")
        val documentUri = android.net.Uri.parse(
            "content://com.android.externalstorage.documents/document/primary%3A$encodedPath"
        )
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(documentUri, android.provider.DocumentsContract.Document.MIME_TYPE_DIR)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            androidAppContext, THEME_DL_NOTIF_ID, intent,
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M)
                android.app.PendingIntent.FLAG_IMMUTABLE else 0
        )
        val notification = androidx.core.app.NotificationCompat.Builder(androidAppContext, THEME_DL_CHANNEL)
            .setSmallIcon(com.r3ap3redit.anisurgex.R.mipmap.ic_launcher_foreground)
            .setContentTitle("Downloaded: $title")
            .setContentText("Tap to open folder")
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        manager.notify(THEME_DL_NOTIF_ID, notification)
        openDirectory(filePath)
    } catch (e: Exception) {
        e.printStackTrace()
        openDirectory(filePath)
    }
}
