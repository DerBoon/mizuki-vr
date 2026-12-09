package com.r3ap3redit.anisurgex.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Apple iOS 18 Design System Tokens (Dark Mode).
 * Provides consistent, refined colors, shapes, and metrics inspired by iOS Human Interface Guidelines.
 */
object AppleTheme {
    // ── System Backgrounds ────────────────────────────────────────────────────────
    /** Pure OLED Black (iOS System Background in Dark Mode) */
    val Black = Color(0xFF000000)

    /** Secondary System Background / Inset Grouped Card fill */
    val SurfaceGrouped = Color(0xFF1C1C1E)

    /** Tertiary System Background / Elevated controls & input fields */
    val SurfaceElevated = Color(0xFF2C2C2E)

    /** Quaternary Fill / Subtle interactive backgrounds */
    val SurfaceInteractive = Color(0xFF3A3A3C)

    /** Pill / Active selection fill */
    val SurfacePill = Color(0xFF252528)

    // ── System Accent Colors (iOS 18 Dark Vibrancy) ───────────────────────────────
    /** System Blue (Primary interactive / Links / CTA) */
    val Blue = Color(0xFF0A84FF)

    /** System Green (Live / Synced / Success / Active) */
    val Green = Color(0xFF30D158)

    /** System Orange (Host / Attention / Warning) */
    val Orange = Color(0xFFFF9F0A)

    /** System Red (Destructive / Error / Leave) */
    val Red = Color(0xFFFF453A)

    /** System Teal (Secondary accent / Ambient) */
    val Teal = Color(0xFF64D2FF)

    /** System Purple (Kuudere brand touch / Special) */
    val Purple = Color(0xFFBF5AF2)

    /** System Indigo (Chat & Social accent) */
    val Indigo = Color(0xFF5E5CE6)

    // ── Typography Colors (iOS Dark Vibrant Labels) ──────────────────────────────
    /** Primary Label: Pure white, 100% */
    val LabelPrimary = Color(0xFFFFFFFF)

    /** Secondary Label: 60% white */
    val LabelSecondary = Color(0x99EBEBF5)

    /** Tertiary Label: 30% white (placeholders, timestamps) */
    val LabelTertiary = Color(0x4DEBEBF5)

    /** Quaternary Label: 18% white (subtle indicators) */
    val LabelQuaternary = Color(0x2EEBEBF5)

    // ── Separators & Hairlines ────────────────────────────────────────────────────
    /** iOS Hairline Separator (0.5dp) */
    val Separator = Color(0x26FFFFFF)

    /** Subtle border outline */
    val HairlineBorder = Color(0x1FFFFFFF)

    // ── Shapes & Radii ───────────────────────────────────────────────────────────
    val CornerSmall = RoundedCornerShape(8.dp)
    val CornerInput = RoundedCornerShape(10.dp)
    val CornerCard = RoundedCornerShape(14.dp)
    val CornerContainer = RoundedCornerShape(16.dp)
    val CornerSheet = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    val CornerPill = RoundedCornerShape(999.dp)
    val CornerBubble = RoundedCornerShape(18.dp)

    // ── Modifiers ────────────────────────────────────────────────────────────────
    /** Subtle 0.5dp iOS hairline border */
    fun Modifier.appleHairline(color: Color = Separator, shape: androidx.compose.ui.graphics.Shape = CornerCard): Modifier =
        this.border(0.5.dp, color, shape)
}
