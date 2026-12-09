package com.r3ap3redit.anisurgex.player

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface

class DesktopVideoFrameTest {
    @Test
    fun recordedFrameSurvivesReplacementAndDisposal() {
        val frame = DesktopVideoFrame()
        val red = byteArrayOf(0, 0, 0xFF.toByte(), 0xFF.toByte())
        assertTrue(frame.update(red, 1, 1))
        red.fill(0)
        PictureRecorder().use { recorder ->
            frame.draw(recorder.beginRecording(Rect.makeWH(1f, 1f)), 1f, 1f)
            recorder.finishRecordingAsPicture().use { picture ->
                assertTrue(frame.update(byteArrayOf(0xFF.toByte(), 0, 0, 0xFF.toByte()), 1, 1))
                frame.close()
                Surface.makeRasterN32Premul(1, 1).use { surface ->
                    surface.canvas.clear(0)
                    picture.playback(surface.canvas)
                    Bitmap().use { pixels ->
                        assertTrue(pixels.allocPixels(ImageInfo.makeN32Premul(1, 1)))
                        assertTrue(surface.readPixels(pixels, 0, 0))
                        assertEquals(0xFFFF0000.toInt(), pixels.getColor(0, 0))
                    }
                }
            }
        }
    }

    @Test
    fun replacementResizeAndCloseHaveBoundedOwnership() {
        DesktopVideoFrame().use { frame ->
            repeat(300) {
                assertTrue(frame.update(ByteArray(32 * 32 * 4), 32, 32))
                assertEquals(32L * 32 * 4, frame.retainedBytes)
            }
            assertTrue(frame.update(ByteArray(16 * 8 * 4), 16, 8))
            assertEquals(16L * 8 * 4, frame.retainedBytes)
            frame.close()
            frame.close()
            assertEquals(0L, frame.retainedBytes)
            assertFalse(frame.update(ByteArray(4), 1, 1))
            Surface.makeRasterN32Premul(1, 1).use { surface ->
                frame.draw(surface.canvas, 1f, 1f)
            }
        }
    }

    @Test
    fun validatesPixelSizeBeforeCallingNativeCode() {
        DesktopVideoFrame().use { frame ->
            assertFailsWith<IllegalArgumentException> { frame.update(ByteArray(4), 0, 1) }
            assertFailsWith<IllegalArgumentException> { frame.update(ByteArray(4), 2, 2) }
            assertFailsWith<IllegalArgumentException> { frame.update(ByteArray(4), Int.MAX_VALUE, 2) }
        }
    }

    @Test
    fun concurrentRecordingReplacementAndCloseAreSafe() {
        val frame = DesktopVideoFrame()
        val workers = Executors.newFixedThreadPool(2)
        try {
            val producer = workers.submit {
                val bytes = ByteArray(32 * 32 * 4)
                repeat(200) { frame.update(bytes, 32, 32) }
            }
            val drawing = workers.submit {
                repeat(200) {
                    PictureRecorder().use { recorder ->
                        frame.draw(recorder.beginRecording(Rect.makeWH(32f, 32f)), 32f, 32f)
                        recorder.finishRecordingAsPicture().close()
                    }
                }
                frame.close()
            }
            producer.get(15, TimeUnit.SECONDS)
            drawing.get(15, TimeUnit.SECONDS)
            assertEquals(0L, frame.retainedBytes)
        } finally {
            workers.shutdownNow()
            frame.close()
        }
    }

    @Test
    fun linuxNativeMemoryDoesNotGrowByAFrameEveryUpdate() {
        if (!Files.isReadable(Path.of("/proc/self/status"))) return
        val bytes = ByteArray(1280 * 720 * 4) { 96 }
        DesktopVideoFrame().use { frame ->
            repeat(30) { frame.update(bytes, 1280, 720) }
            val before = residentBytes()
            repeat(360) { frame.update(bytes, 1280, 720) }
            val after = residentBytes()
            println("Desktop frame memory: RSS before=${before / 1048576}MiB after=${after / 1048576}MiB")
            assertTrue(after - before < 192L * 1024 * 1024, "Native RSS grew by ${(after - before) / 1048576} MiB")
            assertEquals(bytes.size.toLong(), frame.retainedBytes)
        }
    }

    private fun residentBytes(): Long = Files.readAllLines(Path.of("/proc/self/status"))
        .first { it.startsWith("VmRSS:") }
        .trim().split(Regex("\\s+"))[1].toLong() * 1024
}
