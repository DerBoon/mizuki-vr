package com.r3ap3redit.anisurgex.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.AppColors

/**
 * Compact glass pill used for stream connect / server switch / buffering.
 * Same visual language as the popular "Anikage → Anitaku" failover chip.
 */
enum class PlaybackStatusKind {
    /** Opening a server / quality — spinner + accent label. */
    Connecting,
    /** Auto failover: strikethrough from → accent to. */
    Switching,
    /** Brief success flash after connect. */
    Connected,
    /** Hard failure. */
    Error,
    /** Mid-play rebuffer after seek / slow network. */
    Buffering,
}

@Composable
fun PlaybackStatusPill(
    kind: PlaybackStatusKind,
    modifier: Modifier = Modifier,
    /** Destination / current server label (e.g. "Anitaku"). */
    toLabel: String? = null,
    /** Previous server when [kind] is [PlaybackStatusKind.Switching]. */
    fromLabel: String? = null,
    /** Free-form fallback when labels aren't available. */
    message: String? = null,
    /** Animate enter/exit like a toast. */
    animated: Boolean = true,
) {
    val isConnected = kind == PlaybackStatusKind.Connected
    val isError = kind == PlaybackStatusKind.Error
    val showSpinner = kind == PlaybackStatusKind.Connecting ||
        kind == PlaybackStatusKind.Switching ||
        kind == PlaybackStatusKind.Buffering

    val borderColors = when {
        isConnected -> listOf(
            Color(0xFF4ADE80).copy(alpha = 0.85f),
            Color(0xFF3B82F6).copy(alpha = 0.55f),
            Color(0xFF4ADE80).copy(alpha = 0.85f),
        )
        isError -> listOf(
            Color(0xFFF87171).copy(alpha = 0.85f),
            Color(0xFFFB923C).copy(alpha = 0.55f),
            Color(0xFFF87171).copy(alpha = 0.85f),
        )
        else -> listOf(
            AppColors.accent.copy(alpha = 0.85f),
            Color(0xFF3B82F6).copy(alpha = 0.6f),
            AppColors.accent.copy(alpha = 0.85f),
        )
    }

    val content: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = AppColors.surface.copy(alpha = 0.92f),
            shadowElevation = 8.dp,
            modifier = Modifier
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(borderColors),
                    ),
                    shape = RoundedCornerShape(999.dp),
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    showSpinner -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AppColors.accent,
                            strokeWidth = 2.dp,
                            trackColor = AppColors.accent.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round,
                        )
                    }
                    isConnected -> {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    isError -> {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                when {
                    // Failover: Anikage → Anitaku
                    !fromLabel.isNullOrBlank() && !toLabel.isNullOrBlank() -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                fromLabel,
                                color = AppColors.textDim,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textDecoration = TextDecoration.LineThrough,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = AppColors.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                toLabel,
                                color = AppColors.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // Connecting / Buffering with a server name
                    !toLabel.isNullOrBlank() -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                toLabel,
                                color = AppColors.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val hint = when (kind) {
                                PlaybackStatusKind.Buffering -> "Buffering"
                                PlaybackStatusKind.Connecting -> "Connecting"
                                PlaybackStatusKind.Connected -> "Connected"
                                else -> null
                            }
                            if (hint != null) {
                                Text(
                                    "·  $hint",
                                    color = AppColors.textDim,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    !message.isNullOrBlank() -> {
                        Text(
                            message,
                            color = when {
                                isConnected -> Color(0xFF4ADE80)
                                isError -> Color(0xFFFCA5A5)
                                else -> AppColors.text
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (animated) {
        AnimatedVisibility(
            visible = true,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(250)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(200)),
            modifier = modifier,
        ) {
            content()
        }
    } else {
        androidx.compose.foundation.layout.Box(modifier) {
            content()
        }
    }
}
