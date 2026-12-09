package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.services.AuthDeviceSession
import com.r3ap3redit.anisurgex.platform.TvQrPairingAction
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.theme.AppColors

@Composable
private fun Modifier.bouncyClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    hoverScale: Float = 1.02f,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1.0f
            isPressed -> pressedScale
            isHovered -> hoverScale
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "sessionsBouncyScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

@Composable
fun SessionsTab(
    sessions: List<AuthDeviceSession>,
    isLoading: Boolean,
    revokingId: String?,
    isRevokingOthers: Boolean,
    onRefresh: () -> Unit,
    onRevoke: (String) -> Unit,
    onRevokeOthers: () -> Unit,
    showPageHeader: Boolean = true,
) {
    val refreshInfinite = rememberInfiniteTransition(label = "refreshAnim")
    val refreshAngle by refreshInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshSpin",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = "Sessions",
                subtitle = "Devices signed in · location from IP only",
                icon = Icons.Rounded.Devices,
                iconColor = AppColors.accent,
                trailing = {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AppColors.surfaceVariant.copy(alpha = 0.85f))
                            .border(1.dp, AppColors.border, CircleShape)
                            .bouncyClick(enabled = !isLoading, onClick = onRefresh),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AppColors.accent,
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh",
                                tint = AppColors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AppColors.surfaceVariant.copy(alpha = 0.85f))
                        .border(1.dp, AppColors.border, CircleShape)
                        .bouncyClick(enabled = !isLoading, onClick = onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.accent,
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = AppColors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Link a TV Card
        if (!isAndroidTvPlatform) {
            val tvCardShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(tvCardShape)
                    .background(DockFrostCardBrush)
                    .border(1.dp, DockFrostBorderBrush, tvCardShape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.accent.copy(alpha = 0.15f))
                            .border(0.8.dp, AppColors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = AppColors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Link a TV",
                            color = AppColors.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Text(
                            "Works on any network · no same Wi‑Fi needed",
                            color = AppColors.textMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
                Text(
                    "On your TV open Anisurge and stay on the sign-in screen. Scan the QR code or enter the pairing code.",
                    color = AppColors.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                TvQrPairingAction(
                    enabled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (!isLoading && sessions.isEmpty()) {
            val emptyCardShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(emptyCardShape)
                    .background(DockFrostCardBrush)
                    .border(1.dp, DockFrostBorderBrush, emptyCardShape)
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(AppColors.surfaceVariant)
                        .border(1.dp, AppColors.border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = AppColors.textMuted,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "No session list yet",
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Text(
                    "Sign out and sign in again on this device so it appears here. Older logins before this feature won’t show up.",
                    color = AppColors.textMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        if (sessions.isNotEmpty()) {
            Text(
                "${sessions.size} signed-in device${if (sessions.size == 1) "" else "s"}",
                color = AppColors.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        sessions.forEach { session ->
            SessionDeviceCard(
                session = session,
                isRevoking = revokingId == session.id,
                onRevoke = { onRevoke(session.id) },
            )
        }

        if (sessions.any { !it.current }) {
            OutlinedButton(
                onClick = onRevokeOthers,
                enabled = !isRevokingOthers && revokingId == null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .bouncyClick(enabled = !isRevokingOthers && revokingId == null, onClick = onRevokeOthers),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.error),
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.error.copy(alpha = 0.45f)),
            ) {
                if (isRevokingOthers) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = AppColors.error,
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text("Sign out other devices", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SessionDeviceCard(
    session: AuthDeviceSession,
    isRevoking: Boolean,
    onRevoke: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val isTv = sessionLooksLikeTv(session)
    val deviceIcon = androidx.compose.material.icons.Icons.Rounded.Devices
    val green = Color(0xFF34C759)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DockFrostCardBrush)
            .border(
                1.dp,
                if (session.current) {
                    Brush.verticalGradient(
                        listOf(
                            green.copy(alpha = 0.65f),
                            AppColors.text.copy(alpha = 0.10f),
                            green.copy(alpha = 0.30f),
                        ),
                    )
                } else {
                    DockFrostBorderBrush
                },
                shape,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background((if (session.current) green else AppColors.accent).copy(alpha = 0.16f))
                    .border(0.8.dp, (if (session.current) green else AppColors.accent).copy(alpha = 0.40f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(deviceIcon, null, tint = if (session.current) green else AppColors.accent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    session.deviceName.ifBlank { "Unknown device" },
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        session.os.ifBlank { "Unknown OS" },
                        session.appVersion?.takeIf { it.isNotBlank() }?.let { "App $it" },
                    ).joinToString(" · "),
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                )
            }
            if (session.current) {
                Text(
                    "This device",
                    color = green,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(green.copy(alpha = 0.15f))
                        .border(0.8.dp, green.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            } else if (isTv) {
                Text(
                    "TV",
                    color = AppColors.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppColors.accent.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chips = listOfNotNull(
                session.locationLabel?.takeIf { it.isNotBlank() },
                session.ipAddress?.takeIf { it.isNotBlank() }?.let { "IP $it" },
                "Active ${session.lastSeenAt.take(16).replace('T', ' ')}",
            )
            chips.forEach { label ->
                Text(
                    label,
                    color = AppColors.textMuted,
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppColors.text.copy(alpha = 0.06f))
                        .border(0.5.dp, AppColors.border, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        if (!session.current) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.error.copy(alpha = 0.10f))
                    .border(0.8.dp, AppColors.error.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .bouncyClick(enabled = !isRevoking, onClick = onRevoke)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isRevoking) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.error)
                } else {
                    Text(
                        if (isTv) "Remove TV" else "Sign out this device",
                        color = AppColors.error,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

private fun sessionLooksLikeTv(session: AuthDeviceSession): Boolean {
    val name = session.deviceName
    val os = session.os
    return name.contains("TV", ignoreCase = true) ||
        os.contains("TV", ignoreCase = true) ||
        os.contains("Android TV", ignoreCase = true)
}
