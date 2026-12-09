package com.r3ap3redit.anisurgex.screens.w2g

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.data.models.W2gPlayerState
import com.r3ap3redit.anisurgex.data.models.W2gRoomMember
import com.r3ap3redit.anisurgex.platform.DraggableWindowArea
import com.r3ap3redit.anisurgex.platform.LockScreenOrientation
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.SyncFullscreen
import com.r3ap3redit.anisurgex.platform.copyToClipboard
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.player.PlayerControls
import com.r3ap3redit.anisurgex.player.StreamProxy
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import com.r3ap3redit.anisurgex.player.rememberVideoPlayerState
import com.r3ap3redit.anisurgex.screens.watch.MizukiPlayerTokens
import com.r3ap3redit.anisurgex.screens.watch.MizukiSegmentedSelector
import com.r3ap3redit.anisurgex.screens.watch.MizukiSheetHeader
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.screens.watch.shouldUseLocalStreamProxy
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.ProfileAvatar
import com.r3ap3redit.anisurgex.ui.StickerInline
import com.r3ap3redit.anisurgex.ui.StickerPickerDialog
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import com.r3ap3redit.anisurgex.utils.currentTimeMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * Surge2Gether — synchronized player.
 *
 * Theater-first: the stage is the hero, everything else is one 34dp chip rail
 * directly beneath it so the host never scrolls to change an episode. Secondary
 * room management (members, invite, leave) lives in a single sheet. Chat floats
 * over the stage instead of resizing it, so toggling it never relayouts the
 * video surface.
 */

