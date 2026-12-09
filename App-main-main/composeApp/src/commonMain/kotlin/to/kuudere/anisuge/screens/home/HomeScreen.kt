package com.r3ap3redit.anisurgex.screens.home

import com.r3ap3redit.anisurgex.ui.OfflineState
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.data.models.UserProfile
import androidx.compose.material.icons.outlined.Person

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.Crossfade
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.logo_txt
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Bookmark
import com.r3ap3redit.anisurgex.ui.WatchlistBottomSheet
import com.r3ap3redit.anisurgex.AppComponent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import com.r3ap3redit.anisurgex.screens.settings.SettingsTab
import com.r3ap3redit.anisurgex.screens.settings.SettingsScreen
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.max
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.absoluteValue
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem
import com.r3ap3redit.anisurgex.data.models.RowId
import com.r3ap3redit.anisurgex.utils.DownloadManager
import com.r3ap3redit.anisurgex.utils.DownloadTask
import com.r3ap3redit.anisurgex.utils.formatFloat
import com.r3ap3redit.anisurgex.utils.padTwo
import com.r3ap3redit.anisurgex.platform.DraggableWindowArea
import com.r3ap3redit.anisurgex.platform.WindowManagementButtons
import com.r3ap3redit.anisurgex.screens.search.SearchScreen
import com.r3ap3redit.anisurgex.screens.search.SearchViewModel
import com.r3ap3redit.anisurgex.screens.watchlist.WatchlistScreen
import com.r3ap3redit.anisurgex.screens.watchlist.WatchlistViewModel
import com.r3ap3redit.anisurgex.screens.schedule.ScheduleScreen
import com.r3ap3redit.anisurgex.screens.schedule.ScheduleViewModel
import com.r3ap3redit.anisurgex.screens.chat.LiveChatScreen
import com.r3ap3redit.anisurgex.screens.chat.LiveChatViewModel
import com.r3ap3redit.anisurgex.screens.settings.SettingsScreen
import com.r3ap3redit.anisurgex.screens.settings.SettingsViewModel
import com.r3ap3redit.anisurgex.ui.AnimeCard
import com.r3ap3redit.anisurgex.ui.ConfirmDialog
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.i18n.AppStrings
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import androidx.compose.runtime.SideEffect
import com.r3ap3redit.anisurgex.ui.ProfileAvatar
import com.r3ap3redit.anisurgex.ui.navFocusChain
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

enum class AnisugTab { Home, Search, Calendar, Bookmarks, Downloads, Settings }

@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    searchViewModel: SearchViewModel,
    watchlistViewModel: WatchlistViewModel,
    scheduleViewModel: ScheduleViewModel,
    settingsViewModel: SettingsViewModel,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onWatchOffline: (String, Int, String, String) -> Unit = { _, _, _, _ -> },
    onLogout: () -> Unit = {},
    onExit: () -> Unit = {},
    onViewContinueWatchingMore: () -> Unit = {},
    onViewLatestEpisodesMore: () -> Unit = {},
    onViewNewOnAppMore: () -> Unit = {},
    liveChatViewModel: LiveChatViewModel,
    onLiveChatClick: () -> Unit = {},
    onAnnouncementsClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onW2gClick: () -> Unit = {},
    onLiveChatSignIn: () -> Unit = {},
    onChatAction: (String) -> Unit = {},
    announcementUnreadCount: Int = 0,
    onOpenLayoutEditor: () -> Unit = {},
    startOnDownloads: Boolean = false,
    startTab: String? = null,
    startSettingsTab: SettingsTab? = null,
    onHomeBackActionChange: ((() -> Boolean)?) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val homeState by homeViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val liveChatState by liveChatViewModel.uiState.collectAsState()
    val chatUnreadCount = liveChatState.unreadCount

    // Keep a background chat connection alive (when signed in) so the unread badge counts new
    // messages even while the chat screen is closed.
    LaunchedEffect(homeState.userProfile?.effectiveId) {
        if (homeState.userProfile != null) {
            liveChatViewModel.ensureBackgroundConnection()
        }
    }
    var initialSettingsTab by remember(startSettingsTab) { mutableStateOf(startSettingsTab) }
    var currentTab by rememberSaveable(
        startOnDownloads,
        startTab,
        startSettingsTab,
        stateSaver = Saver(
            save = { it.name },
            restore = { saved -> AnisugTab.entries.firstOrNull { it.name == saved } ?: AnisugTab.Home }
        )
    ) {
        val initial = if (startOnDownloads) AnisugTab.Downloads else {
            AnisugTab.entries.firstOrNull { it.name.equals(startTab, ignoreCase = true) } ?: AnisugTab.Home
        }
        mutableStateOf(initial)
    }
    var prevTabIndex by remember { mutableStateOf(0) }
    // Deep links that re-navigate to home?tab=… / settingsTab=… must switch tabs even when
    // Home is already in the back stack (launchSingleTop updates args, not initial remember).
    LaunchedEffect(startOnDownloads, startTab, startSettingsTab) {
        val target = when {
            startOnDownloads -> AnisugTab.Downloads
            !startTab.isNullOrBlank() ->
                AnisugTab.entries.firstOrNull { it.name.equals(startTab, ignoreCase = true) }
            else -> null
        }
        if (target != null && currentTab != target) {
            prevTabIndex = AnisugTab.entries.indexOf(currentTab)
            currentTab = target
        }
        if (startSettingsTab != null) {
            initialSettingsTab = startSettingsTab
            if (target == AnisugTab.Settings || currentTab == AnisugTab.Settings) {
                settingsViewModel.onTabSelected(startSettingsTab)
                settingsViewModel.openMobileSettingsDetail(startSettingsTab)
            }
        }
    }
    var showWatchlistFor by remember { mutableStateOf<AnimeItem?>(null) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDesktopLiveChat by rememberSaveable { mutableStateOf(false) }
    val hazeState = remember { HazeState() }

    // Function to switch tabs with history tracking
    val switchTab: (AnisugTab, SettingsTab?) -> Unit = { newTab, initialNested ->
        prevTabIndex = AnisugTab.entries.indexOf(currentTab)
        initialSettingsTab = initialNested
        currentTab = newTab
    }

    LaunchedEffect(Unit) {
        // Loging states are now reactive — ViewModels handle their own initial check
        // but we can still trigger a global sync here if needed.
    }

    LaunchedEffect(currentTab) {
        if (currentTab != AnisugTab.Settings) {
            settingsViewModel.closeMobileSettingsDetail()
            if (settingsState.showProfileAccount) {
                settingsViewModel.closeProfileAccount()
            }
        }
    }

    val interceptsAppExitBack =
        showDesktopLiveChat ||
                settingsState.mobileSettingsDetailTab != null ||
                settingsState.showProfileAccount ||
                currentTab != AnisugTab.Home

    SideEffect {
        onHomeBackActionChange(
            if (interceptsAppExitBack) {
                {
                    when {
                        showDesktopLiveChat -> {
                            showDesktopLiveChat = false
                            true
                        }

                        settingsViewModel.handleSettingsBack() -> true
                        currentTab != AnisugTab.Home -> {
                            currentTab = AnisugTab.entries.getOrElse(prevTabIndex) { AnisugTab.Home }
                            true
                        }

                        else -> false
                    }
                }
            } else {
                null
            },
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.background)) {
        val isDesktop = maxWidth >= 800.dp

        Column(Modifier.fillMaxSize()) {
            if (isDesktop) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (showDesktopLiveChat) {
                        LiveChatScreen(
                            viewModel = liveChatViewModel,
                            onBack = { showDesktopLiveChat = false },
                            onSignIn = onLiveChatSignIn,
                            onAction = onChatAction,
                            announcementUnreadCount = announcementUnreadCount,
                            onAnnouncementsClick = onAnnouncementsClick,
                            onExit = onExit,
                        )
                    } else {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                )).togetherWith(
                                    fadeOut(tween(150, easing = FastOutSlowInEasing)) + scaleOut(
                                        targetScale = 0.995f,
                                        animationSpec = tween(150, easing = FastOutSlowInEasing),
                                    )
                                )
                            }
                        ) { tab ->
                            TabContent(
                                tab = tab,
                                homeState = homeState,
                                homeViewModel = homeViewModel,
                                searchViewModel = searchViewModel,
                                watchlistViewModel = watchlistViewModel,
                                scheduleViewModel = scheduleViewModel,
                                settingsViewModel = settingsViewModel,
                                onAnimeClick = onAnimeClick,
                                onWatchClick = onWatchClick,
                                onWatchOffline = onWatchOffline,
                                onLogout = { showLogoutConfirm = true },
                                onViewContinueWatchingMore = onViewContinueWatchingMore,
                                onWatchlistClick = { showWatchlistFor = it },
                                onViewLatestEpisodesMore = onViewLatestEpisodesMore,
                                onViewNewOnAppMore = onViewNewOnAppMore,
                                onSearchLatest = {
                                    searchViewModel.onSortChange("Latest")
                                    searchViewModel.search()
                                    prevTabIndex = AnisugTab.entries.indexOf(currentTab)
                                    currentTab = AnisugTab.Search
                                },
                                onExit = onExit,
                                onOpenLayoutEditor = onOpenLayoutEditor,
                                initialSettingsTab = initialSettingsTab,
                            )
                        }
                    }
                }
                // Bottom dock
                AnisugSidebar(
                    avatarUrl = homeState.userProfile?.effectiveAvatar,
                    avatarFrameUrl = homeState.userProfile?.equippedFrameUrl,
                    avatarOuterFrameUrl = homeState.userProfile?.equippedOuterFrameUrl,
                    selectedTab = currentTab,
                    isLiveChatSelected = showDesktopLiveChat,
                    isLoggingOut = homeState.isLoggingOut,
                    onTabSelect = { tab, nested ->
                        showDesktopLiveChat = false
                        switchTab(tab, nested)
                    },
                    onLiveChatClick = { showDesktopLiveChat = true },
                    onAnnouncementsClick = onAnnouncementsClick,
                    onGamesClick = onGamesClick,
                    onAiChatClick = onAiChatClick,
                    onW2gClick = onW2gClick,
                    chatUnreadCount = chatUnreadCount,
                    announcementUnreadCount = announcementUnreadCount,
                    onLogout = { showLogoutConfirm = true },
                )
            } else {
                // Mobile: Glass layout with overlapping bars
                val density = LocalDensity.current
                var topBarHeightPx by remember { mutableIntStateOf(with(density) { 76.dp.roundToPx() }) }
                var bottomBarHeightPx by remember { mutableIntStateOf(with(density) { 80.dp.roundToPx() }) }
                val topBarHeight = with(density) { topBarHeightPx.toDp() }
                val bottomBarHeight = with(density) { bottomBarHeightPx.toDp() }
                val useFloatingBottomBar = settingsState.floatingBottomNav
                // Home hero draws under the top chrome; black→transparent scrim only after scroll.
                var homeScrollPx by remember { mutableIntStateOf(0) }
                val isHomeTab = currentTab == AnisugTab.Home
                LaunchedEffect(currentTab) {
                    if (!isHomeTab) homeScrollPx = 0
                }
                // 0 at top of home (no black strip), 1 once user has scrolled the feed up.
                val targetScrim = if (isHomeTab) {
                    (homeScrollPx / 96f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val topScrimProgress by animateFloatAsState(
                    targetValue = targetScrim,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "home_top_scrim",
                )

                Box(Modifier.weight(1f).fillMaxHeight()) {
                    // Content draws under floating chrome so Haze can blur real pixels through the
                    // liquid dock (Image 116). Do NOT reserve a bottom pad here — that left a solid
                    // black band under the pill with nothing to blur. Scroll lists keep their own
                    // end spacers so the last rows stay reachable above the dock.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState)
                            .padding(
                                top = if (isHomeTab || currentTab == AnisugTab.Settings) 0.dp else topBarHeight,
                                // Full-height bar only: reserve space. Floating liquid dock: 0.
                                bottom = if (useFloatingBottomBar) 0.dp else bottomBarHeight,
                            )
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                )).togetherWith(
                                    fadeOut(tween(150, easing = FastOutSlowInEasing)) + scaleOut(
                                        targetScale = 0.995f,
                                        animationSpec = tween(150, easing = FastOutSlowInEasing),
                                    )
                                )
                            }
                        ) { tab ->
                            TabContent(
                                tab = tab,
                                homeState = homeState,
                                homeViewModel = homeViewModel,
                                searchViewModel = searchViewModel,
                                watchlistViewModel = watchlistViewModel,
                                scheduleViewModel = scheduleViewModel,
                                settingsViewModel = settingsViewModel,
                                onAnimeClick = onAnimeClick,
                                onWatchClick = onWatchClick,
                                onWatchOffline = onWatchOffline,
                                onLogout = { showLogoutConfirm = true },
                                onViewContinueWatchingMore = onViewContinueWatchingMore,
                                onWatchlistClick = { showWatchlistFor = it },
                                onViewLatestEpisodesMore = onViewLatestEpisodesMore,
                                onViewNewOnAppMore = onViewNewOnAppMore,
                                onSearchLatest = {
                                    searchViewModel.onSortChange("Latest")
                                    searchViewModel.search()
                                    prevTabIndex = AnisugTab.entries.indexOf(currentTab)
                                    currentTab = AnisugTab.Search
                                },
                                onExit = onExit,
                                onOpenLayoutEditor = onOpenLayoutEditor,
                                initialSettingsTab = initialSettingsTab,
                                onHomeScrollOffsetChange = { homeScrollPx = it },
                            )
                        }
                    }

                    // Top Bar — measured so non-home tabs know how tall it is
                    if (currentTab != AnisugTab.Settings) {
                        MobileTopBar(
                            avatarUrl = homeState.userProfile?.effectiveAvatar,
                            avatarFrameUrl = homeState.userProfile?.equippedFrameUrl,
                            avatarOuterFrameUrl = homeState.userProfile?.equippedOuterFrameUrl,
                            onDownloadClick = {
                                prevTabIndex = AnisugTab.entries.indexOf(currentTab)
                                currentTab = AnisugTab.Downloads
                            },
                            onProfileClick = {
                                settingsViewModel.openMobileSettingsDetail(SettingsTab.Profile)
                                settingsViewModel.onTabSelected(SettingsTab.Profile)
                                switchTab(AnisugTab.Settings, SettingsTab.Profile)
                            },
                            onLiveChatClick = onLiveChatClick,
                            onAnnouncementsClick = onAnnouncementsClick,
                            onGamesClick = onGamesClick,
                            onAiChatClick = onAiChatClick,
                            onW2gClick = onW2gClick,
                            chatUnreadCount = chatUnreadCount,
                            announcementUnreadCount = announcementUnreadCount,
                            useQuickActionMenu = settingsState.quickActionMenu,
                            hazeState = hazeState,
                            scrimProgress = topScrimProgress,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .onGloballyPositioned { topBarHeightPx = it.size.height }
                        )
                    }

                    // Bottom Bar — measured so content knows how tall it is
                    if (useFloatingBottomBar) {
                        AnisugBottomBar(
                            selectedTab = currentTab,
                            onTabSelect = { newTab -> switchTab(newTab, null) },
                            hazeState = hazeState,
                            liquidGlass = settingsState.liquidGlassBottomNav,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .onGloballyPositioned { bottomBarHeightPx = it.size.height }
                        )
                    } else {
                        NormalAnisugBottomBar(
                            selectedTab = currentTab,
                            onTabSelect = { newTab -> switchTab(newTab, null) },
                            hazeState = hazeState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .onGloballyPositioned { bottomBarHeightPx = it.size.height }
                        )
                    }
                }
            }
        }

        // ── Watchlist Bottom Sheet ──────────────────────────────────────────
        if (showWatchlistFor != null) {
            WatchlistBottomSheet(
                currentFolder = null, // We don't have this info here easily
                onSelect = { folder ->
                    val anime = showWatchlistFor!!
                    homeViewModel.updateWatchlist(
                        animeId = anime.id,
                        folder = folder,
                        anilistId = anime.anilistId,
                        malId = anime.malId,
                    )
                    showWatchlistFor = null
                },
                onDismiss = { showWatchlistFor = null }
            )
        }

        if (showLogoutConfirm) {
            ConfirmDialog(
                title = strings.logout,
                message = "Are you sure you want to logout of your account? This will end your current session.",
                confirmLabel = strings.logout,
                onConfirm = {
                    showLogoutConfirm = false
                    homeViewModel.logout(onComplete = onLogout)
                },
                onDismiss = { showLogoutConfirm = false }
            )
        }
    }
}

