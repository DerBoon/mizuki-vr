package com.r3ap3redit.anisurgex.platform

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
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

/** AWT pixel → Compose dp for this window's graphics config (per-monitor DPI). */
private fun awtPxToDp(px: Int, window: AwtWindow): androidx.compose.ui.unit.Dp {
    val scale = try {
        window.graphicsConfiguration?.defaultTransform?.scaleX?.takeIf { it > 0.0 } ?: 1.0
    } catch (_: Exception) {
        1.0
    }
    return (px / scale).toFloat().dp
}

/** Keep Compose [WindowState] in lockstep with AWT bounds so the UI actually fills the frame. */
private fun syncComposeWindowState(windowState: WindowState, bounds: Rectangle, window: AwtWindow) {
    try {
        windowState.placement = WindowPlacement.Floating
        windowState.position = WindowPosition(awtPxToDp(bounds.x, window), awtPxToDp(bounds.y, window))
        windowState.size = DpSize(awtPxToDp(bounds.width, window), awtPxToDp(bounds.height, window))
    } catch (_: Exception) {
    }
}

/** Apply AWT bounds + Compose size so maximize/restore isn't "half empty" on Windows. */
private fun applyWindowBounds(
    window: AwtWindow,
    windowState: WindowState,
    bounds: Rectangle,
    frame: Frame?,
    extendedState: Int = Frame.NORMAL,
) {
    try {
        frame?.extendedState = extendedState
    } catch (_: Exception) {
    }
    try {
        window.setBounds(bounds)
        window.revalidate()
    } catch (_: Exception) {
    }
    syncComposeWindowState(windowState, bounds, window)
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
                applyWindowBounds(window, windowState, target, frame, Frame.NORMAL)
            } catch (_: Exception) {
            }
        }
    } catch (_: Exception) {
        try {
            applyWindowBounds(window, windowState, target, frame, Frame.NORMAL)
        } catch (_: Exception) {
        }
    }
}

/**
 * Maximize for undecorated frames.
 *
 * Never hand geometry to the WM via [Frame.MAXIMIZED_BOTH] on an undecorated frame — the
 * WM (DWM/Wine on Windows, or the Linux compositor) resizes the frame to *its own* idea of
 * the maximized rect asynchronously, racing our explicit [java.awt.Window.setBounds] call.
 * When that race is lost, the AWT frame ends up bigger than the work-area rect we compute,
 * but Compose's [WindowState] gets force-synced to our (now stale/undersized) rect, so the
 * scene renders smaller than the real window — a visible black/uncovered gap around the UI.
 *
 * Instead, on every platform: keep [Frame.NORMAL] and fill the monitor work area with
 * explicit bounds, applied on the EDT (twice, since some WMs settle the frame one tick late),
 * then re-sync Compose to the frame's *actual* post-resize bounds rather than the target rect.
 */
