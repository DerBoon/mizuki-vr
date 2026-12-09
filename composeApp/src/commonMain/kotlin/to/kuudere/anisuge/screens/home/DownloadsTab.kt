package com.r3ap3redit.anisurgex.screens.home

import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.utils.DownloadManager
import com.r3ap3redit.anisurgex.utils.DownloadTask
import com.r3ap3redit.anisurgex.utils.padTwo
import com.r3ap3redit.anisurgex.ui.ConfirmDialog
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform

private fun formatDuration(seconds: Double): String {
    val totalSeconds = seconds.toInt()
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return if (mins >= 60) {
        val hrs = mins / 60
        val remainingMins = mins % 60
        "$hrs:${padTwo(remainingMins)}:${padTwo(secs)}"
    } else {
        "${padTwo(mins)}:${padTwo(secs)}"
    }
}


// ── Downloads Tab (home-quality, offline-first) ───────────────────────────

private enum class DownloadsFilter { All, Active, Ready, Failed }

private data class DownloadAnimeGroup(
    val animeId: String,
    val title: String,
    val coverImage: String?,
    val tasks: List<DownloadTask>,
    val priority: Int,
    val latestIndex: Int,
)

private fun downloadTaskPriority(task: DownloadTask): Int = when {
    task.status.startsWith("Downloading") -> 0
    task.status == "Fetching stream..." -> 0
    task.isPaused -> 1
    task.status.startsWith("Failed") -> 2
    isTaskFinishedStatus(task.status) -> 3
    else -> 1
}

private fun isTaskFinishedStatus(status: String): Boolean =
    DownloadManager.isDownloadFinished(status)

private fun isTaskActiveStatus(task: DownloadTask): Boolean =
    !isTaskFinishedStatus(task.status) && !task.status.startsWith("Failed")

private fun taskMatchesFilter(task: DownloadTask, filter: DownloadsFilter): Boolean = when (filter) {
    DownloadsFilter.All -> true
    DownloadsFilter.Active -> isTaskActiveStatus(task)
    DownloadsFilter.Ready -> isTaskFinishedStatus(task.status)
    DownloadsFilter.Failed -> task.status.startsWith("Failed")
}

private val DownloadsReadyGreen = Color(0xFF48E27A)

