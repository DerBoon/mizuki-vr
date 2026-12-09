package com.r3ap3redit.anisurgex.screens.splash

import androidx.compose.runtime.Composable

@Composable
actual fun SplashVideoBackground(onVideoFinished: () -> Unit) {
    // iOS: skip splash video, go straight to app
    onVideoFinished()
}
