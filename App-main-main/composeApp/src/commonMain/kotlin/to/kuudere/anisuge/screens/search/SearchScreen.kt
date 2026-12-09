package com.r3ap3redit.anisurgex.screens.search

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
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.geometry.Offset as GeomOffset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.AnimeCard
import com.r3ap3redit.anisurgex.ui.OfflineState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onAnimeClick: (String) -> Unit,
    onBack: () -> Unit = {},
    onExit: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val strings = LocalAppStrings.current
    val scrollState = rememberLazyGridState()
    var showFilterSheet by remember { mutableStateOf(false) }

    // Scroll to top when filters change
    val filterEpoch = listOf(
        state.keyword,
        state.selectedGenres,
        state.selectedSeason,
        state.selectedYear,
        state.selectedType,
        state.selectedStatus,
        state.selectedSort,
        state.selectedCountry,
    )
    LaunchedEffect(filterEpoch) {
        scrollState.scrollToItem(0)
    }

    // Infinite-scroll collector
    LaunchedEffect(scrollState) {
        snapshotFlow {
            val info = scrollState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last to info.totalItemsCount
        }.collect { (lastVisible, totalCount) ->
            if (lastVisible < 0 || totalCount <= 0) return@collect
            if (lastVisible < totalCount - 5) return@collect
            val s = viewModel.uiState.value
            if (s.isLoading || s.isLoadingMore || !s.hasMore || s.results.isEmpty()) return@collect
            viewModel.search(loadMore = true)
        }
    }

    Scaffold(
        containerColor = AppColors.background
    ) { _ ->
        BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.background)) {
            val isSmall = maxWidth < 800.dp
            val columns = if (isSmall) GridCells.Fixed(3) else GridCells.Adaptive(minSize = 160.dp)
            val hPadding = if (isSmall) 14.dp else 24.dp
            val itemSpacing = if (isSmall) 12.dp else 16.dp
            val showOffline = state.isOffline && state.results.isEmpty()

            if (showOffline) {
                OfflineState(onRetry = { viewModel.search() }, isLoading = state.isLoading)
            } else {
                LazyVerticalGrid(
                    columns = columns,
                    state = scrollState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = hPadding,
                        end = hPadding,
                        top = 2.dp,
                        bottom = if (isSmall) 156.dp else 100.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing)
                ) {
                    // 1. Window controls for desktop
                    if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                                    onClose = onExit,
                                )
                            }
                        }
                    }

                    // 2. iOS Search Bar
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        IosSearchBar(
                            value = state.keyword,
                            onValueChange = viewModel::onKeywordChange,
                            onSearch = { viewModel.search() },
                            onOpenFilters = { showFilterSheet = true },
                            activeFilterCount = countActiveFilters(state)
                        )
                    }

                    // 3. Horizontal Category Pills (Trending, Top Rated, Movies, Action, etc.)
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        IosCategoryPills(
                            state = state,
                            viewModel = viewModel
                        )
                    }

                    // 4. iOS Featured Squircle Cards (When no search query is typed)
                    if (state.keyword.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            IosPresetCardsSection(
                                viewModel = viewModel
                            )
                        }

                        // 5. Discover Highlight Banner Card (Hero poster card from top result)
                        val heroItem = state.results.firstOrNull()
                        if (heroItem != null) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                IosDiscoverHeroBanner(
                                    item = heroItem,
                                    onClick = { onAnimeClick(heroItem.activeSlug) }
                                )
                            }
                        }
                    }

                    // 6. Active Filter Badge Chips (if any filters active)
                    if (hasActiveFilters(state)) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ActiveFilterChipsRow(
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }

                    // 7. Results Header
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (state.keyword.isNotBlank() || hasActiveFilters(state)) strings.search else "Spotlight",
                                color = AppColors.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AppColors.accent.copy(alpha = 0.15f))
                                    .border(0.5.dp, AppColors.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.resultsCount(
                                        if (state.total > 0) state.total else state.results.size
                                    ),
                                    color = AppColors.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 8. Anime Results Grid / Loading / Empty
                    if (state.isLoading && state.results.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(240.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.5.dp)
                            }
                        }
                    } else if (!state.isLoading && state.results.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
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
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = AppColors.textMuted,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Text(
                                        text = strings.noResultsFound,
                                        color = AppColors.text,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = strings.tryAdjustingFilters,
                                        color = AppColors.textMuted,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 32.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(AppColors.accent)
                                            .clickable { viewModel.clearFilters(); viewModel.onKeywordChange("") }
                                            .padding(horizontal = 18.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "Reset Search",
                                            color = AppColors.onAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = state.results,
                            key = { anime ->
                                anime.animeId.ifBlank { anime.activeSlug }
                                    .ifBlank { "row-${anime.title.english}-${anime.hashCode()}" }
                            },
                        ) { anime ->
                            AnimeCard(
                                item = anime,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                                onClick = { onAnimeClick(anime.activeSlug) }
                            )
                        }
                    }

                    if (state.isLoadingMore && !state.isLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = AppColors.accent,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }
                }
            }

            // iOS Filter Sheet
            if (showFilterSheet) {
                IosFilterModalSheet(
                    state = state,
                    viewModel = viewModel,
                    onDismiss = { showFilterSheet = false }
                )
            }
        }
    }
}