@Composable
private fun TabContent(
    tab: AnisugTab,
    homeState: HomeUiState,
    homeViewModel: HomeViewModel,
    searchViewModel: SearchViewModel,
    watchlistViewModel: WatchlistViewModel,
    scheduleViewModel: ScheduleViewModel,
    settingsViewModel: SettingsViewModel,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onWatchOffline: (String, Int, String, String) -> Unit,
    onLogout: () -> Unit,
    onViewContinueWatchingMore: () -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
    onViewLatestEpisodesMore: () -> Unit,
    onViewNewOnAppMore: () -> Unit,
    onSearchLatest: () -> Unit,
    onExit: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    initialSettingsTab: SettingsTab?,
    onHomeScrollOffsetChange: (Int) -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        com.r3ap3redit.anisurgex.platform.DraggableWindowArea(
            modifier = Modifier.fillMaxWidth().height(84.dp).align(Alignment.TopStart)
        ) { }

        when (tab) {
            AnisugTab.Home -> {
                AnimatedContent(
                    targetState = homeState.isLoading && homeState.latestAired.isEmpty(),
                    transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(300)) },
                    label = "HomeLoadingTransition"
                ) { isLoading ->
                    when {
                        isLoading ->
                            Box(Modifier.fillMaxSize(), Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.accent, strokeWidth = 3.dp)
                            }

                        homeState.isOffline && homeState.latestAired.isEmpty() ->
                            com.r3ap3redit.anisurgex.ui.OfflineState(
                                onRetry = { homeViewModel.refresh(force = true) },
                                isLoading = homeState.isLoading
                            )

                        homeState.error != null && homeState.latestAired.isEmpty() ->
                            Box(Modifier.fillMaxSize(), Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Text(
                                        homeState.error,
                                        color = AppColors.textMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { homeViewModel.refresh(force = true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent)
                                    ) { Text("Retry") }
                                }
                            }

                        else -> {
                            val settingsState by settingsViewModel.uiState.collectAsState()
                            HomeContent(
                                homeState,
                                onAnimeClick,
                                onWatchClick,
                                onWatchlistClick = onWatchlistClick,
                                compactCards = settingsState.compactCards,
                                showScoreBadges = settingsState.showScoreBadges,
                                homeDesign = settingsState.homeDesign,
                                onRefresh = { homeViewModel.refresh(force = true) },
                                onViewContinueWatchingMore = onViewContinueWatchingMore,
                                onViewLatestEpisodesMore = onViewLatestEpisodesMore,
                                onViewNewOnAppMore = onViewNewOnAppMore,
                                onExit = onExit,
                                onOpenLayoutEditor = onOpenLayoutEditor,
                                onRemoveContinueItem = { homeViewModel.removeContinueItem(it) },
                                onScrollOffsetChange = onHomeScrollOffsetChange,
                            )
                        }
                    }
                }
            }

            AnisugTab.Search -> SearchScreen(searchViewModel, onAnimeClick, onExit = onExit)
            AnisugTab.Bookmarks -> WatchlistScreen(
                watchlistViewModel,
                onAnimeClick,
                onExit = onExit,
            )
            AnisugTab.Calendar -> {
                val settingsState by settingsViewModel.uiState.collectAsState()
                ScheduleScreen(
                    viewModel = scheduleViewModel,
                    onAnimeClick = onAnimeClick,
                    onExit = onExit,
                    useLegacyUi = settingsState.legacyScheduleUi,
                )
            }

            AnisugTab.Downloads -> DownloadsTab(onWatchOffline, onExit = onExit)
            AnisugTab.Settings -> SettingsScreen(
                viewModel = settingsViewModel,
                onLogout = onLogout,
                onRefresh = { homeViewModel.refresh(force = true) },
                isLoggingOut = homeState.isLoggingOut,
                initialTab = initialSettingsTab,
                onExit = onExit,
                onOpenHomeLayout = onOpenLayoutEditor,
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    state: HomeUiState,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
    compactCards: Boolean = false,
    showScoreBadges: Boolean = true,
    homeDesign: String = "classic",
    onRefresh: () -> Unit = {},
    onViewContinueWatchingMore: () -> Unit = {},
    onViewLatestEpisodesMore: () -> Unit = {},
    onViewNewOnAppMore: () -> Unit = {},
    onExit: () -> Unit = {},
    onOpenLayoutEditor: () -> Unit = {},
    onRemoveContinueItem: (ContinueWatchingItem) -> Unit = {},
    onScrollOffsetChange: (Int) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val strings = LocalAppStrings.current

    val design = if (homeDesign.isNullOrBlank()) "classic" else homeDesign
    val useMinimalistic = design == "minimalistic"
    val useExpandedCarousel = design == "expanded"
    val useNeo = design == "neo"

    // Classic design uses this Column scroll; other designs report via their own callbacks.
    LaunchedEffect(useMinimalistic, useNeo, scrollState) {
        if (useMinimalistic || useNeo) return@LaunchedEffect
        snapshotFlow { scrollState.value }
            .distinctUntilChanged()
            .collect { onScrollOffsetChange(it) }
    }

    val innerContent: @Composable () -> Unit = {
        if (useMinimalistic) {
            MinimalisticHomeContent(
                state = state,
                onAnimeClick = onAnimeClick,
                onWatchClick = onWatchClick,
                onViewContinueWatchingMore = onViewContinueWatchingMore,
                onViewLatestEpisodesMore = onViewLatestEpisodesMore,
                onViewNewOnAppMore = onViewNewOnAppMore,
                onRemoveContinueItem = onRemoveContinueItem,
                showScore = showScoreBadges,
                onScrollOffsetChange = onScrollOffsetChange,
            )
        } else if (useNeo) {
            NeoHomeContent(
                state = state,
                onAnimeClick = onAnimeClick,
                onWatchClick = onWatchClick,
                onViewContinueWatchingMore = onViewContinueWatchingMore,
                onViewLatestEpisodesMore = onViewLatestEpisodesMore,
                onViewNewOnAppMore = onViewNewOnAppMore,
                onRemoveContinueItem = onRemoveContinueItem,
                showScore = showScoreBadges,
                onScrollOffsetChange = onScrollOffsetChange,
            )
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(scrollState)) {
                Box(Modifier.fillMaxWidth()) {
                    if (state.latestAired.isNotEmpty()) {
                        // ── Hero Carousel ──────────────────────────────────────────────
                        HeroCarousel(
                            items = state.latestAired,
                            onAnimeClick = { onAnimeClick(it.activeSlug) },
                            onWatchClick = { item, lang, ep -> onWatchClick(item.activeSlug, lang, ep, null, null) },
                            onWatchlistClick = onWatchlistClick,
                            expandedCarousel = useExpandedCarousel
                        )
                    }

                    com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                        onClose = onExit,
                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                    )
                }

                Spacer(Modifier.height(if (isDesktopPlatform) 8.dp else 2.dp))

                val orderedRows = state.layout.rows.filter { it.visible }.map { it.id }
                val nonEmptyRows = orderedRows.filter { state.hasDataForRow(it) }
                if (orderedRows.isEmpty()) {
                    EmptyLayoutPlaceholder(onOpenEditor = onOpenLayoutEditor)
                } else {
                    nonEmptyRows.forEach { rowId ->
                        when (rowId) {
                            RowId.CONTINUE_WATCHING -> {
                                SectionHeader(title = strings.rowTitle(rowId), onViewMore = onViewContinueWatchingMore)
                                ContinueWatchingRow(
                                    items = state.continueWatching,
                                    onWatchClick = onWatchClick,
                                    onRemove = onRemoveContinueItem,
                                )
                                Spacer(Modifier.height(20.dp))
                            }

                            RowId.LATEST_EPISODES -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.latestAired,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                showLatestLangBadge = true,
                                onViewMoreClick = onViewLatestEpisodesMore,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )

                            RowId.TRENDING_WEEK -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.trendingWeek,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                showViewMore = false,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )

                            RowId.NEW_SEASONS -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.newSeasons,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                showViewMore = false,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )

                            RowId.NEW_ON_APP -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.newOnSite,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                onViewMoreClick = onViewNewOnAppMore,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )

                            RowId.RECOMMENDED -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.recommended,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                showViewMore = false,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )

                            RowId.UPCOMING -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.upcoming,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                showViewMore = false,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )

                            RowId.HIDDEN_GEMS -> AnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.hiddenGems,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
                                showViewMore = false,
                                compact = compactCards,
                                showScore = showScoreBadges,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (isDesktopPlatform) 56.dp else 156.dp))
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 1024.dp
        if (isDesktop) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppColors.background),
            ) {
                innerContent()
            }
        } else {
            val pullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = onRefresh,
                state = pullState,
                modifier = Modifier.fillMaxSize(),
                indicator = {
                    androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                        state = pullState,
                        isRefreshing = state.isLoading,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp)
                    )
                }
            ) {
                innerContent()
            }
        }
    }
}

