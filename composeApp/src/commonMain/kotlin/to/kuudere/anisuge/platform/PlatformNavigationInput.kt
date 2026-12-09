package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable

/** Keeps NavHost's automatic Back separate from the app's cleanup/history handlers on desktop. */
@Composable
internal expect fun PlatformNavigationRoot(content: @Composable () -> Unit)

/** Delivers desktop navigation only after platform modal layers have handled Back. */
@Composable
internal expect fun PlatformNavigationInput(onNavigation: (DesktopMouseNav) -> Unit)
