package com.r3ap3redit.anisurgex.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

actual fun getDownloadsDirectory(): String {
    val home = System.getProperty("user.home")
    val dir = File(home, "Downloads/Mizuki")
    if (!dir.exists()) dir.mkdirs()
    return dir.absolutePath
}

actual fun getCacheDirectory(): String {
    val home = System.getProperty("user.home")
    val dir = File(home, ".anisug")
    if (!dir.exists()) dir.mkdirs()
    return dir.absolutePath
}

actual fun hasStoragePermission(): Boolean = true

actual fun isSharedExternalStoragePath(path: String): Boolean = false

actual fun downloadPathRequiresSafPicker(path: String): Boolean = false

actual fun publishTempDownloadOutput(tempPath: String, outputPath: String): Boolean {
    return try {
        File(tempPath).copyTo(File(outputPath), overwrite = true)
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

actual fun getDownloadWorkDirectory(taskId: String): String {
    val safeId = taskId.replace("[^A-Za-z0-9_.-]".toRegex(), "_")
    val dir = File(getCacheDirectory(), "download_work/$safeId")
    if (!dir.exists()) dir.mkdirs()
    return dir.absolutePath
}

actual fun listOfflineSubtitleFiles(videoPath: String): List<String> {
    return try {
        val file = File(MediaPaths.normalizeSeparators(videoPath))
        val parent = file.parentFile ?: return emptyList()
        parent.listFiles()
            ?.filter { f ->
                f.isFile && f.extension.lowercase() in setOf("vtt", "srt", "ass", "ssa")
            }
            ?.map { it.absolutePath }
            .orEmpty()
    } catch (e: Exception) {
        println("[OfflineSubs] list failed for $videoPath: ${e.message}")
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
    return try {
        val src = File(tempPath)
        if (!src.isFile || src.length() <= 0L) {
            println("[Download] publish skipped: missing/empty source=$tempPath")
            return null
        }
        val safeId = animeId.replace("[^A-Za-z0-9]".toRegex(), "_").ifBlank { "anime" }
        val root = File(downloadRoot.ifBlank { getDownloadsDirectory() })
        // Single segment only — never embed absolute Windows paths as the child name.
        val safeName = MediaPaths.sanitizeDownloadFileName(fileName, fallback = src.name.ifBlank { "video.mkv" })
        val destDir = File(root, "$safeId${File.separator}ep_$episodeNumber")
        if (!destDir.exists() && !destDir.mkdirs()) {
            println("[Download] publish failed: cannot create ${destDir.absolutePath}")
            return null
        }
        val dest = File(destDir, safeName)
        // Prefer atomic rename when work dir is on the same volume; copy otherwise.
        val moved = try {
            if (dest.exists()) dest.delete()
            src.renameTo(dest) && dest.isFile && dest.length() > 0L
        } catch (_: Exception) {
            false
        }
        if (!moved) {
            src.copyTo(dest, overwrite = true)
        }
        val out = dest.takeIf { it.isFile && it.length() > 0L }?.absolutePath
        if (out == null) {
            println(
                "[Download] publish failed: dest empty/missing " +
                    "root=${root.absolutePath} dest=${dest.absolutePath} srcLen=${src.length()}",
            )
        } else {
            println("[Download] published → $out (${dest.length()} bytes)")
        }
        out
    } catch (e: Exception) {
        println("[Download] publish exception: ${e.message}")
        e.printStackTrace()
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
    return try {
        val src = File(tempPath)
        if (!src.isFile || src.length() <= 0L) return null
        val parent = File(videoPublishedPath).parentFile
        if (parent != null && (parent.isDirectory || parent.mkdirs())) {
            val dest = File(parent, fileName)
            if (dest.exists()) dest.delete()
            val moved = runCatching { src.renameTo(dest) && dest.isFile && dest.length() > 0L }.getOrDefault(false)
            if (!moved) src.copyTo(dest, overwrite = true)
            dest.takeIf { it.isFile && it.length() > 0L }?.absolutePath?.let { return it }
        }
        publishCompletedDownloadFile(tempPath, fileName, mimeType, animeId, episodeNumber, downloadRoot)
    } catch (e: Exception) {
        println("[Download] sidecar-next-to-video failed: ${e.message}")
        publishCompletedDownloadFile(tempPath, fileName, mimeType, animeId, episodeNumber, downloadRoot)
    }
}

actual fun deleteDownloadedFile(path: String): Boolean = try {
    val file = File(path)
    !file.exists() || file.delete()
} catch (_: Exception) {
    false
}

actual fun deleteDownloadWorkDirectory(path: String): Boolean = try {
    val file = File(path)
    !file.exists() || file.deleteRecursively()
} catch (_: Exception) {
    false
}

actual fun fileSize(path: String): Long = try {
    File(path).length()
} catch (_: Exception) {
    0L
}

@Composable
actual fun rememberDownloadDirectoryPicker(onPicked: (String?) -> Unit): () -> Unit {
    val launcher = rememberDirectoryPickerLauncher { dir ->
        onPicked(dir?.absolutePath())
    }
    return remember(launcher) {
        { launcher.launch() }
    }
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
    try {
        val file = File(path)
        val dir = if (file.isDirectory) file else file.parentFile
        if (dir != null && dir.exists()) {
            java.awt.Desktop.getDesktop().open(dir)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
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
): Boolean = withContext(Dispatchers.IO) {
    val proxyInputs = mutableListOf<String>()
    try {
        val ffmpegPath = findBundledFfmpeg() ?: try {
            ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator().executablePath
        } catch (e: Exception) {
            "ffmpeg" // Fallback to system path if locator fails
        }

        val args = mutableListOf(ffmpegPath, "-y")

        // Handle HLS/Stream Headers
        inputHeaders?.let { headers ->
            val referer = headers["Referer"] ?: headers["referer"]
            if (referer != null) {
                args.add("-referer"); args.add(referer)
            }

            val userAgent = headers["User-Agent"] ?: headers["user-agent"]
            if (userAgent != null) {
                args.add("-user_agent"); args.add(userAgent)
            }

            val otherHeaders = headers.filterKeys { it.lowercase() != "referer" && it.lowercase() != "user-agent" }
            if (otherHeaders.isNotEmpty()) {
                val headerStrings = otherHeaders.map { "${it.key}: ${it.value}" }.joinToString("\r\n") + "\r\n"
                args.add("-headers"); args.add(headerStrings)
            }
        }

        val localTsVideo = videoPath.endsWith(".ts", ignoreCase = true) &&
                !videoPath.startsWith("http", ignoreCase = true)
        val localTsAudio = audioPath?.endsWith(".ts", ignoreCase = true) == true &&
                !audioPath.startsWith("http", ignoreCase = true)

        if (localTsVideo) {
            args.add("-f"); args.add("mpegts")
        }
        fun exportInput(path: String): String {
            if (!path.startsWith("http", ignoreCase = true) ||
                !path.substringBefore('?').endsWith(".m3u8", ignoreCase = true)
            ) return path
            args.addAll(listOf("-allowed_extensions", "ALL"))
            // Decode Flix's masked playlists and forward headers for every key/segment,
            // including the separate audio input (FFmpeg input options are not global).
            return com.r3ap3redit.anisurgex.player.StreamProxy.proxyUrl(path, inputHeaders).also {
                proxyInputs.add(path)
            }
        }
        val videoInput = exportInput(videoPath)
        args.add("-i"); args.add(videoInput)
        if (audioPath != null) {
            if (localTsAudio) {
                args.add("-f"); args.add("mpegts")
            }
            val audioInput = exportInput(audioPath)
            args.add("-i"); args.add(audioInput)
        }
        subtitles.forEach { (path, _) ->
            args.add("-i"); args.add(path)
        }

        val metadataIndex = if (metadataPath != null) {
            val index = 1 + (if (audioPath != null) 1 else 0) + subtitles.size
            args.add("-i"); args.add(metadataPath)
            index
        } else -1

        args.add("-map"); args.add("0:v")
        if (audioPath != null) {
            args.add("-map"); args.add("1:a")
        } else {
            args.add("-map"); args.add("0:a?")
        }

        subtitles.forEachIndexed { i, _ ->
            val index = if (audioPath != null) i + 2 else i + 1
            args.add("-map"); args.add("$index:s")
        }

        if (metadataIndex != -1) {
            args.add("-map_metadata"); args.add("$metadataIndex")
        }

        fonts.forEach { fontPath ->
            args.add("-attach"); args.add(fontPath)
        }
        args.add("-metadata:s:t"); args.add("mimetype=application/x-truetype-font")

        subtitles.forEachIndexed { i, (_, label) ->
            args.add("-metadata:s:s:$i"); args.add("title=$label")
        }

        args.add("-c:v"); args.add("copy")
        args.add("-c:a"); args.add("copy")
        if (subtitles.isNotEmpty()) {
            // VTT softsubs (anikoto-m3 / aniko-sc) cannot bitstream-copy into MKV; re-encode to SRT.
            // ASS/SSA already works with copy, but srt encoder accepts both.
            val hasVtt = subtitles.any { (path, _) ->
                path.endsWith(".vtt", ignoreCase = true) || path.endsWith(".webvtt", ignoreCase = true)
            }
            args.add("-c:s"); args.add(if (hasVtt) "srt" else "copy")
        }
        args.add(outputPath)

        val exitCode = runFfmpeg(args)
        if (exitCode != 0) {
            println("[FFmpeg] Process exited with code $exitCode")
        }
        if (exitCode == 0) return@withContext true

        // Fallback: remux without embedded subs when sidecar .vtt mux fails (player loads subs from ep folder).
        if (localTsVideo && subtitles.isNotEmpty()) {
            val fallbackArgs = mutableListOf(ffmpegPath, "-y", "-f", "mpegts", "-i", videoPath)
            if (audioPath != null) {
                if (localTsAudio) {
                    fallbackArgs.add("-f"); fallbackArgs.add("mpegts")
                }
                fallbackArgs.add("-i"); fallbackArgs.add(audioPath)
                fallbackArgs.addAll(listOf("-map", "0:v", "-map", "1:a", "-c:v", "copy", "-c:a", "copy", outputPath))
            } else {
                fallbackArgs.addAll(listOf("-map", "0:v", "-map", "0:a?", "-c:v", "copy", "-c:a", "copy", outputPath))
            }
            val fallbackExit = runFfmpeg(fallbackArgs)
            if (fallbackExit == 0) return@withContext true
        }
        return@withContext false
    } catch (e: Exception) {
        println("[FFmpeg] Process failed: ${e.message}")
        return@withContext false
    } finally {
        proxyInputs.forEach { com.r3ap3redit.anisurgex.player.StreamProxy.release(it) }
    }
}

private fun findBundledFfmpeg(): String? {
    return try {
        val osName = System.getProperty("os.name").lowercase()
        val isWindows = "win" in osName
        val binaryName = if (isWindows) "ffmpeg.exe" else "ffmpeg"
        val resourceName = if (isWindows) "/native/ffmpeg.exe" else "/native/ffmpeg"

        // 1) Already extracted under ~/.anisug/bin
        val cacheDir = File(getCacheDirectory(), "bin")
        cacheDir.mkdirs()
        val cachedFile = File(cacheDir, binaryName)
        if (cachedFile.isFile && cachedFile.length() > 0) {
            return cachedFile.absolutePath
        }

        // 2) Next to the app (Windows portable / jpackage ships ffmpeg.exe beside the exe)
        val probeDirs = mutableListOf<File>()
        System.getProperty("compose.application.resources.dir")?.let { probeDirs += File(it) }
        System.getProperty("user.dir")?.let { probeDirs += File(it) }
        runCatching {
            val codeSource = object {}::class.java.protectionDomain?.codeSource?.location
            codeSource?.toURI()?.let { uri ->
                val jarOrDir = File(uri)
                probeDirs += if (jarOrDir.isFile) jarOrDir.parentFile else jarOrDir
                // portable: app/lib/*.jar → look at app/ and zip root
                jarOrDir.parentFile?.parentFile?.let { probeDirs += it }
                jarOrDir.parentFile?.parentFile?.parentFile?.let { probeDirs += it }
            }
        }
        for (dir in probeDirs.filterNotNull().distinct()) {
            listOf(
                File(dir, binaryName),
                File(dir, "native/$binaryName"),
                File(dir, "app/$binaryName"),
                File(dir, "app/native/$binaryName"),
            ).firstOrNull { it.isFile && it.length() > 0 }?.let {
                println("[FFmpeg] Using app-adjacent binary ${it.absolutePath}")
                return it.absolutePath
            }
        }

        // 3) Extract from classpath resource into cache
        val resourceStream = object {}::class.java.getResourceAsStream(resourceName)
        if (resourceStream != null) {
            cachedFile.outputStream().use { out ->
                resourceStream.use { `in` -> `in`.copyTo(out) }
            }
            cachedFile.setExecutable(true)
            println("[FFmpeg] Extracted bundled binary to ${cachedFile.absolutePath}")
            return cachedFile.absolutePath
        }

        // 4) System PATH
        val pathEnv = System.getenv("PATH").orEmpty()
        val pathSep = if (isWindows) ";" else ":"
        for (dir in pathEnv.split(pathSep)) {
            if (dir.isBlank()) continue
            val candidate = File(dir.trim(), binaryName)
            if (candidate.isFile && candidate.length() > 0) {
                println("[FFmpeg] Using PATH binary ${candidate.absolutePath}")
                return candidate.absolutePath
            }
        }

        null
    } catch (e: Exception) {
        println("[FFmpeg] Failed to locate binary: ${e.message}")
        null
    }
}

private fun runFfmpeg(args: List<String>): Int {
    val process = ProcessBuilder(args)
        .redirectErrorStream(true)
        .start()
    val outputReader = Thread {
        try {
            process.inputStream.bufferedReader().forEachLine { line ->
                println("[FFmpeg] $line")
            }
        } catch (_: Exception) {
        }
    }
    outputReader.start()
    val exitCode = process.waitFor()
    outputReader.join(1000)
    return exitCode
}

actual fun notifyThemeDownloadProgress(percentage: Int) { }
actual fun notifyThemeDownloadComplete(title: String, filePath: String) {
    if (filePath.isNotBlank()) openDirectory(filePath)
}
