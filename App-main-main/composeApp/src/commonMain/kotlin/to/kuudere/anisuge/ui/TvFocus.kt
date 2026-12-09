package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clickable that participates in D-pad / keyboard focus on all platforms.
 *
 * - Focus ring + lift scale while focused (10-foot readability).
 * - OK / Enter / DPAD_CENTER activates on a single KeyDown.
 * - Apply [focusRequester] / [focusProps] via this helper so they sit *before*
 *   [focusable] — wrong order is a frequent reason Right-from-rail fails on TV.
 */
fun Modifier.tvFocusableClick(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(TvTheme.cardRadius),
    borderWidth: Dp = TvTheme.focusBorder,
    focusColor: Color? = null,
    glowColor: Color? = null,
    scaleOnFocus: Float = TvTheme.focusScale,
    focusRequester: FocusRequester? = null,
    focusProps: (FocusProperties.() -> Unit)? = null,
    /**
     * Optional forced D-pad jumps when Compose focus search fails across
     * [focusGroup] boundaries (e.g. TV rail → home content). Return true if handled.
     */
    onDpad: ((Key) -> Boolean)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val ring = focusColor ?: TvTheme.focusRingColor()
    val glow = glowColor ?: TvTheme.focusGlowColor()
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) scaleOnFocus else 1f,
        animationSpec = tween(TvTheme.focusAnimMs),
        label = "tv_focus_scale",
    )

    this
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .then(if (focusProps != null) Modifier.focusProperties(focusProps) else Modifier)
        .onFocusChanged { focused = it.isFocused }
        .scale(scale)
        .drawBehind {
            if (!focused || !enabled) return@drawBehind
            val r = when (shape) {
                is RoundedCornerShape -> 14.dp.toPx()
                else -> 14.dp.toPx()
            }
            // Soft accent glow behind the focused element
            drawRoundRect(
                color = glow,
                topLeft = Offset(-4.dp.toPx(), -4.dp.toPx()),
                size = Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()),
                cornerRadius = CornerRadius(r + 4.dp.toPx()),
            )
        }
        .border(
            width = if (focused) borderWidth else 0.dp,
            color = if (focused) ring else Color.Transparent,
            shape = shape,
        )
        .onPreviewKeyEvent { event ->
            if (!enabled) return@onPreviewKeyEvent false
            // KeyDown activates once — do not also wait for KeyUp (feels like double-press).
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                    onClick()
                    true
                }
                Key.DirectionRight, Key.DirectionLeft, Key.DirectionUp, Key.DirectionDown -> {
                    // Force-jump when focusProps + focusGroup fail (common on Android TV).
                    onDpad?.invoke(event.key) == true
                }
                else -> false
            }
        }
        .focusable(enabled = enabled, interactionSource = interactionSource)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
}

/** Request focus; returns true if the call did not throw (requester is in composition). */
fun FocusRequester.tryRequestFocus(): Boolean =
    runCatching { requestFocus(); true }.getOrDefault(false)

/**
 * Wire left/right (or up/down) neighbors for a row/column of focus targets
 * so D-pad moves predictably between nav items instead of jumping into content.
 */
fun Modifier.navFocusChain(
    index: Int,
    requesters: List<FocusRequester>,
    horizontal: Boolean = true,
): Modifier {
    if (index !in requesters.indices) return this
    val prev = requesters.getOrNull(index - 1)
    val next = requesters.getOrNull(index + 1)
    return this
        .focusRequester(requesters[index])
        .focusProperties {
            if (horizontal) {
                if (prev != null) left = prev
                if (next != null) right = next
            } else {
                if (prev != null) up = prev
                if (next != null) down = next
            }
        }
}