private fun HomeUiState.hasDataForRow(id: RowId): Boolean = when (id) {
    RowId.CONTINUE_WATCHING -> continueWatching.isNotEmpty()
    RowId.LATEST_EPISODES -> latestAired.isNotEmpty()
    RowId.TRENDING_WEEK -> trendingWeek.isNotEmpty()
    RowId.NEW_SEASONS -> newSeasons.isNotEmpty()
    RowId.NEW_ON_APP -> newOnSite.isNotEmpty()
    RowId.RECOMMENDED -> recommended.isNotEmpty()
    RowId.UPCOMING -> upcoming.isNotEmpty()
    RowId.HIDDEN_GEMS -> hiddenGems.isNotEmpty()
}

private fun AppStrings.rowTitle(id: RowId): String = when (id) {
    RowId.CONTINUE_WATCHING -> continueWatchingTitle
    RowId.LATEST_EPISODES -> latestEpisodesTitle
    RowId.TRENDING_WEEK -> trendingWeekTitle
    RowId.NEW_SEASONS -> newSeasonsTitle
    RowId.NEW_ON_APP -> newOnAppTitle
    RowId.RECOMMENDED -> recommendedTitle
    RowId.UPCOMING -> upcomingTitle
    RowId.HIDDEN_GEMS -> hiddenGemsTitle
} ?: id.storageId

@Composable
private fun EmptyLayoutPlaceholder(onOpenEditor: () -> Unit) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(strings.homeLayoutEmptyMessage, color = AppColors.textMuted, textAlign = TextAlign.Center)
        Button(onClick = onOpenEditor, colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent)) {
            Text(strings.openLayoutEditor)
        }
    }
}


// ── Hero Carousel ──────────────────────────────────────────────────────────

@Composable
private fun HeroCarousel(
    items: List<AnimeItem>,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
    expandedCarousel: Boolean = false,
) {
    var currentIndex by remember { mutableStateOf(0) }
    val item = items[currentIndex]
    val preferredWatchLang = rememberPreferredWatchLang()

    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { windowSize.height.toDp() }
    // Slightly shorter hero — more content above the fold (Apple TV / macOS feel)
    val carouselHeight = screenHeightDp * 0.54f

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val isDesktop = maxWidth >= 1024.dp
        val isLargeDevice = maxWidth >= 1300.dp

        val posterWidth = if (isLargeDevice) 200.dp else 148.dp
        val bannerWidth = if (isLargeDevice) 320.dp else 220.dp
        val titleSize = if (isLargeDevice) 36.sp else 28.sp
        val titleLineHeight = if (isLargeDevice) 42.sp else 34.sp
        val paddingAmount = if (isLargeDevice) 48.dp else 32.dp
        val rowSpacing = if (isLargeDevice) 32.dp else 20.dp
        val descLines = if (isLargeDevice) 3 else 2

        if (!isDesktop) {
            if (expandedCarousel) {
                HeroCarouselExpanded(
                    items = items,
                    currentIndex = currentIndex,
                    onIndexChange = { currentIndex = it },
                    onWatchClick = onWatchClick,
                    onAnimeClick = onAnimeClick,
                    onWatchlistClick = onWatchlistClick,
                )
            } else {
                FanCarousel(
                    items = items,
                    currentIndex = currentIndex,
                    onIndexChange = { currentIndex = it },
                    onWatchClick = onWatchClick,
                    onAnimeClick = onAnimeClick,
                    onWatchlistClick = onWatchlistClick,
                )
            }
        } else {
            // ── Desktop: macOS / Apple TV style hero ─────────────────────
            val bgColor = AppColors.background
            val isLightTheme = !AppColors.isDark
            // On light theme, text over art needs a dark readability scrim so labels stay white.
            val heroText = if (isLightTheme) Color.White else Color.White
            val heroMuted = Color.White.copy(alpha = if (isLightTheme) 0.72f else 0.55f)
            val heroDim = Color.White.copy(alpha = if (isLightTheme) 0.65f else 0.58f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(carouselHeight)
                    .background(bgColor)
            ) {
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(320)) + slideInHorizontally(
                            animationSpec = tween(320),
                            initialOffsetX = { 80 })) togetherWith
                                fadeOut(animationSpec = tween(240))
                    },
                    modifier = Modifier.fillMaxSize()
                ) { targetIndex ->
                    val animItem = items[targetIndex]
                    val imageUrl = animItem.bannerUrl ?: animItem.imageUrl
                    Box(Modifier.fillMaxSize()) {

                        AsyncImage(
                            model = imageUrl,
                            contentDescription = animItem.resolveDisplayTitle(),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Theme-aware scrims: light mode uses a dark left/bottom wash so
                        // white type stays readable, then fades into light background.
                        Box(
                            Modifier.fillMaxSize().drawWithCache {
                                val verticalGradient = if (isLightTheme) {
                                    Brush.verticalGradient(
                                        0.2f to Color.Transparent,
                                        0.55f to Color.Black.copy(alpha = 0.35f),
                                        0.78f to Color.Black.copy(alpha = 0.55f),
                                        0.92f to bgColor.copy(alpha = 0.88f),
                                        1.0f to bgColor,
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        0.15f to Color.Transparent,
                                        0.55f to bgColor.copy(alpha = 0.35f),
                                        0.82f to bgColor.copy(alpha = 0.88f),
                                        1.0f to bgColor,
                                    )
                                }
                                val horizontalGradient = if (isLightTheme) {
                                    Brush.horizontalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.72f),
                                        0.4f to Color.Black.copy(alpha = 0.35f),
                                        0.75f to Color.Transparent,
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        0.0f to bgColor.copy(alpha = 0.72f),
                                        0.45f to bgColor.copy(alpha = 0.28f),
                                        1.0f to Color.Transparent,
                                    )
                                }
                                // Center spotlight radial vignette
                                val radialSpotlight = Brush.radialGradient(
                                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.38f),
                                    radius = size.width * 0.72f,
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.52f to Color.Transparent,
                                        0.82f to Color.Black.copy(alpha = 0.22f),
                                        1.0f to Color.Black.copy(alpha = 0.48f),
                                    ),
                                )
                                onDrawBehind {
                                    drawRect(brush = horizontalGradient, size = size)
                                    drawRect(brush = verticalGradient, size = size)
                                    drawRect(brush = radialSpotlight, size = size)
                                }
                            }
                        )

                        Row(
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(
                                    start = paddingAmount,
                                    bottom = paddingAmount + 28.dp,
                                    end = paddingAmount,
                                ),
                            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Poster — continuous corner radius
                            AsyncImage(
                                model = if (animItem.imageUrl.startsWith("http")) animItem.imageUrl else "https://api.reanime.to/img/poster/${animItem.imageUrl}",
                                contentDescription = animItem.resolveDisplayTitle(),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(posterWidth)
                                    .aspectRatio(0.7f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                            )

                            Column(Modifier.weight(1f).padding(bottom = 4.dp)) {
                                Text(
                                    text = animItem.resolveDisplayTitle(),
                                    color = heroText,
                                    fontSize = titleSize,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.4).sp,
                                    lineHeight = titleLineHeight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.height(10.dp))

                                // Genre pills row (desktop)
                                val desktopGenres = animItem.genres.take(4)
                                if (desktopGenres.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    ) {
                                        desktopGenres.forEach { genre ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(Color.White.copy(alpha = 0.13f))
                                                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    genre,
                                                    color = Color.White.copy(alpha = 0.88f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        if (animItem.malScore != null && animItem.malScore > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(Color(0xFFFACC15).copy(alpha = 0.20f))
                                                    .border(0.5.dp, Color(0xFFFACC15).copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFACC15),
                                                        modifier = Modifier.size(11.dp),
                                                    )
                                                    Text(
                                                        "${animItem.malScore}",
                                                        color = Color(0xFFFACC15),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                Text(
                                    text = stripHtmlTags(animItem.description).replace("\n", " ")
                                        .replace("  ", " ").trim(),
                                    color = heroDim,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    maxLines = descLines,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.height(20.dp))

                                // Frosted material actions
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onWatchClick(animItem, preferredWatchLang, 1) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Watch", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Button(
                                        onClick = { onAnimeClick(animItem) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White.copy(alpha = 0.14f),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Info,
                                            contentDescription = "Info",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Info", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                            .clickable { onWatchlistClick(animItem) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Watchlist",
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Episode preview card
                            Box(
                                modifier = Modifier
                                    .width(bannerWidth)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                    .clickable { onWatchClick(animItem, preferredWatchLang, 1) }
                            ) {
                                AsyncImage(
                                    model = animItem.bannerUrl
                                        ?: (if (animItem.imageUrl.startsWith("http")) animItem.imageUrl else "https://api.reanime.to/img/poster/${animItem.imageUrl}"),
                                    contentDescription = "Episode",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.55f)
                                            ),
                                        )
                                    )
                                )

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.92f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color.Black,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .offset(x = 1.dp)
                                    )
                                }
                                Text(
                                    "Episode 1" + if (animItem.epCount != null && animItem.epCount!! > 0) "  ·  ${animItem.epCount}" else "",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 14.dp, bottom = 12.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = paddingAmount, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CarouselNavBtn(Icons.AutoMirrored.Filled.ArrowBack) {
                        currentIndex = (currentIndex - 1 + items.size) % items.size
                    }
                    CarouselNavBtn(Icons.AutoMirrored.Filled.ArrowForward) {
                        currentIndex = (currentIndex + 1) % items.size
                    }
                }

                // Apple-style slim page indicator
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, _ ->
                        val isSelected = index == currentIndex
                        val width = animateDpAsState(if (isSelected) 16.dp else 5.dp, tween(220)).value
                        val color = animateColorAsState(
                            if (isSelected) Color.White else Color.White.copy(alpha = 0.28f),
                            tween(220),
                        ).value
                        Box(
                            Modifier
                                .height(4.dp)
                                .width(width)
                                .clip(RoundedCornerShape(2.dp))
                                .background(color)
                                .clickable { currentIndex = index }
                        )
                    }
                }
            }
        }
    }
}

// ── Small screens carousel ────────────────────────────────────────────────

private const val FAKE_PAGE_COUNT = 10_000  // large enough for "infinite" circular scroll

