package com.r3ap3redit.anisurgex.screens.watchlist

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.AnimeCard
import com.r3ap3redit.anisurgex.ui.OfflineState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WatchlistScreen(
    viewModel: WatchlistViewModel,
    onAnimeClick: (String) -> Unit,
    onExit: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val showFullAnimeTitles by com.r3ap3redit.anisurgex.AppComponent.settingsStore.showFullAnimeTitlesFlow.collectAsState(
        initial = false
    )
    val selectedList = normalizeLibraryFolder(state.selectedFolder)
    var searchQuery by remember { mutableStateOf(state.searchQuery) }
    var showFilterSheet by remember { mutableStateOf(false) }

    com.r3ap3redit.anisurgex.platform.PlatformBackHandler(enabled = showFilterSheet || searchQuery.isNotEmpty() || selectedList != "ALL") {
        if (showFilterSheet) {
            showFilterSheet = false
        } else if (searchQuery.isNotEmpty()) {
            searchQuery = ""
            viewModel.onSearchQueryChange("")
        } else if (selectedList != "ALL") {
            viewModel.onFolderChange("All")
        }
    }

    LaunchedEffect(searchQuery) {
        if (state.searchQuery != searchQuery) {
            viewModel.onSearchQueryChange(searchQuery)
        }
    }

    val currentList = state.items.filter { it.folder == "WATCHING" || it.folder == "Current" }
    val onHoldList = state.items.filter { it.folder == "PAUSED" || it.folder == "On Hold" }
    val planningList = state.items.filter { it.folder == "PLANNING" || it.folder == "Plan To Watch" }
    val droppedList = state.items.filter { it.folder == "DROPPED" }
    val completedList = state.items.filter { it.folder == "COMPLETED" }

    BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.background)) {
        val isSmall = maxWidth < 800.dp
        val columns = if (isSmall) GridCells.Fixed(3) else GridCells.Adaptive(minSize = 160.dp)
        val hPadding = if (isSmall) 14.dp else 24.dp
        val itemSpacing = if (isSmall) 12.dp else 16.dp
        val showOffline = state.isOffline && state.items.isEmpty()

        if (showOffline) {
            OfflineState(onRetry = { viewModel.onFolderChange(state.selectedFolder) }, isLoading = state.isLoading)
        } else {
            val listState = rememberLazyGridState()

            val endReached by remember {
                derivedStateOf {
                    val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()
                    lastVisibleItem?.index != 0 && lastVisibleItem?.index == listState.layoutInfo.totalItemsCount - 1
                }
            }

            LaunchedEffect(endReached) {
                if (endReached) {
                    viewModel.loadMore()
                }
            }

            LazyVerticalGrid(
                columns = columns,
                state = listState,
                contentPadding = PaddingValues(
                    start = hPadding,
                    end = hPadding,
                    top = 12.dp,
                    bottom = if (isSmall) 156.dp else 100.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                modifier = Modifier.fillMaxSize()
            ) {
                // Desktop Window Close Button
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        com.r3ap3redit.anisurgex.platform.WindowManagementButtons(onClose = onExit)
                    }
                }

                // iOS Search Bar
                item(span = { GridItemSpan(maxLineSpan) }) {
                    IosSearchBar(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        onSearch = { viewModel.onSearchQueryChange(searchQuery) },
                        onOpenFilters = { showFilterSheet = true },
                        activeFilterCount = countActiveFilters(state)
                    )
                }

                // iOS Folder Pills (All, Watching, Plan to Watch, Completed, On Hold, Dropped)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    IosFolderPills(
                        selectedKey = selectedList,
                        onFolderSelected = { folder ->
                            viewModel.onFolderChange(if (folder == "ALL") "All" else folder)
                        }
                    )
                }

                // Active Filters Chips (if any active)
                if (hasActiveFilters(state)) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ActiveWatchlistFilterChipsRow(state = state, viewModel = viewModel)
                    }
                }

                // Content items
                if (state.isLoading && state.items.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().height(240.dp), Alignment.Center) {
                            CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.5.dp)
                        }
                    }
                } else {
                    val showAll = selectedList == "ALL"
                    var hasAnyItems = false

                    if (showAll) {
                        items(state.items) {
                            AnimeCard(
                                item = it,
                                modifier = Modifier.animateItem(),
                                badgeText = it.folder,
                                showFullTitle = showFullAnimeTitles,
                                onClick = { onAnimeClick(it.activeSlug) }
                            )
                        }
                        if (state.items.isNotEmpty()) hasAnyItems = true
                    } else {
                        if (selectedList == "WATCHING" && currentList.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                WatchlistSectionHeader("Watching", currentList.size)
                            }
                            items(currentList) {
                                AnimeCard(
                                    item = it,
                                    modifier = Modifier.animateItem(),
                                    showFullTitle = showFullAnimeTitles,
                                    onClick = { onAnimeClick(it.activeSlug) }
                                )
                            }
                            if (currentList.isNotEmpty()) hasAnyItems = true
                        }

                        if (selectedList == "PAUSED" && onHoldList.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                WatchlistSectionHeader("On Hold", onHoldList.size)
                            }
                            items(onHoldList) {
                                AnimeCard(
                                    item = it,
                                    modifier = Modifier.animateItem(),
                                    showFullTitle = showFullAnimeTitles,
                                    onClick = { onAnimeClick(it.activeSlug) }
                                )
                            }
                            if (onHoldList.isNotEmpty()) hasAnyItems = true
                        }

                        if (selectedList == "PLANNING" && planningList.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                WatchlistSectionHeader("Plan To Watch", planningList.size)
                            }
                            items(planningList) {
                                AnimeCard(
                                    item = it,
                                    modifier = Modifier.animateItem(),
                                    showFullTitle = showFullAnimeTitles,
                                    onClick = { onAnimeClick(it.activeSlug) }
                                )
                            }
                            if (planningList.isNotEmpty()) hasAnyItems = true
                        }

                        if (selectedList == "DROPPED" && droppedList.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                WatchlistSectionHeader("Dropped", droppedList.size)
                            }
                            items(droppedList) {
                                AnimeCard(
                                    item = it,
                                    modifier = Modifier.animateItem(),
                                    showFullTitle = showFullAnimeTitles,
                                    onClick = { onAnimeClick(it.activeSlug) }
                                )
                            }
                            if (droppedList.isNotEmpty()) hasAnyItems = true
                        }

                        if (selectedList == "COMPLETED" && completedList.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                WatchlistSectionHeader("Completed", completedList.size)
                            }
                            items(completedList) {
                                AnimeCard(
                                    item = it,
                                    modifier = Modifier.animateItem(),
                                    showFullTitle = showFullAnimeTitles,
                                    onClick = { onAnimeClick(it.activeSlug) }
                                )
                            }
                            if (completedList.isNotEmpty()) hasAnyItems = true
                        }
                    }

                    if (state.isPaginating || (state.isLoading && state.items.isNotEmpty())) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.5.dp)
                            }
                        }
                    } else if (!hasAnyItems && !state.isLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().height(280.dp), Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(AppColors.surfaceVariant)
                                            .border(0.5.dp, AppColors.border, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkBorder,
                                            contentDescription = null,
                                            tint = AppColors.textMuted,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Text(
                                        text = "Nothing in this list",
                                        color = AppColors.text,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Add anime to your watchlist to track them here.",
                                        color = AppColors.textMuted,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // iOS Filter Modal Sheet
        if (showFilterSheet) {
            WatchlistFilterModalSheet(
                state = state,
                viewModel = viewModel,
                onDismiss = { showFilterSheet = false }
            )
        }
    }
}

// ─── 1. iOS Search Bar Component for Watchlist ────────────────────────────────
@Composable
private fun IosSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    activeFilterCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(AppColors.surface)
                .border(0.5.dp, AppColors.border, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Search watchlist...",
                            color = AppColors.textMuted,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        singleLine = true,
                        cursorBrush = SolidColor(AppColors.accent)
                    )
                }

                if (value.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(AppColors.surfaceVariant)
                            .clickable { onValueChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = AppColors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = AppColors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Filter button with badge
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (activeFilterCount > 0) AppColors.accent.copy(alpha = 0.20f) else AppColors.surface)
                .border(
                    width = if (activeFilterCount > 0) 1.dp else 0.5.dp,
                    color = if (activeFilterCount > 0) AppColors.accent.copy(alpha = 0.60f) else AppColors.border,
                    shape = CircleShape
                )
                .clickable(onClick = onOpenFilters),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Tune,
                contentDescription = "Filters",
                tint = if (activeFilterCount > 0) AppColors.accent else AppColors.textMuted,
                modifier = Modifier.size(20.dp)
            )
            if (activeFilterCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(AppColors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeFilterCount.toString(),
                        color = AppColors.onAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─── 2. iOS Folder Pills ──────────────────────────────────────────────────────
@Composable
private fun IosFolderPills(
    selectedKey: String,
    onFolderSelected: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        libraryFolderTabs.forEach { tab ->
            val isSelected = selectedKey == tab.key
            val bg = if (isSelected) AppColors.accent else AppColors.surface
            val textColor = if (isSelected) AppColors.onAccent else AppColors.text

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(bg)
                    .border(
                        width = if (isSelected) 0.dp else 0.5.dp,
                        color = AppColors.border,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable { onFolderSelected(tab.key) }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = (-0.2).sp
                )
            }
        }
    }
}

