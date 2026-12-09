package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared chat/profile badges — compact soft chips (not heavy filled pills).
 * Default [compact] is tuned for message headers; pass compact=false for profile/settings.
 */

@Composable
fun ProBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    SoftBadge(
        label = "PRO",
        textColor = Color(0xFFFFD54F),
        fill = Color(0xFFFFD54F).copy(alpha = 0.12f),
        border = Color(0xFFFFD54F).copy(alpha = 0.28f),
        modifier = modifier,
        compact = compact,
    )
}

@Composable
fun StaffBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    SoftBadge(
        label = "STAFF",
        textColor = Color(0xFF93C5FD),
        fill = Color(0xFF3B82F6).copy(alpha = 0.14f),
        border = Color(0xFF60A5FA).copy(alpha = 0.30f),
        modifier = modifier,
        compact = compact,
    )
}

@Composable
fun BotBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    SoftBadge(
        label = "BOT",
        textColor = Color(0xFFC4B5FD),
        fill = Color(0xFF8B5CF6).copy(alpha = 0.14f),
        border = Color(0xFFA78BFA).copy(alpha = 0.30f),
        modifier = modifier,
        compact = compact,
    )
}

/** Soft translucent chip — lighter weight than the old gradient pills. */
@Composable
fun SoftBadge(
    label: String,
    textColor: Color,
    fill: Color,
    border: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    fontSize: TextUnit = if (compact) 8.sp else 10.sp,
    horizontalPadding: Dp = if (compact) 4.5.dp else 8.dp,
    verticalPadding: Dp = if (compact) 1.dp else 2.5.dp,
) {
    val shape = RoundedCornerShape(if (compact) 4.dp else 6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill, shape)
            .border(0.5.dp, border, shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = fontSize,
            fontWeight = if (compact) FontWeight.Medium else FontWeight.SemiBold,
            letterSpacing = if (compact) 0.25.sp else 0.4.sp,
            maxLines = 1,
            lineHeight = fontSize,
        )
    }
}

/** Kept for call sites that still pass a solid/gradient style; maps to [SoftBadge]. */
@Composable
fun ModernBadge(
    label: String,
    textColor: Color,
    background: androidx.compose.ui.graphics.Brush,
    border: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    fontSize: TextUnit = if (compact) 8.sp else 10.sp,
    horizontalPadding: Dp = if (compact) 4.5.dp else 8.dp,
    verticalPadding: Dp = if (compact) 1.dp else 2.5.dp,
) {
    SoftBadge(
        label = label,
        textColor = textColor,
        fill = textColor.copy(alpha = 0.12f),
        border = border.copy(alpha = 0.35f),
        modifier = modifier,
        compact = compact,
        fontSize = fontSize,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
    )
}
