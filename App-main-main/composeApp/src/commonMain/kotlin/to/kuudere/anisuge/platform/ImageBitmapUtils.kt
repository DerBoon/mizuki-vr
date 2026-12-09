package com.r3ap3redit.anisurgex.platform

import androidx.compose.ui.graphics.ImageBitmap

expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?

expect fun encodeJpeg(bitmap: ImageBitmap, quality: Int = 88): ByteArray?

/** Lossy WebP encode. [quality] is 0–100 (higher = larger/better). */
expect fun encodeWebP(bitmap: ImageBitmap, quality: Int = 80): ByteArray?

/** Downscale so the longest side is at most [maxDim] (no-op if already smaller). */
expect fun scaleImageBitmapToMaxDim(source: ImageBitmap, maxDim: Int): ImageBitmap

expect fun cropSquareBitmap(
    source: ImageBitmap,
    left: Int,
    top: Int,
    size: Int,
): ImageBitmap
