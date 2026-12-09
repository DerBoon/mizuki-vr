package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable

@Composable
internal actual fun PlatformNavigationRoot(content: @Composable () -> Unit) = content()

@Composable
internal actual fun PlatformNavigationInput(onNavigation: (DesktopMouseNav) -> Unit) = Unit
