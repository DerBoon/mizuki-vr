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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import com.r3ap3redit.anisurgex.screens.update.UpdateViewModel
import com.r3ap3redit.anisurgex.platform.AppLockController
import com.r3ap3redit.anisurgex.platform.BiometricLock
import com.r3ap3redit.anisurgex.platform.LockScreenOrientation
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.ui.ConfirmDialog
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.compose.ui.platform.LocalUriHandler
import com.r3ap3redit.anisurgex.i18n.AppLocale
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.i18n.LocalPreferRomajiAnimeTitles
import com.r3ap3redit.anisurgex.i18n.appStringsFor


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
    val themeId by AppComponent.settingsStore.themeIdFlow.collectAsState(initial = "default")
    val uiStyleId by AppComponent.settingsStore.uiStyleFlow.collectAsState(initial = "anisurge")
    applyUiStyleMetrics(AppUiStyle.fromId(uiStyleId))
    AnisugTheme(themeId = AppThemeId.fromId(themeId)) {
        val navController = rememberNavController()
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
        val searchVm = remember { SearchViewModel(AppComponent.searchService) }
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
                AppComponent.levelService,
            )
        }
        val watchlistVm = remember { WatchlistViewModel() }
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
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val isWatchScreen = navBackStackEntry?.destination?.route?.startsWith("watch/") == true
        val updateState by updateVm.state.collectAsState()
        val authState by AppComponent.authService.authState.collectAsState()
        val notificationsEnabled by AppComponent.settingsStore.notificationsEnabledFlow.collectAsState(initial = true)
        val notificationsNewEpisodes by AppComponent.settingsStore.notificationsNewEpisodeFlow.collectAsState(initial = true)
        val notificationReminderMinutes by AppComponent.settingsStore.notificationReminderMinutesFlow.collectAsState(
            initial = 0
        )
        val currentUserProfile = (authState as? SessionCheckResult.Valid)?.user
        val announcementsState by announcementsVm.uiState.collectAsState()

        LaunchedEffect(
            authState is SessionCheckResult.Valid,
            notificationsEnabled,
            notificationsNewEpisodes,
            notificationReminderMinutes,
        ) {
            if (authState is SessionCheckResult.Valid) {
                scheduleVm.refreshWatchlist()
                // Keep the first chat page's avatars/frames warm before a notification
                // or a user tap opens Community Chat.
                liveChatVm.ensureBackgroundConnection()
                if (notificationsEnabled) {
                    com.r3ap3redit.anisurgex.platform.startNotificationListenerService()
                } else {
                    com.r3ap3redit.anisurgex.platform.stopNotificationListenerService()
                }
                // On every login / app session: check BFF for FCM device; register if missing
                // (retries while Firebase token is still warming up after cold start).
                AppComponent.notificationService.ensureRegisteredOnAppOpen(
                    enabled = notificationsEnabled,
                    newEpisodes = notificationsNewEpisodes,
                    reminderMinutes = notificationReminderMinutes,
                    force = false,
                )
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
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            } else if (authState is SessionCheckResult.Valid) {
                announcementsVm.refreshStatus()
            }
        }
        val appLocaleCode by AppComponent.settingsStore.appLocaleFlow.collectAsState(initial = AppLocale.default.code)
        val appStrings = appStringsFor(AppLocale.fromCode(appLocaleCode))
        val preferRomajiAnimeTitles by AppComponent.settingsStore.preferRomajiAnimeTitlesFlow.collectAsState(initial = false)
        val uriHandler = LocalUriHandler.current
        val pendingStandalonePlay by AppComponent.pendingStandaloneExtensionPlay.collectAsState()
        val scope = rememberCoroutineScope()

        var showExitConfirm by remember { mutableStateOf(false) }
        var homeBackAction by remember { mutableStateOf<(() -> Boolean)?>(null) }
        var notificationDialog by remember { mutableStateOf<NotificationLaunch?>(null) }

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
            if (isAtRoot) showExitConfirm = true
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
        LaunchedEffect(pendingDeepLink?.id) {
            val launch = pendingDeepLink ?: return@LaunchedEffect
            deepLinkLog("pending deep link wait nav ready id=${launch.id}")

            // Wait until past splash / forced-update, and session is valid (or user signed in).
            // Do NOT wait for app-lock unlock — navigate under the lock overlay so biometric
            // recreate cannot wipe a Compose-only pending and leave the user on Home.
            snapshotFlow { navController.currentDestination?.route }
                .first { route ->
                    route != null &&
                        route != Screen.Splash.route &&
                        route != Screen.Auth.route &&
                        !route.startsWith("update")
                }
            AppComponent.authService.authState.first { it is SessionCheckResult.Valid }

            // If lock is still required, leave overlay up — nav target is already applied under it.
            if (AppComponent.settingsStore.getAppLockEnabled()) {
                AppLockController.ensureLockedForNewProcess()
            }

            val readyRoute = navController.currentDestination?.route
            val target = resolveDeepLink(launch)
            deepLinkLog("nav ready route=$readyRoute → apply type=${launch.type} resolved=$target")

            applyResolvedDeepLink(
                target = target,
                navController = navController,
                liveChatVm = liveChatVm,
                onDialog = { notificationDialog = it },
                onExtensionInstall = ::installExtensionFromDeeplink,
            )

            PendingDeepLinkHolder.clear(launch.id)
        }

        LaunchedEffect(pendingStandalonePlay) {
            pendingStandalonePlay?.let { play ->
                AppComponent.clearPendingStandaloneExtensionPlay()
                val dest = Screen.Watch(
                    animeId = "ext-standalone-${play.sourceId}",
                    episodeNumber = play.episodeNumber,
                    server = play.serverId,
                    standaloneExtensionTitle = play.mediaTitle,
                ).route
                navController.navigate(dest) { launchSingleTop = true }
            }
        }


        CompositionLocalProvider(
            LocalAppStrings provides appStrings,
            LocalPreferRomajiAnimeTitles provides preferRomajiAnimeTitles,
        ) {
            Box(modifier = Modifier.fillMaxSize().background(AppColors.background)) {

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
                ) {
                    composable(Screen.Splash.route) {
                        SplashScreen(
                            viewModel = splashVm,
                            onNavigateToAuth = {
                                val targetRoute = if (updateState.isUpdateAvailable == true) {
                                    Screen.Update(Screen.Auth.route).route
                                } else if (updateState.isUpdateAvailable == null) {
                                    // Still checking, go to Update screen which shows spinner
                                    Screen.Update(Screen.Auth.route).route
                                } else {
                                    // Definitely NO update, skip to Auth
                                    Screen.Auth.route
                                }

                                navController.navigate(targetRoute) {
                                    popUpTo(Screen.Splash.route) { inclusive = true }
                                }
                            },
                            onNavigateToHome = {
                                val nextRoute = Screen.Home().route
                                val targetRoute = if (updateState.isUpdateAvailable == true) {
                                    Screen.Update(nextRoute).route
                                } else if (updateState.isUpdateAvailable == null) {
                                    // Still checking, go to Update screen which shows spinner
                                    Screen.Update(nextRoute).route
                                } else {
                                    // Definitely NO update, skip to Home
                                    nextRoute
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
                                    navController.navigate(Screen.Auth.route) {
                                        popUpTo(Screen.Home().route) { inclusive = true }
                                    }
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
                                    navController.navigate(Screen.Auth.route) {
                                        popUpTo(Screen.Home().route) { inclusive = true }
                                    }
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
                                        popUpTo(Screen.Home().route) { inclusive = false }
                                    }
                                },
                                onChatAction = handleChatAction,
                                announcementUnreadCount = announcementsState.unreadCount,
                                startOnDownloads = downloadsArg || (splashVm.destination.value == SplashDestination.GoHomeOffline),
                                startTab = requestedTab,
                                startSettingsTab = requestedSettingsTab,
                                onHomeBackActionChange = { homeBackAction = it },
                            )
                        }
                    }

                    composable(Screen.Search.route) {
                        SearchScreen(
                            viewModel = searchVm,
                            onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Info.route) { backStackEntry ->
                        val animeId = backStackEntry.arguments.str("animeId") ?: ""
                        AnimeInfoScreen(
                            animeId = animeId,
                            viewModel = infoVm,
                            onBack = { navController.popBackStack() },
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
                        enterTransition = { slideInVertically(initialOffsetY = { it }, animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(160)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                        popExitTransition = { fadeOut(animationSpec = tween(120)) },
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
                            standaloneExtensionTitle = standaloneTitle,
                            viewModel = watchVm,
                            isPremiumUser = currentUserProfile?.isPremium == true,
                            onBack = {
                                homeVm.refreshContinueWatching()
                                infoVm.refreshWatchProgress()
                                navController.popBackStack()
                            },
                            onExit = onAppExit
                        )
                    }

                    composable(Screen.Latest.route) {
                        LatestEpisodesScreen(
                            viewModel = latestVm,
                            onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.NewOnApp.route) {
                        NewOnAppScreen(
                            viewModel = searchVm,
                            onAnimeClick = { animeId -> navController.navigate(Screen.Info(animeId).route) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.ContinueWatching.route) {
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
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.HomeLayout.route) {
                        LayoutEditorScreen(
                            settingsViewModel = settingsVm,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = Screen.LiveChat.route,
                        enterTransition = { slideInVertically(initialOffsetY = { it }, animationSpec = tween(300)) },
                        popExitTransition = { slideOutVertically(targetOffsetY = { it }, animationSpec = tween(250)) },
                    ) {
                        LiveChatScreen(
                            viewModel = liveChatVm,
                            onBack = { navController.popBackStack() },
                            onSignIn = {
                                navController.navigate(Screen.Auth.route) {
                                    popUpTo(Screen.Home().route) { inclusive = false }
                                }
                            },
                            onAction = handleChatAction,
                            announcementUnreadCount = announcementsState.unreadCount,
                            onAnnouncementsClick = { navController.navigate(Screen.Announcements.route) },
                            onExit = onAppExit,
                        )
                    }

                    composable(Screen.Announcements.route) {
                        AnnouncementsScreen(
                            viewModel = announcementsVm,
                            onBack = { navController.popBackStack() },
                            onExit = onAppExit,
                        )
                    }

                    composable(Screen.Games.route) {
                        GamesScreen(
                            viewModel = gamesVm,
                            onBack = { navController.popBackStack() },
                            onBuyBerries = {
                                settingsVm.startBerryPurchase(uriHandler::openUri)
                            },
                            onExit = onAppExit,
                        )
                    }

                    composable(Screen.AiChat.route) {
                        AiChatScreen(
                            viewModel = aiChatVm,
                            onBack = { navController.popBackStack() },
                            onAnimeClick = { animeId ->
                                navController.navigate(Screen.Info(animeId).route) {
                                    launchSingleTop = true
                                }
                            },
                            onExit = onAppExit,
                        )
                    }

                    composable(Screen.W2gRoomList.route) {
                        W2gRoomListScreen(
                            viewModel = w2gVm,
                            onRoomClick = { code, hasPassword ->
                                navController.navigate(Screen.W2gRoom.route(code))
                            },
                            onBack = { navController.popBackStack() },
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
                            onBack = { navController.popBackStack() },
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
                            onUpdateNow = {
                                // Link is opened in UpdateScreen.kt,
                                // we stay here so user can finish download/install
                            }
                        )
                    }
                }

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