// ─── 1. iOS Search Bar Component ─────────────────────────────────────────────
@Composable
private fun IosSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    activeFilterCount: Int
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(AppColors.surface)
                    .border(0.5.dp, AppColors.border, RoundedCornerShape(26.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = AppColors.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = "Search anime...",
                                color = AppColors.textMuted,
                                fontSize = 15.sp
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                            singleLine = true,
                            cursorBrush = SolidColor(AppColors.accent)
                        )
                    }

                    if (value.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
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
                    }
                }
            }

            // Filter button
            val hasFilters = activeFilterCount > 0
            Box(
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        if (hasFilters) AppColors.accent.copy(alpha = 0.16f)
                        else AppColors.surface
                    )
                    .border(
                        width = if (hasFilters) 1.dp else 0.5.dp,
                        color = if (hasFilters) AppColors.accent.copy(alpha = 0.60f) else AppColors.border,
                        shape = RoundedCornerShape(26.dp)
                    )
                    .clickable(onClick = onOpenFilters)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = strings.filters,
                        tint = if (hasFilters) AppColors.accent else AppColors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (hasFilters) "$activeFilterCount" else "Filters",
                        color = if (hasFilters) AppColors.accent else AppColors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

// ─── 2. iOS Category Pills ────────────────────────────────────────────────────
private data class CategoryPillData(
    val label: String,
    val sort: String? = null,
    val format: String? = null,
    val genre: String? = null,
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val activeColor: Color = Color.Unspecified,
)