private val QuickReactions = listOf("🔥", "❤️", "😂", "🎉", "😱", "🍿")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun W2gPlayerScreen(
    inviteCode: String,
    viewModel: W2gViewModel,
    userId: String?,
    onBack: () -> Unit,
    onExit: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    var chatInput by remember { mutableStateOf("") }
    val chatListState = rememberLazyListState()
    var isFullscreen by remember { mutableStateOf(false) }
    var showHostLeaveDialog by remember { mutableStateOf(false) }
    var isLeavingRoom by remember { mutableStateOf(false) }
    var sideStickerPickerOpen by remember { mutableStateOf(false) }
    var codeCopied by remember { mutableStateOf(false) }
    var showRoomSheet by remember { mutableStateOf(false) }
    var isRejoining by remember { mutableStateOf(false) }
    var selectedMemberForProfile by remember { mutableStateOf<W2gRoomMember?>(null) }

    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(2000)
            codeCopied = false
        }
    }

    val activeReactions = remember { mutableStateListOf<FloatingReactionItem>() }
    var nextReactionId by remember { mutableStateOf(0L) }

    fun spawnReaction(emoji: String) {
        val id = nextReactionId++
        val xFraction = 0.20f + (kotlin.random.Random.nextFloat() * 0.60f)
        activeReactions.add(FloatingReactionItem(id, emoji, xFraction))
    }

    val lastMsg = state.chatMessages.lastOrNull()
    LaunchedEffect(lastMsg?.id) {
        val content = lastMsg?.body?.trim()
        if (content != null && content in listOf("🔥", "❤️", "😂", "🎉", "😱", "🍿", "✨", "👏", "👀")) {
            spawnReaction(content)
        }
    }

    val hasOtherMembers = state.members.any { it.userId != state.roomDetail?.hostUserId }

    fun leaveCurrentRoom(closeRoom: Boolean) {
        if (isLeavingRoom) return
        scope.launch {
            isLeavingRoom = true
            val left = viewModel.leaveRoom(inviteCode, closeRoom = closeRoom)
            isLeavingRoom = false
            if (left) {
                showHostLeaveDialog = false
                onBack()
            }
        }
    }

    fun requestLeaveRoom() {
        when {
            isFullscreen -> isFullscreen = false
            state.isHost -> showHostLeaveDialog = true
            else -> leaveCurrentRoom(closeRoom = false)
        }
    }

    LaunchedEffect(inviteCode, userId) {
        viewModel.enterRoom(inviteCode, userId)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.disconnect() }
    }

    LockScreenOrientation(isAndroidPlatform && isFullscreen)
    SyncFullscreen(isFullscreen)
    PlatformBackHandler {
        when {
            selectedMemberForProfile != null -> selectedMemberForProfile = null
            showRoomSheet -> showRoomSheet = false
            showHostLeaveDialog -> showHostLeaveDialog = false
            state.hostPicker.isOpen -> viewModel.dismissHostPicker()
            state.chatSheetOpen -> viewModel.setChatSheetOpen(false)
            isFullscreen -> isFullscreen = false
            else -> requestLeaveRoom()
        }
    }

    val isDesktop = isDesktopPlatform
    val showChatOverlay = isDesktop && state.chatSheetOpen
    val detail = state.roomDetail

    Scaffold(
        topBar = {
            if (!isFullscreen) {
                DraggableWindowArea(modifier = Modifier.fillMaxWidth()) {
                    W2gRoomBar(
                        title = detail?.roomName?.takeIf { it.isNotBlank() } ?: "Surge2Gether",
                        // Say something real instead of the filler "Watch together".
                        subtitle = detail?.animeTitle?.takeIf { it.isNotBlank() }?.let { anime ->
                            val ep = detail.episodeNumber?.let { " · Ep $it" }.orEmpty()
                            "$anime$ep"
                        } ?: buildString {
                            append(if (state.isConnected) "Connected" else "Connecting…")
                            append(" · ")
                            append(
                                when (state.members.size) {
                                    0, 1 -> "just you"
                                    else -> "${state.members.size} watching"
                                },
                            )
                        },
                        isConnected = state.isConnected,
                        chatOpen = state.chatSheetOpen,
                        onBack = { requestLeaveRoom() },
                        onToggleChat = { viewModel.setChatSheetOpen(!state.chatSheetOpen) },
                        onOpenRoom = { showRoomSheet = true },
                    )
                }
            }
        },
        containerColor = Color.Transparent,
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(W2Cinema)
                .padding(if (isFullscreen) PaddingValues(0.dp) else padding),
        ) {
            Column(Modifier.fillMaxSize()) {
                // The stage claims every pixel the rail doesn't use, so there is never
                // dead space below it. The video letterboxes inside, as players do.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val animeId = detail?.animeId
                    val playback = state.playbackSource

                    if (playback != null) {
                        val room = detail
                        val playbackIdentity = listOf(
                            room?.animeId.orEmpty(),
                            room?.anilistId?.toString().orEmpty(),
                            room?.episodeNumber?.toString().orEmpty(),
                            room?.server.orEmpty(),
                            room?.language.orEmpty(),
                            playback.url,
                        ).joinToString("|")
                        key(playbackIdentity) {
                            val currentUrl = playback.url
                            val currentServer = room?.server.orEmpty()
                            var lastRemoteSeekAtMs by remember { mutableStateOf(0L) }
                            val startPosition = remember {
                                if (state.isHost) 0.0 else estimateW2gHostPosition(state.playerState, 0.0)
                            }
                            val useProxy = shouldUseLocalStreamProxy(currentUrl, currentServer, playback.headers) ||
                                ((currentUrl.startsWith("https://", true) || currentUrl.startsWith("http://", true)) &&
                                    currentUrl.substringBefore('#').substringBefore('?').endsWith(".m3u8", true))
                            val playbackUrl = remember(currentUrl, useProxy, playback.headers) {
                                if (useProxy) {
                                    StreamProxy.proxyUrl(currentUrl, playback.headers)
                                } else {
                                    currentUrl
                                }
                            }
                            val videoState = rememberVideoPlayerState(
                                url = playbackUrl,
                                mediaKey = "${room?.animeId}:${room?.episodeNumber}:${currentUrl}",
                                hwdec = if (isDesktop || HlsPngTsStrip.isAnikotoFamilyServer(currentServer) || HlsPngTsStrip.isNativeProviderServer(currentServer)) "no" else "auto",
                                showControls = false,
                                autoPlay = state.isHost || state.playerState.timestamp <= 0 || state.playerState.playing,
                                startPosition = startPosition,
                                headers = playback.headers,
                            )
                            DisposableEffect(playbackUrl) {
                                onDispose {
                                    if (useProxy) {
                                        StreamProxy.release(currentUrl)
                                    }
                                }
                            }
                            val playerFocusRequester = remember { FocusRequester() }
                            LaunchedEffect(playbackIdentity) {
                                playerFocusRequester.requestFocus()
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(playerFocusRequester)
                                    .focusable()
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown) {
                                            when (event.key) {
                                                Key.DirectionCenter, Key.Spacebar, Key.K -> {
                                                    if (state.isHost) videoState.pauseRequested = !videoState.isPaused
                                                    true
                                                }
                                                Key.DirectionLeft, Key.J -> {
                                                    if (state.isHost) videoState.seekTarget = (videoState.position - 10).coerceAtLeast(0.0)
                                                    true
                                                }
                                                Key.DirectionRight, Key.L -> {
                                                    if (state.isHost) videoState.seekTarget = (videoState.position + 10).coerceAtMost(videoState.duration)
                                                    true
                                                }
                                                Key.F -> { isFullscreen = !isFullscreen; true }
                                                Key.M -> { videoState.isMuted = !videoState.isMuted; true }
                                                Key.Escape -> {
                                                    if (isFullscreen) { isFullscreen = false; true }
                                                    else false
                                                }
                                                else -> false
                                            }
                                        } else false
                                    },
                            ) {
                                VideoPlayerSurface(state = videoState, modifier = Modifier.fillMaxSize())
                                videoState.error?.let { err ->
                                    Text(
                                        err,
                                        color = W2Host,
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }

                                videoState.hasPrevEpisode = (detail?.episodeNumber ?: 1) > 1
                                videoState.hasNextEpisode = true

                                PlayerControls(
                                    playerState = videoState,
                                    streamingData = playback.streamingData,
                                    title = if (isFullscreen) (detail?.animeTitle ?: "") else "",
                                    metaLine = if (isFullscreen) "Episode ${detail?.episodeNumber ?: 1}" else "",
                                    isFullscreen = isFullscreen,
                                    allowPlaybackControl = state.isHost,
                                    showFullscreenButton = true,
                                    showLibraryActions = false,
                                    compactControls = !isFullscreen && !isDesktop,
                                    keepChromeVisible = state.chatSheetOpen,
                                    onFullscreenToggle = { isFullscreen = !isFullscreen },
                                    onBack = { requestLeaveRoom() },
                                    onNextEpisode = { if (state.isHost) viewModel.stepEpisode(1) },
                                    onPrevEpisode = { if (state.isHost) viewModel.stepEpisode(-1) },
                                    onChatClick = { viewModel.setChatSheetOpen(!state.chatSheetOpen) },
                                    chatActive = state.chatSheetOpen,
                                    streamServerLabel = detail?.server,
                                    onExit = onExit,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                if (!state.isHost && videoState.error == null && !videoState.isBuffering &&
                                    videoState.hasLoadedMedia && state.isConnected && state.playerState.timestamp > 0
                                ) {
                                    W2gStatusPill(
                                        text = "Synchronized with Host",
                                        color = W2Host,
                                        showDot = false,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .then(if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
                                            .padding(top = if (isFullscreen) 60.dp else 12.dp),
                                    )
                                }
                            }

                            val currentPlayback = playback
                            LaunchedEffect(currentPlayback.subtitles, playbackIdentity) {
                                if (currentPlayback.subtitles.isNotEmpty()) {
                                    val subs = currentPlayback.subtitles
                                    val hasDefault = subs.any { it.is_default == true }
                                    videoState.allSubUrls = subs.mapNotNull { sub ->
                                        sub.url?.let { url ->
                                            Triple(
                                                url,
                                                sub.title ?: sub.resolvedLang ?: "Subtitle",
                                                sub.is_default == true || (!hasDefault && subs.first().url == url),
                                            )
                                        }
                                    }
                                } else {
                                    videoState.allSubUrls = null
                                }
                            }

                            if (state.isHost) {
                                LaunchedEffect(videoState.pauseRequested) {
                                    if (videoState.pauseRequested) viewModel.pause(videoState.position)
                                    else viewModel.play(videoState.position)
                                }
                                LaunchedEffect(videoState.seekTarget) {
                                    val target = videoState.seekTarget
                                    if (target != null) {
                                        viewModel.seek(target, playing = !videoState.isPaused && !videoState.pauseRequested)
                                    }
                                }
                                LaunchedEffect(playbackIdentity) {
                                    while (true) {
                                        delay(3_000)
                                        val isPlaying = !videoState.isPaused && !videoState.pauseRequested
                                        val syncPosition = if (isPlaying) {
                                            val led = videoState.position + 2.0
                                            if (videoState.duration > 0) led.coerceAtMost(videoState.duration) else led
                                        } else videoState.position
                                        viewModel.syncPosition(syncPosition, playing = isPlaying)
                                    }
                                }
                            }

                            if (!state.isHost) {
                                LaunchedEffect(state.playerState, videoState.hasLoadedMedia, videoState.isBuffering) {
                                    val host = state.playerState
                                    if (host.timestamp <= 0) return@LaunchedEffect
                                    videoState.pauseRequested = !host.playing
                                    if (!videoState.hasLoadedMedia || (host.playing && videoState.isBuffering)) return@LaunchedEffect

                                    val target = estimateW2gHostPosition(host, videoState.duration)
                                    val threshold = if (host.playing) 3.0 else 0.75
                                    val now = currentTimeMillis()
                                    if (abs(videoState.position - target) > threshold &&
                                        (!host.playing || now - lastRemoteSeekAtMs >= 3_000)
                                    ) {
                                        videoState.seekTarget = target
                                        lastRemoteSeekAtMs = now
                                    }
                                }
                            }
                        }
                    } else {
                        W2gStageIdle(
                            isHost = state.isHost,
                            isLoading = state.isLoadingPlayback,
                            loadingMessage = state.loadingMessage,
                            error = state.error,
                            hasAnime = !animeId.isNullOrBlank(),
                            animeTitle = detail?.animeTitle ?: animeId,
                            episodeNumber = detail?.episodeNumber ?: 1,
                            serverLabel = detail?.server,
                            language = detail?.language,
                            isConnected = state.isConnected,
                            onPickAnime = { viewModel.openHostPicker() },
                        )
                    }

                    FloatingReactionOverlay(
                        reactions = activeReactions,
                        onReactionFinished = { id -> activeReactions.removeAll { it.id == id } },
                    )
                }

                // ── One control rail, always reachable ───────────────────────────
                if (!isFullscreen) {
                    // The socket can't self-heal (server drops membership on close),
                    // so offer a real rejoin instead of a fake "reconnecting" spinner.
                    if (!state.isConnected && detail != null) {
                        W2gDisconnectedBanner(
                            isRejoining = isRejoining,
                            onRejoin = {
                                if (!isRejoining) {
                                    isRejoining = true
                                    scope.launch {
                                        viewModel.rejoinRoom(inviteCode)
                                        isRejoining = false
                                    }
                                }
                            },
                            modifier = Modifier.padding(
                                start = if (isDesktop) 24.dp else 12.dp,
                                end = if (isDesktop) 24.dp else 12.dp,
                                top = 10.dp,
                            ),
                        )
                    }

                    W2gControlRail(
                        state = state,
                        inviteCode = inviteCode,
                        codeCopied = codeCopied,
                        onCopyInvite = {
                            copyToClipboard(inviteCode)
                            codeCopied = true
                        },
                        onPickAnime = { viewModel.openHostPicker() },
                        onStepEpisode = { delta -> viewModel.stepEpisode(delta) },
                        onLanguageChange = { viewModel.changeLanguage(it) },
                        onServerChange = { viewModel.changeServer(it) },
                        onOpenRoom = { showRoomSheet = true },
                    )
                }
            }

            // ── Chat floats over the stage: toggling never resizes the video ─────
            if (!isFullscreen) {
                AnimatedVisibility(
                    visible = showChatOverlay,
                    enter = fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 3 },
                    exit = fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { it / 3 },
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    val chatWidth = when {
                        maxWidth < 620.dp -> maxWidth * 0.76f
                        maxWidth < 900.dp -> 330.dp
                        else -> 370.dp
                    }
                    Box(
                        modifier = Modifier
                            .width(chatWidth)
                            .fillMaxHeight()
                            .padding(top = 10.dp, bottom = 10.dp, end = 10.dp)
                            .w2gGlassPanel(RoundedCornerShape(20.dp)),
                    ) {
                        W2gChatPanel(
                            chatMessages = state.chatMessages,
                            chatListState = chatListState,
                            hostUserId = detail?.hostUserId,
                            currentUserId = userId,
                            chatInput = chatInput,
                            onChatInputChange = { chatInput = it },
                            onSend = {
                                if (chatInput.isNotBlank()) {
                                    viewModel.sendMessage(chatInput.trim())
                                    chatInput = ""
                                }
                            },
                            onQuickReaction = { emoji ->
                                viewModel.sendMessage(emoji)
                                spawnReaction(emoji)
                            },
                            onOpenStickers = {
                                sideStickerPickerOpen = true
                                viewModel.loadStickers()
                            },
                            onClose = { viewModel.setChatSheetOpen(false) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    if (showRoomSheet) {
        W2gRoomSheet(
            state = state,
            inviteCode = inviteCode,
            codeCopied = codeCopied,
            isLeaving = isLeavingRoom,
            onCopyInvite = {
                copyToClipboard(inviteCode)
                codeCopied = true
            },
            onMemberClick = { member ->
                showRoomSheet = false
                selectedMemberForProfile = member
            },
            onLeave = {
                showRoomSheet = false
                requestLeaveRoom()
            },
            onDismiss = { showRoomSheet = false },
        )
    }

    selectedMemberForProfile?.let { member ->
        W2gMemberSheet(
            member = member,
            isHost = state.isHost,
            isMemberHost = member.userId == detail?.hostUserId,
            onDismiss = { selectedMemberForProfile = null },
        )
    }

    if (showHostLeaveDialog) {
        W2gHostLeaveDialog(
            hasOtherMembers = hasOtherMembers,
            isLeaving = isLeavingRoom,
            onDismiss = { if (!isLeavingRoom) showHostLeaveDialog = false },
            onTransferHost = { leaveCurrentRoom(closeRoom = false) },
            onCloseRoom = { leaveCurrentRoom(closeRoom = true) },
        )
    }

    if (state.hostPicker.isOpen) {
        W2gHostPickerSheet(
            picker = state.hostPicker,
            onDismiss = viewModel::dismissHostPicker,
            onQueryChange = viewModel::updateHostPickerQuery,
            onAnimeSelected = viewModel::selectHostAnime,
            onChangeAnime = viewModel::clearHostAnimeSelection,
            onEpisodeChange = viewModel::setHostEpisode,
            onLanguageSelected = viewModel::setHostLanguage,
            onServerSelected = viewModel::setHostServer,
            onStart = viewModel::applyHostPickerSelection,
        )
    }

    if (state.chatSheetOpen && !isDesktop) {
        W2gChatSheet(
            chatMessages = state.chatMessages,
            chatListState = chatListState,
            hostUserId = detail?.hostUserId,
            currentUserId = userId,
            stickers = state.stickers,
            isLoadingStickers = state.isLoadingStickers,
            stickerError = state.stickerError,
            stickerCoins = state.stickerCoins,
            isPremium = state.isPremium,
            purchasingStickerId = state.purchasingStickerId,
            onDismiss = { viewModel.setChatSheetOpen(false) },
            onLoadStickers = { viewModel.loadStickers() },
            onRefreshStickers = { viewModel.loadStickers(force = true) },
            onPurchaseSticker = viewModel::purchaseSticker,
            onSticker = { sticker, body -> viewModel.sendSticker(sticker, body) },
            onSend = { body -> if (body.isNotBlank()) viewModel.sendMessage(body.trim()) },
            onQuickReaction = { emoji ->
                viewModel.sendMessage(emoji)
                spawnReaction(emoji)
            },
        )
    }

    if (sideStickerPickerOpen) {
        StickerPickerDialog(
            stickers = state.stickers,
            isLoading = state.isLoadingStickers,
            error = state.stickerError,
            coins = state.stickerCoins,
            isPremium = state.isPremium,
            purchasingStickerId = state.purchasingStickerId,
            onRefresh = { viewModel.loadStickers(force = true) },
            onDismiss = { sideStickerPickerOpen = false },
            onPurchase = viewModel::purchaseSticker,
            onSelect = { sticker ->
                sideStickerPickerOpen = false
                viewModel.sendSticker(sticker, chatInput)
                chatInput = ""
            },
        )
    }
}

// ── Room bar ──────────────────────────────────────────────────────────────────────
@Composable
private fun W2gRoomBar(
    title: String,
    subtitle: String,
    isConnected: Boolean,
    chatOpen: Boolean,
    onBack: () -> Unit,
    onToggleChat: () -> Unit,
    onOpenRoom: () -> Unit,
) {
    val wide = isDesktopPlatform
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(W2Cinema)
            .statusBarsPadding()
            // No window-control inset needed: the player route hides the global title
            // bar and draws its own flat −□× inside the video overlay, not in this row.
            .padding(
                start = if (wide) 20.dp else 10.dp,
                end = if (wide) 20.dp else 12.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                W2gIcons.Back,
                "Leave room",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    color = W2Text,
                    fontSize = if (wide) 17.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) W2Live else W2Host),
                )
            }
            Text(
                subtitle,
                color = W2Muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            W2gGlassIconButton(
                icon = W2gIcons.Chat,
                contentDescription = "Chat",
                onClick = onToggleChat,
                size = 36.dp,
                iconSize = 17.dp,
                active = chatOpen,
            )
            W2gGlassIconButton(
                icon = W2gIcons.More,
                contentDescription = "Room details",
                onClick = onOpenRoom,
                size = 36.dp,
                iconSize = 18.dp,
            )
        }
    }
}

