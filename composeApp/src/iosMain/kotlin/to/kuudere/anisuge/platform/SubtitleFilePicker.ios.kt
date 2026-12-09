package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberSubtitleFilePicker(
    onPicked: (path: String, displayName: String) -> Unit,
): () -> Unit {
    // iOS subtitle import not wired yet — no-op launcher.
    return remember { { } }
}
