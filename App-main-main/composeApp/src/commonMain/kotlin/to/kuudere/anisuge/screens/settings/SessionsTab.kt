package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.services.AuthDeviceSession
import com.r3ap3redit.anisurgex.platform.TvQrPairingAction
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.theme.AppColors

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
    // Do not use verticalScroll here — SettingsScreen already wraps tab content in a
    // scrollable Column (nested scroll = infinite max height crash).
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = "Sessions",
                subtitle = "Devices signed in · location from IP only",
                icon = Icons.Default.Devices,
                iconColor = Color(0xFF0EA5E9),
                trailing = {
                    IconButton(onClick = onRefresh, enabled = !isLoading) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = AppColors.accent,
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = AppColors.accent)
                        }
                    }
                },
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onRefresh, enabled = !isLoading) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.accent,
                        )
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = AppColors.accent)
                    }
                }
            }
        }

        // Phone / desktop: link a TV via cloud code (no same Wi‑Fi).
        if (!isAndroidTvPlatform) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.surface)
                    .border(0.5.dp, AppColors.border, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Link a TV",
                    color = AppColors.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Text(
                    "Open Anisurge on your TV, scan the QR or enter the code below. The TV will appear in this list.",
                    color = AppColors.text.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                )
                TvQrPairingAction(
                    enabled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (!isLoading && sessions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.surface)
                    .border(0.5.dp, AppColors.border, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Default.Devices,
                    contentDescription = null,
                    tint = AppColors.text.copy(alpha = 0.45f),
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "No session list yet",
                    color = AppColors.text,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Sign out and sign in again on this device so it appears here. Older logins before this feature won’t show up.",
                    color = AppColors.text.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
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
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.error),
            ) {
                if (isRevokingOthers) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = AppColors.error,
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text("Sign out other devices")
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SessionDeviceCard(
    session: AuthDeviceSession,
    isRevoking: Boolean,
    onRevoke: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val isTv = sessionLooksLikeTv(session)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surface, shape)
            .border(
                0.5.dp,
                if (session.current) AppColors.accent.copy(alpha = 0.55f) else AppColors.border,
                shape,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                session.deviceName.ifBlank { "Unknown device" },
                color = AppColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isTv) {
                    Text(
                        "TV",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF38BDF8).copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (session.current) {
                    Text(
                        "This device",
                        color = AppColors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Text(session.os.ifBlank { "Unknown OS" }, color = AppColors.text.copy(alpha = 0.8f), fontSize = 13.sp)
        session.appVersion?.takeIf { it.isNotBlank() }?.let {
            Text("App $it", color = AppColors.text.copy(alpha = 0.55f), fontSize = 12.sp)
        }
        session.locationLabel?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = AppColors.text.copy(alpha = 0.7f), fontSize = 12.sp)
        }
        session.ipAddress?.takeIf { it.isNotBlank() }?.let {
            Text("IP $it", color = AppColors.text.copy(alpha = 0.45f), fontSize = 11.sp)
        }
        Text(
            "Last active ${session.lastSeenAt.take(16).replace('T', ' ')}",
            color = AppColors.text.copy(alpha = 0.45f),
            fontSize = 11.sp,
        )
        if (!session.current) {
            TextButton(
                onClick = onRevoke,
                enabled = !isRevoking,
                modifier = Modifier.align(Alignment.End),
            ) {
                if (isRevoking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = AppColors.error,
                    )
                } else {
                    Text(
                        if (isTv) "Remove TV" else "Remove",
                        color = AppColors.error,
                        fontWeight = FontWeight.SemiBold,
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
