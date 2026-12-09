package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min
import kotlin.math.roundToInt

/** Coordinates refer to the displayed, auto-rotated source. Side is a fraction of its shorter edge. */
data class ProfileVideoCrop(val left: Double, val top: Double, val side: Double = 1.0) {
    fun bounded(meta: ProfileVideoMetadata): ProfileVideoCrop {
        require(left.isFinite() && top.isFinite() && side.isFinite()) { "Choose a valid square crop" }
        val size = side.coerceIn(0.1, 1.0)
        val pixels = min(meta.width, meta.height) * size
        return ProfileVideoCrop(left.coerceIn(0.0, 1.0 - pixels / meta.width),
            top.coerceIn(0.0, 1.0 - pixels / meta.height), size)
    }
    companion object {
        fun centered(meta: ProfileVideoMetadata): ProfileVideoCrop {
            val side = min(meta.width, meta.height).toDouble()
            return ProfileVideoCrop((meta.width - side) / 2 / meta.width,
                (meta.height - side) / 2 / meta.height)
        }
    }
}

data class ProfileVideoMetadata(val durationSeconds: Double, val width: Int, val height: Int) {
    init { require(durationSeconds.isFinite() && durationSeconds > 0 && width >= 2 && height >= 2) {
        "Could not read this video. Choose another MP4 or WebM file."
    } }
}
data class ProfileVideoSelection(val startSeconds: Double, val endSeconds: Double, val crop: ProfileVideoCrop) {
    fun validated(meta: ProfileVideoMetadata): ProfileVideoSelection {
        require(startSeconds.isFinite() && endSeconds.isFinite())
        val start = startSeconds.coerceIn(0.0, meta.durationSeconds)
        val end = endSeconds.coerceIn(start, meta.durationSeconds)
        require(end - start >= min(0.5, meta.durationSeconds) - 0.001 &&
            end - start <= PROFILE_VIDEO_MAX_SECONDS + 0.001) { "Select between 0.5 and 10 seconds" }
        return copy(startSeconds = start, endSeconds = end, crop = crop.bounded(meta))
    }
}
data class PreparedProfileVideo(val previewUrl: String, val pick: ChatImagePick, val metadata: ProfileVideoMetadata)

/**
 * Upload an MP4 or WebM under 10 MB unchanged.
 * Larger clips are converted in full (no 10-second trim) to a compressed WebM under 15 MB.
 */
suspend fun prepareChatVideo(pick: ChatImagePick): ChatImagePick {
    val mime = pick.mimeType.lowercase()
    val passthrough = (mime == "video/mp4" || mime == "video/webm") &&
        pick.bytes.size in 1 until CHAT_VIDEO_COMPRESS_BYTES
    if (passthrough) return pick
    val source = ProfileVideoSource.open(pick)
    try {
        return source.exportChat().pick
    } finally {
        source.close()
    }
}

/** Avatar players yield their native resources while the dedicated editor is open. */
object ProfileVideoEditorPlayback { val active = MutableStateFlow(false) }

expect fun profileVideoCacheDirectory(): String
expect suspend fun readProfileVideoMetadata(path: String): ProfileVideoMetadata
/** Cancel only this export; never interrupt an unrelated episode download. */
expect suspend fun encodeProfileVideo(input: String, output: String, meta: ProfileVideoMetadata,
    selection: ProfileVideoSelection, scale: Int, crf: Int, vp9: Boolean, keepAudio: Boolean, chatQuality: Boolean = false): Int

@Composable
expect fun ProfileVideoEditorPlayer(
    url: String, start: Double, end: Double, seek: Double?, playing: Boolean,
    onPosition: (Double) -> Unit, onError: (String) -> Unit, modifier: Modifier = Modifier,
)

internal fun profileVideoExportArguments(input: String, output: String, meta: ProfileVideoMetadata,
    selection: ProfileVideoSelection, scale: Int, crf: Int, vp9: Boolean, keepAudio: Boolean = false, chatQuality: Boolean = false): List<String> {
    val edit = if (chatQuality) {
        selection.copy(startSeconds = 0.0, endSeconds = meta.durationSeconds.coerceAtLeast(0.1))
    } else {
        selection.validated(meta)
    }
    val side = ((min(meta.width, meta.height) * edit.crop.side).toInt() / 2 * 2).coerceAtLeast(2)
    val x = ((edit.crop.left * meta.width).roundToInt() / 2 * 2).coerceIn(0, meta.width - side)
    val y = ((edit.crop.top * meta.height).roundToInt() / 2 * 2).coerceIn(0, meta.height - side)
    val audio = if (keepAudio) listOf("-map", "0:a:0?", "-c:a", "libopus", "-b:a", if (chatQuality) "128k" else "64k") else listOf("-an")
    val videoFilter = if (chatQuality) "scale=trunc(iw/2)*2:trunc(ih/2)*2,setsar=1" else "crop=$side:$side:$x:$y,scale=$scale:$scale,setsar=1,fps=24"
    val videoBitrate = if (chatQuality) "0" else if (vp9) "0" else "700k"
    val videoCrf = if (chatQuality) "36" else crf.toString()
    return listOf("-y", "-ss", edit.startSeconds.toString(), "-i", input,
        "-t", (edit.endSeconds - edit.startSeconds).toString(), "-map", "0:v:0") + audio + listOf("-vf",
        videoFilter, "-sn", "-dn",
        "-map_metadata", "-1", "-metadata:s:v:0", "rotate=0", "-c:v", if (chatQuality) "libsvtav1" else if (vp9) "libvpx-vp9" else "libvpx",
        "-b:v", videoBitrate, "-crf", videoCrf, "-pix_fmt", "yuv420p",
        "-deadline", "good", "-cpu-used", if (chatQuality) "2" else "4", "-auto-alt-ref", "0", "-f", "webm", output)
}