// ─── 3. Active Watchlist Filter Chips Row ────────────────────────────────────
@Composable
private fun ActiveWatchlistFilterChipsRow(
    state: WatchlistState,
    viewModel: WatchlistViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Active:",
            color = AppColors.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        state.selectedGenres.forEach { genre ->
            ActiveWatchlistChip(label = genre, onRemove = { viewModel.onGenreToggle(genre) })
        }
        if (state.sort != "last_updated" && state.sort != "Recently Updated") {
            ActiveWatchlistChip(label = state.sort, onRemove = { viewModel.updateFilters(newSort = "last_updated") })
        }
        if (state.format != "All formats") {
            ActiveWatchlistChip(label = state.format, onRemove = { viewModel.updateFilters(newFormat = "All formats") })
        }
        if (state.status != "All statuses") {
            ActiveWatchlistChip(label = state.status, onRemove = { viewModel.updateFilters(newStatus = "All statuses") })
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.surfaceVariant)
                .clickable { viewModel.resetAllFilters() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = "Clear all",
                color = AppColors.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ActiveWatchlistChip(label: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.accent.copy(alpha = 0.18f))
            .border(0.5.dp, AppColors.accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = label, color = AppColors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Remove",
            tint = AppColors.accent,
            modifier = Modifier
                .size(14.dp)
                .clickable(onClick = onRemove)
        )
    }
}