@Composable
fun DownloadsTab(
    onWatchOffline: (String, Int, String, String) -> Unit = { _, _, _, _ -> },
    onExit: () -> Unit = {},
) {
    val tasks by DownloadManager.tasks.collectAsState()
    var filter by remember { mutableStateOf(DownloadsFilter.All) }
    val listState = rememberLazyListState()
    val mobile = !isDesktopPlatform
    val hPad = if (mobile) 16.dp else 20.dp
    val bottomPad = if (mobile) 132.dp else 48.dp

    val finishedCount = remember(tasks) { tasks.count { isTaskFinishedStatus(it.status) } }
    val activeCount = remember(tasks) { tasks.count { isTaskActiveStatus(it) } }
    val failedCount = remember(tasks) { tasks.count { it.status.startsWith("Failed") } }

    val readyTasks = remember(tasks) {
        tasks.filter { isTaskFinishedStatus(it.status) }
            .sortedByDescending { it.episodeNumber }
    }
    val activeTasks = remember(tasks) {
        tasks.filter { isTaskActiveStatus(it) }
            .sortedWith(compareBy<DownloadTask> { downloadTaskPriority(it) }.thenBy { it.episodeNumber })
    }
    val failedTasks = remember(tasks) {
        tasks.filter { it.status.startsWith("Failed") }
    }

    val filteredTasks = remember(tasks, filter) {
        tasks.filter { taskMatchesFilter(it, filter) }
    }
    val groupedDownloads = remember(filteredTasks) {
        filteredTasks.withIndex()
            .groupBy { it.value.animeId }
            .map { (animeId, indexedTasks) ->
                val groupTasks = indexedTasks
                    .map { it.value }
                    .sortedWith(
                        compareBy<DownloadTask> { downloadTaskPriority(it) }
                            .thenBy { it.episodeNumber },
                    )
                val first = groupTasks.first()
                DownloadAnimeGroup(
                    animeId = animeId,
                    title = first.title,
                    coverImage = groupTasks.firstNotNullOfOrNull { it.coverImage },
                    tasks = groupTasks,
                    priority = groupTasks.minOf { downloadTaskPriority(it) },
                    latestIndex = indexedTasks.maxOf { it.index },
                )
            }
            .sortedWith(
                compareBy<DownloadAnimeGroup> { it.priority }
                    .thenByDescending { it.latestIndex }
                    .thenBy { it.title.lowercase() },
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.background),
    ) {
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPad),
        ) {

            // Header — same weight as home page titles
            item(key = "dl-header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad)
                        .padding(top = if (mobile) 8.dp else 4.dp, bottom = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "Downloads",
                            color = AppColors.text,
                            fontSize = if (mobile) 26.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        )
                        if (finishedCount > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MizukiPlayerTokens.Glass)
                                    .border(
                                        BorderStroke(1.dp, DownloadsReadyGreen.copy(alpha = 0.40f)),
                                        RoundedCornerShape(999.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(DownloadsReadyGreen),
                                )
                                Text(
                                    "Offline",
                                    color = DownloadsReadyGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                item(key = "dl-empty") {
                    DownloadsEmptyState(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 56.dp, bottom = 40.dp),
                    )
                }
            } else {
                // Only show filters when there's something to split
                if (activeCount > 0 || failedCount > 0 || finishedCount > 3) {
                    item(key = "dl-filters") {
                        DownloadsFilterPills(
                            filter = filter,
                            activeCount = activeCount,
                            readyCount = finishedCount,
                            failedCount = failedCount,
                            onFilterChange = { filter = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad)
                                .padding(top = 12.dp, bottom = 16.dp),
                        )
                    }
                } else {
                    item(key = "dl-filters-spacer") { Spacer(Modifier.height(12.dp)) }
                }

                when (filter) {
                    DownloadsFilter.All, DownloadsFilter.Ready -> {
                        val showReady = filter != DownloadsFilter.Active && readyTasks.isNotEmpty()
                        if (showReady) {
                            val featured = readyTasks.first()
                            val moreReady = readyTasks.drop(1)

                            // Featured hero — fills the page like home continue/hero
                            item(key = "dl-featured") {
                                DownloadsFeaturedCard(
                                    task = featured,
                                    onWatchOffline = onWatchOffline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad),
                                )
                            }

                            if (moreReady.isNotEmpty()) {
                                item(key = "dl-more-gap") { Spacer(Modifier.height(22.dp)) }
                                item(key = "dl-more-header") {
                                    DownloadsShelfHeader(
                                        title = "More offline",
                                        subtitle = "${moreReady.size}",
                                        modifier = Modifier.padding(horizontal = hPad),
                                    )
                                }
                                item(key = "dl-more-row") {
                                    DownloadsReadyShelf(
                                        tasks = moreReady,
                                        onWatchOffline = onWatchOffline,
                                    )
                                }
                            }
                            item(key = "dl-ready-gap") { Spacer(Modifier.height(24.dp)) }
                        }

                        if (filter == DownloadsFilter.All && activeTasks.isNotEmpty()) {
                            item(key = "dl-active-header") {
                                DownloadsShelfHeader(
                                    title = "In progress",
                                    subtitle = "$activeCount",
                                    modifier = Modifier.padding(horizontal = hPad),
                                )
                            }
                            item(key = "dl-active-list") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    activeTasks.forEach { task -> DownloadActiveCard(task = task) }
                                }
                            }
                            item(key = "dl-active-gap") { Spacer(Modifier.height(24.dp)) }
                        }

                        if (filter == DownloadsFilter.All && failedTasks.isNotEmpty()) {
                            item(key = "dl-failed-header") {
                                DownloadsShelfHeader(
                                    title = "Needs attention",
                                    subtitle = "$failedCount",
                                    modifier = Modifier.padding(horizontal = hPad),
                                )
                            }
                            item(key = "dl-failed-list") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    failedTasks.forEach { task -> DownloadFailedCard(task = task) }
                                }
                            }
                            item(key = "dl-failed-gap") { Spacer(Modifier.height(24.dp)) }
                        }

                        // Library by series only when useful (multi-series / mixed / many eps)
                        val needsLibrary = filter == DownloadsFilter.All && (
                            groupedDownloads.size > 1 ||
                                (activeCount > 0 && finishedCount > 0) ||
                                readyTasks.size > 4
                            )
                        if (needsLibrary) {
                            item(key = "dl-lib-header") {
                                DownloadsShelfHeader(
                                    title = "By series",
                                    subtitle = "${groupedDownloads.size}",
                                    modifier = Modifier.padding(horizontal = hPad),
                                )
                            }
                            item(key = "dl-lib-list") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    groupedDownloads.forEach { group ->
                                        DownloadSeriesCard(
                                            group = group,
                                            onWatchOffline = onWatchOffline,
                                        )
                                    }
                                }
                            }
                        }

                        if (filter == DownloadsFilter.Ready && readyTasks.isEmpty()) {
                            item(key = "dl-ready-empty") {
                                Box(
                                    Modifier.fillMaxWidth().padding(top = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("No offline episodes yet", color = AppColors.textDim, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    DownloadsFilter.Active -> {
                        if (activeTasks.isEmpty()) {
                            item(key = "dl-active-empty") {
                                Box(
                                    Modifier.fillMaxWidth().padding(top = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Nothing downloading", color = AppColors.textDim, fontSize = 14.sp)
                                }
                            }
                        } else {
                            item(key = "dl-active-only") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    activeTasks.forEach { task -> DownloadActiveCard(task = task) }
                                }
                            }
                        }
                    }

                    DownloadsFilter.Failed -> {
                        if (failedTasks.isEmpty()) {
                            item(key = "dl-failed-empty") {
                                Box(
                                    Modifier.fillMaxWidth().padding(top = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("No failed downloads", color = AppColors.textDim, fontSize = 14.sp)
                                }
                            }
                        } else {
                            item(key = "dl-failed-only") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    failedTasks.forEach { task -> DownloadFailedCard(task = task) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadsShelfHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            color = AppColors.text,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
        )
        if (!subtitle.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MizukiPlayerTokens.Glass)
                    .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(AppColors.accent),
                    )
                    Text(
                        subtitle,
                        color = AppColors.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsFilterPills(
    filter: DownloadsFilter,
    activeCount: Int,
    readyCount: Int,
    failedCount: Int,
    onFilterChange: (DownloadsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DownloadsPill(
            label = "All",
            selected = filter == DownloadsFilter.All,
            onClick = { onFilterChange(DownloadsFilter.All) },
        )
        DownloadsPill(
            label = if (activeCount > 0) "Active · $activeCount" else "Active",
            selected = filter == DownloadsFilter.Active,
            onClick = { onFilterChange(DownloadsFilter.Active) },
        )
        DownloadsPill(
            label = if (readyCount > 0) "Ready · $readyCount" else "Ready",
            selected = filter == DownloadsFilter.Ready,
            onClick = { onFilterChange(DownloadsFilter.Ready) },
            accent = DownloadsReadyGreen,
        )
        if (failedCount > 0) {
            DownloadsPill(
                label = "Failed · $failedCount",
                selected = filter == DownloadsFilter.Failed,
                onClick = { onFilterChange(DownloadsFilter.Failed) },
                accent = AppColors.error,
            )
        }
    }
}

@Composable
private fun DownloadsPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = AppColors.accent,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val bgBrush = if (selected) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = 0.28f),
                accent.copy(alpha = 0.14f),
            ),
        )
    } else if (hovered) {
        SolidColor(MizukiPlayerTokens.GlassLight)
    } else {
        SolidColor(MizukiPlayerTokens.Glass)
    }

    val border = if (selected) {
        BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = 0.90f),
                    accent.copy(alpha = 0.45f),
                ),
            ),
        )
    } else if (hovered) {
        BorderStroke(1.dp, MizukiPlayerTokens.BorderBright)
    } else {
        BorderStroke(1.dp, MizukiPlayerTokens.Border)
    }

    val textColor = if (selected) AppColors.text else AppColors.text.copy(alpha = 0.85f)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(border, RoundedCornerShape(999.dp))
            .hoverable(inter)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = (-0.1).sp,
        )
    }
}

