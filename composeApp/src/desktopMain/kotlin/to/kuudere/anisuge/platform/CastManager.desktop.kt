package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberCastManager(): CastManager = remember {
    CastManager(
        isAvailable = false,
        showDevicePicker = {},
        castMedia = {},
        play = {},
        pause = {},
        seek = {},
        stop = {},
        disconnect = {},
        state = { CastSessionState() },
    )
}
