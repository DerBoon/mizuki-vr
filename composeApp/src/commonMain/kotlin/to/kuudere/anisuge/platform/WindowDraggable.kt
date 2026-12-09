package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun DraggableWindowArea(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
)

/**
 * Desktop frameless window chrome (− □ ×). No-op on Android/iOS.
 *
 * @param flat When true, render icon-only controls without the dark pill background.
 *   Use on video player overlays so chrome doesn't look like a separate “window tab”
 *   stacked on the black gradient bar.
 * @param force When true, always draw even if [LocalDesktopFixedChromeActive] is set
 *   (used by the global fixed overlay itself).
 */
@Composable
expect fun WindowManagementButtons(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    flat: Boolean = false,
    force: Boolean = false,
)
