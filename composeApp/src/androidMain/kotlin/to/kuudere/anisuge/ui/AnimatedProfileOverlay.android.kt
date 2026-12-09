package com.r3ap3redit.anisurgex.ui

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import coil3.gif.GifDecoder
import coil3.request.ImageRequest
import coil3.request.allowHardware
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.r3ap3redit.anisurgex.data.services.AnimatedFrameBytesCache

@Composable
actual fun PlatformAnimatedProfileOverlay(
    url: String,
    modifier: Modifier,
    contentDescription: String?,
    isPlaying: Boolean,
) {
    if (isAnimatedFrameAssetUrl(url) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ApngImageDecoderOverlay(
            url = url,
            modifier = modifier,
            contentDescription = contentDescription,
            isPlaying = isPlaying,
        )
    } else if (isProfileApngUrl(url) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ApngImageDecoderOverlay(
            url = url,
            modifier = modifier,
            contentDescription = contentDescription,
            isPlaying = isPlaying,
        )
    } else if (!isPlaying) {
        // Static Coil decode — avoid continuous GIF animation work in lists.
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .decoderFactory(GifDecoder.Factory())
                .allowHardware(false)
                .build(),
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
@Composable
private fun ApngImageDecoderOverlay(
    url: String,
    modifier: Modifier,
    contentDescription: String?,
    cacheKey: String? = null,
    isPlaying: Boolean = true,
) {
    var drawable by remember(url, cacheKey) { mutableStateOf<Drawable?>(null) }

    androidx.compose.runtime.LaunchedEffect(url, cacheKey) {
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                // RAM first, then disk→RAM, then network — avoids blank ring on Settings re-entry.
                val bytes = AnimatedFrameBytesCache.peekMemory(url)
                    ?: AnimatedFrameBytesCache.promoteFromDisk(url)
                    ?: AnimatedFrameBytesCache.load(url, itemId = cacheKey)
                    ?: return@runCatching null
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(bytes))
            }.getOrNull()
        }
        drawable = decoded
    }

    DisposableEffect(drawable, isPlaying) {
        val anim = drawable as? AnimatedImageDrawable
        if (anim != null) {
            if (isPlaying) {
                anim.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                anim.start()
            } else {
                anim.stop()
            }
        }
        onDispose {
            (drawable as? AnimatedImageDrawable)?.stop()
        }
    }

    var imageViewRef by remember { mutableStateOf<ImageView?>(null) }

    DisposableEffect(drawable, imageViewRef) {
        onDispose {
            imageViewRef?.setImageDrawable(null)
        }
    }

    AndroidView(
        factory = { ctx ->
            val imageView = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                this.contentDescription = contentDescription
                isFocusable = false
                isFocusableInTouchMode = false
                imageViewRef = this
            }
            wrapNonFocusableForCompose(ctx, imageView)
        },
        update = { host ->
            val view = host.getChildAt(0) as? ImageView ?: return@AndroidView
            imageViewRef = view
            view.setImageDrawable(drawable)
        },
        onRelease = { clearFocusQuietly(view = it) },
        modifier = modifier,
    )
}
