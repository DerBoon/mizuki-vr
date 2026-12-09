package com.r3ap3redit.anisurgex.screens.watchlist

import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.r3ap3redit.anisurgex.theme.MizukiUi
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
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
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.AnimeCard
import com.r3ap3redit.anisurgex.ui.OfflineState
import com.r3ap3redit.anisurgex.ui.rememberBrowseGridState
import androidx.compose.ui.platform.testTag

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
    val listState = rememberBrowseGridState(state.browseQueryKey())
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

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MizukiUi.Black)
            .statusBarsPadding()
    ) {
        val isSmall = maxWidth < 800.dp
        val columns = if (isSmall) GridCells.Fixed(3) else GridCells.Adaptive(minSize = 160.dp)
        val hPadding = if (isSmall) 14.dp else 24.dp
        val itemSpacing = if (isSmall) 12.dp else 16.dp
        val showOffline = state.isOffline && state.items.isEmpty()

        if (showOffline) {
            OfflineState(onRetry = viewModel::refresh, isLoading = state.isLoading)
        } else {
            val endReached by remember(listState) {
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
                modifier = Modifier.fillMaxSize().testTag("watchlist-results")
            ) {
                // 0. Page title
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(top = 6.dp, bottom = 2.dp)) {
                        Text(
                            "Library",
                            color = MizukiUi.LabelPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                        )
                        Text(
                            "Your watchlist, organised by status",
                            color = MizukiUi.LabelSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }

                // 1. Search Bar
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
                        counts = mapOf(
                            "WATCHING" to currentList.size,
                            "PLANNING" to planningList.size,
                            "COMPLETED" to completedList.size,
                            "PAUSED" to onHoldList.size,
                            "DROPPED" to droppedList.size,
                        ),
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
                        items(state.items, key = { it.activeId }) {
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
                            items(currentList, key = { it.activeId }) {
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
                            items(onHoldList, key = { it.activeId }) {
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
                            items(planningList, key = { it.activeId }) {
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
                            items(droppedList, key = { it.activeId }) {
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
                            items(completedList, key = { it.activeId }) {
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .mizukiGlass(shape = RoundedCornerShape(24.dp))
                                        .padding(vertical = 30.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MizukiUi.SurfaceElevated)
                                            .border(BorderStroke(0.5.dp, MizukiUi.Separator), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkBorder,
                                            contentDescription = null,
                                            tint = MizukiUi.LabelSecondary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Text(
                                        text = "Nothing in this list",
                                        color = MizukiUi.LabelPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.3).sp
                                    )
                                    Text(
                                        text = if (searchQuery.isNotEmpty() || hasActiveFilters(state)) {
                                            "No anime match your active filters in this folder."
                                        } else {
                                            "Add anime to your watchlist to track them here."
                                        },
                                        color = MizukiUi.LabelSecondary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 32.dp),
                                    )
                                    if (searchQuery.isNotEmpty() || hasActiveFilters(state)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(MizukiUi.CornerInput)
                                                .background(MizukiUi.Blue)
                                                .clickable {
                                                    searchQuery = ""
                                                    viewModel.onSearchQueryChange("")
                                                    viewModel.resetAllFilters()
                                                }
                                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "Reset Filters",
                                                color = AppColors.onAccent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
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

// ─── 1. iOS 18 Search Bar Component for Watchlist ─────────────────────────────
@Composable
private fun IosSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    activeFilterCount: Int
) {
    var isFocused by remember { mutableStateOf(false) }
    val interClear = remember { MutableInteractionSource() }
    val clearHovered by interClear.collectIsHoveredAsState()
    val interFilter = remember { MutableInteractionSource() }
    val filterHovered by interFilter.collectIsHoveredAsState()

    val searchBarBorder = BorderStroke(
        0.5.dp,
        if (isFocused) MizukiUi.Blue else MizukiUi.Separator
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) 110.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .mizukiGlass(shape = RoundedCornerShape(999.dp))
                .then(
                    if (isFocused) Modifier.border(1.dp, MizukiUi.Blue.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
                    else Modifier
                )
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = if (isFocused) MizukiUi.Blue else MizukiUi.LabelSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Search your watchlist…",
                            color = MizukiUi.LabelTertiary,
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused },
                        textStyle = TextStyle(
                            color = MizukiUi.LabelPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        singleLine = true,
                        cursorBrush = SolidColor(MizukiUi.Blue)
                    )
                }

                if (value.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (clearHovered) MizukiUi.SurfaceInteractive else MizukiUi.SurfaceElevated)
                            .border(BorderStroke(0.5.dp, MizukiUi.Separator), CircleShape)
                            .hoverable(interClear)
                            .clickable { onValueChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = MizukiUi.LabelSecondary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }

        // Filter button with badge
        val hasFilters = activeFilterCount > 0
        val filterBorder = BorderStroke(
            0.5.dp,
            if (hasFilters) MizukiUi.Blue else MizukiUi.Separator
        )
        val filterBg = if (hasFilters) {
            MizukiUi.Blue
        } else if (filterHovered) {
            MizukiUi.SurfaceInteractive
        } else {
            MizukiUi.SurfaceElevated
        }

        Box(
            modifier = Modifier
                .height(52.dp)
                .then(
                    if (hasFilters) Modifier.clip(RoundedCornerShape(999.dp)).background(filterBg)
                    else Modifier.mizukiGlass(shape = RoundedCornerShape(999.dp))
                )
                .hoverable(interFilter)
                .clickable(onClick = onOpenFilters)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = "Filters",
                    tint = if (hasFilters) AppColors.onAccent else MizukiUi.LabelSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (hasFilters) "$activeFilterCount" else "Filters",
                    color = if (hasFilters) AppColors.onAccent else MizukiUi.LabelPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

// ─── 2. iOS 18 Folder Pills ───────────────────────────────────────────────────
@Composable
private fun IosFolderPills(
    selectedKey: String,
    counts: Map<String, Int> = emptyMap(),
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
            val inter = remember { MutableInteractionSource() }
            val hovered by inter.collectIsHoveredAsState()

            val tone = when (tab.key) {
                "WATCHING" -> MizukiUi.Green
                "PLANNING" -> MizukiUi.Teal
                "COMPLETED" -> MizukiUi.Purple
                "PAUSED" -> MizukiUi.Orange
                "DROPPED" -> MizukiUi.Red
                else -> MizukiUi.Blue
            }
            val bg = if (isSelected) tone.copy(alpha = 0.22f)
            else if (hovered) MizukiUi.SurfaceInteractive
            else MizukiUi.SurfaceElevated

            val border = BorderStroke(
                if (isSelected) 1.dp else 0.5.dp,
                if (isSelected) tone.copy(alpha = 0.75f) else MizukiUi.Separator
            )

            val textColor = if (isSelected) MizukiUi.LabelPrimary else MizukiUi.LabelSecondary
            val iconTint = if (isSelected) tone else MizukiUi.LabelTertiary

            Box(
                modifier = Modifier
                    .clip(MizukiUi.CornerPill)
                    .background(bg)
                    .border(border, MizukiUi.CornerPill)
                    .hoverable(inter)
                    .clickable { onFolderSelected(tab.key) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = tab.label,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    counts[tab.key]?.takeIf { it > 0 }?.let { n ->
                        Text(
                            text = n.toString(),
                            color = if (isSelected) tone else MizukiUi.LabelTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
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
    val interClear = remember { MutableInteractionSource() }
    val clearHovered by interClear.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Active:",
            color = MizukiUi.LabelTertiary,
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
                .clip(MizukiUi.CornerSmall)
                .background(if (clearHovered) MizukiUi.SurfaceInteractive else MizukiUi.SurfaceElevated)
                .border(BorderStroke(0.5.dp, MizukiUi.Separator), MizukiUi.CornerSmall)
                .hoverable(interClear)
                .clickable { viewModel.resetAllFilters() }
                .padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Clear all",
                color = MizukiUi.LabelSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ActiveWatchlistChip(label: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(MizukiUi.CornerSmall)
            .background(MizukiUi.SurfaceElevated)
            .border(BorderStroke(0.5.dp, MizukiUi.Separator), MizukiUi.CornerSmall)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = MizukiUi.Blue,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            Modifier.size(44.dp).clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove",
                tint = MizukiUi.LabelSecondary,
                modifier = Modifier.size(12.dp),
            )
        }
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
                .background(Color.Black.copy(alpha = 0.65f))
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
                    .widthIn(max = 520.dp)
                    .clip(MizukiUi.CornerSheet)
                    .background(MizukiUi.SurfaceGrouped)
                    .border(BorderStroke(0.5.dp, MizukiUi.Separator), MizukiUi.CornerSheet)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MizukiUi.SurfaceInteractive)
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Filters",
                        color = MizukiUi.LabelPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "Reset Filters",
                        color = MizukiUi.Blue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { viewModel.resetAllFilters() }
                    )
                }

                // Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(MizukiUi.Separator)
                )

                // Vertical scroll container for filter options
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 440.dp)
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

                    // Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        AppColors.text.copy(alpha = 0.06f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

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

                    // Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        AppColors.text.copy(alpha = 0.06f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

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

                    // Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        AppColors.text.copy(alpha = 0.06f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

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

                // Apply button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(MizukiUi.CornerInput)
                        .background(MizukiUi.Blue)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Apply Filters",
                        color = AppColors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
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
        color = MizukiUi.LabelTertiary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(bottom = 2.dp)
    )
}

@Composable
private fun FilterSelectChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val bg = if (isSelected) {
        MizukiUi.Blue
    } else if (hovered) {
        MizukiUi.SurfaceInteractive
    } else {
        MizukiUi.SurfaceElevated
    }

    val border = BorderStroke(
        0.5.dp,
        if (isSelected) MizukiUi.Blue else MizukiUi.Separator
    )

    Box(
        modifier = Modifier
            .clip(MizukiUi.CornerSmall)
            .background(bg)
            .border(border, MizukiUi.CornerSmall)
            .hoverable(inter)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) AppColors.onAccent else MizukiUi.LabelSecondary,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun WatchlistSectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier.padding(bottom = 8.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MizukiUi.Blue)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = MizukiUi.LabelPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .mizukiGlass(shape = MizukiUi.CornerPill)
                .padding(horizontal = 10.dp, vertical = 3.5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(MizukiUi.Blue)
                )
                Text(
                    text = count.toString(),
                    color = MizukiUi.LabelSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private data class LibraryFolderTab(
    val key: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val libraryFolderTabs = listOf(
    LibraryFolderTab("ALL", "All", Icons.AutoMirrored.Filled.ViewList),
    LibraryFolderTab("WATCHING", "Watching", Icons.Default.PlayArrow),
    LibraryFolderTab("PLANNING", "Plan to Watch", Icons.Default.Bookmark),
    LibraryFolderTab("COMPLETED", "Completed", Icons.Default.CheckCircle),
    LibraryFolderTab("PAUSED", "On Hold", Icons.Default.Pause),
    LibraryFolderTab("DROPPED", "Dropped", Icons.Default.Cancel),
)

internal fun normalizeLibraryFolder(folder: String): String =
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