// ── Control rail ──────────────────────────────────────────────────────────────────
/**
 * Everything the host touches mid-party lives here, one tap from the stage:
 * episode stepper, audio, server, change show. Guests get sync state + invite.
 */
@Composable
private fun W2gControlRail(
    state: W2gUiState,
    inviteCode: String,
    codeCopied: Boolean,
    onCopyInvite: () -> Unit,
    onPickAnime: () -> Unit,
    onStepEpisode: (Int) -> Unit,
    onLanguageChange: (String) -> Unit,
    onServerChange: (String) -> Unit,
    onOpenRoom: () -> Unit,
) {
    val detail = state.roomDetail
    val isHost = state.isHost
    val hasAnime = !detail?.animeId.isNullOrBlank()
    val episodeNumber = detail?.episodeNumber ?: 1
    val language = detail?.language ?: "sub"

    val currentServerId = (detail?.server ?: "").let {
        if (it.endsWith("-dub", ignoreCase = true)) it.dropLast(4) else it
    }
    val baseServers = remember(state.availableServers) {
        state.availableServers
            .filter { !it.id.endsWith("-dub", ignoreCase = true) }
            .map { srv ->
                val cleaned = srv.label.removeSuffix(" (Sub)").removeSuffix(" (Dub)").trim()
                srv.copy(
                    label = cleaned.ifBlank { srv.label },
                    id = if (srv.id.endsWith("-dub", true)) srv.id.dropLast(4) else srv.id,
                )
            }
            .distinctBy { it.id.lowercase() }
    }
    val currentServerLabel = baseServers.firstOrNull { it.id.equals(currentServerId, true) }
        ?.label ?: currentServerId.ifBlank { "Auto" }

    var serverMenuOpen by remember { mutableStateOf(false) }
    var langMenuOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .background(W2Cinema)
            .navigationBarsPadding(),
    ) {
        // Hairline so the rail reads as a bar rather than chips floating on black.
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(
                    start = if (isDesktopPlatform) 24.dp else 12.dp,
                    end = if (isDesktopPlatform) 24.dp else 12.dp,
                    top = 12.dp,
                    bottom = 14.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        if (isHost) {
            // The idle stage already says "You're hosting" — don't repeat it there.
            if (hasAnime) {
                W2gStatusPill("Host", W2Host, showDot = false)
            }

            if (hasAnime) {
                // Episode stepper — the single most used control, so it stays first.
                W2gStepper(
                    value = "Ep $episodeNumber",
                    onDecrement = { onStepEpisode(-1) },
                    onIncrement = { onStepEpisode(1) },
                    canDecrement = episodeNumber > 1,
                )

                Box {
                    W2gChip(
                        label = "Audio",
                        value = language.uppercase(),
                        showChevron = true,
                        onClick = { langMenuOpen = true },
                    )
                    DropdownMenu(
                        expanded = langMenuOpen,
                        onDismissRequest = { langMenuOpen = false },
                        modifier = Modifier.background(AppColors.surface),
                    ) {
                        listOf("sub", "dub").forEach { lang ->
                            val selected = lang.equals(language, true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        lang.uppercase(),
                                        color = if (selected) W2Accent else W2Text,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                trailingIcon = if (selected) {
                                    { Icon(W2gIcons.Check, null, tint = W2Accent, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    langMenuOpen = false
                                    if (!selected) onLanguageChange(lang)
                                },
                            )
                        }
                    }
                }

                if (baseServers.isNotEmpty()) {
                    Box {
                        W2gChip(
                            label = "Server",
                            value = currentServerLabel,
                            showChevron = true,
                            onClick = { serverMenuOpen = true },
                        )
                        DropdownMenu(
                            expanded = serverMenuOpen,
                            onDismissRequest = { serverMenuOpen = false },
                            modifier = Modifier.background(AppColors.surface),
                        ) {
                            baseServers.forEach { srv ->
                                val selected = srv.id.equals(currentServerId, true)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            srv.label,
                                            color = if (selected) W2Accent else W2Text,
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    trailingIcon = if (selected) {
                                        { Icon(W2gIcons.Check, null, tint = W2Accent, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        serverMenuOpen = false
                                        if (!selected) onServerChange(srv.id)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Only offered here once something is playing; while idle the stage owns
            // the call to action so there aren't two competing "choose a show" buttons.
            if (hasAnime) {
                W2gChip(
                    label = "Change",
                    icon = W2gIcons.Search,
                    onClick = onPickAnime,
                )
            }
        } else {
            W2gStatusPill(
                text = detail?.hostUsername?.takeIf { it.isNotBlank() }?.let { "Synced with $it" } ?: "Synced",
                color = W2Live,
            )
            if (hasAnime) {
                W2gChip(label = "Ep", value = "$episodeNumber")
                W2gChip(label = "Audio", value = language.uppercase())
            }
        }

        // Invite is on the rail because sharing the code is the core social action.
        W2gChip(
            label = if (codeCopied) "Copied" else "Code",
            value = if (codeCopied) null else inviteCode.uppercase(),
            icon = if (codeCopied) W2gIcons.Check else W2gIcons.Copy,
            active = codeCopied,
            tint = if (codeCopied) W2Live else W2Accent,
            onClick = onCopyInvite,
        )

        // An avatar stack of one is just a blob, so solo hosts get a plain invite
        // affordance instead. Both routes open the room sheet.
        if (state.members.size >= 2) {
            val hostIndex = state.members.indexOfFirst { it.userId == detail?.hostUserId }
            Row(
                modifier = Modifier
                    .clip(W2FieldShape)
                    .background(W2Glass)
                    .border(1.dp, W2GlassBorder, W2FieldShape)
                    .clickable(onClick = onOpenRoom)
                    .padding(start = 9.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                W2gAvatarStack(
                    avatars = state.members.map { it.avatarUrl to it.username },
                    hostIndex = hostIndex,
                    size = 26.dp,
                    max = 3,
                )
                Text(
                    "${state.members.size} watching",
                    color = W2Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        } else {
            W2gChip(
                label = "Invite friends",
                icon = W2gIcons.PersonAdd,
                onClick = onOpenRoom,
            )
        }
        }
    }
}

// ── Idle / lobby stage ────────────────────────────────────────────────────────────
@Composable
private fun W2gStageIdle(
    isHost: Boolean,
    isLoading: Boolean,
    loadingMessage: String?,
    error: String?,
    hasAnime: Boolean,
    animeTitle: String?,
    episodeNumber: Int,
    serverLabel: String?,
    language: String?,
    isConnected: Boolean,
    onPickAnime: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(color = W2Accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(loadingMessage ?: "Loading stream…", color = W2Muted, fontSize = 13.sp)
                }

                error != null && hasAnime -> {
                    Icon(W2gIcons.Tv, null, tint = W2Error, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Playback failed",
                        color = W2Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        error,
                        color = W2Muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 340.dp),
                    )
                    if (isHost) {
                        Spacer(Modifier.height(18.dp))
                        W2gPrimaryButton(
                            label = "Pick Another Show",
                            onClick = onPickAnime,
                            icon = W2gIcons.Search,
                            modifier = Modifier.widthIn(max = 240.dp),
                            height = 44.dp,
                        )
                    }
                }

                hasAnime -> {
                    CircularProgressIndicator(color = W2Accent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        animeTitle ?: "Loading",
                        color = W2Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 340.dp),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        listOfNotNull("Episode $episodeNumber", serverLabel, language?.uppercase())
                            .joinToString(" · "),
                        color = W2Muted,
                        fontSize = 12.sp,
                    )
                }

                isHost -> {
                    // Solid accent reads at a glance; the old 14%-alpha fill was nearly
                    // invisible against the black stage.
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(W2Accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            W2gIcons.Play,
                            null,
                            tint = W2OnAccent,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "You're hosting",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pick a show — everyone in the room watches it with you, in sync.",
                        color = W2Muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp),
                    )
                    Spacer(Modifier.height(20.dp))
                    W2gPrimaryButton(
                        label = "Choose a Show",
                        onClick = onPickAnime,
                        icon = W2gIcons.Search,
                        modifier = Modifier.widthIn(max = 240.dp),
                        height = 46.dp,
                    )
                }

                else -> {
                    Icon(W2gIcons.Tv, null, tint = W2Dim, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Waiting for the host",
                        color = W2Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Playback starts as soon as they pick a show.",
                        color = W2Muted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (!isConnected) {
                Spacer(Modifier.height(16.dp))
                W2gStatusPill(
                    text = loadingMessage ?: "Connecting…",
                    color = W2Host,
                    pulse = true,
                )
            }
        }
    }
}

// ── Room sheet: members, invite, leave ────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun W2gRoomSheet(
    state: W2gUiState,
    inviteCode: String,
    codeCopied: Boolean,
    isLeaving: Boolean,
    onCopyInvite: () -> Unit,
    onMemberClick: (W2gRoomMember) -> Unit,
    onLeave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val detail = state.roomDetail
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MizukiPlayerTokens.Glass,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MizukiPlayerTokens.TextTertiary) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MizukiSheetHeader(
                title = detail?.roomName?.takeIf { it.isNotBlank() } ?: "Watch Room",
                subtitle = "${state.members.size} watching · ${if (state.isConnected) "synced" else "connecting"}",
                icon = W2gIcons.Group,
                onClose = onDismiss,
            )

            // Invite
            W2gCard {
                W2gSectionHeader(W2gIcons.PersonAdd, "Invite")
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(W2FieldShape)
                        .background(W2Glass)
                        .border(1.dp, W2GlassBorder, W2FieldShape)
                        .clickable(onClick = onCopyInvite)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        inviteCode.uppercase(),
                        color = W2Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 3.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (codeCopied) W2gIcons.Check else W2gIcons.Copy,
                        contentDescription = "Copy invite code",
                        tint = if (codeCopied) W2Live else W2Accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (codeCopied) "Copied to your clipboard." else "Tap to copy, then share it with friends.",
                    color = if (codeCopied) W2Live else W2Muted,
                    fontSize = 12.sp,
                )
            }

            // Members
            W2gCard {
                W2gSectionHeader(
                    W2gIcons.Group,
                    "In the room",
                    trailing = { W2gMetaPill("${state.members.size}") },
                )
                Spacer(Modifier.height(10.dp))
                if (state.members.isEmpty()) {
                    Text("Just you for now.", color = W2Dim, fontSize = 12.sp)
                } else {
                    state.members.forEachIndexed { index, member ->
                        if (index > 0) W2gRowDivider()
                        val memberIsHost = member.userId == detail?.hostUserId
                        W2gRow(
                            title = member.username?.takeIf { it.isNotBlank() } ?: "User",
                            subtitle = if (memberIsHost) "Controls playback" else "Watching along",
                            titleColor = if (memberIsHost) W2Host else W2Text,
                            leading = {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .let {
                                            if (memberIsHost) it.border(1.5.dp, W2Host, CircleShape) else it
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ProfileAvatar(
                                        url = member.avatarUrl,
                                        avatarSize = 34.dp,
                                        contentDescription = member.username,
                                        playVideo = false,
                                        animateFrames = false,
                                    )
                                }
                            },
                            trailing = if (memberIsHost) {
                                { W2gStatusPill("Host", W2Host, showDot = false) }
                            } else null,
                            showChevron = true,
                            onClick = { onMemberClick(member) },
                        )
                    }
                }
            }

            W2gDangerButton(
                label = if (isLeaving) "Leaving…" else "Leave Watch Party",
                onClick = onLeave,
                enabled = !isLeaving,
                loading = isLeaving,
            )
        }
    }
}

// ── Leave dialog ──────────────────────────────────────────────────────────────────
@Composable
private fun W2gHostLeaveDialog(
    hasOtherMembers: Boolean,
    isLeaving: Boolean,
    onDismiss: () -> Unit,
    onTransferHost: () -> Unit,
    onCloseRoom: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                W2gIconBadge(W2gIcons.Close, W2Error)
                Text(
                    "Leave as host?",
                    color = W2Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                )
            }
        },
        text = {
            Text(
                if (hasOtherMembers)
                    "You can hand the room over to someone else, or close it for everyone."
                else
                    "Nobody else is here, so leaving will close the room.",
                color = W2Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth()) {
                if (hasOtherMembers) {
                    W2gSecondaryButton(
                        label = "Pass Host & Leave",
                        onClick = onTransferHost,
                        enabled = !isLeaving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                W2gDangerButton(
                    label = if (isLeaving) "Closing…" else "Close Room",
                    onClick = onCloseRoom,
                    enabled = !isLeaving,
                    loading = isLeaving,
                )
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = onDismiss, enabled = !isLeaving) {
                        Text("Cancel", color = W2Muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        },
    )
}

// ── Member sheet ──────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun W2gMemberSheet(
    member: W2gRoomMember,
    isHost: Boolean,
    isMemberHost: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MizukiPlayerTokens.Glass,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MizukiPlayerTokens.TextTertiary) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MizukiSheetHeader(
                title = member.username?.takeIf { it.isNotBlank() } ?: "User",
                subtitle = if (isMemberHost) "Room host" else "Watching along",
                onClose = onDismiss,
            )

            W2gCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .let { if (isMemberHost) it.border(2.dp, W2Host, CircleShape) else it },
                        contentAlignment = Alignment.Center,
                    ) {
                        ProfileAvatar(
                            url = member.avatarUrl,
                            avatarSize = 56.dp,
                            contentDescription = member.username,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            member.username?.takeIf { it.isNotBlank() } ?: "User",
                            color = W2Text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (isMemberHost) {
                            W2gStatusPill("Room host", W2Host, showDot = false)
                        } else {
                            W2gMetaPill("Member")
                        }
                    }
                }
            }

            if (isHost && !isMemberHost) {
                // Moderation has no server support yet: no endpoint, no WS message
                // type, no per-member columns. Veiled rather than faking success.
                W2gComingSoon(
                    note = "Host moderation needs server support before it can work.",
                ) {
                    W2gCard {
                        W2gSectionHeader(W2gIcons.Group, "Host actions")
                        Spacer(Modifier.height(12.dp))
                        W2gRow(
                            title = "Make host",
                            subtitle = "Hand playback control to this member",
                            icon = W2gIcons.Play,
                            iconColor = W2Host,
                            showChevron = true,
                        )
                        W2gRowDivider()
                        W2gRow(
                            title = "Mute in chat",
                            subtitle = "Hide their messages for this session",
                            icon = W2gIcons.Chat,
                            showChevron = true,
                        )
                        W2gRowDivider()
                        W2gRow(
                            title = "Remove from room",
                            subtitle = "They'll need the code to rejoin",
                            icon = W2gIcons.Close,
                            iconColor = W2Error,
                            titleColor = W2Error,
                            showChevron = true,
                        )
                    }
                }
            }
        }
    }
}

