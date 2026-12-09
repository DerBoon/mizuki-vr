package com.r3ap3redit.anisurgex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.r3ap3redit.anisurgex.navigation.Screen
import com.r3ap3redit.anisurgex.navigation.NotificationLaunch
import com.r3ap3redit.anisurgex.navigation.PendingDeepLinkHolder
import com.r3ap3redit.anisurgex.navigation.ResolvedDeepLink
import com.r3ap3redit.anisurgex.navigation.resolveDeepLink
import com.r3ap3redit.anisurgex.navigation.resolveDeepLinkUrl
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.screens.auth.AuthScreen
import com.r3ap3redit.anisurgex.screens.auth.AuthViewModel
import com.r3ap3redit.anisurgex.screens.splash.SplashScreen
import com.r3ap3redit.anisurgex.screens.splash.SplashViewModel
import com.r3ap3redit.anisurgex.screens.splash.SplashDestination
import com.r3ap3redit.anisurgex.screens.home.HomeScreen
import com.r3ap3redit.anisurgex.screens.home.NotificationPreview
import com.r3ap3redit.anisurgex.screens.home.HomeViewModel
import com.r3ap3redit.anisurgex.screens.home.ContinueWatchingScreen
import com.r3ap3redit.anisurgex.screens.chat.LiveChatScreen
import com.r3ap3redit.anisurgex.screens.chat.LiveChatViewModel
import com.r3ap3redit.anisurgex.screens.announcements.AnnouncementsScreen
import com.r3ap3redit.anisurgex.screens.announcements.AnnouncementsViewModel
import com.r3ap3redit.anisurgex.screens.w2g.W2gRoomListScreen
import com.r3ap3redit.anisurgex.screens.w2g.W2gPlayerScreen
import com.r3ap3redit.anisurgex.screens.w2g.W2gViewModel
import com.r3ap3redit.anisurgex.screens.games.GamesScreen
import com.r3ap3redit.anisurgex.screens.games.GamesViewModel
import com.r3ap3redit.anisurgex.screens.aichat.AiChatScreen
import com.r3ap3redit.anisurgex.screens.aichat.AiChatViewModel
import com.r3ap3redit.anisurgex.screens.search.SearchScreen
import com.r3ap3redit.anisurgex.screens.search.SearchViewModel
import com.r3ap3redit.anisurgex.screens.search.KUUDERE_GENRES
import com.r3ap3redit.anisurgex.screens.info.AnimeInfoScreen
import com.r3ap3redit.anisurgex.screens.info.AnimeInfoViewModel
import com.r3ap3redit.anisurgex.screens.watch.WatchScreen
import com.r3ap3redit.anisurgex.data.models.ChatExtensionShare
import com.r3ap3redit.anisurgex.utils.Uri
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.screens.watch.WatchViewModel
import com.r3ap3redit.anisurgex.screens.watchlist.WatchlistViewModel
import com.r3ap3redit.anisurgex.screens.schedule.ScheduleViewModel
import com.r3ap3redit.anisurgex.screens.settings.SettingsScreen
import com.r3ap3redit.anisurgex.screens.settings.SettingsTab
import com.r3ap3redit.anisurgex.screens.settings.SettingsViewModel
import com.r3ap3redit.anisurgex.screens.settings.LevelUpOverlay
import com.r3ap3redit.anisurgex.screens.settings.LevelUpTrigger
import com.r3ap3redit.anisurgex.screens.settings.layout.LayoutEditorScreen
import com.r3ap3redit.anisurgex.screens.latest.LatestEpisodesScreen
import com.r3ap3redit.anisurgex.screens.latest.LatestViewModel
import com.r3ap3redit.anisurgex.screens.newonapp.NewOnAppScreen
import com.r3ap3redit.anisurgex.screens.newonapp.NewOnAppViewModel
import com.r3ap3redit.anisurgex.screens.tv.TvAppShell
import com.r3ap3redit.anisurgex.theme.AnisugTheme
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.theme.AppThemeId
import com.r3ap3redit.anisurgex.theme.AppUiStyle
import com.r3ap3redit.anisurgex.theme.applyUiStyleMetrics
import androidx.navigation.NamedNavArgument
import androidx.navigation.navArgument
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import com.r3ap3redit.anisurgex.screens.update.UpdateScreen
import com.r3ap3redit.anisurgex.screens.whatsnew.WhatsNewScreen
import com.r3ap3redit.anisurgex.platform.AppBuildNumber
import com.r3ap3redit.anisurgex.screens.update.UpdateViewModel
import com.r3ap3redit.anisurgex.platform.AppLockController
import com.r3ap3redit.anisurgex.platform.BiometricLock
import com.r3ap3redit.anisurgex.platform.DesktopTitleBar
import com.r3ap3redit.anisurgex.platform.LocalDesktopFixedChromeActive
import com.r3ap3redit.anisurgex.platform.LockScreenOrientation
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.ui.ConfirmDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.savedstate.SavedState
import androidx.savedstate.read
import com.r3ap3redit.anisurgex.navigation.NavigationForwardStack
import com.r3ap3redit.anisurgex.navigation.fillNavigationRoute
import com.r3ap3redit.anisurgex.platform.AppBackDispatcher
import com.r3ap3redit.anisurgex.platform.DesktopMouseNav
import com.r3ap3redit.anisurgex.platform.LocalAppBackDispatcher
import com.r3ap3redit.anisurgex.platform.PlatformNavigationInput
import com.r3ap3redit.anisurgex.platform.PlatformNavigationRoot
import com.r3ap3redit.anisurgex.ui.directionalNavigation
import androidx.compose.ui.platform.LocalUriHandler
import com.r3ap3redit.anisurgex.i18n.AppLocale
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.i18n.LocalPreferRomajiAnimeTitles
import com.r3ap3redit.anisurgex.i18n.appStringsFor
import com.r3ap3redit.anisurgex.screens.profiles.ViewingInsightsDialog
import com.r3ap3redit.anisurgex.screens.profiles.HandoffReceiver
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel


/** Compat helper: reads a String from the new KMP SavedState arguments type. */
private fun SavedState?.str(key: String): String? =
    try {
        this?.read { if (contains(key)) getString(key) else null }
    } catch (_: Exception) {
        null
    }

private fun deepLinkLog(message: String) {
    println("[AnisurgeDeepLink] $message")
}

private fun openChatFromNotification(
    messageId: String?,
    liveChatVm: LiveChatViewModel,
    navController: androidx.navigation.NavHostController,
) {
    deepLinkLog("navigate chat messageId=$messageId")
    // Set the target before navigation. Chat startup immediately refreshes its history,
    // so setting it after navigate can race with the first composition on cold start.
    if (!messageId.isNullOrBlank()) {
        liveChatVm.requestHighlightMessage(messageId)
    }
    navController.navigate(Screen.LiveChat.route) { launchSingleTop = true }
}

