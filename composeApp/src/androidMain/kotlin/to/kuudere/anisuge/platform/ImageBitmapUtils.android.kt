package com.r3ap3redit.anisurgex.platform

import androidx.core.graphics.scale
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    return bitmap.asImageBitmap()
}

actual fun cropSquareBitmap(
    source: ImageBitmap,
    left: Int,
    top: Int,
    size: Int,
): ImageBitmap {
    val pixels = IntArray(source.width * source.height)
    source.readPixels(pixels)
    val target = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            val sx = (left + x).coerceIn(0, source.width - 1)
            val sy = (top + y).coerceIn(0, source.height - 1)
            target[y * size + x] = pixels[sy * source.width + sx]
        }
    }
    val bmp = androidx.core.graphics.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bmp.setPixels(target, 0, size, 0, 0, size, size)
    return bmp.asImageBitmap()
}

private fun imageBitmapToAndroidBitmap(bitmap: ImageBitmap): Bitmap {
    val androidBitmap = androidx.core.graphics.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val buffer = IntArray(bitmap.width * bitmap.height)
    bitmap.readPixels(buffer)
    androidBitmap.setPixels(buffer, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return androidBitmap
}

actual fun encodeJpeg(bitmap: ImageBitmap, quality: Int): ByteArray? {
    val androidBitmap = imageBitmapToAndroidBitmap(bitmap)
    return ByteArrayOutputStream().use { stream ->
        if (!androidBitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), stream)) {
            return null
        }
        stream.toByteArray()
    }
}

actual fun encodeWebP(bitmap: ImageBitmap, quality: Int): ByteArray? {
    val androidBitmap = imageBitmapToAndroidBitmap(bitmap)
    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
    }
    return ByteArrayOutputStream().use { stream ->
        if (!androidBitmap.compress(format, quality.coerceIn(0, 100), stream)) {
            return null
        }
        stream.toByteArray()
    }
}

actual fun scaleImageBitmapToMaxDim(source: ImageBitmap, maxDim: Int): ImageBitmap {
    if (maxDim <= 0) return source
    val maxSide = maxOf(source.width, source.height)
    if (maxSide <= maxDim) return source
    val scale = maxDim.toFloat() / maxSide.toFloat()
    val nw = (source.width * scale).toInt().coerceAtLeast(1)
    val nh = (source.height * scale).toInt().coerceAtLeast(1)
    val androidBitmap = imageBitmapToAndroidBitmap(source)
    val scaled = (androidBitmap).scale(nw, nh, true)
    return scaled.asImageBitmap()
}
