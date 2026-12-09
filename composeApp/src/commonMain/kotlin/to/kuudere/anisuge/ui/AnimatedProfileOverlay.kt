package com.r3ap3redit.anisurgex.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil3.compose.AsyncImage

/** APNG/GIF frame overlay (inner ring or outer aura) for chat avatars. */
@Composable
fun AnimatedProfileOverlay(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    cacheKey: String? = null,
    /** When false, show a static first frame (message lists / scroll). */
    isPlaying: Boolean = true,
) {
    val resolved = resolveProfileMediaUrl(url) ?: return
    if (isAnimatedFrameAssetUrl(resolved)) {
        AnimatedFrameUrlPreview(
            url = resolved,
            cacheKey = cacheKey,
            modifier = modifier,
            contentDescription = contentDescription,
            isPlaying = isPlaying,
        )
    } else if (isAnimatedProfileOverlayUrl(resolved)) {
        PlatformAnimatedProfileOverlay(
            url = resolved,
            modifier = modifier,
            contentDescription = contentDescription,
            isPlaying = isPlaying,
        )
    } else {
        AsyncImage(
            model = resolved,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

@Composable
expect fun PlatformAnimatedProfileOverlay(
    url: String,
    modifier: Modifier,
    contentDescription: String?,
    isPlaying: Boolean = true,
)
