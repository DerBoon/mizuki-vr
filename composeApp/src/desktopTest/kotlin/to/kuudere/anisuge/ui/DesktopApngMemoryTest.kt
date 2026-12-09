package com.r3ap3redit.anisurgex.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Exercises the helpers used by ApngBytesOverlay, with tiny deterministic native fixtures. */
class DesktopApngMemoryTest {
    @Test
    fun sourceOverPreviousAndBackgroundPreserveRgbaAndFrameTiming() {
        val bytes = apng(
            frames = listOf(
                Frame(2, 1, intArrayOf(RED, RED)),
                Frame(1, 1, intArrayOf(0x800000ff.toInt()), blend = 1, dispose = 2),
                Frame(1, 1, intArrayOf(GREEN), x = 1, dispose = 1),
                Frame(1, 1, intArrayOf(0)),
                Frame(1, 1, intArrayOf(BLUE), x = 1, blend = 1),
            ),
        )
        DesktopApngDecoder.decode(plan(bytes, animate = true)).use { frames ->
            assertEquals(5, frames.frameCount)
            assertPixels(frames, 0, RED, RED)
            assertPixels(frames, 1, 0xff7f0080.toInt(), RED)
            assertPixels(frames, 2, RED, GREEN)
            assertPixels(frames, 3, 0, 0)
            assertPixels(frames, 4, 0, BLUE)
            assertEquals(0, frames.frameIndexAt(99_999_999))
            assertEquals(1, frames.frameIndexAt(100_000_000))
            assertEquals(4, frames.frameIndexAt(499_999_999))
            assertEquals(0, frames.frameIndexAt(500_000_000))
        }
    }

    @Test
    fun separateDefaultPngIsNotMistakenForFirstAnimationFrame() {
        val bytes = apng(
            frames = listOf(Frame(1, 1, intArrayOf(RED), x = 1)),
            defaultPixels = intArrayOf(GREEN, GREEN),
        )
        DesktopApngDecoder.decode(plan(bytes, animate = false)).use { frames ->
            assertEquals(1, frames.frameCount)
            assertPixels(frames, 0, 0, RED)
        }
    }

    @Test
    fun pausedPathOnlyDecodesFirstFrameAndDoesNotParseLaterFrames() = runBlocking {
        // A bad later-frame CRC must not make a paused first-frame preview decode the animation.
        val bytes = apng().also { corruptNthChunk(it, "fcTL", 2) }
        var decodedFrameCount = 0
        val cache = DesktopApngCache(decoder = { plan, checkCancelled ->
            decodedFrameCount += plan.frames.size
            DesktopApngDecoder.decode(plan, checkCancelled)
        })
        val lease = assertNotNull(cache.acquire(bytes, 2, 1, animate = false))
        try {
            assertEquals(1, lease.frameCount)
            assertEquals(1, decodedFrameCount)
            assertEquals(8L, cache.residentBytes)
            assertFailsWith<IllegalArgumentException> { plan(bytes, animate = true) }
        } finally {
            lease.close()
        }
        assertEquals(0L, cache.residentBytes)
    }

