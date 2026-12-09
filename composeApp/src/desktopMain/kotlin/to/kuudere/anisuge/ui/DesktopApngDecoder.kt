package com.r3ap3redit.anisurgex.ui

import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlin.math.min
import kotlin.math.roundToInt

/** Limits apply before native allocation, not just to the encoded-byte cache. */
internal object DesktopApngLimits {
    const val MAX_ENCODED_BYTES = 8 * 1024 * 1024
    const val MAX_SOURCE_EDGE = 4096
    const val MAX_SOURCE_PIXELS = 4L * 1024 * 1024
    const val MAX_OUTPUT_EDGE = 256
    const val MAX_ANIMATION_FRAMES = 240
    const val MAX_CHUNKS = 4096
    const val MAX_ANIMATION_BYTES = 8L * 1024 * 1024
    const val MAX_DECODED_BYTES = 32L * 1024 * 1024
}

internal data class DesktopApngSize(val width: Int, val height: Int) {
    val frameBytes: Long get() = width.toLong() * height * 4

    companion object {
        fun fit(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int): DesktopApngSize {
            require(width > 0 && height > 0)
            val scale = min(
                1.0,
                min(
                    min(width, DesktopApngLimits.MAX_OUTPUT_EDGE).toDouble() / sourceWidth,
                    min(height, DesktopApngLimits.MAX_OUTPUT_EDGE).toDouble() / sourceHeight,
                ),
            )
            return DesktopApngSize(
                (sourceWidth * scale).roundToInt().coerceAtLeast(1),
                (sourceHeight * scale).roundToInt().coerceAtLeast(1),
            )
        }
    }
}

internal data class DesktopPngRange(val offset: Int, val length: Int)

internal data class DesktopApngFrame(
    val width: Int,
    val height: Int,
    val x: Int = 0,
    val y: Int = 0,
    val durationNanos: Long = 100_000_000L,
    val dispose: Int = 0,
    val blend: Int = 0,
    val data: MutableList<DesktopPngRange> = mutableListOf(),
)

internal class DesktopApngPlan(
    private val bytes: ByteArray,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val size: DesktopApngSize,
    private val sharedChunks: List<DesktopPngRange>,
    val frames: List<DesktopApngFrame>,
) {
    val decodedBytes: Long get() = size.frameBytes * frames.size
    val animated: Boolean get() = frames.size > 1

    fun firstFrame() = DesktopApngPlan(bytes, sourceWidth, sourceHeight, size, sharedChunks, frames.take(1))

    /** Repackage one frame's compressed ranges, without copying/decompressing the other frames. */
    fun framePng(frame: DesktopApngFrame): ByteArray {
        val length = 8L + 25 + 12 + sharedChunks.sumOf { it.length.toLong() } +
            frame.data.sumOf { it.length.toLong() + 12 }
        require(length <= DesktopApngLimits.MAX_ENCODED_BYTES)
        val output = ByteBuffer.allocate(length.toInt())
        output.put(bytes, 0, 8)
        val header = bytes.copyOfRange(16, 29)
        ByteBuffer.wrap(header).putInt(frame.width).putInt(frame.height)
        fun chunk(type: Int, data: ByteArray, offset: Int, count: Int) {
            output.putInt(count)
            val crcStart = output.position()
            output.putInt(type).put(data, offset, count)
            val crc = CRC32().apply { update(output.array(), crcStart, count + 4) }
            output.putInt(crc.value.toInt())
        }
        chunk(IHDR, header, 0, header.size)
        for (range in sharedChunks) output.put(bytes, range.offset, range.length)
        for (range in frame.data) chunk(IDAT, bytes, range.offset, range.length)
        chunk(IEND, bytes, 0, 0)
        return output.array()
    }
}

/**
 * Skiko 0.9.37.4's PNG Codec has no APNG support or scaled PNG readPixels. The apng-core
 * parser is Kotlin-internal, and its public parse entrypoint eagerly composes every frame.
 * This small chunk reader only extracts PNG frames; Skia still does all pixel decoding.
 */
