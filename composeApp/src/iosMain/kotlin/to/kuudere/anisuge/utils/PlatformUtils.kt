package com.r3ap3redit.anisurgex.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSURL

@OptIn(ExperimentalForeignApi::class)
actual fun getDownloadsDirectory(): String {
    val paths = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
    val base = paths.firstOrNull()?.path ?: "./"
    val dir = "$base/Downloads"
    NSFileManager.defaultManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    return dir
}

@OptIn(ExperimentalForeignApi::class)
actual fun getCacheDirectory(): String {
    val paths = NSFileManager.defaultManager.URLsForDirectory(
        platform.Foundation.NSCachesDirectory, NSUserDomainMask
    )
    return paths.firstOrNull()?.path ?: "./cache"
}

actual fun hasStoragePermission(): Boolean = true

actual fun isSharedExternalStoragePath(path: String): Boolean = false

actual fun downloadPathRequiresSafPicker(path: String): Boolean = false

actual fun publishTempDownloadOutput(tempPath: String, outputPath: String): Boolean = try {
    NSFileManager.defaultManager.createFileAtPath(
        path = outputPath,
        contents = NSFileManager.defaultManager.contentsAtPath(tempPath),
        attributes = null,
    )
    true
} catch (_: Exception) {
    false
}

actual fun getDownloadWorkDirectory(taskId: String): String {
    val safeId = taskId.replace("[^A-Za-z0-9_.-]".toRegex(), "_")
    val dir = "${getCacheDirectory()}/download_work/$safeId"
    NSFileManager.defaultManager.createDirectoryAtPath(
        dir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return dir
}

actual fun listOfflineSubtitleFiles(videoPath: String): List<String> {
    return try {
        val parent = videoPath.substringBeforeLast('/', "")
        if (parent.isBlank()) return emptyList()
        com.r3ap3redit.anisurgex.platform.KmpFileSystem.listDir(parent)
            .filter { name ->
                val lower = name.lowercase()
                lower.endsWith(".vtt") || lower.endsWith(".srt") ||
                    lower.endsWith(".ass") || lower.endsWith(".ssa")
            }
            .map { name -> "$parent/$name" }
    } catch (_: Exception) {
        emptyList()
    }
}

actual fun publishCompletedDownloadFile(
    tempPath: String,
    fileName: String,
    mimeType: String,
    animeId: String,
    episodeNumber: Int,
    downloadRoot: String,
): String? {
    val safeId = animeId.replace("[^A-Za-z0-9]".toRegex(), "_")
    val root = downloadRoot.ifBlank { getDownloadsDirectory() }
    val dir = "$root/$safeId/ep_$episodeNumber"
    val dest = "$dir/$fileName"
    return try {
        NSFileManager.defaultManager.createDirectoryAtPath(
            dir,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        if (publishTempDownloadOutput(tempPath, dest)) dest else null
    } catch (_: Exception) {
        null
    }
}

actual fun publishSidecarNextToVideo(
    tempPath: String,
    videoPublishedPath: String,
    fileName: String,
    mimeType: String,
    animeId: String,
    episodeNumber: Int,
    downloadRoot: String,
): String? {
    val parent = videoPublishedPath.substringBeforeLast('/', "")
    if (parent.isNotBlank()) {
        val dest = "$parent/$fileName"
        if (publishTempDownloadOutput(tempPath, dest)) return dest
    }
    return publishCompletedDownloadFile(
        tempPath, fileName, mimeType, animeId, episodeNumber, downloadRoot,
    )
}

actual fun deleteDownloadedFile(path: String): Boolean = try {
    NSFileManager.defaultManager.removeItemAtPath(path, error = null)
    true
} catch (_: Exception) {
    false
}

actual fun deleteDownloadWorkDirectory(path: String): Boolean = deleteDownloadedFile(path)

actual fun fileSize(path: String): Long {
    return try {
        val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
        (attrs?.get(platform.Foundation.NSFileSize) as? Number)?.toLong() ?: 0L
    } catch (_: Exception) {
        0L
    }
}

@Composable
actual fun rememberDownloadDirectoryPicker(onPicked: (String?) -> Unit): () -> Unit {
    return remember { { onPicked(null) } }
}

@Composable
actual fun RequestStoragePermission(onResult: (Boolean) -> Unit) {
    onResult(true)
}

actual fun hasNotificationPermission(): Boolean = true

@Composable
actual fun RequestNotificationPermission(onResult: (Boolean) -> Unit) {
    onResult(true)
}

actual fun openDirectory(path: String) {
    // iOS: no file manager access to open directories externally
}

actual fun buildDownloadOutputPath(epDir: String, title: String, episodeNumber: Int): String {
    val safeTitle = title.replace("[^A-Za-z0-9 ]".toRegex(), "")
    return "$epDir/${safeTitle}_Ep_$episodeNumber.mkv"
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
    remoteHlsVideoSegmentCount: Int?,
    remoteHlsAudioSegmentCount: Int?,
    onRemoteHlsSegmentProgress: ((completedSegments: Int, totalSegments: Int) -> Unit)?,
): Boolean {
    // TODO: iOS FFmpeg integration
    return false
}

actual fun notifyThemeDownloadProgress(percentage: Int) { }
actual fun notifyThemeDownloadComplete(title: String, filePath: String) {
    if (filePath.isNotBlank()) openDirectory(filePath)
}
