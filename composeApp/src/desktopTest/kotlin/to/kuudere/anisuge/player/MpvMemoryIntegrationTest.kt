package com.r3ap3redit.anisurgex.player

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.junit.Assume.assumeTrue

class MpvMemoryIntegrationTest {
    @Test
    fun localPlaybackPauseResizeAndTeardownKeepNativeMemoryBounded() {
        val video = System.getenv("MIZUKI_MEMORY_SMOKE_VIDEO").orEmpty()
        assumeTrue("Set MIZUKI_MEMORY_SMOKE_VIDEO to a local fixture to run native playback", video.isNotBlank())
        require(File(video).isFile)
        val durationSeconds = System.getenv("MIZUKI_MEMORY_SMOKE_SECONDS")?.toIntOrNull()?.coerceIn(30, 300) ?: 180
        val config = VideoPlayerConfig(video, loop = true, muted = true, hwdec = "no")
        val state = VideoPlayerState(config)
        val libc = com.sun.jna.NativeLibrary.getInstance("c")
        libc.getFunction("setlocale").invokeString(arrayOf<Any>(1, "C"), false)
        val player = MpvPlayer(config, state)
        assertTrue(player.isAvailable, "libmpv is required for the native playback test")
        var rendered = 0
        var peak = 0L
        var baseline = 0L
        val frame = DesktopVideoFrame()
        try {
            player.initAndPlay(video)
            Surface.makeRasterN32Premul(320, 180).use { target ->
                val start = System.nanoTime()
                var lastSample = -1L
                while (TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start) < durationSeconds) {
                    val elapsed = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start)
                    val width = if (elapsed < durationSeconds / 2) 1280 else 1920
                    val height = if (width == 1280) 720 else 1080
                    val pause = elapsed in (durationSeconds / 3).toLong() until (durationSeconds / 3 + 5).toLong()
                    state.pauseRequested = pause
                    if (player.renderFrame(width, height) { frame.update(it, width, height) }) {
                        rendered++
                        PictureRecorder().use { recorder ->
                            frame.draw(recorder.beginRecording(Rect.makeWH(320f, 180f)), 320f, 180f)
                            recorder.finishRecordingAsPicture().use { picture -> picture.playback(target.canvas) }
                        }
                    }
                    if (elapsed % 10 == 0L && elapsed != lastSample) {
                        lastSample = elapsed
                        val rss = residentBytes()
                        if (baseline == 0L && elapsed >= 10) baseline = rss
                        peak = maxOf(peak, rss)
                        println("Native playback t=${elapsed}s paused=$pause frames=$rendered RSS=${rss / 1048576}MiB ownedPixels=${frame.retainedBytes / 1048576}MiB")
                        assertTrue(rss < 1536L * 1024 * 1024, "Native playback exceeded the 1.5 GiB safety limit")
                    }
                    Thread.sleep(16)
                }
            }
            assertTrue(rendered >= 120, "Playback did not deliver enough video frames: $rendered; error=${state.error}")
            assertTrue(peak - baseline < 256L * 1024 * 1024, "Playback RSS grew by ${(peak - baseline) / 1048576}MiB after warmup")
            println("Native playback result: duration=${durationSeconds}s frames=$rendered baseline=${baseline / 1048576}MiB peak=${peak / 1048576}MiB")
        } finally {
            frame.close()
            player.destroy()
            Thread.sleep(1500)
            println("Native playback after teardown RSS=${residentBytes() / 1048576}MiB")
            assertEquals(0L, frame.retainedBytes)
        }
    }

    private fun residentBytes(): Long {
        val status = Path.of("/proc/self/status")
        if (!Files.isReadable(status)) return 0
        return Files.readAllLines(status).first { it.startsWith("VmRSS:") }
            .trim().split(Regex("\\s+"))[1].toLong() * 1024
    }
}
