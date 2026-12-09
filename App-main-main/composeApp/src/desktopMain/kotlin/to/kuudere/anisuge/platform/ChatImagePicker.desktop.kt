package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.io.path.createTempDirectory
import ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator

@Composable
actual fun rememberChatImagePicker(
    allowVideo: Boolean,
    onError: (String) -> Unit,
    onResult: (ChatImagePick?) -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val launcher = rememberFilePickerLauncher(
        type = FileKitType.File(),
    ) { platformFile ->
        if (platformFile == null) {
            onResult(null)
            return@rememberFilePickerLauncher
        }
        scope.launch {
            val pick = withContext(Dispatchers.IO) {
                readChatImageFile(File(platformFile.absolutePath()), allowVideo)
            }
            if (pick != null) {
                onResult(pick)
            } else {
                onError("Could not prepare that image (convert failed or file too large)")
            }
        }
    }
    return { launcher.launch() }
}

private fun readChatImageFile(file: File, allowVideo: Boolean): ChatImagePick? {
    if (!file.exists() || !file.isFile) return null
    val size = file.length()
    if (size <= 0L) return null
    val mime = when (file.extension.lowercase()) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "jpg", "jpeg" -> "image/jpeg"
        "bmp" -> "image/bmp"
        "mp4", "m4v" -> if (allowVideo) "video/mp4" else return null
        "webm" -> if (allowVideo) "video/webm" else return null
        else -> return null
    }
    if (isProfileVideoMime(mime)) {
        if (size > PROFILE_VIDEO_RAW_MAX_BYTES) return null
        val bytes = file.readBytes()
        return ChatImagePick(bytes, mime, file.name, bytes.size.toLong())
    }
    if (size > CHAT_IMAGE_RAW_MAX_BYTES) return null
    val raw = file.readBytes()
    // WebP re-encode (with quality/size ladder) so large stills fit the 2.5 MB chat limit.
    return prepareChatImageForUpload(raw, mime, file.name)
}

actual suspend fun normalizeProfileVideoForUpload(pick: ChatImagePick): Result<ChatImagePick> =
    withContext(Dispatchers.IO) {
        runCatching {
            require(isProfileVideoMime(pick.mimeType)) { "Only WebM/MP4 videos are supported" }
            val dir = createTempDirectory("anisurge-profile-video-").toFile()
            val inputExt = if (pick.mimeType == "video/webm") ".webm" else ".mp4"
            val input = File(dir, "input$inputExt")
            input.writeBytes(pick.bytes)
            try {
                val ffmpeg = resolveFfmpegPath()
                val baseName = pick.fileName.substringBeforeLast('.').ifBlank { "profile" }
                val webmOut = File(dir, "output.webm")
                val mp4Out = File(dir, "output.mp4")
                val webmOk = tryTranscodeLadder(ffmpeg, input, webmOut, webm = true) &&
                    webmOut.exists() &&
                    webmOut.length() in 1..PROFILE_VIDEO_MAX_BYTES
                if (webmOk) {
                    val bytes = webmOut.readBytes()
                    return@runCatching ChatImagePick(
                        bytes = bytes,
                        mimeType = "video/webm",
                        fileName = "$baseName-square.webm",
                        sizeBytes = bytes.size.toLong(),
                    )
                }
                val mp4Ok = tryTranscodeLadder(ffmpeg, input, mp4Out, webm = false) &&
                    mp4Out.exists() &&
                    mp4Out.length() in 1..PROFILE_VIDEO_MAX_BYTES
                if (!mp4Ok) {
                    throw IllegalStateException("Could not crop and trim video for profile")
                }
                val bytes = mp4Out.readBytes()
                ChatImagePick(
                    bytes = bytes,
                    mimeType = "video/mp4",
                    fileName = "$baseName-square.mp4",
                    sizeBytes = bytes.size.toLong(),
                )
            } finally {
                dir.deleteRecursively()
            }
        }
    }

private fun resolveFfmpegPath(): String =
    runCatching { DefaultFFMPEGLocator().executablePath }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: "ffmpeg"

private fun tryTranscodeLadder(
    ffmpeg: String,
    input: File,
    output: File,
    webm: Boolean,
): Boolean {
    val attempts = listOf(
        512 to 36,
        384 to 40,
        320 to 42,
        256 to 45,
    )
    for ((scale, crf) in attempts) {
        if (webm) {
            if (transcodeProfileVideoWebm(ffmpeg, input, output, scale, crf, vp9 = true)) return true
            if (transcodeProfileVideoWebm(ffmpeg, input, output, scale, crf, vp9 = false)) return true
        } else {
            if (transcodeProfileVideoMp4(ffmpeg, input, output, scale, crf.coerceAtMost(36))) return true
        }
    }
    return false
}

private fun squareCropFilter(scale: Int): String =
    "crop=min(iw\\,ih):min(iw\\,ih),scale=$scale:$scale,setsar=1"

private fun transcodeProfileVideoWebm(
    ffmpeg: String,
    input: File,
    output: File,
    scale: Int,
    crf: Int,
    vp9: Boolean,
): Boolean {
    if (output.exists()) output.delete()
    val codec = if (vp9) "libvpx-vp9" else "libvpx"
    val process = ProcessBuilder(
        ffmpeg,
        "-y",
        "-i",
        input.absolutePath,
        "-t",
        PROFILE_VIDEO_MAX_SECONDS.toString(),
        "-map",
        "0:v:0",
        "-vf",
        squareCropFilter(scale),
        "-an",
        "-r",
        "30",
        "-c:v",
        codec,
        "-b:v",
        "0",
        "-crf",
        crf.toString(),
        "-pix_fmt",
        "yuv420p",
        "-deadline",
        "realtime",
        "-cpu-used",
        "5",
        "-row-mt",
        "1",
        "-auto-alt-ref",
        "0",
        "-f",
        "webm",
        output.absolutePath,
    )
        .redirectErrorStream(true)
        .start()
    process.inputStream.bufferedReader().use { it.readText() }
    val rc = process.waitFor()
    return rc == 0 && output.exists() && output.length() in 1..PROFILE_VIDEO_MAX_BYTES
}

private fun transcodeProfileVideoMp4(
    ffmpeg: String,
    input: File,
    output: File,
    scale: Int,
    crf: Int,
): Boolean {
    if (output.exists()) output.delete()
    val process = ProcessBuilder(
        ffmpeg,
        "-y",
        "-i",
        input.absolutePath,
        "-t",
        PROFILE_VIDEO_MAX_SECONDS.toString(),
        "-map",
        "0:v:0",
        "-vf",
        squareCropFilter(scale),
        "-an",
        "-r",
        "30",
        "-c:v",
        "libx264",
        "-pix_fmt",
        "yuv420p",
        "-preset",
        "veryfast",
        "-crf",
        crf.toString(),
        "-movflags",
        "+faststart",
        output.absolutePath,
    )
        .redirectErrorStream(true)
        .start()
    process.inputStream.bufferedReader().use { it.readText() }
    val rc = process.waitFor()
    return rc == 0 && output.exists() && output.length() in 1..PROFILE_VIDEO_MAX_BYTES
}