internal object DesktopApngDecoder {
    fun plan(bytes: ByteArray, width: Int, height: Int, animate: Boolean, animationBudget: Long): DesktopApngPlan {
        require(bytes.size in 33..DesktopApngLimits.MAX_ENCODED_BYTES)
        require(bytes.take(8) == listOf(137, 80, 78, 71, 13, 10, 26, 10).map { it.toByte() })
        require(uint(bytes, 8) == 13L && uint(bytes, 12) == IHDR.toLong())
        val sourceWidth = uint(bytes, 16)
        val sourceHeight = uint(bytes, 20)
        require(sourceWidth in 1..DesktopApngLimits.MAX_SOURCE_EDGE.toLong())
        require(sourceHeight in 1..DesktopApngLimits.MAX_SOURCE_EDGE.toLong())
        // PNG decoding needs one source-sized subframe. Never allocate an unbounded canvas.
        require(sourceWidth * sourceHeight <= DesktopApngLimits.MAX_SOURCE_PIXELS)
        val size = DesktopApngSize.fit(sourceWidth.toInt(), sourceHeight.toInt(), width, height)
        val frames = mutableListOf<DesktopApngFrame>()
        val shared = mutableListOf<DesktopPngRange>()
        val sharedTypes = mutableSetOf<Int>()
        var frame: DesktopApngFrame? = null
        var animatedPng = false
        var firstOnly = !animate
        var declaredFrames = 1L
        var sequence = 0L
        var sawIdat = false
        var ended = false
        var offset = 8
        var chunks = 0
        fun finishFrame() {
            frame?.let {
                require(it.data.isNotEmpty())
                frames += it
            }
            frame = null
        }
        while (offset <= bytes.size - 12) {
            require(++chunks <= DesktopApngLimits.MAX_CHUNKS)
            val length = uint(bytes, offset)
            require(length <= bytes.size.toLong() - offset - 12)
            val count = length.toInt()
            val type = uint(bytes, offset + 4).toInt()
            val start = offset + 8
            // Static consumers stop at the first animation frame, even for enormous animations.
            if (type == FCTL && frame != null && firstOnly) {
                finishFrame()
                break
            }
            val crc = CRC32().apply { update(bytes, offset + 4, count + 4) }
            require(crc.value == uint(bytes, start + count))
            when (type) {
                IHDR -> require(offset == 8 && count == 13)
                ACTL -> {
                    require(!animatedPng && !sawIdat && count == 8)
                    animatedPng = true
                    declaredFrames = uint(bytes, start)
                    require(declaredFrames > 0)
                    firstOnly = firstOnly || declaredFrames > DesktopApngLimits.MAX_ANIMATION_FRAMES ||
                        declaredFrames * size.frameBytes > animationBudget
                }
                FCTL -> {
                    require(animatedPng && count == 26)
                    finishFrame()
                    require(frames.size < declaredFrames && frames.size < DesktopApngLimits.MAX_ANIMATION_FRAMES)
                    require(uint(bytes, start) == sequence++)
                    val fw = uint(bytes, start + 4)
                    val fh = uint(bytes, start + 8)
                    val x = uint(bytes, start + 12)
                    val y = uint(bytes, start + 16)
                    require(fw > 0 && fh > 0 && x + fw <= sourceWidth && y + fh <= sourceHeight)
                    val numerator = ushort(bytes, start + 20)
                    val denominator = ushort(bytes, start + 22).let { if (it == 0) 100 else it }
                    val dispose = bytes[start + 24].toInt()
                    val blend = bytes[start + 25].toInt()
                    require(dispose in 0..2 && blend in 0..1)
                    frame = DesktopApngFrame(
                        fw.toInt(), fh.toInt(), x.toInt(), y.toInt(),
                        (1_000_000_000L * numerator / denominator).coerceAtLeast(10_000_000L),
                        dispose, blend,
                    )
                }
                IDAT -> {
                    if (!animatedPng && frame == null) {
                        frame = DesktopApngFrame(sourceWidth.toInt(), sourceHeight.toInt())
                    }
                    // An APNG may have a default PNG that is NOT its first animation frame.
                    frame?.let { current ->
                        require(frames.isEmpty() && current.width == sourceWidth.toInt() && current.height == sourceHeight.toInt())
                        current.data += DesktopPngRange(start, count)
                    }
                    sawIdat = true
                }
                FDAT -> {
                    require(animatedPng && sawIdat && count >= 4 && frame != null)
                    require(uint(bytes, start) == sequence++)
                    requireNotNull(frame).data += DesktopPngRange(start + 4, count - 4)
                }
                IEND -> {
                    require(count == 0)
                    finishFrame()
                    ended = true
                    break
                }
                PLTE, TRNS, GAMA, CHRM, SRGB -> {
                    require(!sawIdat && sharedTypes.add(type))
                    require(when (type) {
                        PLTE -> count in 3..768 && count % 3 == 0
                        TRNS -> count in 1..256
                        GAMA -> count == 4
                        CHRM -> count == 32
                        else -> count == 1
                    })
                    shared += DesktopPngRange(offset, count + 12)
                }
                else -> {
                    // Ignore ancillary text/ICC data: compressed metadata must not bypass pixel limits.
                    require(type and 0x20000000 != 0)
                }
            }
            offset += count + 12
        }
        require(frames.isNotEmpty())
        require(firstOnly || (ended && (!animatedPng || frames.size.toLong() == declaredFrames)))
        return DesktopApngPlan(bytes, sourceWidth.toInt(), sourceHeight.toInt(), size, shared, frames)
    }