// ── Chat panel ────────────────────────────────────────────────────────────────────
@Composable
private fun W2gChatPanel(
    chatMessages: List<W2gChatMessage>,
    chatListState: androidx.compose.foundation.lazy.LazyListState,
    hostUserId: String?,
    currentUserId: String?,
    chatInput: String,
    onChatInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onQuickReaction: (String) -> Unit,
    onOpenStickers: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var previousLatestId by remember { mutableStateOf<String?>(null) }
    val latestId = chatMessages.lastOrNull()?.id
    LaunchedEffect(chatListState, latestId) {
        val previous = previousLatestId
        previousLatestId = latestId
        if (latestId == null || chatListState.isScrollInProgress) return@LaunchedEffect

        // After an append, the previous newest row can still be the last visible row.
        val wasAtLatest = !chatListState.canScrollForward ||
            chatListState.layoutInfo.visibleItemsInfo.lastOrNull()?.key == previous
        if (previous == null || wasAtLatest) {
            chatListState.requestScrollToItem(chatMessages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(W2gIcons.Chat, null, tint = W2Accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Room chat",
                color = W2Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp,
                modifier = Modifier.weight(1f),
            )
            W2gGlassIconButton(
                icon = W2gIcons.Close,
                contentDescription = "Close chat",
                onClick = onClose,
                size = 30.dp,
                iconSize = 15.dp,
                tint = W2Muted,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(W2Border))

        if (chatMessages.isEmpty()) {
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        W2gIcons.Chat,
                        null,
                        tint = W2Dim,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No messages yet", color = W2Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = chatListState,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                itemsIndexed(chatMessages, key = { _, msg -> msg.id }) { index, msg ->
                    val previous = chatMessages.getOrNull(index - 1)
                    W2gChatBubble(
                        msg = msg,
                        isOwn = currentUserId != null && msg.userId == currentUserId,
                        isHost = msg.userId == hostUserId,
                        showAuthor = previous?.userId != msg.userId,
                    )
                }
            }
        }

        // Reactions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickReactions.forEach { emoji ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(W2FieldShape)
                        .background(W2Glass)
                        .clickable { onQuickReaction(emoji) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(emoji, fontSize = 16.sp)
                }
            }
        }

        // Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 12.dp)
                .clip(W2PillShape)
                .background(AppColors.surfaceVariant)
                .border(1.dp, W2GlassBorder, W2PillShape)
                .padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenStickers),
                contentAlignment = Alignment.Center,
            ) {
                Icon(W2gIcons.Sticker, "Stickers", tint = W2Muted, modifier = Modifier.size(18.dp))
            }
            BasicTextField(
                value = chatInput,
                onValueChange = onChatInputChange,
                textStyle = TextStyle(color = W2Text, fontSize = 13.5.sp),
                cursorBrush = SolidColor(W2Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                maxLines = 4,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                decorationBox = { inner ->
                    if (chatInput.isEmpty()) {
                        Text("Message the room", color = W2Dim, fontSize = 13.sp)
                    }
                    inner()
                },
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (chatInput.isNotBlank()) W2Accent else W2Glass)
                    .clickable(enabled = chatInput.isNotBlank(), onClick = onSend),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    W2gIcons.Send,
                    "Send",
                    tint = if (chatInput.isNotBlank()) W2OnAccent else W2Dim,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun W2gChatBubble(
    msg: W2gChatMessage,
    isOwn: Boolean,
    isHost: Boolean,
    showAuthor: Boolean,
) {
    val name = msg.username?.takeIf { it.isNotBlank() } ?: "User"
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = if (showAuthor) 7.dp else 0.dp),
        horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start,
    ) {
        if (showAuthor && !isOwn) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(start = 12.dp, bottom = 3.dp),
            ) {
                Text(
                    name,
                    color = if (isHost) W2Host else W2Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp),
                )
                if (isHost) {
                    Text(
                        "HOST",
                        color = W2Host,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                        modifier = Modifier
                            .clip(W2PillShape)
                            .background(W2Host.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 1.5.dp),
                    )
                }
            }
        }

        val bubbleShape = if (isOwn) {
            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
        } else {
            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
        }

        Column(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(bubbleShape)
                .background(if (isOwn) W2Accent else AppColors.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (msg.body.isNotBlank()) {
                Text(
                    msg.body,
                    color = if (isOwn) W2OnAccent else W2Text,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                )
            }
            msg.sticker?.let { sticker ->
                if (msg.body.isNotBlank()) Spacer(Modifier.height(6.dp))
                StickerInline(sticker = sticker)
            }
        }
    }
}

