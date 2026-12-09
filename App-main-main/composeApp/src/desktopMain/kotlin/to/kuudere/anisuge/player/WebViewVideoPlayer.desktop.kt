package com.r3ap3redit.anisurgex.player

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier

/**
 * Desktop actual for WebViewVideoPlayerSurface.
 * Delegates directly to VideoPlayerSurface (LibMpv) for native in-app playback on Compose Desktop.
 */
@Composable
actual fun WebViewVideoPlayerSurface(
    embedUrl: String,
    state: VideoPlayerState,
    modifier: Modifier,
    headers: Map<String, String>?,
    onFinished: (() -> Unit)?,
) {
    LaunchedEffect(embedUrl) {
        state.isBuffering = false
        state.isPlaying = true
        state.error = null
        state.hasLoadedMedia = true
    }

    VideoPlayerSurface(
        state = state,
        modifier = modifier.fillMaxSize(),
        onFinished = onFinished,
    )
}