@Composable
private fun IosCategoryPills(
    state: SearchUiState,
    viewModel: SearchViewModel
) {
    val categories = listOf(
        CategoryPillData("Trending", sort = "Popularity", icon = Icons.Default.Whatshot, activeColor = Color(0xFFFF6B00)),
        CategoryPillData("Top Rated", sort = "Score", icon = Icons.Default.Star, activeColor = Color(0xFFEAB308)),
        CategoryPillData("Latest", sort = "Latest", icon = Icons.Default.AccessTime, activeColor = Color(0xFF3B82F6)),
        CategoryPillData("Movies", format = "Movie", icon = Icons.Default.Movie, activeColor = Color(0xFF8B5CF6)),
        CategoryPillData("TV Shows", format = "TV", icon = Icons.Default.Tv, activeColor = Color(0xFF06B6D4)),
        CategoryPillData("Action", genre = "Action", icon = Icons.Default.Bolt, activeColor = Color(0xFFEF4444)),
        CategoryPillData("Romance", genre = "Romance", icon = Icons.Default.Favorite, activeColor = Color(0xFFEC4899)),
        CategoryPillData("Sci-Fi", genre = "Sci-Fi", icon = Icons.Default.RocketLaunch, activeColor = Color(0xFF14B8A6)),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        categories.forEach { cat ->
            val isSelected = isCategorySelected(cat, state)
            val resolvedColor = if (cat.activeColor != Color.Unspecified) cat.activeColor else AppColors.accent
            val bg = if (isSelected) resolvedColor else AppColors.surface
            val textColor = if (isSelected) Color.White else AppColors.text
            val iconTint = if (isSelected) Color.White else resolvedColor

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(bg)
                    .border(
                        width = if (isSelected) 0.dp else 0.5.dp,
                        color = if (isSelected) Color.Transparent else AppColors.border,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable { applyCategoryFilter(cat, viewModel) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (cat.icon != null) {
                        Icon(
                            cat.icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = cat.label,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = (-0.1).sp,
                    )
                }
            }
        }
    }
}

private fun isCategorySelected(cat: CategoryPillData, state: SearchUiState): Boolean {
    if (cat.sort != null && state.selectedSort == cat.sort && state.selectedType == null && state.selectedGenres.isEmpty()) return true
    if (cat.format != null && state.selectedType == cat.format) return true
    if (cat.genre != null && state.selectedGenres.contains(cat.genre)) return true
    return false
}

private fun applyCategoryFilter(cat: CategoryPillData, viewModel: SearchViewModel) {
    val currentState = viewModel.uiState.value
    if (cat.format != null) {
        val newFormat = if (currentState.selectedType == cat.format) null else cat.format
        viewModel.applyPreset(
            keyword = currentState.keyword,
            selectedType = newFormat,
            selectedSort = currentState.selectedSort ?: "Popularity",
            selectedGenres = emptyList(),
            selectedSeason = currentState.selectedSeason,
            selectedYear = currentState.selectedYear,
            selectedStatus = currentState.selectedStatus,
            selectedCountry = currentState.selectedCountry,
        )
    } else if (cat.sort != null) {
        viewModel.applyPreset(
            keyword = currentState.keyword,
            selectedSort = cat.sort,
            selectedType = null,
            selectedGenres = emptyList(),
            selectedSeason = currentState.selectedSeason,
            selectedYear = currentState.selectedYear,
            selectedStatus = currentState.selectedStatus,
            selectedCountry = currentState.selectedCountry,
        )
    } else if (cat.genre != null) {
        val isCurrent = currentState.selectedGenres.contains(cat.genre)
        val newGenres = if (isCurrent) emptyList() else listOf(cat.genre)
        viewModel.applyPreset(
            keyword = currentState.keyword,
            selectedGenres = newGenres,
            selectedSort = currentState.selectedSort ?: "Popularity",
            selectedType = null,
            selectedSeason = currentState.selectedSeason,
            selectedYear = currentState.selectedYear,
            selectedStatus = currentState.selectedStatus,
            selectedCountry = currentState.selectedCountry,
        )
    }
}

// ─── 3. iOS Featured Presets Cards (Bento Style) ──────────────────────────────
@Composable
private fun IosPresetCardsSection(
    viewModel: SearchViewModel
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Popular Anime — orange/red flame gradient
        Box(
            modifier = Modifier
                .weight(1f)
                .height(120.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFFF6B00), Color(0xFFEF4444))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                .clickable {
                    val current = viewModel.uiState.value
                    viewModel.applyPreset(
                        keyword = current.keyword,
                        selectedSort = "Popularity",
                        selectedType = null,
                        selectedGenres = emptyList(),
                        selectedSeason = current.selectedSeason,
                        selectedYear = current.selectedYear,
                        selectedStatus = current.selectedStatus,
                        selectedCountry = current.selectedCountry,
                    )
                }
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Whatshot,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
            ) {
                Text(
                    "Popular",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                )
                Text(
                    "Top Airings & Hits",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }

        // Feature Movies — purple/indigo gradient
        Box(
            modifier = Modifier
                .weight(1f)
                .height(120.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                .clickable {
                    val current = viewModel.uiState.value
                    val newFormat = if (current.selectedType == "Movie") null else "Movie"
                    viewModel.applyPreset(
                        keyword = current.keyword,
                        selectedType = newFormat,
                        selectedSort = "Popularity",
                        selectedGenres = emptyList(),
                        selectedSeason = current.selectedSeason,
                        selectedYear = current.selectedYear,
                        selectedStatus = current.selectedStatus,
                        selectedCountry = current.selectedCountry,
                    )
                }
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Movie,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        "Top",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
            ) {
                Text(
                    "Movies",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                )
                Text(
                    "High Rated Films",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    badgeText: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.surface)
            .border(
                width = if (hovered) 1.dp else 0.5.dp,
                color = if (hovered) AppColors.accent.copy(alpha = 0.50f) else AppColors.border,
                shape = RoundedCornerShape(20.dp)
            )
            .hoverable(inter)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AppColors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.accent)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = AppColors.onAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = AppColors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = subtitle,
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = AppColors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── 4. iOS Discover Hero Banner Card ─────────────────────────────────────────
@Composable
private fun IosDiscoverHeroBanner(
    item: AnimeItem,
    onClick: () -> Unit
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Spotlight",
            color = AppColors.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(AppColors.surfaceVariant)
                .border(
                    width = if (hovered) 1.dp else 0.5.dp,
                    color = if (hovered) AppColors.accent.copy(alpha = 0.50f) else AppColors.border,
                    shape = RoundedCornerShape(24.dp)
                )
                .hoverable(inter)
                .clickable(onClick = onClick)
        ) {
            val url = when {
                item.imageUrl.startsWith("http") -> item.imageUrl
                item.imageUrl.isNotBlank() -> "https://api.reanime.to/img/poster/${item.imageUrl}"
                else -> ""
            }

            AsyncImage(
                model = url,
                contentDescription = item.resolveDisplayTitle(),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Center radial spotlight vignette
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            center = androidx.compose.ui.geometry.Offset(Float.MAX_VALUE / 2, Float.MAX_VALUE / 2 * 0.8f),
                            radius = 800f,
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.48f to Color.Transparent,
                                0.82f to Color.Black.copy(alpha = 0.26f),
                                1.0f to Color.Black.copy(alpha = 0.50f),
                            ),
                        )
                    ),
            )


            // Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.80f)
                            )
                        )
                    )
            )

            // Bottom info area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.60f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.resolveDisplayTitle(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Metadata row: type · episodes · sub/dub
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val count = item.epCount
                            val chips = buildList {
                                item.type?.let { add(it) }
                                if (count != null && count > 0) add("$count Eps")
                            }
                            chips.forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(chip, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(AppColors.accent.copy(alpha = 0.22f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("Sub & Dub", color = AppColors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if ((item.score ?: 0) > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFACC15).copy(alpha = 0.18f))
                                .border(0.5.dp, Color(0xFFFACC15).copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = (item.score?.toDouble() ?: 0.0).let { d ->
                                        val i = d.toInt()
                                        if (d == i.toDouble()) "$i.0" else "${(d * 10).toInt() / 10.0}"
                                    },
                                    color = Color(0xFFFACC15),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── 5. Active Filters Chips Row ──────────────────────────────────────────────
@Composable
private fun ActiveFilterChipsRow(
    state: SearchUiState,
    viewModel: SearchViewModel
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
            ActiveChip(label = genre, onRemove = { viewModel.onGenreToggle(genre) })
        }
        state.selectedType?.let { type ->
            ActiveChip(label = type, onRemove = { viewModel.onTypeChange(null) })
        }
        state.selectedSeason?.let { season ->
            ActiveChip(label = season, onRemove = { viewModel.onSeasonChange(null) })
        }
        state.selectedYear?.let { year ->
            ActiveChip(label = year, onRemove = { viewModel.onYearChange(null) })
        }
        state.selectedStatus?.let { status ->
            ActiveChip(label = status, onRemove = { viewModel.onStatusChange(null) })
        }
        state.selectedCountry?.let { country ->
            ActiveChip(label = country, onRemove = { viewModel.onCountryChange(null) })
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.surfaceVariant)
                .clickable { viewModel.clearFilters() }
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
private fun ActiveChip(label: String, onRemove: () -> Unit) {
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

// ─── 6. iOS Filter Modal Sheet ────────────────────────────────────────────────
@Composable
private fun IosFilterModalSheet(
    state: SearchUiState,
    viewModel: SearchViewModel,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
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
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppColors.border)
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.filters,
                        color = AppColors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.resetFilters,
                        color = AppColors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { viewModel.clearFilters() }
                    )
                }

                // Vertical scroll container for filter options
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Sort by
                    FilterGroupTitle(strings.sortBy)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KUUDERE_SORTS.forEach { sort ->
                            FilterSelectChip(
                                label = sort,
                                isSelected = state.selectedSort == sort,
                                onClick = { viewModel.onSortChange(sort) }
                            )
                        }
                    }

                    // Genres
                    FilterGroupTitle(strings.genres)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KUUDERE_GENRES.forEach { genre ->
                            FilterSelectChip(
                                label = genre,
                                isSelected = state.selectedGenres.contains(genre),
                                onClick = { viewModel.onGenreToggle(genre) }
                            )
                        }
                    }

                    // Format
                    FilterGroupTitle(strings.format)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KUUDERE_FORMATS.forEach { fmt ->
                            FilterSelectChip(
                                label = fmt,
                                isSelected = state.selectedType == fmt,
                                onClick = { viewModel.onTypeChange(if (state.selectedType == fmt) null else fmt) }
                            )
                        }
                    }

                    // Season
                    FilterGroupTitle(strings.season)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KUUDERE_SEASONS.forEach { season ->
                            FilterSelectChip(
                                label = season,
                                isSelected = state.selectedSeason == season,
                                onClick = { viewModel.onSeasonChange(if (state.selectedSeason == season) null else season) }
                            )
                        }
                    }
                }

                // Apply button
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

