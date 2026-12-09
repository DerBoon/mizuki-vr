package com.r3ap3redit.anisurgex.player

import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode

internal class DesktopVideoFrame : AutoCloseable {
    private var image: Image? = null
    private var closed = false

    val retainedBytes: Long
        @Synchronized get() = image?.let { it.width.toLong() * it.height * 4 } ?: 0L

    @Synchronized
    fun update(bytes: ByteArray, width: Int, height: Int): Boolean {
        if (closed) return false
        require(width > 0 && height > 0)
        val byteCount = width.toLong() * height * 4
        require(byteCount in 1..Int.MAX_VALUE.toLong() && bytes.size.toLong() >= byteCount)
        val next = Image.makeRaster(
            ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.PREMUL),
            bytes,
            width * 4,
        )
        val previous = image
        image = next
        previous?.close()
        return true
    }

    @Synchronized
    fun draw(canvas: Canvas, width: Float, height: Float) {
        val current = image ?: return
        if (width <= 0f || height <= 0f) return
        val scale = minOf(width / current.width, height / current.height)
        val drawnWidth = current.width * scale
        val drawnHeight = current.height * scale
        // Skia records its own reference to the immutable image; Compose never retains its JVM wrapper.
        canvas.drawImageRect(
            current,
            Rect.makeWH(current.width.toFloat(), current.height.toFloat()),
            Rect.makeXYWH((width - drawnWidth) / 2, (height - drawnHeight) / 2, drawnWidth, drawnHeight),
            SamplingMode.LINEAR,
            null,
            true,
        )
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        image?.close()
        image = null
    }
}