// ── Mobile chat sheet ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun W2gChatSheet(
    chatMessages: List<W2gChatMessage>,
    chatListState: androidx.compose.foundation.lazy.LazyListState,
    hostUserId: String?,
    currentUserId: String?,
    stickers: List<Sticker>,
    isLoadingStickers: Boolean,
    stickerError: String?,
    stickerCoins: Int,
    isPremium: Boolean,
    purchasingStickerId: String?,
    onDismiss: () -> Unit,
    onLoadStickers: () -> Unit,
    onRefreshStickers: () -> Unit,
    onPurchaseSticker: (Sticker) -> Unit,
    onSticker: (Sticker, String) -> Unit,
    onSend: (String) -> Unit,
    onQuickReaction: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    var chatInput by remember { mutableStateOf("") }
    var stickerPickerOpen by remember { mutableStateOf(false) }

    if (stickerPickerOpen) {
        StickerPickerDialog(
            stickers = stickers,
            isLoading = isLoadingStickers,
            error = stickerError,
            coins = stickerCoins,
            isPremium = isPremium,
            purchasingStickerId = purchasingStickerId,
            onRefresh = onRefreshStickers,
            onDismiss = { stickerPickerOpen = false },
            onPurchase = onPurchaseSticker,
            onSelect = { sticker ->
                stickerPickerOpen = false
                onSticker(sticker, chatInput)
                chatInput = ""
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            focusManager.safeClearFocus(force = true)
            onDismiss()
        },
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.32f),
    ) {
        W2gChatPanel(
            chatMessages = chatMessages,
            chatListState = chatListState,
            hostUserId = hostUserId,
            currentUserId = currentUserId,
            chatInput = chatInput,
            onChatInputChange = { chatInput = it },
            onSend = {
                if (chatInput.isNotBlank()) {
                    onSend(chatInput)
                    chatInput = ""
                }
            },
            onQuickReaction = onQuickReaction,
            onOpenStickers = {
                focusManager.safeClearFocus(force = true)
                onLoadStickers()
                stickerPickerOpen = true
            },
            onClose = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .mizukiGlass(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        )
    }
}