// ─── Filter Constants ───────────────────────────────────────────────────────
val KUUDERE_GENRES = listOf(
    "Action", "Adventure", "Comedy", "Drama", "Ecchi", "Fantasy",
    "Horror", "Mahou Shoujo", "Mecha", "Music", "Mystery",
    "Psychological", "Romance", "Sci-Fi", "Slice of Life",
    "Sports", "Supernatural", "Suspense", "Thriller"
)
private val KUUDERE_SORTS = listOf("Popularity", "Latest", "Score", "Year", "Episodes")
private val KUUDERE_SEASONS = listOf("Winter", "Spring", "Summer", "Fall")
private val KUUDERE_YEARS = (2025 downTo 1975).map { it.toString() }
private val KUUDERE_STATUSES = listOf("Finished", "Releasing", "Not Yet Released", "Cancelled")
private val KUUDERE_FORMATS = listOf("TV", "TV Short", "Movie", "Special", "OVA", "ONA", "Music")
private val KUUDERE_ORIGINS = listOf("Japan", "South Korea", "China", "Taiwan")

private fun countActiveFilters(state: SearchUiState): Int {
    var count = state.selectedGenres.size
    if (state.selectedType != null) count++
    if (state.selectedSeason != null) count++
    if (state.selectedYear != null) count++
    if (state.selectedStatus != null) count++
    if (state.selectedCountry != null) count++
    return count
}

private fun hasActiveFilters(state: SearchUiState): Boolean {
    return countActiveFilters(state) > 0
}