@Composable
private fun DownloadsEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MizukiPlayerTokens.Glass)
                .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Outlined.Download,
                contentDescription = null,
                tint = AppColors.accent.copy(alpha = 0.85f),
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "Your offline library is empty",
            color = AppColors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Grab episodes from any anime page.\nThey appear here and play without a connection.",
            color = AppColors.textMuted,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun DownloadsFeaturedCard(
    task: DownloadTask,
    onWatchOffline: (String, Int, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mobile = !isDesktopPlatform
    var showConfirm by remember(task.id) { mutableStateOf(false) }
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val corner = if (mobile) 20.dp else 22.dp

    fun play() {
        task.localPath?.let {
            onWatchOffline(task.animeId, task.episodeNumber, it, task.title)
        }
    }

    Column(modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (mobile) 16f / 10f else 21f / 9f)
                .clip(RoundedCornerShape(corner))
                .background(MizukiPlayerTokens.Glass)
                .border(
                    BorderStroke(
                        1.dp,
                        if (hovered) MizukiPlayerTokens.BorderBright else MizukiPlayerTokens.Border,
                    ),
                    RoundedCornerShape(corner),
                )
                .hoverable(inter)
                .clickable(onClick = ::play),
        ) {
            if (task.coverImage != null) {
                AsyncImage(
                    model = task.coverImage,
                    contentDescription = task.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(MizukiPlayerTokens.Glass))
            }
            // Cinematic scrims
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.45f to Color.Transparent,
                            1f to Color(0xE8050508),
                        ),
                    ),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 0.50f),
                            0.55f to Color.Transparent,
                        ),
                    ),
            )

            // Top chips
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "OFFLINE",
                    color = DownloadsReadyGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(DownloadsReadyGreen.copy(alpha = 0.16f))
                        .border(0.5.dp, DownloadsReadyGreen.copy(alpha = 0.40f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Text(
                    "EP ${task.episodeNumber}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.50f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Overflow actions
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MizukiPlayerTokens.Glass)
                        .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), CircleShape)
                        .clickable {
                            task.localPath?.let {
                                com.r3ap3redit.anisurgex.utils.openDirectory(it)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Folder, "Folder", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MizukiPlayerTokens.Glass)
                        .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), CircleShape)
                        .clickable { showConfirm = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Close, "Delete", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            // Bottom floating liquid frosted glass panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MizukiPlayerTokens.Glass)
                    .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            task.title,
                            color = Color.White,
                            fontSize = if (mobile) 16.sp else 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            buildString {
                                append("Episode ${task.episodeNumber}")
                                if (task.localSizeBytes > 0L) {
                                    append("  ·  ")
                                    append(com.r3ap3redit.anisurgex.utils.formatFileSize(task.localSizeBytes))
                                }
                                append("  ·  Ready offline")
                            },
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        Modifier
                            .size(if (mobile) 46.dp else 50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White, Color(0xFFE2E8F0)),
                                ),
                            )
                            .clickable(onClick = ::play),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp).offset(x = 1.dp),
                        )
                    }
                }
            }
        }
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Delete downloaded files?",
            message = "\"${task.title}\" Episode ${task.episodeNumber} will be deleted from device storage.",
            confirmLabel = "Delete",
            onConfirm = {
                DownloadManager.deleteTaskFiles(task.id)
                showConfirm = false
            },
            onDismiss = { showConfirm = false },
        )
    }
}

