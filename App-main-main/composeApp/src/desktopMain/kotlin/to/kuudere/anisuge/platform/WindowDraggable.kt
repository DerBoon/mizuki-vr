package com.r3ap3redit.anisurgex.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.zIndex
import java.awt.EventQueue
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Rectangle
import java.awt.Window as AwtWindow

val LocalWindowScope = staticCompositionLocalOf<WindowScope> {
    error("LocalWindowScope not provided")
}

/** Last floating (normal) bounds so restore after maximize is reliable. */
private var savedFloatingBounds: Rectangle? = null

/**
 * True when we maximized via work-area bounds without Compose [WindowPlacement.Maximized].
 * Compose Maximized + AWT MAXIMIZED_BOTH fight on Windows/Wine (wrong size, console strip).
 */
private var workAreaMaximized: Boolean = false

private fun AwtWindow.asFrame(): Frame? = this as? Frame

private fun isWindowsOs(): Boolean =
    System.getProperty("os.name").orEmpty().lowercase().contains("win")

/**
 * Screen work area (full display bounds minus taskbar/dock insets).
 *
 * Prefer the [window]'s current [java.awt.GraphicsConfiguration] so multi-monitor
 * and Windows per-monitor DPI don't maximize onto the wrong screen or offset
 * the frame to the right of the usable area.
 */
private fun workAreaBounds(window: AwtWindow? = null): Rectangle {
    val gc = try {
        window?.graphicsConfiguration
    } catch (_: Exception) {
        null
    } ?: GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration

    val screen = gc.bounds
    val insets = try {
        java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
    } catch (_: Exception) {
        java.awt.Insets(0, 0, 0, 0)
    }
    // Guard against bogus insets (some hosts report full-screen insets under DPI).
    val left = insets.left.coerceIn(0, screen.width / 4)
    val right = insets.right.coerceIn(0, screen.width / 4)
    val top = insets.top.coerceIn(0, screen.height / 4)
    val bottom = insets.bottom.coerceIn(0, screen.height / 4)
    return Rectangle(
        screen.x + left,
        screen.y + top,
        (screen.width - left - right).coerceAtLeast(400),
        (screen.height - top - bottom).coerceAtLeast(300),
    )
}

/** Center a floating window on the monitor that contains [window] (or primary). */
internal fun centerWindowOnScreen(window: AwtWindow, width: Int = window.width, height: Int = window.height) {
    val area = workAreaBounds(window)
    val w = width.coerceAtLeast(400).coerceAtMost(area.width)
    val h = height.coerceAtLeast(300).coerceAtMost(area.height)
    val x = area.x + (area.width - w) / 2
    val y = area.y + (area.height - h) / 2
    try {
        window.setBounds(x, y, w, h)
        window.revalidate()
    } catch (_: Exception) {
    }
}

/**
 * Force a normal floating start size (not work-area "max"). Call once at app launch.
 * Using the current [window] size after a maximized first frame would re-apply full-screen.
 */
