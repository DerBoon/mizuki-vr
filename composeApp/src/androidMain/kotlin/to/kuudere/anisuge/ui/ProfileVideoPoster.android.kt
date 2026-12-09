package com.r3ap3redit.anisurgex.ui

import androidx.core.graphics.scale
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun ProfileVideoPoster(
    url: String,
    modifier: Modifier,
    contentDescription: String?,
) {
    var bitmap by remember(url) { mutableStateOf(VideoPosterCache.peek(url)) }

    LaunchedEffect(url) {
        if (bitmap != null) return@LaunchedEffect
        bitmap = VideoPosterCache.load(url)
    }

    val frame = bitmap
    if (frame != null) {
        Image(
            bitmap = frame.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        // Neutral fill while the first frame is extracted — never Person icon / ExoPlayer.
        Box(modifier.background(Color(0xFF2A2A2A)))
    }
}

private object VideoPosterCache {
    private const val MAX_ENTRIES = 48
    private val cache = object : LruCache<String, Bitmap>(MAX_ENTRIES) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    fun peek(url: String): Bitmap? = synchronized(cache) { cache.get(url) }

    suspend fun load(url: String): Bitmap? = withContext(Dispatchers.IO) {
        synchronized(cache) { cache.get(url) }?.let { return@withContext it }
        val frame = runCatching {
            MediaMetadataRetriever().use { retriever ->
                retriever.setDataSource(url, HashMap())
                retriever.getFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                )
            }
        }.getOrNull() ?: return@withContext null
        // Downscale for chat-size avatars to keep memory low.
        val scaled = if (frame.width > 256 || frame.height > 256) {
            val scale = 256f / maxOf(frame.width, frame.height)
            val w = (frame.width * scale).toInt().coerceAtLeast(1)
            val h = (frame.height * scale).toInt().coerceAtLeast(1)
            (frame).scale(w, h, true).also {
                if (it !== frame) frame.recycle()
            }
        } else {
            frame
        }
        synchronized(cache) { cache.put(url, scaled) }
        scaled
    }
}

private inline fun <T> MediaMetadataRetriever.use(block: (MediaMetadataRetriever) -> T): T {
    try {
        return block(this)
    } finally {
        runCatching { release() }
    }
}