// ── Host picker sheet ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun W2gHostPickerSheet(
    picker: W2gHostPickerState,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onAnimeSelected: (AnimeItem) -> Unit,
    onChangeAnime: () -> Unit,
    onEpisodeChange: (String) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onServerSelected: (String) -> Unit,
    onStart: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val selected = picker.selectedAnime

    ModalBottomSheet(
        onDismissRequest = {
            focusManager.safeClearFocus(force = true)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MizukiPlayerTokens.Glass,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MizukiPlayerTokens.TextTertiary) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MizukiSheetHeader(
                title = if (selected == null) "Choose a Show" else "Start Playback",
                subtitle = selected?.displayTitle ?: "Everyone in the room watches it in sync",
                icon = W2gIcons.Tv,
                onClose = {
                    focusManager.safeClearFocus(force = true)
                    onDismiss()
                },
            )

            if (selected == null) {
                W2gSearchField(
                    value = picker.query,
                    onValueChange = onQueryChange,
                    placeholder = "Search anime",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )

                when {
                    picker.isSearching -> Box(
                        Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = W2Accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    picker.results.isEmpty() -> W2gEmptyCard(
                        icon = W2gIcons.Search,
                        title = if (picker.query.isBlank()) "Search for a show" else "No results",
                        message = if (picker.query.isBlank())
                            "Type a title to find something to watch together."
                        else
                            "Try a shorter title or the romaji name.",
                    )

                    else -> W2gCard {
                        picker.results.forEachIndexed { index, anime ->
                            if (index > 0) W2gRowDivider()
                            W2gAnimeRow(anime = anime, onClick = { onAnimeSelected(anime) })
                        }
                    }
                }
            } else {
                W2gCard {
                    W2gRow(
                        title = selected.displayTitle,
                        subtitle = "Sub ${selected.subbed} · Dub ${selected.dubbed}",
                        leading = {
                            AsyncImage(
                                model = selected.imageUrl,
                                contentDescription = selected.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 40.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AppColors.surfaceVariant),
                            )
                        },
                        trailing = { W2gSecondaryButton("Change", onChangeAnime, height = 36.dp) },
                    )
                    W2gRowDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Episode",
                            color = W2Text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            selected.epCount?.let { "$it total" } ?: "count unknown",
                            color = W2Dim,
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    val epTotal = selected.epCount ?: 0
                    if (epTotal > 0) {
                        // Grid beats free-text entry: it validates against the real episode
                        // count and doesn't require a keyboard on mobile.
                        W2gEpisodeGrid(
                            total = epTotal,
                            selected = picker.episode.toIntOrNull() ?: 1,
                            onSelect = { onEpisodeChange(it.toString()) },
                        )
                    } else {
                        // Catalog didn't report a count — keep manual entry as the fallback.
                        W2gInlineField(
                            value = picker.episode,
                            onValueChange = onEpisodeChange,
                            placeholder = "Episode number",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { focusManager.safeClearFocus() }),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    W2gRowDivider()
                    Text("Audio", color = W2Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    MizukiSegmentedSelector(
                        options = listOf("Sub", "Dub"),
                        selected = if (picker.language == "dub") "Dub" else "Sub",
                        onSelected = { onLanguageSelected(if (it == "Dub") "dub" else "sub") },
                    )
                }

                if (picker.language != null) {
                    W2gCard {
                        W2gSectionHeader(W2gIcons.Tv, "Server")
                        Spacer(Modifier.height(10.dp))
                        if (picker.servers.isEmpty()) {
                            Text(
                                "No servers online for ${picker.language.orEmpty().uppercase()} right now.",
                                color = W2Muted,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                            )
                        } else {
                            picker.servers.forEachIndexed { index, server ->
                                if (index > 0) W2gRowDivider()
                                W2gServerRow(
                                    server = server,
                                    selected = picker.server == server.id,
                                    onClick = { onServerSelected(server.id) },
                                )
                            }
                        }
                    }
                }

                W2gPrimaryButton(
                    label = if (picker.isApplying) "Starting…" else "Start Streaming",
                    onClick = onStart,
                    enabled = picker.server != null && !picker.isApplying,
                    loading = picker.isApplying,
                    icon = W2gIcons.Play,
                )
            }

            picker.error?.let {
                Text(it, color = W2Error, fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun W2gAnimeRow(anime: AnimeItem, onClick: () -> Unit) {
    W2gRow(
        title = anime.displayTitle,
        subtitle = listOfNotNull(
            anime.format.takeIf { it.isNotBlank() },
            anime.seasonYear?.toString(),
            anime.epCount?.let { "$it eps" },
        ).joinToString(" · ").takeIf { it.isNotBlank() },
        leading = {
            AsyncImage(
                model = anime.imageUrl,
                contentDescription = anime.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 40.dp, height = 54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.surfaceVariant),
            )
        },
        showChevron = true,
        onClick = onClick,
    )
}

@Composable
private fun W2gServerRow(server: ServerInfo, selected: Boolean, onClick: () -> Unit) {
    W2gRow(
        title = server.label,
        titleColor = if (selected) W2Accent else W2Text,
        icon = W2gIcons.Tv,
        iconColor = if (selected) W2Accent else W2Muted,
        trailing = if (selected) {
            { Icon(W2gIcons.Check, "Selected", tint = W2Accent, modifier = Modifier.size(18.dp)) }
        } else null,
        onClick = onClick,
    )
}

// ── Shared utilities ──────────────────────────────────────────────────────────────
private fun estimateW2gHostPosition(
    playerState: W2gPlayerState,
    duration: Double,
): Double {
    if (playerState.timestamp <= 0) return 0.0
    val elapsedSeconds = if (playerState.playing && playerState.timestamp > 0) {
        ((currentTimeMillis() - playerState.timestamp).coerceAtLeast(0L) / 1000.0)
    } else {
        0.0
    }
    val target = playerState.currentTime + elapsedSeconds
    return if (duration > 0) target.coerceIn(0.0, duration) else target.coerceAtLeast(0.0)
}

private data class FloatingReactionItem(
    val id: Long,
    val emoji: String,
    val xFraction: Float,
)

@Composable
private fun FloatingReactionOverlay(
    reactions: List<FloatingReactionItem>,
    onReactionFinished: (Long) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        reactions.forEach { reaction ->
            key(reaction.id) {
                FloatingReactionParticle(
                    reaction = reaction,
                    onFinished = { onReactionFinished(reaction.id) },
                )
            }
        }
    }
}

@Composable
private fun BoxScope.FloatingReactionParticle(
    reaction: FloatingReactionItem,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(reaction.id) {
        progress.animateTo(1f, animationSpec = tween(2200, easing = LinearEasing))
        onFinished()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val travel = maxHeight * 0.62f
        val xOffset = maxWidth * reaction.xFraction - 16.dp
        Text(
            reaction.emoji,
            fontSize = 30.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = xOffset, y = -travel * progress.value - 24.dp)
                .graphicsLayer {
                    alpha = (1f - progress.value).coerceIn(0f, 1f)
                    val scale = 0.7f + (0.5f * (1f - progress.value))
                    scaleX = scale
                    scaleY = scale
                },
        )
    }
}
