package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.InternalComposeApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.findDefaultNavigationEventDispatcherOwner
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo

@OptIn(androidx.compose.ui.InternalComposeUiApi::class)
@Composable
internal actual fun PlatformNavigationRoot(content: @Composable () -> Unit) {
    // NavHost's compatibility handler must not bypass progress cleanup or forward history.
    // Dialog/Popup use the window's default dispatcher, not this compatibility local.
    val owner = remember {
        object : androidx.navigationevent.NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = NavigationEventDispatcher()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.navigationEventDispatcher.dispose() }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.backhandler.LocalCompatNavigationEventDispatcherOwner provides owner,
    ) { content() }
}

/** A unique history marker distinguishes the app fallback from a mounted modal handler. */
internal class AppNavigationInfo : NavigationEventInfo()

@OptIn(InternalComposeApi::class)
@Composable
internal actual fun PlatformNavigationInput(onNavigation: (DesktopMouseNav) -> Unit) {
    val onNavigationNow by rememberUpdatedState(onNavigation)
    val dispatcher = findDefaultNavigationEventDispatcherOwner()?.navigationEventDispatcher
    val input = remember(dispatcher) { DirectNavigationEventInput() }
    val appInfo = remember(dispatcher) { AppNavigationInfo() }
    DisposableEffect(dispatcher, input) {
        val fallback = object : NavigationEventHandler<AppNavigationInfo>(appInfo, true, false) {
            override fun onBackCompleted() { onNavigationNow(DesktopMouseNav.Back) }
        }
        dispatcher?.addHandler(fallback, NavigationEventDispatcher.PRIORITY_DEFAULT)
        dispatcher?.addInput(input)
        onDispose {
            dispatcher?.removeInput(input)
            fallback.remove()
        }
    }
    LaunchedEffect(dispatcher, input) {
        DesktopInputBridge.events.collect { action ->
            if (dispatcher == null) {
                onNavigationNow(action)
            } else if (action == DesktopMouseNav.Back) {
                input.backCompleted()
            } else {
                val history = dispatcher.history.value
                if (history.mergedHistory.getOrNull(history.currentIndex) === appInfo) {
                    onNavigationNow(action)
                }
            }
        }
    }
}
