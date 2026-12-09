package com.r3ap3redit.anisurgex.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.navFocusChain
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * One slot in the [FloatingDock].
 */
data class FloatingDockItem(
    val key: String,
    val label: String,
    val onClick: () -> Unit,
    val selected: Boolean = false,
    val badgeCount: Int = 0,
    val badgeColor: Color = Color(0xFFE50914),
    val icon: ImageVector? = null,
    val isDividerBefore: Boolean = false,
    val content: (@Composable (iconSize: Dp, tint: Color) -> Unit)? = null,
)

/**
 * Apple TV & macOS Minimalist Liquid Glass Floating Dock.
 *
 * Implements the Mizuki home design specification (styles.css):
 * - Frosted obsidian liquid glass capsule with real-time Haze background blur.
 * - Circular 44dp tactile buttons.
 * - Active state: Vibrant amber glow pill with high-contrast pitch-black icon (.dock-btn.active).
 * - Unselected: Translucent frosted white (alpha 0.65f), lifting -3dp and scaling to 1.1x on hover.
 * - Unclipped, high-contrast notification badges for download counts.
 * - Frosted glass label tooltips on hover.
 */
@Composable
fun FloatingDock(
    items: List<FloatingDockItem>,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    baseSize: Dp = 44.dp,
    spacing: Dp = 6.dp,
) {
    val dockShape = CircleShape
    val focusRequesters = items.map { item ->
        key(item.key) { remember { FocusRequester() } }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 28.dp,
                shape = dockShape,
                spotColor = Color.Black.copy(alpha = 0.85f),
                ambientColor = Color.Black.copy(alpha = 0.50f),
            )
            .clip(dockShape)
            .then(
                if (hazeState != null) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            tints = listOf(
                                HazeTint(AppColors.surface.copy(alpha = 0.65f)),
                                HazeTint(AppColors.text.copy(alpha = 0.04f)),
                            ),
                            blurRadius = 32.dp,
                            noiseFactor = 0.01f,
                        )
                    )
                } else Modifier
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.surfaceVariant.copy(alpha = 0.92f),
                        AppColors.surface.copy(alpha = 0.95f),
                        AppColors.background.copy(alpha = 0.97f),
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            AppColors.text.copy(alpha = 0.28f),
                            AppColors.text.copy(alpha = 0.10f),
                            AppColors.text.copy(alpha = 0.04f),
                            AppColors.text.copy(alpha = 0.18f),
                        )
                    )
                ),
                dockShape,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                key(item.key) {
                    if (item.isDividerBefore) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(0.75.dp)
                                .height(18.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            AppColors.text.copy(alpha = 0.20f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )
                    }

                    DockSlot(
                        item = item,
                        baseSize = baseSize,
                        modifier = Modifier.navFocusChain(index, focusRequesters, horizontal = true),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockSlot(
    item: FloatingDockItem,
    baseSize: Dp,
    modifier: Modifier = Modifier,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val pressed by inter.collectIsPressedAsState()

    val iconLift by animateDpAsState(
        targetValue = if (hovered && !item.selected && !pressed) (-3).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "dock_lift",
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.90f
            item.selected -> 1.05f
            hovered -> 1.12f
            else -> 1.00f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dock_scale",
    )

    val slotShape = CircleShape

    // Active accent glow vs unselected hover glass
    val slotBg = when {
        item.selected -> Brush.verticalGradient(
            listOf(
                AppColors.accent.copy(alpha = 0.95f),
                AppColors.accent,
            )
        )
        hovered -> Brush.verticalGradient(
            listOf(
                AppColors.text.copy(alpha = 0.14f),
                AppColors.text.copy(alpha = 0.05f),
            )
        )
        else -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    val slotBorder = when {
        item.selected -> BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    AppColors.text.copy(alpha = 0.50f),
                    AppColors.accent.copy(alpha = 0.80f),
                    AppColors.accent,
                )
            )
        )
        hovered -> BorderStroke(0.75.dp, AppColors.text.copy(alpha = 0.20f))
        else -> null
    }

    val iconTint by animateColorAsState(
        targetValue = when {
            item.selected -> AppColors.onAccent // Ultra crisp contrast per active theme
            hovered -> AppColors.text
            else -> AppColors.text.copy(alpha = 0.65f)
        },
        animationSpec = tween(150),
        label = "dock_icon_tint"
    )

    Box(
        modifier = Modifier
            .size(baseSize)
            .offset(y = iconLift),
        contentAlignment = Alignment.Center,
    ) {
        // Inner circular button container
        Box(
            modifier = modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = item.label
                    selected = item.selected
                    role = Role.Tab
                }
                .hoverable(inter)
                .then(
                    if (item.selected) {
                        Modifier.shadow(
                            elevation = 16.dp,
                            shape = slotShape,
                            spotColor = AppColors.accent.copy(alpha = 0.85f),
                            ambientColor = AppColors.accent.copy(alpha = 0.45f),
                        )
                    } else Modifier
                )
                .clip(slotShape)
                .background(slotBg)
                .then(
                    if (slotBorder != null) Modifier.border(slotBorder, slotShape)
                    else Modifier
                )
                .tvFocusableClick(shape = slotShape, interactionSource = inter, onClick = item.onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
                contentAlignment = Alignment.Center,
            ) {
                if (item.icon != null) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(baseSize * 0.48f),
                    )
                } else {
                    item.content?.invoke(baseSize * 0.48f, iconTint)
                }
            }
        }

        // Notification / Unread Badge (e.g. Downloads count) sits cleanly at top-right
        if (item.badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                    .clip(CircleShape)
                    .background(item.badgeColor)
                    .border(1.2.dp, AppColors.surface, CircleShape)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                    color = AppColors.text,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                )
            }
        }

        // Minimalist Frosted Tooltip on Hover
        AnimatedVisibility(
            visible = hovered && !item.selected,
            enter = fadeIn(tween(80)) + slideInVertically(tween(80)) { it / 2 },
            exit = fadeOut(tween(60)) + slideOutVertically(tween(60)) { it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = -(baseSize + 8.dp)),
        ) {
            Box(
                modifier = Modifier
                    .shadow(12.dp, CircleShape, spotColor = Color.Black.copy(0.80f))
                    .clip(CircleShape)
                    .background(AppColors.surfaceVariant.copy(alpha = 0.95f))
                    .border(0.6.dp, AppColors.text.copy(0.22f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.label,
                    color = AppColors.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.1).sp,
                    maxLines = 1,
                )
            }
        }
    }
}