// Expanded full-bleed hero (toggled via Settings → Appearance)
@Composable
private fun HeroCarouselExpanded(
    items: List<AnimeItem>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
) {
    if (items.isEmpty()) return
    val preferredWatchLang = rememberPreferredWatchLang()

    // Fake-infinite pager: start in the middle so user can scroll both directions
    val startPage = (FAKE_PAGE_COUNT / 2) - ((FAKE_PAGE_COUNT / 2) % items.size) + currentIndex
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { FAKE_PAGE_COUNT }
    )

    // Map fake page index → real item index
    fun realIndex(fakePage: Int): Int = ((fakePage % items.size) + items.size) % items.size

    // Sync pager changes back to parent
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        val real = realIndex(pagerState.currentPage)
        if (real != currentIndex) {
            onIndexChange(real)
        }
    }

    // Auto-scroll every 4 seconds, pauses during user interaction
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            if (!pagerState.isScrollInProgress && items.isNotEmpty()) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { windowSize.height.toDp() }
    val heroHeight = screenHeightDp * 0.60f

    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(heroHeight)
        ) { fakePage ->
            val pageOffset = (
                    (pagerState.currentPage - fakePage) + pagerState.currentPageOffsetFraction
                    ).absoluteValue
            val contentAlpha = (1f - pageOffset * 1.8f).coerceIn(0f, 1f)
            val item = items[realIndex(fakePage)]
            val heroUrl = item.bannerUrl?.takeIf { it.isNotBlank() }
                ?: if (item.imageUrl.startsWith("http")) item.imageUrl
                else "https://api.reanime.to/img/poster/${item.imageUrl}"

            Box(
                Modifier
                    .fillMaxSize()
                    .clickable { if (pageOffset < 0.5f) onAnimeClick(item) }
            ) {
                AsyncImage(
                    model = heroUrl,
                    contentDescription = item.resolveDisplayTitle(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Gradient overlay: transparent top → dark bottom
                Box(
                    Modifier.fillMaxSize().drawWithCache {
                        val gradient = Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.08f),
                            0.28f to Color.Transparent,
                            0.58f to Color.Black.copy(alpha = 0.42f),
                            0.82f to Color.Black.copy(alpha = 0.80f),
                            1.0f to AppColors.background
                        )
                        onDrawBehind { drawRect(gradient) }
                    }
                )

                // Episode count badge — top start
                val subCount = item.subbed.let { if (it > 0) it else item.epCount ?: 0 }
                if (subCount > 0) {
                    Row(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 16.dp, start = 16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Layers,
                            null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text("EP $subCount", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Bottom info overlay — fades in/out with page
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 18.dp)
                        .graphicsLayer { alpha = contentAlpha }
                ) {
                    // Type + score chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!item.type.isNullOrBlank()) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    item.type,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        val score = item.score
                        if (score != null && score > 0) {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFfbbf24).copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    null,
                                    tint = Color(0xFFfbbf24),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    formatFloat(score.toDouble(), 1),
                                    color = Color(0xFFfbbf24),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Title
                    Text(
                        text = item.resolveDisplayTitle(),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 28.sp
                    )

                    // Genres
                    val genresStr = item.genres.take(3).joinToString(" • ")
                    if (genresStr.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = genresStr,
                            color = Color.White.copy(alpha = 0.60f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Action buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onWatchClick(item, preferredWatchLang, 1) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Watch Now",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                letterSpacing = 0.3.sp
                            )
                        }

                        Box(
                            Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { onAnimeClick(item) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Info, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Text("Details", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { onWatchlistClick(item) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.BookmarkBorder,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Page indicator — pill dots
        Spacer(Modifier.height(14.dp))
        val activeReal = realIndex(pagerState.currentPage)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in items.indices) {
                val isActive = activeReal == i
                val dotWidth by animateDpAsState(if (isActive) 20.dp else 5.dp, tween(250))
                val dotColor by animateColorAsState(
                    if (isActive) Color.White else Color.White.copy(alpha = 0.28f),
                    tween(250)
                )
                Box(
                    Modifier
                        .width(dotWidth)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(dotColor)
                )
                if (i < items.size - 1) Spacer(Modifier.width(4.dp))
            }
        }
    }
}


// ── Mobile hero carousel (immersive card, Netflix / Apple TV–style) ────────

@Composable
private fun FanCarousel(
    items: List<AnimeItem>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
) {
    if (items.isEmpty()) return
    val preferredWatchLang = rememberPreferredWatchLang()
    val bg = AppColors.background

    val startPage = (FAKE_PAGE_COUNT / 2) - ((FAKE_PAGE_COUNT / 2) % items.size) + currentIndex
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { FAKE_PAGE_COUNT },
    )

    fun realIndex(fakePage: Int): Int = ((fakePage % items.size) + items.size) % items.size

    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        val real = realIndex(pagerState.currentPage)
        if (real != currentIndex) onIndexChange(real)
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(4500)
            if (!pagerState.isScrollInProgress && items.isNotEmpty()) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenWidthDp = with(density) { windowSize.width.toDp() }
    val screenHeightDp = with(density) { windowSize.height.toDp() }
    // Tall enough to feel cinematic, short enough to leave room for rows + bottom nav
    val heroHeight = (screenHeightDp * 0.52f).coerceIn(380.dp, 520.dp)

    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .background(bg),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { fakePage ->
                val item = items[realIndex(fakePage)]
                val pageOffset = (
                    (pagerState.currentPage - fakePage) + pagerState.currentPageOffsetFraction
                    ).absoluteValue
                val banner = item.bannerUrl?.takeIf { it.isNotBlank() }
                    ?: (if (item.imageUrl.startsWith("http")) item.imageUrl
                    else "https://api.reanime.to/img/poster/${item.imageUrl}")
                val poster = if (item.imageUrl.startsWith("http")) item.imageUrl
                else "https://api.reanime.to/img/poster/${item.imageUrl}"

                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Subtle parallax / dim for off-center pages
                            alpha = 1f - (pageOffset.coerceIn(0f, 1f) * 0.25f)
                        }
                        .clickable {
                            if (fakePage == pagerState.currentPage) onAnimeClick(item)
                        },
                ) {
                    AsyncImage(
                        model = banner,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // ── Center spotlight radial glow (focus the mid-image) ──────
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val radial = Brush.radialGradient(
                                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.38f),
                                    radius = size.width * 0.7f,
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.55f to Color.Transparent,
                                        0.85f to Color.Black.copy(alpha = 0.28f),
                                        1.0f to Color.Black.copy(alpha = 0.55f),
                                    ),
                                )
                                onDrawBehind { drawRect(brush = radial, size = size) }
                            },
                    )

                    // Readability scrims (vertical + horizontal)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.30f),
                                    0.22f to Color.Transparent,
                                    0.50f to Color.Black.copy(alpha = 0.18f),
                                    0.72f to Color.Black.copy(alpha = 0.68f),
                                    1.0f to bg,
                                ),
                            ),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.40f),
                                    0.50f to Color.Transparent,
                                ),
                            ),
                    )

                    // ── Score badge (top-right) ──────────────────────────────
                    if ((item.malScore ?: 0) > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 14.dp, end = 14.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    "${item.malScore}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Bottom content stack
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // ── Poster card (enhanced) ────────────────────────
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .aspectRatio(0.68f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                    .drawWithCache {
                                        // subtle drop shadow ring
                                        onDrawBehind {}
                                    },
                            ) {
                                AsyncImage(
                                    model = poster,
                                    contentDescription = item.resolveDisplayTitle(),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                // Bottom mini-scrim on poster for depth
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.35f)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.40f))
                                            )
                                        ),
                                )
                            }

                            Column(Modifier.weight(1f).padding(bottom = 2.dp)) {
                                Text(
                                    text = item.resolveDisplayTitle(),
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    lineHeight = 26.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(6.dp))

                                // ── Genre pills row ──────────────────────────
                                val genres = item.genres.take(3)
                                if (genres.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(bottom = 5.dp),
                                    ) {
                                        genres.forEach { genre ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.White.copy(alpha = 0.15f))
                                                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    genre,
                                                    color = Color.White.copy(alpha = 0.90f),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                val type = item.type ?: "TV"
                                val meta = buildString {
                                    append(type)
                                    if (item.malScore != null && item.malScore > 0) {
                                        append("  ·  ★ ").append(item.malScore)
                                    }
                                }
                                Text(
                                    meta,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { onWatchClick(item, preferredWatchLang, 1) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Watch",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .clickable { onAnimeClick(item) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = "Info",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .clickable { onWatchlistClick(item) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Watchlist",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Page indicator pills
                        val activeReal = realIndex(pagerState.currentPage)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (i in items.indices) {
                                val isActive = activeReal == i
                                val dotWidth by animateDpAsState(
                                    if (isActive) 18.dp else 5.dp,
                                    tween(220),
                                    label = "hero_dot_w",
                                )
                                val dotColor by animateColorAsState(
                                    if (isActive) Color.White else Color.White.copy(alpha = 0.28f),
                                    tween(220),
                                    label = "hero_dot_c",
                                )
                                Box(
                                    Modifier
                                        .width(dotWidth)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(dotColor),
                                )
                                if (i < items.size - 1) Spacer(Modifier.width(4.dp))
                            }
                        }
                    }
                }
            }
        }
        // Soft handoff into feed
        Spacer(Modifier.height(4.dp))
    }
}

// ── Continue Watching Row ──────────────────────────────────────────────────

