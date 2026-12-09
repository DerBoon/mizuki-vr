package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Chat message/profile avatar.
 *
 * Default [playVideo] is **false** — LazyColumns must not mount N video players
 * (desktop libmpv aborts with queue_dtor; Android ExoPlayer janks scroll).
 * Pass [playVideo] = true only for a single focused avatar (member sheet / profile).
 */
@Composable
fun ChatDecoratedAvatar(
    avatarUrl: String?,
    frameUrl: String?,
    outerFrameUrl: String?,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 36.dp,
    contentDescription: String? = null,
    /** Used to warm frame cache for this chatter's ring frame. */
    userId: String? = null,
    playVideo: Boolean = false,
    /**
     * Chat message rows and profile sheets should animate equipped APNG rings.
     * Pass false only for very dense lists (e.g. comments) if scroll janks.
     */
    animateFrames: Boolean = true,
) {
    // Never key ShopFrameCache by userId alone — that freezes the first equipped
    // frame forever after the user swaps cosmetics. URL-keyed cache is enough.
    ProfileAvatar(
        url = avatarUrl,
        avatarSize = avatarSize,
        frameUrl = frameUrl,
        outerFrameUrl = outerFrameUrl,
        frameCacheKey = null,
        outerFrameCacheKey = null,
        modifier = modifier,
        contentDescription = contentDescription,
        playVideo = playVideo,
        animateFrames = animateFrames,
    )
}