    fun decode(plan: DesktopApngPlan, checkCancelled: () -> Unit = {}): DesktopApngFrames {
        val images = mutableListOf<Image>()
        try {
            Surface.makeRasterN32Premul(plan.size.width, plan.size.height).use { surface ->
                val canvas = surface.canvas // Borrowed from the surface; not a separately owned Canvas.
                canvas.clear(0)
                Paint().use { paint ->
                    plan.frames.forEachIndexed { index, frame ->
                        checkCancelled()
                        val hasNext = index < plan.frames.lastIndex
                        val previous = if (hasNext && frame.dispose == 2) surface.makeImageSnapshot() else null
                        try {
                            val rect = Rect.makeXYWH(
                                frame.x.toFloat() * plan.size.width / plan.sourceWidth,
                                frame.y.toFloat() * plan.size.height / plan.sourceHeight,
                                frame.width.toFloat() * plan.size.width / plan.sourceWidth,
                                frame.height.toFloat() * plan.size.height / plan.sourceHeight,
                            )
                            val png = plan.framePng(frame)
                            Data.makeFromBytes(png).use { data ->
                                Codec.makeFromData(data).use { codec ->
                                    require(codec.width == frame.width && codec.height == frame.height)
                                    Bitmap().use { bitmap ->
                                        check(bitmap.allocPixels(ImageInfo.makeN32Premul(frame.width, frame.height)))
                                        codec.readPixels(bitmap)
                                        bitmap.setImmutable()
                                        Image.makeFromBitmap(bitmap).use { image ->
                                            paint.blendMode = if (frame.blend == 0) BlendMode.SRC else BlendMode.SRC_OVER
                                            canvas.drawImageRect(image, imageBounds(image), rect, LINEAR, paint, true)
                                        }
                                    }
                                }
                            }
                            images += surface.makeImageSnapshot()
                            if (hasNext) when (frame.dispose) {
                                1 -> {
                                    paint.blendMode = BlendMode.CLEAR
                                    canvas.drawRect(rect, paint)
                                }
                                2 -> {
                                    paint.blendMode = BlendMode.SRC
                                    canvas.drawImage(checkNotNull(previous), 0f, 0f, paint)
                                }
                            }
                        } finally {
                            previous?.close()
                        }
                    }
                }
            }
            return DesktopApngFrames(plan.size, images, plan.frames.map { it.durationNanos }.toLongArray())
        } catch (failure: Throwable) {
            images.forEach { it.close() }
            throw failure
        }
    }
}

/** Owns immutable native Images, never Compose ImageBitmaps that can outlive a closed Bitmap. */
internal class DesktopApngFrames(
    val size: DesktopApngSize,
    private val images: List<Image>,
    private val durationsNanos: LongArray,
) : AutoCloseable {
    val frameCount: Int get() = images.size
    val decodedBytes: Long get() = size.frameBytes * images.size
    private val durationNanos = durationsNanos.sum()
    var isClosed: Boolean = false
        private set

    fun frameIndexAt(elapsedNanos: Long): Int {
        var time = elapsedNanos.coerceAtLeast(0) % durationNanos
        for (index in durationsNanos.indices) {
            if (time < durationsNanos[index]) return index
            time -= durationsNanos[index]
        }
        return 0
    }

    fun draw(canvas: Canvas, width: Float, height: Float, frame: Int): Boolean {
        if (isClosed || !width.isFinite() || !height.isFinite() || width <= 0f || height <= 0f) return false
        val image = images[frame.coerceIn(images.indices)]
        val scale = min(width / size.width, height / size.height)
        val w = size.width * scale
        val h = size.height * scale
        canvas.drawImageRect(image, imageBounds(image), Rect.makeXYWH((width - w) / 2, (height - h) / 2, w, h), LINEAR, null, true)
        return true
    }

    override fun close() {
        if (!isClosed) {
            isClosed = true
            images.forEach { it.close() }
        }
    }
}

private val LINEAR = FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE)
private fun imageBounds(image: Image) = Rect.makeWH(image.width.toFloat(), image.height.toFloat())
private fun uint(bytes: ByteArray, offset: Int): Long =
    ((bytes[offset].toLong() and 255) shl 24) or ((bytes[offset + 1].toLong() and 255) shl 16) or
        ((bytes[offset + 2].toLong() and 255) shl 8) or (bytes[offset + 3].toLong() and 255)
private fun ushort(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 255) shl 8) or (bytes[offset + 1].toInt() and 255)
private const val IHDR = 0x49484452
private const val IDAT = 0x49444154
private const val IEND = 0x49454e44
private const val ACTL = 0x6163544c
private const val FCTL = 0x6663544c
private const val FDAT = 0x66644154
private const val PLTE = 0x504c5445
private const val TRNS = 0x74524e53
private const val GAMA = 0x67414d41
private const val CHRM = 0x6348524d
private const val SRGB = 0x73524742