@Composable
private fun ContinueWatchingRow(
    items: List<ContinueWatchingItem>,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onRemove: (ContinueWatchingItem) -> Unit,
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val preferredWatchLang = rememberPreferredWatchLang()
    val mobile = !isDesktopPlatform
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = if (mobile) 16.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(if (mobile) 12.dp else 14.dp),
        modifier = Modifier.draggable(
            orientation = Orientation.Horizontal,
            state = rememberDraggableState { delta ->
                coroutineScope.launch {
                    listState.scrollBy(-delta)
                }
            },
        ),
    ) {
        itemsIndexed(items) { _, item ->
            val inter = remember { MutableInteractionSource() }
            val hovered by inter.collectIsHoveredAsState()
            val animeId = item.effectiveAnimeId.ifBlank { item.animeId }
            val lang = item.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                ?: preferredWatchLang
            val server = item.server
            val episode = item.displayEpisode.coerceAtLeast(1)
            val cardScale by animateFloatAsState(
                if (hovered) 1.02f else 1f,
                tween(160),
                label = "cw_scale",
            )
            val cardW = if (mobile) 168.dp else 200.dp
            val corner = if (mobile) 14.dp else 12.dp

            Column(
                Modifier
                    .width(cardW)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .hoverable(inter)
                    .clickable { onWatchClick(animeId, lang, episode, server, item.progress) },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(corner))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = if (hovered) 0.16f else 0.08f),
                            RoundedCornerShape(corner),
                        ),
                ) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.resolveDisplayTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    val progress =
                        if (item.duration > 0) (item.progress / item.duration).toFloat().coerceIn(0f, 1f) else 0f
                    // Track
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress)
                                .fillMaxSize()
                                .background(AppColors.accent)
                        )
                    }
                    if (hovered) {
                        Box(
                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)),
                        ) {
                            Box(
                                Modifier
                                    .align(Alignment.Center)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow, null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(22.dp).offset(x = 1.dp)
                                )
                            }
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .clickable { onRemove(item) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "EP $episode",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                        Text(
                            "${formatDuration(item.progress)}/${formatDuration(item.duration)}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(if (mobile) 7.dp else 8.dp))
                Text(
                    item.resolveDisplayTitle(),
                    color = AppColors.text.copy(alpha = 0.92f),
                    fontSize = if (mobile) 12.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

// ── Generic Anime Section ──────────────────────────────────────────────────

@Composable
private fun AnimeSection(
    title: String,
    items: List<AnimeItem>,
    onItemClick: (AnimeItem) -> Unit,
    showViewMore: Boolean = true,
    showLatestLangBadge: Boolean = false,
    onViewMoreClick: () -> Unit = {},
    compact: Boolean = false,
    showScore: Boolean = true,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val isXlScreen = maxWidth >= 1280.dp
        val cardWidth = if (compact) (if (isXlScreen) 112.dp else 104.dp) else (if (isXlScreen) 168.dp else 148.dp)
        Column {
            SectionHeader(title = title, onViewMore = if (showViewMore) onViewMoreClick else null)
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            listState.scrollBy(-delta)
                        }
                    }
                )
            ) {
                itemsIndexed(items) { _, item ->
                    com.r3ap3redit.anisurgex.ui.AnimeCard(
                        item = item,
                        modifier = Modifier.width(cardWidth),
                        showLatestLangBadge = showLatestLangBadge,
                        showScore = showScore,
                        compact = compact,
                        onClick = { onItemClick(item) }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}


// ── Small helpers ──────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String, onViewMore: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = AppColors.text,
            fontSize = if (isDesktopPlatform) 17.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.25).sp,
        )
        if (onViewMore != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (isDesktopPlatform) Color.Transparent
                        else AppColors.surfaceVariant.copy(alpha = 0.55f),
                    )
                    .clickable { onViewMore() }
                    .padding(horizontal = if (isDesktopPlatform) 8.dp else 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    "See All",
                    color = AppColors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = AppColors.textMuted,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}


@Composable
private fun SpotlightTag(index: Int) {
    Row(
        Modifier
            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(30.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(Color(0xFFBF80FF), CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text("#${index + 1} Spotlight", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MetaTag(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        Modifier
            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MalScoreBadge(score: Double) {
    Box(
        Modifier
            .background(Color(0xFF00C853), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text("MAL $score", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CarouselNavBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    Box(
        Modifier
            .size(36.dp)
            .hoverable(inter)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = if (hovered) 0.45f else 0.32f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        Alignment.Center,
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.95f), modifier = Modifier.size(16.dp))
    }
}

// ── HTML Stripper ──────────────────────────────────────────────────────────

private fun stripHtmlTags(htmlContent: String): String {
    val br = htmlContent.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
    val p = br.replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
    val div = p.replace(Regex("</div>", RegexOption.IGNORE_CASE), "\n")
    return div.replace(Regex("<[^>]*>"), "").trim()
}


/** Profile / CDN paths: BFF media URLs or Project-R relative paths. */
private fun resolveProfileImageUrl(raw: String?): String? =
    com.r3ap3redit.anisurgex.ui.resolveProfileMediaUrl(raw)
        ?: raw?.takeIf { it.isNotBlank() && !it.startsWith("http", ignoreCase = true) }
            ?.let { "https://api.reanime.to${if (it.startsWith("/")) it else "/$it"}" }

/** Settings → Preferences default audio (true = Dub). Used for Watch Now, not continue-watching resume. */
@Composable
private fun rememberPreferredWatchLang(): String {
    val preferDub by AppComponent.settingsStore.defaultLangFlow.collectAsState(initial = false)
    return if (preferDub) "dub" else "sub"
}

// ── Minimalistic Home (homeDesign = "minimalistic", selected via Settings > Appearance) ─────────────────

@Composable
private fun MinimalisticHomeContent(
    state: HomeUiState,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onViewContinueWatchingMore: () -> Unit = {},
    onViewLatestEpisodesMore: () -> Unit = {},
    onViewNewOnAppMore: () -> Unit = {},
    onRemoveContinueItem: (ContinueWatchingItem) -> Unit = {},
    showScore: Boolean = true,
    onScrollOffsetChange: (Int) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val preferredWatchLang = rememberPreferredWatchLang()

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value }
            .distinctUntilChanged()
            .collect { onScrollOffsetChange(it) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Top hero - immersive modern
        if (state.latestAired.isNotEmpty() || state.trendingWeek.isNotEmpty()) {
            val heroItems = (state.latestAired + state.trendingWeek).distinctBy { it.activeSlug }.take(5)
            if (heroItems.isNotEmpty()) {
                MinimalisticHero(
                    items = heroItems,
                    onAnimeClick = { onAnimeClick(it.activeSlug) },
                    onWatchClick = { item ->
                        onWatchClick(item.activeSlug, preferredWatchLang, 1, null, null)
                    }
                )
            }
        } else {
            // Fallback header height
            Spacer(Modifier.height(280.dp))
        }

        // Greeting
        val rawName = state.userProfile?.username?.takeIf { it.isNotBlank() }
            ?: state.userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: state.userProfile?.name?.takeIf { it.isNotBlank() }
        if (rawName != null) {
            val first = rawName.split(" ", limit = 2).firstOrNull()?.takeIf { it.isNotBlank() } ?: rawName
            Text(
                "Welcome back, $first",
                color = AppColors.text.copy(alpha = 0.85f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        } else {
            Spacer(Modifier.height(12.dp))
        }

        // Continue Watching
        if (state.continueWatching.isNotEmpty()) {
            MinimalisticSectionHeader(title = strings.continueWatchingTitle ?: "Continue Watching", onMore = onViewContinueWatchingMore)
            MinimalisticContinueRow(
                items = state.continueWatching,
                onWatchClick = onWatchClick,
                onRemove = onRemoveContinueItem,
            )
            Spacer(Modifier.height(20.dp))
        }

        // Trending
        if (state.trendingWeek.isNotEmpty()) {
            MinimalisticSectionHeader(title = strings.trendingWeekTitle ?: "Trending this week")
            MinimalisticMediaRow(
                items = state.trendingWeek,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
            )
        }

        // Latest Episodes
        if (state.latestAired.isNotEmpty()) {
            MinimalisticSectionHeader(
                title = strings.latestEpisodesTitle ?: "Latest episodes",
                onMore = onViewLatestEpisodesMore,
            )
            MinimalisticMediaRow(
                items = state.latestAired,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
            )
        }

        // New on App
        if (state.newOnSite.isNotEmpty()) {
            MinimalisticSectionHeader(
                title = strings.newOnAppTitle ?: "New on Anisurge",
                onMore = onViewNewOnAppMore,
            )
            MinimalisticMediaRow(
                items = state.newOnSite,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
            )
        }

        // Recommended or New Seasons if present
        if (state.recommended.isNotEmpty()) {
            MinimalisticSectionHeader(title = strings.recommendedTitle ?: "Recommended for you")
            MinimalisticMediaRow(
                items = state.recommended,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
            )
        } else if (state.newSeasons.isNotEmpty()) {
            MinimalisticSectionHeader(title = strings.newSeasonsTitle ?: "New seasons")
            MinimalisticMediaRow(
                items = state.newSeasons,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
            )
        }

        Spacer(Modifier.height(if (isDesktopPlatform) 64.dp else 180.dp))
    }
}

@Composable
private fun MinimalisticHero(
    items: List<AnimeItem>,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchClick: (AnimeItem) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val current = items.getOrNull(pagerState.currentPage) ?: items.first()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            val img = item.bannerUrl ?: item.imageUrl

            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = if (img.startsWith("http")) img else "https://api.reanime.to/img/poster/$img",
                    contentDescription = item.resolveDisplayTitle(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Sleek modern overlays: strong bottom gradient + subtle side
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.45f to Color.Black.copy(alpha = 0.35f),
                                0.68f to Color.Black.copy(alpha = 0.75f),
                                1f to Color.Black.copy(alpha = 0.92f)
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color.Black.copy(alpha = 0.45f),
                                0.35f to Color.Transparent,
                                0.8f to Color.Transparent
                            )
                        )
                )

                // Content
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
                ) {
                    // Title
                    Text(
                        item.resolveDisplayTitle(),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 30.sp
                    )

                    Spacer(Modifier.height(6.dp))

                    // Meta row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (item.malScore != null && item.malScore > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Filled.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    String.format("%.1f", item.malScore),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        val meta = listOfNotNull(
                            item.year?.toString(),
                            item.status?.takeIf { it.isNotBlank() }
                        ).joinToString("  •  ")
                        if (meta.isNotBlank()) {
                            Text(
                                meta,
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // CTAs
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onWatchClick(item) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.accent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }

                        OutlinedButton(
                            onClick = { onAnimeClick(item) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Info, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Details", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Minimal elegant page indicator
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(items.size) { i ->
                    val active = i == pagerState.currentPage
                    Box(
                        Modifier
                            .size(if (active) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (active) AppColors.accent else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalisticSectionHeader(title: String, onMore: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = AppColors.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        )
        if (onMore != null) {
            Text(
                "See All",
                color = AppColors.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { onMore() }.padding(4.dp)
            )
        }
    }
}

@Composable
private fun MinimalisticContinueRow(
    items: List<ContinueWatchingItem>,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onRemove: (ContinueWatchingItem) -> Unit,
) {
    val preferredWatchLang = rememberPreferredWatchLang()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(items) { _, item ->
            val animeId = item.effectiveAnimeId.ifBlank { item.animeId }
            val lang = item.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                ?: preferredWatchLang
            val server = item.server
            val ep = item.displayEpisode.coerceAtLeast(1)
            val progress = if (item.duration > 0) (item.progress / item.duration).toFloat().coerceIn(0f, 1f) else 0f

            Column(
                modifier = Modifier
                    .width(210.dp)
                    .clickable { onWatchClick(animeId, lang, ep, server, item.progress) }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.resolveDisplayTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Sleek bottom progress
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress)
                                .fillMaxSize()
                                .background(AppColors.accent)
                        )
                    }

                    // Episode pill
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("EP $ep", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Remove
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clickable { onRemove(item) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    item.resolveDisplayTitle(),
                    color = AppColors.text,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun MinimalisticMediaRow(
    items: List<AnimeItem>,
    onItemClick: (AnimeItem) -> Unit,
    showScore: Boolean = true,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(items) { _, item ->
            val cardW = 130.dp
            Column(
                Modifier
                    .width(cardW)
                    .clickable { onItemClick(item) }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .clip(RoundedCornerShape(11.dp))
                ) {
                    val poster = if (item.imageUrl.startsWith("http")) item.imageUrl else "https://api.reanime.to/img/poster/${item.imageUrl}"
                    AsyncImage(
                        model = poster,
                        contentDescription = item.resolveDisplayTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle top gradient for badge area
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.45f),
                                    1f to Color.Transparent
                                )
                            )
                    )

                    if (showScore && item.malScore != null && item.malScore > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                String.format("%.1f", item.malScore),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Status indicator
                    if (!item.status.isNullOrBlank()) {
                        val isOn = item.status.contains("Ongoing", ignoreCase = true) || item.status.contains("Airing", ignoreCase = true)
                        if (isOn) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .background(AppColors.accent, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("ONGOING", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(7.dp))
                Text(
                    item.resolveDisplayTitle(),
                    color = AppColors.text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }
        }
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun SmallBadge(text: String, color: Color = Color.White) {
    Box(
        Modifier
            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ── Sidebar (desktop Windows / Linux rail) ────────────────────────────────

// ─── macOS-style horizontal floating dock (desktop) ─────────────────────────

@Composable
private fun AnisugBottomDock(
    avatarUrl: String?,
    avatarFrameUrl: String? = null,
    avatarOuterFrameUrl: String? = null,
    selectedTab: AnisugTab,
    isLiveChatSelected: Boolean = false,
    isLoggingOut: Boolean,
    onTabSelect: (AnisugTab, SettingsTab?) -> Unit,
    onLiveChatClick: () -> Unit,
    onAnnouncementsClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onW2gClick: () -> Unit = {},
    chatUnreadCount: Int = 0,
    announcementUnreadCount: Int = 0,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun tabSelected(tab: AnisugTab) = !isLiveChatSelected && selectedTab == tab

    val downloadTasks by DownloadManager.tasks.collectAsState()
    val finishedDownloadCount = remember(downloadTasks) {
        DownloadManager.countFinishedDownloads(downloadTasks)
    }

    data class DockEntry(
        val selected: Boolean,
        val icon: androidx.compose.ui.graphics.vector.ImageVector,
        val label: String,
        val badgeCount: Int = 0,
        val badgeColor: Color = AppColors.accent,
        val onClick: () -> Unit,
    )

    val entries = listOf(
        DockEntry(tabSelected(AnisugTab.Home), Icons.Outlined.Home, "Home") {
            onTabSelect(AnisugTab.Home, null)
        },
        DockEntry(tabSelected(AnisugTab.Search), Icons.Default.Search, "Search") {
            onTabSelect(AnisugTab.Search, null)
        },
        DockEntry(tabSelected(AnisugTab.Bookmarks), Icons.Outlined.Bookmarks, "Watchlist") {
            onTabSelect(AnisugTab.Bookmarks, null)
        },
        DockEntry(tabSelected(AnisugTab.Calendar), Icons.Outlined.CalendarToday, "Schedule") {
            onTabSelect(AnisugTab.Calendar, null)
        },
        DockEntry(
            tabSelected(AnisugTab.Downloads),
            Icons.Outlined.Download,
            "Downloads",
            badgeCount = finishedDownloadCount,
        ) { onTabSelect(AnisugTab.Downloads, null) },
        DockEntry(
            isLiveChatSelected,
            Icons.Default.ChatBubbleOutline,
            "Chat",
            badgeCount = chatUnreadCount,
            badgeColor = Color(0xFFE50914),
        ) { onLiveChatClick() },
        DockEntry(false, Icons.Default.Notifications, "News", badgeCount = announcementUnreadCount, badgeColor = Color(0xFFE50914)) {
            onAnnouncementsClick()
        },
        DockEntry(false, Icons.Default.AutoAwesome, "AI") { onAiChatClick() },
        DockEntry(false, Icons.Filled.Star, "Games") { onGamesClick() },
        DockEntry(tabSelected(AnisugTab.Settings), Icons.Outlined.Settings, "Settings") {
            onTabSelect(AnisugTab.Settings, null)
        },
    )

    // Floating horizontal dock bar
    Row(
        modifier = modifier
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (AppColors.isDark) Color(0xFF111115).copy(alpha = 0.88f)
                else AppColors.surface.copy(alpha = 0.92f),
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Profile avatar
        ProfileAvatar(
            url = avatarUrl,
            frameUrl = avatarFrameUrl,
            outerFrameUrl = avatarOuterFrameUrl,
            avatarSize = 26.dp,
            showBundledTestFrame = false,
            modifier = Modifier
                .padding(end = 6.dp)
                .clickable { onTabSelect(AnisugTab.Settings, SettingsTab.Profile) },
            contentDescription = "Profile",
        )

        // Separator
        Box(
            Modifier
                .width(1.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(AppColors.border),
        )

        Spacer(Modifier.width(4.dp))

        // Dock icons
        entries.forEach { entry ->
            DockIcon(
                icon = entry.icon,
                label = entry.label,
                isSelected = entry.selected,
                badgeCount = entry.badgeCount,
                badgeColor = entry.badgeColor,
                onClick = entry.onClick,
            )
        }

        Spacer(Modifier.width(4.dp))

        // Separator
        Box(
            Modifier
                .width(1.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(AppColors.border),
        )

        // Logout
        Spacer(Modifier.width(4.dp))
        LogoutButton(isLoggingOut = isLoggingOut, onLogout = onLogout)
    }
}

@Composable
private fun DockIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    badgeCount: Int = 0,
    badgeColor: Color = AppColors.accent,
    onClick: () -> Unit = {},
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val muted = AppColors.text.copy(alpha = if (AppColors.isDark) 0.40f else 0.45f)
    val active = AppColors.accent
    val hover = AppColors.text.copy(alpha = 0.9f)
    val animatedTint by animateColorAsState(
        targetValue = when {
            isSelected -> active
            hovered -> hover
            else -> muted
        },
        animationSpec = tween(durationMillis = 140),
        label = "dock_tint",
    )
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.18f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "dock_scale",
    )
    Box(
        Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                // Lift hovered icon up slightly (macOS dock bounce feel)
                translationY = if (hovered) -4f else 0f
            }
            .hoverable(inter)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isSelected) AppColors.accent.copy(alpha = 0.16f)
                else Color.Transparent,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = animatedTint,
            modifier = Modifier.size(19.dp),
        )
        // Badge
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (badgeCount > 9) "9+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AnisugSidebar(
    avatarUrl: String?,
    avatarFrameUrl: String? = null,
    avatarOuterFrameUrl: String? = null,
    selectedTab: AnisugTab,
    isLiveChatSelected: Boolean = false,
    isLoggingOut: Boolean,
    onTabSelect: (AnisugTab, SettingsTab?) -> Unit,
    onLiveChatClick: () -> Unit,
    onAnnouncementsClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onW2gClick: () -> Unit = {},
    chatUnreadCount: Int = 0,
    announcementUnreadCount: Int = 0,
    onLogout: () -> Unit,
) {
    val strings = LocalAppStrings.current
    // When Community Chat overlays the main pane, highlight chat — not the last AnisugTab.
    fun tabSelected(tab: AnisugTab) = !isLiveChatSelected && selectedTab == tab

    val downloadTasks by DownloadManager.tasks.collectAsState()
    val finishedDownloadCount = remember(downloadTasks) {
        DownloadManager.countFinishedDownloads(downloadTasks)
    }

    data class SidebarEntry(
        val selected: Boolean,
        val icon: androidx.compose.ui.graphics.vector.ImageVector,
        val label: String,
        val selectedTint: Color = Color.White,
        val badgeCount: Int = 0,
        val badgeColor: Color = AppColors.accent,
        val onClick: () -> Unit,
    )

    val primaryEntries = listOf(
        SidebarEntry(tabSelected(AnisugTab.Home), Icons.Outlined.Home, "Home") {
            onTabSelect(AnisugTab.Home, null)
        },
        SidebarEntry(tabSelected(AnisugTab.Search), Icons.Default.Search, "Search") {
            onTabSelect(AnisugTab.Search, null)
        },
        SidebarEntry(tabSelected(AnisugTab.Bookmarks), Icons.Outlined.Bookmarks, "Watchlist") {
            onTabSelect(AnisugTab.Bookmarks, null)
        },
        SidebarEntry(tabSelected(AnisugTab.Calendar), Icons.Outlined.CalendarToday, "Schedule") {
            onTabSelect(AnisugTab.Calendar, null)
        },
        SidebarEntry(
            tabSelected(AnisugTab.Downloads),
            Icons.Outlined.Download,
            "Downloads",
            badgeCount = finishedDownloadCount,
        ) { onTabSelect(AnisugTab.Downloads, null) },
    )
    val socialEntries = listOf(
        SidebarEntry(
            isLiveChatSelected,
            Icons.Default.ChatBubbleOutline,
            "Chat",
            badgeCount = chatUnreadCount,
            badgeColor = Color(0xFFE50914),
        ) { onLiveChatClick() },
        SidebarEntry(
            false,
            Icons.Default.Notifications,
            "News",
            badgeCount = announcementUnreadCount,
            badgeColor = Color(0xFFE50914),
        ) { onAnnouncementsClick() },
        SidebarEntry(false, Icons.Outlined.Group, "W2G") { onW2gClick() },
    )
    val moreEntries = listOf(
        SidebarEntry(false, Icons.Default.AutoAwesome, "Surge AI") { onAiChatClick() },
        SidebarEntry(false, Icons.Filled.Star, "Games") { onGamesClick() },
        SidebarEntry(tabSelected(AnisugTab.Settings), Icons.Outlined.Settings, "Settings") {
            onTabSelect(AnisugTab.Settings, null)
        },
    )
    val allEntries = primaryEntries + socialEntries + moreEntries
    val sidebarFocus = remember { List(allEntries.size) { FocusRequester() } }

    // Floating dock — no background, pill floats over content edge
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        DraggableWindowArea(
            modifier = Modifier
        ) {
            // Floating pill — transparent/frosted background
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Profile avatar
                ProfileAvatar(
                    url = avatarUrl,
                    frameUrl = avatarFrameUrl,
                    outerFrameUrl = avatarOuterFrameUrl,
                    avatarSize = 24.dp,
                    showBundledTestFrame = false,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .clickable { onTabSelect(AnisugTab.Settings, SettingsTab.Profile) },
                    contentDescription = strings.userAvatar,
                )

                // All nav icons
                var idx = 0
                fun entryFocus(): Modifier {
                    val i = idx++
                    return Modifier.navFocusChain(i, sidebarFocus, horizontal = true)
                }
                (primaryEntries + socialEntries + moreEntries).forEach { entry ->
                    SidebarIcon(
                        icon = entry.icon,
                        label = entry.label,
                        isSelected = entry.selected,
                        badgeCount = entry.badgeCount,
                        badgeColor = entry.badgeColor,
                        modifier = entryFocus(),
                        onClick = entry.onClick,
                    )
                }

                // Donate + Logout
                val uriHandler = LocalUriHandler.current
                DonateButton(onClick = { uriHandler.openUri("https://anisurge.lol/donate") })
                LogoutButton(isLoggingOut = isLoggingOut, onLogout = onLogout)
            }
        }
    }
}

@Composable
private fun SidebarIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    badgeCount: Int = 0,
    badgeColor: Color = AppColors.accent,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val muted = AppColors.text.copy(alpha = if (AppColors.isDark) 0.40f else 0.45f)
    val active = AppColors.accent
    val hover = AppColors.text.copy(alpha = 0.9f)
    val animatedTint by animateColorAsState(
        targetValue = when {
            isSelected -> Color.Black
            hovered -> Color.White
            else -> Color.White.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "sidebar_tint",
    )
    val animatedBg by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            hovered -> AppColors.text.copy(alpha = if (AppColors.isDark) 0.12f else 0.08f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "sidebar_bg",
    )
    // Scale up slightly on hover (dock magnification effect)
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.12f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "sidebar_scale",
    )
    Box(
        modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (hovered) -3f else 0f
            }
            .hoverable(inter)
            .clip(CircleShape)
            .background(animatedBg)
            .tvFocusableClick(shape = CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = animatedTint,
            modifier = Modifier.size(19.dp),
        )
        if (badgeCount > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-5).dp, y = 5.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
            )
        }
    }
}

@Composable
private fun LogoutButton(isLoggingOut: Boolean, onLogout: () -> Unit) {
    val strings = LocalAppStrings.current
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val bgColor by animateColorAsState(
        if (hovered && !isLoggingOut) Color(0xFFE50914).copy(alpha = 0.14f) else Color.Transparent,
        tween(160),
        label = "logout_bg",
    )
    val iconAlpha by animateFloatAsState(if (isLoggingOut) 0f else 1f, tween(160), label = "logout_icon")
    val spinnerAlpha by animateFloatAsState(if (isLoggingOut) 1f else 0f, tween(160), label = "logout_spin")

    Box(
        Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .hoverable(inter)
            .clickable(enabled = !isLoggingOut, onClick = onLogout),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ExitToApp,
            contentDescription = strings.logout,
            tint = Color(0xFFE50914).copy(alpha = iconAlpha),
            modifier = Modifier.size(18.dp),
        )
        if (spinnerAlpha > 0f) {
            CircularProgressIndicator(
                color = AppColors.text.copy(alpha = spinnerAlpha),
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun DonateButton(onClick: () -> Unit) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val bgColor by animateColorAsState(
        if (hovered) Color(0xFFE91E63).copy(alpha = 0.14f) else Color.Transparent,
        tween(160),
        label = "donate_bg",
    )

    Box(
        Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .hoverable(inter)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Default.Favorite,
            contentDescription = "Donate",
            tint = Color(0xFFE91E63),
            modifier = Modifier.size(18.dp),
        )
    }
}


@Composable
private fun DownloadCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
    badgeColor: Color = Color(0xFFBF80FF),
) {
    if (count <= 0) return
    val label = if (count > 9) "9+" else count.toString()
    val wide = count > 9
    Box(
        modifier = modifier
            .height(14.dp)
            .defaultMinSize(minWidth = if (wide) 16.dp else 14.dp)
            .clip(CircleShape)
            .background(badgeColor)
            .border(1.5.dp, Color(0xFF0D0D12), CircleShape)
            .padding(horizontal = if (wide) 4.dp else 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 9.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    isActive: Boolean = false,
    badgeCount: Int = 0,
    badgeColor: Color = Color(0xFFA855F7),
    modifier: Modifier = Modifier,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    
    val bgAlpha by animateFloatAsState(
        targetValue = when {
            isActive -> 0.24f
            hovered -> 0.16f
            else -> 0.10f
        },
        animationSpec = tween(180),
        label = "header_btn_bg"
    )
    val borderTopAlpha by animateFloatAsState(
        targetValue = if (isActive || hovered) 0.45f else 0.22f,
        animationSpec = tween(180),
        label = "header_btn_border_top"
    )
    val borderBottomAlpha by animateFloatAsState(
        targetValue = if (isActive || hovered) 0.15f else 0.06f,
        animationSpec = tween(180),
        label = "header_btn_border_bottom"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isActive) AppColors.accent else Color.White,
        animationSpec = tween(180),
        label = "header_btn_icon"
    )

    Box(
        modifier = modifier.size(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = bgAlpha))
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = borderTopAlpha),
                                Color.White.copy(alpha = borderBottomAlpha)
                            )
                        )
                    ),
                    shape = CircleShape
                )
                .hoverable(inter)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        DownloadCountBadge(
            count = badgeCount,
            badgeColor = badgeColor,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 3.dp, y = (-2).dp)
        )
    }
}

@Composable
private fun MobileTopBar(
    avatarUrl: String?,
    avatarFrameUrl: String? = null,
    avatarOuterFrameUrl: String? = null,
    onDownloadClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLiveChatClick: () -> Unit,
    onAnnouncementsClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onW2gClick: () -> Unit = {},
    chatUnreadCount: Int = 0,
    announcementUnreadCount: Int = 0,
    useQuickActionMenu: Boolean = true,
    hazeState: HazeState,
    /** 0 = fully clear over hero (no black strip); 1 = black→transparent readability scrim. */
    scrimProgress: Float = 1f,
    modifier: Modifier = Modifier,
) {
    var quickMenuExpanded by remember { mutableStateOf(false) }
    val downloadTasks by DownloadManager.tasks.collectAsState()
    val finishedDownloadCount = remember(downloadTasks) {
        DownloadManager.countFinishedDownloads(downloadTasks)
    }
    val p = scrimProgress.coerceIn(0f, 1f)
    // Soft black → transparent wash (only after scroll on Home; always on other tabs).
    val scrimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.Black.copy(alpha = 0.82f * p),
            Color.Black.copy(alpha = 0.48f * p),
            Color.Black.copy(alpha = 0.14f * p),
            Color.Transparent,
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scrimBrush)
            .then(
                if (p > 0.08f) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            tints = listOf(HazeTint(Color.Black.copy(alpha = 0.30f * p))),
                            blurRadius = 40.dp,
                            noiseFactor = 0.02f,
                        )
                    )
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) { /* Consume clicks to prevent pass-through */ }
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Logo — left-aligned, slightly taller
            androidx.compose.foundation.Image(
                painter = painterResource(Res.drawable.logo_txt),
                contentDescription = "Mizuki",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.height(22.dp),
            )

            // Right side: icon cluster + avatar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Chat bubble — bare icon, no circle
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onLiveChatClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = "Community chat",
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (chatUnreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp, end = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30))
                                .border(1.5.dp, Color.Black.copy(alpha = 0.3f), CircleShape),
                        )
                    }
                }

                // Quick Actions trigger
                if (useQuickActionMenu) {
                    Box(modifier = Modifier.zIndex(2f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { quickMenuExpanded = !quickMenuExpanded },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (quickMenuExpanded) Icons.Default.Close else Icons.Default.Menu,
                                contentDescription = if (quickMenuExpanded) "Close" else "Quick menu",
                                tint = if (quickMenuExpanded) AppColors.accent else Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = quickMenuExpanded,
                            onDismissRequest = { quickMenuExpanded = false },
                            offset = DpOffset(x = (-170).dp, y = 10.dp),
                            modifier = Modifier
                                .width(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xF22C2C3E))
                                .border(
                                    BorderStroke(
                                        0.5.dp,
                                        Color.White.copy(alpha = 0.12f),
                                    ),
                                    RoundedCornerShape(14.dp),
                                )
                                .hazeEffect(
                                    state = hazeState,
                                    style = HazeStyle(
                                        tints = listOf(HazeTint(Color.White.copy(alpha = 0.06f))),
                                        blurRadius = 48.dp,
                                        noiseFactor = 0.02f,
                                    )
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(0.dp),
                            ) {
                                QuickMenuRow(
                                    text = "Surge AI",
                                    icon = Icons.Default.AutoAwesome,
                                    iconColor = Color(0xFFBF5AF2),
                                    showDivider = true,
                                    onClick = {
                                        quickMenuExpanded = false
                                        onAiChatClick()
                                    },
                                )
                                QuickMenuRow(
                                    text = "Surge2Gether",
                                    icon = Icons.Outlined.Group,
                                    iconColor = Color(0xFF0A84FF),
                                    showDivider = true,
                                    onClick = {
                                        quickMenuExpanded = false
                                        onW2gClick()
                                    },
                                )
                                QuickMenuRow(
                                    text = "Games",
                                    icon = Icons.Filled.Star,
                                    iconColor = Color(0xFFFF9F0A),
                                    showDivider = true,
                                    onClick = {
                                        quickMenuExpanded = false
                                        onGamesClick()
                                    },
                                )
                                QuickMenuRow(
                                    text = "Downloads",
                                    icon = Icons.Outlined.Download,
                                    iconColor = Color(0xFF30D158),
                                    badgeCount = finishedDownloadCount,
                                    badgeColor = Color(0xFFA855F7),
                                    showDivider = true,
                                    onClick = {
                                        quickMenuExpanded = false
                                        onDownloadClick()
                                    },
                                )
                                QuickMenuRow(
                                    text = "Announcements",
                                    icon = Icons.Default.Notifications,
                                    iconColor = Color(0xFFFF453A),
                                    badgeCount = announcementUnreadCount,
                                    badgeColor = Color(0xFFFF3B30),
                                    showDivider = false,
                                    onClick = {
                                        quickMenuExpanded = false
                                        onAnnouncementsClick()
                                    },
                                )
                            }
                        }
                    }
                } else {
                    // No quick menu: show bare chat icon + download
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDownloadClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Download,
                                contentDescription = "Downloads",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (finishedDownloadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFA855F7))
                                    .border(1.5.dp, Color.Black.copy(alpha = 0.3f), CircleShape),
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))

                // Profile avatar — clean circle, minimal border
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.30f),
                            CircleShape,
                        )
                        .clickable(onClick = onProfileClick),
                    contentAlignment = Alignment.Center,
                ) {
                    ProfileAvatar(
                        url = avatarUrl,
                        frameUrl = avatarFrameUrl,
                        outerFrameUrl = avatarOuterFrameUrl,
                        avatarSize = 32.dp,
                        showBundledTestFrame = false,
                        contentDescription = "Profile",
                    )
                }
            }
        }
    }
}

