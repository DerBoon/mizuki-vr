package com.r3ap3redit.anisurgex.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Redesigned Liquid OLED OS Badges — illuminated translucent capsules with specular hairlines.
 * Unified 1:1 with Mizuki design system.
 */

@Composable
fun ProBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    LiquidBadge(
        label = "PRO",
        icon = "👑",
        textColor = Color(0xFFFEF3C7),
        fillBrush = Brush.linearGradient(
            listOf(
                Color(0xFFFBBF24).copy(alpha = if (compact) 0.28f else 0.32f),
                Color(0xFFF59E0B).copy(alpha = if (compact) 0.16f else 0.20f),
            )
        ),
        borderBrush = Brush.verticalGradient(
            listOf(
                Color(0xFFFDE68A).copy(alpha = 0.70f),
                Color(0xFFF59E0B).copy(alpha = 0.40f),
            )
        ),
        modifier = modifier,
        compact = compact,
    )
}

@Composable
fun DevBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    LiquidBadge(
        label = "DEV",
        icon = "✦",
        textColor = Color(0xFFFCE7F3),
        fillBrush = Brush.linearGradient(
            listOf(
                Color(0xFFE879F9).copy(alpha = if (compact) 0.32f else 0.38f),
                Color(0xFFA21CAF).copy(alpha = if (compact) 0.16f else 0.22f),
            )
        ),
        borderBrush = Brush.verticalGradient(
            listOf(
                Color(0xFFF5D0FE).copy(alpha = 0.80f),
                Color(0xFFD946EF).copy(alpha = 0.45f),
            )
        ),
        modifier = modifier,
        compact = compact,
    )
}

@Composable
fun StaffBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    LiquidBadge(
        label = "STAFF",
        icon = "🛡️",
        textColor = Color(0xFFE0F2FE),
        fillBrush = Brush.linearGradient(
            listOf(
                Color(0xFF64D2FF).copy(alpha = if (compact) 0.25f else 0.30f),
                Color(0xFF0284C7).copy(alpha = if (compact) 0.12f else 0.16f),
            )
        ),
        borderBrush = Brush.verticalGradient(
            listOf(
                Color(0xFFBAE6FD).copy(alpha = 0.65f),
                Color(0xFF38BDF8).copy(alpha = 0.35f),
            )
        ),
        modifier = modifier,
        compact = compact,
    )
}

@Composable
fun BotBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    LiquidBadge(
        label = "BOT",
        icon = "⚡",
        textColor = Color(0xFFEEF2FF),
        fillBrush = Brush.linearGradient(
            listOf(
                Color(0xFF8B9CF8).copy(alpha = if (compact) 0.28f else 0.32f),
                Color(0xFF4F63D8).copy(alpha = if (compact) 0.16f else 0.20f),
            )
        ),
        borderBrush = Brush.verticalGradient(
            listOf(
                Color(0xFFC7D2FE).copy(alpha = 0.65f),
                Color(0xFF6366F1).copy(alpha = 0.35f),
            )
        ),
        modifier = modifier,
        compact = compact,
    )
}

/** Liquid frosted glass badge capsule with inner specular reflection */
@Composable
fun LiquidBadge(
    label: String,
    icon: String? = null,
    textColor: Color,
    fillBrush: Brush,
    borderBrush: Brush,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    fontSize: TextUnit = if (compact) 8.5.sp else 10.5.sp,
    horizontalPadding: Dp = if (compact) 5.dp else 8.dp,
    verticalPadding: Dp = if (compact) 1.5.dp else 3.dp,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush, shape)
            .border(0.8.dp, borderBrush, shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Text(
                    text = icon,
                    fontSize = if (compact) 7.5.sp else 9.5.sp,
                    lineHeight = fontSize,
                )
                Spacer(Modifier.width(if (compact) 2.5.dp else 4.dp))
            }
            Text(
                text = label,
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (compact) 0.3.sp else 0.5.sp,
                maxLines = 1,
                lineHeight = fontSize,
            )
        }
    }
}

/** Soft translucent chip — lighter weight backward compatibility */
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
    val shape = RoundedCornerShape(if (compact) 5.dp else 8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill, shape)
            .border(0.6.dp, border, shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = fontSize,
            fontWeight = if (compact) FontWeight.SemiBold else FontWeight.Bold,
            letterSpacing = if (compact) 0.25.sp else 0.4.sp,
            maxLines = 1,
            lineHeight = fontSize,
        )
    }
}

/** Kept for call sites that pass a solid/gradient style; maps to [LiquidBadge]. */
@Composable
fun ModernBadge(
    label: String,
    textColor: Color,
    background: Brush,
    border: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    fontSize: TextUnit = if (compact) 8.sp else 10.sp,
    horizontalPadding: Dp = if (compact) 4.5.dp else 8.dp,
    verticalPadding: Dp = if (compact) 1.dp else 2.5.dp,
) {
    LiquidBadge(
        label = label,
        textColor = textColor,
        fillBrush = background,
        borderBrush = Brush.verticalGradient(
            listOf(border.copy(alpha = 0.6f), border.copy(alpha = 0.25f))
        ),
        modifier = modifier,
        compact = compact,
        fontSize = fontSize,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
    )
}