/** Horizontal shelf of ready episodes — matches Continue Watching card language. */
@Composable
private fun DownloadsReadyShelf(
    tasks: List<DownloadTask>,
    onWatchOffline: (String, Int, String, String) -> Unit,
) {
    val mobile = !isDesktopPlatform
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = if (mobile) 16.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(if (mobile) 12.dp else 14.dp),
        modifier = Modifier.draggable(
            orientation = Orientation.Horizontal,
            state = rememberDraggableState { delta ->
                scope.launch { listState.scrollBy(-delta) }
            },
        ),
    ) {
        items(tasks, key = { it.id }) { task ->
            DownloadsReadyCard(
                task = task,
                onPlay = {
                    task.localPath?.let {
                        onWatchOffline(task.animeId, task.episodeNumber, it, task.title)
                    }
                },
                onDelete = { DownloadManager.deleteTaskFiles(task.id) },
                onFolder = {
                    task.localPath?.let { com.r3ap3redit.anisurgex.utils.openDirectory(it) }
                },
            )
        }
    }
}

@Composable
private fun DownloadsReadyCard(
    task: DownloadTask,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onFolder: () -> Unit,
) {
    val mobile = !isDesktopPlatform
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    var showConfirm by remember(task.id) { mutableStateOf(false) }
    val cardW = if (mobile) 180.dp else 220.dp
    val corner = if (mobile) 16.dp else 16.dp
    val scale by animateFloatAsState(
        if (hovered) 1.02f else 1f,
        tween(160),
        label = "dl-ready-scale",
    )

    Column(
        Modifier
            .width(cardW)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverable(inter)
            .clickable(onClick = onPlay),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(corner))
                .background(MizukiPlayerTokens.Glass)
                .border(
                    BorderStroke(
                        1.dp,
                        if (hovered) MizukiPlayerTokens.BorderBright else MizukiPlayerTokens.Border,
                    ),
                    RoundedCornerShape(corner),
                ),
        ) {
            if (task.coverImage != null) {
                AsyncImage(
                    model = task.coverImage,
                    contentDescription = task.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(MizukiPlayerTokens.Glass))
            }
            // Gradient foot
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xE8050508)),
                        ),
                    ),
            )
            // Ready badge
            Text(
                "OFFLINE",
                color = DownloadsReadyGreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DownloadsReadyGreen.copy(alpha = 0.16f))
                    .border(0.5.dp, DownloadsReadyGreen.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            )
            Text(
                "EP ${task.episodeNumber}",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            )
            if (hovered || mobile) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (hovered) 1f else 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp).offset(x = 1.dp),
                    )
                }
            }
            if (hovered) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MizukiPlayerTokens.Glass)
                            .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), CircleShape)
                            .clickable(onClick = onFolder),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Folder, "Folder", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MizukiPlayerTokens.Glass)
                            .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), CircleShape)
                            .clickable { showConfirm = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Close, "Delete", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(if (mobile) 7.dp else 8.dp))
        Text(
            task.title,
            color = AppColors.text.copy(alpha = 0.92f),
            fontSize = if (mobile) 12.5.sp else 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            buildString {
                append("Episode ${task.episodeNumber}")
                if (task.localSizeBytes > 0L) {
                    append(" · ")
                    append(com.r3ap3redit.anisurgex.utils.formatFileSize(task.localSizeBytes))
                }
            },
            color = AppColors.textDim,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Delete downloaded files?",
            message = "\"${task.title}\" Episode ${task.episodeNumber} will be deleted from device storage.",
            confirmLabel = "Delete",
            onConfirm = {
                onDelete()
                showConfirm = false
            },
            onDismiss = { showConfirm = false },
        )
    }
}