/** iOS UIMenu-style row: label left, icon right, hairline separator, 44dp height */
@Composable
private fun QuickMenuRow(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    showDivider: Boolean,
    badgeCount: Int = 0,
    badgeColor: Color = Color(0xFFA855F7),
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    if (hovered) Color.White.copy(alpha = 0.08f)
                    else Color.Transparent
                )
                .hoverable(inter)
                .clickable(interactionSource = inter, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (badgeCount > 0) {
                        DownloadCountBadge(
                            count = badgeCount,
                            badgeColor = badgeColor,
                        )
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .height(0.5.dp)
                    .background(Color.White.copy(alpha = 0.10f))
            )
        }
    }
}

// Keep old QuickMenuItem for compatibility
@Composable
private fun QuickMenuItem(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.08f))),
    badgeCount: Int = 0,
    badgeColor: Color = Color(0xFFA855F7),
    isGradientIcon: Boolean = false,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (hovered) 0.10f else 0f, tween(160), label = "quick_item_bg")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = bgAlpha))
            .hoverable(inter)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg)
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = text,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (badgeCount > 0) {
            DownloadCountBadge(
                count = badgeCount,
                badgeColor = badgeColor,
            )
        }
    }
}

@Composable
private fun AnisugBottomBar(
    selectedTab: AnisugTab,
    onTabSelect: (AnisugTab) -> Unit,
    hazeState: HazeState,
    liquidGlass: Boolean,
    modifier: Modifier = Modifier
) {
    if (liquidGlass && !isDesktopPlatform && !isAndroidTvPlatform) {
        LiquidGlassBottomBar(
            selectedTab = selectedTab,
            onTabSelect = onTabSelect,
            hazeState = hazeState,
            modifier = modifier
        )
        return
    }

    val barTabs = remember {
        listOf(
            AnisugTab.Home,
            AnisugTab.Calendar,
            AnisugTab.Search,
            AnisugTab.Bookmarks,
            AnisugTab.Settings,
        )
    }
    val selectedIndex = barTabs.indexOf(selectedTab).coerceAtLeast(0)
    val focusRequesters = remember { List(barTabs.size) { FocusRequester() } }
    val navShape = CircleShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) { /* Consume clicks to prevent pass-through */ }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .height(56.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = navShape,
                    ambientColor = Color.Black.copy(alpha = 0.50f),
                    spotColor = Color.Black.copy(alpha = 0.40f),
                    clip = false,
                )
                .clip(navShape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        tints = listOf(
                            HazeTint(Color(0xFF3A3A3C).copy(alpha = 0.45f)),
                            HazeTint(Color.White.copy(alpha = 0.12f)),
                        ),
                        blurRadius = 40.dp,
                        noiseFactor = 0.02f,
                    )
                )
                .background(Color(0xFF2C2C2E).copy(alpha = 0.55f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.10f),
                        )
                    ),
                    shape = navShape,
                )
                .focusGroup()
                .padding(horizontal = 5.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                barTabs.forEachIndexed { index, tab ->
                    BottomBarIcon(
                        tabIndex = index,
                        isSelected = index == selectedIndex,
                        liquidGlass = liquidGlass,
                        modifier = Modifier.navFocusChain(index, focusRequesters, horizontal = true),
                        onClick = { onTabSelect(tab) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NormalAnisugBottomBar(
    selectedTab: AnisugTab,
    onTabSelect: (AnisugTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.surface)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    tints = listOf(HazeTint(Color.Black.copy(alpha = 0.62f))),
                    blurRadius = 40.dp,
                    noiseFactor = 0.08f
                )
            )
            .pointerInput(Unit) { /* Consume clicks to prevent pass-through */ }
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Gradient top divider — fades in from edges
        Box(
            Modifier.fillMaxWidth().height(1.dp).background(
                Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.15f to Color.White.copy(alpha = 0.08f),
                    0.85f to Color.White.copy(alpha = 0.08f),
                    1f to Color.Transparent
                )
            )
        )
        val barTabs = remember {
            listOf(
                Triple(AnisugTab.Home, Icons.Outlined.Home, "Home"),
                Triple(AnisugTab.Calendar, Icons.Outlined.CalendarToday, "Schedule"),
                Triple(AnisugTab.Search, Icons.Default.Add, "Search"),
                Triple(AnisugTab.Bookmarks, Icons.Outlined.Bookmarks, "Watchlist"),
                Triple(AnisugTab.Settings, Icons.Outlined.Settings, "Settings"),
            )
        }
        val focusRequesters = remember { List(barTabs.size) { FocusRequester() } }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .height(60.dp)
                .focusGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            barTabs.forEachIndexed { index, (tab, icon, label) ->
                BottomNavItem(
                    icon = icon,
                    label = label,
                    isSelected = selectedTab == tab,
                    modifier = Modifier.navFocusChain(index, focusRequesters, horizontal = true),
                    onClick = { onTabSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) AppColors.accent else AppColors.textMuted,
        animationSpec = tween(220)
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.accent.copy(alpha = 0.13f) else Color.Transparent,
        animationSpec = tween(220)
    )

    Column(
        modifier = modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .tvFocusableClick(shape = RoundedCornerShape(14.dp), onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            textAlign = TextAlign.Center,
            letterSpacing = 0.sp
        )
    }
}

@Composable
private fun BottomBarIcon(
    tabIndex: Int,
    isSelected: Boolean,
    liquidGlass: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val animatedBg by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.18f),
        animationSpec = tween(durationMillis = 200),
        label = "dockBg"
    )

    val animatedTint by animateColorAsState(
        targetValue = if (isSelected) Color.Black else Color.White.copy(alpha = 0.92f),
        animationSpec = tween(durationMillis = 200),
        label = "dockTint"
    )

    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "dockScale"
    )

    Box(
        modifier = modifier
            .size(46.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(CircleShape)
            .background(animatedBg)
            .tvFocusableClick(shape = CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (tabIndex) {
            0 -> DockHomeIcon(tint = animatedTint, modifier = Modifier.size(24.dp))
            1 -> DockCalendarIcon(tint = animatedTint, modifier = Modifier.size(24.dp))
            2 -> DockSearchIcon(tint = animatedTint, modifier = Modifier.size(24.dp))
            3 -> DockBookmarkIcon(tint = animatedTint, modifier = Modifier.size(24.dp))
            else -> DockGearIcon(tint = animatedTint, modifier = Modifier.size(24.dp))
        }
    }
}

// ── Custom iOS Line Vector Icons ─────────────────────────────────────────────

@Composable
private fun DockHomeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.80f)
            cubicTo(w * 0.76f, h * 0.82f, w * 0.74f, h * 0.82f, w * 0.70f, h * 0.82f)
            lineTo(w * 0.30f, h * 0.82f)
            cubicTo(w * 0.26f, h * 0.82f, w * 0.24f, h * 0.82f, w * 0.24f, h * 0.80f)
            lineTo(w * 0.24f, h * 0.44f)
            lineTo(w * 0.18f, h * 0.44f)
            close()
        }
        drawPath(path, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val door = Path().apply {
            moveTo(w * 0.42f, h * 0.82f)
            lineTo(w * 0.42f, h * 0.58f)
            lineTo(w * 0.58f, h * 0.58f)
            lineTo(w * 0.58f, h * 0.82f)
        }
        drawPath(door, color = tint, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun DockCalendarIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rectPath = Path().apply {
            moveTo(w * 0.22f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.30f)
            cubicTo(w * 0.84f, h * 0.30f, w * 0.84f, h * 0.34f, w * 0.84f, h * 0.40f)
            lineTo(w * 0.84f, h * 0.76f)
            cubicTo(w * 0.84f, h * 0.82f, w * 0.78f, h * 0.82f, w * 0.72f, h * 0.82f)
            lineTo(w * 0.28f, h * 0.82f)
            cubicTo(w * 0.22f, h * 0.82f, w * 0.16f, h * 0.82f, w * 0.16f, h * 0.76f)
            lineTo(w * 0.16f, h * 0.40f)
            cubicTo(w * 0.16f, h * 0.34f, w * 0.22f, h * 0.30f, w * 0.22f, h * 0.30f)
            close()
        }
        drawPath(rectPath, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color = tint, start = Offset(w * 0.36f, h * 0.20f), end = Offset(w * 0.36f, h * 0.30f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.64f, h * 0.20f), end = Offset(w * 0.64f, h * 0.30f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.16f, h * 0.44f), end = Offset(w * 0.84f, h * 0.44f), strokeWidth = 1.2.dp.toPx())
    }
}