class ProfileVideoSource private constructor(
    private val directory: File, private val input: File, val metadata: ProfileVideoMetadata, private val name: String,
) {
    val previewUrl: String get() = input.toURI().toString()
    private val mutex = Mutex()
    private var closed = false

    suspend fun prepare(selection: ProfileVideoSelection, keepAudio: Boolean = false): PreparedProfileVideo = mutex.withLock {
        withContext(Dispatchers.IO) {
            check(!closed)
            val edit = selection.validated(metadata)
            val candidate = File(directory, "attempt.webm")
            val best = File(directory, "preview.webm")
            best.delete()
            var lastError: String? = null
            try {
                codec@ for (vp9 in listOf(true, false)) {
                    for ((scale, crf) in listOf(512 to 36, 384 to 40, 320 to 42, 256 to 45)) {
                        currentCoroutineContext().ensureActive()
                        candidate.delete()
                        val rc = encodeProfileVideo(input.absolutePath, candidate.absolutePath, metadata, edit, scale, crf, vp9, keepAudio, false)
                        currentCoroutineContext().ensureActive()
                        if (rc != 0 || !candidate.exists() || candidate.length() == 0L) {
                            lastError = if (rc == -2) "WebM encoding is unavailable on this device. Try updating the app or using another device."
                                else "The encoder could not finish this clip. Try a shorter selection."
                            // A missing codec will not become available at a lower resolution.
                            if (rc == -2) break else continue
                        }
                        if (candidate.length() <= PROFILE_VIDEO_MAX_BYTES &&
                            (!best.exists() || candidate.length() < best.length())) candidate.copyTo(best, overwrite = true)
                        if (best.exists() && best.length() <= 1024 * 1024) break@codec
                    }
                    if (best.exists()) break@codec
                }
                check(best.exists()) { lastError ?: "Could not create a WebM under 3 MB. Try a shorter clip." }
                val outputMeta = readProfileVideoMetadata(best.absolutePath)
                check(outputMeta.width == outputMeta.height && outputMeta.durationSeconds <= PROFILE_VIDEO_MAX_SECONDS + 0.15 &&
                    kotlin.math.abs(outputMeta.durationSeconds - (edit.endSeconds - edit.startSeconds)) <= 0.15) {
                    "The video export could not be verified. Try another clip."
                }
                val bytes = best.readBytes()
                PreparedProfileVideo(best.toURI().toString(), ChatImagePick(bytes, "video/webm",
                    "$name-square.webm", bytes.size.toLong()), outputMeta)
            } finally { candidate.delete() }
        }
    }

    suspend fun exportChat(): PreparedProfileVideo = mutex.withLock {
        withContext(Dispatchers.IO) {
            check(!closed)
            val selection = ProfileVideoSelection(0.0, metadata.durationSeconds.coerceAtLeast(0.1), ProfileVideoCrop(0.0, 0.0, 1.0))
            val output = File(directory, "chat.webm")
            output.delete()
            val rc = encodeProfileVideo(input.absolutePath, output.absolutePath, metadata, selection, metadata.width, 18, true, true, true)
            check(rc == 0 && output.exists() && output.length() in 1..CHAT_VIDEO_MAX_BYTES) {
                "Could not convert that video under 15 MB. Try a shorter clip."
            }
            val bytes = output.readBytes()
            val outputMeta = readProfileVideoMetadata(output.absolutePath)
            PreparedProfileVideo(output.toURI().toString(), ChatImagePick(bytes, "video/webm",
                "$name.webm", bytes.size.toLong()), outputMeta)
        }
    }

    suspend fun close() = withContext(NonCancellable + Dispatchers.IO) {
        mutex.withLock {
            closed = true
            // Native player disposal can briefly retain an open file, especially on Windows.
            repeat(5) { if (directory.deleteRecursively()) return@withLock else delay(100) }
        }
    }

    companion object {
        suspend fun open(pick: ChatImagePick): ProfileVideoSource {
            var opened: ProfileVideoSource? = null
            try {
                return withContext(Dispatchers.IO) {
                    require(isProfileVideoMime(pick.mimeType) && pick.bytes.isNotEmpty() && pick.bytes.size <= PROFILE_VIDEO_RAW_MAX_BYTES) {
                        "Choose an MP4 or WebM video under 100 MB"
                    }
                    val root = File(profileVideoCacheDirectory()).apply { mkdirs() }
                    val directory = File.createTempFile("profile-editor-", "", root).apply { delete(); mkdirs() }
                    try {
                        val input = File(directory, if (pick.mimeType == "video/webm") "input.webm" else "input.mp4")
                        input.writeBytes(pick.bytes)
                        val meta = readProfileVideoMetadata(input.absolutePath)
                        currentCoroutineContext().ensureActive()
                        ProfileVideoSource(directory, input, meta, pick.fileName.substringBeforeLast('.').ifBlank { "profile" })
                            .also { opened = it }
                    } catch (e: Throwable) { directory.deleteRecursively(); throw e }
                }
            } catch (e: Throwable) {
                // withContext has prompt cancellation on its return; clean even if ownership
                // could not be handed back to the editor after the file was opened.
                opened?.close()
                throw e
            }
        }
    }
}
