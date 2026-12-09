package com.r3ap3redit.anisurgex.platform

import java.awt.AWTEvent
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

object DesktopInputBridge {
    private val _events = MutableSharedFlow<DesktopMouseNav>(extraBufferCapacity = 8)
    val events: SharedFlow<DesktopMouseNav> = _events
    private val listeners = mutableMapOf<Window, AWTEventListener>()

    fun requestNavigation(action: DesktopMouseNav): Boolean = _events.tryEmit(action)

    /** Repeated attaches share one listener; either disposer removes it and is safe to call again. */
    fun attach(window: Window): () -> Unit = attach(window) { requestNavigation(it) }

    internal fun attach(window: Window, onNavigation: (DesktopMouseNav) -> Unit): () -> Unit {
        val toolkit = Toolkit.getDefaultToolkit()
        val listener = synchronized(listeners) {
            listeners.getOrPut(window) {
                object : AWTEventListener {
                    override fun eventDispatched(event: AWTEvent) {
                        synchronized(listeners) {
                            if (listeners[window] === this) {
                                desktopMouseNavigation(event, window)?.let(onNavigation)
                            }
                        }
                    }
                }.also { toolkit.addAWTEventListener(it, AWTEvent.MOUSE_EVENT_MASK) }
            }
        }
        return {
            synchronized(listeners) {
                if (listeners[window] === listener) {
                    toolkit.removeAWTEventListener(listener)
                    listeners.remove(window)
                }
            }
        }
    }
}

internal fun desktopMouseNavigation(event: AWTEvent, window: Window): DesktopMouseNav? {
    if (event is java.awt.event.MouseWheelEvent) return null
    if (event !is MouseEvent || event.id != MouseEvent.MOUSE_RELEASED || event.isConsumed) return null
    if (!window.isActive || !window.isEnabled) return null

    val source = event.component ?: return null
    val sourceWindow = source as? Window ?: SwingUtilities.getWindowAncestor(source)
    if (sourceWindow !== window) return null

    val isLinux = System.getProperty("os.name").orEmpty().lowercase().contains("linux")
    return if (isLinux) {
        // On Linux / X11: 4=Wheel Up, 5=Wheel Down, 6=Wheel Left, 7=Wheel Right.
        // Side buttons (thumb back/forward) are 8 and 9.
        when (event.button) {
            8 -> DesktopMouseNav.Back
            9 -> DesktopMouseNav.Forward
            else -> null
        }
    } else {
        // On Windows: 4=XBUTTON1 (Back), 5=XBUTTON2 (Forward).
        when (event.button) {
            4 -> DesktopMouseNav.Back
            5 -> DesktopMouseNav.Forward
            else -> null
        }
    }
}