@Composable
private fun DockSearchIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = tint,
            radius = w * 0.24f,
            center = Offset(w * 0.44f, h * 0.44f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.60f, h * 0.60f),
            end = Offset(w * 0.78f, h * 0.78f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun DockBookmarkIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val backPath = Path().apply {
            moveTo(w * 0.36f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.20f)
            cubicTo(w * 0.78f, h * 0.20f, w * 0.78f, h * 0.24f, w * 0.78f, h * 0.74f)
        }
        drawPath(backPath, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val frontPath = Path().apply {
            moveTo(w * 0.24f, h * 0.30f)
            lineTo(w * 0.64f, h * 0.30f)
            cubicTo(w * 0.68f, h * 0.30f, w * 0.68f, h * 0.34f, w * 0.68f, h * 0.38f)
            lineTo(w * 0.68f, h * 0.84f)
            lineTo(w * 0.46f, h * 0.70f)
            lineTo(w * 0.24f, h * 0.84f)
            close()
        }
        drawPath(frontPath, color = tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun DockGearIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = tint,
            radius = w * 0.30f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawCircle(
            color = tint,
            radius = w * 0.12f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        for (i in 0 until 6) {
            val angle = (i * 60.0) * (Math.PI / 180.0)
            val dx = Math.cos(angle).toFloat()
            val dy = Math.sin(angle).toFloat()
            drawLine(
                color = tint,
                start = Offset(w * 0.5f + dx * w * 0.30f, h * 0.5f + dy * h * 0.30f),
                end = Offset(w * 0.5f + dx * w * 0.38f, h * 0.5f + dy * h * 0.38f),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}


// ── Utility ────────────────────────────────────────────────────────────────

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


// ── Offline State ─────────────────────────────────────────────────────────

// Removed HomeOfflineState, using shared OfflineState instead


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
            // Window chrome
            item(key = "dl-chrome") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = hPad, end = hPad, top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    WindowManagementButtons(onClose = onExit)
                }
            }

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
                            letterSpacing = (-0.4).sp,
                        )
                        if (finishedCount > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(DownloadsReadyGreen.copy(alpha = 0.12f))
                                    .border(
                                        1.dp,
                                        DownloadsReadyGreen.copy(alpha = 0.28f),
                                        RoundedCornerShape(999.dp),
                                    )
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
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
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            color = AppColors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                color = AppColors.textDim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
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
                accent = Color(0xFFFF6B6B),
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
    val bg by animateColorAsState(
        if (selected) accent.copy(alpha = 0.16f) else AppColors.surfaceVariant,
        tween(160),
        label = "pill-bg",
    )
    val border by animateColorAsState(
        if (selected) accent.copy(alpha = 0.35f) else AppColors.border,
        tween(160),
        label = "pill-bd",
    )
    val fg by animateColorAsState(
        if (selected) if (accent == AppColors.accent) AppColors.text else accent else AppColors.textMuted,
        tween(160),
        label = "pill-fg",
    )
    Text(
        text = label,
        color = fg,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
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
                .clip(RoundedCornerShape(24.dp))
                .background(AppColors.surfaceVariant)
                .border(1.dp, AppColors.border, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Outlined.Download,
                contentDescription = null,
                tint = AppColors.textMuted,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "Your offline library is empty",
            color = AppColors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Grab episodes from any anime page.\nThey appear here and play without a connection.",
            color = AppColors.textMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
    }
}

/**
 * Full-width featured ready episode — homepage hero density so a single offline
 * download doesn't leave a sparse void under the title.
 */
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
    val corner = if (mobile) 18.dp else 16.dp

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
                .border(1.dp, Color.White.copy(alpha = if (hovered) 0.16f else 0.08f), RoundedCornerShape(corner))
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
                Box(Modifier.fillMaxSize().background(AppColors.surfaceVariant))
            }
            // Cinematic scrims
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.15f),
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.88f),
                        ),
                    ),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 0.45f),
                            0.55f to Color.Transparent,
                        ),
                    ),
            )

            // Top chips
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "OFFLINE",
                    color = DownloadsReadyGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Text(
                    "EP ${task.episodeNumber}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Overflow actions
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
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
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { showConfirm = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Close, "Delete", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            // Bottom title + play
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        task.title,
                        color = Color.White,
                        fontSize = if (mobile) 17.sp else 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = if (mobile) 22.sp else 26.sp,
                    )
                    Spacer(Modifier.height(4.dp))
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
                        .size(if (mobile) 48.dp else 52.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = ::play),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp).offset(x = 1.dp),
                    )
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
    // Match Continue Watching card proportions
    val cardW = if (mobile) 176.dp else 210.dp
    val corner = if (mobile) 14.dp else 12.dp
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
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (hovered) 0.16f else 0.08f),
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
                Box(Modifier.fillMaxSize().background(AppColors.surfaceVariant))
            }
            // Gradient foot
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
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
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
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
                    .background(Color.Black.copy(alpha = 0.5f))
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
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClick = onFolder),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Folder, "Folder", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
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
            fontSize = if (mobile) 12.sp else 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp,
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
            fontSize = 11.sp,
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
            .clip(RoundedCornerShape(16.dp))
            .background(if (hovered) AppColors.surfaceVariant else AppColors.surface)
            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
            .hoverable(inter)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 72.dp, height = 96.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.surfaceVariant),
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
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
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
                    .height(4.dp)
                    .clip(CircleShape),
                color = if (task.isPaused) AppColors.textMuted else AppColors.accent,
                trackColor = AppColors.border,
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
                    color = AppColors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.surface)
            .border(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 74.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.surfaceVariant),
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
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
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
                color = Color(0xFFFF6B6B),
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DownloadIconBtn(
            icon = Icons.Default.Close,
            label = "Remove",
            tint = Color(0xFFFF6B6B),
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
            .clip(RoundedCornerShape(18.dp))
            .background(AppColors.surface)
            .border(1.dp, AppColors.border, RoundedCornerShape(18.dp)),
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
                    .background(AppColors.surfaceVariant),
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
                    fontWeight = FontWeight.SemiBold,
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

        Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.border))

        group.tasks.forEachIndexed { index, task ->
            DownloadSeriesEpisodeRow(
                task = task,
                onWatchOffline = onWatchOffline,
            )
            if (index < group.tasks.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 84.dp)
                        .height(1.dp)
                        .background(AppColors.border.copy(alpha = 0.5f)),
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
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.surfaceVariant),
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
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "EP ${task.episodeNumber}",
                    color = Color.White,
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
                fontWeight = FontWeight.Medium,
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
                    failed -> Color(0xFFFF6B6B)
                    else -> AppColors.textDim
                },
                fontSize = 12.sp,
            )
            if (active) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = AppColors.accent,
                    trackColor = AppColors.border,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    filled -> tint.copy(alpha = if (hovered) 0.24f else 0.14f)
                    hovered -> AppColors.text.copy(alpha = 0.08f)
                    else -> Color.Transparent
                },
            )
            .hoverable(inter)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(if (filled) 20.dp else 18.dp),
        )
    }
}

