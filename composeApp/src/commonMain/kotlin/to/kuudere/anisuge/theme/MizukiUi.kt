package com.r3ap3redit.anisurgex.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Theme-aware Mizuki counterpart of [AppleTheme] for content screens (Search, Watchlist, Schedule…).
 * Same member names so screens migrate by swapping the identifier; unlike [AppleTheme] these follow
 * the active [AppColors] palette (accent, light/dark) instead of fixed iOS dark values.
 * [AppleTheme] stays for always-dark surfaces (splash, toast capsule).
 */
object MizukiUi {
    val Black: Color get() = AppColors.background
    val SurfaceGrouped: Color get() = AppColors.surface
    val SurfaceElevated: Color get() = if (AppColors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
    val SurfaceInteractive: Color get() = if (AppColors.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.09f)
    val SurfacePill: Color get() = AppColors.surfaceVariant

    val Blue: Color get() = AppColors.accent
    val Green: Color get() = AppleTheme.Green
    val Orange: Color get() = AppleTheme.Orange
    val Red: Color get() = AppleTheme.Red
    val Teal: Color get() = AppleTheme.Teal
    val Purple: Color get() = AppleTheme.Purple
    val Indigo: Color get() = AppleTheme.Indigo

    val LabelPrimary: Color get() = AppColors.text
    val LabelSecondary: Color get() = AppColors.textMuted
    val LabelTertiary: Color get() = AppColors.textDim
    val LabelQuaternary: Color get() = AppColors.textDim.copy(alpha = 0.6f)

    val Separator: Color get() = AppColors.border
    val HairlineBorder: Color get() = AppColors.border.copy(alpha = 0.7f)

    val CornerSmall = RoundedCornerShape(10.dp)
    val CornerInput = RoundedCornerShape(14.dp)
    val CornerCard = RoundedCornerShape(16.dp)
    val CornerContainer = RoundedCornerShape(20.dp)
    val CornerSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    val CornerPill = RoundedCornerShape(999.dp)
    val CornerBubble = RoundedCornerShape(18.dp)
}