@Composable
private fun DownloadActiveCard(task: DownloadTask) {
    val manager = DownloadManager
    var showConfirm by remember(task.id) { mutableStateOf(false) }
    val progress by animateFloatAsState(
        task.progress.coerceIn(0f, 1f),
        tween(220, easing = FastOutSlowInEasing),
        label = "active-p",
    )
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (hovered) MizukiPlayerTokens.GlassLight else MizukiPlayerTokens.Glass)
            .border(
                BorderStroke(
                    1.dp,
                    if (hovered) MizukiPlayerTokens.BorderBright else MizukiPlayerTokens.Border,
                ),
                RoundedCornerShape(18.dp),
            )
            .hoverable(inter)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 68.dp, height = 92.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MizukiPlayerTokens.Glass)
                .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(12.dp)),
        ) {
            task.coverImage?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.title,
                color = AppColors.text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Episode ${task.episodeNumber}",
                color = AppColors.textMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = if (task.isPaused) AppColors.textMuted else AppColors.accent,
                trackColor = AppColors.text.copy(alpha = 0.08f),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    when {
                        task.isPaused -> "Paused"
                        task.downloadSpeed.isNotEmpty() -> buildString {
                            append(task.downloadSpeed)
                            if (task.eta.isNotEmpty()) append(" · ${task.eta}")
                        }
                        else -> task.status
                    },
                    color = AppColors.textDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${(progress * 100).toInt()}%",
                    color = AppColors.text.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DownloadIconBtn(
                icon = if (task.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                label = if (task.isPaused) "Resume" else "Pause",
                onClick = {
                    if (task.isPaused) manager.resumeDownload(task.id)
                    else manager.pauseDownload(task.id)
                },
            )
            DownloadIconBtn(
                icon = Icons.Default.Close,
                label = "Remove",
                tint = AppColors.textDim,
                onClick = { showConfirm = true },
            )
        }
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Remove download?",
            message = "\"${task.title}\" Episode ${task.episodeNumber} will be removed from the queue.",
            confirmLabel = "Remove",
            onConfirm = {
                manager.removeTask(task.id)
                showConfirm = false
            },
            onDismiss = { showConfirm = false },
        )
    }
}