internal fun maximizeWindow(window: AwtWindow, windowState: WindowState) {
    saveFloatingBounds(window)
    // Exit player/Compose fullscreen first — max on top of Fullscreen desyncs chrome.
    if (windowState.placement == WindowPlacement.Fullscreen) {
        windowState.placement = WindowPlacement.Floating
    }
    windowState.isMinimized = false
    val frame = window.asFrame()
    try {
        if (frame != null) {
            // Un-iconify if needed
            if ((frame.extendedState and Frame.ICONIFIED) != 0) {
                frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
            }
        }

        // Always keep Compose placement Floating — Maximized desyncs size with AWT/WM.
        // Still sync size/position so the Compose scene fills the AWT frame (bug: AWT grew
        // but content stayed at its old size — looked like maximize "didn't work").
        workAreaMaximized = true
        windowState.placement = WindowPlacement.Floating

        // Explicit work-area bounds for the *current* GC. Avoid MAXIMIZED_BOTH on
        // undecorated frames on any OS — WMs often leave a strip or wrong offset.
        EventQueue.invokeLater {
            try {
                val live = workAreaBounds(window)
                applyWindowBounds(window, windowState, live, frame, Frame.NORMAL)
                EventQueue.invokeLater {
                    try {
                        val again = workAreaBounds(window)
                        applyWindowBounds(window, windowState, again, frame, Frame.NORMAL)
                        // Re-sync to whatever bounds the frame actually settled at, in case
                        // the WM adjusted them after our setBounds call.
                        syncComposeWindowState(windowState, window.bounds, window)
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
            }
        }
    } catch (_: Exception) {
        try {
            val fallback = workAreaBounds(window)
            applyWindowBounds(window, windowState, fallback, frame, Frame.NORMAL)
            workAreaMaximized = true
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
    // Native titlebar handles dragging / double-click maximize — render content plain.
    if (usesNativeWindowDecorations) {
        Box(modifier = modifier) { content() }
        return
    }
    val window = LocalWindowScope.current.window
    val windowState = LocalWindowState.current
    var dragStartPoint by remember { mutableStateOf<Point?>(null) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        toggleMaximizeWindow(window, windowState)
                    }
                )
            }
            .pointerInput(Unit) {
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
 * Default: full-height standard titlebar buttons (− □ ×) with desktop standard hover states.
 * [flat]: rounded glass buttons for video player controls overlay.
 */
@Composable
actual fun WindowManagementButtons(
    onClose: () -> Unit,
    modifier: Modifier,
    flat: Boolean,
    force: Boolean,
) {
    // Native OS titlebar draws − □ × — never render in-app copies.
    if (usesNativeWindowDecorations) return

    // App root draws one fixed chrome; skip scrollable/header copies (player flat chrome stays).
    if (!force && !flat && LocalDesktopFixedChromeActive.current) return

    val windowState = LocalWindowState.current
    val window = LocalWindowScope.current.window
    var chromeEpoch by remember { mutableStateOf(0) }
    val maximized = remember(chromeEpoch, windowState.placement, windowState.isMinimized) {
        isWindowMaximized(window, windowState)
    }

    val minSource = remember { MutableInteractionSource() }
    val maxSource = remember { MutableInteractionSource() }
    val closeSource = remember { MutableInteractionSource() }

    val minHovered by minSource.collectIsHoveredAsState()
    val maxHovered by maxSource.collectIsHoveredAsState()
    val closeHovered by closeSource.collectIsHoveredAsState()

    val minBg by animateColorAsState(
        if (minHovered) Color.White.copy(alpha = if (flat) 0.16f else 0.10f) else Color.Transparent
    )
    val maxBg by animateColorAsState(
        if (maxHovered) Color.White.copy(alpha = if (flat) 0.16f else 0.10f) else Color.Transparent
    )
    val closeBg by animateColorAsState(
        if (closeHovered) Color(0xFFE81123) else Color.Transparent
    )

    val defaultIconTint = Color.White.copy(alpha = 0.85f)
    val closeIconTint = if (closeHovered) Color.White else defaultIconTint

    if (flat) {
        // Player Glass Mode
        Row(
            modifier = modifier
                .zIndex(10f)
                .padding(start = 4.dp)
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Minimize
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(minBg)
                    .clickable(interactionSource = minSource, indication = null) {
                        minimizeWindow(window, windowState)
                        chromeEpoch++
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Minimize window",
                    tint = defaultIconTint,
                    modifier = Modifier.size(15.dp)
                )
            }

            // Maximize / Restore
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(maxBg)
                    .clickable(interactionSource = maxSource, indication = null) {
                        if (windowState.isMinimized) {
                            windowState.isMinimized = false
                            try {
                                window.asFrame()?.let { frame ->
                                    frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
                                }
                            } catch (_: Exception) {}
                        }
                        toggleMaximizeWindow(window, windowState)
                        chromeEpoch++
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (maximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                    contentDescription = if (maximized) "Restore window" else "Maximize window",
                    tint = defaultIconTint,
                    modifier = Modifier.size(if (maximized) 13.dp else 14.dp)
                )
            }

            // Close
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(closeBg)
                    .clickable(interactionSource = closeSource, indication = null, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close window",
                    tint = closeIconTint,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    } else {
        // Desktop Titlebar Standard Mode
        Row(
            modifier = modifier
                .fillMaxHeight()
                .zIndex(1000f),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Minimize
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .background(minBg)
                    .clickable(interactionSource = minSource, indication = null) {
                        minimizeWindow(window, windowState)
                        chromeEpoch++
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Minimize window",
                    tint = defaultIconTint,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Maximize / Restore
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .background(maxBg)
                    .clickable(interactionSource = maxSource, indication = null) {
                        if (windowState.isMinimized) {
                            windowState.isMinimized = false
                            try {
                                window.asFrame()?.let { frame ->
                                    frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
                                }
                            } catch (_: Exception) {}
                        }
                        toggleMaximizeWindow(window, windowState)
                        chromeEpoch++
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (maximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                    contentDescription = if (maximized) "Restore window" else "Maximize window",
                    tint = defaultIconTint,
                    modifier = Modifier.size(if (maximized) 11.dp else 12.dp)
                )
            }

            // Close
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .background(closeBg)
                    .clickable(interactionSource = closeSource, indication = null, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close window",
                    tint = closeIconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
