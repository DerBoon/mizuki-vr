package com.r3ap3redit.anisurgex.screens.splash

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import com.r3ap3redit.anisurgex.player.rememberVideoPlayerState

@Composable
actual fun SplashVideoBackground(onVideoFinished: () -> Unit) {
    val resourcePath = "composeResources/anisurge.composeapp.generated.resources/drawable/splash.mp4"

    val playerState = rememberVideoPlayerState(
        url          = resourcePath,
        muted        = true,
        loop         = false,
        showControls = false,
        enableSubs   = false,
        hwdec        = "auto",
        autoPlay     = true,
    )

    VideoPlayerSurface(
        state      = playerState,
        modifier   = Modifier.fillMaxSize(),
        onFinished = { onVideoFinished() },
    )
}
