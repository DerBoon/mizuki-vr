package com.r3ap3redit.anisurgex.screens.home

import com.r3ap3redit.anisurgex.ui.OfflineState
import com.r3ap3redit.anisurgex.theme.MizukiUi
import com.r3ap3redit.anisurgex.ui.SnowfallOverlay
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.data.models.UserProfile
import com.r3ap3redit.anisurgex.data.models.Announcement
import com.r3ap3redit.anisurgex.screens.announcements.AnnouncementsUiState
import androidx.compose.material.icons.outlined.Person
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import com.r3ap3redit.anisurgex.ui.rememberBrowseTabStateHolder
import com.r3ap3redit.anisurgex.ui.ApplyBrowseRouteRequest
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.screens.watch.LocalMizukiHazeState

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import com.r3ap3redit.anisurgex.navigation.NavigationHistory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Shadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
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

data class NotificationPreview(
    val category: String,
    val title: String,
    val body: String,
    val imageUrl: String? = null,
    val isRead: Boolean = false,
    val id: String? = null,
    val onClick: () -> Unit = {},
)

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
    notificationItems: List<NotificationPreview> = emptyList(),
    onOpenLayoutEditor: () -> Unit = {},
    startOnDownloads: Boolean = false,
    startTab: String? = null,
    startSettingsTab: SettingsTab? = null,
    onHomeBackActionChange: ((() -> Boolean)?) -> Unit = {},
    onHomeForwardActionChange: ((() -> Boolean)?) -> Unit = {},
    onHomeNavigation: () -> Unit = {},
    insightsEntryEnabled: Boolean = false,
    onOpenInsights: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val homeState by homeViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val liveChatState by liveChatViewModel.uiState.collectAsState()
    val tabStateHolder = rememberBrowseTabStateHolder("home")
    val chatUnreadCount = liveChatState.unreadCount

    // Chat WS for unread badge — delay so first home paint is not competing with chat.
    LaunchedEffect(homeState.userProfile?.effectiveId) {
        if (homeState.userProfile != null) {
            kotlinx.coroutines.delay(1_200)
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
    // Settings/Downloads are nested tabs, so saved state may restore them after a
    // process restart. Only bounce them away when no deep link actually asked for
    // them — otherwise "open my downloads" links (used to get at offline media)
    // landed on Home.
    val requestedTab = if (startOnDownloads) AnisugTab.Downloads else {
        AnisugTab.entries.firstOrNull { it.name.equals(startTab, ignoreCase = true) }
    }
    LaunchedEffect(Unit) {
        if (currentTab in setOf(AnisugTab.Settings, AnisugTab.Downloads) && currentTab != requestedTab) {
            currentTab = AnisugTab.Home
        }
    }
    val tabHistory = remember { NavigationHistory(AnisugTab.Home).apply { visit(currentTab) } }
    var tabHistoryVersion by remember { mutableIntStateOf(0) }
    fun selectTab(newTab: AnisugTab) {
        if (newTab in setOf(AnisugTab.Settings, AnisugTab.Downloads) && false) return
        if (currentTab == newTab) return
        tabHistory.visit(newTab)
        currentTab = newTab
        tabHistoryVersion++
        onHomeNavigation()
    }
    // Deep links that re-navigate to home?tab=… / settingsTab=… must switch tabs even when
    // Home is already in the back stack (launchSingleTop updates args, not initial remember).
    ApplyBrowseRouteRequest(listOf(startOnDownloads.toString(), startTab, startSettingsTab?.toString())) {
        val target = when {
            startOnDownloads -> AnisugTab.Downloads
            !startTab.isNullOrBlank() ->
                AnisugTab.entries.firstOrNull { it.name.equals(startTab, ignoreCase = true) }
            else -> null
        }
        if (target != null && currentTab != target) {
            selectTab(target)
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
    var showDesktopNotifications by rememberSaveable { mutableStateOf(false) }
    val hazeState = remember { HazeState() }

    // Function to switch tabs with history tracking
    val switchTab: (AnisugTab, SettingsTab?) -> Unit = { newTab, initialNested ->
        initialSettingsTab = initialNested
        selectTab(newTab)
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
        // Schedule data only when Calendar tab is opened — not at app start.
        if (currentTab == AnisugTab.Calendar) {
            scheduleViewModel.ensureLoaded()
        }
    }

    val canGoBack = remember(tabHistoryVersion) { tabHistory.canGoBack }
    val canGoForward = remember(tabHistoryVersion) { tabHistory.canGoForward }
    val interceptsAppExitBack =
        showDesktopLiveChat ||
                showLogoutConfirm ||
                showWatchlistFor != null ||
                settingsState.mobileSettingsDetailTab != null ||
                settingsState.showProfileAccount ||
                canGoBack || currentTab != AnisugTab.Home

    SideEffect {
        onHomeBackActionChange(
            if (interceptsAppExitBack) {
                {
                    when {
                        showLogoutConfirm -> {
                            showLogoutConfirm = false
                            true
                        }
                        showWatchlistFor != null -> {
                            showWatchlistFor = null
                            true
                        }
                        showDesktopLiveChat -> {
                            showDesktopLiveChat = false
                            true
                        }
                        settingsViewModel.handleSettingsBack() -> true
                        tabHistory.canGoBack -> {
                            tabHistory.back()?.let { currentTab = it }
                            tabHistoryVersion++
                            true
                        }
                        currentTab != AnisugTab.Home -> {
                            currentTab = AnisugTab.Home
                            true
                        }
                        else -> false
                    }
                }
            } else {
                null
            },
        )
        onHomeForwardActionChange(
            if (canGoForward && !showDesktopLiveChat && !showLogoutConfirm &&
                showWatchlistFor == null && settingsState.mobileSettingsDetailTab == null &&
                !settingsState.showProfileAccount
            ) {
                {
                    val nextTab = tabHistory.forward()
                    if (nextTab != null) {
                        currentTab = nextTab
                        tabHistoryVersion++
                    }
                    nextTab != null
                }
            } else {
                null
            },
        )
    }
    val publishBackAction by rememberUpdatedState(onHomeBackActionChange)
    val publishForwardAction by rememberUpdatedState(onHomeForwardActionChange)
    DisposableEffect(Unit) {
        onDispose {
            publishBackAction(null)
            publishForwardAction(null)
        }
    }

    // Share Home's blur source with Mizuki glass surfaces (tabs, sheets, cards) so mizukiGlass
    // gets real background blur instead of the flat-gradient fallback.
    CompositionLocalProvider(LocalMizukiHazeState provides hazeState) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MizukiUi.Black)) {
        val isDesktop = maxWidth >= 800.dp

        Column(Modifier.fillMaxSize()) {
            if (isDesktop) {
                val density = LocalDensity.current
                var topBarHeightPx by remember { mutableIntStateOf(with(density) { 68.dp.roundToPx() }) }
                val topBarHeight = with(density) { topBarHeightPx.toDp() }
                var homeScrollPx by remember { mutableIntStateOf(0) }
                val isHomeTab = currentTab == AnisugTab.Home
                LaunchedEffect(currentTab) {
                    if (!isHomeTab) homeScrollPx = 0
                }
                val targetScrim = if (isHomeTab) {
                    (homeScrollPx / 96f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val topScrimProgress by animateFloatAsState(
                    targetValue = targetScrim,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "desktop_top_scrim",
                )

                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState)
                            .padding(
                                top = if (isHomeTab || currentTab == AnisugTab.Settings) 0.dp else topBarHeight,
                                bottom = 0.dp,
                            )
                    ) {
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
                                    (fadeIn(tween(180, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.99f, animationSpec = tween(180, easing = FastOutSlowInEasing)))
                                        .togetherWith(fadeOut(tween(110)))
                                },
                                label = "desktop_tab",
                            ) { tab ->
                                tabStateHolder.SaveableStateProvider(tab.name) {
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
                                            selectTab(AnisugTab.Search)
                                        },
                                        onExit = onExit,
                                        onOpenLayoutEditor = onOpenLayoutEditor,
                                        initialSettingsTab = initialSettingsTab,
                                        onHomeScrollOffsetChange = { homeScrollPx = it },
                                        insightsEntryEnabled = insightsEntryEnabled,
                                        onOpenInsights = onOpenInsights,
                                    )
                                }
                            }
                        }
                    }

                    // Desktop Top Bar: Brand, Notifications, Live Chat, Quick Menu, Profile Avatar
                    if (!showDesktopLiveChat && currentTab != AnisugTab.Settings) {
                        MobileTopBar(
                            avatarUrl = homeState.userProfile?.effectiveAvatar,
                            avatarFrameUrl = homeState.userProfile?.equippedFrameUrl,
                            avatarOuterFrameUrl = homeState.userProfile?.equippedOuterFrameUrl,
                            insightsEntryEnabled = insightsEntryEnabled,
                            onOpenInsights = onOpenInsights,
                            onDownloadClick = {
                                selectTab(AnisugTab.Downloads)
                            },
                            onSearchClick = {
                                selectTab(AnisugTab.Search)
                            },
                            onProfileClick = {
                                settingsViewModel.openMobileSettingsDetail(SettingsTab.Profile)
                                settingsViewModel.onTabSelected(SettingsTab.Profile)
                                switchTab(AnisugTab.Settings, SettingsTab.Profile)
                            },
                            onLiveChatClick = { showDesktopLiveChat = true },
                            onAnnouncementsClick = onAnnouncementsClick,
                            onGamesClick = onGamesClick,
                            onAiChatClick = onAiChatClick,
                            onW2gClick = onW2gClick,
                            chatUnreadCount = chatUnreadCount,
                            announcementUnreadCount = announcementUnreadCount,
                            notificationItems = notificationItems,
                            useQuickActionMenu = true,
                            hazeState = hazeState,
                            scrimProgress = topScrimProgress,
                            onExit = onExit,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .onGloballyPositioned { topBarHeightPx = it.size.height }
                        )
                    }

                    // Seasonal dressing: snow falling across the whole home screen (no-op after Dec 31)
                    if (currentTab != AnisugTab.Settings) {
                        SnowfallOverlay(Modifier.align(Alignment.TopCenter).fillMaxSize(), flakeCount = 55)
                    }

                    if (!showDesktopLiveChat) {
                        val useFloatingBottomBar = settingsState.floatingBottomNav
                        if (useFloatingBottomBar) {
                            AnisugBottomBar(
                                selectedTab = currentTab,
                                onTabSelect = { newTab ->
                                    showDesktopLiveChat = false
                                    switchTab(newTab, null)
                                },
                                hazeState = hazeState,
                                liquidGlass = settingsState.liquidGlassBottomNav,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        } else {
                            NormalAnisugBottomBar(
                                selectedTab = currentTab,
                                onTabSelect = { newTab ->
                                    showDesktopLiveChat = false
                                    switchTab(newTab, null)
                                },
                                hazeState = hazeState,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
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
                val hideBottomNavOnDetail = currentTab == AnisugTab.Settings &&
                        (settingsState.mobileSettingsDetailTab != null || settingsState.showProfileAccount)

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
                                bottom = if (useFloatingBottomBar || hideBottomNavOnDetail) 0.dp else bottomBarHeight,
                            )
                    ) {
                        // Smooth fluid tab switch
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(tween(180, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.988f, animationSpec = tween(180, easing = FastOutSlowInEasing)))
                                    .togetherWith(fadeOut(tween(120)))
                            },
                            label = "mobile_tab",
                        ) { tab ->
                            tabStateHolder.SaveableStateProvider(tab.name) {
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
                                        selectTab(AnisugTab.Search)
                                    },
                                    onExit = onExit,
                                    onOpenLayoutEditor = onOpenLayoutEditor,
                                    initialSettingsTab = initialSettingsTab,
                                    onHomeScrollOffsetChange = { homeScrollPx = it },
                                    insightsEntryEnabled = insightsEntryEnabled,
                                    onOpenInsights = onOpenInsights,
                                )
                            }
                        }
                    }

                    // Top Bar — measured so non-home tabs know how tall it is
                    if (currentTab != AnisugTab.Settings) {
                        MobileTopBar(
                            avatarUrl = homeState.userProfile?.effectiveAvatar,
                            avatarFrameUrl = homeState.userProfile?.equippedFrameUrl,
                            avatarOuterFrameUrl = homeState.userProfile?.equippedOuterFrameUrl,
                            insightsEntryEnabled = insightsEntryEnabled,
                            onOpenInsights = onOpenInsights,
                            onDownloadClick = {
                                selectTab(AnisugTab.Downloads)
                            },
                            onSearchClick = {
                                selectTab(AnisugTab.Search)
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
                            notificationItems = notificationItems,
                            useQuickActionMenu = settingsState.quickActionMenu,
                            hazeState = hazeState,
                            scrimProgress = topScrimProgress,
                            onExit = onExit,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .onGloballyPositioned { topBarHeightPx = it.size.height }
                        )
                    }

                    // Seasonal dressing: snow falling across the whole home screen (no-op after Dec 31)
                    if (currentTab != AnisugTab.Settings) {
                        SnowfallOverlay(Modifier.align(Alignment.TopCenter).fillMaxSize(), flakeCount = 55)
                    }

                    // Bottom Bar — measured so content knows how tall it is.
                    // Automatically hidden when inside settings sub-detail screens to avoid overlapping controls.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !hideBottomNavOnDetail,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it },
                        exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        if (useFloatingBottomBar) {
                            AnisugBottomBar(
                                selectedTab = currentTab,
                                onTabSelect = { newTab -> switchTab(newTab, null) },
                                hazeState = hazeState,
                                liquidGlass = settingsState.liquidGlassBottomNav,
                                modifier = Modifier
                                    .onGloballyPositioned { bottomBarHeightPx = it.size.height }
                            )
                        } else {
                            NormalAnisugBottomBar(
                                selectedTab = currentTab,
                                onTabSelect = { newTab -> switchTab(newTab, null) },
                                hazeState = hazeState,
                                modifier = Modifier
                                    .onGloballyPositioned { bottomBarHeightPx = it.size.height }
                            )
                        }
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
                        animeId = anime.activeSlug,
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
    insightsEntryEnabled: Boolean = false,
    onOpenInsights: () -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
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
                                insightsEntryEnabled = insightsEntryEnabled,
                                onOpenInsights = onOpenInsights,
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
    insightsEntryEnabled: Boolean = false,
    onOpenInsights: () -> Unit = {},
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

    val innerContent: @Composable (viewportHeight: Dp) -> Unit = { viewportHeight ->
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
                    val heroItems = remember(state.latestAired, state.trendingWeek, state.recommended) {
                        (state.trendingWeek.ifEmpty { state.recommended }.ifEmpty { state.latestAired }).filter { it.activeSlug.isNotBlank() }
                    }
                    if (heroItems.isNotEmpty()) {
                        // ── Hero Carousel ──────────────────────────────────────────────
                        if (useExpandedCarousel) {
                            ExpandedHero(
                                items = heroItems.take(8),
                                compact = state.continueWatching.isNotEmpty(),
                                onAnimeClick = { onAnimeClick(it.activeSlug) },
                                onWatchClick = { item, lang, ep -> onWatchClick(item.activeSlug, lang, ep, null, null) },
                            )
                        } else HeroCarousel(
                            items = heroItems,
                            onAnimeClick = { onAnimeClick(it.activeSlug) },
                            onWatchClick = { item, lang, ep -> onWatchClick(item.activeSlug, lang, ep, null, null) },
                            onWatchlistClick = onWatchlistClick,
                            expandedCarousel = useExpandedCarousel,
                            // Keep the hero from pushing a user's in-progress show below
                            // the first fold. Discovery remains prominent, while the
                            // highest-intent return action stays visible sooner.
                            height = if (state.continueWatching.isNotEmpty()) {
                                minOf(viewportHeight * 0.58f, 520.dp)
                            } else {
                                viewportHeight
                            },
                            scrollOffsetProvider = { scrollState.value },
                        )
                    } else if (state.isLoading) {
                        HeroSkeleton(height = viewportHeight)
                    }
                }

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

                            RowId.TRENDING_WEEK -> TopRankedAnimeSection(
                                title = strings.rowTitle(rowId),
                                items = state.trendingWeek,
                                onItemClick = { item -> onAnimeClick(item.activeSlug) },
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

                Spacer(Modifier.height(if (isDesktopPlatform) 110.dp else 160.dp))
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 768.dp
        // Classic hero: ~2/3 of the viewport on desktop. A full-height hero reads
        // as a black void when scrolled (the bottom scrim dominates) on tall or
        // maximized windows; phones keep the cinematic full-height hero.
        val viewportHeight = if (isDesktop) maxHeight * 0.66f else maxHeight
        if (isDesktop) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppColors.background),
            ) {
                innerContent(viewportHeight)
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
                innerContent(viewportHeight)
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

// ── Tactile Interaction Helper ───────────────────────────────────────────────

@Composable
private fun Modifier.bouncyClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    hoverScale: Float = 1.03f,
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
        label = "hero_bouncy_scale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .hoverable(interactionSource)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

// ── Hero Skeleton Loading State ────────────────────────────────────────────

@Composable
private fun HeroSkeleton(height: Dp? = null) {
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { windowSize.height.toDp() }
    val heroHeight = height ?: (if (isDesktopPlatform) screenHeightDp.coerceAtLeast(620.dp) else screenHeightDp.coerceAtLeast(540.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .background(AppColors.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.35f),
                        0.75f to Color.Black.copy(alpha = 0.70f),
                        1f to AppColors.background
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            // Sleek status capsule shimmer
            Box(
                Modifier
                    .width(130.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.10f))
            )
            Spacer(Modifier.height(12.dp))
            // Title shimmer
            Box(
                Modifier
                    .width(280.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            )
            Spacer(Modifier.height(10.dp))
            // Inline meta shimmer
            Box(
                Modifier
                    .width(200.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Spacer(Modifier.height(18.dp))
            // Tactile buttons shimmer
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .width(136.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                )
                Box(
                    Modifier
                        .width(108.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                )
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                )
            }
        }
    }
}

// ── Remade Cinematic Hero Carousel ─────────────────────────────────────────

@Composable
private fun HeroCarousel(
    items: List<AnimeItem>,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
    expandedCarousel: Boolean = false,
    height: Dp? = null,
    scrollOffsetProvider: () -> Int = { 0 },
) {
    val displayItems = remember(items) {
        items.filter { it.activeSlug.isNotBlank() }.take(8)
    }
    if (displayItems.isEmpty()) return

    var currentIndex by remember { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    val preferredWatchLang = rememberPreferredWatchLang()

    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { windowSize.height.toDp() }

    // Hover-to-pause and auto-advance progress
    val heroInteractionSource = remember { MutableInteractionSource() }
    val isContainerHovered by heroInteractionSource.collectIsHoveredAsState()
    var progressFraction by remember { mutableFloatStateOf(0f) }

    // Auto-advance loop with smooth 5.5s countdown (pauses on hover)
    LaunchedEffect(currentIndex, isContainerHovered, displayItems.size) {
        if (displayItems.size <= 1) return@LaunchedEffect
        if (isContainerHovered) return@LaunchedEffect

        val durationMs = 5500L
        val startProgress = progressFraction
        val remainingMs = ((1f - startProgress) * durationMs).toLong().coerceAtLeast(100L)

        val anim = Animatable(startProgress)
        try {
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(remainingMs.toInt(), easing = LinearEasing)
            ) {
                progressFraction = value
            }
            // Auto advance to next slide
            progressFraction = 0f
            currentIndex = (currentIndex + 1) % displayItems.size
        } catch (_: CancellationException) {
            // Cancelled when hovered or page changed manually
        }
    }

    LaunchedEffect(currentIndex) {
        progressFraction = 0f
    }

    // Gentle ambient breathing zoom on the hero artwork
    val infiniteTransition = rememberInfiniteTransition(label = "hero_ambient_drift")
    val ambientZoom by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.034f,
        animationSpec = infiniteRepeatable(
            animation = tween(9500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_ambient_zoom"
    )

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .hoverable(heroInteractionSource)
    ) {
        val isDesktop = maxWidth >= 768.dp
        val isLargeDevice = maxWidth >= 1200.dp
        val heroHeight = height ?: (if (isDesktop) screenHeightDp.coerceAtLeast(620.dp) else screenHeightDp.coerceAtLeast(540.dp))

        val paddingStart = if (isLargeDevice) 48.dp else if (isDesktop) 36.dp else 20.dp
        val paddingEnd = if (isLargeDevice) 48.dp else if (isDesktop) 36.dp else 20.dp
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val mobileIndicatorBottom = 82.dp + navBarBottom
        val mobileContentBottom = if (displayItems.size > 1) 112.dp + navBarBottom else 88.dp + navBarBottom
        val paddingBottom = if (isDesktop) 76.dp else mobileContentBottom

        val heroHeightPx = with(density) { heroHeight.toPx() }
        val isLightTheme = !AppColors.isDark
        val bgColor = AppColors.background

        // Horizontal drag gesture for mobile swipe
        var dragAccumulator by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .clipToBounds()
                .background(bgColor)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        dragAccumulator += delta
                    },
                    onDragStopped = {
                        if (dragAccumulator < -40f) {
                            currentIndex = (currentIndex + 1) % displayItems.size
                            progressFraction = 0f
                        } else if (dragAccumulator > 40f) {
                            currentIndex = (currentIndex - 1 + displayItems.size) % displayItems.size
                            progressFraction = 0f
                        }
                        dragAccumulator = 0f
                    }
                )
        ) {
            // ── 1. Cinematic Crossfade Backdrop Layer ───────────────────────
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(650, easing = FastOutSlowInEasing)) +
                     scaleIn(initialScale = 1.04f, animationSpec = tween(750, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            fadeOut(animationSpec = tween(500, easing = FastOutLinearInEasing)) +
                            scaleOut(targetScale = 0.98f, animationSpec = tween(500, easing = FastOutLinearInEasing))
                        )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { clip = true },
                label = "hero_bg_crossfade"
            ) { page ->
                val item = displayItems[page]
                val bannerUrl = item.bannerUrl?.takeIf { it.isNotBlank() }
                    ?: (if (item.imageUrl.startsWith("http")) item.imageUrl else com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(item.imageUrl))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onAnimeClick(item) }
                ) {
                    // Artwork with ambient Ken Burns breathing zoom and scroll parallax
                    AsyncImage(
                        model = bannerUrl,
                        contentDescription = item.resolveDisplayTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val scroll = scrollOffsetProvider().toFloat()
                                translationY = (scroll * 0.28f).coerceIn(0f, heroHeightPx * 0.08f)
                                scaleX = ambientZoom
                                scaleY = ambientZoom
                            },
                    )
                }
            }

            // ── 2. Theme-Adaptive Vignette & Readability Scrims (Permanent Overlay) ──
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val topGradient = Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.50f),
                            0.25f to Color.Transparent,
                        )
                        val bottomGradient = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.22f to Color.Transparent,
                            0.48f to (if (isLightTheme) Color.Black.copy(alpha = 0.40f) else bgColor.copy(alpha = 0.50f)),
                            0.68f to (if (isLightTheme) Color.Black.copy(alpha = 0.80f) else bgColor.copy(alpha = 0.88f)),
                            0.82f to bgColor,
                            1.0f to bgColor,
                        )
                        val leftGradient = Brush.horizontalGradient(
                            0.0f to (if (isLightTheme) Color.Black.copy(alpha = 0.88f) else bgColor.copy(alpha = 0.92f)),
                            0.38f to (if (isLightTheme) Color.Black.copy(alpha = 0.55f) else bgColor.copy(alpha = 0.65f)),
                            0.70f to Color.Transparent,
                            1.0f to Color.Transparent,
                        )
                        val radialSpotlight = Brush.radialGradient(
                            center = Offset(size.width * 0.75f, size.height * 0.40f),
                            radius = size.width * 0.60f,
                            colors = listOf(
                                AppColors.accent.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                        )
                        onDrawBehind {
                            drawRect(brush = topGradient, size = size)
                            if (isDesktop) drawRect(brush = radialSpotlight, size = size)
                            if (isDesktop) drawRect(brush = leftGradient, size = size)
                            drawRect(brush = bottomGradient, size = size)
                            val scroll = scrollOffsetProvider().toFloat()
                            val scrollDarken = (scroll / (heroHeightPx * 0.45f).coerceAtLeast(1f)).coerceIn(0f, 0.70f)
                            if (scrollDarken > 0f) {
                                drawRect(color = bgColor.copy(alpha = scrollDarken), size = size)
                            }
                        }
                    }
            )

            // Dedicated solid bottom transition bar to 100% guarantee no subpixel leak
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(bgColor)
            )

            // ── 3. Cinematic Typography & Content Stack ─────────────────────
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(if (isDesktop) (if (isLargeDevice) 0.54f else 0.50f) else 1f)
                    .graphicsLayer {
                        val scroll = scrollOffsetProvider().toFloat()
                        val scrollFraction = (scroll / (heroHeightPx * 0.42f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        alpha = (1f - scrollFraction * 1.15f).coerceIn(0f, 1f)
                        translationY = -scroll * 0.26f
                        scaleX = 1f - (scrollFraction * 0.04f)
                        scaleY = 1f - (scrollFraction * 0.04f)
                    }
                    .padding(
                        start = paddingStart,
                        end = paddingEnd,
                        bottom = paddingBottom,
                    )
            ) {
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(400, delayMillis = 80)) +
                         slideInVertically(animationSpec = tween(450, easing = FastOutSlowInEasing)) { 25 })
                            .togetherWith(
                                fadeOut(animationSpec = tween(200))
                            )
                    },
                    label = "hero_text_transition"
                ) { page ->
                    val item = displayItems[page]
                    val rank = (page % 10) + 1
                    val formatBadge = item.format.uppercase()
                    val audioBadge = if (item.dubbed > 0 && item.subbed > 0) "SUB • DUB" else if (item.dubbed > 0) "DUB" else "SUB"

                    Column {
                        // Status Pill with Animated Glowing Pulse Dot
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.accent)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "TOP #$rank IN ANIME TODAY • $formatBadge • $audioBadge",
                                color = Color.White,
                                fontSize = if (isDesktop) 11.sp else 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        // Bold Cinematic Title
                        Text(
                            text = item.resolveDisplayTitle(),
                            color = Color.White,
                            fontSize = if (isDesktop) (if (isLargeDevice) 38.sp else 32.sp) else 24.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = if (isDesktop) (if (isLargeDevice) 44.sp else 38.sp) else 30.sp,
                            letterSpacing = (-0.6).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.85f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 12f,
                                )
                            )
                        )

                        Spacer(Modifier.height(8.dp))

                        // Unified Metadata Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val rawScore: Double? = (item.malScore ?: item.score)?.toDouble()
                            if (rawScore != null && rawScore > 0.0) {
                                val scoreFormatted = if (rawScore > 10.0) rawScore / 10.0 else rawScore
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AppColors.accent.copy(alpha = 0.20f))
                                        .border(0.8.dp, AppColors.accent.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("★", color = AppColors.accent, fontSize = 11.sp)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        formatFloat(scoreFormatted, 1),
                                        color = AppColors.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            val year = item.year?.takeIf { it > 0 }
                            if (year != null) {
                                Text(
                                    year.toString(),
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("•", color = Color.White.copy(alpha = 0.35f), fontSize = 11.sp)
                            }
                            val epCount = item.epCount?.takeIf { it > 0 } ?: item.subbed.takeIf { it > 0 }
                            if (epCount != null && epCount > 0) {
                                Text(
                                    "$epCount Eps",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("•", color = Color.White.copy(alpha = 0.35f), fontSize = 11.sp)
                            }
                            val genres = item.genres.take(if (isDesktop) 3 else 2).joinToString(" • ")
                            if (genres.isNotBlank()) {
                                Text(
                                    genres,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Desktop Concise Synopsis
                        if (isDesktop && item.description.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stripHtmlTags(item.description).replace("\n", " ").replace("  ", " ").trim(),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 620.dp),
                            )
                        }

                        Spacer(Modifier.height(if (isDesktop) 16.dp else 12.dp))

                        // Tactile Action Buttons
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Primary "Watch Now" Pill
                            Box(
                                modifier = Modifier
                                    .height(if (isDesktop) 46.dp else 42.dp)
                                    .shadow(12.dp, RoundedCornerShape(999.dp), spotColor = Color.White.copy(alpha = 0.28f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White,
                                                Color(0xFFE2E8F0),
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White, Color.White.copy(alpha = 0.50f))
                                        ),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .bouncyClick {
                                        onWatchClick(item, preferredWatchLang, 1)
                                    }
                                    .padding(horizontal = if (isDesktop) 24.dp else 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Top Specular Hairline
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.80f),
                                                    Color.Transparent,
                                                )
                                            )
                                        )
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        "Watch Now",
                                        color = Color.Black,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            // Watchlist Frosted Glass Pill
                            Box(
                                modifier = Modifier
                                    .height(if (isDesktop) 46.dp else 42.dp)
                                    .shadow(8.dp, RoundedCornerShape(999.dp), spotColor = Color.Black.copy(alpha = 0.4f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MizukiPlayerTokens.Glass)
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                                        ),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .bouncyClick {
                                        onWatchlistClick(item)
                                    }
                                    .padding(horizontal = if (isDesktop) 20.dp else 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Top Specular Hairline
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.40f),
                                                    Color.Transparent,
                                                )
                                            )
                                        )
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Watchlist",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    if (isDesktop) {
                                        Text(
                                            "Watchlist",
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

                            // Details Frosted Glass Pill
                            Box(
                                modifier = Modifier
                                    .height(if (isDesktop) 46.dp else 42.dp)
                                    .shadow(8.dp, RoundedCornerShape(999.dp), spotColor = Color.Black.copy(alpha = 0.4f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MizukiPlayerTokens.Glass)
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                                        ),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .bouncyClick {
                                        onAnimeClick(item)
                                    }
                                    .padding(horizontal = if (isDesktop) 18.dp else 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Top Specular Hairline
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.40f),
                                                    Color.Transparent,
                                                )
                                            )
                                        )
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Info,
                                        contentDescription = "Details",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    if (isDesktop) {
                                        Text(
                                            "Details",
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 3. Apple TV+ Desktop Preview Rail & Controls ────────────────
            if (displayItems.size > 1) {
                if (isDesktop) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .graphicsLayer {
                                val scroll = scrollOffsetProvider().toFloat()
                                val scrollFraction = (scroll / (heroHeightPx * 0.42f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                alpha = (1f - scrollFraction * 1.15f).coerceIn(0f, 1f)
                                translationY = -scroll * 0.22f
                            }
                            .padding(end = paddingEnd, bottom = paddingBottom)
                            .widthIn(max = if (isLargeDevice) 560.dp else 440.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroThumbnailRail(
                            items = displayItems,
                            currentIndex = currentIndex,
                            progressFraction = progressFraction,
                            isLargeDevice = isLargeDevice,
                            onSelectPage = { idx ->
                                currentIndex = idx
                                progressFraction = 0f
                            }
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            displayItems.forEachIndexed { idx, _ ->
                                val isCurrent = idx == currentIndex
                                val capsuleWidth by animateDpAsState(
                                    targetValue = if (isCurrent) 28.dp else 7.dp,
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                                    label = "hero_capsule_w",
                                )

                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(capsuleWidth)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .clickable {
                                            currentIndex = idx
                                            progressFraction = 0f
                                        }
                                ) {
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(progressFraction)
                                                .background(AppColors.accent)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            CarouselNavBtn(Icons.AutoMirrored.Filled.ArrowBack) {
                                currentIndex = (currentIndex - 1 + displayItems.size) % displayItems.size
                                progressFraction = 0f
                            }
                            CarouselNavBtn(Icons.AutoMirrored.Filled.ArrowForward) {
                                currentIndex = (currentIndex + 1) % displayItems.size
                                progressFraction = 0f
                            }
                        }
                    }
                } else {
                    // Mobile: Clean bottom-centered progressive capsules
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .graphicsLayer {
                                val scroll = scrollOffsetProvider().toFloat()
                                val scrollFraction = (scroll / (heroHeightPx * 0.42f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                alpha = (1f - scrollFraction * 1.15f).coerceIn(0f, 1f)
                                translationY = -scroll * 0.12f
                            }
                            .padding(bottom = mobileIndicatorBottom),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        displayItems.forEachIndexed { idx, _ ->
                            val isCurrent = idx == currentIndex
                            val capsuleWidth by animateDpAsState(
                                targetValue = if (isCurrent) 28.dp else 7.dp,
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                                label = "hero_capsule_w_mob",
                            )

                            Box(
                                modifier = Modifier
                                    .height(3.5.dp)
                                    .width(capsuleWidth)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                                    .clickable {
                                        currentIndex = idx
                                        progressFraction = 0f
                                    }
                            ) {
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(progressFraction)
                                            .background(AppColors.accent)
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

// ── Apple TV+ Thumbnail Preview Rail ────────────────────────────────────────

@Composable
private fun HeroThumbnailRail(
    items: List<AnimeItem>,
    currentIndex: Int,
    progressFraction: Float,
    isLargeDevice: Boolean,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex) {
        listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0))
    }

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        itemsIndexed(items) { idx, item ->
            HeroThumbnailCard(
                item = item,
                rank = idx + 1,
                isActive = idx == currentIndex,
                progressFraction = if (idx == currentIndex) progressFraction else 0f,
                isLargeDevice = isLargeDevice,
                onClick = { onSelectPage(idx) },
            )
        }
    }
}

@Composable
private fun HeroThumbnailCard(
    item: AnimeItem,
    rank: Int,
    isActive: Boolean,
    progressFraction: Float,
    isLargeDevice: Boolean,
    onClick: () -> Unit,
) {
    val cardWidth = if (isLargeDevice) 132.dp else 118.dp
    val cardHeight = if (isLargeDevice) 76.dp else 68.dp
    val bannerUrl = item.bannerUrl?.takeIf { it.isNotBlank() }
        ?: (if (item.imageUrl.startsWith("http")) item.imageUrl else com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(item.imageUrl))

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.95f
            isHovered -> 1.06f
            isActive -> 1.02f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "hero_thumb_scale",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isActive -> AppColors.accent
            isHovered -> Color.White.copy(alpha = 0.60f)
            else -> Color.White.copy(alpha = 0.18f)
        },
        animationSpec = tween(200),
        label = "hero_thumb_border",
    )

    Box(
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
            .border(if (isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        AsyncImage(
            model = bannerUrl,
            contentDescription = item.resolveDisplayTitle(),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dim overlay for inactive items
        if (!isActive) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isHovered) 0.15f else 0.45f))
            )
        }

        // Bottom text gradient scrim
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.30f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.90f),
                    )
                )
        )

        // Rank indicator
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (isActive) AppColors.accent else Color.Black.copy(alpha = 0.70f))
                .padding(horizontal = 4.5.dp, vertical = 1.5.dp)
        ) {
            Text(
                text = "#$rank",
                color = if (isActive) Color.Black else Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
            )
        }

        // Title at bottom
        Text(
            text = item.resolveDisplayTitle(),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp)
        )

        // Active countdown progress bar at bottom
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progressFraction)
                    .height(2.5.dp)
                    .background(AppColors.accent)
            )
        }
    }
}

