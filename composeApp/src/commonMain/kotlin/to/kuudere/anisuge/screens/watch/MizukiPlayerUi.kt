package com.r3ap3redit.anisurgex.screens.watch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.utils.DownloadTask
import com.r3ap3redit.anisurgex.utils.formatBytesOneDecimal
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

import com.r3ap3redit.anisurgex.theme.AppColors

internal val LocalMizukiHazeState = staticCompositionLocalOf<HazeState?> { null }

internal object MizukiPlayerTokens {
    val OledBlack: Color get() = AppColors.background
    val Amber: Color get() = AppColors.accent
    val AmberSoft: Color get() = AppColors.accent
    val TextPrimary: Color get() = AppColors.text
    val TextSecondary: Color get() = AppColors.textMuted
    val TextTertiary: Color get() = AppColors.textDim
    val Glass: Color get() = AppColors.surfaceVariant.copy(alpha = 0.75f)
    val GlassLight: Color get() = if (AppColors.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f)
    val Border: Color get() = AppColors.border
    val BorderBright: Color get() = if (AppColors.isDark) Color.White.copy(alpha = 0.22f) else AppColors.border.copy(alpha = 0.6f)
    val PanelShape = RoundedCornerShape(20.dp)
    val CardShape = RoundedCornerShape(16.dp)
    val TouchTarget = 44.dp
}

@Composable
internal fun Modifier.mizukiGlass(
    shape: Shape = MizukiPlayerTokens.PanelShape,
    selected: Boolean = false,
): Modifier {
    val hazeState = LocalMizukiHazeState.current
    val clipped = clip(shape)
    val opticalGlass = if (hazeState != null) {
        clipped.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                tints = listOf(
                    HazeTint(AppColors.surface.copy(alpha = if (selected) 0.60f else 0.52f)),
                    HazeTint(AppColors.text.copy(alpha = if (selected) 0.10f else 0.04f)),
                ),
                blurRadius = if (selected) 36.dp else 30.dp,
                noiseFactor = 0.02f,
            ),
        )
    } else {
        clipped
    }
    return opticalGlass.background(
        Brush.verticalGradient(
            listOf(
                AppColors.text.copy(alpha = if (selected) 0.15f else 0.08f),
                if (selected) AppColors.accent.copy(alpha = 0.22f) else AppColors.surfaceVariant.copy(alpha = 0.68f),
                if (selected) AppColors.accent.copy(alpha = 0.15f) else AppColors.surface.copy(alpha = 0.76f),
            ),
        ),
    )
    .border(
        BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    if (selected) MizukiPlayerTokens.Amber.copy(alpha = 0.65f)
                    else AppColors.border.copy(alpha = 0.45f),
                    if (selected) MizukiPlayerTokens.Amber.copy(alpha = 0.30f)
                    else AppColors.border.copy(alpha = 0.12f),
                ),
            ),
        ),
        shape,
    )
}

