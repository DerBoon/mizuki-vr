package com.r3ap3redit.anisurgex.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppColors

/**
 * Shared 10-foot TV design tokens — Apple TV–inspired minimal premium chrome.
 *
 * Remote notes:
 * - TV remotes have dedicated volume hardware — never bind ↑/↓ to volume.
 * - ↑/↓ move focus between rows/sections; ←/→ within a row; OK activates.
 * - Large hit targets, overscan padding, strong focus rings.
 */
object TvTheme {
    /** Outer margin so content stays inside TV overscan (~5%). */
    val overscanH: Dp = 56.dp
    val overscanV: Dp = 36.dp

    /** Slim icon rail (labels appear on focus). */
    val railWidth: Dp = 88.dp
    val railExpandedWidth: Dp = 200.dp
    val railItemSize: Dp = 56.dp
    val railGap: Dp = 8.dp
    val railIcon: Dp = 26.dp
    val railRadius: Dp = 20.dp

    val contentGap: Dp = 28.dp
    val shelfGap: Dp = 18.dp
    val cardRadius: Dp = 14.dp
    val pillRadius: Dp = 999.dp
    val panelRadius: Dp = 20.dp

    val posterWidth: Dp = 152.dp
    val posterHeight: Dp = 216.dp
    val continueWidth: Dp = 300.dp
    val continueHeight: Dp = 168.dp
    val heroWidth: Dp = 760.dp
    val heroHeight: Dp = 300.dp

    val display: TextUnit = 36.sp
    val title: TextUnit = 26.sp
    val section: TextUnit = 20.sp
    val body: TextUnit = 16.sp
    val caption: TextUnit = 14.sp
    val micro: TextUnit = 12.sp

    /** Focus — crisp white ring + soft accent bloom (readable from couch). */
    val focusBorder: Dp = 3.dp
    val focusScale: Float = 1.08f
    val focusAnimMs: Int = 160
    val minTouch: Dp = 48.dp

    fun focusRingColor(): Color = Color.White.copy(alpha = 0.96f)
    fun focusGlowColor(): Color = AppColors.accent.copy(alpha = 0.42f)
    fun selectedFill(): Color = Color.White.copy(alpha = 0.14f)
    fun glassFill(): Color = Color.White.copy(alpha = 0.06f)
    fun glassFillStrong(): Color = Color.White.copy(alpha = 0.10f)
    fun glassBorder(): Color = Color.White.copy(alpha = 0.10f)
    fun glassBorderStrong(): Color = Color.White.copy(alpha = 0.22f)
    fun scrim(): Color = Color.Black.copy(alpha = 0.55f)

    fun pageBackground(): Color = AppColors.background

    fun heroScrim(): Brush = Brush.horizontalGradient(
        0f to Color.Black.copy(alpha = 0.82f),
        0.45f to Color.Black.copy(alpha = 0.45f),
        1f to Color.Transparent,
    )

    fun topFade(): Brush = Brush.verticalGradient(
        0f to Color.Black.copy(alpha = 0.35f),
        0.35f to Color.Transparent,
    )

    fun bottomFade(): Brush = Brush.verticalGradient(
        0f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.75f),
    )
}