// ── Expanded hero: wide peeking card carousel (homeDesign = "expanded") ──────────────────────────

@Composable
private fun ExpandedHero(
    items: List<AnimeItem>,
    compact: Boolean = false,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    val preferredWatchLang = rememberPreferredWatchLang()

    LaunchedEffect(pagerState, items.size) {
        if (items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6000)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % items.size)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = if (isDesktopPlatform) 76.dp else 84.dp)) {
        val wide = maxWidth >= 768.dp
        val heroHeight = when {
            compact && wide -> 320.dp
            compact -> 280.dp
            wide -> 440.dp
            else -> 380.dp
        }
        Column {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = if (wide) 40.dp else 20.dp),
                pageSpacing = 14.dp,
                modifier = Modifier.fillMaxWidth().height(heroHeight),
            ) { page ->
                val item = items[page]
                val img = item.bannerUrl?.takeIf { it.isNotBlank() } ?: item.imageUrl
                val focused = page == pagerState.currentPage
                val alpha by animateFloatAsState(if (focused) 1f else 0.55f, label = "expanded_hero_alpha")
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { this.alpha = alpha }
                        .clip(RoundedCornerShape(28.dp))
                        .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(28.dp))
                        .clickable { onAnimeClick(item) }
                ) {
                    AsyncImage(
                        model = if (img.startsWith("http")) img else com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(img),
                        contentDescription = item.resolveDisplayTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))
                        )
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(if (wide) 28.dp else 18.dp)
                            .widthIn(max = 560.dp)
                    ) {
                        Text(
                            "#${page + 1} SPOTLIGHT",
                            color = MizukiPlayerTokens.AmberSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.4.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            item.resolveDisplayTitle(),
                            color = Color.White,
                            fontSize = if (wide) 34.sp else 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = if (wide) 38.sp else 30.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            item.malScore?.takeIf { it > 0 }?.let { MalScoreBadge(it.toDouble()) }
                            val meta = listOfNotNull(item.year?.toString(), item.status.takeIf { it.isNotBlank() }).joinToString("  •  ")
                            if (meta.isNotBlank()) Text(meta, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onWatchClick(item, preferredWatchLang, 1) },
                                colors = ButtonDefaults.buttonColors(containerColor = MizukiPlayerTokens.Amber, contentColor = Color.Black),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Watch", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .mizukiGlass(shape = RoundedCornerShape(999.dp))
                                    .clickable { onAnimeClick(item) }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            ) {
                                Icon(Icons.Filled.Info, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Details", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            if (items.size > 1) {
                Row(
                    Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(items.size) { i ->
                        val active = i == pagerState.currentPage
                        Box(
                            Modifier
                                .size(width = if (active) 22.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(if (active) MizukiPlayerTokens.Amber else Color.White.copy(alpha = 0.25f))
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// Stubs for backward compatibility if any legacy call sites exist
@Composable
private fun HeroCarouselExpanded(
    items: List<AnimeItem>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
) {
    HeroCarousel(
        items = items,
        onAnimeClick = onAnimeClick,
        onWatchClick = onWatchClick,
        onWatchlistClick = onWatchlistClick,
        expandedCarousel = true,
    )
}

@Composable
private fun FanCarousel(
    items: List<AnimeItem>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onWatchClick: (AnimeItem, String, Int) -> Unit,
    onAnimeClick: (AnimeItem) -> Unit,
    onWatchlistClick: (AnimeItem) -> Unit,
) {
    HeroCarousel(
        items = items,
        onAnimeClick = onAnimeClick,
        onWatchClick = onWatchClick,
        onWatchlistClick = onWatchlistClick,
        expandedCarousel = false,
    )
}

@Composable
private fun Modifier.smoothRowDrag(
    listState: LazyListState,
    coroutineScope: CoroutineScope,
): Modifier {
    var flingJob by remember { mutableStateOf<Job?>(null) }

    return this.draggable(
        orientation = Orientation.Horizontal,
        onDragStarted = {
            flingJob?.cancel()
        },
        state = rememberDraggableState { delta ->
            coroutineScope.launch {
                listState.scrollBy(-delta)
            }
        },
        onDragStopped = { velocity ->
            flingJob?.cancel()
            val targetVelocity = -velocity
            if (kotlin.math.abs(targetVelocity) > 80f) {
                flingJob = coroutineScope.launch {
                    val distance = (targetVelocity * 0.40f).coerceIn(-1600f, 1600f)
                    listState.animateScrollBy(
                        value = distance,
                        animationSpec = tween(
                            durationMillis = 650,
                            easing = FastOutSlowInEasing,
                        )
                    )
                }
            }
        }
    )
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
        modifier = Modifier.smoothRowDrag(listState, coroutineScope),
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> item.effectiveAnimeId.ifBlank { item.animeId } + "_" + item.displayEpisode },
        ) { _, item ->
            val inter = remember { MutableInteractionSource() }
            val hovered by inter.collectIsHoveredAsState()
            val pressed by inter.collectIsPressedAsState()
            val animeId = item.effectiveAnimeId.ifBlank { item.animeId }
            val lang = item.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                ?: preferredWatchLang
            val server = item.server
            val episode = item.displayEpisode.coerceAtLeast(1)
            val cardScale by animateFloatAsState(
                targetValue = when {
                    pressed -> 0.95f
                    hovered -> 1.04f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "cw_scale",
            )
            val lift by animateDpAsState(
                targetValue = if (hovered && !pressed) 4.dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                label = "cw_lift",
            )
            val innerImgScale by animateFloatAsState(
                targetValue = if (hovered && !pressed) 1.07f else 1.0f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                label = "cw_inner_img_scale"
            )
            val playBubbleScale by animateFloatAsState(
                targetValue = if (hovered) 1.14f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "cw_play_scale"
            )
            val cardW = if (mobile) 184.dp else 220.dp
            val corner = 14.dp
            val progress = if (item.duration > 0) (item.progress / item.duration).toFloat().coerceIn(0f, 1f) else 0f
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                label = "cw_progress_anim"
            )

            Column(
                Modifier
                    .width(cardW)
                    .animateItem()
                    .offset(y = -lift)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .hoverable(inter)
                    .clickable(
                        interactionSource = inter,
                        indication = null,
                        onClick = { onWatchClick(animeId, lang, episode, server, item.progress) },
                    ),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(corner))
                        .background(AppColors.surfaceVariant)
                        .border(
                            BorderStroke(
                                if (hovered) 1.5.dp else 1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        if (hovered) MizukiPlayerTokens.Amber.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.18f),
                                        if (hovered) MizukiPlayerTokens.Amber.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.05f),
                                    )
                                )
                            ),
                            RoundedCornerShape(corner),
                        ),
                ) {
                    AsyncImage(
                        model = item.imageUrl.ifBlank { item.cover },
                        contentDescription = item.resolveDisplayTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = innerImgScale
                                scaleY = innerImgScale
                            },
                    )

                    // Scrim
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.75f),
                                    )
                                )
                            )
                    )

                    // Episode chip
                    Text(
                        "EP $episode",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.60f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )

                    // Time left (bottom-left) + resume button (bottom-right)
                    val remainingSecCard = (item.duration - item.progress).coerceAtLeast(0.0)
                    if (remainingSecCard > 60) {
                        Text(
                            "${(remainingSecCard / 60).toInt()}m left",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, bottom = 12.dp),
                        )
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 10.dp)
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = playBubbleScale
                                scaleY = playBubbleScale
                            }
                            .clip(CircleShape)
                            .background(MizukiPlayerTokens.Amber),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = AppColors.onAccent,
                            modifier = Modifier.size(20.dp).offset(x = 1.dp),
                        )
                    }

                    if (hovered || mobile) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.70f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                                .clickable { onRemove(item) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }

                    // Progress Track
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.5.dp)
                            .background(Color.White.copy(alpha = 0.20f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(animatedProgress)
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MizukiPlayerTokens.Amber,
                                            MizukiPlayerTokens.AmberSoft,
                                        )
                                    )
                                )
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    item.resolveDisplayTitle(),
                    color = AppColors.text,
                    fontSize = if (mobile) 13.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                )
                val pct = (progress * 100).toInt()
                Row(
                    Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Episode $episode",
                        color = AppColors.textMuted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                    )
                    Text("•", color = AppColors.textDim, fontSize = 11.sp)
                    Text(
                        "$pct%",
                        color = MizukiPlayerTokens.Amber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

// ── Generic Anime Section ──────────────────────────────────────────────────

@Composable
private fun NetflixTop10Card(
    index: Int,
    item: AnimeItem,
    cardWidth: Dp,
    onItemClick: (AnimeItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val pressed by inter.collectIsPressedAsState()
    val lift by animateDpAsState(
        targetValue = if (hovered && !pressed) 6.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "netflix_top10_lift"
    )
    val cardScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.96f
            hovered -> 1.04f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "netflix_top10_scale"
    )
    val innerImgScale by animateFloatAsState(
        targetValue = if (hovered && !pressed) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "netflix_top10_img_scale"
    )
    val numOffsetX by animateDpAsState(
        targetValue = if (hovered) (-8).dp else (-4).dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "netflix_top10_num_offset"
    )
    val numberOverlap = if (cardWidth > 150.dp) 52.dp else 40.dp
    val totalWidth = cardWidth + numberOverlap
    val posterHeight = cardWidth * (4.4f / 3f)

    Column(
        modifier = modifier
            .width(totalWidth)
            .offset(y = -lift)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .hoverable(inter)
            .clickable(
                interactionSource = inter,
                indication = null,
                onClick = { onItemClick(item) }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(posterHeight)
        ) {
            val rankNumber = (index + 1).toString()
            val numFontSize = if (cardWidth > 150.dp) 116.sp else 94.sp

            // Giant Netflix Number: Black shadow base
            Text(
                text = rankNumber,
                fontSize = numFontSize,
                fontWeight = FontWeight.Black,
                color = Color.Black,
                style = TextStyle(
                    drawStyle = Stroke(
                        width = if (cardWidth > 150.dp) 10f else 8f,
                        join = StrokeJoin.Round
                    )
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = numOffsetX, y = 14.dp)
            )
            // Giant Netflix Number: High-contrast white/amber outline
            Text(
                text = rankNumber,
                fontSize = numFontSize,
                fontWeight = FontWeight.Black,
                color = if (hovered) AppColors.accent else AppColors.textMuted,
                style = TextStyle(
                    drawStyle = Stroke(
                        width = if (cardWidth > 150.dp) 4.5f else 3.5f,
                        join = StrokeJoin.Round
                    )
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = numOffsetX, y = 14.dp)
            )

            // The Poster Box
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(cardWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.surfaceVariant)
                    .border(
                        width = if (hovered) 2.dp else 0.5.dp,
                        color = if (hovered) AppColors.accent.copy(alpha = 0.85f) else AppColors.border,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                val url = when {
                    item.imageUrl.startsWith("http") -> item.imageUrl
                    item.imageUrl.isNotBlank() -> com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(item.imageUrl)
                    else -> ""
                }
                AsyncImage(
                    model = url,
                    contentDescription = item.resolveDisplayTitle(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = innerImgScale
                            scaleY = innerImgScale
                        }
                )

                // Match score badge
                val rawScore: Double = (item.malScore ?: item.score)?.toDouble() ?: 0.0
                val normalizedScore: Double = if (rawScore > 10.0) rawScore / 10.0 else rawScore
                if (normalizedScore > 0.0) {
                    val matchPct = (normalizedScore * 10).toInt().coerceIn(70, 99)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC000000))
                            .border(0.5.dp, Color(0xFF46D369).copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            "$matchPct% Match",
                            color = Color(0xFF46D369),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Hover play bubble
                if (hovered) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.40f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AppColors.text.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp).offset(x = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = numberOverlap)
        ) {
            Text(
                text = item.resolveDisplayTitle(),
                color = AppColors.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.genres.firstOrNull()?.let { genre ->
                Text(
                    text = genre,
                    color = AppColors.textMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } ?: Text(
                text = "Top Anime",
                color = AppColors.accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun TopRankedAnimeSection(
    title: String,
    items: List<AnimeItem>,
    onItemClick: (AnimeItem) -> Unit,
    showScore: Boolean = true,
) {
    if (items.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val isXlScreen = maxWidth >= 1280.dp
        val cardWidth = if (isXlScreen) 168.dp else 148.dp
        Column {
            SectionHeader(title = title, onViewMore = null)
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.smoothRowDrag(listState, coroutineScope),
            ) {
                itemsIndexed(
                    items = items.take(10),
                    key = { _, item -> item.id.ifBlank { item.activeSlug } },
                ) { index, item ->
                    NetflixTop10Card(
                        index = index,
                        item = item,
                        cardWidth = cardWidth,
                        onItemClick = onItemClick,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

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
                modifier = Modifier.smoothRowDrag(listState, coroutineScope),
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> item.id.ifBlank { item.activeSlug } },
                ) { _, item ->
                    com.r3ap3redit.anisurgex.ui.AnimeCard(
                        item = item,
                        modifier = Modifier
                            .width(cardWidth)
                            .animateItem(),
                        showLatestLangBadge = showLatestLangBadge,
                        showScore = showScore,
                        compact = compact,
                        animateEnter = true,
                        onClick = { onItemClick(item) },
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
    val hPad = if (isDesktopPlatform) 20.dp else 16.dp
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad)
            .padding(top = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier
                    .width(3.5.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MizukiPlayerTokens.AmberSoft,
                                MizukiPlayerTokens.Amber,
                            )
                        )
                    )
            )
            Text(
                title,
                color = AppColors.text,
                fontSize = if (isDesktopPlatform) 18.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            )
        }
        if (onViewMore != null) {
            val scale by animateFloatAsState(
                targetValue = if (hovered) 1.04f else 1f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                label = "see_all_scale",
            )
            Row(
                Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .hoverable(inter)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (hovered) AppColors.text.copy(alpha = 0.14f)
                        else AppColors.text.copy(alpha = 0.07f)
                    )
                    .border(
                        width = 0.5.dp,
                        color = if (hovered) MizukiPlayerTokens.Amber.copy(alpha = 0.55f) else MizukiPlayerTokens.BorderBright,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable(
                        interactionSource = inter,
                        indication = null,
                        onClick = onViewMore,
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "See All",
                    color = if (hovered) AppColors.text else AppColors.textMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (hovered) MizukiPlayerTokens.Amber else AppColors.textMuted,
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
            .border(0.5.dp, MizukiPlayerTokens.BorderBright, RoundedCornerShape(30.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(MizukiPlayerTokens.Amber, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text("#${index + 1} Featured", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MetaTag(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        Modifier
            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .border(0.5.dp, MizukiPlayerTokens.Border, RoundedCornerShape(8.dp))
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
private fun HomeQuickActionsBar(
    onRandomClick: () -> Unit,
    onLatestClick: () -> Unit,
    onNewOnClick: () -> Unit,
    onCustomizeClick: () -> Unit,
) {
    val mobile = !isDesktopPlatform
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (mobile) 16.dp else 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MizukiPlayerTokens.Glass)
            .border(BorderStroke(1.dp, MizukiPlayerTokens.BorderBright), RoundedCornerShape(16.dp))
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickActionChip(
                icon = Icons.Default.AutoAwesome,
                label = "Random",
                accentColor = MizukiPlayerTokens.Amber,
                modifier = Modifier.weight(1f),
                onClick = onRandomClick,
            )
            QuickActionChip(
                icon = Icons.Default.PlayArrow,
                label = "Latest",
                accentColor = MizukiPlayerTokens.Amber,
                modifier = Modifier.weight(1f),
                onClick = onLatestClick,
            )
            QuickActionChip(
                icon = Icons.Default.Star,
                label = "New",
                accentColor = MizukiPlayerTokens.Amber,
                modifier = Modifier.weight(1f),
                onClick = onNewOnClick,
            )
            QuickActionChip(
                icon = Icons.Default.Layers,
                label = "Customize",
                accentColor = MizukiPlayerTokens.Amber,
                modifier = Modifier.weight(1f),
                onClick = onCustomizeClick,
            )
        }
    }
}

@Composable
private fun QuickActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.035f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "chip_scale",
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverable(inter)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (hovered) AppColors.text.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .clickable(interactionSource = inter, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (hovered) MizukiPlayerTokens.AmberSoft else accentColor,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            color = if (hovered) AppColors.text else AppColors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CarouselNavBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "nav_btn_scale",
    )
    Box(
        Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverable(inter)
            .clip(CircleShape)
            .background(MizukiPlayerTokens.Glass)
            .border(
                1.dp,
                if (hovered) AppColors.accent.copy(alpha = 0.75f) else MizukiPlayerTokens.BorderBright,
                CircleShape
            )
            .clickable(interactionSource = inter, indication = null, onClick = onClick),
        Alignment.Center,
    ) {
        Icon(
            icon,
            null,
            tint = if (hovered) AppColors.accent else Color.White.copy(alpha = 0.95f),
            modifier = Modifier.size(16.dp),
        )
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
            ?.let { com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.mediaUrl(it) }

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
            Box(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    "Welcome back, $first",
                    color = AppColors.text.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .mizukiGlass(shape = RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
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
            TopRankedAnimeSection(
                title = strings.trendingWeekTitle ?: "Trending this week",
                items = state.trendingWeek,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
            )
        }

        // Latest Episodes
        if (state.latestAired.isNotEmpty()) {
            AnimeSection(
                title = strings.latestEpisodesTitle ?: "Latest episodes",
                items = state.latestAired,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
                showLatestLangBadge = true,
                onViewMoreClick = onViewLatestEpisodesMore,
            )
        }

        // New on App
        if (state.newOnSite.isNotEmpty()) {
            AnimeSection(
                title = strings.newOnAppTitle ?: "New on Anisurge",
                items = state.newOnSite,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
                onViewMoreClick = onViewNewOnAppMore,
            )
        }

        // Recommended or New Seasons if present
        if (state.recommended.isNotEmpty()) {
            AnimeSection(
                title = strings.recommendedTitle ?: "Recommended for you",
                items = state.recommended,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
                showViewMore = false,
            )
        } else if (state.newSeasons.isNotEmpty()) {
            AnimeSection(
                title = strings.newSeasonsTitle ?: "New seasons",
                items = state.newSeasons,
                onItemClick = { onAnimeClick(it.activeSlug) },
                showScore = showScore,
                showViewMore = false,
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
                    model = if (img.startsWith("http")) img else com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(img),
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
                                    .background(MizukiPlayerTokens.Amber.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                                    .border(0.5.dp, MizukiPlayerTokens.Amber.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Filled.Star, null, tint = MizukiPlayerTokens.AmberSoft, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    String.format("%.1f", item.malScore),
                                    color = MizukiPlayerTokens.AmberSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        val meta = listOfNotNull(
                            item.year?.toString(),
                            item.status.takeIf { it.isNotBlank() }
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
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch", fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .mizukiGlass(shape = RoundedCornerShape(999.dp))
                                .clickable { onAnimeClick(item) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Filled.Info, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Details", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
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
                    .padding(end = 20.dp, bottom = 92.dp)
                    .mizukiGlass(shape = RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(items.size) { i ->
                    val active = i == pagerState.currentPage
                    Box(
                        Modifier
                            .size(width = if (active) 16.dp else 5.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(if (active) MizukiPlayerTokens.Amber else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MizukiSeeAllPill(onClick: () -> Unit) {
    Row(
        Modifier
            .mizukiGlass(shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("See All", color = AppColors.text.copy(alpha = 0.92f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MizukiPlayerTokens.Amber,
            modifier = Modifier.size(12.dp),
        )
    }
}

@Composable
private fun MinimalisticSectionHeader(title: String, onMore: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(MizukiPlayerTokens.AmberSoft, MizukiPlayerTokens.Amber)))
            )
            Text(
                title,
                color = AppColors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            )
        }
        if (onMore != null) MizukiSeeAllPill(onMore)
    }
}

@Composable
private fun MinimalisticContinueRow(
    items: List<ContinueWatchingItem>,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onRemove: (ContinueWatchingItem) -> Unit,
) {
    ContinueWatchingRow(items = items, onWatchClick = onWatchClick, onRemove = onRemove)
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
                    val poster = if (item.imageUrl.startsWith("http")) item.imageUrl else com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(item.imageUrl)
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
private fun DownloadCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
    badgeColor: Color = MizukiPlayerTokens.Amber,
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
            .border(1.5.dp, AppColors.background, CircleShape)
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
    badgeColor: Color = MizukiPlayerTokens.Amber,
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
internal fun MobileTopBar(
    avatarUrl: String?,
    avatarFrameUrl: String? = null,
    avatarOuterFrameUrl: String? = null,
    insightsEntryEnabled: Boolean = false,
    onOpenInsights: () -> Unit = {},
    onDownloadClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLiveChatClick: () -> Unit,
    onSearchClick: () -> Unit = {},
    onAnnouncementsClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onW2gClick: () -> Unit = {},
    chatUnreadCount: Int = 0,
    announcementUnreadCount: Int = 0,
    notificationItems: List<NotificationPreview> = emptyList(),
    useQuickActionMenu: Boolean = true,
    hazeState: HazeState,
    /** 0 = fully clear over hero (no black strip); 1 = fully opaque frosted chrome. */
    scrimProgress: Float = 1f,
    onExit: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var quickMenuExpanded by remember { mutableStateOf(false) }
    var notificationsExpanded by remember { mutableStateOf(false) }
    val notificationPreview = notificationItems.take(12)
    val notificationCategories = listOf("Community", "Anime", "Team")
    var selectedNotificationCategory by rememberSaveable { mutableStateOf("Community") }
    val downloadTasks by DownloadManager.tasks.collectAsState()
    val finishedDownloadCount = remember(downloadTasks) {
        DownloadManager.countFinishedDownloads(downloadTasks)
    }
    val p = scrimProgress.coerceIn(0f, 1f)

    // Apple-style: translucent frosted surface that fades in as you scroll
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (p > 0.05f) {
                    Modifier
                        .background(Color.Black.copy(alpha = 0.60f * p))
                        .hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                tints = listOf(HazeTint(Color(0xFF0A0B0F).copy(alpha = 0.70f * p))),
                                blurRadius = 52.dp,
                                noiseFactor = 0.012f,
                            )
                        )
                } else Modifier
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // ── Brand Logo (left) ──────────────────────────────────────────
            androidx.compose.foundation.Image(
                painter = painterResource(Res.drawable.logo_txt),
                contentDescription = "Mizuki",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .height(20.dp)
                    .graphicsLayer { alpha = 0.90f + 0.10f * p },
            )

            // ── Action Icons (right) ───────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Mizuki Wrapped (only while the server enables it)
                if (insightsEntryEnabled) {
                    AppleNavIcon(
                        icon = Icons.Default.Insights,
                        contentDescription = "Mizuki Wrapped",
                        onClick = onOpenInsights,
                    )
                }

                // Search
                AppleNavIcon(
                    icon = Icons.Default.Search,
                    contentDescription = "Search",
                    onClick = onSearchClick,
                )

                // Notifications
                Box(contentAlignment = Alignment.TopEnd) {
                    AppleNavIcon(
                        icon = Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        isActive = notificationsExpanded,
                        onClick = { notificationsExpanded = !notificationsExpanded },
                    )
                    if (announcementUnreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF453A))
                        )
                    }
                }

                // Notifications dropdown
                DropdownMenu(
                    expanded = notificationsExpanded,
                    onDismissRequest = { notificationsExpanded = false },
                    offset = DpOffset(x = (-300).dp, y = 4.dp),
                    modifier = Modifier
                        .width(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.surface.copy(alpha = 0.96f))
                        .border(0.5.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                tints = listOf(HazeTint(AppColors.surface.copy(alpha = 0.80f))),
                                blurRadius = 40.dp,
                                noiseFactor = 0.01f,
                            )
                        ),
                ) {
                    NotificationsPopupContent(
                        items = notificationPreview,
                        categories = notificationCategories,
                        selectedCategory = selectedNotificationCategory,
                        onSelectCategory = { selectedNotificationCategory = it },
                        onViewAll = {
                            notificationsExpanded = false
                            onAnnouncementsClick()
                        },
                        onItemClick = { item ->
                            notificationsExpanded = false
                            item.onClick()
                        },
                    )
                }

                // Live Chat
                Box(contentAlignment = Alignment.TopEnd) {
                    AppleNavIcon(
                        icon = Icons.Default.ChatBubbleOutline,
                        contentDescription = "Community chat",
                        onClick = onLiveChatClick,
                    )
                    if (chatUnreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF453A)),
                        )
                    }
                }

                // Quick Actions / Downloads trigger
                if (useQuickActionMenu) {
                    Box(modifier = Modifier.zIndex(2f)) {
                        AppleNavIcon(
                            icon = if (quickMenuExpanded) Icons.Default.Close else Icons.Default.Menu,
                            contentDescription = if (quickMenuExpanded) "Close" else "Quick menu",
                            isActive = quickMenuExpanded,
                            onClick = { quickMenuExpanded = !quickMenuExpanded },
                        )

                        DropdownMenu(
                            expanded = quickMenuExpanded,
                            onDismissRequest = { quickMenuExpanded = false },
                            offset = DpOffset(x = (-160).dp, y = 4.dp),
                            modifier = Modifier
                                .width(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(AppColors.surface.copy(alpha = 0.96f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                .hazeEffect(
                                    state = hazeState,
                                    style = HazeStyle(
                                        tints = listOf(HazeTint(AppColors.surface.copy(alpha = 0.80f))),
                                        blurRadius = 48.dp,
                                        noiseFactor = 0.015f,
                                    )
                                ),
                        ) {
                            Column {
                                QuickMenuRow(
                                    text = "Surge AI",
                                    icon = Icons.Default.AutoAwesome,
                                    iconColor = Color(0xFF64D2FF),
                                    showDivider = true,
                                    onClick = { quickMenuExpanded = false; onAiChatClick() },
                                )
                                QuickMenuRow(
                                    text = "Surge2Gether",
                                    icon = Icons.Outlined.Group,
                                    iconColor = Color(0xFF0A84FF),
                                    showDivider = true,
                                    onClick = { quickMenuExpanded = false; onW2gClick() },
                                )
                                QuickMenuRow(
                                    text = "Games",
                                    icon = Icons.Filled.Star,
                                    iconColor = Color(0xFFFF9F0A),
                                    showDivider = true,
                                    onClick = { quickMenuExpanded = false; onGamesClick() },
                                )
                                QuickMenuRow(
                                    text = "Downloads",
                                    icon = Icons.Outlined.Download,
                                    iconColor = Color(0xFF30D158),
                                    badgeCount = finishedDownloadCount,
                                    badgeColor = MizukiPlayerTokens.Amber,
                                    showDivider = true,
                                    onClick = { quickMenuExpanded = false; onDownloadClick() },
                                )
                                QuickMenuRow(
                                    text = "Announcements",
                                    icon = Icons.Default.Notifications,
                                    iconColor = Color(0xFFFF453A),
                                    badgeCount = announcementUnreadCount,
                                    badgeColor = Color(0xFFFF3B30),
                                    showDivider = false,
                                    onClick = { quickMenuExpanded = false; onAnnouncementsClick() },
                                )
                            }
                        }
                    }
                } else {
                    // No quick menu: bare download icon
                    Box(contentAlignment = Alignment.TopEnd) {
                        AppleNavIcon(
                            icon = Icons.Outlined.Download,
                            contentDescription = "Downloads",
                            onClick = onDownloadClick,
                        )
                        if (finishedDownloadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MizukiPlayerTokens.Amber),
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))

                    // Profile Avatar
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .border(0.8.dp, Color.White.copy(alpha = 0.18f + 0.12f * p), CircleShape)
                            .clickable(onClick = onProfileClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProfileAvatar(
                            url = avatarUrl,
                            frameUrl = avatarFrameUrl,
                            outerFrameUrl = avatarOuterFrameUrl,
                            avatarSize = 32.dp,
                            contentDescription = "Profile",
                        )
                    }
            }
        }

        // Apple-style hairline bottom divider — only visible when opaque (scrolled)
        if (p > 0.15f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.08f to Color.White.copy(alpha = 0.08f * p),
                            0.92f to Color.White.copy(alpha = 0.08f * p),
                            1f to Color.Transparent,
                        )
                    )
            )
        }
    }
}

/** Apple-style minimal icon button: 40dp hit target, subtle press overlay, clean tint. */
@Composable
private fun NotificationsPopupContent(
    items: List<NotificationPreview>,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onViewAll: () -> Unit,
    onItemClick: (NotificationPreview) -> Unit,
) {
    val unreadTotal = items.count { !it.isRead }
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Notifications",
                color = AppColors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
            )
            if (unreadTotal > 0) {
                Text(
                    "$unreadTotal new",
                    color = AppColors.onAccent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MizukiPlayerTokens.Amber)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text("View all", color = MizukiPlayerTokens.Amber, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MizukiPlayerTokens.Amber, modifier = Modifier.size(12.dp))
            }
        }

        // Segmented category tabs with unread counts
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(AppColors.text.copy(alpha = 0.06f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            categories.forEach { category ->
                val selected = selectedCategory == category
                val unread = items.count { it.category == category && !it.isRead }
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) MizukiPlayerTokens.Amber else Color.Transparent)
                        .clickable { onSelectCategory(category) }
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        category,
                        color = if (selected) AppColors.onAccent else AppColors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    if (unread > 0) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (selected) AppColors.onAccent else Color(0xFFFF453A))
                        )
                    }
                }
            }
        }

        // Items
        val selectedItems = items.filter { it.category == selectedCategory }.take(6)
        Column(
            Modifier
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (selectedItems.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(AppColors.text.copy(alpha = 0.06f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Notifications, null, tint = AppColors.textDim, modifier = Modifier.size(22.dp))
                    }
                    Text("You're all caught up", color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Nothing new in $selectedCategory", color = AppColors.textMuted, fontSize = 11.5.sp)
                }
            } else selectedItems.forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (item.isRead) AppColors.text.copy(alpha = 0.03f)
                            else MizukiPlayerTokens.Amber.copy(alpha = 0.10f)
                        )
                        .border(
                            0.5.dp,
                            if (item.isRead) AppColors.text.copy(alpha = 0.06f) else MizukiPlayerTokens.Amber.copy(alpha = 0.30f),
                            RoundedCornerShape(14.dp),
                        )
                        .clickable { onItemClick(item) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val img = item.imageUrl?.takeIf { it.isNotBlank() }
                    Box(
                        Modifier
                            .size(width = 40.dp, height = 54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (img != null) {
                            AsyncImage(
                                model = img,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(Icons.Default.Notifications, null, tint = AppColors.textDim, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                item.title.ifBlank { "Notification" },
                                color = AppColors.text.copy(alpha = if (item.isRead) 0.75f else 1f),
                                fontSize = 13.sp,
                                fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (!item.isRead) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(MizukiPlayerTokens.Amber))
                            }
                        }
                        Text(
                            item.body,
                            color = AppColors.textMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleNavIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(
        targetValue = when {
            isActive -> 0.12f
            isPressed || isHovered -> 0.08f
            else -> 0f
        },
        animationSpec = tween(160),
        label = "nav_icon_bg",
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else if (isPressed || isHovered) 0.95f else 0.75f,
        animationSpec = tween(160),
        label = "nav_icon_alpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "nav_icon_scale",
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = bgAlpha))
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = (if (isActive) AppColors.accent else Color.White).copy(alpha = iconAlpha),
            modifier = Modifier.size(20.dp),
        )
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
    badgeColor: Color = MizukiPlayerTokens.Amber,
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
                    if (hovered) AppColors.text.copy(alpha = 0.08f)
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
                    color = AppColors.text,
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
                    .background(AppColors.text.copy(alpha = 0.10f))
            )
        }
    }
}

// Keep old QuickMenuItem for compatibility
@Composable
private fun QuickMenuItem(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Brush = Brush.linearGradient(listOf(AppColors.text.copy(alpha = 0.14f), AppColors.text.copy(alpha = 0.08f))),
    badgeCount: Int = 0,
    badgeColor: Color = MizukiPlayerTokens.Amber,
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
            .background(AppColors.text.copy(alpha = bgAlpha))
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
                    .border(0.5.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.text,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = text,
                color = AppColors.text.copy(alpha = 0.95f),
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
    if (liquidGlass && !isAndroidTvPlatform) {
        LiquidGlassBottomBar(
            selectedTab = selectedTab,
            onTabSelect = onTabSelect,
            hazeState = hazeState,
            modifier = modifier
        )
        return
    }

    // Mizuki-spec floating dock (previously built but never wired in — see FloatingDock.kt).
    val downloadTasks by DownloadManager.tasks.collectAsState()
    val activeDownloadCount = remember(downloadTasks) {
        downloadTasks.count { it.status != "Finished" && it.status != "Failed" }
    }
    val dockItems = remember(selectedTab, activeDownloadCount) {
        listOf(
            FloatingDockItem(
                key = "home",
                label = "Home",
                icon = Icons.Outlined.Home,
                selected = selectedTab == AnisugTab.Home,
                onClick = { onTabSelect(AnisugTab.Home) },
            ),
            FloatingDockItem(
                key = "search",
                label = "Search",
                icon = Icons.Default.Search,
                selected = selectedTab == AnisugTab.Search,
                onClick = { onTabSelect(AnisugTab.Search) },
            ),
            FloatingDockItem(
                key = "watchlist",
                label = "Watchlist",
                icon = Icons.Outlined.Bookmarks,
                selected = selectedTab == AnisugTab.Bookmarks,
                onClick = { onTabSelect(AnisugTab.Bookmarks) },
            ),
            FloatingDockItem(
                key = "schedule",
                label = "Schedule",
                icon = Icons.Outlined.CalendarToday,
                selected = selectedTab == AnisugTab.Calendar,
                onClick = { onTabSelect(AnisugTab.Calendar) },
            ),
            FloatingDockItem(
                key = "downloads",
                label = "Downloads",
                icon = Icons.Outlined.Download,
                selected = selectedTab == AnisugTab.Downloads,
                badgeCount = activeDownloadCount,
                onClick = { onTabSelect(AnisugTab.Downloads) },
            ),
            FloatingDockItem(
                key = "settings",
                label = "Settings",
                icon = Icons.Outlined.Settings,
                selected = selectedTab == AnisugTab.Settings,
                onClick = { onTabSelect(AnisugTab.Settings) },
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) { /* Consume clicks to prevent pass-through */ }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        FloatingDock(
            items = dockItems,
            hazeState = hazeState,
        )
    }
}

@Composable
private fun NormalAnisugBottomBar(
    selectedTab: AnisugTab,
    onTabSelect: (AnisugTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val downloadTasks by DownloadManager.tasks.collectAsState()
    val activeDownloadCount = remember(downloadTasks) {
        downloadTasks.count { it.status != "Finished" && it.status != "Failed" }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MizukiPlayerTokens.OledBlack)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    tints = listOf(HazeTint(AppColors.surface.copy(alpha = 0.75f))),
                    blurRadius = 40.dp,
                    noiseFactor = 0.02f,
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
                    0.15f to AppColors.text.copy(alpha = 0.08f),
                    0.85f to AppColors.text.copy(alpha = 0.08f),
                    1f to Color.Transparent
                )
            )
        )
        val barTabs = remember {
            listOf(
                Triple(AnisugTab.Home, Icons.Outlined.Home, "Home"),
                Triple(AnisugTab.Search, Icons.Default.Search, "Search"),
                Triple(AnisugTab.Bookmarks, Icons.Outlined.Bookmarks, "Watchlist"),
                Triple(AnisugTab.Calendar, Icons.Outlined.CalendarToday, "Schedule"),
                Triple(AnisugTab.Downloads, Icons.Outlined.Download, "Downloads"),
                Triple(AnisugTab.Settings, Icons.Outlined.Settings, "Settings"),
            )
        }
        val focusRequesters = remember { List(barTabs.size) { FocusRequester() } }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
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
                    badgeCount = if (tab == AnisugTab.Downloads) activeDownloadCount else 0,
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
    badgeCount: Int = 0,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) MizukiPlayerTokens.Amber else AppColors.textMuted,
        animationSpec = tween(220)
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MizukiPlayerTokens.Amber.copy(alpha = 0.14f) else Color.Transparent,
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
        Box {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            if (badgeCount > 0) {
                DownloadCountBadge(
                    count = badgeCount,
                    badgeColor = Color(0xFFE50914),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp),
                )
            }
        }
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


// ── Utility ────────────────────────────────────────────────────────────────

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
                        compact = state.continueWatching.isNotEmpty(),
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
            item(key = "neo-trending-row") {
                TopRankedAnimeSection(
                    title = "Trending This Week",
                    items = state.trendingWeek,
                    onItemClick = { onAnimeClick(it.activeSlug) },
                    showScore = showScore,
                )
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
    compact: Boolean = false,
    onWatch: () -> Unit,
    onInfo: () -> Unit
) {
    val img = item.bannerUrl?.takeIf { it.isNotBlank() } ?: item.imageUrl.takeIf { it.isNotBlank() } ?: ""
    val model = if (img.isBlank()) null else if (img.startsWith("http")) img else com.r3ap3redit.anisurgex.data.services.ProjectRMirrors.posterUrl(img)

    // Inset artwork card with a floating glass info panel (distinct from the full-bleed hero layouts).
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 84.dp, start = 16.dp, end = 16.dp)
            .height(if (compact) 300.dp else 400.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(BorderStroke(1.dp, MizukiPlayerTokens.Border), RoundedCornerShape(28.dp))
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = item.resolveDisplayTitle(),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize().background(AppColors.surfaceVariant))
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(0.7f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
                .fillMaxWidth()
                .mizukiGlass(shape = RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text(
                item.resolveDisplayTitle(),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 28.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                item.malScore?.takeIf { it > 0 }?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(MizukiPlayerTokens.Amber.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                            .border(0.5.dp, MizukiPlayerTokens.Amber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Icon(Icons.Filled.Star, null, tint = MizukiPlayerTokens.AmberSoft, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(formatFloat(it.toDouble(), 1), color = MizukiPlayerTokens.AmberSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    listOfNotNull(item.year?.toString(), item.status).joinToString(" • "),
                    color = Color.White.copy(0.75f),
                    fontSize = 12.5.sp
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onWatch,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MizukiPlayerTokens.Amber, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", fontWeight = FontWeight.Black)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(BorderStroke(1.dp, MizukiPlayerTokens.BorderBright), RoundedCornerShape(14.dp))
                        .clickable(onClick = onInfo),
                ) {
                    Icon(Icons.Filled.Info, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("More Info", color = Color.White, fontWeight = FontWeight.SemiBold)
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
        Column {
            Box(
                Modifier
                    .width(28.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.horizontalGradient(listOf(MizukiPlayerTokens.Amber, MizukiPlayerTokens.AmberSoft)))
            )
            Spacer(Modifier.height(6.dp))
            Text(title, color = AppColors.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
        }
        if (onMore != null) MizukiSeeAllPill(onMore)
    }
}
