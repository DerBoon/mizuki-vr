package com.r3ap3redit.anisurgex.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.r3ap3redit.anisurgex.ui.navFocusChain
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Desktop floating dock with iOS-style line vector icons:
 * - Tab 0: Home -> DockHomeIcon
 * - Tab 1: Schedule -> DockCalendarIcon
 * - Tab 2: Search -> DockSearchIcon
 * - Tab 3: Watchlist -> DockBookmarkIcon
 * - Tab 4: Settings -> DockGearIcon
 * All buttons use uniform liquid glass selection (Solid White when active, Translucent Grey when inactive).
 */
@Composable
actual fun LiquidGlassBottomBar(
    selectedTab: AnisugTab,
    onTabSelect: (AnisugTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier
) {
    val tabs = remember {
        listOf(
            AnisugTab.Home,
            AnisugTab.Calendar,
            AnisugTab.Search,
            AnisugTab.Bookmarks,
            AnisugTab.Settings,
        )
    }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val focusRequesters = remember { List(tabs.size) { FocusRequester() } }

    val navShape = CircleShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .height(64.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = navShape,
                    ambientColor = Color.Black.copy(alpha = 0.50f),
                    spotColor = Color.Black.copy(alpha = 0.40f),
                    clip = false,
                )
                .clip(navShape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        tints = listOf(
                            HazeTint(Color(0xFF3A3A3C).copy(alpha = 0.45f)),
                            HazeTint(Color.White.copy(alpha = 0.12f)),
                        ),
                        blurRadius = 40.dp,
                        noiseFactor = 0.02f,
                    )
                )
                .background(Color(0xFF2C2C2E).copy(alpha = 0.55f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.10f),
                        )
                    ),
                    shape = navShape,
                )
                .focusGroup()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    BlurNavIcon(
                        tabIndex = index,
                        label = when (tab) {
                            AnisugTab.Calendar -> "Schedule"
                            AnisugTab.Bookmarks -> "Watchlist"
                            else -> tab.name
                        },
                        isSelected = index == selectedIndex,
                        modifier = Modifier.navFocusChain(index, focusRequesters, horizontal = true),
                        onClick = { onTabSelect(tab) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BlurNavIcon(
    tabIndex: Int,
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val animatedBg by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.18f),
        animationSpec = tween(durationMillis = 200),
        label = "dockBg"
    )

    val animatedTint by animateColorAsState(
        targetValue = if (isSelected) Color.Black else Color.White.copy(alpha = 0.92f),
        animationSpec = tween(durationMillis = 200),
        label = "dockTint"
    )

    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "dockScale"
    )

    Box(
        modifier = modifier
            .size(52.dp)
            .semantics {
                contentDescription = label
                selected = isSelected
                role = Role.Tab
            }
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(CircleShape)
            .background(animatedBg)
            .tvFocusableClick(shape = CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (tabIndex) {
            0 -> DockHomeIcon(tint = animatedTint, modifier = Modifier.size(26.dp))
            1 -> DockCalendarIcon(tint = animatedTint, modifier = Modifier.size(26.dp))
            2 -> DockSearchIcon(tint = animatedTint, modifier = Modifier.size(26.dp))
            3 -> DockBookmarkIcon(tint = animatedTint, modifier = Modifier.size(26.dp))
            else -> DockGearIcon(tint = animatedTint, modifier = Modifier.size(26.dp))
        }
    }
}

// ── Custom iOS Vector Icons ──────────────────────────────────────────────────

@Composable
private fun DockHomeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.80f)
            cubicTo(w * 0.76f, h * 0.82f, w * 0.74f, h * 0.82f, w * 0.70f, h * 0.82f)
            lineTo(w * 0.30f, h * 0.82f)
            cubicTo(w * 0.26f, h * 0.82f, w * 0.24f, h * 0.82f, w * 0.24f, h * 0.80f)
            lineTo(w * 0.24f, h * 0.44f)
            lineTo(w * 0.18f, h * 0.44f)
            close()
        }
        drawPath(path, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val door = Path().apply {
            moveTo(w * 0.42f, h * 0.82f)
            lineTo(w * 0.42f, h * 0.58f)
            lineTo(w * 0.58f, h * 0.58f)
            lineTo(w * 0.58f, h * 0.82f)
        }
        drawPath(door, color = tint, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun DockCalendarIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rectPath = Path().apply {
            moveTo(w * 0.22f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.30f)
            cubicTo(w * 0.84f, h * 0.30f, w * 0.84f, h * 0.34f, w * 0.84f, h * 0.40f)
            lineTo(w * 0.84f, h * 0.76f)
            cubicTo(w * 0.84f, h * 0.82f, w * 0.78f, h * 0.82f, w * 0.72f, h * 0.82f)
            lineTo(w * 0.28f, h * 0.82f)
            cubicTo(w * 0.22f, h * 0.82f, w * 0.16f, h * 0.82f, w * 0.16f, h * 0.76f)
            lineTo(w * 0.16f, h * 0.40f)
            cubicTo(w * 0.16f, h * 0.34f, w * 0.22f, h * 0.30f, w * 0.22f, h * 0.30f)
            close()
        }
        drawPath(rectPath, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color = tint, start = Offset(w * 0.36f, h * 0.20f), end = Offset(w * 0.36f, h * 0.30f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.64f, h * 0.20f), end = Offset(w * 0.64f, h * 0.30f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.16f, h * 0.44f), end = Offset(w * 0.84f, h * 0.44f), strokeWidth = 1.2.dp.toPx())
    }
}

@Composable
private fun DockSearchIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = tint,
            radius = w * 0.24f,
            center = Offset(w * 0.44f, h * 0.44f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.60f, h * 0.60f),
            end = Offset(w * 0.78f, h * 0.78f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun DockBookmarkIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val backPath = Path().apply {
            moveTo(w * 0.36f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.20f)
            cubicTo(w * 0.78f, h * 0.20f, w * 0.78f, h * 0.24f, w * 0.78f, h * 0.74f)
        }
        drawPath(backPath, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val frontPath = Path().apply {
            moveTo(w * 0.24f, h * 0.30f)
            lineTo(w * 0.64f, h * 0.30f)
            cubicTo(w * 0.68f, h * 0.30f, w * 0.68f, h * 0.34f, w * 0.68f, h * 0.38f)
            lineTo(w * 0.68f, h * 0.84f)
            lineTo(w * 0.46f, h * 0.70f)
            lineTo(w * 0.24f, h * 0.84f)
            close()
        }
        drawPath(frontPath, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun DockGearIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = tint,
            radius = w * 0.30f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawCircle(
            color = tint,
            radius = w * 0.12f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        for (i in 0 until 6) {
            val angle = (i * 60.0) * (Math.PI / 180.0)
            val dx = Math.cos(angle).toFloat()
            val dy = Math.sin(angle).toFloat()
            drawLine(
                color = tint,
                start = Offset(w * 0.5f + dx * w * 0.30f, h * 0.5f + dy * h * 0.30f),
                end = Offset(w * 0.5f + dx * w * 0.38f, h * 0.5f + dy * h * 0.38f),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