// ── NEO: The Best Modern Home Design ─────────────────
// Completely different from Classic/Expanded/Minimalistic
// Inspired by top modern streaming UIs (Netflix shelves + premium anime apps from ref like Dantotsu banners, Anymex carousels) + 2025 trends: immersive visuals, rich horizontal shelves, glass accents, high polish.
@Composable
private fun NeoHomeContent(
    state: HomeUiState,
    onAnimeClick: (String) -> Unit,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onViewContinueWatchingMore: () -> Unit = {},
    onViewLatestEpisodesMore: () -> Unit = {},
    onViewNewOnAppMore: () -> Unit = {},
    onRemoveContinueItem: (ContinueWatchingItem) -> Unit = {},
    showScore: Boolean = true,
    onScrollOffsetChange: (Int) -> Unit = {},
) {
    val preferredWatchLang = rememberPreferredWatchLang()
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow {
            // Approximate total scroll so scrim can appear after the user moves the feed.
            val index = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            if (index <= 0) offset else offset + index * 400
        }
            .distinctUntilChanged()
            .collect { onScrollOffsetChange(it) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
    ) {
        // Immersive Neo Hero - premium, different from others
        if (state.latestAired.isNotEmpty() || state.trendingWeek.isNotEmpty()) {
            val heroItem = (state.latestAired + state.trendingWeek).distinctBy { it.activeSlug }.firstOrNull()
            heroItem?.let { item ->
                item(key = "neo-hero") {
                    NeoHero(
                        item = item,
                        onWatch = { onWatchClick(item.activeSlug, preferredWatchLang, 1, null, 0.0) },
                        onInfo = { onAnimeClick(item.activeSlug) }
                    )
                }
            }
        }

        item(key = "neo-top-spacer") { Spacer(Modifier.height(24.dp)) }

        // Greeting (Dantotsu/re f style user welcome for premium personalized feel, different from minimalistic placement)
        val rawName = state.userProfile?.username?.takeIf { it.isNotBlank() }
            ?: state.userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: state.userProfile?.name?.takeIf { it.isNotBlank() }
        if (rawName != null) {
            val first = rawName.split(" ", limit = 2).firstOrNull()?.takeIf { it.isNotBlank() } ?: rawName
            item(key = "neo-greeting") {
                Text(
                    "Welcome back, $first",
                    color = AppColors.text.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }

        // Continue - use the app's polished ContinueWatchingRow (better UI with progress, hover, remove)
        if (state.continueWatching.isNotEmpty()) {
            item(key = "neo-continue-header") { NeoSectionHeader("Continue Watching", onMore = onViewContinueWatchingMore) }
            item(key = "neo-continue-row") {
                ContinueWatchingRow(
                    items = state.continueWatching,
                    onWatchClick = onWatchClick,
                    onRemove = onRemoveContinueItem,
                )
            }
            item(key = "neo-continue-spacer") { Spacer(Modifier.height(28.dp)) }
        }

        // Trending - use AnimeCard (the app's best designed card from ref-inspired UI) for premium feel
        if (state.trendingWeek.isNotEmpty()) {
            item(key = "neo-trending-header") { NeoSectionHeader("Trending This Week") }
            item(key = "neo-trending-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.trendingWeek.take(10)
                    ) { item ->
                        AnimeCard(
                            item = item,
                            modifier = Modifier.width(140.dp),
                            showScore = showScore,
                            onClick = { onAnimeClick(item.activeSlug) }
                        )
                    }
                }
            }
            item(key = "neo-trending-spacer") { Spacer(Modifier.height(28.dp)) }
        }

        // Latest - use AnimeCard for better consistent premium UI (different from minimalistic's custom rows)
        if (state.latestAired.isNotEmpty()) {
            item(key = "neo-latest-header") {
                NeoSectionHeader("Latest Releases", onMore = onViewLatestEpisodesMore)
            }
            item(key = "neo-latest-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = state.latestAired.take(8)
                    ) { item ->
                        AnimeCard(
                            item = item,
                            modifier = Modifier.width(155.dp),
                            showLatestLangBadge = true,
                            showScore = showScore,
                            onClick = { onAnimeClick(item.activeSlug) }
                        )
                    }
                }
            }
            item(key = "neo-latest-spacer") { Spacer(Modifier.height(28.dp)) }
        }

        // New on App - use AnimeCard
        if (state.newOnSite.isNotEmpty()) {
            item(key = "neo-new-header") {
                NeoSectionHeader("Fresh on App", onMore = onViewNewOnAppMore)
            }
            item(key = "neo-new-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = state.newOnSite.take(8)
                    ) { item ->
                        AnimeCard(
                            item = item,
                            modifier = Modifier.width(155.dp),
                            showScore = showScore,
                            onClick = { onAnimeClick(item.activeSlug) }
                        )
                    }
                }
            }
        }

        // Clearance so last shelf can scroll above the floating liquid dock
        item(key = "neo-bottom-spacer") { Spacer(Modifier.height(120.dp)) }
    }
}

@Composable
private fun NeoHero(
    item: AnimeItem,
    onWatch: () -> Unit,
    onInfo: () -> Unit
) {
    val img = item.bannerUrl?.takeIf { it.isNotBlank() } ?: item.imageUrl.takeIf { it.isNotBlank() } ?: ""
    val scale = 1f  // animation removed to prevent potential recomposition jank / ANR in some scenarios; can be restored with stable layer update later

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
    ) {
        val model = if (img.isBlank()) null else if (img.startsWith("http")) img else "https://api.reanime.to/img/poster/$img"
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = item.resolveDisplayTitle(),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            )
        } else {
            Box(Modifier.fillMaxSize().background(AppColors.surfaceVariant))
        }

        // Premium dark gradient + glass accent
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(0.25f),
                        0.4f to Color.Black.copy(0.55f),
                        0.75f to Color.Black.copy(0.88f),
                        1f to Color.Black.copy(0.95f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp)
        ) {
            Text(
                item.resolveDisplayTitle(),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                item.malScore?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color.White.copy(0.15f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.Star, null, tint = Color(0xFFFFD700), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(formatFloat(it.toDouble(), 1), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    listOfNotNull(item.year?.toString(), item.status).joinToString(" • "),
                    color = Color.White.copy(0.7f),
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onWatch,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onInfo,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("More Info")
                }
            }
        }
    }
}

@Composable
private fun NeoSectionHeader(title: String, onMore: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AppColors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (onMore != null) {
            Text("See all", color = AppColors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable(onClick = onMore))
        }
    }
}
// Cache invalidation comment to verify compilation status.