// ─── 4. Watchlist iOS Filter Modal Sheet ──────────────────────────────────────
@Composable
private fun WatchlistFilterModalSheet(
    state: WatchlistState,
    viewModel: WatchlistViewModel,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.60f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(AppColors.surface)
                    .border(0.5.dp, AppColors.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppColors.border)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Filters",
                        color = AppColors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Reset Filters",
                        color = AppColors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { viewModel.resetAllFilters() }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Sorting
                    FilterGroupTitle("SORTING")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Recently Updated", "Score", "Popularity", "Year", "Episodes").forEach { sortOption ->
                            FilterSelectChip(
                                label = sortOption,
                                isSelected = state.sort == sortOption,
                                onClick = { viewModel.updateFilters(newSort = sortOption) }
                            )
                        }
                    }

                    // Genres
                    FilterGroupTitle("GENRES")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Horror",
                            "Mystery", "Romance", "Sci-Fi", "Slice of Life", "Sports",
                            "Supernatural", "Thriller", "Ecchi", "Harem", "Isekai", "Mecha",
                            "Music", "Psychological", "School", "Military", "Historical",
                            "Demons", "Magic", "Vampire", "Hentai"
                        ).forEach { genre ->
                            FilterSelectChip(
                                label = genre,
                                isSelected = state.selectedGenres.contains(genre),
                                onClick = { viewModel.onGenreToggle(genre) }
                            )
                        }
                    }

                    // Format
                    FilterGroupTitle("FORMAT")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All formats", "TV", "TV_SHORT", "MOVIE", "SPECIAL", "OVA", "ONA", "MUSIC").forEach { fmt ->
                            FilterSelectChip(
                                label = fmt,
                                isSelected = state.format == fmt,
                                onClick = { viewModel.updateFilters(newFormat = fmt) }
                            )
                        }
                    }

                    // Status
                    FilterGroupTitle("STATUS")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All statuses", "FINISHED", "RELEASING", "NOT_YET_RELEASED", "CANCELLED", "HIATUS").forEach { st ->
                            FilterSelectChip(
                                label = st,
                                isSelected = state.status == st,
                                onClick = { viewModel.updateFilters(newStatus = st) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppColors.accent)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Apply Filters",
                        color = AppColors.onAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterGroupTitle(title: String) {
    Text(
        text = title.uppercase(),
        color = AppColors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun FilterSelectChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) AppColors.accent else AppColors.surfaceVariant)
            .border(
                width = if (isSelected) 0.dp else 0.5.dp,
                color = AppColors.border,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) AppColors.onAccent else AppColors.text,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun WatchlistSectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier.padding(bottom = 8.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AppColors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(count.toString(), color = AppColors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private data class LibraryFolderTab(
    val key: String,
    val label: String,
)

private val libraryFolderTabs = listOf(
    LibraryFolderTab("ALL", "All"),
    LibraryFolderTab("WATCHING", "Watching"),
    LibraryFolderTab("PLANNING", "Plan to Watch"),
    LibraryFolderTab("COMPLETED", "Completed"),
    LibraryFolderTab("PAUSED", "On Hold"),
    LibraryFolderTab("DROPPED", "Dropped"),
)

private fun normalizeLibraryFolder(folder: String): String =
    when (folder.trim().uppercase().replace('-', '_').replace(' ', '_')) {
        "", "ALL", "ALL_LISTS" -> "ALL"
        "CURRENT" -> "WATCHING"
        "PLAN_TO_WATCH", "PLAN_TO_WATCHING" -> "PLANNING"
        "ON_HOLD" -> "PAUSED"
        else -> folder.trim().uppercase()
    }

private fun countActiveFilters(state: WatchlistState): Int {
    var count = state.selectedGenres.size
    if (state.sort != "last_updated" && state.sort != "Recently Updated") count++
    if (state.format != "All formats") count++
    if (state.status != "All statuses") count++
    return count
}

private fun hasActiveFilters(state: WatchlistState): Boolean {
    return countActiveFilters(state) > 0
}