@Composable
private fun DownloadFailedCard(task: DownloadTask) {
    val manager = DownloadManager
    var showConfirm by remember(task.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MizukiPlayerTokens.Glass)
            .border(
                BorderStroke(1.dp, AppColors.error.copy(alpha = 0.35f)),
                RoundedCornerShape(18.dp),
            )
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 74.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MizukiPlayerTokens.Glass)
                .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(10.dp)),
        ) {
            task.coverImage?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.title,
                color = AppColors.text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Episode ${task.episodeNumber}",
                color = AppColors.textMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                task.status.removePrefix("Failed").trim().trimStart(':', '-', ' ')
                    .ifBlank { "Download failed" },
                color = AppColors.error,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DownloadIconBtn(
            icon = Icons.Default.Close,
            label = "Remove",
            tint = AppColors.error,
            onClick = { showConfirm = true },
        )
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Remove download?",
            message = "\"${task.title}\" Episode ${task.episodeNumber} will be removed.",
            confirmLabel = "Remove",
            onConfirm = {
                manager.removeTask(task.id)
                showConfirm = false
            },
            onDismiss = { showConfirm = false },
        )
    }
}

@Composable
private fun DownloadSeriesCard(
    group: DownloadAnimeGroup,
    onWatchOffline: (String, Int, String, String) -> Unit,
) {
    val ready = group.tasks.count { isTaskFinishedStatus(it.status) }
    val active = group.tasks.count { isTaskActiveStatus(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MizukiPlayerTokens.Glass)
            .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(20.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MizukiPlayerTokens.Glass)
                    .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(12.dp)),
            ) {
                group.coverImage?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    group.title,
                    color = AppColors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    buildString {
                        append("${group.tasks.size} episode")
                        if (group.tasks.size != 1) append("s")
                        if (ready > 0) append(" · $ready ready")
                        if (active > 0) append(" · $active active")
                    },
                    color = AppColors.textDim,
                    fontSize = 12.sp,
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            AppColors.text.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        group.tasks.forEachIndexed { index, task ->
            DownloadSeriesEpisodeRow(
                task = task,
                onWatchOffline = onWatchOffline,
            )
            if (index < group.tasks.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 76.dp)
                        .height(1.dp)
                        .background(AppColors.text.copy(alpha = 0.04f)),
                )
            }
        }
    }
}