internal fun forceInitialFloatingWindow(
    window: AwtWindow,
    windowState: WindowState,
    preferredWidth: Int = 1280,
    preferredHeight: Int = 800,
) {
    workAreaMaximized = false
    windowState.placement = WindowPlacement.Floating
    windowState.isMinimized = false
    val frame = window.asFrame()
    try {
        if (frame != null) {
            frame.extendedState = Frame.NORMAL
        }
    } catch (_: Exception) {
    }
    val area = workAreaBounds(window)
    // Cap start size so we never open as a full work-area pseudo-maximize.
    val maxW = (area.width * 0.88).toInt().coerceAtLeast(800)
    val maxH = (area.height * 0.88).toInt().coerceAtLeast(600)
    val w = preferredWidth.coerceIn(800, maxW.coerceAtMost(area.width))
    val h = preferredHeight.coerceIn(600, maxH.coerceAtMost(area.height))
    val x = area.x + (area.width - w) / 2
    val y = area.y + (area.height - h) / 2
    val bounds = Rectangle(x, y, w, h)
    savedFloatingBounds = bounds
    try {
        EventQueue.invokeLater {
            try {
                frame?.extendedState = Frame.NORMAL
                window.setBounds(bounds)
                window.revalidate()
                // Second pass after Compose applies its own size
                EventQueue.invokeLater {
                    try {
                        frame?.extendedState = Frame.NORMAL
                        workAreaMaximized = false
                        windowState.placement = WindowPlacement.Floating
                        window.setBounds(bounds)
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
            }
        }
    } catch (_: Exception) {
        try {
            window.setBounds(bounds)
        } catch (_: Exception) {
        }
    }
}

/** True if the window is maximized via Compose placement *or* AWT extended state *or* work-area max. */
internal fun isWindowMaximized(window: AwtWindow, windowState: WindowState): Boolean {
    if (workAreaMaximized) return true
    if (windowState.placement == WindowPlacement.Maximized) return true
    if (windowState.placement == WindowPlacement.Fullscreen) return true
    val frame = window.asFrame() ?: return false
    return (frame.extendedState and Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH
}

internal fun saveFloatingBounds(window: AwtWindow) {
    // Don't save fullscreen/maximized as "floating"
    if (workAreaMaximized) return
    val frame = window.asFrame()
    if (frame != null && (frame.extendedState and Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH) {
        return
    }
    if (windowStatePlacementIsMax(window)) return
    if (window.width > 0 && window.height > 0) {
        savedFloatingBounds = Rectangle(window.x, window.y, window.width, window.height)
    }
}

private fun windowStatePlacementIsMax(window: AwtWindow): Boolean {
    // Best-effort: if already work-area sized, don't overwrite floating snapshot
    val wa = workAreaBounds(window)
    return window.width >= wa.width - 8 &&
        window.height >= wa.height - 8 &&
        kotlin.math.abs(window.x - wa.x) <= 8 &&
        kotlin.math.abs(window.y - wa.y) <= 8
}

/**
 * Restore to a normal floating window. Uses AWT + Compose state so WMs don't leave
 * placement=Maximized while the frame is already free-floating.
 */
internal fun restoreFloatingWindow(window: AwtWindow, windowState: WindowState) {
    val frame = window.asFrame()
    val bounds = savedFloatingBounds
    workAreaMaximized = false
    try {
        if (frame != null) {
            // Clear iconified + maximized bits
            frame.extendedState = Frame.NORMAL
        }
    } catch (_: Exception) {
    }
    // Always Floating — never leave Compose "Maximized" stuck (fights AWT bounds).
    windowState.placement = WindowPlacement.Floating
    windowState.isMinimized = false
    val target = if (bounds != null && bounds.width > 200 && bounds.height > 150) {
        bounds
    } else {
        // Fallback: centered 1280×800 on the current monitor work area
        val area = workAreaBounds(window)
        val w = 1280.coerceAtMost(area.width)
        val h = 800.coerceAtMost(area.height)
        Rectangle(
            area.x + (area.width - w) / 2,
            area.y + (area.height - h) / 2,
            w,
            h,
        )
    }
    try {
        EventQueue.invokeLater {
            try {
                if (frame != null) frame.extendedState = Frame.NORMAL
                window.setBounds(target)
                window.revalidate()
            } catch (_: Exception) {
            }
        }
    } catch (_: Exception) {
        try {
            window.setBounds(target)
        } catch (_: Exception) {
        }
    }
}

/**
 * Maximize for undecorated frames.
 *
 * Windows / Wine: do **not** set Compose [WindowPlacement.Maximized] — it desyncs size
 * with the host WM (partial screen + console strip). Instead fill the monitor work area
 * with explicit bounds and keep placement Floating, tracking [workAreaMaximized].
 *
 * Linux: work-area bounds + MAXIMIZED_BOTH (WM-friendly for undecorated frames).
 */
internal fun maximizeWindow(window: AwtWindow, windowState: WindowState) {
    saveFloatingBounds(window)
    // Exit player/Compose fullscreen first — max on top of Fullscreen desyncs chrome.
    if (windowState.placement == WindowPlacement.Fullscreen) {
        windowState.placement = WindowPlacement.Floating
    }
    windowState.isMinimized = false
    val frame = window.asFrame()
    // Use the monitor the window is currently on (fixes multi-monitor + DPI offset-to-right).
    val area = workAreaBounds(window)
    try {
        if (frame != null) {
            // Un-iconify if needed
            if ((frame.extendedState and Frame.ICONIFIED) != 0) {
                frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
            }
        }

        // Always keep Compose placement Floating — Maximized desyncs size with AWT/DWM.
        workAreaMaximized = true
        windowState.placement = WindowPlacement.Floating

        if (isWindowsOs()) {
            // Explicit work-area bounds for the *current* GC. Avoid MAXIMIZED_BOTH on
            // undecorated frames (DWM/Wine often leave a strip or wrong offset).
            EventQueue.invokeLater {
                try {
                    frame?.extendedState = Frame.NORMAL
                    // Re-query after EDT hop — GC may update after NORMAL.
                    val live = workAreaBounds(window)
                    window.setBounds(live)
                    window.revalidate()
                    EventQueue.invokeLater {
                        try {
                            window.setBounds(workAreaBounds(window))
                        } catch (_: Exception) {
                        }
                    }
                } catch (_: Exception) {
                }
            }
        } else {
            try {
                frame?.extendedState = Frame.MAXIMIZED_BOTH
            } catch (_: Exception) {
            }
            try {
                window.setBounds(area)
            } catch (_: Exception) {
            }
        }
    } catch (_: Exception) {
        try {
            window.setBounds(workAreaBounds(window))
            workAreaMaximized = true
            windowState.placement = WindowPlacement.Floating
        } catch (_: Exception) {
        }
    }
}

internal fun minimizeWindow(window: AwtWindow, windowState: WindowState) {
    // Remember whether we were work-area-max so taskbar restore can re-max if desired.
    // Still iconify — OR'ing ICONIFIED onto a NORMAL frame that is only *visually*
    // maximized (workAreaMaximized) is the reliable path for undecorated Windows.
    windowState.isMinimized = true
    val frame = window.asFrame() ?: return
    try {
        EventQueue.invokeLater {
            try {
                if (isWindowsOs()) {
                    // Undecorated + pure setBounds "max" often ignores ICONIFIED unless
                    // we set the state explicitly (not only OR). Compose then mirrors.
                    frame.extendedState = Frame.ICONIFIED
                    @Suppress("DEPRECATION")
                    try {
                        frame.state = Frame.ICONIFIED
                    } catch (_: Exception) {
                    }
                    // Ensure the peer actually hides to the taskbar
                    try {
                        if (frame.isVisible) {
                            // no-op visibility — extendedState owns minimize
                        }
                    } catch (_: Exception) {
                    }
                } else {
                    val state = frame.extendedState
                    frame.extendedState = state or Frame.ICONIFIED
                }
                windowState.isMinimized = true
            } catch (_: Exception) {
                windowState.isMinimized = true
            }
        }
    } catch (_: Exception) {
        windowState.isMinimized = true
    }
}

internal fun toggleMaximizeWindow(window: AwtWindow, windowState: WindowState) {
    if (isWindowMaximized(window, windowState)) {
        restoreFloatingWindow(window, windowState)
    } else {
        maximizeWindow(window, windowState)
    }
}

@Composable
actual fun DraggableWindowArea(
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val window = LocalWindowScope.current.window
    val windowState = LocalWindowState.current
    var dragStartPoint by remember { mutableStateOf<Point?>(null) }

    Box(
        modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { _ ->
                    // If still "maximized" in state but user starts dragging, snap out of
                    // maximize first so free-move matches actual window mode.
                    if (isWindowMaximized(window, windowState)) {
                        val mouse = java.awt.MouseInfo.getPointerInfo()?.location
                        restoreFloatingWindow(window, windowState)
                        // Place window so the cursor stays near the title strip.
                        if (mouse != null) {
                            try {
                                val area = workAreaBounds(window)
                                val w = window.width.coerceAtLeast(400).coerceAtMost(area.width)
                                val h = window.height.coerceAtLeast(300).coerceAtMost(area.height)
                                val x = (mouse.x - w / 2).coerceIn(area.x, area.x + area.width - w)
                                val y = (mouse.y - 20).coerceIn(area.y, area.y + area.height - h)
                                window.setBounds(x, y, w, h)
                            } catch (_: Exception) {
                            }
                        }
                    } else {
                        saveFloatingBounds(window)
                    }
                    dragStartPoint = java.awt.MouseInfo.getPointerInfo()?.location
                },
                onDrag = { change, _ ->
                    val currentPoint = java.awt.MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                    dragStartPoint?.let { start ->
                        val dx = currentPoint.x - start.x
                        val dy = currentPoint.y - start.y
                        if (dx != 0 || dy != 0) {
                            // Never move while truly maximized — state should already be floating.
                            if (!isWindowMaximized(window, windowState)) {
                                window.setLocation(window.x + dx, window.y + dy)
                                dragStartPoint = currentPoint
                            }
                        }
                    }
                    change.consume()
                },
                onDragEnd = {
                    dragStartPoint = null
                    if (!isWindowMaximized(window, windowState)) {
                        saveFloatingBounds(window)
                    }
                },
                onDragCancel = {
                    dragStartPoint = null
                },
            )
        }
    ) {
        content()
    }
}

/**
 * Custom window chrome for undecorated desktop windows.
 *
 * Default: dark pill so − □ × stay readable on light hero art.
 * [flat]: bare icon cluster for video player chrome (no second black “tab” over the gradient).
 */
@Composable
actual fun WindowManagementButtons(
    onClose: () -> Unit,
    modifier: Modifier,
    flat: Boolean,
) {
    val windowState = LocalWindowState.current
    val window = LocalWindowScope.current.window
    val iconTint = Color.White.copy(alpha = 0.92f)
    // Force recomposition after chrome actions (AWT state alone won't).
    var chromeEpoch by remember { mutableStateOf(0) }
    val maximized = remember(chromeEpoch, windowState.placement, windowState.isMinimized) {
        isWindowMaximized(window, windowState)
    }

    val rowModifier = if (flat) {
        // Match player glass controls — no pill that reads as a separate window tab.
        modifier
            .zIndex(10f)
            .padding(start = 4.dp)
            .height(38.dp)
    } else {
        modifier
            .zIndex(10f)
            .padding(6.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xE6111111))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 1.dp)
    }
    val btnSize = if (flat) 34.dp else 26.dp
    val iconSize = if (flat) 16.dp else 14.dp
    val maxIconSize = if (flat) {
        if (maximized) 14.dp else 15.dp
    } else {
        if (maximized) 12.dp else 13.dp
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(if (flat) 2.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Minimize → taskbar (window), not player PiP / mini-player.
        IconButton(
            onClick = {
                minimizeWindow(window, windowState)
                chromeEpoch++
            },
            modifier = Modifier.size(btnSize)
        ) {
            Icon(
                Icons.Default.Remove,
                contentDescription = "Minimize window",
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        // Maximize / Restore — use AWT + Compose so □ never "minimizes".
        IconButton(
            onClick = {
                // Leaving iconified first if needed.
                if (windowState.isMinimized) {
                    windowState.isMinimized = false
                    try {
                        window.asFrame()?.let { frame ->
                            frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
                        }
                    } catch (_: Exception) {
                    }
                }
                toggleMaximizeWindow(window, windowState)
                chromeEpoch++
            },
            modifier = Modifier.size(btnSize)
        ) {
            Icon(
                // Overlapping squares = restore; single square = maximize.
                imageVector = if (maximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                contentDescription = if (maximized) "Restore window" else "Maximize window",
                tint = iconTint,
                modifier = Modifier.size(maxIconSize)
            )
        }

        // Close app window
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(btnSize)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close window",
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
