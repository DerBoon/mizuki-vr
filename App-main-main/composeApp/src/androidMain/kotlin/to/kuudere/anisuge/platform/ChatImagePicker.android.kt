package com.r3ap3redit.anisurgex.platform

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.microshow.rxffmpeg.RxFFmpegInvoke
import com.r3ap3redit.anisurgex.platform.androidAppContext
import java.io.File

@Composable
actual fun rememberChatImagePicker(
    allowVideo: Boolean,
    onError: (String) -> Unit,
    onResult: (ChatImagePick?) -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        // Always end suppress after the system picker returns (success or cancel).
        AppLockController.endTransientLeave()
        if (uri == null) {
            onResult(null)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val pick = withContext(Dispatchers.IO) { readChatImage(uri, allowVideo) }
            if (pick != null) {
                onResult(pick)
            } else {
                onError("Could not prepare that image (convert failed or file too large)")
            }
        }
    }
    return {
        // Gallery / documents leave the process (ProcessLifecycle onStop) — don't treat as lock.
        AppLockController.beginTransientLeave()
        launcher.launch(if (allowVideo) "*/*" else "image/*")
    }
}

private fun readChatImage(uri: Uri, allowVideo: Boolean): ChatImagePick? {
    val resolver = androidAppContext.contentResolver
    val mime = resolver.getType(uri)?.lowercase() ?: "image/jpeg"
    val allowedImages = setOf("image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp", "image/heic", "image/heif")
    val allowedVideo = allowVideo && isProfileVideoMime(mime)
    if (mime !in allowedImages && !allowedVideo) {
        // Some pickers return application/octet-stream; fall back on extension for video.
        val nameHint = queryDisplayName(uri)?.lowercase().orEmpty()
        val extVideo = allowVideo && (
            nameHint.endsWith(".mp4") || nameHint.endsWith(".webm") || nameHint.endsWith(".m4v")
        )
        if (!extVideo) return null
    }

    var name = queryDisplayName(uri) ?: "image.jpg"
    val resolvedMime = when {
        isProfileVideoMime(mime) -> mime
        name.lowercase().endsWith(".webm") && allowVideo -> "video/webm"
        (name.lowercase().endsWith(".mp4") || name.lowercase().endsWith(".m4v")) && allowVideo -> "video/mp4"
        else -> mime
    }

    // Cap full-file buffering — unlimited readBytes() OOM'd 512MB heaps on large gallery picks.
    val maxRead = if (isProfileVideoMime(resolvedMime)) {
        PROFILE_VIDEO_RAW_MAX_BYTES.toInt().coerceAtMost(
            com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_CHAT_MEDIA_BYTES * 3,
        )
    } else {
        com.r3ap3redit.anisurgex.utils.CappedByteRead.MAX_CHAT_MEDIA_BYTES
    }
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream(minOf(maxRead, 256 * 1024))
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (total < maxRead) {
            val r = input.read(buf, 0, minOf(buf.size, maxRead - total))
            if (r < 0) break
            out.write(buf, 0, r)
            total += r
        }
        // Truncated by cap — reject rather than upload partial corrupt media.
        if (input.read() != -1) null else out.toByteArray()
    } ?: return null
    if (bytes.isEmpty()) return null

    if (isProfileVideoMime(resolvedMime)) {
        if (bytes.size.toLong() > PROFILE_VIDEO_RAW_MAX_BYTES) return null
        return ChatImagePick(bytes, resolvedMime, name, bytes.size.toLong())
    }

    // Convert to WebP (or keep small GIF) so ~2–20 MB photos still upload under the BFF cap.
    return prepareChatImageForUpload(bytes, resolvedMime, name)
}

private fun queryDisplayName(uri: Uri): String? {
    val resolver = androidAppContext.contentResolver
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx)
        }
    }
    return null
}

actual suspend fun normalizeProfileVideoForUpload(pick: ChatImagePick): Result<ChatImagePick> =
    withContext(Dispatchers.IO) {
        runCatching {
            require(isProfileVideoMime(pick.mimeType)) { "Only WebM/MP4 videos are supported" }
            val cacheDir = File(androidAppContext.cacheDir, "profile-video")
            cacheDir.mkdirs()
            val inputExt = if (pick.mimeType == "video/webm") ".webm" else ".mp4"
            val input = File.createTempFile("profile-in-", inputExt, cacheDir)
            input.writeBytes(pick.bytes)
            try {
                val baseName = pick.fileName.substringBeforeLast('.').ifBlank { "profile" }
                // Prefer WebM (VP9 → VP8), fall back to H.264 MP4 if libvpx is unavailable.
                val webmOut = File.createTempFile("profile-out-", ".webm", cacheDir)
                val mp4Out = File.createTempFile("profile-out-", ".mp4", cacheDir)
                try {
                    val webmOk =
                        tryTranscodeLadder(input, webmOut, webm = true) &&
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
                    val mp4Ok =
                        tryTranscodeLadder(input, mp4Out, webm = false) &&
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
                    webmOut.delete()
                    mp4Out.delete()
                }
            } finally {
                input.delete()
            }
        }
    }

private fun tryTranscodeLadder(input: File, output: File, webm: Boolean): Boolean {
    val attempts = listOf(
        512 to 36,
        384 to 40,
        320 to 42,
        256 to 45,
    )
    for ((scale, crf) in attempts) {
        if (webm) {
            if (transcodeProfileVideoWebm(input, output, scale, crf, vp9 = true)) return true
            if (transcodeProfileVideoWebm(input, output, scale, crf, vp9 = false)) return true
        } else {
            if (transcodeProfileVideoMp4(input, output, scale, crf.coerceAtMost(36))) return true
        }
    }
    return false
}

private fun squareCropFilter(scale: Int): String =
    "crop=min(iw\\,ih):min(iw\\,ih),scale=$scale:$scale,setsar=1"

private fun transcodeProfileVideoWebm(
    input: File,
    output: File,
    scale: Int,
    crf: Int,
    vp9: Boolean,
): Boolean {
    if (output.exists()) output.delete()
    val codec = if (vp9) "libvpx-vp9" else "libvpx"
    val cmd = arrayOf(
        "ffmpeg",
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
    val rc = RxFFmpegInvoke.getInstance().runCommand(cmd, null)
    return rc == 0 && output.exists() && output.length() in 1..PROFILE_VIDEO_MAX_BYTES
}

private fun transcodeProfileVideoMp4(input: File, output: File, scale: Int, crf: Int): Boolean {
    if (output.exists()) output.delete()
    val cmd = arrayOf(
        "ffmpeg",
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
    val rc = RxFFmpegInvoke.getInstance().runCommand(cmd, null)
    return rc == 0 && output.exists() && output.length() in 1..PROFILE_VIDEO_MAX_BYTES
}
