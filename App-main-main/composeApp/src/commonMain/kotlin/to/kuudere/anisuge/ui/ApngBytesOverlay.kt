package com.r3ap3redit.anisurgex.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Renders animated PNG bytes (APNG) as an overlay — used for bundled chat frame tests. */
@Composable
expect fun ApngBytesOverlay(
    bytes: ByteArray,
    modifier: Modifier,
    /** When false, holds the first frame (list scroll) instead of looping every composition frame. */
    isPlaying: Boolean = true,
)
