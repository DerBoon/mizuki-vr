package com.r3ap3redit.anisurgex.platform

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(androidx.compose.ui.InternalComposeUiApi::class)
class DesktopKeyNavigationTest {
    @Test
    fun altArrowsNavigateOncePerPhysicalPress() {
        val input = DesktopKeyNavigation()
        val actions = mutableListOf<DesktopMouseNav>()
        val down = KeyEvent(Key.DirectionLeft, KeyEventType.KeyDown, isAltPressed = true)
        assertTrue(input.handle(down, actions::add))
        assertTrue(input.handle(down, actions::add))
        assertTrue(input.handle(KeyEvent(Key.DirectionLeft, KeyEventType.KeyUp), actions::add))
        assertEquals(listOf(DesktopMouseNav.Back), actions)
        input.handle(KeyEvent(Key.DirectionRight, KeyEventType.KeyDown, isAltPressed = true), actions::add)
        input.handle(KeyEvent(Key.DirectionRight, KeyEventType.KeyUp), actions::add)
        assertEquals(listOf(DesktopMouseNav.Back, DesktopMouseNav.Forward), actions)
    }

    @Test
    fun normalArrowsAndTypingAreLeftToCompose() {
        val input = DesktopKeyNavigation()
        val actions = mutableListOf<DesktopMouseNav>()
        listOf(Key.DirectionLeft, Key.DirectionRight, Key.DirectionDown, Key.DirectionUp, Key.Enter, Key.Tab, Key.A, Key.F11)
            .forEach { assertFalse(input.handle(KeyEvent(it, KeyEventType.KeyDown), actions::add)) }
        assertFalse(input.handle(KeyEvent(Key.DirectionLeft, KeyEventType.KeyDown, isCtrlPressed = true), actions::add))
        assertTrue(actions.isEmpty())
    }

    @Test
    fun losingWindowFocusClearsHeldKeys() {
        val input = DesktopKeyNavigation()
        val actions = mutableListOf<DesktopMouseNav>()
        val escape = KeyEvent(Key.Escape, KeyEventType.KeyDown)
        input.handle(escape, actions::add)
        input.reset()
        input.handle(escape, actions::add)
        assertEquals(listOf(DesktopMouseNav.Back, DesktopMouseNav.Back), actions)
    }
}
