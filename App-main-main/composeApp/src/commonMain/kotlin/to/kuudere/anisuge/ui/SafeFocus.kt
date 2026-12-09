package com.r3ap3redit.anisurgex.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Safe focus helpers for Compose on Android.
 *
 * Requesting focus while a focused node is being removed (navigation, mode switch,
 * sheet dismiss) can throw Compose's internal
 * "pending composition has not been applied" during ViewGroup.removeView.
 */
fun FocusRequester.safeRequestFocus(): Boolean =
    runCatching { requestFocus() }.getOrDefault(false)

fun FocusManager.safeClearFocus(force: Boolean = true) {
    runCatching { clearFocus(force = force) }
}

/**
 * Request focus after the next frames so the [FocusRequester] node is attached.
 * Cancels cleanly if the caller leaves composition.
 */
@Composable
fun SafeRequestFocusEffect(
    key: Any?,
    enabled: Boolean = true,
    delayMs: Long = 64,
    requester: FocusRequester,
) {
    LaunchedEffect(key, enabled) {
        if (!enabled) return@LaunchedEffect
        delay(delayMs)
        if (!isActive) return@LaunchedEffect
        requester.safeRequestFocus()
    }
}

/** Clear platform/Compose focus before tearing down screens with text fields. */
@Composable
fun rememberSafeFocusClear(): () -> Unit {
    val focusManager = LocalFocusManager.current
    return { focusManager.safeClearFocus(force = true) }
}
