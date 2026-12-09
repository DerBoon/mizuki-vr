package com.r3ap3redit.anisurgex.platform

import java.awt.AWTEvent
import java.awt.Canvas
import java.awt.Component
import java.awt.Dialog
import java.awt.Frame
import java.awt.Panel
import java.awt.Toolkit
import java.awt.event.ActionEvent
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import javax.swing.SwingUtilities
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopInputBridgeTest {
    private val isLinux = System.getProperty("os.name").orEmpty().lowercase().contains("linux")
    private val backButton = if (isLinux) 8 else 4
    private val forwardButton = if (isLinux) 9 else 5

    @Test
    fun sideButtonsMapOncePerPressReleaseClickSequence() = withWindow { window, child ->
        val actions = listOf(backButton, forwardButton).flatMap { button ->
            listOf(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED)
                .mapNotNull { id -> desktopMouseNavigation(mouseEvent(child, button, id), window) }
        }
        assertEquals(listOf(DesktopMouseNav.Back, DesktopMouseNav.Forward), actions)
    }

    @Test
    fun ignoresOtherButtonsMotionScrollingAndNonMouseEvents() = withWindow { window, child ->
        val ignoredButtons = if (isLinux) {
            listOf(MouseEvent.NOBUTTON, MouseEvent.BUTTON1, MouseEvent.BUTTON2, MouseEvent.BUTTON3, 4, 5, 6, 7)
        } else {
            listOf(MouseEvent.NOBUTTON, MouseEvent.BUTTON1, MouseEvent.BUTTON2, MouseEvent.BUTTON3, 6, 7)
        }
        for (button in ignoredButtons) {
            assertNull(desktopMouseNavigation(mouseEvent(child, button), window), "button=$button")
        }
        for (id in listOf(MouseEvent.MOUSE_MOVED, MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_ENTERED, MouseEvent.MOUSE_EXITED)) {
            assertNull(desktopMouseNavigation(mouseEvent(child, backButton, id), window), "id=$id")
        }
        val wheel = MouseWheelEvent(
            child, MouseEvent.MOUSE_WHEEL, 0L, 0, 0, 0, 0, false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1,
        )
        assertNull(desktopMouseNavigation(wheel, window))
        assertNull(desktopMouseNavigation(ActionEvent(child, ActionEvent.ACTION_PERFORMED, "ignored"), window))
    }

    @Test
    fun acceptsExactTargetWindowAndNestedChildSources() = withWindow { window, child ->
        assertEquals(DesktopMouseNav.Back, desktopMouseNavigation(mouseEvent(window, backButton), window))
        assertEquals(DesktopMouseNav.Forward, desktopMouseNavigation(mouseEvent(child, forwardButton), window))
    }

    @Test
    fun ignoresOtherWindowsOwnedDialogsAndDetachedSources() = withWindow { window, _ ->
        val other = TestWindow()
        val dialog = Dialog(window)
        try {
            val otherChild = Canvas().also { other.add(it) }
            val dialogChild = Canvas().also { dialog.add(it) }
            for (source in listOf(other, otherChild, dialog, dialogChild, Canvas())) {
                assertNull(desktopMouseNavigation(mouseEvent(source, backButton), window))
            }
            val nonComponentSource = mouseEvent(window, backButton).apply { setSource(Any()) }
            assertNull(desktopMouseNavigation(nonComponentSource, window))
        } finally {
            dialog.dispose()
            other.dispose()
        }
    }

    @Test
    fun ignoresConsumedEventsAndInactiveOrDisabledTargets() = withWindow { window, child ->
        val release = mouseEvent(child, backButton)
        assertEquals(DesktopMouseNav.Back, desktopMouseNavigation(release, window))

        window.active = false
        assertNull(desktopMouseNavigation(release, window))
        window.active = true
        window.isEnabled = false
        assertNull(desktopMouseNavigation(release, window))
        window.isEnabled = true
        assertEquals(DesktopMouseNav.Back, desktopMouseNavigation(release, window))

        release.consume()
        assertNull(desktopMouseNavigation(release, window))
    }

    @Test
    fun repeatedAttachmentSharesOneListenerAndEitherDisposerRemovesIt() = withWindow { window, child ->
        val actions = mutableListOf<DesktopMouseNav>()
        val toolkit = Toolkit.getDefaultToolkit()
        val initialCount = toolkit.getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).size
        val dispose = DesktopInputBridge.attach(window) { actions += it }
        try {
            val disposeAgain = DesktopInputBridge.attach(window) { actions += it }
            assertEquals(initialCount + 1, toolkit.getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).size)

            child.dispatchEvent(mouseEvent(child, backButton, MouseEvent.MOUSE_PRESSED))
            child.dispatchEvent(mouseEvent(child, backButton))
            child.dispatchEvent(mouseEvent(child, backButton, MouseEvent.MOUSE_CLICKED))
            child.dispatchEvent(mouseEvent(child, forwardButton))
            assertEquals(listOf(DesktopMouseNav.Back, DesktopMouseNav.Forward), actions)

            disposeAgain()
            disposeAgain()
            dispose()
            assertEquals(initialCount, toolkit.getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).size)
            child.dispatchEvent(mouseEvent(child, backButton))
            assertEquals(listOf(DesktopMouseNav.Back, DesktopMouseNav.Forward), actions)
        } finally {
            dispose()
        }
    }

    @Test
    fun staleDisposerCannotRemoveNewAttachment() = withWindow { window, child ->
        val actions = mutableListOf<DesktopMouseNav>()
        val toolkit = Toolkit.getDefaultToolkit()
        val initialCount = toolkit.getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).size
        val staleDispose = DesktopInputBridge.attach(window) { actions += it }
        staleDispose()

        val dispose = DesktopInputBridge.attach(window) { actions += it }
        try {
            staleDispose()
            assertEquals(initialCount + 1, toolkit.getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).size)
            child.dispatchEvent(mouseEvent(child, forwardButton))
            assertEquals(listOf(DesktopMouseNav.Forward), actions)
        } finally {
            dispose()
        }
        assertEquals(initialCount, toolkit.getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).size)
    }

    @Test
    fun mouseAndExplicitRequestsUseExistingEventsFlow() = runBlocking {
        val actions = async(start = CoroutineStart.UNDISPATCHED) {
            DesktopInputBridge.events.take(2).toList()
        }
        try {
            withWindow { window, child ->
                val dispose = DesktopInputBridge.attach(window)
                try {
                    child.dispatchEvent(mouseEvent(child, backButton))
                } finally {
                    dispose()
                }
            }
            assertTrue(DesktopInputBridge.requestNavigation(DesktopMouseNav.Forward))
            assertEquals(
                listOf(DesktopMouseNav.Back, DesktopMouseNav.Forward),
                withTimeout(5_000) { actions.await() },
            )
        } finally {
            actions.cancel()
        }
    }

    private fun withWindow(block: (TestWindow, Canvas) -> Unit) {
        SwingUtilities.invokeAndWait {
            val window = TestWindow()
            try {
                val child = Canvas()
                window.add(Panel().apply { add(child) })
                block(window, child)
            } finally {
                window.dispose()
            }
        }
    }

    private class TestWindow : Frame() {
        var active = true
        override fun isActive(): Boolean = active
    }

    // Synthetic side buttons must not depend on the test machine's physical button count.
    private fun mouseEvent(
        source: Component,
        reportedButton: Int,
        id: Int = MouseEvent.MOUSE_RELEASED,
    ): MouseEvent = object : MouseEvent(source, id, 0L, 0, 0, 0, 1, false, MouseEvent.NOBUTTON) {
        override fun getButton(): Int = reportedButton
    }
}
