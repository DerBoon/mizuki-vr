package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable

/**
 * Platform file picker for external softsubs (.ass / .ssa / .srt / .vtt).
 * Returns a launcher; invoke it to open the system picker.
 * [onPicked] receives a playable path (filesystem or content://) and a display name.
 */
@Composable
expect fun rememberSubtitleFilePicker(
    onPicked: (path: String, displayName: String) -> Unit,
): () -> Unit
