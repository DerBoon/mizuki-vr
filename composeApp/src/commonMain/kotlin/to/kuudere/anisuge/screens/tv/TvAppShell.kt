package com.r3ap3redit.anisurgex.screens.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.r3ap3redit.anisurgex.ui.ApplyBrowseRouteRequest
import com.r3ap3redit.anisurgex.ui.rememberBrowseTabStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.RowId
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle
import com.r3ap3redit.anisurgex.screens.home.HomeUiState
import com.r3ap3redit.anisurgex.screens.home.HomeViewModel
import com.r3ap3redit.anisurgex.screens.schedule.ScheduleScreen
import com.r3ap3redit.anisurgex.screens.schedule.ScheduleViewModel
import com.r3ap3redit.anisurgex.screens.search.SearchViewModel
import com.r3ap3redit.anisurgex.screens.watchlist.WatchlistViewModel
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.AnimeCard
import com.r3ap3redit.anisurgex.ui.TvTheme
import com.r3ap3redit.anisurgex.ui.tryRequestFocus
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import org.jetbrains.compose.resources.painterResource

private enum class TvTab {
    Home,
    Search,
    Schedule,
    Watchlist,
}

@Composable
fun TvAppShell(
    homeViewModel: HomeViewModel,
    searchViewModel: SearchViewModel,
    watchlistViewModel: WatchlistViewModel,
    scheduleViewModel: ScheduleViewModel,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onLogout: () -> Unit,
    onViewContinueWatchingMore: () -> Unit = {},
    onViewLatestEpisodesMore: () -> Unit = {},
    onViewNewOnAppMore: () -> Unit = {},
) {
    val homeState by homeViewModel.uiState.collectAsState()
    val searchState by searchViewModel.uiState.collectAsState()
    val watchlistState by watchlistViewModel.uiState.collectAsState()

    val tabStateHolder = rememberBrowseTabStateHolder("tv-home")
    var currentTab by rememberSaveable { mutableStateOf(TvTab.Home) }
    var query by rememberSaveable { mutableStateOf(searchState.keyword) }

    val homeRailFocus = remember { FocusRequester() }
    val searchRailFocus = remember { FocusRequester() }
    val scheduleRailFocus = remember { FocusRequester() }
    val watchlistRailFocus = remember { FocusRequester() }
    val logoutRailFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        // Start on rail; content takes over once data is ready (see TvHomeTab).
        runCatching { homeRailFocus.requestFocus() }
    }
    ApplyBrowseRouteRequest(listOf("tv-home")) {
        homeViewModel.refreshContinueWatching()
        scheduleViewModel.ensureLoaded()
    }

    // Search / Schedule / Watchlist: content entry is always mounted — park focus there on tab switch.
    // Home waits for data (TvHomeTab LaunchedEffect) so we don't request an unbound requester.
    LaunchedEffect(currentTab) {
        if (currentTab == TvTab.Home) return@LaunchedEffect
        kotlinx.coroutines.delay(100)
        runCatching { contentFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvTheme.pageBackground()),
    ) {
        // Soft ambient vignette (Apple TV depth)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppColors.accent.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        radius = 1400f,
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.15f),
                        0.5f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.4f),
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    top = TvTheme.overscanV,
                    bottom = TvTheme.overscanV,
                    end = TvTheme.overscanH,
                ),
        ) {
            TvRail(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                onLogout = { homeViewModel.logout(onComplete = onLogout) },
                homeFocus = homeRailFocus,
                searchFocus = searchRailFocus,
                scheduleFocus = scheduleRailFocus,
                watchlistFocus = watchlistRailFocus,
                logoutFocus = logoutRailFocus,
                contentFocus = contentFocus,
            )

            Spacer(Modifier.width(TvTheme.contentGap))

            Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                tabStateHolder.SaveableStateProvider(currentTab.name) {
                    when (currentTab) {
                        TvTab.Home -> TvHomeTab(
                            state = homeState,
                            contentFocus = contentFocus,
                            railFocus = homeRailFocus,
                            onAnimeClick = onAnimeClick,
                            onWatchClick = onWatchClick,
                            onViewContinueWatchingMore = onViewContinueWatchingMore,
                            onViewLatestEpisodesMore = onViewLatestEpisodesMore,
                            onViewNewOnAppMore = onViewNewOnAppMore,
                        )

                        TvTab.Search -> TvSearchTab(
                            query = query,
                            onQueryChange = { value ->
                                query = value
                                searchViewModel.onKeywordChange(value)
                            },
                            state = searchState,
                            contentFocus = contentFocus,
                            railFocus = searchRailFocus,
                            onSearch = { searchViewModel.search() },
                            onLoadMore = { searchViewModel.search(loadMore = true) },
                            onGenreToggle = { genre -> searchViewModel.onGenreToggle(genre) },
                            onClearGenres = { searchViewModel.clearGenres() },
                            onAnimeClick = onAnimeClick,
                        )

                        TvTab.Schedule -> {
                            // Pass contentFocus into day chips — do NOT wrap in a focusable Box
                            // (that trapped the remote and left schedule controls unfocusable).
                            ScheduleScreen(
                                viewModel = scheduleViewModel,
                                onAnimeClick = onAnimeClick,
                                onExit = { currentTab = TvTab.Home },
                                useLegacyUi = false,
                                contentFocus = contentFocus,
                            )
                        }

                        TvTab.Watchlist -> TvWatchlistTab(
                            state = watchlistState,
                            contentFocus = contentFocus,
                            railFocus = watchlistRailFocus,
                            onFolderSelected = { watchlistViewModel.onFolderChange(it) },
                            onAnimeClick = onAnimeClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvRail(
    currentTab: TvTab,
    onTabSelected: (TvTab) -> Unit,
    onLogout: () -> Unit,
    homeFocus: FocusRequester,
    searchFocus: FocusRequester,
    scheduleFocus: FocusRequester,
    watchlistFocus: FocusRequester,
    logoutFocus: FocusRequester,
    contentFocus: FocusRequester,
) {
    Column(
        modifier = Modifier
            .width(TvTheme.railWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(TvTheme.railRadius))
            .background(TvTheme.glassFill())
            .border(1.dp, TvTheme.glassBorder(), RoundedCornerShape(TvTheme.railRadius))
            .padding(vertical = 20.dp, horizontal = 12.dp)
            .focusGroup(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(TvTheme.railGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // App mark — square logo fits the slim rail (not a letter placeholder).
            Box(
                modifier = Modifier
                    .padding(bottom = 14.dp)
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(Res.drawable.logo),
                    contentDescription = "Mizuki",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }

            TvRailIconButton(
                label = "Home",
                icon = Icons.Outlined.Home,
                selected = currentTab == TvTab.Home,
                focusRequester = homeFocus,
                focusProps = {
                    down = searchFocus
                    right = contentFocus
                },
                contentFocus = contentFocus,
                onClick = { onTabSelected(TvTab.Home) },
            )
            TvRailIconButton(
                label = "Search",
                icon = Icons.Default.Search,
                selected = currentTab == TvTab.Search,
                focusRequester = searchFocus,
                focusProps = {
                    up = homeFocus
                    down = scheduleFocus
                    right = contentFocus
                },
                contentFocus = contentFocus,
                onClick = { onTabSelected(TvTab.Search) },
            )
            TvRailIconButton(
                label = "Schedule",
                icon = Icons.Outlined.CalendarToday,
                selected = currentTab == TvTab.Schedule,
                focusRequester = scheduleFocus,
                focusProps = {
                    up = searchFocus
                    down = watchlistFocus
                    right = contentFocus
                },
                contentFocus = contentFocus,
                onClick = { onTabSelected(TvTab.Schedule) },
            )
            TvRailIconButton(
                label = "List",
                icon = Icons.Outlined.Bookmarks,
                selected = currentTab == TvTab.Watchlist,
                focusRequester = watchlistFocus,
                focusProps = {
                    up = scheduleFocus
                    down = logoutFocus
                    right = contentFocus
                },
                contentFocus = contentFocus,
                onClick = { onTabSelected(TvTab.Watchlist) },
            )
        }

        TvRailIconButton(
            label = "Logout",
            icon = Icons.AutoMirrored.Outlined.Logout,
            selected = false,
            focusRequester = logoutFocus,
            focusProps = {
                up = watchlistFocus
                right = contentFocus
            },
            contentFocus = contentFocus,
            onClick = onLogout,
        )
    }
}

@Composable
private fun TvRailIconButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    focusRequester: FocusRequester? = null,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    /** Force Right into main content (focusGroup often blocks focusProps alone on TV). */
    contentFocus: FocusRequester? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = CircleShape
    val bg = when {
        focused -> Color.White.copy(alpha = 0.18f)
        selected -> TvTheme.selectedFill()
        else -> Color.Transparent
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(TvTheme.railItemSize)
                .clip(shape)
                .background(bg, shape)
                .onFocusChanged { focused = it.isFocused }
                .tvFocusableClick(
                    shape = shape,
                    focusRequester = focusRequester,
                    focusProps = focusProps,
                    scaleOnFocus = 1.12f,
                    onDpad = { key ->
                        if (key == Key.DirectionRight && contentFocus != null) {
                            contentFocus.tryRequestFocus()
                        } else {
                            false
                        }
                    },
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = when {
                    focused -> Color.White
                    selected -> AppColors.accent
                    else -> AppColors.text.copy(alpha = 0.75f)
                },
                modifier = Modifier.size(TvTheme.railIcon),
            )
        }
        if (focused || selected) {
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                color = if (focused) Color.White else AppColors.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TvHomeTab(
    state: HomeUiState,
    contentFocus: FocusRequester,
    railFocus: FocusRequester,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onViewContinueWatchingMore: () -> Unit = {},
    onViewLatestEpisodesMore: () -> Unit = {},
    onViewNewOnAppMore: () -> Unit = {},
) {
    val preferDub by com.r3ap3redit.anisurgex.AppComponent.settingsStore.defaultLangFlow.collectAsState(initial = false)
    val preferredWatchLang = if (preferDub) "dub" else "sub"
    val scrollState = rememberScrollState()

    if (state.isLoading && state.latestAired.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White.copy(alpha = 0.9f), strokeWidth = 2.5.dp)
        }
        return
    }

    // Featured = same source as desktop HeroCarousel (latest aired from /home).
    val heroPool = when {
        state.latestAired.isNotEmpty() -> state.latestAired
        state.newOnSite.isNotEmpty() -> state.newOnSite
        state.trendingWeek.isNotEmpty() -> state.trendingWeek
        else -> emptyList()
    }
    // One primary featured + a few more (horizontal). Keep short for remote UX.
    val heroItems = heroPool.distinctBy { it.activeSlug }.take(5)
    val hasHero = heroItems.isNotEmpty()
    val moreHeroCount = (heroItems.size - 1).coerceAtLeast(0)

    val visibleRows = state.layout.rows.filter { it.visible && it.id in RowId.TV_SUPPORTED }
    data class ShelfSpec(
        val key: String,
        val title: String,
        val items: List<AnimeItem>? = null,
        val continueItems: List<com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem>? = null,
        val showLatestLangBadge: Boolean = false,
        val onSeeAll: (() -> Unit)? = null,
    )
    val shelves = buildList {
        val layoutHasContinue = visibleRows.any { it.id == RowId.CONTINUE_WATCHING }
        if (state.continueWatching.isNotEmpty() && !layoutHasContinue) {
            add(
                ShelfSpec(
                    key = "continue-extra",
                    title = "Continue Watching",
                    continueItems = state.continueWatching,
                    onSeeAll = onViewContinueWatchingMore,
                ),
            )
        }
        visibleRows.forEach { row ->
            when (row.id) {
                RowId.CONTINUE_WATCHING -> if (state.continueWatching.isNotEmpty()) {
                    add(
                        ShelfSpec(
                            key = "continue",
                            title = "Continue Watching",
                            continueItems = state.continueWatching,
                            onSeeAll = onViewContinueWatchingMore,
                        ),
                    )
                }
                RowId.LATEST_EPISODES -> if (state.latestAired.isNotEmpty()) {
                    add(
                        ShelfSpec(
                            key = "latest",
                            title = "Latest Episodes",
                            items = state.latestAired,
                            showLatestLangBadge = true,
                            onSeeAll = onViewLatestEpisodesMore,
                        ),
                    )
                }
                RowId.TRENDING_WEEK -> if (state.trendingWeek.isNotEmpty()) {
                    add(ShelfSpec("trending", "Trending This Week", items = state.trendingWeek))
                }
                RowId.NEW_SEASONS -> if (state.newSeasons.isNotEmpty()) {
                    add(ShelfSpec("seasons", "New Seasons", items = state.newSeasons))
                }
                RowId.NEW_ON_APP -> if (state.newOnSite.isNotEmpty()) {
                    add(
                        ShelfSpec(
                            key = "new",
                            title = "New on Anisurge",
                            items = state.newOnSite,
                            onSeeAll = onViewNewOnAppMore,
                        ),
                    )
                }
                RowId.RECOMMENDED -> if (state.recommended.isNotEmpty()) {
                    add(ShelfSpec("rec", "Recommended", items = state.recommended))
                }
                RowId.UPCOMING -> if (state.upcoming.isNotEmpty()) {
                    add(ShelfSpec("upcoming", "Upcoming", items = state.upcoming))
                }
                RowId.HIDDEN_GEMS -> if (state.hiddenGems.isNotEmpty()) {
                    add(ShelfSpec("gems", "Hidden Gems", items = state.hiddenGems))
                }
            }
        }
    }

    // One FocusRequester per shelf — stays attached because home uses verticalScroll
    // (NOT LazyColumn). Lazy vertical lists recycle items and destroy requesters mid-nav.
    val shelfFocuses = remember(shelves.size) {
        List(shelves.size.coerceAtLeast(1)) { FocusRequester() }
    }
    val moreHeroFocuses = remember(moreHeroCount) {
        List(moreHeroCount.coerceAtLeast(1)) { FocusRequester() }
    }

    fun shelfFocus(i: Int): FocusRequester? = shelfFocuses.getOrNull(i)
    fun downFromHero(): FocusRequester? =
        when {
            moreHeroCount > 0 -> moreHeroFocuses[0]
            shelves.isNotEmpty() -> shelfFocuses[0]
            else -> null
        }

    val contentReady = hasHero || shelves.isNotEmpty()
    LaunchedEffect(contentReady, hasHero, shelves.size) {
        if (!contentReady) return@LaunchedEffect
        kotlinx.coroutines.delay(140)
        if (hasHero) contentFocus.tryRequestFocus()
        else shelfFocuses.firstOrNull()?.tryRequestFocus()
    }

    // Column+verticalScroll keeps every shelf composed so ↑/↓ FocusRequesters never dispose.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (heroItems.isNotEmpty()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "LATEST ON ANISURGE",
                    color = AppColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Featured",
                    color = Color.White,
                    fontSize = TvTheme.title,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "↓ next row  ·  ←→ within row  ·  OK open",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 12.sp,
                )
            }

            val heroDown = downFromHero()
            TvHero(
                item = heroItems.first(),
                focusRequester = contentFocus,
                leftEdge = true,
                railFocus = railFocus,
                wide = true,
                downFocus = heroDown,
                onDown = {
                    heroDown?.tryRequestFocus() == true
                },
                onClick = { onAnimeClick(heroItems.first().activeSlug) },
            )

            if (moreHeroCount > 0) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(moreHeroCount) { offset ->
                        val item = heroItems[offset + 1]
                        val downTo = shelfFocuses.firstOrNull()
                        TvHero(
                            item = item,
                            focusRequester = moreHeroFocuses[offset],
                            leftEdge = false,
                            railFocus = railFocus,
                            wide = false,
                            downFocus = downTo,
                            focusPropsExtra = {
                                up = contentFocus
                                left = if (offset == 0) contentFocus else moreHeroFocuses[offset - 1]
                                if (offset < moreHeroFocuses.lastIndex) right = moreHeroFocuses[offset + 1]
                                if (downTo != null) down = downTo
                            },
                            onDown = { downTo?.tryRequestFocus() == true },
                            onClick = { onAnimeClick(item.activeSlug) },
                        )
                    }
                }
            }
        }

        shelves.forEachIndexed { shelfIndex, shelf ->
            val entryFocus = when {
                shelfIndex == 0 && !hasHero -> contentFocus
                else -> shelfFocuses[shelfIndex]
            }
            val upFocus = when {
                shelfIndex > 0 -> shelfFocuses[shelfIndex - 1]
                moreHeroCount > 0 -> moreHeroFocuses[0]
                hasHero -> contentFocus
                else -> null
            }
            val downFocus = shelfFocuses.getOrNull(shelfIndex + 1)

            TvSectionLabel(
                text = shelf.title,
                onSeeAll = shelf.onSeeAll,
                // Keep "See all" out of the main vertical path so Down isn't stolen.
                seeAllAfterCards = true,
            )

            if (shelf.continueItems != null) {
                TvContinueShelf(
                    items = shelf.continueItems,
                    entryFocus = entryFocus,
                    railFocus = railFocus,
                    upFocus = upFocus,
                    downFocus = downFocus,
                    preferredWatchLang = preferredWatchLang,
                    onWatchClick = onWatchClick,
                )
            } else if (shelf.items != null) {
                TvAnimeShelf(
                    title = null,
                    items = shelf.items,
                    focusRequester = entryFocus,
                    railFocus = railFocus,
                    upFocus = upFocus,
                    downFocus = downFocus,
                    showLatestLangBadge = shelf.showLatestLangBadge,
                    onSeeAll = null,
                    onAnimeClick = onAnimeClick,
                )
            }

            // Optional See all as a focusable after the row (right of path via last card is enough;
            // place a compact focusable under the row only when provided).
            shelf.onSeeAll?.let { seeAll ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    val shape = RoundedCornerShape(TvTheme.pillRadius)
                    Text(
                        "See all ›",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(shape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .tvFocusableClick(
                                shape = shape,
                                focusProps = {
                                    up = entryFocus
                                    if (downFocus != null) down = downFocus
                                    left = entryFocus
                                },
                                onClick = seeAll,
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TvContinueShelf(
    items: List<com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem>,
    entryFocus: FocusRequester,
    railFocus: FocusRequester,
    upFocus: FocusRequester?,
    downFocus: FocusRequester?,
    preferredWatchLang: String,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
) {
    // Cap horizontal focus chain so remotes stay snappy; LazyRow still scrolls.
    val focusCount = items.size.coerceAtMost(12)
    val cardFocuses = remember(focusCount) { List(focusCount.coerceAtLeast(1)) { FocusRequester() } }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(TvTheme.shelfGap)) {
        items(items.size) { index ->
            val item = items[index]
            val fr = when {
                index == 0 -> entryFocus
                index < focusCount -> cardFocuses[index]
                else -> null
            }
            TvContinueWatchingCard(
                item = item,
                focusRequester = fr,
                leftEdge = index == 0,
                railFocus = railFocus,
                upFocus = if (index == 0) upFocus else null,
                downFocus = if (index == 0) downFocus else null,
                leftFocus = when {
                    index == 0 -> null // rail via leftEdge
                    index - 1 == 0 -> entryFocus
                    index - 1 < focusCount -> cardFocuses[index - 1]
                    else -> null
                },
                rightFocus = when {
                    index + 1 < focusCount && index + 1 == 0 -> entryFocus
                    index + 1 < focusCount -> cardFocuses[index + 1]
                    index + 1 < items.size && index + 1 >= focusCount -> null
                    else -> null
                },
                onClick = {
                    onWatchClick(
                        item.animeId,
                        item.language?.takeIf {
                            it.equals("sub", true) || it.equals("dub", true)
                        } ?: preferredWatchLang,
                        item.displayEpisode,
                        item.server,
                        item.progress,
                    )
                },
            )
        }
    }
}

@Composable
private fun TvSectionLabel(
    text: String,
    onSeeAll: (() -> Unit)? = null,
    /** When true, omit inline See all (rendered under the shelf so it doesn't steal Down). */
    seeAllAfterCards: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = TvTheme.section,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.3).sp,
        )
        if (onSeeAll != null && !seeAllAfterCards) {
            val shape = RoundedCornerShape(TvTheme.pillRadius)
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .tvFocusableClick(shape = shape, onClick = onSeeAll)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "See all",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "›",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun TvHero(
    item: AnimeItem,
    focusRequester: FocusRequester?,
    leftEdge: Boolean,
    railFocus: FocusRequester,
    wide: Boolean = false,
    downFocus: FocusRequester? = null,
    focusPropsExtra: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    onDown: (() -> Boolean)? = null,
    onClick: () -> Unit,
) {
    val bannerUrl = item.bannerUrl ?: item.imageUrl
    val title = item.displayTitle.ifBlank { item.english.ifBlank { item.romaji.ifBlank { "Anime" } } }
    val shape = RoundedCornerShape(TvTheme.panelRadius)
    val epLabel = item.episode?.episodeNumber?.takeIf { it > 0 }?.let { "EP $it" }
        ?: item.epCount?.takeIf { it > 0 }?.let { "$it eps" }
    val metaBits = buildList {
        item.format.takeIf { it.isNotBlank() }?.let { add(it) }
        item.status.takeIf { it.isNotBlank() }?.let { add(it) }
        epLabel?.let { add(it) }
    }.joinToString(" · ")

    Box(
        modifier = Modifier
            .then(
                // Compact featured so more shelves fit on-screen without scrolling first.
                if (wide) Modifier.fillMaxWidth().height(200.dp)
                else Modifier.width(260.dp).height(140.dp)
            )
            .clip(shape)
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = {
                    if (leftEdge) left = railFocus
                    if (downFocus != null) down = downFocus
                    focusPropsExtra?.invoke(this)
                },
                scaleOnFocus = 1.03f,
                onDpad = { key ->
                    when {
                        key == Key.DirectionLeft && leftEdge -> railFocus.tryRequestFocus()
                        key == Key.DirectionDown && onDown != null -> onDown()
                        key == Key.DirectionDown && downFocus != null -> downFocus.tryRequestFocus()
                        else -> false
                    }
                },
                onClick = onClick,
            ),
    ) {
        AsyncImage(
            model = bannerUrl,
            contentDescription = title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(Modifier.fillMaxSize().background(TvTheme.heroScrim()))
        Box(
            Modifier
                .fillMaxSize()
                .background(TvTheme.bottomFade())
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(if (wide) 32.dp else 24.dp)
                .widthIn(max = if (wide) 640.dp else 480.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (wide) {
                Text(
                    "JUST AIRED",
                    color = AppColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                )
            }
            Text(
                text = title,
                color = Color.White,
                fontSize = if (wide) 40.sp else TvTheme.display,
                fontWeight = FontWeight.Bold,
                lineHeight = if (wide) 44.sp else 40.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaBits.isNotBlank()) {
                Text(
                    metaBits,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(TvTheme.pillRadius))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    if (wide) "Open details" else "Open",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = TvTheme.caption,
                )
            }
        }
    }
}

@Composable
private fun TvContinueWatchingCard(
    item: com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem,
    focusRequester: FocusRequester? = null,
    leftEdge: Boolean = false,
    railFocus: FocusRequester? = null,
    upFocus: FocusRequester? = null,
    downFocus: FocusRequester? = null,
    leftFocus: FocusRequester? = null,
    rightFocus: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val title = item.resolveDisplayTitle()
    val progressFrac = if (item.duration > 0) (item.progress / item.duration).toFloat().coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(TvTheme.cardRadius)

    Column(
        modifier = Modifier
            .width(TvTheme.continueWidth)
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = {
                    when {
                        leftEdge && railFocus != null -> left = railFocus
                        leftFocus != null -> left = leftFocus
                    }
                    if (rightFocus != null) right = rightFocus
                    if (upFocus != null) up = upFocus
                    if (downFocus != null) down = downFocus
                },
                onDpad = { key ->
                    when (key) {
                        Key.DirectionLeft -> when {
                            leftEdge && railFocus != null -> railFocus.tryRequestFocus()
                            leftFocus != null -> leftFocus.tryRequestFocus()
                            else -> false
                        }
                        Key.DirectionRight -> rightFocus?.tryRequestFocus() == true
                        Key.DirectionUp -> upFocus?.tryRequestFocus() == true
                        Key.DirectionDown -> downFocus?.tryRequestFocus() == true
                        else -> false
                    }
                },
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(TvTheme.continueHeight)
                .clip(shape)
                .background(AppColors.surface),
        ) {
            AsyncImage(
                model = item.banner ?: item.cover,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFrac)
                        .height(4.dp)
                        .background(Color(0xFF0A84FF)),
                )
            }
            Text(
                text = "EP ${item.displayEpisode}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        Text(
            text = title,
            color = AppColors.text,
            fontSize = TvTheme.body,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TvAnimeShelf(
    title: String?,
    items: List<AnimeItem>,
    railFocus: FocusRequester,
    focusRequester: FocusRequester? = null,
    upFocus: FocusRequester? = null,
    downFocus: FocusRequester? = null,
    showLatestLangBadge: Boolean = false,
    onSeeAll: (() -> Unit)? = null,
    onAnimeClick: (String) -> Unit,
) {
    if (items.isEmpty()) return

    // Explicit horizontal chain for first N cards so ←/→ is reliable on TV.
    val focusCount = items.size.coerceAtMost(14)
    val cardFocuses = remember(focusCount, focusRequester) {
        List(focusCount.coerceAtLeast(1)) { FocusRequester() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (title != null) {
            TvSectionLabel(text = title, onSeeAll = onSeeAll)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(TvTheme.shelfGap)) {
            items(items.size) { index ->
                val anime = items[index]
                val fr = when {
                    index == 0 -> focusRequester
                    index < focusCount -> cardFocuses[index]
                    else -> null
                }
                val leftFr = when {
                    index == 0 -> null
                    index - 1 == 0 -> focusRequester
                    index - 1 < focusCount -> cardFocuses[index - 1]
                    else -> null
                }
                val rightFr = when {
                    index + 1 >= focusCount -> null
                    index + 1 == 0 -> focusRequester
                    else -> cardFocuses.getOrNull(index + 1)
                }
                AnimeCard(
                    item = anime,
                    compact = true,
                    modifier = Modifier.width(TvTheme.posterWidth),
                    showLatestLangBadge = showLatestLangBadge,
                    focusRequester = fr,
                    focusProps = {
                        if (index == 0) {
                            left = railFocus
                            if (upFocus != null) up = upFocus
                            if (downFocus != null) down = downFocus
                        } else {
                            if (leftFr != null) left = leftFr
                            if (rightFr != null) right = rightFr
                            // Non-first cards: Down/Up jump to next/prev shelf entry for consistency
                            if (upFocus != null) up = upFocus
                            if (downFocus != null) down = downFocus
                        }
                        if (index == 0 && rightFr != null) right = rightFr
                    },
                    onDpad = { key ->
                        when (key) {
                            Key.DirectionLeft -> when {
                                index == 0 -> railFocus.tryRequestFocus()
                                leftFr != null -> leftFr.tryRequestFocus()
                                else -> false
                            }
                            Key.DirectionRight -> rightFr?.tryRequestFocus() == true
                            Key.DirectionUp -> upFocus?.tryRequestFocus() == true
                            Key.DirectionDown -> downFocus?.tryRequestFocus() == true
                            else -> false
                        }
                    },
                    onClick = { onAnimeClick(anime.activeSlug) },
                )
            }
        }
    }
}

@Composable
private fun TvFolderPill(
    display: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)?,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(TvTheme.pillRadius)

    val bgColor = when {
        selected -> AppColors.accent
        isFocused -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.08f)
    }

    val borderColor = when {
        isFocused -> AppColors.accent
        selected -> AppColors.accent
        else -> Color.White.copy(alpha = 0.15f)
    }

    Box(
        modifier = Modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(
                width = if (isFocused || selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .onFocusChanged { isFocused = it.isFocused }
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = focusProps,
                scaleOnFocus = 1.08f,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = display,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TvGenrePill(
    label: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)?,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(TvTheme.pillRadius)

    val bgColor = when {
        selected -> AppColors.accent
        isFocused -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.08f)
    }

    val borderColor = when {
        isFocused -> AppColors.accent
        selected -> AppColors.accent
        else -> Color.White.copy(alpha = 0.15f)
    }

    Box(
        modifier = Modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(
                width = if (isFocused || selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .onFocusChanged { isFocused = it.isFocused }
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = focusProps,
                scaleOnFocus = 1.06f,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected || isFocused) Color.White else Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

private val TV_QUICK_GENRES = listOf(
    "Action", "Adventure", "Comedy", "Fantasy", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller"
)

@Composable
private fun TvSearchTab(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onGenreToggle: (String) -> Unit,
    onClearGenres: () -> Unit,
    state: com.r3ap3redit.anisurgex.screens.search.SearchUiState,
    contentFocus: FocusRequester,
    railFocus: FocusRequester,
    onAnimeClick: (String) -> Unit,
) {
    val searchBtnFocus = remember { FocusRequester() }
    val firstResultFocus = remember { FocusRequester() }
    val genreFocuses = remember { List(TV_QUICK_GENRES.size) { FocusRequester() } }
    var fieldFocused by remember { mutableStateOf(false) }
    val hasResults = state.results.isNotEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    "Search",
                    color = Color.White,
                    fontSize = TvTheme.title,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Type · OK search · ↓ genres/results · ← rail",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val fieldShape = RoundedCornerShape(18.dp)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .focusRequester(contentFocus)
                    .focusProperties {
                        left = railFocus
                        right = searchBtnFocus
                        if (genreFocuses.isNotEmpty()) down = genreFocuses[0] else if (hasResults) down = firstResultFocus
                    }
                    .onFocusChanged { fieldFocused = it.isFocused }
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                onSearch()
                                true
                            }
                            else -> false
                        }
                    }
                    .clip(fieldShape)
                    .background(Color.White.copy(alpha = 0.10f), fieldShape)
                    .border(
                        width = if (fieldFocused) TvTheme.focusBorder else 1.dp,
                        color = if (fieldFocused) TvTheme.focusRingColor() else Color.White.copy(alpha = 0.12f),
                        shape = fieldShape,
                    )
                    .padding(horizontal = 20.dp),
                decorationBox = { inner ->
                    Row(
                        Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp),
                        )
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    "Search titles, studios…",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 18.sp,
                                )
                            }
                            inner()
                        }
                    }
                },
            )
            Box(
                modifier = Modifier
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .tvFocusableClick(
                        shape = RoundedCornerShape(18.dp),
                        focusRequester = searchBtnFocus,
                        focusProps = {
                            left = contentFocus
                            if (genreFocuses.isNotEmpty()) down = genreFocuses[0] else if (hasResults) down = firstResultFocus
                        },
                        scaleOnFocus = 1.06f,
                        onClick = onSearch,
                    )
                    .padding(horizontal = 26.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Search",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Quick Genre Filters Row for TV
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(TV_QUICK_GENRES.size) { gIdx ->
                val genre = TV_QUICK_GENRES[gIdx]
                val selected = state.selectedGenres.contains(genre)
                TvGenrePill(
                    label = genre,
                    selected = selected,
                    focusRequester = genreFocuses[gIdx],
                    focusProps = {
                        up = contentFocus
                        left = if (gIdx == 0) railFocus else genreFocuses[gIdx - 1]
                        if (gIdx < genreFocuses.lastIndex) right = genreFocuses[gIdx + 1]
                        if (hasResults) down = firstResultFocus
                    },
                    onClick = { onGenreToggle(genre) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            state.isLoading && state.results.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                        Spacer(Modifier.height(14.dp))
                        Text("Searching…", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                    }
                }
            }
            state.results.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (query.isBlank() && state.selectedGenres.isEmpty()) "Search your next watch" else "No matches found",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = TvTheme.body,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Select a genre pill or use search input",
                            color = Color.White.copy(alpha = 0.35f),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${state.total.coerceAtLeast(state.results.size)} results (showing ${state.results.size})",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                val approxCols = 6
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = TvTheme.posterWidth),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(TvTheme.shelfGap),
                    verticalArrangement = Arrangement.spacedBy(TvTheme.shelfGap),
                    contentPadding = PaddingValues(bottom = 48.dp),
                ) {
                    items(state.results.size) { index ->
                        val anime = state.results[index]
                        val isFirstCol = index % approxCols == 0

                        // Infinite scrolling trigger for TV remote
                        if (index >= state.results.size - 6 && state.hasMore && !state.isLoadingMore && !state.isLoading) {
                            onLoadMore()
                        }

                        AnimeCard(
                            item = anime,
                            compact = true,
                            modifier = Modifier.fillMaxWidth(),
                            focusRequester = if (index == 0) firstResultFocus else null,
                            focusProps = when {
                                isFirstCol && index == 0 -> {
                                    {
                                        left = railFocus
                                        up = genreFocuses.firstOrNull() ?: contentFocus
                                    }
                                }
                                isFirstCol -> {
                                    { left = railFocus }
                                }
                                index < approxCols -> {
                                    { up = genreFocuses.firstOrNull() ?: contentFocus }
                                }
                                else -> null
                            },
                            onClick = { onAnimeClick(anime.activeSlug) },
                        )
                    }

                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(
                                        "Loading more results…",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 13.sp,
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

@Composable
private fun TvWatchlistTab(
    state: com.r3ap3redit.anisurgex.screens.watchlist.WatchlistState,
    contentFocus: FocusRequester,
    railFocus: FocusRequester,
    onFolderSelected: (String) -> Unit,
    onAnimeClick: (String) -> Unit,
) {
    val folders = listOf(
        "All lists" to "All",
        "WATCHING" to "WATCHING",
        "PLANNING" to "PLANNING",
        "COMPLETED" to "COMPLETED",
        "PAUSED" to "PAUSED",
        "DROPPED" to "DROPPED",
    )
    val firstGridFocus = remember { FocusRequester() }
    val folderRequesters = remember { List(folders.size) { FocusRequester() } }
    val hasItems = state.items.isNotEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Bookmarks,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    "My List",
                    color = Color.White,
                    fontSize = TvTheme.title,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "← → folders · ↓ posters · ← rail",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            if (hasItems) {
                Text(
                    "${state.items.size} titles",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(folders.size) { index ->
                val (label, apiFolder) = folders[index]
                val selected = state.selectedFolder.equals(label, ignoreCase = true) ||
                    (label == "All lists" && state.selectedFolder.equals("All", ignoreCase = true))
                val display = when (label) {
                    "All lists" -> "All"
                    else -> label.lowercase().replaceFirstChar { it.uppercase() }
                }

                TvFolderPill(
                    display = display,
                    selected = selected,
                    focusRequester = if (index == 0) contentFocus else folderRequesters[index],
                    focusProps = {
                        when (index) {
                            0 -> {
                                left = railFocus
                                if (folders.size > 1) right = folderRequesters[1]
                                if (hasItems) down = firstGridFocus
                            }
                            else -> {
                                left = if (index == 1) contentFocus else folderRequesters[index - 1]
                                if (index < folders.lastIndex) right = folderRequesters[index + 1]
                                if (hasItems) down = firstGridFocus
                            }
                        }
                    },
                    onClick = { onFolderSelected(apiFolder) },
                )
            }
        }
        Spacer(Modifier.height(22.dp))

        when {
            state.isLoading && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                }
            }
            state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.Bookmarks,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Nothing in this list",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = TvTheme.body,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Add titles from anime info · Add to List",
                            color = Color.White.copy(alpha = 0.35f),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            else -> {
                val approxCols = 6
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = TvTheme.posterWidth),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(TvTheme.shelfGap),
                    verticalArrangement = Arrangement.spacedBy(TvTheme.shelfGap),
                    contentPadding = PaddingValues(bottom = 48.dp),
                ) {
                    items(state.items.size) { index ->
                        val anime = state.items[index]
                        val isFirstCol = index % approxCols == 0
                        AnimeCard(
                            item = anime,
                            compact = true,
                            modifier = Modifier.fillMaxWidth(),
                            focusRequester = if (index == 0) firstGridFocus else null,
                            focusProps = when {
                                isFirstCol && index == 0 -> {
                                    {
                                        left = railFocus
                                        up = contentFocus
                                    }
                                }
                                isFirstCol -> {
                                    { left = railFocus }
                                }
                                index < approxCols -> {
                                    { up = contentFocus }
                                }
                                else -> null
                            },
                            onClick = { onAnimeClick(anime.activeSlug) },
                        )
                    }
                }
            }
        }
    }
}
