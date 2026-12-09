package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.r3ap3redit.anisurgex.player.VideoPlayerConfig
import com.r3ap3redit.anisurgex.player.VideoPlayerState
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import kotlinx.coroutines.*
import java.io.File
import java.util.concurrent.TimeUnit
import ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator

actual fun profileVideoCacheDirectory(): String = File(System.getProperty("java.io.tmpdir"), "anisurge-profile-video").absolutePath
private fun profileFfmpeg(): String = runCatching { DefaultFFMPEGLocator().executablePath }.getOrNull()?.takeIf { it.isNotBlank() } ?: "ffmpeg"

private suspend fun profileProcess(arguments: List<String>): Pair<Int, String> = withContext(Dispatchers.IO) {
    val log = File.createTempFile("profile-ffmpeg-", ".log")
    var process: Process? = null
    try {
        process = ProcessBuilder(listOf(profileFfmpeg()) + arguments).redirectErrorStream(true).redirectOutput(log).start()
        while (!process.waitFor(100, TimeUnit.MILLISECONDS)) currentCoroutineContext().ensureActive()
        currentCoroutineContext().ensureActive()
        process.exitValue() to log.readText()
    } finally { process?.destroyForcibly(); log.delete() }
}
actual suspend fun encodeProfileVideo(input: String, output: String, meta: ProfileVideoMetadata,
    selection: ProfileVideoSelection, scale: Int, crf: Int, vp9: Boolean, keepAudio: Boolean, chatQuality: Boolean): Int {
    val args = profileVideoExportArguments(input, output, meta, selection, scale, crf, vp9, keepAudio, chatQuality)
    var result = profileProcess(args)
    if (chatQuality && result.first != 0 && "Unknown encoder" in result.second) {
        result = profileProcess(args.map { if (it == "libsvtav1") "libvpx-vp9" else it })
    }
    return if (result.first != 0 && "Unknown encoder" in result.second) -2 else result.first
}

actual suspend fun readProfileVideoMetadata(path: String): ProfileVideoMetadata {
    // Probe through the same bundled executable used for export; no separate ffprobe dependency.
    val log = profileProcess(listOf("-hide_banner", "-i", path)).second
    val time = Regex("Duration: (\\d+):(\\d+):(\\d+(?:\\.\\d+)?)").find(log)
        ?: error("Could not read this video. Choose another MP4 or WebM file.")
    val duration = time.groupValues[1].toDouble() * 3600 + time.groupValues[2].toDouble() * 60 + time.groupValues[3].toDouble()
    val video = log.lineSequence().firstOrNull { "Video:" in it } ?: error("This file contains no video")
    val size = Regex("\\b(\\d{1,5})x(\\d{1,5})\\b").find(video) ?: error("Could not read video dimensions")
    val width = size.groupValues[1].toInt()
    val height = size.groupValues[2].toInt()
    val rotation = Regex("rotation of (-?[\\d.]+)").find(log)?.groupValues?.get(1)?.toDoubleOrNull()
        ?: Regex("rotate\\s*:\\s*(-?[\\d.]+)").find(log)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
    return if (kotlin.math.abs(rotation.toInt()) % 180 != 0) ProfileVideoMetadata(duration, height, width)
        else ProfileVideoMetadata(duration, width, height)
}

@Composable
actual fun ProfileVideoEditorPlayer(url: String, start: Double, end: Double, seek: Double?, playing: Boolean,
    onPosition: (Double) -> Unit, onError: (String) -> Unit, modifier: Modifier) {
    val state = remember(url) { VideoPlayerState(VideoPlayerConfig(url = url, muted = true, showControls = false,
        enableSubs = false, embeddedFonts = false, autoPlay = playing, startPosition = start, hwdec = "no")) }
    val positionCallback by rememberUpdatedState(onPosition)
    LaunchedEffect(state, playing) { state.pauseRequested = !playing }
    LaunchedEffect(state, seek) { seek?.let { state.seekTarget = it.coerceIn(start, end) } }
    LaunchedEffect(state, start, end) {
        if (state.position !in start..end) state.seekTarget = start
        while (isActive) {
            if (!state.pauseRequested && (state.position >= end || (state.hasLoadedMedia && !state.isPlaying && state.position >= end - 0.1))) {
                state.seekTarget = start
                state.pauseRequested = false
            }
            positionCallback(state.position.coerceIn(start, end))
            delay(100)
        }
    }
    LaunchedEffect(state.error) { state.error?.let { onError("Could not play this video. Try another file.") } }
    VideoPlayerSurface(state, modifier, onFinished = { state.seekTarget = start; state.pauseRequested = !playing })
}