@Composable
private fun DownloadSeriesEpisodeRow(
    task: DownloadTask,
    onWatchOffline: (String, Int, String, String) -> Unit,
) {
    val manager = DownloadManager
    var showConfirm by remember(task.id) { mutableStateOf(false) }
    val finished = isTaskFinishedStatus(task.status)
    val failed = task.status.startsWith("Failed")
    val active = isTaskActiveStatus(task)
    val progress by animateFloatAsState(
        task.progress.coerceIn(0f, 1f),
        tween(200),
        label = "series-ep-p",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = finished && !task.localPath.isNullOrBlank()) {
                task.localPath?.let {
                    onWatchOffline(task.animeId, task.episodeNumber, it, task.title)
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 48.dp, height = 64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MizukiPlayerTokens.Glass)
                .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(10.dp)),
        ) {
            task.coverImage?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "EP ${task.episodeNumber}",
                    color = AppColors.text,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Episode ${task.episodeNumber}",
                color = AppColors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                when {
                    finished && task.localSizeBytes > 0L ->
                        "Ready · ${com.r3ap3redit.anisurgex.utils.formatFileSize(task.localSizeBytes)}"
                    finished -> "Ready offline"
                    failed -> "Failed"
                    task.isPaused -> "Paused"
                    active && task.downloadSpeed.isNotEmpty() -> task.downloadSpeed
                    else -> task.status
                },
                color = when {
                    finished -> DownloadsReadyGreen
                    failed -> AppColors.error
                    else -> AppColors.textDim
                },
                fontSize = 12.sp,
            )
            if (active) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = AppColors.accent,
                    trackColor = AppColors.text.copy(alpha = 0.08f),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                finished -> {
                    DownloadIconBtn(
                        icon = Icons.Default.PlayArrow,
                        label = "Play",
                        tint = DownloadsReadyGreen,
                        filled = true,
                        onClick = {
                            task.localPath?.let {
                                onWatchOffline(task.animeId, task.episodeNumber, it, task.title)
                            }
                        },
                    )
                    DownloadIconBtn(
                        icon = Icons.Default.Folder,
                        label = "Folder",
                        onClick = {
                            task.localPath?.let {
                                com.r3ap3redit.anisurgex.utils.openDirectory(it)
                            }
                        },
                    )
                }
                active -> {
                    DownloadIconBtn(
                        icon = if (task.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        label = if (task.isPaused) "Resume" else "Pause",
                        onClick = {
                            if (task.isPaused) manager.resumeDownload(task.id)
                            else manager.pauseDownload(task.id)
                        },
                    )
                }
            }
            DownloadIconBtn(
                icon = Icons.Default.Close,
                label = if (finished) "Delete" else "Remove",
                tint = AppColors.textDim,
                onClick = { showConfirm = true },
            )
        }
    }

    if (showConfirm) {
        ConfirmDialog(
            title = if (finished) "Delete downloaded files?" else "Remove download?",
            message = if (finished) {
                "\"${task.title}\" Episode ${task.episodeNumber} will be deleted from device storage."
            } else {
                "\"${task.title}\" Episode ${task.episodeNumber} will be removed from the queue."
            },
            confirmLabel = if (finished) "Delete" else "Remove",
            onConfirm = {
                if (finished) manager.deleteTaskFiles(task.id) else manager.removeTask(task.id)
                showConfirm = false
            },
            onDismiss = { showConfirm = false },
        )
    }
}

@Composable
private fun DownloadIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = AppColors.textMuted,
    filled: Boolean = false,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                when {
                    filled -> tint.copy(alpha = if (hovered) 0.28f else 0.16f)
                    hovered -> AppColors.text.copy(alpha = 0.12f)
                    else -> AppColors.text.copy(alpha = 0.05f)
                },
            )
            .border(
                BorderStroke(
                    0.5.dp,
                    if (filled) tint.copy(alpha = 0.40f) else AppColors.text.copy(alpha = 0.10f),
                ),
                CircleShape,
            )
            .hoverable(inter)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(if (filled) 20.dp else 17.dp),
        )
    }
}
