package com.r3ap3redit.anisurgex.screens.settings

import com.r3ap3redit.anisurgex.theme.AppColors
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.utils.RequestNotificationPermission
import com.r3ap3redit.anisurgex.utils.hasNotificationPermission

private val NotificationPanelShape = RoundedCornerShape(18.dp)
private val NotificationRowShape = RoundedCornerShape(12.dp)

@Composable
fun NotificationsTab(
    enabled: Boolean,
    newEpisodes: Boolean,
    reminderMinutes: Int,
    hasChanges: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onNewEpisodesChange: (Boolean) -> Unit,
    onReminderMinutesChange: (Int) -> Unit,
    onSave: () -> Unit,
    showPageHeader: Boolean = true,
) {
    val strings = LocalAppStrings.current
    var requestingPermission by remember { mutableStateOf(false) }
    val reminderOptions = remember {
        listOf(0 to "At release", 10 to "10 min", 30 to "30 min", 60 to "1 hour")
    }
    val changeEnabled: (Boolean) -> Unit = { checked ->
        if (checked && !isDesktopPlatform && !hasNotificationPermission()) {
            requestingPermission = true
        } else {
            onEnabledChange(checked)
        }
    }

    if (requestingPermission) {
        RequestNotificationPermission { granted ->
            requestingPermission = false
            if (granted) onEnabledChange(true)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = strings.notifications,
                subtitle = "Choose what reaches you and where every alert opens",
                icon = Icons.Rounded.NotificationsActive,
            )
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val useColumns = isDesktopPlatform && maxWidth >= 880.dp
            if (useColumns) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    NotificationOverviewPanel(
                        enabled = enabled,
                        masterTitle = strings.pushNotifications,
                        enabledSummary = strings.notificationsEnabledSummary,
                        disabledSummary = strings.disabled,
                        onEnabledChange = changeEnabled,
                        modifier = Modifier.weight(1.08f).heightIn(min = 376.dp),
                    )
                    Column(
                        modifier = Modifier.weight(0.92f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        EpisodeAlertsPanel(
                            enabled = enabled,
                            newEpisodes = newEpisodes,
                            reminderMinutes = reminderMinutes,
                            reminderOptions = reminderOptions,
                            onNewEpisodesChange = onNewEpisodesChange,
                            onReminderMinutesChange = onReminderMinutesChange,
                        )
                        NotificationDestinationPanel()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NotificationOverviewPanel(
                        enabled = enabled,
                        masterTitle = strings.pushNotifications,
                        enabledSummary = strings.notificationsEnabledSummary,
                        disabledSummary = strings.disabled,
                        onEnabledChange = changeEnabled,
                    )
                    EpisodeAlertsPanel(
                        enabled = enabled,
                        newEpisodes = newEpisodes,
                        reminderMinutes = reminderMinutes,
                        reminderOptions = reminderOptions,
                        onNewEpisodesChange = onNewEpisodesChange,
                        onReminderMinutesChange = onReminderMinutesChange,
                    )
                    NotificationDestinationPanel()
                }
            }
        }

        if (hasChanges) {
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.text,
                    contentColor = Color.Black,
                ),
            ) {
                Text(strings.saveChanges, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NotificationOverviewPanel(
    enabled: Boolean,
    masterTitle: String,
    enabledSummary: String,
    disabledSummary: String,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    NotificationGlassPanel(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Notification center",
                    color = AppColors.text,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Personal alerts without the noise",
                    color = MizukiPlayerTokens.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            NotificationStatusPill(enabled)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .mizukiGlass(NotificationRowShape, selected = enabled)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NotificationIconTile(Icons.Rounded.NotificationsActive, selected = enabled)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(masterTitle, color = AppColors.text, fontWeight = FontWeight.SemiBold)
                Text(
                    if (enabled) enabledSummary else disabledSummary,
                    color = MizukiPlayerTokens.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            NotificationSwitch(enabled, true, onEnabledChange)
        }

        Box(Modifier.fillMaxWidth().height(0.6.dp).background(AppColors.text.copy(alpha = 0.07f)))
        NotificationFeatureRow(
            Icons.Rounded.Tag,
            "Mentions and replies",
            "Alerts addressed to you open and highlight that exact message.",
        )
        NotificationFeatureRow(
            Icons.Rounded.PushPin,
            "Pinned messages",
            "Important pinned posts open directly in their chat context.",
        )
        NotificationFeatureRow(
            Icons.Rounded.Campaign,
            "Staff announcements",
            "Community announcements stay distinct from ordinary chat alerts.",
        )
    }
}

@Composable
private fun EpisodeAlertsPanel(
    enabled: Boolean,
    newEpisodes: Boolean,
    reminderMinutes: Int,
    reminderOptions: List<Pair<Int, String>>,
    onNewEpisodesChange: (Boolean) -> Unit,
    onReminderMinutesChange: (Int) -> Unit,
) {
    NotificationGlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "New episode alerts",
                    color = AppColors.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "For saved anime, except titles in Dropped",
                    color = MizukiPlayerTokens.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            NotificationSwitch(newEpisodes, enabled, onNewEpisodesChange)
        }

        Box(Modifier.fillMaxWidth().height(0.6.dp).background(AppColors.text.copy(alpha = 0.07f)))
        Text(
            "Notify me",
            color = AppColors.text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val oneRow = maxWidth >= 480.dp
            if (oneRow) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    reminderOptions.forEach { option ->
                        ReminderChip(option, reminderMinutes, enabled && newEpisodes, onReminderMinutesChange, Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reminderOptions.chunked(2).forEach { options ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            options.forEach { option ->
                                ReminderChip(option, reminderMinutes, enabled && newEpisodes, onReminderMinutesChange, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderChip(
    option: Pair<Int, String>,
    reminderMinutes: Int,
    enabled: Boolean,
    onReminderMinutesChange: (Int) -> Unit,
    modifier: Modifier,
) {
    val (minutes, label) = option
    val selected = reminderMinutes == minutes
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) AppColors.text.copy(alpha = 0.14f)
                else AppColors.text.copy(alpha = 0.05f)
            )
            .border(
                0.8.dp,
                if (selected) AppColors.text.copy(alpha = 0.28f)
                else AppColors.text.copy(alpha = 0.08f),
                RoundedCornerShape(8.dp)
            )
            .clickable(enabled = enabled) { onReminderMinutesChange(minutes) },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) AppColors.text else AppColors.text.copy(alpha = 0.65f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NotificationDestinationPanel() {
    NotificationGlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NotificationIconTile(Icons.Rounded.CheckCircle, selected = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Precise destination",
                    color = AppColors.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Notification taps preserve the target message on cold start and while the app is open.",
                    color = MizukiPlayerTokens.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun NotificationGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(NotificationPanelShape)
            .background(DockFrostCardBrush)
            .border(1.dp, DockFrostBorderBrush, NotificationPanelShape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        content()
    }
}

@Composable
private fun NotificationFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        NotificationIconTile(icon, selected = false)
        Column(Modifier.weight(1f)) {
            Text(title, color = AppColors.text, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                color = AppColors.text.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun NotificationIconTile(icon: ImageVector, selected: Boolean) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color(0xFF34C759).copy(alpha = 0.15f) else AppColors.text.copy(alpha = 0.08f))
            .border(
                0.8.dp,
                if (selected) Color(0xFF34C759).copy(alpha = 0.30f) else AppColors.text.copy(alpha = 0.12f),
                RoundedCornerShape(9.dp)
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF34C759) else AppColors.text.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun NotificationStatusPill(active: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) Color(0xFF34C759).copy(alpha = 0.18f) else AppColors.text.copy(alpha = 0.08f))
            .border(0.8.dp, if (active) Color(0xFF34C759).copy(alpha = 0.35f) else AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            if (active) "Active" else "Disabled",
            color = if (active) Color(0xFF34C759) else AppColors.text.copy(alpha = 0.60f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun NotificationSwitch(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SkeuoSwitch(
        checked = checked,
        enabled = enabled,
        onCheckedChange = onCheckedChange,
        activeColor = Color(0xFF34C759),
    )
}