private fun settingsTabFromKey(key: String?): SettingsTab? = when (key?.lowercase()) {
    "profile" -> SettingsTab.Profile
    "preferences" -> SettingsTab.Preferences
    "storage" -> SettingsTab.Storage
    "appearance" -> SettingsTab.Appearance
    "sync" -> SettingsTab.Sync
    "backup" -> SettingsTab.Backup
    "discord" -> SettingsTab.Discord
    "community" -> SettingsTab.Community
    "servers" -> SettingsTab.Servers
    "status" -> SettingsTab.Status
    "extensions", "extension" -> SettingsTab.Extensions
    "notifications" -> SettingsTab.Notifications
    "sessions", "session" -> SettingsTab.Sessions
    "security", "2fa", "totp", "applock", "app-lock", "app_lock" -> SettingsTab.Security
    "shop", "store", "stickers", "sticker" -> SettingsTab.Shop
    "berries", "coins" -> SettingsTab.Berries
    "level", "xp" -> SettingsTab.Level
    "developer", "dev", "debug" -> SettingsTab.Developer
    else -> null
}

private fun homeRouteForDeepLink(target: ResolvedDeepLink.HomeTab): String =
    Screen.Home(
        startTab = target.tab,
        startOnDownloads = target.downloads || target.tab.equals("Downloads", ignoreCase = true),
        startSettingsTab = target.settingsTab,
    ).route

private fun applyResolvedDeepLink(
    target: ResolvedDeepLink,
    navController: androidx.navigation.NavHostController,
    liveChatVm: LiveChatViewModel,
    onDialog: (NotificationLaunch) -> Unit,
    onExtensionInstall: (String) -> Unit,
) {
    when (target) {
        is ResolvedDeepLink.Watch -> {
            val dest = Screen.Watch(
                target.animeId,
                target.episodeNumber,
                server = target.server,
                lang = target.lang,
            ).route
            deepLinkLog("navigate watch $dest")
            navController.navigate(dest) { launchSingleTop = true }
        }
        is ResolvedDeepLink.Info -> {
            val dest = Screen.Info(target.animeId).route
            deepLinkLog("navigate info $dest")
            navController.navigate(dest) { launchSingleTop = true }
        }
        is ResolvedDeepLink.Chat -> openChatFromNotification(target.messageId, liveChatVm, navController)
        is ResolvedDeepLink.HomeTab -> {
            val dest = homeRouteForDeepLink(target)
            deepLinkLog("navigate home tab=${target.tab} settings=${target.settingsTab} → $dest")
            navController.navigate(dest) { launchSingleTop = true }
        }
        ResolvedDeepLink.Announcements -> {
            deepLinkLog("navigate announcements")
            navController.navigate(Screen.Announcements.route) { launchSingleTop = true }
        }
        ResolvedDeepLink.Games -> {
            deepLinkLog("navigate games")
            navController.navigate(Screen.Games.route) { launchSingleTop = true }
        }
        ResolvedDeepLink.AiChat -> {
            deepLinkLog("navigate ai-chat")
            navController.navigate(Screen.AiChat.route) { launchSingleTop = true }
        }
        ResolvedDeepLink.W2gList -> {
            deepLinkLog("navigate w2g list")
            navController.navigate(Screen.W2gRoomList.route) { launchSingleTop = true }
        }
        is ResolvedDeepLink.W2gRoom -> {
            deepLinkLog("navigate w2g room ${target.inviteCode}")
            navController.navigate(Screen.W2gRoom.route(target.inviteCode)) { launchSingleTop = true }
        }
        ResolvedDeepLink.Latest -> {
            deepLinkLog("navigate latest")
            navController.navigate(Screen.Latest.route) { launchSingleTop = true }
        }
        ResolvedDeepLink.NewOnApp -> {
            deepLinkLog("navigate new-on-app")
            navController.navigate(Screen.NewOnApp.route) { launchSingleTop = true }
        }
        ResolvedDeepLink.ContinueWatching -> {
            deepLinkLog("navigate continue-watching")
            navController.navigate(Screen.ContinueWatching.route) { launchSingleTop = true }
        }
        ResolvedDeepLink.HomeLayout -> {
            deepLinkLog("navigate home-layout")
            navController.navigate(Screen.HomeLayout.route) { launchSingleTop = true }
        }
        is ResolvedDeepLink.ExtensionInstall -> {
            deepLinkLog("extension install ${target.rawUrl}")
            onExtensionInstall(target.rawUrl)
        }
        is ResolvedDeepLink.Dialog -> {
            deepLinkLog("show notification dialog type=${target.launch.type}")
            onDialog(target.launch)
        }
        ResolvedDeepLink.None -> deepLinkLog("resolved none — stay put")
    }
}

private val smoothModalEnter = fadeIn(tween(280, easing = FastOutSlowInEasing)) +
    slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 6 } +
    scaleIn(initialScale = 0.96f, animationSpec = tween(300, easing = FastOutSlowInEasing))

private val smoothModalExit = fadeOut(tween(180, easing = FastOutLinearInEasing)) +
    slideOutVertically(tween(200, easing = FastOutLinearInEasing)) { it / 8 } +
    scaleOut(targetScale = 0.96f, animationSpec = tween(200, easing = FastOutLinearInEasing))

private val smoothModalPopEnter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
    scaleIn(initialScale = 0.96f, animationSpec = tween(240, easing = FastOutSlowInEasing))

private val smoothModalPopExit = fadeOut(tween(180, easing = FastOutLinearInEasing)) +
    slideOutVertically(tween(220, easing = FastOutLinearInEasing)) { it / 6 } +
    scaleOut(targetScale = 0.96f, animationSpec = tween(220, easing = FastOutLinearInEasing))

private val smoothHorizontalEnter = fadeIn(tween(280, easing = FastOutSlowInEasing)) +
    slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 4 } +
    scaleIn(initialScale = 0.97f, animationSpec = tween(300, easing = FastOutSlowInEasing))

private val smoothHorizontalExit = fadeOut(tween(180, easing = FastOutLinearInEasing)) +
    slideOutHorizontally(tween(200, easing = FastOutLinearInEasing)) { -it / 6 } +
    scaleOut(targetScale = 0.97f, animationSpec = tween(200, easing = FastOutLinearInEasing))

private val smoothHorizontalPopEnter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 6 } +
    scaleIn(initialScale = 0.97f, animationSpec = tween(260, easing = FastOutSlowInEasing))

private val smoothHorizontalPopExit = fadeOut(tween(180, easing = FastOutLinearInEasing)) +
    slideOutHorizontally(tween(220, easing = FastOutLinearInEasing)) { it / 4 } +
    scaleOut(targetScale = 0.97f, animationSpec = tween(220, easing = FastOutLinearInEasing))