    @Test
    fun targetSizeAndAnimationBudgetAreAppliedBeforeNativeDecode() {
        val bytes = apng(width = 8, height = 4, frames = listOf(
            Frame(8, 4, IntArray(32) { RED }),
            Frame(8, 4, IntArray(32) { BLUE }),
        ))
        val small = DesktopApngDecoder.plan(bytes, 4, 4, animate = true, animationBudget = 64)
        assertEquals(DesktopApngSize(4, 2), small.size)
        assertEquals(64L, small.decodedBytes)
        DesktopApngDecoder.decode(small).use { frames ->
            assertEquals(DesktopApngSize(4, 2), frames.size)
            assertEquals(64L, frames.decodedBytes)
        }
        val fallback = DesktopApngDecoder.plan(bytes, 4, 4, animate = true, animationBudget = 63)
        assertEquals(1, fallback.frames.size)
        assertEquals(32L, fallback.decodedBytes)
        assertEquals(DesktopApngSize(256, 128), DesktopApngSize.fit(1000, 500, Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test
    fun hugeCanvasIsRejectedAndHugeFrameCountUsesStaticFallback() {
        val oversized = apng().also { bytes ->
            ByteBuffer.wrap(bytes).putInt(16, Int.MAX_VALUE)
            rewriteCrc(bytes, 8)
        }
        assertFailsWith<IllegalArgumentException> { plan(oversized, animate = true) }
        val pixelBomb = apng().also { bytes ->
            ByteBuffer.wrap(bytes).putInt(16, 4096).putInt(20, 4096)
            rewriteCrc(bytes, 8)
        }
        assertFailsWith<IllegalArgumentException> { plan(pixelBomb, animate = false) }
        val manyFrames = apng(declaredFrames = Int.MAX_VALUE)
        val fallback = plan(manyFrames, animate = true)
        assertEquals(1, fallback.frames.size)
        DesktopApngDecoder.decode(fallback).use { frames -> assertPixels(frames, 0, RED, RED) }
    }

    @Test
    fun malformedChunksAndOutOfCanvasFramesAreRejectedWithoutNativeAllocation() {
        val bytes = apng()
        assertFailsWith<IllegalArgumentException> { plan(bytes.copyOf(20), animate = true) }
        assertFailsWith<IllegalArgumentException> { plan(bytes.copyOf(bytes.size - 5), animate = true) }
        val hugeChunk = bytes.copyOf().also { ByteBuffer.wrap(it).putInt(33, Int.MAX_VALUE) }
        assertFailsWith<IllegalArgumentException> { plan(hugeChunk, animate = true) }
        val badOffset = apng(frames = listOf(Frame(1, 1, intArrayOf(RED), x = 2)))
        assertFailsWith<IllegalArgumentException> { plan(badOffset, animate = true) }
    }

    @Test
    fun equalContentFromDifferentArraysSharesDecodeAndLastReleaseClosesNativeFrames() = runBlocking {
        val bytes = apng()
        val decoded = mutableListOf<DesktopApngFrames>()
        val cache = DesktopApngCache(decoder = { plan, checkCancelled ->
            DesktopApngDecoder.decode(plan, checkCancelled).also { decoded += it }
        })
        val leases = List(8) { async { assertNotNull(cache.acquire(bytes.copyOf(), 2, 1, animate = true)) } }.awaitAll()
        try {
            assertEquals(1, decoded.size)
            assertEquals(16L, cache.residentBytes)
            leases.dropLast(1).forEach { it.close() }
            assertFalse(decoded.single().isClosed)
            assertEquals(16L, cache.residentBytes)
        } finally {
            leases.forEach { it.close() } // release is deliberately idempotent
        }
        assertTrue(decoded.single().isClosed)
        assertEquals(0L, cache.residentBytes)
    }

    @Test
    fun activeReferencesAndDecodeReservationsCountAgainstTheGlobalBudget() = runBlocking {
        val decoded = mutableListOf<DesktopApngFrames>()
        lateinit var cache: DesktopApngCache
        cache = DesktopApngCache(maxBytes = 24, animationBytes = 24, decoder = { plan, checkCancelled ->
            assertTrue(cache.residentBytes <= 24)
            assertTrue(cache.residentBytes >= plan.decodedBytes)
            DesktopApngDecoder.decode(plan, checkCancelled).also { decoded += it }
        })
        val leases = mutableListOf<DesktopApngCache.Lease>()
        try {
            // Full animations exceed the animation pool; static frames remain visible instead.
            for (color in listOf(RED, GREEN, BLUE)) {
                val lease = assertNotNull(cache.acquire(apng(firstColor = color), 2, 1, animate = true))
                leases += lease
                assertEquals(1, lease.frameCount)
            }
            assertEquals(24L, cache.residentBytes)
            assertNull(cache.acquire(apng(firstColor = 0xffffffff.toInt()), 2, 1, animate = false))
            assertEquals(3, decoded.size)
            assertTrue(decoded.none { it.isClosed })
            val duplicate = assertNotNull(cache.acquire(apng(firstColor = RED), 2, 1, animate = true))
            duplicate.close()
            assertEquals(24L, cache.residentBytes)
            leases.removeAt(0).close()
            assertTrue(decoded.first().isClosed)
            assertEquals(16L, cache.residentBytes)
            leases += assertNotNull(cache.acquire(apng(firstColor = 0xffffffff.toInt()), 2, 1, animate = false))
            assertEquals(24L, cache.residentBytes)
        } finally {
            leases.forEach { it.close() }
        }
        assertEquals(0L, cache.residentBytes)
        assertTrue(decoded.all { it.isClosed })
    }

    @Test
    fun cancellationAfterDecodeClosesImagesAndReleasesReservation() = runBlocking {
        var decoded: DesktopApngFrames? = null
        val requestJob = Job()
        val cache = DesktopApngCache(decoder = { plan, checkCancelled ->
            DesktopApngDecoder.decode(plan, checkCancelled).also {
                decoded = it
                // Cancel after native images exist, but before acquire publishes a lease.
                requestJob.cancel()
            }
        })
        assertFailsWith<CancellationException> {
            withContext(requestJob) { cache.acquire(apng(), 2, 1, true) }
        }
        assertTrue(assertNotNull(decoded).isClosed)
        assertEquals(0L, cache.residentBytes)

        val interrupted = DesktopApngCache(decoder = { _, _ -> throw CancellationException("test cancellation") })
        assertFailsWith<CancellationException> { interrupted.acquire(apng(), 2, 1, true) }
        assertEquals(0L, interrupted.residentBytes)
    }

    @Test
    fun recordedPictureSurvivesLastLeaseReleaseAndReleasedLeaseCannotDraw() = runBlocking {
        val cache = DesktopApngCache()
        val lease = assertNotNull(cache.acquire(apng(), 2, 1, animate = false))
        PictureRecorder().use { recorder ->
            val recording = recorder.beginRecording(Rect.makeWH(2f, 1f))
            assertTrue(lease.draw(recording, 2f, 1f, 0))
            recorder.finishRecordingAsPicture().use { picture ->
                lease.close()
                assertEquals(0L, cache.residentBytes)
                Bitmap().use { bitmap ->
                    assertTrue(bitmap.allocPixels(ImageInfo.makeN32Premul(2, 1)))
                    Canvas(bitmap).use { canvas ->
                        assertFalse(lease.draw(canvas, 2f, 1f, 0))
                        canvas.clear(0)
                        canvas.drawPicture(picture)
                        assertEquals(RED, bitmap.getColor(0, 0))
                        assertEquals(RED, bitmap.getColor(1, 0))
                    }
                }
            }
        }
        lease.close()
    }

    private fun plan(bytes: ByteArray, animate: Boolean) =
        DesktopApngDecoder.plan(bytes, 2, 1, animate, DesktopApngLimits.MAX_ANIMATION_BYTES)

    private fun assertPixels(frames: DesktopApngFrames, frame: Int, vararg colors: Int) {
        Bitmap().use { bitmap ->
            assertTrue(bitmap.allocPixels(ImageInfo.makeN32Premul(colors.size, 1)))
            Canvas(bitmap).use { canvas ->
                canvas.clear(0)
                assertTrue(frames.draw(canvas, colors.size.toFloat(), 1f, frame))
                colors.forEachIndexed { x, expected ->
                    val actual = bitmap.getColor(x, 0)
                    for (shift in listOf(24, 16, 8, 0)) {
                        val a = (actual ushr shift) and 255
                        val e = (expected ushr shift) and 255
                        assertTrue(kotlin.math.abs(a - e) <= 1, "frame=$frame x=$x channel=$shift expected=$e actual=$a")
                    }
                }
            }
        }
    }

    private data class Frame(
        val width: Int,
        val height: Int,
        val colors: IntArray,
        val x: Int = 0,
        val y: Int = 0,
        val dispose: Int = 0,
        val blend: Int = 0,
    )

    private fun apng(
        width: Int = 2,
        height: Int = 1,
        firstColor: Int = RED,
        frames: List<Frame> = listOf(
            Frame(width, height, IntArray(width * height) { firstColor }),
            Frame(width, height, IntArray(width * height) { BLUE }),
        ),
        declaredFrames: Int = frames.size,
        defaultPixels: IntArray? = null,
    ): ByteArray {
        val output = ByteArrayOutputStream()
        val writer = DataOutputStream(output)
        fun chunk(type: String, bytes: ByteArray) {
            val tag = type.toByteArray(Charsets.US_ASCII)
            writer.writeInt(bytes.size)
            writer.write(tag)
            writer.write(bytes)
            val crc = CRC32().apply { update(tag); update(bytes) }
            writer.writeInt(crc.value.toInt())
        }
        writer.write(byteArrayOf(137.toByte(), 80, 78, 71, 13, 10, 26, 10))
        chunk("IHDR", ByteBuffer.allocate(13).putInt(width).putInt(height).put(8).put(6).put(0).put(0).put(0).array())
        chunk("acTL", ByteBuffer.allocate(8).putInt(declaredFrames).putInt(0).array())
        if (defaultPixels != null) chunk("IDAT", compressed(Frame(width, height, defaultPixels)))
        var sequence = 0
        frames.forEachIndexed { index, frame ->
            chunk("fcTL", ByteBuffer.allocate(26)
                .putInt(sequence++).putInt(frame.width).putInt(frame.height)
                .putInt(frame.x).putInt(frame.y).putShort(1).putShort(10)
                .put(frame.dispose.toByte()).put(frame.blend.toByte()).array())
            val pixels = compressed(frame)
            if (index == 0 && defaultPixels == null) chunk("IDAT", pixels)
            else chunk("fdAT", ByteBuffer.allocate(4 + pixels.size).putInt(sequence++).put(pixels).array())
        }
        chunk("IEND", byteArrayOf())
        return output.toByteArray()
    }

    private fun compressed(frame: Frame): ByteArray {
        require(frame.colors.size == frame.width * frame.height)
        val output = ByteArrayOutputStream()
        DeflaterOutputStream(output).use { deflater ->
            repeat(frame.height) { y ->
                deflater.write(0) // PNG filter: None
                repeat(frame.width) { x ->
                    val color = frame.colors[y * frame.width + x]
                    deflater.write(color ushr 16 and 255)
                    deflater.write(color ushr 8 and 255)
                    deflater.write(color and 255)
                    deflater.write(color ushr 24 and 255)
                }
            }
        }
        return output.toByteArray()
    }

    private fun corruptNthChunk(bytes: ByteArray, type: String, occurrence: Int) {
        var offset = 8
        var seen = 0
        while (offset + 12 <= bytes.size) {
            val length = ByteBuffer.wrap(bytes).getInt(offset)
            if (String(bytes, offset + 4, 4, Charsets.US_ASCII) == type && ++seen == occurrence) {
                bytes[offset + length + 8] = (bytes[offset + length + 8].toInt() xor 1).toByte()
                return
            }
            offset += length + 12
        }
        error("Missing fixture chunk $type #$occurrence")
    }

    private fun rewriteCrc(bytes: ByteArray, offset: Int) {
        val length = ByteBuffer.wrap(bytes).getInt(offset)
        val crc = CRC32().apply { update(bytes, offset + 4, length + 4) }
        ByteBuffer.wrap(bytes).putInt(offset + 8 + length, crc.value.toInt())
    }

    private companion object {
        const val RED = -0x10000
        const val GREEN = -0xff0100
        const val BLUE = -0xffff01
    }
}
