package com.r3ap3redit.anisurgex.screens.watch

import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import com.r3ap3redit.anisurgex.theme.AppColors
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import kotlin.math.roundToInt
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import com.r3ap3redit.anisurgex.ui.SafeRequestFocusEffect
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import com.r3ap3redit.anisurgex.ui.AppToastHost
import com.r3ap3redit.anisurgex.ui.AppToastKind
import com.r3ap3redit.anisurgex.ui.showAppToast
import androidx.compose.ui.input.key.*
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.r3ap3redit.anisurgex.platform.DiscordPresenceActivity
import com.r3ap3redit.anisurgex.platform.DiscordPresenceButton
import com.r3ap3redit.anisurgex.platform.DiscordRichPresenceManager
import com.r3ap3redit.anisurgex.platform.LockScreenOrientation
import com.r3ap3redit.anisurgex.platform.ScreenOrientationMode
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.platform.CastMediaRequest
import com.r3ap3redit.anisurgex.platform.rememberCastManager
import com.r3ap3redit.anisurgex.platform.rememberPipManager
import com.r3ap3redit.anisurgex.player.PlayerControls
import com.r3ap3redit.anisurgex.player.StreamProxy
import com.r3ap3redit.anisurgex.player.VideoPlayerState
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import com.r3ap3redit.anisurgex.player.rememberVideoPlayerState
import com.r3ap3redit.anisurgex.utils.DownloadManager
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.ProgressiveStreamAccel
import androidx.compose.ui.graphics.SolidColor
import coil3.compose.AsyncImage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.layout.ContentScale
import com.r3ap3redit.anisurgex.ui.WatchlistBottomSheet
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.data.models.isAutoServer
import com.r3ap3redit.anisurgex.data.models.resolvedTitle
import com.r3ap3redit.anisurgex.data.models.resolvedTitleOrNull
import com.r3ap3redit.anisurgex.extensions.resolveBridgeProxyStreamUrl
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle
import com.r3ap3redit.anisurgex.data.services.getFreeDiskSpace
import com.r3ap3redit.anisurgex.theme.MizukiPlayerTypography
import com.r3ap3redit.anisurgex.utils.formatBytesOneDecimal
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun WatchScreen(
    animeId: String,
    episodeNumber: Int,
    server: String? = null,
    lang: String? = null,
    offlinePath: String? = null,
    offlineTitle: String? = null,
    resumeAtSeconds: Double? = null,
    authoritativeResume: Boolean = false,
    standaloneExtensionTitle: String? = null,
    viewModel: WatchViewModel,
    isPremiumUser: Boolean = false,
    onBack: () -> Unit,
    onExit: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val pendingExtensionMatch by AppComponent.extensionManager.pendingMatch.collectAsState()

    uiState.pendingExtensionStreams?.let { pending ->
        ExtensionStreamPickerSheet(
            sourceName = pending.sourceName,
            videos = pending.videos,
            isLoading = pending.isLoading,
            onSelect = { viewModel.confirmExtensionStream(it) },
            onDismiss = { viewModel.dismissExtensionStreamPicker() },
        )
    }

    pendingExtensionMatch?.let { pending ->
        AlertDialog(
            onDismissRequest = {
                AppComponent.extensionManager.choosePendingMatch(pending.requestId, null)
            },
            containerColor = MizukiPlayerTokens.Glass,
            shape = MizukiPlayerTokens.PanelShape,
            title = { Text("Choose the correct anime", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${pending.sourceName} returned multiple matches for ${pending.animeTitle}.",
                        color = MizukiPlayerTokens.TextSecondary,
                    )
                    pending.candidates.forEach { (media, confidence) ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                AppComponent.extensionManager.choosePendingMatch(pending.requestId, media)
                            },
                            shape = MizukiPlayerTokens.CardShape,
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                media.thumbnailUrl?.let {
                                    AsyncImage(
                                        model = it,
                                        contentDescription = null,
                                        modifier = Modifier.size(46.dp, 64.dp).clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(media.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${(confidence * 100).toInt()}% match",
                                        fontSize = 12.sp,
                                        color = MizukiPlayerTokens.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    AppComponent.extensionManager.choosePendingMatch(pending.requestId, null)
                }) { Text("Cancel", color = MizukiPlayerTokens.TextSecondary) }
            },
        )
    }

    LaunchedEffect(
        animeId,
        episodeNumber,
        offlinePath,
        server,
        lang,
        offlineTitle,
        resumeAtSeconds,
        authoritativeResume,
        standaloneExtensionTitle
    ) {
        viewModel.initialize(
            animeId,
            episodeNumber,
            server,
            lang,
            offlinePath,
            offlineTitle,
            resumeFromContinueSeconds = resumeAtSeconds,
            authoritativeResume = authoritativeResume,
            standaloneExtensionTitle = standaloneExtensionTitle,
        )
    }

    // Check if the ViewModel hasn't been initialized for this animeId yet.
    // Only animeId is used — episodeNumber and offlinePath can change via onEpisodeSelected()
    // from within the screen (ep list, auto-next, next button). Comparing them against the
    // fixed nav params would keep isStateStale=true forever after any in-screen navigation.
    val isStateStale = uiState.animeId != animeId

    val isLoading = uiState.isLoading || isStateStale
    val loadingMessage = if (isStateStale) {
        if (offlinePath != null) "Loading offline video..." else "Fetching episode $episodeNumber..."
    } else {
        uiState.loadingMessage
    }
    val useAndroidWatchPage = isAndroidPlatform &&
            !isAndroidTvPlatform &&
            uiState.offlinePath == null &&
            !isStateStale
    var forcePortraitAfterFullscreenExit by remember(animeId, offlinePath) { mutableStateOf(false) }

    // Tablets/foldables (shortest side ≥ 600dp): free rotation for landscape chrome.
    // Phones: fullscreen/offline landscape; otherwise User (or brief portrait after exit FS).
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val shortestSideDp = with(density) {
        minOf(windowSize.width, windowSize.height).toDp()
    }
    val isTabletWidth = shortestSideDp >= 600.dp
    val orientationMode = when {
        isAndroidTvPlatform -> ScreenOrientationMode.Landscape
        // Offline (downloaded) playback uses the full-bleed player with no episode list below it,
        // so it should be landscape like online fullscreen — otherwise a 16:9 video is locked in
        // portrait and renders tiny.
        isAndroidPlatform && !isAndroidTvPlatform && (uiState.isFullscreen || uiState.offlinePath != null) ->
            ScreenOrientationMode.Landscape
        // After leaving fullscreen on a phone, briefly re-lock portrait so the episode list
        // doesn't jump to a broken landscape split. Tablets stay free (User).
        isAndroidPlatform && !isAndroidTvPlatform && forcePortraitAfterFullscreenExit && !isTabletWidth ->
            ScreenOrientationMode.Portrait
        // Phone + tablet: User allows landscape for the watch shell (side-by-side list on wide).
        isAndroidPlatform && !isAndroidTvPlatform -> ScreenOrientationMode.User
        else -> ScreenOrientationMode.Landscape
    }
    LockScreenOrientation(orientationMode)
    com.r3ap3redit.anisurgex.platform.SyncFullscreen(uiState.isFullscreen)

    val setFullscreenMode: (Boolean) -> Unit = { fullscreen ->
        if (isAndroidPlatform && !isAndroidTvPlatform && uiState.offlinePath == null) {
            forcePortraitAfterFullscreenExit = uiState.isFullscreen && !fullscreen
        }
        if (fullscreen) {
            forcePortraitAfterFullscreenExit = false
        }
        viewModel.setFullscreen(fullscreen)
    }

    val handleBack = {
        when (watchBackAction(uiState.showSettingsOverlay, uiState.activeSidePanel != null, uiState.isFullscreen)) {
            WatchBackAction.CloseSettings -> viewModel.toggleSettingsOverlay()
            WatchBackAction.CloseSidePanel -> viewModel.toggleSidePanel(null)
            WatchBackAction.ExitFullscreen -> setFullscreenMode(false)
            WatchBackAction.LeaveWatch -> {
                viewModel.flushLatestWatchProgress()
                viewModel.stopNowPlaying()
                onBack()
            }
        }
    }

    com.r3ap3redit.anisurgex.platform.PlatformBackHandler {
        handleBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.checkSyncTokens()
    }

    LaunchedEffect(uiState.syncSnackbar) {
        uiState.syncSnackbar?.let {
            snackbarHostState.showAppToast(it)
            viewModel.dismissSyncSnackbar()
        }
    }

    LaunchedEffect(uiState.berriesToast) {
        uiState.berriesToast?.let {
            val isReward = it.contains("Berries", ignoreCase = true)
            snackbarHostState.showAppToast(
                message = it,
                kind = if (isReward) AppToastKind.Berries else AppToastKind.Error,
                title = if (isReward) "Berries earned" else null,
            )
            viewModel.dismissBerriesToast()
        }
    }

    // Playback-report confirmation used to only render inside the (often-closed) episode list
    // panel, so it was invisible when reporting from the top-bar button or the error screen.
    // Route it through the same always-visible toast host as the other player messages.
    LaunchedEffect(uiState.reportSnackbar) {
        uiState.reportSnackbar?.let {
            snackbarHostState.showAppToast(
                message = it,
                kind = if (it.contains("Couldn't", ignoreCase = true)) AppToastKind.Error else AppToastKind.Success,
            )
            viewModel.dismissReportSnackbar()
        }
    }

    val mizukiHazeState = remember { HazeState() }
    MaterialTheme(typography = MizukiPlayerTypography()) {
    CompositionLocalProvider(LocalMizukiHazeState provides mizukiHazeState) {
    Scaffold(
        containerColor = Color.Black,
        snackbarHost = {
            // Anchor toasts (berries reward, sync messages) at the top so they
            // don't cover the subtitles at the bottom of the player.
            AppToastHost(
                hostState = snackbarHostState,
                alignment = Alignment.TopCenter,
                modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .hazeSource(state = mizukiHazeState)
        ) {
            if (isLoading && !useAndroidWatchPage) {
                WatchLoadingChrome(
                    message = loadingMessage ?: "Loading…",
                    detail = "Preparing playback",
                    onBack = handleBack,
                    onExit = onExit,
                    showSettings = false,
                    onSettings = {},
                    serverLabel = uiState.currentServer.takeIf { it.isNotBlank() }?.let { id ->
                        viewModel.getServerInfo(id)?.label ?: id
                    },
                    episodeTitle = uiState.episodeData?.anime
                        ?.resolveDisplayTitle()
                        ?.takeIf { it.isNotBlank() },
                )
            } else if (useAndroidWatchPage) {
                AndroidWatchPageLayout(
                    uiState = uiState,
                    viewModel = viewModel,
                    animeId = animeId,
                    offlinePath = offlinePath,
                    isPremiumUser = isPremiumUser,
                    allowLandscapeTabs = !forcePortraitAfterFullscreenExit,
                    onFullscreenToggle = { setFullscreenMode(!uiState.isFullscreen) },
                    onBack = handleBack,
                    onExit = onExit
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    var commentsSheetOpen by remember { mutableStateOf(false) }
                    val isPanelActive = uiState.activeSidePanel != null

                    Row(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            // Use unique key so player FULLY resets when video changes
                            // This prevents old video from persisting when switching online->offline
                            val playerKey = "$animeId-${uiState.currentEpisodeNumber}-${offlinePath ?: "online"}"
                            key(playerKey) {
                                WatchVideoPlayer(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize(),
                                    isPremiumUser = isPremiumUser,
                                    onFullscreenToggle = { setFullscreenMode(!uiState.isFullscreen) },
                                    onBack = handleBack,
                                    onExit = onExit,
                                    onInfoClick = {
                                        viewModel.toggleSidePanel("info")
                                    },
                                    onEpisodesClick = {
                                        viewModel.toggleSidePanel("episodes")
                                    },
                                    onCommentsClick = {
                                        commentsSheetOpen = true
                                        viewModel.toggleSidePanel(null)
                                    },
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isPanelActive,
                            enter = slideInHorizontally(animationSpec = tween(180)) { it } + expandHorizontally(
                                animationSpec = tween(180),
                                expandFrom = Alignment.Start
                            ) + fadeIn(animationSpec = tween(140)),
                            exit = slideOutHorizontally(animationSpec = tween(140)) { it } + shrinkHorizontally(
                                animationSpec = tween(140),
                                shrinkTowards = Alignment.Start
                            ) + fadeOut(animationSpec = tween(100))
                        ) {
                            Box(
                                Modifier
                                    .then(
                                        if (isDesktopPlatform) Modifier.width(420.dp)
                                        else Modifier.fillMaxWidth(0.32f).widthIn(min = 360.dp, max = 420.dp)
                                    )
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                                    .mizukiGlass(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                            ) {
                                SidePanelContent(uiState, viewModel, animeId)
                            }
                        }
                    }

                    WatchCommentsBottomSheet(
                        visible = commentsSheetOpen,
                        animeId = animeId,
                        episodeNumber = uiState.currentEpisodeNumber,
                        onDismiss = { commentsSheetOpen = false },
                    )
                }
            }
        }
    }
    }
    }
}

@Composable
fun ActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = AppColors.text),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.background(Color(0xFF000000).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Icon(icon, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Medium)
    }
}

/**
 * Full-screen stream load chrome — same pill language as server failover
 * ("Anikage → Anitaku"), not the old "Opening / Testing…" lab copy.
 */
@Composable
private fun WatchLoadingChrome(
    message: String,
    detail: String,
    onBack: () -> Unit,
    onExit: () -> Unit,
    showSettings: Boolean,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    serverLabel: String? = null,
    failoverFrom: String? = null,
    failoverTo: String? = null,
    episodeTitle: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val switching = !failoverFrom.isNullOrBlank() && !failoverTo.isNullOrBlank()
    val kind = if (switching) {
        com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Switching
    } else {
        com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Connecting
    }
    val pillTo = when {
        switching -> failoverTo
        !serverLabel.isNullOrBlank() -> serverLabel
        else -> null
    }
    val checkingLine = message.startsWith("Checking ")
    val pillMessage = if (pillTo.isNullOrBlank()) {
        humanizeStreamLoadMessage(message)
    } else {
        null
    }
    val subtitle = when {
        checkingLine -> ""
        switching -> "Finding a better mirror"
        detail.isNotBlank() && !detail.contains("testing", ignoreCase = true) -> detail
        else -> "This can take a few seconds on some mirrors"
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (checkingLine) {
                Text(
                    text = message,
                    color = Color(0xFF86EFAC),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                com.r3ap3redit.anisurgex.ui.PlaybackStatusPill(
                    kind = kind,
                    fromLabel = if (switching) failoverFrom else null,
                    toLabel = pillTo,
                    message = pillMessage,
                    animated = false,
                )
            }
            if (!episodeTitle.isNullOrBlank()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = episodeTitle,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
            )
            if (onRetry != null && !switching && !checkingLine) {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.accent,
                        contentColor = AppColors.onAccent,
                    ),
                    modifier = Modifier.heightIn(min = MizukiPlayerTokens.TouchTarget),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Try this source again", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Row(
            Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            if (showSettings) {
                IconButton(onClick = onSettings, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                onClose = onExit,
                flat = true,
            )
        }
    }
}

@Composable
fun SidePanelContent(uiState: WatchUiState, viewModel: WatchViewModel, animeId: String = "") {
    val activeWatchLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub"
    val dubServers = uiState.servers.filter { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) }
    val hasDubServers = dubServers.isNotEmpty()
    val activePanel = uiState.activeSidePanel ?: "episodes"

    if (isDesktopPlatform) {
        MizukiDesktopSidePanel(
            uiState = uiState,
            viewModel = viewModel,
            activePanel = activePanel,
            currentLang = activeWatchLang,
            showLangSelector = hasDubServers,
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Apple TV Header Bar with Segmented Tabs (Episodes / Info) + Liquid Glass Close
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Segmented Glass Tab Capsule
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.text.copy(alpha = 0.08f))
                    .border(
                        BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    AppColors.text.copy(alpha = 0.22f),
                                    AppColors.text.copy(alpha = 0.05f)
                                )
                            )
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Episodes Tab
                val isEpActive = activePanel == "episodes"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isEpActive) AppColors.text.copy(alpha = 0.14f) else Color.Transparent)
                        .then(
                            if (isEpActive) Modifier.border(
                                BorderStroke(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                        Color(0xFFF59E0B).copy(alpha = 0.55f),
                                            AppColors.text.copy(alpha = 0.10f)
                                        )
                                    )
                                ),
                                shape = RoundedCornerShape(999.dp)
                            ) else Modifier
                        )
                        .tvFocusableClick(
                            shape = RoundedCornerShape(999.dp),
                            onClick = { viewModel.toggleSidePanel("episodes") },
                        )
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Episodes",
                        color = if (isEpActive) AppColors.text else AppColors.text.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = if (isEpActive) FontWeight.Bold else FontWeight.Medium,
                    )
                }

                // Info Tab
                val isInfoActive = activePanel == "info"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isInfoActive) AppColors.text.copy(alpha = 0.14f) else Color.Transparent)
                        .then(
                            if (isInfoActive) Modifier.border(
                                BorderStroke(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                        Color(0xFFF59E0B).copy(alpha = 0.55f),
                                            AppColors.text.copy(alpha = 0.10f)
                                        )
                                    )
                                ),
                                shape = RoundedCornerShape(999.dp)
                            ) else Modifier
                        )
                        .tvFocusableClick(
                            shape = RoundedCornerShape(999.dp),
                            onClick = { viewModel.toggleSidePanel("info") },
                        )
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Info",
                        color = AppColors.text.copy(alpha = if (isInfoActive) 1f else 0.55f),
                        fontSize = 12.sp,
                        fontWeight = if (isInfoActive) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }

            // Apple TV Liquid Glass Close Button — TV entry focus for the side panel
            val panelCloseFocus = remember { FocusRequester() }
            LaunchedEffect(activePanel) {
                if (isAndroidTvPlatform) {
                    kotlinx.coroutines.delay(100)
                    runCatching { panelCloseFocus.requestFocus() }
                }
            }
            Box(
                modifier = Modifier
                    .size(if (isAndroidTvPlatform) 44.dp else 32.dp)
                    .clip(CircleShape)
                    .background(AppColors.text.copy(alpha = 0.12f))
                    .border(
                        BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    AppColors.text.copy(alpha = 0.38f),
                                    AppColors.text.copy(alpha = 0.08f)
                                )
                            )
                        ),
                        shape = CircleShape
                    )
                    .tvFocusableClick(
                        shape = CircleShape,
                        focusRequester = panelCloseFocus,
                        onClick = { viewModel.toggleSidePanel(null) },
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = AppColors.text.copy(alpha = 0.90f),
                    modifier = Modifier.size(if (isAndroidTvPlatform) 20.dp else 16.dp)
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activePanel,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "SidePanelAnimation"
            ) { targetPanel ->
                when (targetPanel) {
                    "info" -> {
                        val episodeData = uiState.episodeData
                        var showWatchlistSheet by remember { mutableStateOf(false) }
                        val title = episodeData?.title?.resolveDisplayTitle()?.takeIf { it.isNotBlank() }
                            ?: uiState.offlineTitle
                            ?: "Unknown"
                        val bannerUrl = episodeData?.bannerImage?.takeIf {
                            it.isNotBlank() && it != "null" && !it.contains("placeholder") && it.startsWith("http")
                        }
                        val backgroundImage = bannerUrl ?: episodeData?.coverImage?.bestUrl
                        val hasBanner = bannerUrl != null
                        val isInWatchlist = episodeData?.folder != null
                        val anime = episodeData?.anime
                        val animeDescription = stripWatchInfoHtml(anime?.description)
                        val scoreLabel = anime?.score?.let { "${it}%" }
                        val episodeCountLabel = anime?.epCount?.let { "$it eps" }
                        val durationLabel = anime?.duration?.trim()?.takeIf { it.isNotBlank() }?.let {
                            if (it.contains("min", ignoreCase = true)) it else "$it min"
                        }
                        val seasonLabel = buildString {
                            anime?.season?.takeIf { it.isNotBlank() }?.let { append(it.prettyInfoLabel()) }
                            anime?.seasonYear?.let {
                                if (isNotEmpty()) append(" ")
                                append(it)
                            }
                        }.takeIf { it.isNotBlank() }
                        val infoChips = listOfNotNull(
                            anime?.format?.takeIf { it.isNotBlank() }?.prettyInfoLabel(),
                            anime?.status?.takeIf { it.isNotBlank() }?.prettyInfoLabel(),
                            episodeCountLabel,
                            durationLabel,
                            seasonLabel,
                            scoreLabel,
                        )
                        val watchlistButtonLabel = if (isInWatchlist) {
                            episodeData.folder.takeIf { it.isNotBlank() && it != "Remove" }
                                ?: "In Watchlist"
                        } else {
                            "Watchlist"
                        }

                        BoxWithConstraints(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            val compact = maxWidth < 340.dp
                            val heroHeight = if (compact) 156.dp else 176.dp
                            val posterWidth = if (compact) 84.dp else 96.dp
                            val posterHeight = if (compact) 124.dp else 140.dp
                            val heroOverlap = if (compact) 62.dp else 72.dp
                            val titleSize = if (compact) 18.sp else 20.sp

                            Column(Modifier.fillMaxWidth()) {
                                Box {
                                    AsyncImage(
                                        model = backgroundImage,
                                        contentDescription = "Background",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(heroHeight)
                                            .blur(if (hasBanner) 16.dp else 48.dp)
                                            .alpha(if (hasBanner) 0.6f else 0.75f)
                                    )
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(heroHeight)
                                            .background(
                                                Brush.verticalGradient(
                                                    0.0f to Color.Black.copy(alpha = 0.0f),
                                                    0.4f to Color.Black.copy(alpha = 0.4f),
                                                    1.0f to Color.Black
                                                )
                                            )
                                    )
                                }

                                Box(Modifier.offset(y = (-heroOverlap))) {
                                    Column {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            AsyncImage(
                                                model = episodeData?.coverImage?.bestUrl,
                                                contentDescription = "Cover",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(posterWidth)
                                                    .height(posterHeight)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(AppColors.text.copy(alpha = 0.06f))
                                                    .border(1.dp, AppColors.text.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                            )
                                            Spacer(Modifier.width(16.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = title,
                                                    color = AppColors.text,
                                                    fontSize = titleSize,
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = (-0.3).sp,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.height(14.dp))

                                                Box(
                                                    Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(Color(0xFFF59E0B).copy(alpha = 0.10f))
                                                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.38f), RoundedCornerShape(999.dp))
                                                        .clickable { showWatchlistSheet = true }
                                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (episodeData?.folder != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                            null,
                                                            tint = Color(0xFFF59E0B),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = watchlistButtonLabel,
                                                            color = AppColors.text.copy(alpha = 0.94f),
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(16.dp))

                                        if (infoChips.isNotEmpty()) {
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                infoChips.forEach { chip ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(AppColors.text.copy(alpha = 0.06f))
                                                            .border(
                                                                width = 0.5.dp,
                                                                color = AppColors.text.copy(alpha = 0.1f),
                                                                shape = RoundedCornerShape(999.dp)
                                                            )
                                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = chip,
                                                            color = AppColors.text.copy(alpha = 0.75f),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(14.dp))
                                        }

                                        if (anime?.genres?.isNotEmpty() == true) {
                                            Text(
                                                text = "Genres",
                                                color = AppColors.text.copy(alpha = 0.94f),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                anime.genres.forEach { genre ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(AppColors.text.copy(alpha = 0.045f))
                                                            .border(
                                                                width = 1.dp,
                                                                color = AppColors.text.copy(alpha = 0.10f),
                                                                shape = RoundedCornerShape(6.dp)
                                                            )
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = genre,
                                                            color = AppColors.text.copy(alpha = 0.66f),
                                                            fontSize = 12.sp,
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(14.dp))
                                        }

                                        if (animeDescription.isNotBlank()) {
                                            Text(
                                                text = "Synopsis",
                                                color = AppColors.text.copy(alpha = 0.94f),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = animeDescription,
                                                color = AppColors.text.copy(alpha = 0.62f),
                                                fontSize = 13.sp,
                                                lineHeight = 20.sp,
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            )
                                        } else {
                                            Text(
                                                text = "No synopsis available.",
                                                color = Color.Gray,
                                                fontSize = 13.sp,
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            )
                                        }

                                        Spacer(Modifier.height(20.dp))
                                    }
                                }
                            }
                        }

                        if (showWatchlistSheet) {
                            WatchlistBottomSheet(
                                currentFolder = episodeData?.folder,
                                onSelect = { folder ->
                                    showWatchlistSheet = false
                                    viewModel.updateWatchlistStatus(folder)
                                },
                                onDismiss = { showWatchlistSheet = false }
                            )
                        }
                    }

                    "episodes" -> {
                        val episodes = uiState.episodeData?.episodes ?: emptyList()
                        val totalEpisodes = episodes.size
                        val episodesPerPage = 100
                        val pageGroups = remember(totalEpisodes) {
                            if (totalEpisodes > 0) (1..totalEpisodes step episodesPerPage).toList() else listOf(1)
                        }
                        val currentEpisodePageStart = remember(totalEpisodes, uiState.currentEpisodeNumber) {
                            if (totalEpisodes > 0) (((uiState.currentEpisodeNumber - 1) / episodesPerPage) * episodesPerPage) + 1 else 1
                        }
                        var searchQuery by remember(episodes) { mutableStateOf("") }
                        var isAscending by remember(episodes) { mutableStateOf(true) }
                        var currentPageStart by remember(totalEpisodes, uiState.currentEpisodeNumber) {
                            mutableStateOf(currentEpisodePageStart)
                        }
                        var isPageDropdownExpanded by remember { mutableStateOf(false) }
                        var hasScrolled by remember { mutableStateOf(false) }
                        var pageDropdownAnchorSize by remember { mutableStateOf(IntSize.Zero) }
                        var pageDropdownAnchorOffset by remember { mutableStateOf(IntOffset.Zero) }
                        val listState = rememberLazyListState()
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        val headerItemCount = 1

                        val visibleEpisodes = remember(episodes, searchQuery, isAscending, currentPageStart) {
                            val baseEpisodes = if (searchQuery.isBlank()) {
                                episodes.filter { episode ->
                                    episode.number in currentPageStart until (currentPageStart + episodesPerPage)
                                }
                            } else {
                                episodes.filter { episode ->
                                    val episodeTitle = episode.resolvedTitleOrNull().orEmpty()
                                    episode.number.toString().contains(searchQuery) ||
                                            episodeTitle.contains(searchQuery, ignoreCase = true)
                                }
                            }
                            if (isAscending) baseEpisodes.sortedBy { it.number } else baseEpisodes.sortedByDescending { it.number }
                        }

                        LaunchedEffect(searchQuery, currentEpisodePageStart) {
                            if (searchQuery.isBlank() && currentPageStart != currentEpisodePageStart) {
                                currentPageStart = currentEpisodePageStart
                            }
                        }

                        LaunchedEffect(searchQuery, isAscending, currentPageStart) {
                            if (visibleEpisodes.isNotEmpty() || totalEpisodes > 0) {
                                listState.scrollToItem(0)
                            }
                        }

                        LaunchedEffect(
                            uiState.activeSidePanel,
                            searchQuery,
                            isAscending,
                            currentPageStart,
                            isPageDropdownExpanded
                        ) {
                            if (uiState.activeSidePanel == "episodes" && !hasScrolled) {
                                val currentEpIndex =
                                    visibleEpisodes.indexOfFirst { it.number == uiState.currentEpisodeNumber }
                                if (currentEpIndex >= 0) {
                                    listState.animateScrollToItem(currentEpIndex + headerItemCount)
                                }
                                hasScrolled = true
                            }
                        }

                        LaunchedEffect(uiState.activeSidePanel) {
                            if (uiState.activeSidePanel != "episodes") {
                                hasScrolled = false
                                isPageDropdownExpanded = false
                            }
                        }

                        var outerBoxOffset by remember { mutableStateOf(IntOffset.Zero) }
                        Box(Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                            val pos = coordinates.positionInRoot()
                            outerBoxOffset = IntOffset(pos.x.toInt(), pos.y.toInt())
                        }) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (totalEpisodes == 0) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillParentMaxSize()
                                                .padding(top = 48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (uiState.isLoading || uiState.episodeData == null) "Loading episodes..." else "No episodes found",
                                                color = Color.Gray,
                                            )
                                        }
                                    }
                                } else {
                                    item {
                                        Box(Modifier.fillMaxWidth()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                // Apple TV Range & Sub/Dub Header Box
                                                Box(
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .onGloballyPositioned { coordinates ->
                                                            pageDropdownAnchorSize = coordinates.size
                                                            val posRoot = coordinates.positionInRoot()
                                                            pageDropdownAnchorOffset = IntOffset(
                                                                (posRoot.x - outerBoxOffset.x).toInt(),
                                                                (posRoot.y - outerBoxOffset.y).toInt()
                                                            )
                                                        }
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(AppColors.text.copy(alpha = 0.045f))
                                                        .border(
                                                            BorderStroke(
                                                                width = 1.dp,
                                                                brush = Brush.verticalGradient(
                                                                    listOf(
                                                                        AppColors.text.copy(alpha = 0.16f),
                                                                        AppColors.text.copy(alpha = 0.06f)
                                                                    )
                                                                )
                                                            ),
                                                            shape = RoundedCornerShape(16.dp)
                                                        )
                                                        .clickable(enabled = searchQuery.isBlank() && pageGroups.size > 1) {
                                                            isPageDropdownExpanded = !isPageDropdownExpanded
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                                ) {
                                                    Row(
                                                        Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            val end =
                                                                (currentPageStart + episodesPerPage - 1).coerceAtMost(
                                                                    totalEpisodes
                                                                )
                                                            Text(
                                                                text = if (searchQuery.isBlank()) "Episodes $currentPageStart–$end" else "Search results",
                                                                color = AppColors.text,
                                                                fontSize = 15.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                letterSpacing = (-0.2).sp,
                                                            )
                                                            Spacer(Modifier.height(3.dp))
                                                            Text(
                                                                text = if (searchQuery.isBlank()) "$totalEpisodes total episodes" else "${visibleEpisodes.size} matching",
                                                                color = AppColors.text.copy(alpha = 0.50f),
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }

                                                        if (hasDubServers && activeWatchLang.isNotBlank()) {
                                                            val langLabel = activeWatchLang.uppercase()
                                                            Box(
                                                                modifier = Modifier
                                                                    .padding(start = 8.dp)
                                                                    .clip(RoundedCornerShape(999.dp))
                                                                    .background(AppColors.text.copy(alpha = 0.12f))
                                                                    .border(
                                                                        BorderStroke(
                                                                            width = 1.dp,
                                                                            brush = Brush.verticalGradient(
                                                                                listOf(
                                                                                    AppColors.text.copy(alpha = 0.35f),
                                                                                    AppColors.text.copy(alpha = 0.08f)
                                                                                )
                                                                            )
                                                                        ),
                                                                        shape = RoundedCornerShape(999.dp)
                                                                    )
                                                                    .clickable { viewModel.switchAudioLang(if (activeWatchLang.lowercase() == "dub") "sub" else "dub") }
                                                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = langLabel,
                                                                        color = AppColors.text,
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                    )
                                                                    Icon(
                                                                        Icons.Default.KeyboardArrowDown,
                                                                        contentDescription = "Switch sub/dub",
                                                                        tint = AppColors.text.copy(alpha = 0.70f),
                                                                        modifier = Modifier.size(14.dp),
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        if (searchQuery.isBlank() && pageGroups.size > 1) {
                                                            Icon(
                                                                imageVector = if (isPageDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                                contentDescription = "Select range",
                                                                tint = AppColors.text.copy(alpha = 0.70f)
                                                            )
                                                        }
                                                    }
                                                }

                                                // Apple TV Search Row
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    OutlinedTextField(
                                                        value = searchQuery,
                                                        onValueChange = {
                                                            searchQuery = it
                                                            if (it.isNotBlank()) {
                                                                isPageDropdownExpanded = false
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f).height(44.dp),
                                                        placeholder = {
                                                            Text(
                                                                "Search episodes",
                                                                color = AppColors.text.copy(alpha = 0.40f),
                                                                fontSize = 13.sp
                                                            )
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                Icons.Default.Search,
                                                                null,
                                                                tint = AppColors.text.copy(alpha = 0.45f),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        },
                                                        trailingIcon = {
                                                            if (searchQuery.isNotEmpty()) {
                                                                IconButton(onClick = { searchQuery = "" }) {
                                                                    Icon(
                                                                        Icons.Default.Clear,
                                                                        null,
                                                                        tint = AppColors.text.copy(alpha = 0.60f),
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedBorderColor = AppColors.text.copy(alpha = 0.30f),
                                                            unfocusedBorderColor = AppColors.text.copy(alpha = 0.12f),
                                                            focusedContainerColor = AppColors.text.copy(alpha = 0.08f),
                                                            unfocusedContainerColor = AppColors.text.copy(alpha = 0.05f),
                                                            focusedTextColor = AppColors.text,
                                                            unfocusedTextColor = AppColors.text,
                                                            cursorColor = AppColors.text
                                                        ),
                                                        shape = RoundedCornerShape(14.dp),
                                                        singleLine = true
                                                    )

                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(AppColors.text.copy(alpha = 0.04f))
                                                            .border(
                                                                BorderStroke(
                                                                    width = 1.dp,
                                                                    brush = Brush.verticalGradient(
                                                                        listOf(
                                                                            AppColors.text.copy(alpha = 0.22f),
                                                                            AppColors.text.copy(alpha = 0.05f)
                                                                        )
                                                                    )
                                                                ),
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                            .clickable { isAscending = !isAscending },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isAscending) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                            contentDescription = if (isAscending) "Ascending" else "Descending",
                                                            tint = AppColors.text.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }

                                        }
                                    }
                                    if (visibleEpisodes.isEmpty()) {
                                        item {
                                            Box(
                                                modifier = Modifier
                                                    .fillParentMaxWidth()
                                                    .padding(top = 48.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("No matching episodes", color = AppColors.text.copy(alpha = 0.40f))
                                            }
                                        }
                                    } else {
                                        items(visibleEpisodes, key = { it.number }) { episode ->
                                            val isSelected = episode.number == uiState.currentEpisodeNumber
                                            val cover = uiState.episodeData?.anime?.coverImage?.bestUrl
                                            val thumbnail = uiState.thumbnails[episode.number.toString()] ?: cover

                                            // Apple TV Glass Card Episode Item
                                            Row(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (isSelected) Color(0xFFF59E0B).copy(alpha = 0.09f)
                                                        else AppColors.text.copy(alpha = 0.035f)
                                                    )
                                                    .border(
                                                        BorderStroke(
                                                            width = if (isSelected) 1.2.dp else 1.dp,
                                                            brush = Brush.verticalGradient(
                                                                listOf(
                                                                    if (isSelected) Color(0xFFF59E0B).copy(alpha = 0.65f)
                                                                    else AppColors.text.copy(alpha = 0.13f),
                                                                    AppColors.text.copy(alpha = if (isSelected) 0.10f else 0.03f)
                                                                )
                                                            )
                                                        ),
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .tvFocusableClick(
                                                        shape = RoundedCornerShape(14.dp),
                                                        onClick = { viewModel.onEpisodeSelected(episode.number) },
                                                    )
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (thumbnail != null) {
                                                    AsyncImage(
                                                        model = thumbnail,
                                                        contentDescription = "Episode ${episode.number} Thumbnail",
                                                        modifier = Modifier
                                                            .width(92.dp)
                                                            .aspectRatio(16f / 9f)
                                                            .clip(RoundedCornerShape(10.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(92.dp)
                                                            .aspectRatio(16f / 9f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                Brush.linearGradient(
                                                                    listOf(Color(0xFF1E1E2E), Color(0xFF161626))
                                                                )
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "${episode.number}",
                                                            color = AppColors.text.copy(alpha = 0.5f),
                                                            fontSize = 20.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                    Spacer(Modifier.width(10.dp))

                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        "Episode ${episode.number}",
                                                        color = AppColors.text,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )
                                                    val title = episode.resolvedTitleOrNull()
                                                    if (!title.isNullOrBlank()) {
                                                        Spacer(Modifier.height(3.dp))
                                                        Text(
                                                            title,
                                                            color = AppColors.text.copy(alpha = if (isSelected) 0.70f else 0.45f),
                                                            fontSize = 12.sp,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                if (isSelected) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        "NOW",
                                                        color = Color(0xFFF59E0B),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.6.sp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } // end LazyColumn

                            // Floating dropdown — sibling of LazyColumn so it draws on top of episode list
                            if (searchQuery.isBlank() && isPageDropdownExpanded && pageGroups.size > 1) {
                                val pageDropdownVisibleItems = 4
                                val pageDropdownItemHeight = 56.dp

                                LazyColumn(
                                    modifier = Modifier
                                        .zIndex(10f)
                                        .offset {
                                            IntOffset(
                                                x = pageDropdownAnchorOffset.x,
                                                y = pageDropdownAnchorOffset.y + pageDropdownAnchorSize.height + with(
                                                    density
                                                ) { 4.dp.roundToPx() }
                                            )
                                        }
                                        .width(with(density) { pageDropdownAnchorSize.width.toDp() })
                                        .heightIn(max = pageDropdownItemHeight * pageDropdownVisibleItems)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MizukiPlayerTokens.Glass),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    items(pageGroups, key = { it }) { start ->
                                        val end = (start + episodesPerPage - 1).coerceAtMost(totalEpisodes)
                                        val isSelected = start == currentPageStart
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = pageDropdownItemHeight)
                                                .clickable {
                                                    currentPageStart = start
                                                    isPageDropdownExpanded = false
                                                }
                                                .padding(horizontal = 16.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Episodes $start - $end",
                                                color = AppColors.text,
                                                fontSize = 15.sp,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    null,
                                                    tint = AppColors.text,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } // end outer Box
                    }

                    else -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select an option", color = AppColors.text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MizukiDesktopSidePanel(
    uiState: WatchUiState,
    viewModel: WatchViewModel,
    activePanel: String,
    currentLang: String,
    showLangSelector: Boolean,
) {
    Column(Modifier.fillMaxSize().background(Color.Transparent)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.text.copy(alpha = 0.06f))
                    .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
                    .padding(3.dp),
            ) {
                DesktopPanelTab("Episodes", activePanel == "episodes") {
                    viewModel.toggleSidePanel("episodes")
                }
                DesktopPanelTab("Info", activePanel == "info") {
                    viewModel.toggleSidePanel("info")
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { viewModel.toggleSidePanel(null) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppColors.text.copy(alpha = 0.07f))
                    .border(1.dp, AppColors.text.copy(alpha = 0.13f), CircleShape),
            ) {
                Icon(Icons.Default.Close, "Close panel", tint = AppColors.text, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = AppColors.text.copy(alpha = 0.08f))
        AnimatedContent(
            targetState = activePanel,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.weight(1f),
        ) { panel ->
            if (panel == "info") {
                MizukiDesktopInfoPanel(uiState, viewModel)
            } else {
                EpisodeListContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    currentLang = currentLang,
                    onLangChange = { viewModel.switchAudioLang(it) },
                    showLangSelector = showLangSelector,
                    showPortraitOverview = false,
                )
            }
        }
    }
}

@Composable
private fun DesktopPanelTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) AppColors.text.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(
                    1.dp,
                    MizukiPlayerTokens.Amber.copy(alpha = 0.38f),
                    RoundedCornerShape(999.dp),
                ) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) AppColors.text else MizukiPlayerTokens.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun MizukiDesktopInfoPanel(uiState: WatchUiState, viewModel: WatchViewModel) {
    val episodeData = uiState.episodeData
    val anime = episodeData?.anime
    val title = anime?.resolveDisplayTitle()?.takeIf { it.isNotBlank() }
        ?: episodeData?.title?.resolveDisplayTitle()?.takeIf { it.isNotBlank() }
        ?: "Unknown title"
    val banner = episodeData?.bannerImage?.takeIf { it.isNotBlank() && it != "null" }
        ?: episodeData?.coverImage?.bestUrl
    val cover = episodeData?.coverImage?.bestUrl
    val synopsis = stripWatchInfoHtml(anime?.description)
    val chips = listOfNotNull(
        anime?.format?.takeIf { it.isNotBlank() }?.prettyInfoLabel(),
        anime?.status?.takeIf { it.isNotBlank() }?.prettyInfoLabel(),
        anime?.epCount?.let { "$it eps" },
        anime?.duration?.takeIf { it.isNotBlank() }?.let { if (it.contains("min", true)) it else "$it min" },
        anime?.season?.takeIf { it.isNotBlank() }?.prettyInfoLabel(),
        anime?.seasonYear?.toString(),
        anime?.score?.let { "$it%" },
    )
    var showWatchlistSheet by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Box(Modifier.fillMaxWidth().height(230.dp)) {
                AsyncImage(
                    model = banner,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(154.dp).blur(18.dp).alpha(0.72f),
                )
                Box(
                    Modifier.fillMaxWidth().height(176.dp).background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xFF101216).copy(alpha = 0.55f), Color(0xFF101216)),
                        ),
                    ),
                )
                Row(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AsyncImage(
                        model = cover,
                        contentDescription = "$title cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 96.dp, height = 140.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppColors.text.copy(alpha = 0.05f))
                            .border(1.dp, AppColors.text.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                        Text(
                            title,
                            color = AppColors.text,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showWatchlistSheet = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.text),
                            border = BorderStroke(1.dp, MizukiPlayerTokens.Amber.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            Icon(
                                if (episodeData?.folder != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                null,
                                tint = MizukiPlayerTokens.Amber,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(episodeData?.folder ?: "Watchlist", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (chips.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        chips.forEach { chip -> MizukiInfoChip(chip) }
                    }
                }
                if (!anime?.genres.isNullOrEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Genres", color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            anime.genres.orEmpty().forEach { genre -> MizukiInfoChip(genre) }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Synopsis", color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        synopsis.ifBlank { "No synopsis available." },
                        color = MizukiPlayerTokens.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
    }

    if (showWatchlistSheet) {
        WatchlistBottomSheet(
            currentFolder = episodeData?.folder,
            onSelect = { folder ->
                showWatchlistSheet = false
                viewModel.updateWatchlistStatus(folder)
            },
            onDismiss = { showWatchlistSheet = false },
        )
    }
}

@Composable
private fun MizukiInfoChip(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.text.copy(alpha = 0.045f))
            .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(text, color = MizukiPlayerTokens.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AndroidWatchPageLayout(
    uiState: WatchUiState,
    viewModel: WatchViewModel,
    animeId: String,
    offlinePath: String?,
    isPremiumUser: Boolean,
    allowLandscapeTabs: Boolean,
    onFullscreenToggle: () -> Unit,
    onBack: () -> Unit,
    onExit: () -> Unit,
) {
    var commentsSheetOpen by remember { mutableStateOf(false) }
    var downloadSheetOpen by remember { mutableStateOf(false) }
    var showMegaplayReportDialog by remember { mutableStateOf(false) }
    var activePlayerState by remember(uiState.playbackGeneration) { mutableStateOf<VideoPlayerState?>(null) }
    val launchExternalPlayer: (() -> Unit)? = rememberExternalPlayerLauncher(viewModel) {
        activePlayerState?.takeIf { it.hasLoadedMedia }?.let { it.seekTarget ?: it.position }
    }.takeUnless { com.r3ap3redit.anisurgex.platform.isQuestBuild }
    val playerKey = "$animeId-${uiState.currentEpisodeNumber}-${offlinePath ?: "online"}"

    val activeWatchLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub"
    val dubServers = uiState.servers.filter { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) }
    val hasDubServers = dubServers.isNotEmpty()
    val currentServerIsMegaplay = uiState.currentServer.equals("megaplay", ignoreCase = true) ||
            uiState.currentServer.equals("megaplay-dub", ignoreCase = true)
    val shareAnimeTitle = uiState.episodeData?.title?.resolveDisplayTitle().orEmpty()

    if (uiState.playbackReportOpen) {
        // Snapshot once per open so the text doesn't shift while the user is reading/copying it.
        val reportText = remember { PlaybackReport.build(uiState, activePlayerState, shareAnimeTitle) }
        var copied by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = viewModel::dismissPlaybackReport,
            containerColor = MizukiPlayerTokens.Glass,
            shape = MizukiPlayerTokens.PanelShape,
            title = { Text("Report a playback problem", color = AppColors.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "If the picture is black, wait about 5 seconds on the episode first, then copy. No links or account info.",
                        color = MizukiPlayerTokens.TextSecondary,
                        fontSize = 12.sp,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.4f))
                            .border(1.dp, MizukiPlayerTokens.Border, RoundedCornerShape(12.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    ) {
                        Text(reportText, color = AppColors.text.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.submitPlaybackReport(reportText) }) {
                    Text("Send", color = MizukiPlayerTokens.Amber, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        com.r3ap3redit.anisurgex.platform.copyToClipboard(reportText)
                        copied = true
                    }) { Text(if (copied) "Copied" else "Copy", color = AppColors.text) }
                    TextButton(onClick = viewModel::dismissPlaybackReport) {
                        Text("Cancel", color = MizukiPlayerTokens.TextSecondary)
                    }
                }
            },
        )
    }

    if (showMegaplayReportDialog) {
        AlertDialog(
            onDismissRequest = { showMegaplayReportDialog = false },
            containerColor = MizukiPlayerTokens.Glass,
            shape = MizukiPlayerTokens.PanelShape,
            title = { Text("Report MegaPlay", color = AppColors.text, fontWeight = FontWeight.Bold) },
            text = { Text("Is this anime/episode not playing on MegaPlay?", color = MizukiPlayerTokens.TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showMegaplayReportDialog = false
                        viewModel.reportMegaplayNotPlaying()
                    },
                ) { Text("Yes, report", color = MizukiPlayerTokens.Amber, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showMegaplayReportDialog = false }) {
                    Text("Cancel", color = MizukiPlayerTokens.TextSecondary)
                }
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val useLandscapeTabs = !uiState.isFullscreen &&
                uiState.offlinePath == null &&
                allowLandscapeTabs &&
                maxWidth > maxHeight

        // Keep the player at a fixed position in the composition tree so it is never
        // unmounted/remounted when fullscreen or orientation changes (which would destroy
        // and recreate the SurfaceView, causing mpv to lose its surface and crash with
        // "Missing surface pointer"). This mirrors the approach used by the W2G player.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!uiState.isFullscreen && useLandscapeTabs) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    } else Modifier
                )
                .then(
                    if (uiState.isFullscreen) Modifier.background(Color.Black)
                    else Modifier.background(AppColors.backgroundGradient)
                )
        ) {
            Column(
                modifier = Modifier
                    .weight(if (useLandscapeTabs) 0.62f else 1f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            when {
                                uiState.isFullscreen -> Modifier.weight(1f)
                                useLandscapeTabs -> Modifier.fillMaxSize()
                                else -> Modifier.aspectRatio(16f / 9f)
                            }
                        )
                ) {
                    key(playerKey) {
                        WatchVideoPlayer(
                            uiState = uiState,
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize(),
                            isPremiumUser = isPremiumUser,
                            onFullscreenToggle = onFullscreenToggle,
                            onBack = onBack,
                            onExit = onExit,
                            onInfoClick = {},
                            onEpisodesClick = {
                                if (uiState.isFullscreen) viewModel.setFullscreen(false)
                            },
                            onCommentsClick = { commentsSheetOpen = true },
                            showPlayerLibraryActions = uiState.isFullscreen,
                            showFullscreenButton = true,
                            compactControls = !uiState.isFullscreen,
                            onPlayerStateReady = { activePlayerState = it },
                        )
                    }
                }

                if (!uiState.isFullscreen && !useLandscapeTabs && uiState.offlinePath == null) {
                    EpisodeListContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onCommentsClick = { commentsSheetOpen = true },
                        onPlayExternalClick = launchExternalPlayer,
                        onDownloadClick = if (currentServerIsMegaplay) {
                            { showMegaplayReportDialog = true }
                        } else {
                            { downloadSheetOpen = true }
                        },
                        downloadActionLabel = if (currentServerIsMegaplay) "Report" else "Download",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        currentLang = activeWatchLang,
                        onLangChange = { viewModel.switchAudioLang(it) },
                        showLangSelector = hasDubServers,
                        showPortraitOverview = true,
                        onSourceClick = { viewModel.toggleSettingsOverlay(SettingsMenuPage.SERVER) },
                        onQualityClick = { viewModel.toggleSettingsOverlay(SettingsMenuPage.QUALITY) },
                        onAudioClick = { viewModel.toggleSettingsOverlay(SettingsMenuPage.AUDIO) },
                        onMoreClick = { viewModel.toggleSettingsOverlay() },
                        onShareClick = {
                            com.r3ap3redit.anisurgex.platform.shareText(
                                text = "$shareAnimeTitle · Episode ${uiState.currentEpisodeNumber}\nhttps://mizuki.to",
                                title = "Share episode",
                            )
                        },
                        onSaveClick = { viewModel.toggleSettingsOverlay(SettingsMenuPage.WATCHLIST) },
                    )
                }
            }

            if (useLandscapeTabs) {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .background(MizukiPlayerTokens.OledBlack)
                ) {
                    EpisodeListContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onCommentsClick = { commentsSheetOpen = true },
                        onPlayExternalClick = launchExternalPlayer,
                        onDownloadClick = if (currentServerIsMegaplay) {
                            { showMegaplayReportDialog = true }
                        } else {
                            { downloadSheetOpen = true }
                        },
                        downloadActionLabel = if (currentServerIsMegaplay) "Report" else "Download",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        currentLang = activeWatchLang,
                        onLangChange = { viewModel.switchAudioLang(it) },
                        showLangSelector = hasDubServers,
                        showPortraitOverview = false,
                    )
                }
            }
        }

        WatchCommentsBottomSheet(
            visible = commentsSheetOpen,
            animeId = animeId,
            episodeNumber = uiState.currentEpisodeNumber,
            onDismiss = { commentsSheetOpen = false },
        )
        // Watch download uses the stream already playing — no server picker (current server + quality/subs only).
        WatchEpisodeDownloadSheet(
            visible = downloadSheetOpen,
            uiState = uiState,
            isPremiumUser = isPremiumUser,
            onDismiss = { downloadSheetOpen = false },
        )

        val downloadTasks by DownloadManager.tasks.collectAsState()
        val activeDownload = downloadTasks.firstOrNull {
            it.animeId == uiState.animeId &&
                it.episodeNumber == uiState.currentEpisodeNumber &&
                it.status != "Finished"
        }
        if (!uiState.isFullscreen && activeDownload != null) {
            MizukiDownloadActivityPanel(
                task = activeDownload,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .widthIn(max = 520.dp),
                onPauseResume = {
                    if (activeDownload.isPaused) DownloadManager.resumeDownload(activeDownload.id)
                    else DownloadManager.pauseDownload(activeDownload.id)
                },
                onCancel = { DownloadManager.cancelDownload(activeDownload.id) },
            )
        }

        AnimatedWatchSettingsOverlay(visible = uiState.showSettingsOverlay) {
            val isOffline = uiState.offlinePath != null
            val servers = if (isOffline) emptyList() else uiState.visibleServers
            val ps = activePlayerState
            val launchSubtitlePicker = com.r3ap3redit.anisurgex.platform.rememberSubtitleFilePicker { path, name ->
                viewModel.addExternalSubtitle(path, name)
            }
            SettingsOverlay(
                uiState = uiState,
                currentLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub",
                showAudioLangSelector = uiState.offlinePath == null && uiState.servers.any { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) },
                onAudioLangSelected = viewModel::switchAudioLang,
                servers = servers,
                onDismiss = viewModel::dismissSettingsOverlay,
                onQualitySelected = { quality ->
                    ps?.let { viewModel.saveCurrentPosition(it.position) }
                    viewModel.setQuality(quality)
                },
                onSubtitleSelected = { url ->
                    val selectedSub = uiState.availableSubtitles.firstOrNull { it.url == url }
                    val lang = selectedSub?.title ?: selectedSub?.resolvedLang
                    viewModel.setSubtitle(url, lang)
                },
                onServerSelected = { serverId ->
                    if (isOffline) return@SettingsOverlay
                    viewModel.switchServer(serverId)
                },
                onSpeedSelected = { viewModel.setSpeed(it) },
                onCycleAudio = { ps?.let { it.cycleAudio = true } },
                audioTracks = ps?.audioTracks ?: emptyList(),
                selectedAudioTrack = ps?.selectedAudioTrack,
                onAudioTrackSelected = { ps?.selectedAudioTrack = it },
                subtitleTracks = ps?.subtitleTracks ?: emptyList(),
                selectedSubtitleTrack = ps?.selectedSubtitleTrack,
                onSubtitleTrackSelected = { id ->
                    ps?.selectedSubtitleTrack = id
                    viewModel.rememberSubtitleLanguage(ps?.subtitleTracks?.firstOrNull { it.first == id }?.second)
                },
                onSubtitleSizeSelected = { viewModel.setSubtitleSize(it) },
                onAddExternalSubtitle = { launchSubtitlePicker() },
                onWatchlistStatusSelected = { folder -> viewModel.updateWatchlistStatus(folder) },
                onAutoPlayToggle = { viewModel.setAutoPlay(it) },
                onAutoNextToggle = { viewModel.setAutoNext(it) },
                onAutoSkipIntroToggle = { viewModel.setAutoSkipIntro(it) },
                onAutoSkipOutroToggle = { viewModel.setAutoSkipOutro(it) },
                onVideoScaleModeSelected = { viewModel.setVideoScaleMode(it) },
                onPlayerEnhancementsChanged = viewModel::setSessionPlayerEnhancements,
                onPlayerUtilitiesChanged = viewModel::setSessionPlayerUtilities,
                onScreenshot = { ps?.let { it.screenshotRequestCount++ } },
                onSleepTimerChanged = viewModel::setSleepTimer,
                onSleepAfterEpisodeChanged = viewModel::setSleepAfterEpisode,
                onPlayExternal = launchExternalPlayer,
                onReportPlayback = viewModel::openPlaybackReport,
                onDownloadSubtitle = { viewModel.downloadSubtitleTrack(it) },
            )
        }
    }
}

@Composable
private fun InlineServerSelector(
    servers: List<ServerInfo>,
    currentServerId: String,
    autoServerMode: Boolean = false,
    currentLang: String,
    onLangChange: (String) -> Unit,
    onServerSelected: (String) -> Unit,
) {
    val autoRow = servers.filter {
        it.id.equals(com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_ID, ignoreCase = true)
    }
    val nonAuto = servers.filter {
        !it.id.equals(com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_ID, ignoreCase = true)
    }
    val subServers = nonAuto.filter { !com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) }
    val dubServers = nonAuto.filter { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) }
    val activeLang = when (currentLang.lowercase()) {
        "dub" -> "dub"
        else -> "sub"
    }
    val langServers = if (activeLang == "dub") dubServers else subServers
    // Auto always first; language tab filters real servers only.
    val visibleServers = autoRow + langServers

    val compactServerBar = com.r3ap3redit.anisurgex.platform.isAndroidPlatform &&
        !com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0C0C12).copy(alpha = 0.95f))
            .padding(top = if (compactServerBar) 8.dp else 10.dp, bottom = if (compactServerBar) 8.dp else 10.dp),
    ) {
        if (visibleServers.isEmpty() && subServers.isEmpty() && dubServers.isEmpty()) return@Column

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (visibleServers.isNotEmpty()) {
                ServerChipRow(
                    servers = visibleServers,
                    currentServerId = currentServerId,
                    autoServerMode = autoServerMode,
                    onServerSelected = onServerSelected,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = "No ${activeLang.uppercase()} servers",
                    color = AppColors.text.copy(alpha = 0.45f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ServerChipRow(
    servers: List<ServerInfo>,
    currentServerId: String,
    autoServerMode: Boolean = false,
    onServerSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            servers.forEach { server ->
                val isAuto = server.id.equals(
                    com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_ID,
                    ignoreCase = true,
                )
                val isSelected = if (isAuto) {
                    autoServerMode
                } else {
                    !autoServerMode && server.id.equals(currentServerId, ignoreCase = true)
                }
                val chipShape = RoundedCornerShape(50)
                val activeAccent = MizukiPlayerTokens.Amber
                Box(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(
                                    listOf(activeAccent, activeAccent.copy(alpha = 0.85f))
                                )
                            } else {
                                SolidColor(MizukiPlayerTokens.GlassLight)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) AppColors.text.copy(alpha = 0.4f) else MizukiPlayerTokens.Border,
                            shape = chipShape,
                        )
                        .clickable { onServerSelected(server.id) }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(
                        // Sub/Dub is shown via the language control, not the chip name.
                        text = if (isAuto) "Auto" else server.baseDisplayName,
                        color = if (isSelected) Color.Black else AppColors.text.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }

        if (scrollState.maxValue > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(28.dp)
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, MizukiPlayerTokens.OledBlack),
                        )
                    )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchCommentsBottomSheet(
    visible: Boolean,
    animeId: String,
    episodeNumber: Int,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val focusManager = LocalFocusManager.current

    ModalBottomSheet(
        onDismissRequest = {
            focusManager.safeClearFocus(force = true)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.32f),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isDesktopPlatform) 24.dp else 0.dp)
                .padding(bottom = if (isDesktopPlatform) 20.dp else 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetHeight = if (isDesktopPlatform) {
                (maxHeight * 0.82f).coerceIn(420.dp, 560.dp)
            } else {
                // Material's partially-expanded anchor is the initial one; the taller content
                // gives the user a real second anchor that expands to almost full safe height.
                (maxHeight * 0.96f).coerceAtLeast(420.dp)
            }
            val sheetWidth = if (isDesktopPlatform) {
                maxWidth.coerceAtMost(520.dp)
            } else {
                maxWidth
            }
            Column(
                modifier = Modifier
                    .width(sheetWidth)
                    .height(sheetHeight)
                    .mizukiGlass(
                        RoundedCornerShape(
                            topStart = 22.dp,
                            topEnd = 22.dp,
                            bottomStart = if (isDesktopPlatform) 22.dp else 0.dp,
                            bottomEnd = if (isDesktopPlatform) 22.dp else 0.dp,
                        ),
                    ),
            ) {
                // Drag affordance
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(AppColors.text.copy(alpha = 0.18f)),
                    )
                }
                WatchCommentsPanel(
                    animeId = animeId,
                    episodeNumber = episodeNumber,
                    onClose = {
                        focusManager.safeClearFocus(force = true)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WatchCommentsPanel(
    animeId: String,
    episodeNumber: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fastUserId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        fastUserId = AppComponent.sessionStore.get()?.let { "me" }
    }

    val userProfile by produceState<com.r3ap3redit.anisurgex.data.models.UserProfile?>(null) {
        val result = AppComponent.authService.checkSession()
        value = if (result is SessionCheckResult.Valid) result.user else null
    }

    Box(modifier) {
        CommentsSection(
            animeId = animeId,
            episodeNumber = episodeNumber,
            userId = userProfile?.effectiveId ?: fastUserId,
            username = userProfile?.username,
            userPfp = userProfile?.avatar,
            userFrameUrl = userProfile?.equippedFrameUrl,
            userOuterFrameUrl = userProfile?.equippedOuterFrameUrl,
            onClose = onClose,
        )
    }
}

@Composable
private fun WatchEpisodeActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val activeProgress = progress?.takeIf { it in 0f..1f && it < 1f }
    val buttonShape = RoundedCornerShape(50)
    val accent = MizukiPlayerTokens.Amber
    Box(
        modifier = modifier
            .height(if (compact) 44.dp else 48.dp)
            .clip(buttonShape)
            .background(MizukiPlayerTokens.GlassLight)
            .border(1.dp, accent.copy(alpha = 0.35f), buttonShape)
            .clickable(onClick = onClick),
    ) {
        activeProgress?.let { fraction ->
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(accent.copy(alpha = 0.15f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(accent.copy(alpha = 0.45f)),
            )
        }
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = if (compact) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.ifBlank { "External player" },
                tint = accent,
                modifier = Modifier.size(if (compact) 17.dp else 19.dp),
            )
            if (label.isNotBlank()) {
                Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
                Text(
                    text = label,
                    color = AppColors.text,
                    fontSize = if (compact) 13.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchEpisodeDownloadSheet(
    visible: Boolean,
    uiState: WatchUiState,
    isPremiumUser: Boolean,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    val qualityOptions = remember(uiState.availableQualities) {
        uiState.availableQualities.map { it.first }.distinct()
    }
    // The Mizuki flow prefers 1080p while still respecting providers that do not offer it.
    var selectedQuality by remember(uiState.currentQuality, qualityOptions) {
        mutableStateOf(
            qualityOptions.find { it.contains("1080", ignoreCase = true) }
                ?: qualityOptions.find { it.equals(uiState.currentQuality, ignoreCase = true) }
                ?: qualityOptions.firstOrNull()
                ?: uiState.currentQuality
                    .ifBlank { "Auto" }
        )
    }
    // Resolve the URL+headers for the selected quality
    val stream = remember(uiState.streamingData, uiState.availableQualities, selectedQuality) {
        resolveWatchStreamQuality(uiState, selectedQuality)
    }
    val serverLabel = remember(uiState.currentServer, uiState.servers) {
        uiState.servers.firstOrNull { it.id.equals(uiState.currentServer, ignoreCase = true) }?.displayName
            ?: uiState.currentServer.ifBlank { "Current server" }
    }
    val audioMode = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub"
    val subtitleOptions = remember(uiState.availableSubtitles) {
        uiState.availableSubtitles
            .mapNotNull { sub -> (sub.title ?: sub.resolvedLang)?.takeIf { it.isNotBlank() } }
            .distinct()
    }
    var selectedSubtitleLabels by remember(stream, subtitleOptions, uiState.currentSubtitleUrl) {
        mutableStateOf(
            buildSet {
                uiState.availableSubtitles.forEach { sub ->
                    val label = sub.title ?: sub.resolvedLang
                    if (!label.isNullOrBlank() && sub.url == uiState.currentSubtitleUrl) add(label)
                }
                if (isEmpty()) {
                    when {
                        "English" in subtitleOptions -> add("English")
                        subtitleOptions.isNotEmpty() -> add(subtitleOptions.first())
                    }
                }
            },
        )
    }
    var shouldRequestStoragePermission by remember { mutableStateOf(false) }
    var shouldRequestNotificationPermission by remember { mutableStateOf(false) }
    var qualityDropdownExpanded by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayTitle = uiState.episodeData?.title?.resolveDisplayTitle()
        ?: uiState.offlineTitle
        ?: "Anime"
    val qualitySizeMb = remember(selectedQuality) {
        when {
            selectedQuality.contains("1080", ignoreCase = true) -> 780
            selectedQuality.contains("720", ignoreCase = true) -> 410
            selectedQuality.contains("480", ignoreCase = true) -> 220
            selectedQuality.contains("360", ignoreCase = true) -> 150
            else -> 410
        }
    }
    val freeStorageBytes = remember { runCatching { getFreeDiskSpace() }.getOrDefault(0L) }

    fun startDownloadNow() {
        val resolved = stream ?: return
        val animeId = uiState.animeId.ifBlank { uiState.episodeData?.animeId.orEmpty() }
        val anilistId = uiState.streamingAnilistId
            ?: uiState.episodeData?.anilistId
            ?: uiState.episodeData?.anime?.anilistId
            ?: 0
        // Never send the virtual "auto" id to the downloader — use the resolved stream server.
        val downloadServer = uiState.currentServer
            .takeIf { it.isNotBlank() && !it.isAutoServer() }
            ?: return
        val prefetchedSubs = uiState.availableSubtitles.mapNotNull { sub ->
            val url = sub.url?.trim().orEmpty()
            if (url.isBlank()) return@mapNotNull null
            val label = (sub.title ?: sub.resolvedLang)?.trim().orEmpty().ifBlank { "Default" }
            if (selectedSubtitleLabels.isNotEmpty() &&
                selectedSubtitleLabels.none { it.equals(label, ignoreCase = true) }
            ) {
                return@mapNotNull null
            }
            url to label
        }
        com.r3ap3redit.anisurgex.utils.DownloadManager.startDownload(
            animeId = animeId,
            anilistId = anilistId,
            episodeNumber = uiState.currentEpisodeNumber,
            title = displayTitle,
            coverImage = uiState.episodeData?.coverImage?.bestUrl
                ?: uiState.episodeData?.anime?.coverImage?.bestUrl,
            server = downloadServer,
            subtitleLabels = selectedSubtitleLabels.toList(),
            audioLang = if (audioMode == "dub") "eng" else "jpn",
            downloadFonts = true,
            headers = resolved.headers,
            m3u8Url = resolved.url,
            preferBatchDub = audioMode == "dub",
            useParallelSegments = isPremiumUser,
            subtitleTracks = prefetchedSubs,
        )
        onDismiss()
    }

    if (shouldRequestStoragePermission) {
        com.r3ap3redit.anisurgex.utils.RequestStoragePermission { granted ->
            shouldRequestStoragePermission = false
            if (granted) shouldRequestNotificationPermission = true
        }
    }
    if (shouldRequestNotificationPermission) {
        com.r3ap3redit.anisurgex.utils.RequestNotificationPermission {
            shouldRequestNotificationPermission = false
            startDownloadNow()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MizukiPlayerTokens.Glass,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MizukiPlayerTokens.TextTertiary) },
    ) {
        val sheetScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(sheetScroll)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MizukiSheetHeader(
                title = "Download Episode ${uiState.currentEpisodeNumber}",
                subtitle = displayTitle,
                icon = Icons.Default.Download,
                onClose = onDismiss,
            )
            Text(
                "Episode ${uiState.currentEpisodeNumber} · ${audioMode.uppercase()}",
                color = MizukiPlayerTokens.TextSecondary,
                fontSize = 12.sp,
            )

            Text("Quality", color = MizukiPlayerTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            MizukiSegmentedSelector(
                options = qualityOptions.ifEmpty { listOf(selectedQuality) }.take(4).map { quality ->
                    val size = when {
                        quality.contains("1080", ignoreCase = true) -> 780
                        quality.contains("720", ignoreCase = true) -> 410
                        quality.contains("480", ignoreCase = true) -> 220
                        quality.contains("360", ignoreCase = true) -> 150
                        else -> 410
                    }
                    "$quality\n$size MB"
                },
                selected = "$selectedQuality\n$qualitySizeMb MB",
                onSelected = { label -> selectedQuality = label.substringBefore('\n') },
            )

            Text("Audio", color = MizukiPlayerTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Row(
                Modifier.fillMaxWidth().mizukiGlass(RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.GraphicEq, null, tint = MizukiPlayerTokens.TextSecondary)
                Spacer(Modifier.width(12.dp))
                Text(if (audioMode == "dub") "English" else "Japanese", color = AppColors.text, modifier = Modifier.weight(1f))
                Icon(Icons.Default.CheckCircle, "Selected", tint = MizukiPlayerTokens.Amber)
            }

            Text("Subtitles", color = MizukiPlayerTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            val subtitleSegments = (subtitleOptions.take(2) + "None").distinct()
            val selectedSubtitle = selectedSubtitleLabels.firstOrNull() ?: "None"
            MizukiSegmentedSelector(
                options = subtitleSegments,
                selected = selectedSubtitle,
                onSelected = { label ->
                    selectedSubtitleLabels = if (label == "None") emptySet() else setOf(label)
                },
            )

            Row(
                Modifier.fillMaxWidth().mizukiGlass(RoundedCornerShape(14.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Storage, null, tint = MizukiPlayerTokens.TextSecondary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "$qualitySizeMb MB · Available offline",
                        color = MizukiPlayerTokens.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (freeStorageBytes > 0L) "${formatBytesOneDecimal(freeStorageBytes)} free"
                        else "Storage availability unavailable",
                        color = MizukiPlayerTokens.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }

            if (stream == null) {
                Text(
                    text = "Stream is still loading. Wait for playback to start, then try again.",
                    color = Color(0xFFFFB74D),
                    fontSize = 12.sp,
                )
            }

            Button(
                onClick = {
                    if (stream == null) return@Button
                    when {
                        !com.r3ap3redit.anisurgex.utils.hasStoragePermission() -> {
                            shouldRequestStoragePermission = true
                        }

                        !com.r3ap3redit.anisurgex.utils.hasNotificationPermission() -> {
                            shouldRequestNotificationPermission = true
                        }

                        else -> startDownloadNow()
                    }
                },
                enabled = stream != null &&
                    uiState.currentServer.isNotBlank() &&
                    !uiState.currentServer.isAutoServer(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.text),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "Download episode",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

private data class WatchDownloadStream(
    val url: String,
    val headers: Map<String, String>,
)

private fun resolveWatchStreamQuality(uiState: WatchUiState, quality: String): WatchDownloadStream? {
    val rawUrl = uiState.availableQualities
        .find { it.first.equals(quality, ignoreCase = true) }
        ?.second
        ?: uiState.availableQualities.firstOrNull()?.second
        ?: return null
    if (rawUrl.isBlank()) return null

    val currentSource = uiState.streamingData?.sources?.find { it.url == rawUrl }
    val headers = currentSource?.headers ?: uiState.streamingData?.headers ?: emptyMap()
    val resolved = resolveBridgeProxyStreamUrl(rawUrl, headers)
    return WatchDownloadStream(url = resolved.url, headers = resolved.headers)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeListContent(
    uiState: WatchUiState,
    viewModel: WatchViewModel,
    onCommentsClick: (() -> Unit)? = null,
    onDownloadClick: (() -> Unit)? = null,
    onPlayExternalClick: (() -> Unit)? = null,
    downloadActionLabel: String = "Download",
    modifier: Modifier = Modifier,
    currentLang: String = "sub",
    onLangChange: ((String) -> Unit)? = null,
    showLangSelector: Boolean = false,
    showPortraitOverview: Boolean = false,
    onSourceClick: () -> Unit = {},
    onQualityClick: () -> Unit = {},
    onAudioClick: () -> Unit = {},
    onMoreClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
) {
    val episodes = uiState.episodeData?.episodes ?: emptyList()
    val totalEpisodes = episodes.size
    val watchedEpisode = uiState.episodeData?.progress?.episodeId
        ?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
    val currentProgressSeconds = uiState.episodeData?.progress?.currentTime
    val episodesPerPage = 100
    val pageGroups = remember(totalEpisodes) {
        if (totalEpisodes > 0) (1..totalEpisodes step episodesPerPage).toList() else listOf(1)
    }
    val currentEpisodePageStart = remember(totalEpisodes, uiState.currentEpisodeNumber) {
        if (totalEpisodes > 0) (((uiState.currentEpisodeNumber - 1) / episodesPerPage) * episodesPerPage) + 1 else 1
    }
    var searchQuery by remember(episodes) { mutableStateOf("") }
    var isAscending by remember(episodes) { mutableStateOf(true) }
    var currentPageStart by remember(totalEpisodes, uiState.currentEpisodeNumber) {
        mutableStateOf(currentEpisodePageStart)
    }
    var isPageDropdownExpanded by remember { mutableStateOf(false) }
    var detailsEpisode by remember { mutableStateOf<com.r3ap3redit.anisurgex.data.models.EpisodeItem?>(null) }
    val downloadTasks by DownloadManager.tasks.collectAsState()
    val currentDownloadTask = remember(
        downloadTasks,
        uiState.animeId,
        uiState.currentEpisodeNumber,
    ) {
        downloadTasks.find {
            it.animeId == uiState.animeId && it.episodeNumber == uiState.currentEpisodeNumber
        }
    }
    val downloadButtonLabel = remember(currentDownloadTask) {
        when {
            currentDownloadTask == null -> "Download"
            currentDownloadTask.status == "Finished" -> "Downloaded"
            currentDownloadTask.isPaused -> {
                val pct = (currentDownloadTask.progress * 100).toInt().coerceIn(0, 100)
                "Paused $pct%"
            }

            currentDownloadTask.status.startsWith("Failed") -> "Download"
            else -> {
                val pct = (currentDownloadTask.progress * 100).toInt().coerceIn(0, 100)
                "$pct%"
            }
        }
    }
    val downloadButtonProgress = remember(currentDownloadTask) {
        currentDownloadTask?.takeIf {
            !it.isPaused &&
                    it.status != "Finished" &&
                    !it.status.startsWith("Failed")
        }?.progress
    }
    var hasScrolled by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val headerItemCount = if (showPortraitOverview) 2 else 1

    val visibleEpisodes = remember(episodes, searchQuery, isAscending, currentPageStart) {
        val baseEpisodes = if (searchQuery.isBlank()) {
            episodes.filter { episode ->
                episode.number in currentPageStart until (currentPageStart + episodesPerPage)
            }
        } else {
            episodes.filter { episode ->
                val episodeTitle = episode.resolvedTitleOrNull().orEmpty()
                episode.number.toString().contains(searchQuery) ||
                        episodeTitle.contains(searchQuery, ignoreCase = true)
            }
        }
        if (isAscending) baseEpisodes.sortedBy { it.number } else baseEpisodes.sortedByDescending { it.number }
    }

    LaunchedEffect(searchQuery, currentEpisodePageStart) {
        if (searchQuery.isBlank() && currentPageStart != currentEpisodePageStart) {
            currentPageStart = currentEpisodePageStart
        }
    }

    LaunchedEffect(searchQuery, isAscending, currentPageStart) {
        if (visibleEpisodes.isNotEmpty() || totalEpisodes > 0) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(visibleEpisodes, uiState.currentEpisodeNumber) {
        if (!hasScrolled) {
            val currentEpIndex = visibleEpisodes.indexOfFirst { it.number == uiState.currentEpisodeNumber }
            if (currentEpIndex >= 0) {
                listState.animateScrollToItem(currentEpIndex + headerItemCount)
            }
            hasScrolled = true
        }
    }

    Box(modifier.fillMaxSize()) {
        val compactMobileList = com.r3ap3redit.anisurgex.platform.isAndroidPlatform &&
            !com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(if (compactMobileList) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactMobileList) 8.dp else 12.dp),
        ) {
            if (totalEpisodes == 0) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxSize()
                            .padding(top = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (uiState.isLoading || uiState.episodeData == null) "Loading episodes..." else "No episodes found",
                            color = Color.Gray,
                        )
                    }
                }
            } else {
                if (showPortraitOverview) {
                    item {
                        PortraitPlaybackOverview(
                            uiState = uiState,
                            currentLang = currentLang,
                            onSourceClick = onSourceClick,
                            onQualityClick = onQualityClick,
                            onAudioClick = onAudioClick,
                            onMoreClick = onMoreClick,
                            onCommentsClick = onCommentsClick ?: {},
                            onShareClick = onShareClick,
                            onDownloadClick = onDownloadClick ?: {},
                            onSaveClick = onSaveClick,
                        )
                    }
                }
                item {
                    EpisodeListHeader(
                        searchQuery = searchQuery,
                        onSearchQueryChange = {
                            searchQuery = it
                            if (it.isNotBlank()) isPageDropdownExpanded = false
                        },
                        isAscending = isAscending,
                        onSortClick = { isAscending = !isAscending },
                        pageGroups = pageGroups,
                        currentPageStart = currentPageStart,
                        episodesPerPage = episodesPerPage,
                        totalEpisodes = totalEpisodes,
                        currentEpisodeNumber = uiState.currentEpisodeNumber,
                        visibleCount = visibleEpisodes.size,
                        isPageDropdownExpanded = isPageDropdownExpanded,
                        onPageDropdownClick = { isPageDropdownExpanded = !isPageDropdownExpanded },
                        onCommentsClick = null,
                        onPlayExternalClick = null,
                        onDownloadClick = null,
                        downloadProgress = downloadButtonProgress,
                        downloadButtonLabel = if (downloadActionLabel == "Download") downloadButtonLabel else downloadActionLabel,
                        reportMessage = uiState.reportSnackbar,
                        onReportMessageDismiss = viewModel::dismissReportSnackbar,
                        onAnchorPositioned = { _, _ -> },
                        currentLang = currentLang,
                        onLangChange = onLangChange,
                        showLangSelector = showLangSelector,
                    )
                }

                if (visibleEpisodes.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillParentMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("No matching episodes", color = Color.Gray)
                        }
                    }
                } else {
                    items(visibleEpisodes, key = { it.number }) { episode ->
                        val cover = uiState.episodeData?.anime?.coverImage?.bestUrl
                        EpisodeListRow(
                            episode = episode,
                            isSelected = episode.number == uiState.currentEpisodeNumber,
                            watchedEpisode = watchedEpisode,
                            currentProgressSeconds = currentProgressSeconds,
                            episodeProgress = uiState.episodeProgress[episode.number],
                            thumbnail = uiState.thumbnails[episode.number.toString()] ?: cover,
                            onClick = { viewModel.onEpisodeSelected(episode.number) },
                            onDownload = if (
                                episode.number == uiState.currentEpisodeNumber && onDownloadClick != null
                            ) onDownloadClick else null,
                            onMarkWatched = if (episode.number == uiState.currentEpisodeNumber) {
                                {
                                    val anime = uiState.episodeData?.anime
                                    viewModel.markEpisodeWatched(
                                        anilistId = anime?.anilistId ?: uiState.episodeData?.anilistId,
                                        malId = anime?.malId ?: uiState.episodeData?.malId,
                                        totalEpisodes = anime?.epCount ?: totalEpisodes,
                                    )
                                }
                            } else null,
                            onDetails = { detailsEpisode = episode },
                        )
                    }
                }
            }
        }

        if (searchQuery.isBlank() && isPageDropdownExpanded && pageGroups.size > 1) {
            ModalBottomSheet(
                onDismissRequest = { isPageDropdownExpanded = false },
                containerColor = MizukiPlayerTokens.Glass,
                scrimColor = Color.Black.copy(alpha = 0.62f),
                dragHandle = { BottomSheetDefaults.DragHandle(color = MizukiPlayerTokens.TextTertiary) },
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MizukiSheetHeader(
                        title = "Jump to episodes",
                        subtitle = "$totalEpisodes episodes",
                        onClose = { isPageDropdownExpanded = false },
                    )
                    MizukiRangeGrid(
                        totalEpisodes = totalEpisodes,
                        selectedStart = currentPageStart,
                        columns = if (compactMobileList) 2 else 3,
                        onSelected = { start ->
                            currentPageStart = start
                            isPageDropdownExpanded = false
                        },
                    )
                    TextButton(
                        onClick = { isPageDropdownExpanded = false },
                        modifier = Modifier.align(Alignment.End).heightIn(min = 44.dp),
                    ) {
                        Text("Cancel", color = MizukiPlayerTokens.TextSecondary)
                    }
                }
            }
        }

        detailsEpisode?.let { episode ->
            val title = episode.resolvedTitle()
            val duration = normalizeEpisodeDurationSeconds(episode.duration)?.let { seconds ->
                if (seconds % 60 == 0) "${seconds / 60}m"
                else "${(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"
            }
            AlertDialog(
                onDismissRequest = { detailsEpisode = null },
                containerColor = Color(0xF2181B20),
                shape = RoundedCornerShape(20.dp),
                title = { Text(title, color = AppColors.text, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                text = {
                    Text(
                        buildString {
                            append("Episode ${episode.number}")
                            duration?.let { append(" · ").append(it) }
                            if (episode.filler == true) append(" · Filler")
                            if (episode.recap == true) append(" · Recap")
                        },
                        color = MizukiPlayerTokens.TextSecondary,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            detailsEpisode = null
                            viewModel.onEpisodeSelected(episode.number)
                        },
                    ) { Text("Play", color = MizukiPlayerTokens.Amber) }
                },
                dismissButton = {
                    TextButton(onClick = { detailsEpisode = null }) {
                        Text("Close", color = MizukiPlayerTokens.TextSecondary)
                    }
                },
            )
        }
    }
}

@Composable
private fun PortraitPlaybackOverview(
    uiState: WatchUiState,
    currentLang: String,
    onSourceClick: () -> Unit,
    onQualityClick: () -> Unit,
    onAudioClick: () -> Unit,
    onMoreClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val episode = uiState.episodeData?.episodes?.firstOrNull { it.number == uiState.currentEpisodeNumber }
    val title = episode?.resolvedTitle() ?: "Episode ${uiState.currentEpisodeNumber}"
    val durationMinutes = normalizeEpisodeDurationSeconds(episode?.duration)?.let { seconds ->
        kotlin.math.ceil(seconds / 60.0).toInt()
    }
    val sourceLabel = if (uiState.autoServerMode) "Auto" else "Manual"
    val qualityLabel = uiState.currentQuality.ifBlank { "Auto" }
    val audioLabel = if (currentLang.equals("dub", true)) "English" else "Japanese"

    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                title,
                color = MizukiPlayerTokens.TextPrimary,
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append("Episode ${uiState.currentEpisodeNumber} · ${currentLang.uppercase()}")
                    durationMinutes?.let { append(" · $it min") }
                },
                color = MizukiPlayerTokens.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        MizukiQuickDock(
            actions = listOf(
                MizukiDockAction("Source", sourceLabel, Icons.Default.Dns, onSourceClick),
                MizukiDockAction("Quality", qualityLabel, Icons.Default.HighQuality, onQualityClick),
                MizukiDockAction("Audio", audioLabel, Icons.Default.GraphicEq, onAudioClick),
                MizukiDockAction("More", "Settings", Icons.Default.MoreHoriz, onMoreClick),
            ),
        )

        MizukiActionRow(
            actions = listOf(
                MizukiDockAction("Comments", "", Icons.AutoMirrored.Filled.Comment, onCommentsClick) to false,
                MizukiDockAction("Share", "", Icons.Default.Share, onShareClick) to false,
                MizukiDockAction("Download", "", Icons.Default.Download, onDownloadClick) to false,
                MizukiDockAction("Save", "", Icons.Default.BookmarkBorder, onSaveClick) to
                    (uiState.episodeData?.folder != null),
            ),
        )
    }
}

@Composable
private fun EpisodeListHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isAscending: Boolean,
    onSortClick: () -> Unit,
    pageGroups: List<Int>,
    currentPageStart: Int,
    episodesPerPage: Int,
    totalEpisodes: Int,
    currentEpisodeNumber: Int,
    visibleCount: Int,
    isPageDropdownExpanded: Boolean,
    onPageDropdownClick: () -> Unit,
    onCommentsClick: (() -> Unit)? = null,
    onPlayExternalClick: (() -> Unit)? = null,
    onDownloadClick: (() -> Unit)? = null,
    downloadProgress: Float? = null,
    downloadButtonLabel: String = "Download",
    reportMessage: String? = null,
    onReportMessageDismiss: (() -> Unit)? = null,
    onAnchorPositioned: (IntSize, androidx.compose.ui.geometry.Offset) -> Unit,
    currentLang: String = "sub",
    onLangChange: ((String) -> Unit)? = null,
    showLangSelector: Boolean = false,
) {
    val compactMobile = com.r3ap3redit.anisurgex.platform.isAndroidPlatform &&
        !com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
    val headerGap = if (compactMobile) 8.dp else 10.dp
    Column(verticalArrangement = Arrangement.spacedBy(headerGap)) {
        val rangeEnd = (currentPageStart + episodesPerPage - 1).coerceAtMost(totalEpisodes)
        val canPickRange = searchQuery.isBlank() && pageGroups.size > 1
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text("Episodes", color = MizukiPlayerTokens.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text("$totalEpisodes total", color = MizukiPlayerTokens.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
            Spacer(Modifier.weight(1f))
            if (showLangSelector && onLangChange != null) {
                TextButton(
                    onClick = { onLangChange(if (currentLang.equals("dub", true)) "sub" else "dub") },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                ) {
                    Text(currentLang.uppercase(), color = MizukiPlayerTokens.Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compactMobile) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                placeholder = {
                    Text(
                        "Search episodes",
                        color = AppColors.text.copy(alpha = 0.45f),
                        fontSize = 13.sp,
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        null,
                        tint = MizukiPlayerTokens.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                Icons.Default.Clear,
                                null,
                                tint = AppColors.text.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MizukiPlayerTokens.BorderBright,
                    unfocusedBorderColor = MizukiPlayerTokens.Border,
                    focusedContainerColor = MizukiPlayerTokens.GlassLight,
                    unfocusedContainerColor = MizukiPlayerTokens.GlassLight,
                    focusedTextColor = AppColors.text,
                    unfocusedTextColor = AppColors.text,
                    cursorColor = MizukiPlayerTokens.Amber,
                ),
                shape = RoundedCornerShape(50),
                singleLine = true,
            )

            Box(
                modifier = Modifier
                    .width(94.dp)
                    .heightIn(min = 48.dp)
                    .mizukiGlass(RoundedCornerShape(50))
                    .clickable(enabled = canPickRange, onClick = onPageDropdownClick),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("$currentPageStart–$rangeEnd", color = MizukiPlayerTokens.TextSecondary, fontSize = 12.sp, maxLines = 1)
                    Icon(Icons.Default.KeyboardArrowDown, "Select episode range", tint = MizukiPlayerTokens.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Mizuki status dot instead of an icon (.status-indicator-dot)
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MizukiPlayerTokens.Amber)
            )
            Text(
                if (searchQuery.isBlank()) "You’re on Episode $currentEpisodeNumber" else "$visibleCount matching episodes",
                color = MizukiPlayerTokens.TextSecondary,
                fontSize = 12.sp,
            )
        }

        // Playback-report confirmation now surfaces via the screen-level toast host (visible
        // regardless of whether this panel is open) instead of only here.
    }
}

@Composable
private fun EpisodeListRow(
    episode: com.r3ap3redit.anisurgex.data.models.EpisodeItem,
    isSelected: Boolean,
    watchedEpisode: Int?,
    currentProgressSeconds: Double?,
    episodeProgress: WatchEpisodeProgress?,
    thumbnail: String? = null,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    onMarkWatched: (() -> Unit)? = null,
    onDetails: (() -> Unit)? = null,
) {
    val progressFraction = if (episodeProgress != null && episodeProgress.duration > 0) {
        (episodeProgress.currentTime / episodeProgress.duration).coerceIn(0.0, 1.0)
    } else 0.0

    val cardShape = RoundedCornerShape(16.dp)
    val accent = MizukiPlayerTokens.Amber
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AppColors.text.copy(alpha = if (isSelected) 0.09f else 0.04f))
            .border(
                width = 1.dp,
                color = if (isSelected) accent.copy(alpha = 0.35f) else Color.Transparent,
                shape = cardShape,
            )
            .tvFocusableClick(shape = cardShape, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val episodeDurationLabel = normalizeEpisodeDurationSeconds(episode.duration)?.let { seconds ->
                if (seconds % 60 == 0) {
                    "${seconds / 60}m"
                } else {
                    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
                }
            }
            // Keep the artwork clean like the Mizuki reference; duration belongs in metadata.
            Box(
                Modifier
                    .size(width = 92.dp, height = 56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MizukiPlayerTokens.GlassLight),
            ) {
                if (thumbnail != null) {
                    AsyncImage(
                        model = thumbnail,
                        contentDescription = "Episode ${episode.number} Thumbnail",
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Text(
                        text = episode.number.toString(),
                        color = AppColors.text.copy(alpha = 0.85f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                if (progressFraction > 0.0) {
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.Black.copy(alpha = 0.55f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progressFraction.toFloat())
                                .fillMaxHeight()
                                .background(MizukiPlayerTokens.Amber),
                        )
                    }
                }
            }

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val title = episode.resolvedTitle()
                Text(
                    title,
                    color = AppColors.text,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = buildString {
                            append("EP ${episode.number}")
                            episodeDurationLabel?.let {
                                append(" · ")
                                append(it)
                            }
                        },
                        color = AppColors.text.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (isSelected) {
                        WatchProgressBadge("NOW PLAYING")
                    }
                }

                if (!isSelected && episodeProgress != null && progressFraction in 0.02..0.95) {
                    val minutesLeft = ((episodeProgress.duration - episodeProgress.currentTime) / 60.0)
                        .toInt()
                        .coerceAtLeast(1)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(AppColors.text.copy(alpha = 0.16f)),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(progressFraction.toFloat())
                                    .fillMaxHeight()
                                    .background(MizukiPlayerTokens.Amber),
                            )
                        }
                        Text(
                            text = "${minutesLeft}m left",
                            color = MizukiPlayerTokens.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }

                val meta = buildList {
                    if (episode.filler == true) add("FILLER")
                    if (episode.recap == true) add("RECAP")
                    episode.ago?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString(" • "),
                        color = AppColors.text.copy(alpha = 0.35f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        Icons.Default.MoreHoriz,
                        contentDescription = "Episode ${episode.number} actions",
                        tint = MizukiPlayerTokens.TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(MizukiPlayerTokens.Glass),
                ) {
                    DropdownMenuItem(
                        text = { Text("Play episode", color = AppColors.text) },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = MizukiPlayerTokens.Amber) },
                        onClick = { menuExpanded = false; onClick() },
                    )
                    onDownload?.let { download ->
                        DropdownMenuItem(
                            text = { Text("Download", color = AppColors.text) },
                            leadingIcon = { Icon(Icons.Default.Download, null, tint = MizukiPlayerTokens.TextSecondary) },
                            onClick = { menuExpanded = false; download() },
                        )
                    }
                    onMarkWatched?.let { markWatched ->
                        DropdownMenuItem(
                            text = { Text("Mark watched", color = AppColors.text) },
                            leadingIcon = { Icon(Icons.Default.CheckCircleOutline, null, tint = MizukiPlayerTokens.TextSecondary) },
                            onClick = { menuExpanded = false; markWatched() },
                        )
                    }
                    onDetails?.let { details ->
                        DropdownMenuItem(
                            text = { Text("Episode details", color = AppColors.text) },
                            leadingIcon = { Icon(Icons.Default.Info, null, tint = MizukiPlayerTokens.TextSecondary) },
                            onClick = { menuExpanded = false; details() },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Catalog providers are inconsistent: most return episode duration in seconds, while some
 * return whole minutes (for example `24`). Values below five minutes are therefore treated
 * as minute counts; real episode runtimes arrive as 4-digit second values.
 */
private fun normalizeEpisodeDurationSeconds(rawDuration: Int?): Int? {
    val raw = rawDuration?.takeIf { it > 0 } ?: return null
    return if (raw < 300) raw * 60 else raw
}

@Composable
private fun WatchProgressBadge(text: String) {
    val accent = MizukiPlayerTokens.Amber
    val (bgColor, textColor, borderColor) = when (text.uppercase()) {
        "IN PROGRESS" -> Triple(accent.copy(alpha = 0.12f), accent, accent.copy(alpha = 0.30f))
        "NOW PLAYING" -> Triple(accent.copy(alpha = 0.14f), accent, accent.copy(alpha = 0.38f))
        "WATCHED" -> Triple(
            accent.copy(alpha = 0.18f),
            accent,
            accent.copy(alpha = 0.4f)
        )
        else -> Triple(
            Color(0xFFF59E0B).copy(alpha = 0.15f),
            Color(0xFFFBBF24),
            Color(0xFFF59E0B).copy(alpha = 0.35f)
        )
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun WatchVideoPlayer(
    uiState: WatchUiState,
    viewModel: WatchViewModel,
    modifier: Modifier = Modifier,
    isPremiumUser: Boolean = false,
    onFullscreenToggle: () -> Unit,
    onBack: () -> Unit,
    onExit: () -> Unit = {},
    onInfoClick: (() -> Unit)? = null,
    onEpisodesClick: (() -> Unit)? = null,
    onCommentsClick: (() -> Unit)? = null,
    showPlayerLibraryActions: Boolean = true,
    showFullscreenButton: Boolean = isDesktopPlatform || isAndroidPlatform,
    compactControls: Boolean = false,
    tvSimple: Boolean = isAndroidTvPlatform,
    onPlayerStateReady: ((VideoPlayerState) -> Unit)? = null,
) {
    var showWatchlistSheet by remember { mutableStateOf(false) }
    val playbackSnapshot = remember(uiState.animeId, uiState.currentEpisodeNumber, uiState.playbackGeneration,
        uiState.episodeData, uiState.currentServer, uiState.targetLang) {
        viewModel.playbackSnapshot(uiState)
    }
    val focusRequester = remember { FocusRequester() }
    // Compose logs a FocusRelatedWarning if we request focus before the surface modifier is attached.
    val focusAttached = remember { BooleanArray(1) }
    LaunchedEffect(uiState.activeSidePanel, uiState.showSettingsOverlay, uiState.isLoadingVideo) {
        if (
            isDesktopPlatform &&
            uiState.activeSidePanel == null &&
            !uiState.showSettingsOverlay &&
            !uiState.isLoadingVideo
        ) {
            delay(100)
            if (focusAttached[0]) runCatching { focusRequester.requestFocus() }
        }
    }
    val launchSubtitlePicker = com.r3ap3redit.anisurgex.platform.rememberSubtitleFilePicker { path, name ->
        viewModel.addExternalSubtitle(path, name)
    }
    var externalHandoffPlayerState by remember(uiState.playbackGeneration) { mutableStateOf<VideoPlayerState?>(null) }
    val launchExternalPlayer: (() -> Unit)? = rememberExternalPlayerLauncher(viewModel) {
        externalHandoffPlayerState?.takeIf { it.hasLoadedMedia }?.let { it.seekTarget ?: it.position }
    }.takeUnless { com.r3ap3redit.anisurgex.platform.isQuestBuild }
    // TV has no reliable file picker; keep Captions menu usable without it.
    val onAddExternalSubtitle: (() -> Unit)? =
        if (isAndroidTvPlatform) null else {
            {
                launchSubtitlePicker()
            }
        }

    if (uiState.isLoadingVideo) {
        val failover = uiState.serverFailoverStatus
        val serverLabel = viewModel.getServerInfo(uiState.currentServer)?.label
            ?: uiState.currentServer.takeIf { it.isNotBlank() }
        val episodeTitle = buildString {
            val name = uiState.episodeData?.anime?.resolveDisplayTitle().orEmpty()
            if (name.isNotBlank()) append(name)
            if (uiState.currentEpisodeNumber > 0) {
                if (isNotEmpty()) append("  ·  ")
                append("Episode ${uiState.currentEpisodeNumber}")
            }
        }.ifBlank { null }
        Box(modifier = modifier) {
            WatchLoadingChrome(
                message = uiState.loadingMessage ?: "Getting stream…",
                detail = when {
                    failover != null && failover.isAutoSwitching &&
                        failover.failedServer.isNotBlank() && failover.nextServer.isNotBlank() ->
                        "Finding a better mirror"
                    else -> "This can take a few seconds on some mirrors"
                },
                onBack = onBack,
                onExit = onExit,
                showSettings = true,
                onSettings = { viewModel.toggleSettingsOverlay() },
                serverLabel = serverLabel,
                failoverFrom = failover?.failedServer?.takeIf {
                    failover.isAutoSwitching && it.isNotBlank() && failover.nextServer.isNotBlank()
                },
                failoverTo = failover?.nextServer?.takeIf {
                    failover.isAutoSwitching && it.isNotBlank() && failover.failedServer.isNotBlank()
                } ?: serverLabel,
                episodeTitle = episodeTitle,
            )
            AnimatedWatchSettingsOverlay(visible = uiState.showSettingsOverlay) {
                val servers = uiState.visibleServers
                SettingsOverlay(
                    uiState = uiState,
                    currentLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub",
                    showAudioLangSelector = uiState.offlinePath == null && uiState.servers.any { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) },
                    onAudioLangSelected = viewModel::switchAudioLang,
                    servers = servers,
                    onDismiss = viewModel::dismissSettingsOverlay,
                    onQualitySelected = { viewModel.setQuality(it) },
                    onSubtitleSelected = { url ->
                        val selectedSub = uiState.availableSubtitles.firstOrNull { it.url == url }
                        val lang = selectedSub?.title ?: selectedSub?.resolvedLang
                        viewModel.setSubtitle(url, lang)
                    },
                    onServerSelected = { serverId -> viewModel.switchServer(serverId) },
                    onSpeedSelected = { viewModel.setSpeed(it) },
                    onCycleAudio = { },
                    audioTracks = emptyList(),
                    selectedAudioTrack = null,
                    onAudioTrackSelected = { },
                    subtitleTracks = emptyList(),
                    selectedSubtitleTrack = null,
                    onSubtitleTrackSelected = { },
                    onSubtitleSizeSelected = { viewModel.setSubtitleSize(it) },
                    onAddExternalSubtitle = onAddExternalSubtitle,
                    onWatchlistStatusSelected = { folder -> viewModel.updateWatchlistStatus(folder) },
                    onAutoPlayToggle = { viewModel.setAutoPlay(it) },
                    onAutoNextToggle = { viewModel.setAutoNext(it) },
                    onAutoSkipIntroToggle = { viewModel.setAutoSkipIntro(it) },
                    onAutoSkipOutroToggle = { viewModel.setAutoSkipOutro(it) },
                    onVideoScaleModeSelected = { viewModel.setVideoScaleMode(it) },
                    onPlayerEnhancementsChanged = viewModel::setSessionPlayerEnhancements,
                    onPlayerUtilitiesChanged = viewModel::setSessionPlayerUtilities,
                    onScreenshot = { },
                    onSleepTimerChanged = viewModel::setSleepTimer,
                    onSleepAfterEpisodeChanged = viewModel::setSleepAfterEpisode,
                    onPlayExternal = launchExternalPlayer,
                onReportPlayback = viewModel::openPlaybackReport,
                    onDownloadSubtitle = { viewModel.downloadSubtitleTrack(it) },
                )
            }
        }
    } else {
        val embedUrl = uiState.embedUrl

        // ── WebView / iframe server path ─────────────────────────────────────
        if (embedUrl != null) {
            val embedPlayerState = rememberVideoPlayerState(
                url = embedUrl,
                mediaKey = "${uiState.animeId}:${uiState.currentEpisodeNumber}:webview",
                startPosition = uiState.savedWatchPosition,
                autoPlay = uiState.autoPlay,
                speed = if (uiState.isBoostSpeedActive) {
                    if (uiState.playbackSpeed >= 2.0) (uiState.playbackSpeed + 1.0).coerceAtMost(4.0) else 2.0
                } else uiState.playbackSpeed,
            )

            LaunchedEffect(uiState.currentEpisodeNumber, embedUrl) {
                embedPlayerState.peakPlaybackPosition = 0.0
                embedPlayerState.peakPlaybackDuration = 0.0
            }

            LaunchedEffect(embedPlayerState.position) {
                if (embedPlayerState.position > embedPlayerState.peakPlaybackPosition)
                    embedPlayerState.peakPlaybackPosition = embedPlayerState.position
            }

            LaunchedEffect(embedPlayerState.duration) {
                if (embedPlayerState.duration > embedPlayerState.peakPlaybackDuration)
                    embedPlayerState.peakPlaybackDuration = embedPlayerState.duration
            }

            var lastEmbedProgressSaveBucket by remember(embedUrl, uiState.currentEpisodeNumber) { mutableStateOf(-1) }
            // Wall-clock fallback for cross-origin iframes (e.g. aniko / flix-if) that
            // can't report position through the JS bridge.
            var embedWallClockPosition by remember(embedUrl, uiState.currentEpisodeNumber) { mutableStateOf(0.0) }
            LaunchedEffect(embedUrl, uiState.currentEpisodeNumber, uiState.targetLang) {
                while (true) {
                    kotlinx.coroutines.delay(5000)
                    val bridgePos = embedPlayerState.position
                    val effectivePosition = if (bridgePos >= 5.0) {
                        embedWallClockPosition = bridgePos
                        bridgePos
                    } else if (embedPlayerState.hasLoadedMedia && embedPlayerState.isPlaying) {
                        // Only advance the wall clock while actually playing — a paused
                        // embed used to keep "watching" and accrue progress/berries.
                        embedWallClockPosition += 5.0
                        if (embedWallClockPosition < 5.0) continue
                        embedWallClockPosition
                    } else {
                        continue
                    }
                    val duration = embedPlayerState.duration.takeIf { it > 0 }
                        ?: embedPlayerState.peakPlaybackDuration.takeIf { it > 0 }
                        ?: (effectivePosition + 120.0)
                    val bucket = effectivePosition.toInt() / 5
                    if (bucket != lastEmbedProgressSaveBucket) {
                        lastEmbedProgressSaveBucket = bucket
                        viewModel.saveProgress(effectivePosition, duration, uiState.targetLang ?: "sub", snapshot = playbackSnapshot)
                        viewModel.pulseNowPlaying(effectivePosition, duration, paused = !embedPlayerState.isPlaying)
                        val watchedPercent = if (duration > 0.0) {
                            (embedPlayerState.peakPlaybackPosition.coerceAtLeast(effectivePosition) / duration) * 100.0
                        } else {
                            0.0
                        }
                        // Same completion path as HLS player so flix-if grants berries + XP.
                        if (watchedPercent >= uiState.syncPercentage) {
                            val anime = uiState.episodeData?.anime
                            viewModel.markEpisodeWatched(
                                anilistId = anime?.anilistId ?: uiState.episodeData?.anilistId,
                                malId = anime?.malId ?: uiState.episodeData?.malId,
                                totalEpisodes = anime?.epCount,
                            )
                        }
                    }
                }
            }

            // Progress flush on dispose
            DisposableEffect(embedUrl, uiState.currentEpisodeNumber) {
                onDispose {
                    val pos = embedPlayerState.position
                    val effectivePos = if (pos >= 5.0) pos else embedWallClockPosition
                    if (effectivePos >= 5.0) {
                        val duration = embedPlayerState.duration.takeIf { it > 0 }
                            ?: (effectivePos + 120.0)
                        viewModel.flushWatchProgress(
                            effectivePos,
                            duration,
                            uiState.targetLang ?: "sub",
                            snapshot = playbackSnapshot,
                        )
                    }
                }
            }

            // Auto intro/outro skip — works the same as mpv path via position events from JS bridge
            val skipIntro = uiState.effectiveIntroSkip()
            val skipOutro = uiState.effectiveOutroSkip()
            LaunchedEffect(embedPlayerState.position, embedPlayerState.isPlaying, embedPlayerState.isPaused) {
                if (!embedPlayerState.isPlaying || embedPlayerState.isPaused) return@LaunchedEffect
                val current = embedPlayerState.position
                val sinceSeek = Clock.System.now().toEpochMilliseconds() - embedPlayerState.lastUserSeekAtMs
                if (sinceSeek < 1500L) return@LaunchedEffect
                if (uiState.autoSkipIntro && skipIntro != null &&
                    skipIntro.start != null && skipIntro.end != null &&
                    current >= skipIntro.start && current < skipIntro.end - 0.5 &&
                    embedPlayerState.position > 2.0
                ) {
                    val safeEnd = (skipIntro.end - 0.75).coerceAtLeast(0.0)
                    embedPlayerState.seekTarget = safeEnd
                }
                if (uiState.autoSkipOutro && skipOutro != null &&
                    skipOutro.start != null && skipOutro.end != null &&
                    current >= skipOutro.start && current < skipOutro.end - 0.5 &&
                    embedPlayerState.position > 2.0
                ) {
                    val safeEnd = (skipOutro.end - 0.75).coerceAtLeast(0.0)
                    embedPlayerState.seekTarget = safeEnd
                }
            }

            // Auto-next episode
            LaunchedEffect(embedPlayerState.position, embedPlayerState.isPlaying, embedPlayerState.isPaused) {
                if (!uiState.autoNext) return@LaunchedEffect
                val dur = maxOf(embedPlayerState.duration, embedPlayerState.peakPlaybackDuration)
                if (dur < 60.0) return@LaunchedEffect
                val pos = embedPlayerState.peakPlaybackPosition
                val syncPct = uiState.syncPercentage
                val threshold = dur * (syncPct / 100.0)
                if (pos >= threshold && !embedPlayerState.isPaused) {
                    val sinceSeek = Clock.System.now().toEpochMilliseconds() - embedPlayerState.lastUserSeekAtMs
                    if (sinceSeek > 3000L) {
                        viewModel.tryAutoAdvanceToNextEpisode(
                            embedPlayerState.position,
                            dur,
                            embedPlayerState.peakPlaybackPosition,
                            embedPlayerState.lastUserSeekAtMs,
                        )
                    }
                }
            }

            Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
                com.r3ap3redit.anisurgex.player.WebViewVideoPlayerSurface(
                    embedUrl = embedUrl,
                    state = embedPlayerState,
                    modifier = Modifier.fillMaxSize(),
                    headers = null,
                    onFinished = {
                        val rawPos = if (embedPlayerState.position >= 5.0) embedPlayerState.position
                        else maxOf(embedWallClockPosition, embedPlayerState.peakPlaybackPosition)
                        val rawDur = maxOf(embedPlayerState.duration, embedPlayerState.peakPlaybackDuration)
                            .takeIf { it > 0 }
                        val completeDur = when {
                            rawDur != null && rawDur > 0 -> rawDur
                            rawPos > 0 -> rawPos / 0.90
                            else -> 120.0
                        }
                        val completePos = maxOf(rawPos, completeDur * 0.92)
                        viewModel.flushWatchProgress(
                            completePos,
                            completeDur,
                            uiState.targetLang ?: "sub",
                            snapshot = playbackSnapshot,
                        )
                        val anime = uiState.episodeData?.anime
                        viewModel.markEpisodeWatched(
                            anilistId = anime?.anilistId ?: uiState.episodeData?.anilistId,
                            malId = anime?.malId ?: uiState.episodeData?.malId,
                            totalEpisodes = anime?.epCount,
                        )
                        if (uiState.sleepAfterEpisode) {
                            embedPlayerState.pauseRequested = true
                            viewModel.setSleepAfterEpisode(false)
                            embedPlayerState.indicatorText = "Sleep timer finished"
                        } else {
                            viewModel.tryAutoAdvanceToNextEpisode(
                                completePos,
                                completeDur,
                                maxOf(embedPlayerState.peakPlaybackPosition, completePos),
                                embedPlayerState.lastUserSeekAtMs,
                                fromPlayerEof = true,
                            )
                        }
                    },
                )

                // Top Bar overlay for embed player (Close button + Settings gear + Server pill)
                val embedServerLabel = viewModel.getServerInfo(uiState.currentServer)?.label
                    ?: uiState.currentServer.takeIf { it.isNotBlank() }
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (embedServerLabel != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .clickable { viewModel.toggleSettingsOverlay() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(embedServerLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    val uriHandler = LocalUriHandler.current
                    IconButton(onClick = { uriHandler.openUri(embedUrl) }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in Browser",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = { viewModel.toggleSettingsOverlay() }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                        onClose = onExit,
                        flat = true,
                    )
                }

                AnimatedWatchSettingsOverlay(visible = uiState.showSettingsOverlay) {
                    val servers = uiState.visibleServers
                    SettingsOverlay(
                        uiState = uiState,
                        servers = servers,
                        onDismiss = viewModel::dismissSettingsOverlay,
                        onQualitySelected = { viewModel.setQuality(it) },
                        onSubtitleSelected = { url ->
                            val selectedSub = uiState.availableSubtitles.firstOrNull { it.url == url }
                            val lang = selectedSub?.title ?: selectedSub?.resolvedLang
                            viewModel.setSubtitle(url, lang)
                        },
                        onServerSelected = { serverId -> viewModel.switchServer(serverId) },
                        onSpeedSelected = { viewModel.setSpeed(it) },
                        onCycleAudio = { },
                        audioTracks = emptyList(),
                        currentLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub",
                        showAudioLangSelector = uiState.servers.any { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) },
                        onAudioLangSelected = viewModel::switchAudioLang,
                        selectedAudioTrack = null,
                        onAudioTrackSelected = { },
                        subtitleTracks = emptyList(),
                        selectedSubtitleTrack = null,
                        onSubtitleTrackSelected = { },
                        onSubtitleSizeSelected = { viewModel.setSubtitleSize(it) },
                        onAddExternalSubtitle = onAddExternalSubtitle,
                        onWatchlistStatusSelected = { folder -> viewModel.updateWatchlistStatus(folder) },
                        onAutoPlayToggle = { viewModel.setAutoPlay(it) },
                        onAutoNextToggle = { viewModel.setAutoNext(it) },
                        onAutoSkipIntroToggle = { viewModel.setAutoSkipIntro(it) },
                        onAutoSkipOutroToggle = { viewModel.setAutoSkipOutro(it) },
                        onVideoScaleModeSelected = { viewModel.setVideoScaleMode(it) },
                        onPlayerEnhancementsChanged = viewModel::setSessionPlayerEnhancements,
                        onPlayerUtilitiesChanged = viewModel::setSessionPlayerUtilities,
                        onScreenshot = { },
                        onSleepTimerChanged = viewModel::setSleepTimer,
                        onSleepAfterEpisodeChanged = viewModel::setSleepAfterEpisode,
                        onPlayExternal = launchExternalPlayer,
                onReportPlayback = viewModel::openPlaybackReport,
                        onDownloadSubtitle = { viewModel.downloadSubtitleTrack(it) },
                    )
                }
            }
        }

        val currentUrl = uiState.availableQualities.find { it.first == uiState.currentQuality }?.second
            ?: uiState.availableQualities.firstOrNull()?.second

        if (embedUrl == null && currentUrl == null) {
            val serverLabel = viewModel.getServerInfo(uiState.currentServer)?.label
                ?: uiState.currentServer.takeIf { it.isNotBlank() } ?: "Server"
            val episodeTitle = buildString {
                val name = uiState.episodeData?.anime?.resolveDisplayTitle().orEmpty()
                if (name.isNotBlank()) append(name)
                if (uiState.currentEpisodeNumber > 0) {
                    if (isNotEmpty()) append("  ·  ")
                    append("Episode ${uiState.currentEpisodeNumber}")
                }
            }.ifBlank { null }

            // Reloading / switching servers clears qualities before the new scrape returns —
            // that is loading, not failure. Only show "failed" after load settles empty.
            val stillLoading = uiState.isLoadingVideo ||
                uiState.isLoading ||
                !uiState.loadingMessage.isNullOrBlank() ||
                (uiState.serverFailoverStatus?.isAutoSwitching == true)
            val failoverMsg = uiState.serverFailoverStatus?.message?.takeIf { it.isNotBlank() }
            val checkingLine = uiState.loadingMessage
                ?.takeIf { it.startsWith("Checking ") }
            val chromeMessage = when {
                checkingLine != null -> checkingLine
                stillLoading -> failoverMsg
                    ?: uiState.loadingMessage?.takeIf { it.isNotBlank() }
                    ?: "Loading stream…"
                else -> "Stream failed to load for $serverLabel"
            }
            val chromeDetail = when {
                checkingLine != null -> ""
                stillLoading -> "Please wait — connecting to $serverLabel"
                else -> "Tap settings gear or close button to switch servers"
            }

            Box(modifier = modifier.fillMaxSize()) {
                WatchLoadingChrome(
                    message = chromeMessage,
                    detail = chromeDetail,
                    onBack = onBack,
                    onExit = onExit,
                    showSettings = true,
                    onSettings = { viewModel.toggleSettingsOverlay() },
                    serverLabel = serverLabel,
                    episodeTitle = episodeTitle,
                    onRetry = if (!stillLoading && uiState.offlinePath == null) {
                        { viewModel.switchServer(uiState.currentServer.ifBlank { "auto" }) }
                    } else null,
                )
                AnimatedWatchSettingsOverlay(visible = uiState.showSettingsOverlay) {
                    val servers = uiState.visibleServers
                    SettingsOverlay(
                        uiState = uiState,
                        servers = servers,
                        onDismiss = viewModel::dismissSettingsOverlay,
                        onQualitySelected = { viewModel.setQuality(it) },
                        onSubtitleSelected = { url ->
                            val selectedSub = uiState.availableSubtitles.firstOrNull { it.url == url }
                            val lang = selectedSub?.title ?: selectedSub?.resolvedLang
                            viewModel.setSubtitle(url, lang)
                        },
                        onServerSelected = { serverId -> viewModel.switchServer(serverId) },
                        onSpeedSelected = { viewModel.setSpeed(it) },
                        onCycleAudio = { },
                        audioTracks = emptyList(),
                        currentLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub",
                        showAudioLangSelector = uiState.servers.any { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) },
                        onAudioLangSelected = viewModel::switchAudioLang,
                        selectedAudioTrack = null,
                        onAudioTrackSelected = { },
                        subtitleTracks = emptyList(),
                        selectedSubtitleTrack = null,
                        onSubtitleTrackSelected = { },
                        onSubtitleSizeSelected = { viewModel.setSubtitleSize(it) },
                        onAddExternalSubtitle = onAddExternalSubtitle,
                        onWatchlistStatusSelected = { folder -> viewModel.updateWatchlistStatus(folder) },
                        onAutoPlayToggle = { viewModel.setAutoPlay(it) },
                        onAutoNextToggle = { viewModel.setAutoNext(it) },
                        onAutoSkipIntroToggle = { viewModel.setAutoSkipIntro(it) },
                        onAutoSkipOutroToggle = { viewModel.setAutoSkipOutro(it) },
                        onVideoScaleModeSelected = { viewModel.setVideoScaleMode(it) },
                        onPlayerEnhancementsChanged = viewModel::setSessionPlayerEnhancements,
                        onPlayerUtilitiesChanged = viewModel::setSessionPlayerUtilities,
                        onScreenshot = { },
                        onSleepTimerChanged = viewModel::setSleepTimer,
                        onSleepAfterEpisodeChanged = viewModel::setSleepAfterEpisode,
                        onPlayExternal = launchExternalPlayer,
                onReportPlayback = viewModel::openPlaybackReport,
                        onDownloadSubtitle = { viewModel.downloadSubtitleTrack(it) },
                    )
                }
            }
        }

        if (embedUrl == null && currentUrl != null) {
            // Get headers from the matching source in streamingData. The match is by exact
            // URL — if a quality URL drifted from sources[].url, fall back to the first
            // source's headers (variants share Referer/UA) rather than sending none.
            val currentSource = uiState.streamingData?.sources?.find { it.url == currentUrl }
            val streamHeaders = currentSource?.headers
                ?: uiState.streamingData?.sources?.firstOrNull()?.headers
                ?: uiState.streamingData?.headers
            LaunchedEffect(currentUrl) {
                if (currentSource == null && !uiState.streamingData?.sources.isNullOrEmpty()) {
                    println(
                        "[WatchScreen] header lookup MISS: currentUrl not in sources " +
                            "(n=${uiState.streamingData.sources.size}) — using first-source headers " +
                            "${streamHeaders?.keys}",
                    )
                }
            }
            val streamHeaderKey = remember(streamHeaders) {
                streamHeaders?.entries
                    ?.sortedBy { it.key }
                    ?.joinToString("\u0001") { "${it.key}=${it.value}" }
                    .orEmpty()
            }
            val playbackUrl = remember(currentUrl, streamHeaderKey, uiState.targetLang, uiState.currentServer) {
                val selectedUrl = HlsPngTsStrip.withHlsAudioPreference(currentUrl, uiState.targetLang)
                if (shouldUseLocalStreamProxy(selectedUrl, uiState.currentServer, streamHeaders)) {
                    StreamProxy.proxyUrl(selectedUrl, streamHeaders)
                } else {
                    selectedUrl
                }
            }

            // Desktop: We now use our custom Compose PlayerControls instead of mpv's OSC
            val useOsc = false
            // Offline videos (MKV) may have fonts embedded in the container — allow them.
            // Online streams always use API-downloaded fonts, so embedded fonts must be off.
            val useEmbeddedFonts = uiState.offlinePath != null
            val playerState = rememberVideoPlayerState(
                url = playbackUrl,
                mediaKey = "${uiState.animeId}:${uiState.currentEpisodeNumber}",
                // Anikoto/Mewstream: MediaCodec often opens audio-only / blank surface on phones
                // and real TVs. Force software decode; VideoPlayerSurface also re-applies hwdec
                // as a runtime property (setOption after shared-core init is ignored).
                hwdec = if (isDesktopPlatform || HlsPngTsStrip.isAnikotoFamilyServer(uiState.currentServer) || HlsPngTsStrip.isNativeProviderServer(uiState.currentServer)) "no" else "auto",
                startPosition = uiState.savedWatchPosition,
                fontsDir = uiState.currentFontsDir,
                embeddedFonts = useEmbeddedFonts,
                showControls = useOsc,
                autoPlay = uiState.autoPlay && !uiState.pauseForExternalPlayer(),
                speed = if (uiState.isBoostSpeedActive) {
                    if (uiState.playbackSpeed >= 2.0) (uiState.playbackSpeed + 1.0).coerceAtMost(4.0) else 2.0
                } else uiState.playbackSpeed,
                subtitleSize = uiState.subtitleSize,
                headers = streamHeaders,
                enhancements = uiState.playerEnhancements,
                utilities = uiState.playerUtilities,
                screenshotAnimeTitle = uiState.episodeData?.title?.resolveDisplayTitle()
                    ?: uiState.offlineTitle
                    ?: "Anime",
                screenshotEpisodeNumber = uiState.currentEpisodeNumber,
            )

            var viewingSeeking by remember(playerState) { mutableStateOf(false) }
            var showHandoff by remember(playerState) { mutableStateOf(false) }
            NativeViewingObserver(playerState, playbackSnapshot, viewModel, viewingSeeking)
            if (showHandoff && playbackSnapshot?.isOnlineCatalog == true) {
                HandoffSenderDialog(playerState, playbackSnapshot, onDismiss = { showHandoff = false })
            }

            DisposableEffect(playerState, uiState.playbackGeneration) {
                externalHandoffPlayerState = playerState
                onPlayerStateReady?.invoke(playerState)
                onDispose { externalHandoffPlayerState = null }
            }

            LaunchedEffect(uiState.playerEnhancements) {
                // Assign a fresh sanitized copy so mpv always sees a value change
                val next = uiState.playerEnhancements.sanitized()
                playerState.enhancements = next
                playerState.brightness = next.brightness.toDouble()
                println(
                    "[Watch] enhancements → preset=${next.colorPreset} " +
                        "sat=${next.saturation} bri=${next.brightness}",
                )
            }

            LaunchedEffect(uiState.playerUtilities) {
                playerState.utilities = uiState.playerUtilities
            }

            LaunchedEffect(uiState.sleepTimerDeadlineMs) {
                val deadline = uiState.sleepTimerDeadlineMs ?: return@LaunchedEffect
                val remaining = deadline - Clock.System.now().toEpochMilliseconds()
                if (remaining > 0) kotlinx.coroutines.delay(remaining)
                playerState.pauseRequested = true
                val currentAudioLabel =
                    playerState.audioTracks.firstOrNull { it.first == playerState.selectedAudioTrack }
                        ?.second?.lowercase().orEmpty()
                viewModel.flushWatchProgress(
                    playerState.position,
                    playerState.duration.takeIf { it > 0 } ?: (playerState.position + 120.0),
                    if (currentAudioLabel.contains("eng")) "dub" else "sub",
                )
                viewModel.setSleepTimer(null)
                playerState.indicatorText = "Sleep timer finished"
            }

            LaunchedEffect(playerState.screenshotResult) {
                val result = playerState.screenshotResult ?: return@LaunchedEffect
                playerState.indicatorText = result
                kotlinx.coroutines.delay(3000)
                if (playerState.indicatorText == result) playerState.indicatorText = null
                playerState.screenshotResult = null
            }

            val externalPlayerActive by rememberUpdatedState(uiState.externalPlayerActive)
            DisposableEffect(playbackUrl, uiState.currentEpisodeNumber) {
                onDispose {
                    if (playerState.position >= 5.0) {
                        val audioLabel = playerState.audioTracks
                            .firstOrNull { it.first == playerState.selectedAudioTrack }
                            ?.second
                            ?.lowercase()
                            .orEmpty()
                        val trackLang = if (audioLabel.contains("eng")) "dub" else "sub"
                        val duration = playerState.duration.takeIf { it > 0 }
                            ?: (playerState.position + 120.0)
                        viewModel.flushWatchProgress(
                            playerState.position,
                            duration,
                            trackLang,
                            snapshot = playbackSnapshot,
                        )
                    }
                    if (!externalPlayerActive && shouldUseLocalStreamProxy(currentUrl, uiState.currentServer, streamHeaders)) {
                        StreamProxy.release(currentUrl)
                    }
                }
            }

            val skipIntro = uiState.effectiveIntroSkip()
            val skipOutro = uiState.effectiveOutroSkip()

            androidx.compose.runtime.SideEffect {
                if (playerState.seekTarget != null) {
                    playerState.lastUserSeekAtMs = Clock.System.now().toEpochMilliseconds()
                }
            }

            LaunchedEffect(uiState.currentEpisodeNumber, playbackUrl) {
                playerState.peakPlaybackPosition = 0.0
                playerState.peakPlaybackDuration = 0.0
            }

            LaunchedEffect(playerState.position, playerState.duration, playerState.lastUserSeekAtMs) {
                val pos = playerState.position
                val dur = playerState.duration
                val peak = playerState.peakPlaybackPosition
                val now = Clock.System.now().toEpochMilliseconds()
                val target = playerState.seekTarget
                val isUserSeekingToThisPos = if (target != null) {
                    kotlin.math.abs(pos - target) <= 15.0
                } else {
                    isWithinUserSeekCooldown(playerState.lastUserSeekAtMs, now) && (dur <= 0.0 || pos < dur - 15.0)
                }
                val isNormalPlaybackStep = playerState.isPlaying && !playerState.isBuffering && (pos - peak <= 15.0)

                if (pos > peak) {
                    if (isUserSeekingToThisPos || isNormalPlaybackStep || (peak == 0.0 && pos <= 10.0)) {
                        playerState.peakPlaybackPosition = pos
                    } else {
                        println(
                            "[WatchScreen] Spurious position jump ignored for peakPlaybackPosition: " +
                                "peak=$peak → pos=$pos (target=$target playing=${playerState.isPlaying} dur=$dur)",
                        )
                    }
                }

                // Detect fatal demuxer EOF jump (e.g. broken Anikage index.txt stream jumping from 0/19s to 428s):
                // If pos is near duration, but peak playback position never reached near duration and user didn't seek to end,
                // this is a broken stream error — do not save progress as completed, auto-switch to next server instead.
                if (dur >= 45.0 && pos >= dur - 5.0 && peak < dur - 30.0 && !isUserSeekingToThisPos &&
                    uiState.offlinePath == null && uiState.autoServerMode
                ) {
                    println(
                        "[WatchScreen] Instant demuxer EOF detected on broken server '${uiState.currentServer}' " +
                            "(pos=$pos dur=$dur peak=$peak target=$target) — triggering auto-server failover",
                    )
                    viewModel.tryNextServerAfterPlaybackFailure(uiState.savedWatchPosition.coerceAtLeast(0.0), forceFailover = true)
                }
            }

            LaunchedEffect(playerState.duration) {
                if (playerState.duration > playerState.peakPlaybackDuration) {
                    playerState.peakPlaybackDuration = playerState.duration
                }
            }

            LaunchedEffect(playbackUrl) {
                playerState.error = null
            }
            LaunchedEffect(uiState.isLoadingVideo) {
                if (uiState.isLoadingVideo) playerState.error = null
            }
            LaunchedEffect(playerState.position) {
                if (playerState.position > 15.0 && playerState.position < (playerState.duration - 5.0).coerceAtLeast(10.0) && playerState.isPlaying) {
                    playerState.error = null
                }
            }
            LaunchedEffect(playerState.error) {
                val error = playerState.error ?: return@LaunchedEffect
                if (uiState.offlinePath != null) return@LaunchedEffect
                // Still fetching a stream URL — never treat player teardown as a dead mirror.
                if (uiState.isLoadingVideo || uiState.isLoading) {
                    println("[WatchScreen] Ignoring player error while stream loading: ${error.take(120)}")
                    playerState.error = null
                    return@LaunchedEffect
                }
                if (!uiState.autoServerMode) {
                    println("[WatchScreen] Player error on manual pin (no auto failover): ${error.take(120)}")
                    // Leave error visible / clearable — user picks another server or Auto.
                    return@LaunchedEffect
                }
                val now = Clock.System.now().toEpochMilliseconds()
                // Skip-intro / scrub seeks often glitch HLS demux briefly — never re-fetch servers.
                if (playerState.hasLoadedMedia &&
                    isPostSeekFailoverBlocked(
                        lastUserSeekAtMs = playerState.lastUserSeekAtMs,
                        nowMs = now,
                        isBuffering = playerState.isBuffering,
                        hasLoadedMedia = playerState.hasLoadedMedia,
                    )
                ) {
                    println("[WatchScreen] Ignoring post-seek player error (no failover): ${error.take(120)}")
                    playerState.error = null
                    return@LaunchedEffect
                }
                // Soft transient errors mid-episode after healthy play: wait, don't thrash mirrors.
                if (hasHealthyPlaybackEvidence(
                        positionSec = playerState.position,
                        peakPositionSec = playerState.peakPlaybackPosition,
                        hasLoadedMedia = playerState.hasLoadedMedia,
                    )
                ) {
                    println("[WatchScreen] Ignoring mid-play error after healthy playback (no failover): ${error.take(120)}")
                    playerState.error = null
                    return@LaunchedEffect
                }
                println("[WatchScreen] Auto failover after player error: ${error.take(150)}")
                playerState.error = null
                viewModel.tryNextServerAfterPlaybackFailure(playerState.position)
            }

            // Hide server failover pill as soon as playback is actually running.
            // Position is read via snapshotFlow (NOT an effect key) — this used to
            // relaunch and call onPlaybackStarted at tick rate.
            LaunchedEffect(playerState.isPlaying, playerState.isBuffering, uiState.currentServer, uiState.offlinePath) {
                if (uiState.offlinePath != null) return@LaunchedEffect
                snapshotFlow { playerState.position }
                    .map { pos -> pos > 0.5 || (playerState.isPlaying && !playerState.isBuffering && pos > 0.05) }
                    .distinctUntilChanged()
                    .collect { started ->
                        if (started) viewModel.onPlaybackStarted(uiState.currentServer)
                    }
            }

            // "Connected to X" after failover: brief flash then hide (playback path also clears).
            LaunchedEffect(uiState.serverFailoverStatus) {
                val status = uiState.serverFailoverStatus ?: return@LaunchedEffect
                if (!status.isAutoSwitching && status.message.startsWith("Connected", ignoreCase = true)) {
                    kotlinx.coroutines.delay(900)
                    viewModel.clearServerFailoverStatus()
                }
            }

            // Resilient server watchdog: fail over only when a stream never starts.
            // Mid-episode rebuffer (esp. after long seeks on slow networks) is NOT a dead server —
            // switching mirrors causes the infinite "Opening … / Anikage → Anitaku" loop users report.
            // Manual server pins never auto-switch (only Auto mode).
            LaunchedEffect(
                uiState.currentServer,
                uiState.currentEpisodeNumber,
                uiState.streamingData,
                uiState.autoServerMode,
            ) {
                if (uiState.offlinePath != null) return@LaunchedEffect
                if (!uiState.autoServerMode) {
                    println("[WatchScreen] Server Watchdog idle — manual pin (${uiState.currentServer})")
                    return@LaunchedEffect
                }
                val server = uiState.currentServer
                if (server.isBlank()) return@LaunchedEffect

                println("[WatchScreen] Server Watchdog started for server '$server' (ep ${uiState.currentEpisodeNumber})")
                var stuckDurationMs = 0L
                var lastRecordedPos = playerState.position
                var lastBufferedPos = playerState.bufferedPosition

                while (coroutineContext.isActive &&
                    uiState.currentServer == server &&
                    uiState.autoServerMode
                ) {
                    kotlinx.coroutines.delay(1000)
                    // User is in settings — never auto-switch (that unmounts the player and closes settings).
                    if (uiState.showSettingsOverlay) {
                        stuckDurationMs = 0L
                        continue
                    }
                    // After Skip Intro / scrub (and while still rebuffering): never treat as dead server.
                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    if (isPostSeekFailoverBlocked(
                            lastUserSeekAtMs = playerState.lastUserSeekAtMs,
                            nowMs = nowMs,
                            isBuffering = playerState.isBuffering,
                            hasLoadedMedia = playerState.hasLoadedMedia,
                        )
                    ) {
                        stuckDurationMs = 0L
                        lastRecordedPos = playerState.position
                        lastBufferedPos = playerState.bufferedPosition
                        continue
                    }
                    // Don't ignore "paused" before the first frame — autoplay can report paused while stuck.
                    val neverLoaded = !playerState.hasLoadedMedia
                    if (playerState.isPaused && !neverLoaded && playerState.position > 0.5) {
                        stuckDurationMs = 0L
                        continue
                    }

                    val currentPos = playerState.position
                    val isPlaying = playerState.isPlaying
                    val isBuffering = playerState.isBuffering || neverLoaded
                    val hasStream = uiState.streamingData != null
                    val bufferedNow = playerState.bufferedPosition
                    // Buffer/cache still growing → stream is alive; reset stall timer.
                    val bufferMakingProgress = bufferedNow > lastBufferedPos + 0.15
                    lastBufferedPos = bufferedNow

                    val healthy = hasHealthyPlaybackEvidence(
                        positionSec = currentPos,
                        peakPositionSec = playerState.peakPlaybackPosition,
                        hasLoadedMedia = playerState.hasLoadedMedia,
                    )

                    // 1. Stream URL ready but no first frame / never FILE_LOADED
                    val isStuckStarting = hasStream && currentPos <= 0.5 &&
                        (neverLoaded || !isPlaying || isBuffering || playerState.duration <= 0.0) &&
                        !bufferMakingProgress &&
                        !healthy
                    // 2. Continuous buffering mid-stream with no forward buffer growth
                    val isStuckBuffering = isBuffering && currentPos > 0.5 && playerState.hasLoadedMedia &&
                        !bufferMakingProgress
                    // 3. Position frozen while marked playing
                    val isFrozen = isPlaying && !playerState.isBuffering && currentPos > 0.5 &&
                        kotlin.math.abs(currentPos - lastRecordedPos) < 0.1

                    // Once this server has produced real playback, mid-stream stalls are network —
                    // wait them out forever (user can switch servers manually). Only cold-start
                    // failures auto-failover.
                    if (healthy && (isStuckBuffering || isFrozen) && !isStuckStarting) {
                        if (stuckDurationMs > 0L && stuckDurationMs % 15_000L < 1_000L) {
                            println(
                                "[WatchScreen] Watchdog: mid-play rebuffer on healthy server '$server' " +
                                    "(pos=$currentPos peak=${playerState.peakPlaybackPosition} " +
                                    "buf=$bufferedNow) — NOT auto-switching",
                            )
                        }
                        stuckDurationMs = 0L
                        lastRecordedPos = currentPos
                        continue
                    }

                    if (isStuckStarting || isStuckBuffering || isFrozen) {
                        stuckDurationMs += 1000L
                        println(
                            "[WatchScreen] Watchdog: server '$server' stuck for ${stuckDurationMs / 1000}s " +
                                "(starting=$isStuckStarting, buffering=$isStuckBuffering, frozen=$isFrozen, " +
                                "pos=$currentPos playing=$isPlaying isBuf=${playerState.isBuffering} " +
                                "loaded=${playerState.hasLoadedMedia} buffered=$bufferedNow)",
                        )
                        // Cold open: proxied mewstream/PNG-TS often needs 20–40s (playlist + segments).
                        // Pre-healthy mid-play: be very patient so brief rebuffers don't kill the mirror.
                        val usesLocalProxy = playbackUrl.contains("127.0.0.1") ||
                            playbackUrl.contains("/proxy/")
                        val limitMs = when {
                            neverLoaded && usesLocalProxy -> 45_000L
                            neverLoaded -> 32_000L
                            isStuckBuffering && usesLocalProxy -> 50_000L
                            isStuckBuffering -> 40_000L
                            else -> 35_000L
                        }
                        if (stuckDurationMs >= limitMs) {
                            // Final guard: never thrash servers if we already had healthy playback.
                            if (healthy) {
                                println(
                                    "[WatchScreen] Watchdog: would have switched '$server' after " +
                                        "${limitMs / 1000}s but playback was healthy — staying put",
                                )
                                stuckDurationMs = 0L
                                lastRecordedPos = currentPos
                                continue
                            }
                            println(
                                "[WatchScreen] Watchdog TRIGGERED! Server '$server' stalled >${limitMs / 1000}s. " +
                                    "Auto-switching at pos=$currentPos",
                            )
                            stuckDurationMs = 0L
                            viewModel.tryNextServerAfterPlaybackFailure(currentPos)
                            break
                        }
                    } else {
                        stuckDurationMs = 0L
                        lastRecordedPos = currentPos
                    }
                }
            }

            // Resume: [rememberVideoPlayerState] keys only on [playbackUrl], so [savedWatchPosition] can
            // arrive after the player is created (e.g. GET /watch returns after the stream is ready).
            // Seek once duration is known and playback is still at the beginning.
            LaunchedEffect(playbackUrl, uiState.currentEpisodeNumber, uiState.savedWatchPosition) {
                val exact = uiState.authoritativeResumeSeconds
                val resumeAt = exact ?: uiState.savedWatchPosition
                if (exact == null && resumeAt < 1.0) return@LaunchedEffect
                var waited = 0
                fun durationIsPlausible(): Boolean {
                    val duration = playerState.duration
                    if (duration < 0.25) return false
                    return resumeAt <= 60.0 || duration >= resumeAt + 30.0
                }
                while (waited < 6_000 && !durationIsPlausible()) {
                    kotlinx.coroutines.delay(24)
                    waited += 24
                }
                if (!durationIsPlausible()) return@LaunchedEffect
                if (exact == null && playerState.position > 2.0) return@LaunchedEffect
                val safeEnd = (playerState.duration - 0.75).coerceAtLeast(0.0)
                val target = resumeAt.coerceIn(0.0, safeEnd)
                playerState.seekTarget = target
                if (exact != null && playbackSnapshot != null) viewModel.consumeAuthoritativeResume(playbackSnapshot, exact)
            }

            LaunchedEffect(Unit) {
                // Desktop + TV: park D-pad on the player surface immediately so OK/←/→ work
                // without needing a prior direction press. Chrome may take focus later when visible.
                if (isDesktopPlatform || isAndroidTvPlatform) {
                    kotlinx.coroutines.delay(80)
                    if (focusAttached[0]) runCatching { focusRequester.requestFocus() }
                }
            }

            // Skip button states mirroring Zen
            var skipIntroElapsed by remember(uiState.currentEpisodeNumber) { mutableStateOf(0L) }
            var skipIntroTimedOut by remember(uiState.currentEpisodeNumber) { mutableStateOf(false) }
            var skipIntroManualDismissed by remember(uiState.currentEpisodeNumber) { mutableStateOf(false) }

            var skipOutroElapsed by remember(uiState.currentEpisodeNumber) { mutableStateOf(0L) }
            var skipOutroTimedOut by remember(uiState.currentEpisodeNumber) { mutableStateOf(false) }
            var skipOutroManualDismissed by remember(uiState.currentEpisodeNumber) { mutableStateOf(false) }

            val SKIP_TIMEOUT = 10000L // 10 seconds

            // Update timers
            LaunchedEffect(playerState.position, playerState.isPlaying, playerState.isPaused) {
                if (!playerState.isPlaying || playerState.isPaused) return@LaunchedEffect

                val current = playerState.position
                val intro = skipIntro
                val outro = skipOutro

                // Intro timer logic
                if (intro != null && intro.start != null && intro.end != null && current >= intro.start && current < intro.end - 1.0) {
                    if (!skipIntroTimedOut && !skipIntroManualDismissed) {
                        // We use a fixed tick since this effect runs on position change (usually high frequency)
                        // For simplicity in KMP, we'll just use a separate timer for ticks
                    }
                } else {
                    // Reset if we leave the intro range
                    if (skipIntroTimedOut || skipIntroManualDismissed) {
                        skipIntroTimedOut = false
                        skipIntroManualDismissed = false
                        skipIntroElapsed = 0L
                    }
                }

                // Outro timer logic
                if (outro != null && outro.start != null && outro.end != null && current >= outro.start && current < outro.end - 1.0) {
                    // Similar for outro
                } else {
                    if (skipOutroTimedOut || skipOutroManualDismissed) {
                        skipOutroTimedOut = false
                        skipOutroManualDismissed = false
                        skipOutroElapsed = 0L
                    }
                }
            }

            // Skip intro/outro timers — driven by position updates instead of a 10 Hz
            // polling loop: zero wakeups while paused/backgrounded, and elapsed time is
            // tracked on the wall clock so it matches the old 100 ms ticks.
            LaunchedEffect(uiState.currentEpisodeNumber) {
                var lastTickAt = 0L
                snapshotFlow {
                    if (playerState.isPlaying && !playerState.isPaused) playerState.position else null
                }.collect { current ->
                    if (current == null) {
                        skipIntroElapsed = 0L
                        skipOutroElapsed = 0L
                        lastTickAt = 0L
                        return@collect
                    }
                    val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    val delta = if (lastTickAt == 0L) 0L else (now - lastTickAt).coerceIn(0L, 1_000L)
                    lastTickAt = now
                    val intro = skipIntro
                    val outro = skipOutro

                    if (intro != null && intro.start != null && intro.end != null &&
                        (intro.isPositionInRange(current) || intro.isNearIntroStart(current))
                    ) {
                        if (!skipIntroTimedOut && !skipIntroManualDismissed) {
                            skipIntroElapsed += delta
                            if (skipIntroElapsed >= SKIP_TIMEOUT) skipIntroTimedOut = true
                        }
                    } else if (!skipIntroManualDismissed) {
                        skipIntroElapsed = 0L
                    }

                    if (outro != null && outro.start != null && outro.end != null && current >= outro.start && current < outro.end - 1.0) {
                        if (!skipOutroTimedOut && !skipOutroManualDismissed) {
                            skipOutroElapsed += delta
                            if (skipOutroElapsed >= SKIP_TIMEOUT) skipOutroTimedOut = true
                        }
                    } else {
                        skipOutroElapsed = 0L
                    }
                }
            }

            // Include episode number so next-episode always re-pushes tracks even when the
            // subtitle list object is briefly empty mid-fetch then refilled.
            // Include episode number so next-episode always re-pushes tracks even when the
            // subtitle list object is briefly empty mid-fetch then refilled.
            // Deliberately NOT keyed on currentSubtitleUrl (selection goes through the
            // single-sub path) or hasLoadedMedia (FILE_LOADED re-applies lastAppliedSubUrls) —
            // re-pushing on those re-downloaded every subtitle on every pick / load event.
            LaunchedEffect(
                uiState.currentEpisodeNumber,
                uiState.availableSubtitles,
                uiState.subtitlesDisabled,
                uiState.isLoadingVideo,
            ) {
                if (uiState.isLoadingVideo) return@LaunchedEffect
                if (uiState.availableSubtitles.isNotEmpty() && !uiState.subtitlesDisabled) {
                    val mapped = uiState.availableSubtitles.mapNotNull { sub ->
                        sub.url?.let { url ->
                            Triple(
                                url,
                                sub.title ?: sub.resolvedLang ?: "Subtitle",
                                url == uiState.currentSubtitleUrl,
                            )
                        }
                    }
                    // Fresh list instance so the player always observes a change.
                    playerState.lastAppliedSubUrls = mapped.toList()
                    playerState.allSubUrls = mapped.toList()
                } else {
                    playerState.allSubUrls = null
                    playerState.lastAppliedSubUrls = null
                }
            }

            LaunchedEffect(
                uiState.currentEpisodeNumber,
                uiState.currentSubtitleUrl,
                uiState.isLoadingVideo,
                uiState.subtitlesDisabled,
                uiState.availableSubtitles,
                playerState.hasLoadedMedia,
            ) {
                if (uiState.isLoadingVideo) return@LaunchedEffect
                // Wait until demux is ready so prepareSubtitle + sub-add actually stick.
                if (!playerState.hasLoadedMedia &&
                    !uiState.subtitlesDisabled &&
                    uiState.currentSubtitleUrl != null
                ) {
                    return@LaunchedEffect
                }
                playerState.subFileUrl = when {
                    uiState.subtitlesDisabled -> "NONE"
                    uiState.currentSubtitleUrl != null -> uiState.currentSubtitleUrl
                    uiState.availableSubtitles.isEmpty() -> "NONE"
                    else -> null
                }
                playerState.subFileName =
                    uiState.availableSubtitles.firstOrNull { it.url == uiState.currentSubtitleUrl }
                        ?.let { it.title ?: it.resolvedLang } ?: "Subtitle"
            }

            LaunchedEffect(uiState.playbackSpeed, uiState.isBoostSpeedActive) {
                val effectiveSpeed = if (uiState.isBoostSpeedActive) {
                    if (uiState.playbackSpeed >= 2.0) (uiState.playbackSpeed + 1.0).coerceAtMost(4.0) else 2.0
                } else {
                    uiState.playbackSpeed
                }
                playerState.playbackSpeed = effectiveSpeed
                playerState.indicatorText = if (uiState.isBoostSpeedActive) "${effectiveSpeed}x" else null
            }

            LaunchedEffect(uiState.videoScaleMode) {
                playerState.aspectRatio = uiState.videoScaleMode
            }

            LaunchedEffect(uiState.autoPlay, uiState.externalPlayerSettings != null, uiState.externalPlayerLaunchAttempted) {
                playerState.pauseRequested = !uiState.autoPlay || uiState.pauseForExternalPlayer()
            }

            LaunchedEffect(uiState.externalPlayerActive) {
                if (uiState.externalPlayerActive) playerState.pauseRequested = true
            }

            LaunchedEffect(playerState.pauseRequested) {
                if (!playerState.pauseRequested && uiState.externalPlayerActive) {
                    viewModel.resumeBuiltInPlayer()
                }
            }

            LaunchedEffect(playerState.duration, uiState.currentEpisodeNumber) {
                if (playerState.duration >= 60.0) {
                    viewModel.clampSkipRangesToDuration(playerState.duration)
                    viewModel.refreshSkipTimesWhenDurationKnown(playerState.duration)
                }
            }

            LaunchedEffect(uiState.subtitleSize) {
                playerState.subtitleSize = uiState.subtitleSize
            }

            LaunchedEffect(playerState.isPaused) {
                if (playerState.hasLoadedMedia && playerState.isPaused) {
                    val duration = playerState.duration.takeIf { it > 0 } ?: (playerState.position + 120.0)
                    viewModel.pulseNowPlaying(playerState.position, duration, paused = true)
                }
            }

            LaunchedEffect(playerState.isPlaying, playerState.isPaused) {
                while (playerState.isPlaying && !playerState.isPaused) {
                    kotlinx.coroutines.delay(5000)
                    if (playerState.position >= 5.0) {
                        val currentAudioLabel =
                            playerState.audioTracks.firstOrNull { it.first == playerState.selectedAudioTrack }?.second?.lowercase()
                                ?: ""
                        val trackLang = if (currentAudioLabel.contains("eng")) "dub" else "sub"
                        val duration = playerState.duration.takeIf { it > 0 }
                            ?: (playerState.position + 120.0)
                        val safePosition = if (playerState.position >= duration - 5.0 && playerState.peakPlaybackPosition < duration - 15.0) {
                            playerState.peakPlaybackPosition
                        } else {
                            playerState.position
                        }
                        if (safePosition >= 5.0) {
                            viewModel.saveProgress(safePosition, duration, language = trackLang, snapshot = playbackSnapshot)
                            viewModel.pulseNowPlaying(safePosition, duration, paused = playerState.isPaused)
                        }
                        val watchedPercent = if (duration > 0.0) {
                            (playerState.peakPlaybackPosition.coerceAtLeast(safePosition) / duration) * 100.0
                        } else {
                            0.0
                        }
                        if (watchedPercent >= uiState.syncPercentage) {
                            val anime = uiState.episodeData?.anime
                            viewModel.markEpisodeWatched(
                                anilistId = anime?.anilistId ?: uiState.episodeData?.anilistId,
                                malId = anime?.malId ?: uiState.episodeData?.malId,
                                totalEpisodes = anime?.epCount,
                            )
                        }
                    }
                }
            }

            LaunchedEffect(playerState.audioTracks, uiState.targetLang) {
                if (playerState.audioTracks.isNotEmpty() && uiState.targetLang != null) {
                    val target = uiState.targetLang
                    val track = playerState.audioTracks.find {
                        val label = it.second.lowercase()
                        if (target == "dub") label.contains("eng") else (label.contains("jpn") || label.contains("ja"))
                    }
                    if (track != null && playerState.selectedAudioTrack != track.first) {
                        playerState.selectedAudioTrack = track.first
                    }
                }
            }

            LaunchedEffect(uiState.episodeData, uiState.currentEpisodeNumber) {
                val allEps = uiState.episodeData?.episodes ?: emptyList()
                val current = uiState.currentEpisodeNumber
                playerState.hasPrevEpisode = allEps.any { it.number < current }
                playerState.hasNextEpisode = allEps.any { it.number > current }
            }

            LaunchedEffect(playerState.mediaNextEpisodeCount, uiState.offlinePath) {
                if (playerState.mediaNextEpisodeCount == 0) return@LaunchedEffect
                if (uiState.offlinePath != null) return@LaunchedEffect
                if (playerState.hasNextEpisode) {
                    val nextEp = uiState.episodeData?.episodes?.filter { it.number > uiState.currentEpisodeNumber }
                        ?.minByOrNull { it.number }
                    if (nextEp != null) viewModel.onEpisodeSelected(nextEp.number)
                }
            }

            LaunchedEffect(playerState.mediaPrevEpisodeCount, uiState.offlinePath) {
                if (playerState.mediaPrevEpisodeCount == 0) return@LaunchedEffect
                if (uiState.offlinePath != null) return@LaunchedEffect
                if (playerState.hasPrevEpisode) {
                    val prevEp = uiState.episodeData?.episodes?.filter { it.number < uiState.currentEpisodeNumber }
                        ?.maxByOrNull { it.number }
                    if (prevEp != null) viewModel.onEpisodeSelected(prevEp.number)
                }
            }

            val episodeData = uiState.episodeData
            val currentEp = uiState.episodeData?.episodes?.find { it.number == uiState.currentEpisodeNumber }
            val animeTitle = episodeData?.title?.resolveDisplayTitle()?.takeIf { it.isNotBlank() }
                ?: uiState.offlineTitle
            val epTitle = currentEp?.resolvedTitleOrNull()
            // Apple TV style: bold title = episode name (or anime), meta = Episode N · anime
            val title = epTitle ?: animeTitle.orEmpty()
            val metaLine = buildString {
                append("Episode ${uiState.currentEpisodeNumber}")
                if (animeTitle != null && epTitle != null) {
                    append(" · ")
                    append(animeTitle)
                } else if (animeTitle != null && epTitle == null) {
                    // title already is anime; keep meta short
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    DiscordRichPresenceManager.clear()
                    viewModel.stopNowPlaying()
                }
            }

            val discordPresenceEnabled by AppComponent.settingsStore.discordRichPresenceFlow
                .collectAsState(initial = false)
            LaunchedEffect(discordPresenceEnabled) {
                DiscordRichPresenceManager.configure(discordPresenceEnabled)
                if (!discordPresenceEnabled) DiscordRichPresenceManager.clear()
            }

            val presencePositionBucket = (playerState.position / 15).toInt()
            LaunchedEffect(
                animeTitle,
                currentEp?.title,
                currentEp?.titles,
                currentEp?.titleRomaji,
                currentEp?.titleRomanji,
                currentEp?.titleJapanese,
                uiState.currentEpisodeNumber,
                playerState.isPlaying,
                playerState.isPaused,
                playerState.duration,
                presencePositionBucket,
            ) {
                if (!discordPresenceEnabled) return@LaunchedEffect
                val presenceTitle = animeTitle?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
                val episodeLabel = currentEp?.resolvedTitleOrNull()
                val state = buildString {
                    append(if (playerState.isPaused || !playerState.isPlaying) "Paused" else "Episode")
                    append(" ${uiState.currentEpisodeNumber}")
                    episodeLabel?.let { append(" - $it") }
                }

                val now = Clock.System.now().toEpochMilliseconds()
                val positionMillis = playerState.position.coerceAtLeast(0.0).toLong() * 1000L
                val durationMillis = playerState.duration.coerceAtLeast(0.0).toLong() * 1000L
                val isActivelyPlaying = playerState.isPlaying && !playerState.isPaused
                val animeSlug = uiState.episodeData?.anime?.animeId?.takeIf { it.isNotBlank() } ?: uiState.animeId
                val coverUrl = uiState.episodeData?.anime?.coverImage?.bestUrl
                DiscordRichPresenceManager.update(
                    DiscordPresenceActivity(
                        details = presenceTitle,
                        state = state,
                        startTimestampMillis = if (isActivelyPlaying && positionMillis > 0L) now - positionMillis else null,
                        endTimestampMillis = if (isActivelyPlaying && durationMillis > positionMillis) now + (durationMillis - positionMillis) else null,
                        largeImageUrl = coverUrl,
                        largeImageText = "Watching on Anisurge",
                        smallImageText = if (isActivelyPlaying) "Playing" else "Paused",
                        buttons = listOf(
                            DiscordPresenceButton(
                                label = "View Info",
                                url = "https://mizuki.to/anime/$animeSlug",
                            ),
                        ),
                    )
                )
            }

            LaunchedEffect(playerState.position, playerState.duration, playerState.isPlaying, playerState.isBuffering, playerState.lastUserSeekAtMs) {
                // Prefer the largest credible duration. At true EOF Android can clear the
                // current duration while the peak duration remains available.
                val pos = playerState.position
                val dur = effectivePlaybackDuration(playerState.duration, playerState.peakPlaybackDuration)
                if (dur <= 0.0) return@LaunchedEffect
                val atNaturalEnd = watchedEnoughForAutoNext(pos, dur, playerState.peakPlaybackPosition)
                if (!atNaturalEnd) {
                    // Mid-episode: only advance while actively playing (not buffer-stalled near end).
                    if (!playerState.isPlaying || playerState.isBuffering || playerState.isPaused) {
                        return@LaunchedEffect
                    }
                } else if (playerState.isPaused) {
                    // User paused at the end / credits — do not force next.
                    return@LaunchedEffect
                }
                val now = Clock.System.now().toEpochMilliseconds()
                if (isWithinUserSeekAutoNextCooldown(playerState.lastUserSeekAtMs, now)) return@LaunchedEffect

                if (playerState.hasNextEpisode && atNaturalEnd) {
                    if (viewModel.tryAutoAdvanceToNextEpisode(
                            pos,
                            dur,
                            playerState.peakPlaybackPosition,
                            playerState.lastUserSeekAtMs,
                        )
                    ) {
                        return@LaunchedEffect
                    }
                }
            }

            // Auto-skip: poll position via snapshotFlow so seeks fire when Aniskip data arrives late.
            LaunchedEffect(
                uiState.autoSkipIntro,
                uiState.autoSkipOutro,
                skipIntro,
                skipOutro,
                uiState.currentEpisodeNumber,
            ) {
                if (!uiState.autoSkipIntro && !uiState.autoSkipOutro) return@LaunchedEffect
                val autoIntro = uiState.autoSkipIntro
                val autoOutro = uiState.autoSkipOutro

                var lastSkipAt = -1.0
                snapshotFlow {
                    Triple(
                        playerState.position,
                        playerState.duration,
                        Pair(skipIntro, skipOutro),
                    )
                }
                    .filter { (_, dur, markers) -> dur >= 60.0 && (markers.first != null || markers.second != null) }
                    .collect { (pos, dur, markers) ->
                        val now = Clock.System.now().toEpochMilliseconds()
                        if (isWithinUserSeekCooldown(playerState.lastUserSeekAtMs, now)) return@collect
                        if (playerState.seekTarget != null) return@collect
                        val intro = if (autoIntro) markers.first else null
                        val outro = if (autoOutro) markers.second else null
                        val target = skipSeekTargetForPosition(intro, outro, pos, dur) ?: return@collect
                        if (kotlin.math.abs(target - lastSkipAt) < 1.0) return@collect
                        // Only auto-skip forward — never override a backward scrub.
                        if (target < pos - 1.0) return@collect
                        lastSkipAt = target
                        playerState.seekTarget = target
                    }
            }

            val pipManager = rememberPipManager()
            val castManager = rememberCastManager()
            val castSession = castManager.state()

            // The cast controller is re-created with the player UI (e.g. on every episode change)
            // and briefly reports "not connected" until it re-binds the running session, so the
            // effect below reads the latest state after its delay instead of a stale snapshot.
            val latestCastSession by rememberUpdatedState(castSession)
            val latestCastManager by rememberUpdatedState(castManager)


            fun buildCastRequest(streamUrl: String, startSec: Double): CastMediaRequest {
                val castTitle = title.ifBlank { uiState.offlineTitle ?: "Anime" }
                val subs = playerState.allSubUrls.orEmpty().ifEmpty {
                    uiState.availableSubtitles.mapNotNull { sub ->
                        val u = sub.url?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        Triple(
                            u,
                            sub.title ?: sub.resolvedLang ?: "Subtitle",
                            u == uiState.currentSubtitleUrl || sub.is_default == true,
                        )
                    }
                }
                return CastMediaRequest(
                    // Same local sub/dub audio selector the in-app player uses (fragment only,
                    // never sent upstream) so the receiver gets the chosen audio rendition.
                    url = HlsPngTsStrip.withHlsAudioPreference(streamUrl, uiState.targetLang),
                    headers = streamHeaders,
                    title = castTitle,
                    subtitle = "Episode ${uiState.currentEpisodeNumber}",
                    startPositionSec = startSec.coerceAtLeast(0.0),
                    subtitles = subs,
                    imageUrl = uiState.episodeData?.anime?.imageUrl
                        ?: uiState.episodeData?.anime?.bannerUrl,
                    subtitleDelaySec = uiState.playerUtilities.subtitleDelaySeconds,
                )
            }

            fun castNow(streamUrl: String, startSec: Double) {
                viewModel.castedUrl = streamUrl
                viewModel.castedEpisode = uiState.currentEpisodeNumber
                viewModel.castedSubtitleDelaySec = uiState.playerUtilities.subtitleDelaySeconds
                latestCastManager.castMedia(buildCastRequest(streamUrl, startSec))
            }

            // Subtitle delay changed in the player settings while casting: the receiver loads
            // subtitles once, so reload at the current position. (Audio delay cannot be applied to
            // the receiver: it re-aligns audio and video per segment; the slider is disabled.)
            LaunchedEffect(uiState.playerUtilities.subtitleDelaySeconds) {
                val sub = uiState.playerUtilities.subtitleDelaySeconds
                if (sub == viewModel.castedSubtitleDelaySec) return@LaunchedEffect
                // Wait until the slider settles.
                delay(1200)
                val url = currentUrl
                val session = latestCastSession
                if (!session.isCasting || url.isNullOrBlank() || url != viewModel.castedUrl) return@LaunchedEffect
                println("[WatchCast] subtitle delay ${sub}s -> reload at ${session.positionSec}")
                castNow(url, session.positionSec)
            }

            LaunchedEffect(castSession.isCasting) { viewModel.setCasting(castSession.isCasting) }

            // Next episode / episode picker / quality or server switch while casting:
            // load the new source on the receiver instead of continuing the old one.
            LaunchedEffect(currentUrl, castSession.isConnected) {
                val url = currentUrl
                val casted = viewModel.castedUrl
                if (!castSession.isConnected || casted == null || url.isNullOrBlank() || url == casted) {
                    return@LaunchedEffect
                }
                val sameEpisode = viewModel.castedEpisode == uiState.currentEpisodeNumber
                val start = if (sameEpisode) castSession.positionSec else 0.0
                // Give the new source a moment to deliver its subtitle list.
                delay(1500)
                if (!latestCastSession.isConnected) return@LaunchedEffect
                println("[WatchCast] follow ${if (sameEpisode) "source change" else "episode ${uiState.currentEpisodeNumber}"} start=$start")
                castNow(url, start)
            }

            // Receiver reached the end of the episode: same auto-next rules as local playback.
            LaunchedEffect(castSession.isFinished) {
                if (!castSession.isFinished) return@LaunchedEffect
                // The TV finished an older episode while the phone already moved on: the follow
                // effect re-casts the current one, so do not advance a second time.
                if (viewModel.castedEpisode != uiState.currentEpisodeNumber) return@LaunchedEffect
                val dur = castSession.durationSec.takeIf { it > 0 } ?: playerState.duration
                if (dur <= 0.0) return@LaunchedEffect
                viewModel.tryAutoAdvanceToNextEpisode(dur, dur, dur, playerState.lastUserSeekAtMs, fromPlayerEof = true)
            }

            LaunchedEffect(uiState.playbackGeneration, uiState.externalPlayerSettings, currentUrl, castSession.isCasting) {
                if (castSession.isCasting) viewModel.resumeBuiltInPlayer()
                else viewModel.tryDefaultExternalPlayer()
            }

            // Mirror Cast remote state into playerState so existing controls work unchanged.
            var wasCasting by remember { mutableStateOf(false) }
            LaunchedEffect(
                castSession.isCasting,
                castSession.isConnected,
                castSession.positionSec,
                castSession.durationSec,
                castSession.isPlaying,
                castSession.isBuffering,
                castSession.error,
                castSession.deviceName,
            ) {
                val casting = castSession.isCasting
                playerState.isRemoteCasting = casting
                if (casting) {
                    if (!wasCasting) {
                        // Entering cast: clear local pause flag so we don't immediately pause the TV
                        // (load request autoplays). Local mpv stays paused via isRemoteCasting.
                        playerState.pauseRequested = false
                        wasCasting = true
                    }
                    playerState.isPlaying = castSession.isPlaying
                    playerState.isPaused = !castSession.isPlaying
                    // Do not keep overwriting pauseRequested — user toggles drive Cast commands.
                    // Icon uses isPlaying while casting (see PlayerControls).
                    playerState.isBuffering = castSession.isBuffering
                    playerState.hasLoadedMedia = true
                    if (castSession.positionSec > 0 || castSession.durationSec > 0) {
                        playerState.position = castSession.positionSec
                        if (castSession.durationSec > 0) {
                            playerState.duration = castSession.durationSec
                        }
                    }
                    val device = castSession.deviceName
                    if (device != null) {
                        playerState.indicatorText = "Casting to $device"
                    }
                } else {
                    if (wasCasting) {
                        // Resume local player at last cast position.
                        playerState.seekTarget = castSession.positionSec.takeIf { it > 0 }
                            ?: playerState.position
                        playerState.pauseRequested = false
                        playerState.indicatorText = null
                        wasCasting = false
                    }
                    playerState.isRemoteCasting = false
                }
                castSession.error?.let { err ->
                    // Emulators / de-Googled devices always fail Cast module load — never toast that.
                    val noisy = err.contains("ModuleUnavailable", ignoreCase = true) ||
                        err.contains("DynamiteModule", ignoreCase = true) ||
                        err.contains("No acceptable module", ignoreCase = true) ||
                        err.contains("Cast unavailable", ignoreCase = true)
                    if (!noisy && !tvSimple) {
                        playerState.indicatorText = err
                    }
                }
            }

            // Forward play/pause from controls → Cast only when UI disagrees with remote.
            LaunchedEffect(playerState.pauseRequested, castSession.isCasting, castSession.isPlaying) {
                if (!castSession.isCasting) return@LaunchedEffect
                val wantPause = playerState.pauseRequested
                val remotePaused = !castSession.isPlaying
                if (wantPause == remotePaused) return@LaunchedEffect
                if (wantPause) castManager.pause() else castManager.play()
            }

            // Forward seeks from controls → Cast.
            LaunchedEffect(playerState.seekTarget, castSession.isCasting) {
                val target = playerState.seekTarget ?: return@LaunchedEffect
                if (!castSession.isCasting) return@LaunchedEffect
                playerState.lastUserSeekAtMs = Clock.System.now().toEpochMilliseconds()
                castManager.seek(target)
                playerState.position = target
                playerState.seekTarget = null
            }

            // Attach focusRequester + focusable on desktop AND Android TV so the D-pad /
            // keyboard key handler below actually receives events. On phones we skip it to
            // avoid unnecessary focus work and the "pending composition" crash that can occur
            // when navigation removes the SurfaceView mid-apply.
            //
            // TV chrome rule: while player chrome is visible, the surface is NOT focusable so
            // D-pad only moves among Close / Settings / Play / Episodes (not seek). When chrome
            // hides, surface becomes focusable again for OK=play/pause and ←/→=seek.
            val wantsPlayerFocus = isDesktopPlatform || isAndroidTvPlatform
            var tvChromeVisible by remember { mutableStateOf(true) }
            val panelOpen = isAndroidTvPlatform &&
                (uiState.activeSidePanel != null || uiState.showSettingsOverlay)
            val surfaceTakesDpad = wantsPlayerFocus &&
                !(isAndroidTvPlatform && (tvChromeVisible || panelOpen))
            val playerInteractionModifier = if (wantsPlayerFocus) {
                Modifier
                    .focusRequester(focusRequester)
                    .onGloballyPositioned { focusAttached[0] = true }
                    .focusable(enabled = surfaceTakesDpad || isDesktopPlatform)
            } else {
                Modifier
            }

            if (isAndroidTvPlatform) {
                SafeRequestFocusEffect(
                    key = panelOpen to tvChromeVisible,
                    enabled = !panelOpen && !tvChromeVisible,
                    delayMs = 80,
                    requester = focusRequester,
                )
            }

            Box(
                modifier = modifier
                    .background(Color.Black)
                    .then(playerInteractionModifier)
                    .onKeyEvent { event ->
                        // Side panel / settings open: never steal D-pad or OK from panel focus.
                        if (isAndroidTvPlatform && panelOpen) {
                            return@onKeyEvent false
                        }
                        // Chrome is a *child* of this Box. Returning true here would consume
                        // bubbled D-pad keys and block focus moves (Settings, ±10s, Prev/Next).
                        // Surface is not focusable while chrome is up, so leave keys alone.
                        if (isAndroidTvPlatform && tvChromeVisible) {
                            return@onKeyEvent false
                        }
                        if (isDesktopPlatform) {
                            val boostActive = event.isShiftPressed && event.type == KeyEventType.KeyDown
                            if (boostActive != uiState.isBoostSpeedActive) {
                                viewModel.setBoostSpeedActive(boostActive)
                                playerState.canvasPointerMoved = Clock.System.now().toEpochMilliseconds()
                            }
                        }
                        if (event.type == KeyEventType.KeyDown) {
                            val now = Clock.System.now().toEpochMilliseconds()
                            when (event.key) {
                                // Mid button: play/pause only while surface owns focus (chrome hidden).
                                Key.DirectionCenter, Key.Spacebar, Key.Enter, Key.NumPadEnter, Key.K -> {
                                    playerState.pauseRequested = !playerState.isPaused
                                    playerState.tvChromeFocusHint = 0
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.DirectionLeft, Key.J -> {
                                    val nPos = (playerState.position - 10).coerceAtLeast(0.0)
                                    playerState.seekTarget = nPos
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.DirectionRight, Key.L -> {
                                    val nPos = (playerState.position + 10).coerceAtMost(playerState.duration)
                                    playerState.seekTarget = nPos
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.F -> {
                                    onFullscreenToggle()
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.M -> {
                                    playerState.isMuted = !playerState.isMuted
                                    playerState.indicatorText = if (playerState.isMuted) "Muted" else "Unmuted"
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.DirectionUp -> {
                                    if (isAndroidTvPlatform) {
                                        // Chrome on → focus Close, then → Settings (not seek).
                                        playerState.tvChromeFocusHint = 1
                                        playerState.canvasPointerMoved = now
                                        true
                                    } else {
                                        val newVol = (playerState.volume + 5.0).coerceIn(0.0, 130.0)
                                        playerState.volume = newVol
                                        playerState.indicatorText = "Volume: ${newVol.toInt()}%"
                                        playerState.canvasPointerMoved = now
                                        true
                                    }
                                }

                                Key.DirectionDown -> {
                                    if (isAndroidTvPlatform) {
                                        // Chrome on → focus Episodes (then ←/→ Prev/Next).
                                        playerState.tvChromeFocusHint = 2
                                        playerState.canvasPointerMoved = now
                                        true
                                    } else {
                                        val newVol = (playerState.volume - 5.0).coerceIn(0.0, 130.0)
                                        playerState.volume = newVol
                                        playerState.indicatorText = "Volume: ${newVol.toInt()}%"
                                        playerState.canvasPointerMoved = now
                                        true
                                    }
                                }

                                Key.N -> {
                                    if (playerState.hasNextEpisode) {
                                        val nextEp =
                                            uiState.episodeData?.episodes?.filter { it.number > uiState.currentEpisodeNumber }
                                                ?.minByOrNull { it.number }
                                        if (nextEp != null) viewModel.onEpisodeSelected(nextEp.number)
                                        true
                                    } else false
                                }

                                Key.P -> {
                                    if (playerState.hasPrevEpisode) {
                                        val prevEp =
                                            uiState.episodeData?.episodes?.filter { it.number < uiState.currentEpisodeNumber }
                                                ?.maxByOrNull { it.number }
                                        if (prevEp != null) viewModel.onEpisodeSelected(prevEp.number)
                                        true
                                    } else false
                                }

                                Key.S -> {
                                    val target = skipSeekTargetForPosition(
                                        skipIntro,
                                        skipOutro,
                                        playerState.position,
                                        playerState.duration,
                                    )
                                    if (target != null) {
                                        playerState.seekTarget = target
                                        true
                                    } else {
                                        false
                                    }
                                }

                                Key.LeftBracket -> {
                                    val current = uiState.playbackSpeed
                                    val next = (((current - 0.1) * 100.0).roundToInt() / 100.0).coerceIn(0.25, 4.0)
                                    viewModel.setSpeed(next)
                                    playerState.indicatorText = "${next}x"
                                    true
                                }

                                Key.RightBracket -> {
                                    val current = uiState.playbackSpeed
                                    val next = (((current + 0.1) * 100.0).roundToInt() / 100.0).coerceIn(0.25, 4.0)
                                    viewModel.setSpeed(next)
                                    playerState.indicatorText = "${next}x"
                                    true
                                }

                                Key.Backslash -> {
                                    viewModel.setSpeed(1.0)
                                    playerState.indicatorText = "1.0x"
                                    true
                                }

                                Key.C -> {
                                    if (uiState.offlinePath == null) {
                                        viewModel.toggleSettingsOverlay(SettingsMenuPage.SUBTITLES)
                                        true
                                    } else false
                                }

                                Key.E -> {
                                    if (uiState.offlinePath == null) {
                                        viewModel.toggleSidePanel("episodes")
                                        true
                                    } else false
                                }

                                Key.I -> {
                                    if (uiState.offlinePath == null) {
                                        viewModel.toggleSidePanel("info")
                                        true
                                    } else false
                                }

                                Key.O -> {
                                    viewModel.toggleSettingsOverlay()
                                    true
                                }

                                Key.Escape, Key.Back -> {
                                    if (uiState.showSettingsOverlay) {
                                        viewModel.toggleSettingsOverlay()
                                        true
                                    } else if (uiState.activeSidePanel != null) {
                                        viewModel.toggleSidePanel(null)
                                        true
                                    } else if (uiState.isFullscreen) {
                                        onBack()
                                        true
                                    } else if (isAndroidTvPlatform) {
                                        onBack()
                                        true
                                    } else false
                                }
                                // ── Earphone / headphone media buttons (cross-platform) ──
                                // Linux:   XF86AudioPlay / XF86AudioPause / XF86AudioNext / XF86AudioPrev
                                // Windows: VK_MEDIA_PLAY_PAUSE / VK_MEDIA_NEXT_TRACK / VK_MEDIA_PREV_TRACK
                                // macOS:   NX_KEYTYPE_PLAY / NX_KEYTYPE_NEXT / NX_KEYTYPE_PREVIOUS
                                Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> {
                                    playerState.pauseRequested = !playerState.isPaused
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.MediaStop -> {
                                    playerState.pauseRequested = true
                                    playerState.canvasPointerMoved = now
                                    true
                                }

                                Key.MediaNext -> {
                                    if (playerState.hasNextEpisode) {
                                        val nextEp =
                                            uiState.episodeData?.episodes?.filter { it.number > uiState.currentEpisodeNumber }
                                                ?.minByOrNull { it.number }
                                        if (nextEp != null) viewModel.onEpisodeSelected(nextEp.number)
                                        true
                                    } else false
                                }

                                Key.MediaPrevious -> {
                                    if (playerState.hasPrevEpisode) {
                                        val prevEp =
                                            uiState.episodeData?.episodes?.filter { it.number < uiState.currentEpisodeNumber }
                                                ?.maxByOrNull { it.number }
                                        if (prevEp != null) viewModel.onEpisodeSelected(prevEp.number)
                                        true
                                    } else false
                                }

                                else -> false
                            }
                        } else false
                    }
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        if (wantsPlayerFocus) runCatching { focusRequester.requestFocus() }
                    }
            ) {
                VideoPlayerSurface(
                    state = playerState,
                    modifier = Modifier.fillMaxSize(),
                    onFinished = {
                        if (uiState.sleepAfterEpisode) {
                            playerState.pauseRequested = true
                            viewModel.setSleepAfterEpisode(false)
                            playerState.indicatorText = "Sleep timer finished"
                            val currentAudioLabel =
                                playerState.audioTracks.firstOrNull { it.first == playerState.selectedAudioTrack }
                                    ?.second?.lowercase().orEmpty()
                            viewModel.flushWatchProgress(
                                playerState.position,
                                maxOf(playerState.duration, playerState.peakPlaybackDuration),
                                if (currentAudioLabel.contains("eng")) "dub" else "sub",
                            )
                        } else {
                            val endPos = maxOf(playerState.position, playerState.peakPlaybackPosition)
                            val endDur = maxOf(playerState.duration, playerState.peakPlaybackDuration)
                            viewModel.tryAutoAdvanceToNextEpisode(
                                endPos,
                                endDur,
                                playerState.peakPlaybackPosition,
                                playerState.lastUserSeekAtMs,
                                fromPlayerEof = true,
                            )
                        }
                    }
                )

                playerState.error?.let { err ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.85f))
                            .clickable { playerState.error = null }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(err, color = Color(0xFFFFB74D), fontSize = 13.sp, modifier = Modifier.weight(1f, fill = false))
                            Text(
                                "Report",
                                color = Color.Black,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFFFB74D))
                                    .clickable { viewModel.openPlaybackReport() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                uiState.serverFailoverStatus?.let { status ->
                    ServerFailoverToastBanner(
                        status = status,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 68.dp),
                    )
                }

                // Render out our cross-platform compose player controls overlay
                val isOffline = uiState.offlinePath != null
                val malId = uiState.episodeData?.anime?.malId ?: uiState.episodeData?.animeId?.toIntOrNull()
                val anilistId = uiState.episodeData?.anime?.anilistId ?: uiState.episodeData?.animeId?.toIntOrNull()
                val totalEpisodes = uiState.episodeData?.anime?.episodes
                PlayerControls(
                    playerState = playerState,
                    streamingData = uiState.streamingData,
                    introMarker = skipIntro,
                    outroMarker = skipOutro,
                    title = title,
                    metaLine = metaLine,
                    streamServerLabel = viewModel.getServerInfo(uiState.currentServer)?.label
                        ?: uiState.currentServer.takeIf { it.isNotBlank() },
                    isFullscreen = uiState.isFullscreen,
                    onFullscreenToggle = onFullscreenToggle,
                    onBack = onBack,
                    onNextEpisode = {
                        if (!isOffline) {
                            val nextEp =
                                uiState.episodeData?.episodes?.filter { it.number > uiState.currentEpisodeNumber }
                                    ?.minByOrNull { it.number }
                            if (nextEp != null) viewModel.onEpisodeSelected(nextEp.number)
                        }
                    },
                    onPrevEpisode = {
                        if (!isOffline) {
                            val prevEp =
                                uiState.episodeData?.episodes?.filter { it.number < uiState.currentEpisodeNumber }
                                    ?.maxByOrNull { it.number }
                            if (prevEp != null) viewModel.onEpisodeSelected(prevEp.number)
                        }
                    },
                    nextEpisodeThumbnail = uiState.thumbnails["${uiState.currentEpisodeNumber + 1}"]
                        ?: uiState.episodeData?.episodes?.find { it.number == uiState.currentEpisodeNumber + 1 }?.thumbnail,
                    onCaptionsClick = { viewModel.toggleSettingsOverlay(SettingsMenuPage.SUBTITLES) },
                    onSettingsClick = { viewModel.toggleSettingsOverlay() },
                    onReportClick = viewModel::openPlaybackReport,
                    onSeekingChanged = { viewingSeeking = it },
                    onHandoffClick = if (playbackSnapshot?.isOnlineCatalog == true) { { showHandoff = true } } else null,
                    onInfoClick = { if (!isOffline) (onInfoClick ?: { viewModel.toggleSidePanel("info") }).invoke() },
                    onEpisodesClick = {
                        if (!isOffline) (onEpisodesClick ?: { viewModel.toggleSidePanel("episodes") }).invoke()
                    },
                    onCommentsClick = {
                        if (!isOffline) (onCommentsClick ?: { viewModel.toggleSidePanel("comments") }).invoke()
                    },
                    onWatchlistClick = { if (!isOffline) viewModel.toggleSettingsOverlay(SettingsMenuPage.WATCHLIST) },
                    onBoostSpeedChange = { viewModel.setBoostSpeedActive(it) },
                    isInWatchlist = uiState.episodeData?.folder != null,
                    currentFolder = uiState.episodeData?.folder,
                    isOffline = isOffline,
                    onExit = onExit,
                    onSyncMALClick = if (uiState.hasMalToken && malId != null) {
                        { viewModel.syncToMAL(malId, totalEpisodes) }
                    } else null,
                    onSyncAniListClick = if (uiState.hasAnilistToken && anilistId != null) {
                        { viewModel.syncToAniList(anilistId, totalEpisodes) }
                    } else null,
                    isSyncingMAL = uiState.isSyncingMal,
                    isSyncingAniList = uiState.isSyncingAnilist,
                    pipManager = if (tvSimple) null else pipManager,
                    castManager = if (tvSimple) null else castManager,
                    castSession = castSession,
                    onCastClick = if (tvSimple) null else {
                        {
                            if (castSession.isCasting || castSession.isConnected) {
                                castManager.disconnect()
                            } else {
                                val streamUrl = currentUrl
                                if (streamUrl.isNullOrBlank()) {
                                    playerState.indicatorText = "Nothing to cast"
                                } else {
                                    castNow(streamUrl, playerState.position)
                                }
                            }
                        }
                    },
                    showLibraryActions = showPlayerLibraryActions && !tvSimple,
                    showFullscreenButton = showFullscreenButton && !tvSimple,
                    compactControls = if (tvSimple) false else compactControls,
                    tvSimple = tvSimple,
                    keepChromeVisible = uiState.showSettingsOverlay,
                    playerFocusRequester = if (tvSimple) focusRequester else null,
                    onChromeVisibleChange = { visible ->
                        if (tvSimple) tvChromeVisible = visible
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Next Episode Autoplay Overlay — only show when actually playing through naturally,
                // not during a buffer stall near the end (Anitaku can sit at duration-2s while buffering).
                if (!isOffline && playerState.duration > 0 && playerState.hasNextEpisode &&
                    playerState.isPlaying && !playerState.isBuffering &&
                    playerState.position >= playerState.duration - 10.0) {
                    val remaining = (playerState.duration - playerState.position).toInt().coerceAtLeast(0)
                    Box(
                        modifier = Modifier.fillMaxSize().padding(bottom = 132.dp, end = 12.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.3f),
                                    androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                                )
                                .background(Color.Black.copy(alpha = 0.8f))
                                .clickable {
                                    val nextEp =
                                        uiState.episodeData?.episodes?.filter { it.number > uiState.currentEpisodeNumber }
                                            ?.minByOrNull { it.number }
                                    if (nextEp != null) viewModel.onEpisodeSelected(nextEp.number)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Next episode",
                                color = Color.White,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            if (uiState.autoNext) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "in ${remaining}s",
                                    color = Color.LightGray,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                androidx.compose.material.icons.Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Skip Intro Overlay (TV: D-pad focusable — plain clickable never receives OK)
                val intro = skipIntro
                val showSkipIntro = intro != null && intro.start != null && intro.end != null &&
                    (intro.isPositionInRange(playerState.position) || intro.isNearIntroStart(playerState.position)) &&
                    !skipIntroTimedOut && !skipIntroManualDismissed
                val skipIntroFocus = remember { FocusRequester() }
                LaunchedEffect(showSkipIntro, tvSimple) {
                    if (showSkipIntro && tvSimple) {
                        delay(80)
                        runCatching { skipIntroFocus.requestFocus() }
                    }
                }
                if (showSkipIntro) {
                    val progress = (1.0f - (skipIntroElapsed.toFloat() / SKIP_TIMEOUT)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(40f)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(bottom = if (tvSimple) 100.dp else 88.dp, start = 12.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        val skipShape = RoundedCornerShape(if (tvSimple) 10.dp else 4.dp)
                        fun doSkipIntro() {
                            val target = skipSeekTargetForPosition(
                                intro,
                                null,
                                playerState.position,
                                playerState.duration,
                            ) ?: intro.end.plus(0.5)
                            playerState.lastUserSeekAtMs =
                                Clock.System.now().toEpochMilliseconds()
                            playerState.seekTarget = target
                            playerState.position = target
                            skipIntroManualDismissed = true
                        }
                        Box(
                            modifier = Modifier
                                .clip(skipShape)
                                .border(
                                    if (tvSimple) 2.dp else 0.8.dp,
                                    Color.White.copy(alpha = 0.9f),
                                    skipShape,
                                )
                                .background(Color.Black.copy(alpha = 0.75f))
                                .then(
                                    if (tvSimple) {
                                        Modifier.tvFocusableClick(
                                            shape = skipShape,
                                            focusRequester = skipIntroFocus,
                                            scaleOnFocus = 1.06f,
                                            onClick = { doSkipIntro() },
                                        )
                                    } else {
                                        Modifier.clickable { doSkipIntro() }
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .fillMaxWidth(progress)
                                    .background(Color.White.copy(alpha = 0.15f))
                            )
                            Text(
                                "Skip Intro",
                                modifier = Modifier.padding(
                                    horizontal = if (tvSimple) 20.dp else 14.dp,
                                    vertical = if (tvSimple) 12.dp else 6.dp,
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (tvSimple) 15.sp else 12.sp,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Skip Outro Overlay
                val outro = skipOutro
                val showSkipOutro = outro != null && outro.start != null && outro.end != null &&
                    outro.isPositionInRange(playerState.position) &&
                    !skipOutroTimedOut && !skipOutroManualDismissed
                val skipOutroFocus = remember { FocusRequester() }
                LaunchedEffect(showSkipOutro, tvSimple) {
                    if (showSkipOutro && tvSimple && !showSkipIntro) {
                        delay(80)
                        runCatching { skipOutroFocus.requestFocus() }
                    }
                }
                if (showSkipOutro) {
                    val progress = (1.0f - (skipOutroElapsed.toFloat() / SKIP_TIMEOUT)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(40f)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(bottom = if (tvSimple) 100.dp else 88.dp, end = 12.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        val skipShape = RoundedCornerShape(if (tvSimple) 10.dp else 4.dp)
                        fun doSkipOutro() {
                            val target = skipSeekTargetForPosition(
                                null,
                                outro,
                                playerState.position,
                                playerState.duration,
                            ) ?: outro.end.plus(0.5)
                            playerState.lastUserSeekAtMs =
                                Clock.System.now().toEpochMilliseconds()
                            playerState.seekTarget = target
                            playerState.position = target
                            skipOutroManualDismissed = true
                        }
                        Box(
                            modifier = Modifier
                                .clip(skipShape)
                                .border(
                                    if (tvSimple) 2.dp else 0.8.dp,
                                    Color.White.copy(alpha = 0.9f),
                                    skipShape,
                                )
                                .background(Color.Black.copy(alpha = 0.75f))
                                .then(
                                    if (tvSimple) {
                                        Modifier.tvFocusableClick(
                                            shape = skipShape,
                                            focusRequester = skipOutroFocus,
                                            scaleOnFocus = 1.06f,
                                            onClick = { doSkipOutro() },
                                        )
                                    } else {
                                        Modifier.clickable { doSkipOutro() }
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .fillMaxWidth(progress)
                                    .background(Color.White.copy(alpha = 0.15f))
                            )
                            Text(
                                "Skip Outro",
                                modifier = Modifier.padding(
                                    horizontal = if (tvSimple) 20.dp else 14.dp,
                                    vertical = if (tvSimple) 12.dp else 6.dp,
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (tvSimple) 15.sp else 12.sp,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (!compactControls) {
                AnimatedWatchSettingsOverlay(visible = uiState.showSettingsOverlay) {
                    val isOffline = uiState.offlinePath != null
                    val servers = if (isOffline) emptyList() else uiState.visibleServers
                    Box(Modifier.fillMaxSize().zIndex(50f)) {
                        SettingsOverlay(
                            uiState = uiState,
                            servers = servers,
                            onDismiss = viewModel::dismissSettingsOverlay,
                            onQualitySelected = { quality ->
                                viewModel.saveCurrentPosition(playerState.position)
                                viewModel.setQuality(quality)
                            },
                            onSubtitleSelected = { url ->
                                val selectedSub = uiState.availableSubtitles.firstOrNull { it.url == url }
                                val lang = selectedSub?.title ?: selectedSub?.resolvedLang
                                viewModel.setSubtitle(url, lang)
                            },
                            onServerSelected = { serverId ->
                                if (isOffline) return@SettingsOverlay
                                viewModel.switchServer(serverId)
                            },
                            onSpeedSelected = { viewModel.setSpeed(it) },
                            onCycleAudio = { playerState.cycleAudio = true },
                            audioTracks = playerState.audioTracks,
                            selectedAudioTrack = playerState.selectedAudioTrack,
                            onAudioTrackSelected = { playerState.selectedAudioTrack = it },
                            currentLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub",
                            showAudioLangSelector = !isOffline && uiState.servers.any {
                                com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id)
                            },
                            onAudioLangSelected = { viewModel.switchAudioLang(it) },
                            subtitleTracks = playerState.subtitleTracks,
                            selectedSubtitleTrack = playerState.selectedSubtitleTrack,
                            onSubtitleTrackSelected = { id ->
                                playerState.selectedSubtitleTrack = id
                                viewModel.rememberSubtitleLanguage(playerState.subtitleTracks.firstOrNull { it.first == id }?.second)
                            },
                            onSubtitleSizeSelected = { viewModel.setSubtitleSize(it) },
                            onAddExternalSubtitle = onAddExternalSubtitle,
                            onWatchlistStatusSelected = { folder -> viewModel.updateWatchlistStatus(folder) },
                            onAutoPlayToggle = { viewModel.setAutoPlay(it) },
                            onAutoNextToggle = { viewModel.setAutoNext(it) },
                            onAutoSkipIntroToggle = { viewModel.setAutoSkipIntro(it) },
                            onAutoSkipOutroToggle = { viewModel.setAutoSkipOutro(it) },
                            onVideoScaleModeSelected = { viewModel.setVideoScaleMode(it) },
                            onPlayerEnhancementsChanged = viewModel::setSessionPlayerEnhancements,
                            onPlayerUtilitiesChanged = viewModel::setSessionPlayerUtilities,
                            onScreenshot = { playerState.screenshotRequestCount++ },
                            onSleepTimerChanged = viewModel::setSleepTimer,
                            onSleepAfterEpisodeChanged = viewModel::setSleepAfterEpisode,
                            onPlayExternal = launchExternalPlayer,
                onReportPlayback = viewModel::openPlaybackReport,
                            onDownloadSubtitle = { viewModel.downloadSubtitleTrack(it) },
                        )
                    }
                }
            }
        } else if (embedUrl == null && !uiState.isLoading && !uiState.isLoadingVideo) {
            Box(modifier = modifier.background(Color.Black)) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No streaming links available for server: ${uiState.currentServer}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.toggleSettingsOverlay() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Change Server", color = Color.Black, fontWeight = FontWeight.SemiBold)
                    }
                }

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            AnimatedWatchSettingsOverlay(visible = uiState.showSettingsOverlay) {
                val servers = uiState.visibleServers
                SettingsOverlay(
                    uiState = uiState,
                    currentLang = uiState.targetLang ?: if (uiState.defaultLang) "dub" else "sub",
                    showAudioLangSelector = uiState.offlinePath == null && uiState.servers.any { com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(it.id) },
                    onAudioLangSelected = viewModel::switchAudioLang,
                    servers = servers,
                    onDismiss = viewModel::dismissSettingsOverlay,
                    onQualitySelected = { viewModel.setQuality(it) },
                    onSubtitleSelected = { url ->
                        val selectedSub = uiState.availableSubtitles.firstOrNull { it.url == url }
                        val lang = selectedSub?.title ?: selectedSub?.resolvedLang
                        viewModel.setSubtitle(url, lang)
                    },
                    onServerSelected = { serverId -> viewModel.switchServer(serverId) },
                    onSpeedSelected = { viewModel.setSpeed(it) },
                    onCycleAudio = { },
                    audioTracks = emptyList(),
                    selectedAudioTrack = -1,
                    onAudioTrackSelected = { },
                    subtitleTracks = emptyList(),
                    selectedSubtitleTrack = -1,
                    onSubtitleTrackSelected = { },
                    onSubtitleSizeSelected = { viewModel.setSubtitleSize(it) },
                    onAddExternalSubtitle = onAddExternalSubtitle,
                    onWatchlistStatusSelected = { folder -> viewModel.updateWatchlistStatus(folder) },
                    onAutoPlayToggle = { viewModel.setAutoPlay(it) },
                    onAutoNextToggle = { viewModel.setAutoNext(it) },
                    onAutoSkipIntroToggle = { viewModel.setAutoSkipIntro(it) },
                    onAutoSkipOutroToggle = { viewModel.setAutoSkipOutro(it) },
                    onVideoScaleModeSelected = { viewModel.setVideoScaleMode(it) },
                    onPlayerEnhancementsChanged = viewModel::setSessionPlayerEnhancements,
                    onPlayerUtilitiesChanged = viewModel::setSessionPlayerUtilities,
                    onScreenshot = { },
                    onSleepTimerChanged = viewModel::setSleepTimer,
                    onSleepAfterEpisodeChanged = viewModel::setSleepAfterEpisode,
                    onPlayExternal = launchExternalPlayer,
                onReportPlayback = viewModel::openPlaybackReport,
                    onDownloadSubtitle = { viewModel.downloadSubtitleTrack(it) },
                )
            }
        }
    }
}

private fun isLocalPlaybackUrl(url: String): Boolean {
    val lower = url.substringBefore('#').lowercase()
    return lower.startsWith("content://") ||
        lower.startsWith("file:") ||
        (lower.startsWith("/") && !lower.startsWith("//") && !lower.startsWith("/proxy/"))
}

internal fun shouldUseLocalStreamProxy(
    url: String,
    apiServer: String = "",
    headers: Map<String, String>? = null,
): Boolean {
    // Downloaded episodes are file:// or content:// — never send those through the HTTP
    // proxy (java.net.URL cannot open content://, and mpv already reads the URI directly).
    if (isLocalPlaybackUrl(url) || apiServer.equals("offline", ignoreCase = true)) return false
    // Quality URLs backed by a filtered HLS master are virtual selectors consumed by this proxy.
    if (HlsPngTsStrip.hasHlsSelection(url)) return true
    val lower = url.substringBefore('#').lowercase()
    val path = lower.substringBefore('?')
    val host = lower.substringAfter("://", "").substringBefore('/')
    // flix/zen must go THROUGH the proxy, matching Android: every segment needs Referer+Origin,
    // and the proxy is also where the disguised `seg-*.png/.webp` names are mapped back to `.ts`
    // (the CDN edge XOR-masks image-typed responses; the `.ts` original is served clean).
    if (HlsPngTsStrip.isAnikageHlsHost(url) ||
        apiServer.equals("anikage", ignoreCase = true) ||
        apiServer.startsWith("anikage", ignoreCase = true)
    ) {
        return false
    }

    if (!headers.isNullOrEmpty()) {
        val referer = headers["Referer"] ?: headers["referer"] ?: headers["Origin"] ?: headers["origin"]
        if (!referer.isNullOrBlank()) return true
    }

    val serverKey = apiServer.lowercase().removeSuffix("-dub").removeSuffix(":dub")
    val isNativeAnililiServer = when (serverKey) {
        "bonk", "anibd", "senshi", "kaa", "kiwi", "pewe", "bee", "ally", "moo",
        "animekai", "allanime", "kickassanime" -> true
        else -> false
    }

    val isNativeCdnHost = host.contains("animeapps.top") ||
        host.contains("ninstream") ||
        host.contains("senshi.live") ||
        host.contains("4spromax") ||
        host.contains("anikai") ||
        host.contains("allanime") ||
        host.contains("krussdomi")

    val isAnitakuLike = apiServer.startsWith("anitaku", ignoreCase = true)
    return isNativeAnililiServer ||
            isNativeCdnHost ||
            HlsPngTsStrip.isDisguisedTsCdnHost(url) ||
            HlsPngTsStrip.isVibeplayerHlsHost(url) ||
            HlsPngTsStrip.isNekostreamHlsHost(url) ||
            HlsPngTsStrip.isMewstreamHlsHost(url) ||
            HlsPngTsStrip.isLookaroundSegmentHost(url) ||
            HlsPngTsStrip.isAnikotoFamilyServer(apiServer) ||
            ProgressiveStreamAccel.shouldAccelerate(url) ||
            isAnitakuLike ||
            path.endsWith(".jpg") ||
            path.endsWith(".jpeg") ||
            path.endsWith(".image") ||
            path.contains("~tplv-")
}

private fun formatTime(seconds: Double): String {
    val totalSeconds = seconds.toLong()
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    val hStr = h.toString().padStart(2, '0')
    val mStr = m.toString().padStart(2, '0')
    val sStr = s.toString().padStart(2, '0')
    return if (h > 0) "$hStr:$mStr:$sStr" else "$mStr:$sStr"
}

private fun String.prettyInfoLabel(): String =
    replace('_', ' ')
        .lowercase()
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { token ->
            token.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
            }
        }

private fun stripWatchInfoHtml(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
        .replace("<br>", "\n", ignoreCase = true)
        .replace("<br/>", "\n", ignoreCase = true)
        .replace("<br />", "\n", ignoreCase = true)
        .replace(Regex("<[^>]*>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("[ \\t]+"), " ")
}

@Composable
fun ServerFailoverToastBanner(
    status: ServerFailoverStatus,
    modifier: Modifier = Modifier,
) {
    val isConnected = !status.isAutoSwitching && status.message.startsWith("Connected", ignoreCase = true)
    val kind = when {
        isConnected -> com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Connected
        status.isAutoSwitching &&
            status.failedServer.isNotBlank() &&
            status.nextServer.isNotBlank() ->
            com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Switching
        status.isAutoSwitching -> com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Connecting
        status.message.contains("fail", ignoreCase = true) ||
            status.message.contains("all servers", ignoreCase = true) ->
            com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Error
        else -> com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Connecting
    }
    com.r3ap3redit.anisurgex.ui.PlaybackStatusPill(
        kind = kind,
        fromLabel = status.failedServer.takeIf { it.isNotBlank() && status.nextServer.isNotBlank() },
        toLabel = status.nextServer.takeIf { it.isNotBlank() }
            ?: status.failedServer.takeIf { it.isNotBlank() },
        message = status.message.takeIf {
            status.failedServer.isBlank() || status.nextServer.isBlank()
        },
        modifier = modifier,
    )
}

/** Strip lab-speak ("Testing server…", raw URLs) into short human copy for the pill. */
private fun humanizeStreamLoadMessage(raw: String): String {
    val t = raw.trim()
        .replace(Regex("""(?i)testing server\s+"""), "")
        .replace(Regex("""(?i)testing\s+"""), "")
        .replace(Regex("""(?i)opening\s+"""), "")
        .replace(Regex("""(?i)fetching streaming url\.{0,3}"""), "Getting stream")
        .replace(Regex("""(?i)fetching episode data\.{0,3}"""), "Loading episode")
        .replace(Regex("""(?i)switching quality\.{0,3}"""), "Switching quality")
        .replace(Regex("""(?i)loading extension stream\.{0,3}"""), "Loading extension")
        .removeSuffix("...")
        .removeSuffix("…")
        .trim()
    if (t.isBlank()) return "Connecting"
    // "Anitaku failed — trying Suzu" style → keep short
    if (t.contains("failed", ignoreCase = true) && t.contains("trying", ignoreCase = true)) {
        return "Switching mirror"
    }
    return t.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