@Composable
fun App(
    /**
     * When true (deep link / notification / warm onNewIntent / rotation), start on
     * home and do **not** play the splash video — deep link target applies after auth.
     */
    skipSplash: Boolean = false,
    notificationLaunch: NotificationLaunch? = null,
    onNotificationLaunchConsumed: () -> Unit = {},
    onAppExit: () -> Unit = {},
) {
    val backDispatcher = remember { AppBackDispatcher() }
    CompositionLocalProvider(LocalAppBackDispatcher provides backDispatcher) {
    PlatformNavigationRoot {
    val themeId by AppComponent.settingsStore.themeIdFlow.collectAsState(initial = "default")
    val uiStyleId by AppComponent.settingsStore.uiStyleFlow.collectAsState(initial = "anisurge")
    // Side effect, not composition work — writing global metrics during composition
    // recomputes them on every pass.
    SideEffect { applyUiStyleMetrics(AppUiStyle.fromId(uiStyleId)) }
    AnisugTheme(themeId = AppThemeId.fromId(themeId)) {
        val navController = rememberNavController()
        val viewingFeatureState by AppComponent.viewingFeaturesService.features.collectAsState()
        var showInsights by remember { mutableStateOf(false) }
        val splashVm = remember {
            SplashViewModel(
                AppComponent.authService,
                AppComponent.updateService,
                AppComponent.homeService,
                AppComponent.analyticsPingService,
            )
        }
        val authVm = remember { AuthViewModel(AppComponent.authService, AppComponent.settingsStore) }
        val homeVm = remember {
            HomeViewModel(
                AppComponent.homeService,
                AppComponent.authService,
                AppComponent.watchlistService,
                AppComponent.sessionStore,
                AppComponent.librarySyncService,
                AppComponent.settingsStore,
                AppComponent.searchService,
            )
        }
        DisposableEffect(homeVm) { onDispose { homeVm.dispose() } }
        val searchVm = remember {
            SearchViewModel(AppComponent.searchService, AppComponent.settingsStore)
        }
        val infoVm = remember {
            AnimeInfoViewModel(
                AppComponent.infoService,
                AppComponent.watchlistService,
                AppComponent.homeService,
                AppComponent.extensionManager,
                AppComponent.settingsStore,
            )
        }
        val watchVm = remember {
            WatchViewModel(
                AppComponent.infoService,
                AppComponent.homeService,
                AppComponent.watchlistService,
                AppComponent.settingsStore,
                AppComponent.settingsService,
                AppComponent.serverRepository,
                AppComponent.extensionManager,
                AppComponent.aniskipService,
                AppComponent.anizipService,
                AppComponent.syncManager,
                AppComponent.trackingService,
            )
        }
        val watchlistVm = remember { WatchlistViewModel() }
        DisposableEffect(watchlistVm) { onDispose { watchlistVm.clear(); watchlistVm.viewModelScope.cancel() } }
        val scheduleVm = remember {
            ScheduleViewModel(AppComponent.scheduleService, AppComponent.watchlistService)
        }
        val settingsVm = remember {
            SettingsViewModel(
                AppComponent.settingsService,
                AppComponent.settingsStore,
                AppComponent.serverRepository,
                AppComponent.authService,
                AppComponent.trackingService,
                AppComponent.watchlistService,
                AppComponent.communityService,
                AppComponent.watchHistorySyncService,
                AppComponent.malAnilistIdCache,
                AppComponent.integrationsSyncService,
                AppComponent.bffMeService,
                AppComponent.bffShopService,
                AppComponent.stickerService,
                AppComponent.bffRewardsService,
                AppComponent.notificationService,
                AppComponent.autoTrackingSyncService,
                AppComponent.levelService,
            )
        }
        val latestVm = remember { LatestViewModel(AppComponent.latestService) }
        val newOnAppVm = remember { NewOnAppViewModel(AppComponent.newOnAppService) }
        val updateVm = remember { UpdateViewModel(AppComponent.updateService) }
        val liveChatVm = remember {
            LiveChatViewModel(
                AppComponent.chatService,
                AppComponent.authService,
                AppComponent.searchService,
                AppComponent.stickerService,
            )
        }
        val announcementsVm = remember {
            AnnouncementsViewModel(
                AppComponent.announcementService,
                AppComponent.chatService,
                AppComponent.homeService,
                AppComponent.authService,
                AppComponent.settingsStore,
                AppComponent.notificationService,
                AppComponent.watchlistService,
            )
        }
        val gamesVm = remember { GamesViewModel() }
        val aiChatVm = remember { AiChatViewModel() }
        val w2gVm = remember {
            W2gViewModel(
                AppComponent.sessionStore,
                AppComponent.w2gRoomService,
                AppComponent.searchService,
                AppComponent.serverRepository,
                AppComponent.infoService,
                AppComponent.stickerService,
            )
        }
        DisposableEffect(searchVm, infoVm, watchVm, settingsVm, liveChatVm, announcementsVm, gamesVm, aiChatVm, w2gVm) {
            onDispose {
                w2gVm.disconnect()
                listOf(searchVm, infoVm, watchVm, settingsVm, liveChatVm, announcementsVm, gamesVm, aiChatVm, w2gVm)
                    .forEach { it.viewModelScope.cancel() }
            }
        }
        DisposableEffect(scheduleVm) { onDispose { scheduleVm.dispose() } }
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentNavRoute = navBackStackEntry?.destination?.route.orEmpty()
        val isWatchScreen = currentNavRoute.startsWith("watch/")

        val desktopForwardStack = remember { NavigationForwardStack<String>() }
        val navigatingHistory = remember { mutableStateOf(false) }
        DisposableEffect(navController) {
            val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, _, _ ->
                if (!navigatingHistory.value) desktopForwardStack.clear()
            }
            navController.addOnDestinationChangedListener(listener)
            onDispose { navController.removeOnDestinationChangedListener(listener) }
        }

        fun popWithHistory(): Boolean {
            if (navController.previousBackStackEntry == null) return false
            val entry = navController.currentBackStackEntry
            val route = entry?.destination?.route
            val snapshot = if (isDesktopPlatform && route != null &&
                route != Screen.Auth.route && route != Screen.Splash.route &&
                !route.startsWith("update") && !route.startsWith("whats-new")
            ) {
                fillNavigationRoute(route) { name -> entry.arguments.str(name) }
            } else {
                null
            }
            navigatingHistory.value = true
            return try {
                val popped = navController.popBackStack()
                desktopForwardStack.recordPop(snapshot, popped)
                popped
            } finally {
                navigatingHistory.value = false
            }
        }

        // Player surfaces draw their own flat −□×; hide the global fixed chrome there.
        val showDesktopWindowChrome = !isWatchScreen && !currentNavRoute.startsWith("w2g-room/")
        val updateState by updateVm.state.collectAsState()
        // "What's New" reveal: -1 = not loaded yet (never trigger), 0 = fresh install (never
        // recorded — silently adopt the current build, no reveal), 1..<current = a real prior
        // build, i.e. this app was just updated.
        val lastSeenAppBuild by AppComponent.settingsStore.lastSeenAppBuildFlow.collectAsState(initial = -1)
        LaunchedEffect(lastSeenAppBuild) {
            if (lastSeenAppBuild == 0) {
                AppComponent.settingsStore.setLastSeenAppBuild(AppBuildNumber)
            }
        }
        val shouldShowWhatsNew = lastSeenAppBuild in 1 until AppBuildNumber
        val authState by AppComponent.authService.authState.collectAsState()
        val notificationsEnabled by AppComponent.settingsStore.notificationsEnabledFlow.collectAsState(initial = true)
        val notificationsNewEpisodes by AppComponent.settingsStore.notificationsNewEpisodeFlow.collectAsState(initial = true)
        val notificationReminderMinutes by AppComponent.settingsStore.notificationReminderMinutesFlow.collectAsState(
            initial = 0
        )
        val currentUserProfile = (authState as? SessionCheckResult.Valid)?.user
        val announcementsState by announcementsVm.uiState.collectAsState()
        val notificationUnreadCount = announcementsState.announcements.count { !it.read } +
            announcementsState.animeReleases.count { !it.isRead } +
            announcementsState.communityMentions.count { !it.isRead }

        LaunchedEffect(
            authState is SessionCheckResult.Valid,
            notificationsEnabled,
            notificationsNewEpisodes,
            notificationReminderMinutes,
        ) {
            if (authState is SessionCheckResult.Valid) {
                // Defer non-critical work so first home frame is not fighting chat/FCM/watchlist.
                kotlinx.coroutines.delay(900)
                if (notificationsEnabled) {
                    com.r3ap3redit.anisurgex.platform.startNotificationListenerService()
                } else {
                    com.r3ap3redit.anisurgex.platform.stopNotificationListenerService()
                }
                AppComponent.notificationService.ensureRegisteredOnAppOpen(
                    enabled = notificationsEnabled,
                    newEpisodes = notificationsNewEpisodes,
                    reminderMinutes = notificationReminderMinutes,
                    force = false,
                )
                kotlinx.coroutines.delay(400)
                // Chat badge warm + schedule my-list filter — after home has painted.
                liveChatVm.ensureBackgroundConnection()
                scheduleVm.refreshWatchlist()
            } else {
                com.r3ap3redit.anisurgex.platform.stopNotificationListenerService()
                scheduleVm.refreshWatchlist()
            }
        }

        fun navigateToAuthOnLogout() {
            watchlistVm.clear()
            val current = navController.currentDestination?.route
            if (current == Screen.Auth.route) return
            // Pop the entire back stack (everything up to and including the start destination)
            // then navigate to Auth fresh. Using popUpTo(0) is the most reliable cross-version way.
            navController.navigate(Screen.Auth.route) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }

        LaunchedEffect(authState) {
            if (authState is SessionCheckResult.NoSession || authState is SessionCheckResult.Expired) {
                val current = navController.currentDestination?.route
                if (current != null &&
                    current != Screen.Splash.route &&
                    current != Screen.Auth.route &&
                    !current.startsWith("update")
                ) {
                    navigateToAuthOnLogout()
                }
            } else if (authState is SessionCheckResult.Valid) {
                announcementsVm.refreshStatus()
            }
        }
        val appLocaleCode by AppComponent.settingsStore.appLocaleFlow.collectAsState(initial = AppLocale.default.code)
        // remember: appStringsFor copies a ~230-property strings object — rebuilding it
        // on every App recomposition was pure waste.
        val appStrings = remember(appLocaleCode) { appStringsFor(AppLocale.fromCode(appLocaleCode)) }
        val preferRomajiAnimeTitles by AppComponent.settingsStore.preferRomajiAnimeTitlesFlow.collectAsState(initial = false)
        val uriHandler = LocalUriHandler.current
        val pendingStandalonePlay by AppComponent.pendingStandaloneExtensionPlay.collectAsState()
        val scope = rememberCoroutineScope()

        var showExitConfirm by remember { mutableStateOf(false) }
        var homeBackAction by remember { mutableStateOf<(() -> Boolean)?>(null) }
        var homeForwardAction by remember { mutableStateOf<(() -> Boolean)?>(null) }
        var notificationDialog by remember { mutableStateOf<NotificationLaunch?>(null) }
        val handleDesktopNavigation by rememberUpdatedState<(DesktopMouseNav) -> Unit> { action ->
            val route = navController.currentDestination?.route.orEmpty()
            when {
                showExitConfirm -> if (action == DesktopMouseNav.Back) showExitConfirm = false
                notificationDialog != null -> if (action == DesktopMouseNav.Back) notificationDialog = null
                AppLockController.needsUnlock.value -> Unit
                route == Screen.Splash.route || route == Screen.Auth.route ||
                    route.startsWith("update") || route.startsWith("whats-new") -> Unit
                action == DesktopMouseNav.Back -> {
                    if (!backDispatcher.dispatch()) popWithHistory()
                }
                else -> {
                    navigatingHistory.value = true
                    val advanced = try {
                        desktopForwardStack.forward { target ->
                            navController.navigate(target) { launchSingleTop = true }
                            true
                        }
                    } finally {
                        navigatingHistory.value = false
                    }
                    if (!advanced && route.startsWith("home")) homeForwardAction?.invoke()
                }
            }
        }
        PlatformNavigationInput { handleDesktopNavigation(it) }
        LaunchedEffect(authState) {
            if (authState is SessionCheckResult.NoSession || authState is SessionCheckResult.Expired) {
                desktopForwardStack.clear()
            }
        }

        fun installExtensionFromDeeplink(raw: String) {
            val params = Uri.parseQueryParams(raw)
            val reconstructed = ChatExtensionShare(
                type = params["type"] ?: "source",
                url = params["url"] ?: "",
                name = params["name"] ?: "Extension",
                engine = params["engine"],
                iconUrl = params["iconUrl"],
                version = params["version"],
                repoUrl = params["repoUrl"],
            )
            AppComponent.triggerExtensionInstallFromShare(reconstructed)
            navController.navigate(
                Screen.Home(startTab = "Settings", startSettingsTab = "extensions").route
            ) { launchSingleTop = true }
        }

        val handleChatAction: (String) -> Unit = handleChatAction@{ raw ->
            val deeplink = raw.trim()
            val normalized = when {
                deeplink.startsWith("anisurge://", ignoreCase = true) &&
                    !deeplink.startsWith("anisurgex://", ignoreCase = true) ->
                    "anisurgex://" + deeplink.substringAfter("://")
                else -> deeplink
            }
            val target = resolveDeepLinkUrl(normalized).let { t ->
                if (t is ResolvedDeepLink.None) resolveDeepLinkUrl(deeplink) else t
            }
            if (target is ResolvedDeepLink.None) {
                if (normalized.startsWith("http", ignoreCase = true)) {
                    runCatching { uriHandler.openUri(normalized) }
                }
                return@handleChatAction
            }
            applyResolvedDeepLink(
                target = target,
                navController = navController,
                liveChatVm = liveChatVm,
                onDialog = { notificationDialog = it },
                onExtensionInstall = ::installExtensionFromDeeplink,
            )
        }

        /** Frozen at first composition — do not change when [skipSplash] flips on warm [onNewIntent]. */
        val initialSkipSplash = remember { skipSplash }

        // Handle back button - show exit confirmation only when at the root (home)
        val currentRoute = navBackStackEntry?.destination?.route
        val isAtRoot = currentRoute != null &&
                (currentRoute.startsWith("home") || currentRoute == Screen.Auth.route)

        val onHomeRoute = currentRoute?.startsWith("home") == true
        PlatformBackHandler(enabled = onHomeRoute && !showExitConfirm) {
            if (homeBackAction?.invoke() == true) return@PlatformBackHandler
            if (isAtRoot && !isDesktopPlatform) showExitConfirm = true
        }

        LaunchedEffect(skipSplash) {
            if (skipSplash) {
                homeVm.refresh(force = false)
            }
        }

        // Feed process-scoped holder (survives biometric / recomposition). Parent state can clear early.
        LaunchedEffect(notificationLaunch?.id) {
            val launch = notificationLaunch ?: return@LaunchedEffect
            deepLinkLog(
                "launch id=${launch.id} type=${launch.type} anime=${launch.animeId} ep=${launch.episodeNumber} action=${launch.actionUrl}",
            )
            PendingDeepLinkHolder.offer(launch)
            onNotificationLaunchConsumed()
        }

        val pendingDeepLink by PendingDeepLinkHolder.pending.collectAsState()
        LaunchedEffect(pendingDeepLink?.id, currentNavRoute, authState) {
            val launch = pendingDeepLink ?: return@LaunchedEffect
            if (authState !is SessionCheckResult.Valid) return@LaunchedEffect

            // App-lock remains an independent overlay and need not discard or delay the intent.
            if (AppComponent.settingsStore.getAppLockEnabled()) {
                AppLockController.ensureLockedForNewProcess()
            }

            val target = resolveDeepLink(launch)
            deepLinkLog("nav ready route=$currentNavRoute → apply type=${launch.type} resolved=$target")
            applyResolvedDeepLink(
                target = target,
                navController = navController,
                liveChatVm = liveChatVm,
                onDialog = { notificationDialog = it },
                onExtensionInstall = ::installExtensionFromDeeplink,
            )
            PendingDeepLinkHolder.clear(launch.id)
        }

        LaunchedEffect(pendingStandalonePlay, currentNavRoute, authState) {
            val play = pendingStandalonePlay ?: return@LaunchedEffect
            if (authState !is SessionCheckResult.Valid) return@LaunchedEffect
            val dest = Screen.Watch(
                animeId = "ext-standalone-${play.sourceId}",
                episodeNumber = play.episodeNumber,
                server = play.serverId,
                standaloneExtensionTitle = play.mediaTitle,
            ).route
            navController.navigate(dest) { launchSingleTop = true }
            AppComponent.clearPendingStandaloneExtensionPlay()
        }


        CompositionLocalProvider(
            LocalAppStrings provides appStrings,
            LocalPreferRomajiAnimeTitles provides preferRomajiAnimeTitles,
            LocalDesktopFixedChromeActive provides showDesktopWindowChrome,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppColors.backgroundGradient)
                    .directionalNavigation()
            ) {
                if (isDesktopPlatform && showDesktopWindowChrome) {
                    DesktopTitleBar(
                        onClose = onAppExit,
                        visible = true,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {

                if (!isWatchScreen) {
                    LockScreenOrientation(landscape = isAndroidTvPlatform)
                }

                if (showExitConfirm) {
                    ConfirmDialog(
                        title = appStrings.exitApp,
                        message = appStrings.exitAppMessage,
                        confirmLabel = appStrings.exit,
                        onConfirm = {
                            showExitConfirm = false
                            onAppExit()
                        },
                        onDismiss = { showExitConfirm = false }
                    )
                }

                notificationDialog?.let { launch ->
                    val openUrl = launch.actionUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                        ?: launch.mediaUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                    val mediaLabel = when (launch.mediaType?.lowercase()) {
                        "video" -> "Open video"
                        "audio" -> "Open audio"
                        "image" -> "Open image"
                        "link" -> "Open link"
                        else -> "Open"
                    }
                    ConfirmDialog(
                        title = launch.title,
                        message = launch.body.ifBlank { "Open this notification from Mizuki." },
                        confirmLabel = if (openUrl != null) launch.actionLabel ?: mediaLabel else "OK",
                        dismissLabel = appStrings.close,
                        isDanger = false,
                        onConfirm = {
                            openUrl?.let { uriHandler.openUri(it) }
                            notificationDialog = null
                        },
                        onDismiss = { notificationDialog = null }
                    )
                }

                val navStartDestination =
                    if (initialSkipSplash) Screen.Home().route else Screen.Splash.route
                NavHost(
                    navController = navController,
                    startDestination = navStartDestination,
                    enterTransition = {
                        fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } +
                            scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        fadeOut(tween(180, easing = FastOutLinearInEasing)) +
                            slideOutHorizontally(tween(200, easing = FastOutLinearInEasing)) { -it / 6 } +
                            scaleOut(targetScale = 0.98f, animationSpec = tween(200, easing = FastOutLinearInEasing))
                    },
                    popEnterTransition = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 6 } +
                            scaleIn(initialScale = 0.98f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        fadeOut(tween(180, easing = FastOutLinearInEasing)) +
                            slideOutHorizontally(tween(220, easing = FastOutLinearInEasing)) { it / 4 } +
                            scaleOut(targetScale = 0.98f, animationSpec = tween(220, easing = FastOutLinearInEasing))
                    },
                ) {
                    composable(Screen.Splash.route) {
                        SplashScreen(
                            viewModel = splashVm,
                            onNavigateToAuth = {
                                // Never park on Update spinner while check is still null —
                                // that made every launch feel stuck. Only force Update when known.
                                // Update (forced) takes priority over the What's New reveal if both
                                // apply this launch — WhatsNew's "seen" flag isn't set until its own
                                // Continue tap, so it simply shows on the next launch instead.
                                val targetRoute = when {
                                    updateState.isUpdateAvailable == true -> Screen.Update(Screen.Auth.route).route
                                    shouldShowWhatsNew -> Screen.WhatsNew(Screen.Auth.route).route
                                    else -> Screen.Auth.route
                                }

                                navController.navigate(targetRoute) {
                                    popUpTo(Screen.Splash.route) { inclusive = true }
                                }
                            },
                            onNavigateToHome = {
                                val nextRoute = Screen.Home().route
                                val targetRoute = when {
                                    updateState.isUpdateAvailable == true -> Screen.Update(nextRoute).route
                                    shouldShowWhatsNew -> Screen.WhatsNew(nextRoute).route
                                    else -> nextRoute
                                }

                                navController.navigate(targetRoute) {
                                    popUpTo(Screen.Splash.route) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(Screen.Auth.route) {
                        AuthScreen(
                            viewModel = authVm,
                            onLoginSuccess = {
                                homeVm.refresh(force = true)
                                watchlistVm.refresh()
                                settingsVm.refresh()
                                navController.navigate(Screen.Home().route) {
                                    popUpTo(Screen.Auth.route) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(
                        route = Screen.Home.route,
                        arguments = listOf(
                            navArgument("downloads") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("tab") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("settingsTab") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val downloadsArg = backStackEntry.arguments.str("downloads") == "true"
                        val requestedTab = backStackEntry.arguments.str("tab")
                        val requestedSettingsTab = settingsTabFromKey(backStackEntry.arguments.str("settingsTab"))
                        Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (isAndroidTvPlatform) {
                            TvAppShell(
                                homeViewModel = homeVm,
                                searchViewModel = searchVm,
                                watchlistViewModel = watchlistVm,
                                scheduleViewModel = scheduleVm,
                                onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                                onWatchClick = { id, lang, ep, server, resumeAt ->
                                    navController.navigate(
                                        Screen.Watch(
                                            id,
                                            ep,
                                            server,
                                            lang,
                                            resumeAtSeconds = resumeAt
                                        ).route
                                    )
                                },
                                onLogout = {
                                    navigateToAuthOnLogout()
                                },
                                onViewContinueWatchingMore = {
                                    navController.navigate(Screen.ContinueWatching.route)
                                },
                                onViewLatestEpisodesMore = {
                                    navController.navigate(Screen.Latest.route)
                                },
                                onViewNewOnAppMore = {
                                    navController.navigate(Screen.NewOnApp.route)
                                },
                            )
                        } else {
                            HomeScreen(
                                homeViewModel = homeVm,
                                searchViewModel = searchVm,
                                watchlistViewModel = watchlistVm,
                                scheduleViewModel = scheduleVm,
                                settingsViewModel = settingsVm,
                                onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                                onWatchClick = { id, lang, ep, server, resumeAt ->
                                    navController.navigate(
                                        Screen.Watch(
                                            id,
                                            ep,
                                            server,
                                            lang,
                                            resumeAtSeconds = resumeAt
                                        ).route
                                    )
                                },
                                onWatchOffline = { id, ep, path, title ->
                                    val resumeAt = com.r3ap3redit.anisurgex.data.services.LocalProgressStore
                                        .get(id, "ep-$ep")?.currentTime
                                    navController.navigate(
                                        Screen.Watch(
                                            id,
                                            ep,
                                            offlinePath = path,
                                            offlineTitle = title,
                                            resumeAtSeconds = resumeAt,
                                        ).route
                                    )
                                },
                                onLogout = {
                                    navigateToAuthOnLogout()
                                },
                                onExit = onAppExit,
                                onViewContinueWatchingMore = { navController.navigate(Screen.ContinueWatching.route) },
                                onViewLatestEpisodesMore = { navController.navigate(Screen.Latest.route) },
                                onViewNewOnAppMore = { navController.navigate(Screen.NewOnApp.route) },
                                onOpenLayoutEditor = { navController.navigate(Screen.HomeLayout.route) },
                                liveChatViewModel = liveChatVm,
                                onLiveChatClick = { navController.navigate(Screen.LiveChat.route) },
                                onAnnouncementsClick = { navController.navigate(Screen.Announcements.route) },
                                onW2gClick = { navController.navigate(Screen.W2gRoomList.route) },
                                onGamesClick = { navController.navigate(Screen.Games.route) },
                                onAiChatClick = { navController.navigate(Screen.AiChat.route) },
                                onLiveChatSignIn = {
                                    navController.navigate(Screen.Auth.route) {
                                        popUpTo(Screen.Home.route) { inclusive = false }
                                    }
                                },
                                onChatAction = handleChatAction,
                                announcementUnreadCount = notificationUnreadCount,
                                // remember: rebuilt list + lambdas on every recomposition otherwise.
                                notificationItems = remember(
                                    announcementsState.communityMentions,
                                    announcementsState.animeReleases,
                                    announcementsState.announcements,
                                ) {
                                    buildList {
                                    announcementsState.communityMentions.forEach { item ->
                                        add(NotificationPreview("Community", item.authorUsername, item.snippet, null, item.isRead, item.id) {
                                            announcementsVm.markCommunityRead(item.id)
                                            openChatFromNotification(item.targetMessageId, liveChatVm, navController)
                                        })
                                    }
                                    announcementsState.animeReleases.forEach { item ->
                                        add(NotificationPreview("Anime", "${item.title} — Episode ${item.episodeNumber}", item.latestEpisode ?: "New episode available", item.posterUrl, item.isRead, item.animeId) {
                                            announcementsVm.markAnimeRead(item.animeId, item.episodeNumber)
                                            navController.navigate(Screen.Watch(item.animeId, item.episodeNumber).route)
                                        })
                                    }
                                    announcementsState.announcements.forEach { item ->
                                        add(NotificationPreview("Team", item.title, item.body, item.media.imageUrl, item.read, item.id) {
                                            announcementsVm.markTeamRead(item.id)
                                            navController.navigate(Screen.Announcements.route) { launchSingleTop = true }
                                        })
                                    }
                                    }
                                },
                                startOnDownloads = downloadsArg || (splashVm.destination.value == SplashDestination.GoHomeOffline),
                                startTab = requestedTab,
                                startSettingsTab = requestedSettingsTab,
                                onHomeBackActionChange = { homeBackAction = it },
                                onHomeForwardActionChange = { homeForwardAction = it },
                                onHomeNavigation = { desktopForwardStack.clear() },
                                insightsEntryEnabled = viewingFeatureState.viewingInsightsEnabled,
                                onOpenInsights = { showInsights = true },
                            )
                        }
                        }
                        }
                    }

                    composable(
                        route = Screen.Search.route,
                        enterTransition = { smoothModalEnter },
                        exitTransition = { smoothModalExit },
                        popEnterTransition = { smoothModalPopEnter },
                        popExitTransition = { smoothModalPopExit },
                    ) {
                        SearchScreen(
                            viewModel = searchVm,
                            onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                            onBack = { popWithHistory() }
                        )
                    }

                    composable(
                        route = Screen.Info.route,
                        enterTransition = {
                            fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 3 } +
                                scaleIn(initialScale = 0.95f, animationSpec = tween(300, easing = FastOutSlowInEasing))
                        },
                        exitTransition = {
                            fadeOut(tween(180, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(180, easing = FastOutLinearInEasing))
                        },
                        popEnterTransition = {
                            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                        },
                        popExitTransition = {
                            fadeOut(tween(200, easing = FastOutLinearInEasing)) +
                                slideOutHorizontally(tween(220, easing = FastOutLinearInEasing)) { it / 3 } +
                                scaleOut(targetScale = 0.95f, animationSpec = tween(220, easing = FastOutLinearInEasing))
                        },
                    ) { backStackEntry ->
                        val animeId = backStackEntry.arguments.str("animeId") ?: ""
                        AnimeInfoScreen(
                            animeId = animeId,
                            viewModel = infoVm,
                            onBack = { popWithHistory() },
                            onWatchEpisode = { id, lang, ep ->
                                navController.navigate(
                                    Screen.Watch(
                                        id,
                                        ep,
                                        null,
                                        lang
                                    ).route
                                )
                            },
                            onDownloadsClick = {
                                navController.navigate(Screen.Home(startOnDownloads = true).route)
                            },
                            isPremiumUser = currentUserProfile?.isPremium == true,
                            onGenreClick = { genre ->
                                searchVm.clearFilters()
                                searchVm.onGenreToggle(genre)
                                searchVm.search()
                                navController.navigate(Screen.Home(startTab = "Search").route)
                            },
                            onAnimeClick = { relatedAnimeId ->
                                navController.navigate(Screen.Info(relatedAnimeId).route) {
                                    launchSingleTop = true
                                }
                            },
                            onExit = onAppExit
                        )
                    }

                    composable(
                        route = Screen.Watch.route,
                        enterTransition = {
                            fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.92f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                        },
                        exitTransition = {
                            fadeOut(animationSpec = tween(180, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.94f, animationSpec = tween(180, easing = FastOutLinearInEasing))
                        },
                        popEnterTransition = {
                            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = FastOutSlowInEasing))
                        },
                        popExitTransition = {
                            fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                                slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.92f, animationSpec = tween(200, easing = FastOutLinearInEasing))
                        },
                        arguments = listOf(
                            navArgument("animeId") { type = androidx.navigation.NavType.StringType },
                            navArgument("episodeNumber") { type = androidx.navigation.NavType.StringType },
                            navArgument("server") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("lang") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("offlinePath") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("offlineTitle") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("resumeAt") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                            navArgument("authoritativeResume") {
                                type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null
                            },
                        )
                    ) { backStackEntry ->
                        val animeId = backStackEntry.arguments.str("animeId") ?: ""
                        val episodeNumStr = backStackEntry.arguments.str("episodeNumber") ?: "1"
                        val episodeNum = episodeNumStr.toIntOrNull() ?: 1
                        val server = backStackEntry.arguments.str("server")
                        val lang = backStackEntry.arguments.str("lang")
                        val offlinePath = backStackEntry.arguments.str("offlinePath")
                        val offlineTitle = backStackEntry.arguments.str("offlineTitle")
                        val resumeAtStr = backStackEntry.arguments.str("resumeAt")
                        val resumeAtSeconds = resumeAtStr?.toDoubleOrNull()
                        val standaloneTitle = backStackEntry.arguments.str("standaloneTitle")

                        WatchScreen(
                            animeId = animeId,
                            episodeNumber = episodeNum,
                            server = server,
                            lang = lang,
                            offlinePath = offlinePath,
                            offlineTitle = offlineTitle,
                            resumeAtSeconds = resumeAtSeconds,
                            authoritativeResume = backStackEntry.arguments.str("authoritativeResume") == "true",
                            standaloneExtensionTitle = standaloneTitle,
                            viewModel = watchVm,
                            isPremiumUser = currentUserProfile?.isPremium == true,
                            onBack = {
                                homeVm.refreshContinueWatching()
                                infoVm.refreshWatchProgress()
                                popWithHistory()
                            },
                            onExit = onAppExit
                        )
                    }

                    composable(
                        route = Screen.Latest.route,
                        enterTransition = { smoothHorizontalEnter },
                        exitTransition = { smoothHorizontalExit },
                        popEnterTransition = { smoothHorizontalPopEnter },
                        popExitTransition = { smoothHorizontalPopExit },
                    ) {
                            LatestEpisodesScreen(
                                viewModel = latestVm,
                                onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                                onBack = { popWithHistory() }
                        )
                    }

                    composable(
                        route = Screen.NewOnApp.route,
                        enterTransition = { smoothHorizontalEnter },
                        exitTransition = { smoothHorizontalExit },
                        popEnterTransition = { smoothHorizontalPopEnter },
                        popExitTransition = { smoothHorizontalPopExit },
                    ) {
                            NewOnAppScreen(
                                viewModel = newOnAppVm,
                                onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                                onBack = { popWithHistory() }
                        )
                    }

                    composable(
                        route = Screen.ContinueWatching.route,
                        enterTransition = { smoothHorizontalEnter },
                        exitTransition = { smoothHorizontalExit },
                        popEnterTransition = { smoothHorizontalPopEnter },
                        popExitTransition = { smoothHorizontalPopExit },
                    ) {
                        ContinueWatchingScreen(
                            viewModel = homeVm,
                            onWatchClick = { id, lang, ep, server, resumeAt ->
                                navController.navigate(
                                    Screen.Watch(
                                        id,
                                        ep,
                                        server,
                                        lang,
                                        resumeAtSeconds = resumeAt
                                    ).route
                                )
                            },
                            onBack = { popWithHistory() }
                    )
                    }

                    composable(
                        route = Screen.HomeLayout.route,
                        enterTransition = { smoothHorizontalEnter },
                        exitTransition = { smoothHorizontalExit },
                        popEnterTransition = { smoothHorizontalPopEnter },
                        popExitTransition = { smoothHorizontalPopExit },
                    ) {
                            LayoutEditorScreen(
                                settingsViewModel = settingsVm,
                                onBack = { popWithHistory() },
                    )
                    }

                    composable(
                        route = Screen.LiveChat.route,
                        enterTransition = { smoothModalEnter },
                        exitTransition = { smoothModalExit },
                        popEnterTransition = { smoothModalPopEnter },
                        popExitTransition = { smoothModalPopExit },
                    ) {
                        LiveChatScreen(
                            viewModel = liveChatVm,
                            onBack = { popWithHistory() },
                            onSignIn = {
                                navController.navigate(Screen.Auth.route) {
                                    popUpTo(Screen.Home.route) { inclusive = false }
                                }
                            },
                            onAction = handleChatAction,
                            announcementUnreadCount = notificationUnreadCount,
                            onAnnouncementsClick = { navController.navigate(Screen.Announcements.route) },
                            onExit = onAppExit,
                    )
                    }

                    composable(
                        route = Screen.Announcements.route,
                        enterTransition = { smoothHorizontalEnter },
                        exitTransition = { smoothHorizontalExit },
                        popEnterTransition = { smoothHorizontalPopEnter },
                        popExitTransition = { smoothHorizontalPopExit },
                    ) {
                        AnnouncementsScreen(
                            viewModel = announcementsVm,
                            onBack = { popWithHistory() },
                            onWatchAnime = { animeId, ep ->
                                navController.navigate(Screen.Watch(animeId, ep).route)
                            },
                            onOpenAnimeInfo = { animeId ->
                                navController.navigate(Screen.Info(animeId).route)
                            },
                            onOpenChat = { msgId ->
                                openChatFromNotification(msgId, liveChatVm, navController)
                            },
                        )
                    }

                    composable(
                        route = Screen.Games.route,
                        enterTransition = { smoothModalEnter },
                        exitTransition = { smoothModalExit },
                        popEnterTransition = { smoothModalPopEnter },
                        popExitTransition = { smoothModalPopExit },
                    ) {
                            GamesScreen(
                                viewModel = gamesVm,
                                onBack = { popWithHistory() },
                                onBuyBerries = {
                                    settingsVm.startBerryPurchase(uriHandler::openUri)
                                },
                                onExit = onAppExit,
                    )
                    }

                    composable(
                        route = Screen.AiChat.route,
                        enterTransition = { smoothModalEnter },
                        exitTransition = { smoothModalExit },
                        popEnterTransition = { smoothModalPopEnter },
                        popExitTransition = { smoothModalPopExit },
                    ) {
                        AiChatScreen(
                            viewModel = aiChatVm,
                            onBack = { popWithHistory() },
                            onAnimeClick = { animeId ->
                                navController.navigate(Screen.Info(animeId).route) {
                                    launchSingleTop = true
                                }
                            },
                            onAction = handleChatAction,
                            onExit = onAppExit,
                    )
                    }

                    composable(
                        route = Screen.W2gRoomList.route,
                        enterTransition = { smoothModalEnter },
                        exitTransition = { smoothModalExit },
                        popEnterTransition = { smoothModalPopEnter },
                        popExitTransition = { smoothModalPopExit },
                    ) {
                            W2gRoomListScreen(
                                viewModel = w2gVm,
                                onRoomClick = { code, hasPassword ->
                                    navController.navigate(Screen.W2gRoom.route(code))
                                },
                                onBack = { popWithHistory() },
                                onExit = onAppExit,
                    )
                    }

                    composable(
                        route = Screen.W2gRoom.ROUTE,
                        arguments = listOf(
                            navArgument("inviteCode") { type = androidx.navigation.NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val inviteCode = backStackEntry.arguments.str("inviteCode") ?: return@composable
                            W2gPlayerScreen(
                                inviteCode = inviteCode,
                                viewModel = w2gVm,
                                userId = currentUserProfile?.effectiveId,
                                onBack = { popWithHistory() },
                                onExit = onAppExit,
                    )
                    }

                    composable(
                        route = Screen.Update.route,
                        arguments = listOf(
                            navArgument("next") { type = androidx.navigation.NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val next = backStackEntry.arguments.str("next")?.replace("_", "/") ?: Screen.Home().route
                        val state by updateVm.state.collectAsState()
                        UpdateScreen(
                            state = state,
                            onUpdateLater = {
                                navController.navigate(next) {
                                    popUpTo(Screen.Update.route) { inclusive = true }
                                }
                            },
                            updater = updateVm.updater,
                        )
                    }

                    composable(
                        route = Screen.WhatsNew.route,
                        arguments = listOf(
                            navArgument("next") { type = androidx.navigation.NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val next = backStackEntry.arguments.str("next")?.replace("_", "/") ?: Screen.Home().route
                        WhatsNewScreen(
                            onContinue = {
                                scope.launch {
                                    AppComponent.settingsStore.setLastSeenAppBuild(AppBuildNumber)
                                }
                                navController.navigate(next) {
                                    popUpTo(Screen.WhatsNew.route) { inclusive = true }
                                }
                            },
                        )
                    }
                }

                if (showInsights) {
                    ViewingInsightsDialog(onDismiss = { showInsights = false })
                }
                HandoffReceiver(
                    enabled = true,
                    onAccept = { handoff ->
                        val episode = handoff.episodeId.removePrefix("ep-").toIntOrNull()
                        if (episode != null && episode > 0) {
                            navController.navigate(Screen.Watch(
                                animeId = handoff.animeId,
                                episodeNumber = episode,
                                server = handoff.server,
                                lang = handoff.language,
                                resumeAtSeconds = handoff.currentTime,
                                authoritativeResume = true,
                            ).route) { launchSingleTop = true }
                        }
                    },
                )

                // ── Global Level-Up Overlay ──────────────────────────────────
                val levelUpEvent by LevelUpTrigger.current.collectAsState()
                levelUpEvent?.let { level ->
                    LevelUpOverlay(
                        newLevel = level,
                        onDismiss = { LevelUpTrigger.clear() },
                    )
                }

                // ── App lock (biometrics) ────────────────────────────────────
                val needsAppUnlock by AppLockController.needsUnlock.collectAsState()
                val appLockEnabled by AppComponent.settingsStore.appLockEnabledFlow.collectAsState(initial = false)
                val onAuthOrSplash = navBackStackEntry?.destination?.route == Screen.Auth.route ||
                    navBackStackEntry?.destination?.route == Screen.Splash.route
                // Cold start / first open with lock on: require unlock once per process.
                LaunchedEffect(authState, appLockEnabled) {
                    if (appLockEnabled && authState is SessionCheckResult.Valid) {
                        AppLockController.ensureLockedForNewProcess()
                    }
                }
                val showAppLock = needsAppUnlock &&
                    appLockEnabled &&
                    authState is SessionCheckResult.Valid &&
                    !onAuthOrSplash
                if (showAppLock) {
                    AppLockOverlay(
                        onUnlock = { AppLockController.unlock() },
                    )
                }
            }
        }
    }
}
}
}
}

@Composable
private fun AppLockOverlay(onUnlock: () -> Unit) {
    val scope = rememberCoroutineScope()
    var unlocking by remember { mutableStateOf(false) }

    fun tryUnlock() {
        if (unlocking) return
        scope.launch {
            unlocking = true
            val ok = BiometricLock.authenticate(
                title = "Unlock Mizuki",
                subtitle = "Use fingerprint or face to continue",
            )
            unlocking = false
            if (ok) onUnlock()
        }
    }

    LaunchedEffect(Unit) {
        tryUnlock()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.background.copy(alpha = 0.97f))
            .zIndex(100f),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                "App locked",
                color = AppColors.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Unlock with fingerprint or face to continue.",
                color = AppColors.textMuted,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { tryUnlock() },
                enabled = !unlocking,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                ),
            ) {
                Text(if (unlocking) "Waiting…" else "Unlock")
            }
        }
    }
}
