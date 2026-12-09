package com.r3ap3redit.anisurgex.platform

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/** Called after Compose's focused controls have had first refusal. */
internal class DesktopKeyNavigation {
    private val pressed = mutableSetOf<Key>()

    fun handle(event: KeyEvent, dispatch: (DesktopMouseNav) -> Boolean): Boolean {
        if (event.type == KeyEventType.KeyUp) return pressed.remove(event.key)
        if (event.type != KeyEventType.KeyDown) return false
        if (event.isCtrlPressed || event.isMetaPressed || event.isShiftPressed) return false
        val action = when {
            event.key == Key.Escape && !event.isAltPressed -> DesktopMouseNav.Back
            event.key == Key.DirectionLeft && event.isAltPressed -> DesktopMouseNav.Back
            event.key == Key.DirectionRight && event.isAltPressed -> DesktopMouseNav.Forward
            else -> return false
        }
        if (!pressed.add(event.key)) return true
        return dispatch(action)
    }

    fun reset() = pressed.clear()
}