internal data class MizukiDockAction(
    val label: String,
    val value: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
internal fun MizukiQuickDock(
    actions: List<MizukiDockAction>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().mizukiGlass().heightIn(min = 78.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEachIndexed { index, action ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp)
                    .clickable(onClick = action.onClick)
                    .padding(horizontal = 4.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    action.icon,
                    contentDescription = "${action.label}, ${action.value}",
                    tint = MizukiPlayerTokens.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    action.label,
                    color = MizukiPlayerTokens.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    action.value,
                    color = MizukiPlayerTokens.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (index != actions.lastIndex) {
                Box(Modifier.width(1.dp).height(44.dp).background(AppColors.text.copy(alpha = 0.10f)))
            }
        }
    }
}

@Composable
internal fun MizukiActionRow(
    actions: List<Pair<MizukiDockAction, Boolean>>,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        actions.forEach { (action, active) ->
            Column(
                modifier = Modifier
                    .widthIn(min = MizukiPlayerTokens.TouchTarget)
                    .clickable(onClick = action.onClick)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Glass icon circle (design: .action-icon-circle)
                Box(
                    Modifier
                        .size(44.dp)
                        .mizukiGlass(CircleShape, selected = active),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        action.icon,
                        contentDescription = action.label,
                        tint = if (active) MizukiPlayerTokens.Amber else MizukiPlayerTokens.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    action.label,
                    color = if (active) MizukiPlayerTokens.AmberSoft else MizukiPlayerTokens.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun MizukiSegmentedSelector(
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().mizukiGlass(RoundedCornerShape(14.dp)).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MizukiPlayerTokens.TouchTarget)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) AppColors.text.copy(alpha = 0.17f) else Color.Transparent)
                    .border(
                        if (isSelected) 1.dp else 0.dp,
                        if (isSelected) AppColors.text.copy(alpha = 0.32f) else Color.Transparent,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelected(option) },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (isSelected) {
                        Icon(Icons.Default.Check, null, tint = MizukiPlayerTokens.Amber, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        option,
                        color = if (isSelected) MizukiPlayerTokens.TextPrimary else MizukiPlayerTokens.TextSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp,
                        maxLines = 2,
                        lineHeight = 17.sp,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MizukiSheetHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClose: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon?.let {
            Box(Modifier.size(44.dp).mizukiGlass(CircleShape), contentAlignment = Alignment.Center) {
                Icon(it, null, tint = MizukiPlayerTokens.TextPrimary, modifier = Modifier.size(21.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = MizukiPlayerTokens.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            subtitle?.let {
                Text(
                    it,
                    color = MizukiPlayerTokens.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(44.dp).mizukiGlass(CircleShape),
        ) {
            Icon(Icons.Default.Close, "Close", tint = MizukiPlayerTokens.TextPrimary)
        }
    }
}

@Composable
internal fun MizukiDownloadActivityPanel(
    task: DownloadTask,
    modifier: Modifier = Modifier,
    onPauseResume: () -> Unit,
    onCancel: () -> Unit,
) {
    val progress = task.progress.coerceIn(0f, 1f)
    val downloadedBytes = task.downloadedBytes.takeIf { it > 0L } ?: task.localSizeBytes.takeIf { it > 0L }
    val totalBytes = task.totalBytes.takeIf { it > 0L }
    val byteProgress = when {
        downloadedBytes != null && totalBytes != null ->
            "${formatBytesOneDecimal(downloadedBytes)} of ${formatBytesOneDecimal(totalBytes)}"
        downloadedBytes != null -> formatBytesOneDecimal(downloadedBytes)
        else -> null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .mizukiGlass(RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!task.coverImage.isNullOrBlank()) {
                AsyncImage(
                    task.coverImage,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp, 44.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    when {
                        task.status.startsWith("Failed") -> "Download failed"
                        task.status == "Finished" -> "Episode ${task.episodeNumber} downloaded"
                        task.isPaused -> "Download paused"
                        else -> "Downloading Episode ${task.episodeNumber}"
                    },
                    color = MizukiPlayerTokens.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (byteProgress != null || task.eta.isNotBlank()) {
                    Text(
                        listOfNotNull(byteProgress, task.eta.takeIf { it.isNotBlank() }).joinToString(" · "),
                        color = MizukiPlayerTokens.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    listOfNotNull(
                        task.audioLang?.uppercase(),
                        task.selectedSubtitleLabels.firstOrNull()?.let { "$it subtitles" },
                        task.downloadSpeed.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { task.status },
                    color = MizukiPlayerTokens.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = MizukiPlayerTokens.Amber,
                    trackColor = AppColors.text.copy(alpha = 0.13f),
                    strokeWidth = 4.dp,
                )
                Text("${(progress * 100).toInt()}%", color = AppColors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPauseResume,
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                border = BorderStroke(1.dp, MizukiPlayerTokens.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MizukiPlayerTokens.TextPrimary),
            ) {
                Icon(if (task.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (task.isPaused) "Resume" else "Pause")
            }
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                border = BorderStroke(1.dp, MizukiPlayerTokens.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MizukiPlayerTokens.TextPrimary),
            ) {
                Icon(Icons.Default.Cancel, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cancel")
            }
        }
    }
}

@Composable
internal fun MizukiRangeGrid(
    totalEpisodes: Int,
    selectedStart: Int,
    columns: Int,
    onSelected: (Int) -> Unit,
) {
    val starts = if (totalEpisodes > 0) (1..totalEpisodes step 100).toList() else listOf(1)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        starts.chunked(columns.coerceAtLeast(2)).forEach { rowStarts ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowStarts.forEach { start ->
                    val end = (start + 99).coerceAtMost(totalEpisodes)
                    val selected = start == selectedStart
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) AppColors.text else AppColors.text.copy(alpha = 0.055f))
                            .border(
                                1.dp,
                                if (selected) AppColors.text else MizukiPlayerTokens.Border,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelected(start) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (selected) Icon(Icons.Default.Check, "Selected", tint = Color.Black, modifier = Modifier.size(16.dp))
                            Text(
                                "$start–$end",
                                color = if (selected) Color.Black else MizukiPlayerTokens.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
                repeat(columns.coerceAtLeast(2) - rowStarts.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
