package com.r3ap3redit.anisurgex.screens.w2g


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import com.r3ap3redit.anisurgex.data.models.W2gRoomDetail
import com.r3ap3redit.anisurgex.player.StreamProxy
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import com.r3ap3redit.anisurgex.player.rememberVideoPlayerState
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.ProfileAvatar
import com.r3ap3redit.anisurgex.platform.copyToClipboard
import com.r3ap3redit.anisurgex.ui.StickerInline
import com.r3ap3redit.anisurgex.ui.StickerPickerDialog
import com.r3ap3redit.anisurgex.platform.LockScreenOrientation
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.SyncFullscreen
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.utils.currentTimeMillis
import kotlinx.coroutines.delay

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
    var hostShouldPlay by remember { mutableStateOf(true) }
    var lastRemoteSeekAtMs by remember { mutableStateOf(0L) }
    var showHostLeaveDialog by remember { mutableStateOf(false) }
    var isLeavingRoom by remember { mutableStateOf(false) }
    var sideStickerPickerOpen by remember { mutableStateOf(false) }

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

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(state.chatMessages.size - 1)
        }
    }

    LaunchedEffect(state.playerState.timestamp, state.playerState.playing) {
        if (state.isHost && state.playerState.timestamp > 0) {
            hostShouldPlay = state.playerState.playing
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.disconnect()
        }
    }

    LockScreenOrientation(com.r3ap3redit.anisurgex.platform.isAndroidPlatform && isFullscreen)
    SyncFullscreen(isFullscreen)
    PlatformBackHandler {
        when {
            showHostLeaveDialog -> showHostLeaveDialog = false
            state.hostPicker.isOpen -> viewModel.dismissHostPicker()
            isFullscreen -> isFullscreen = false
            state.chatSheetOpen -> viewModel.setChatSheetOpen(false)
            else -> requestLeaveRoom()
        }
    }

    // Desktop: always dock chat as a side rail. Phone: sheet unless fullscreen.
    val useSideChat = state.chatSheetOpen && (
        isFullscreen || com.r3ap3redit.anisurgex.platform.isDesktopPlatform
    )

    Scaffold(
        topBar = {
            if (!isFullscreen) {
                com.r3ap3redit.anisurgex.platform.DraggableWindowArea(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TopAppBar(
                        title = {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        state.roomDetail?.roomName ?: "Room",
                                        color = AppColors.text,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 220.dp),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    IconButton(
                                        onClick = { copyToClipboard(inviteCode) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            "Copy invite code",
                                            tint = AppColors.textMuted,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                state.roomDetail?.animeTitle?.takeIf { it.isNotBlank() }?.let { anime ->
                                    Text(
                                        anime,
                                        color = AppColors.textDim,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { requestLeaveRoom() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    "Back",
                                    tint = AppColors.text,
                                )
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (state.isConnected) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0xFF4CAF50).copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4CAF50)),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Live", color = Color(0xFF75D37A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(AppColors.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.Group, null, tint = AppColors.textMuted, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${state.members.size}", color = AppColors.textMuted, fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = { viewModel.setChatSheetOpen(!state.chatSheetOpen) },
                                ) {
                                    Icon(
                                        Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Room chat",
                                        tint = if (state.chatSheetOpen) AppColors.accent else AppColors.text,
                                    )
                                }
                                if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                                    // − □ × always top-right of the room (not over the video)
                                    com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                                        onClose = onExit,
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = AppColors.surface,
                            titleContentColor = AppColors.text,
                        ),
                    )
                }
            }
        },
        containerColor = AppColors.background,
    ) { padding ->
        val showSideChat = useSideChat

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullscreen) PaddingValues(0.dp) else padding),
        ) {
            val sideChatWidth = when {
                maxWidth < 560.dp -> maxWidth * 0.46f
                maxWidth < 840.dp -> maxWidth * 0.38f
                else -> 360.dp
            }

            Row(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f),
                ) {
                    // Host strip sits ABOVE the player so it is never pushed off-screen
                    // by a full-width 16:9 video on desktop.
                    if (!isFullscreen && state.isHost) {
                        val detail = state.roomDetail
                        HostControlBar(
                            hasAnime = !detail?.animeId.isNullOrBlank(),
                            animeId = detail?.animeId.orEmpty(),
                            episodeNumber = detail?.episodeNumber ?: 1,
                            server = detail?.server ?: "suzu",
                            language = detail?.language,
                            quality = detail?.quality,
                            availableServers = state.availableServers,
                            onPickAnime = { viewModel.openHostPicker() },
                            onChangeEpisode = { animeId, ep, server, lang, quality ->
                                viewModel.changeEpisode(animeId, ep, server, lang, quality)
                            },
                            onServerChange = { viewModel.changeServer(it) },
                            onLanguageChange = { viewModel.changeLanguage(it) },
                        )
                    }

                    // Player area — use weight when windowed so host chrome always fits
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isFullscreen) Modifier.weight(1f)
                                else Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        val animeId = state.roomDetail?.animeId
                        val playback = state.playbackSource
                        if (playback != null) {
                            val room = state.roomDetail
                            val playbackIdentity = listOf(
                                room?.animeId.orEmpty(),
                                room?.anilistId?.toString().orEmpty(),
                                room?.episodeNumber?.toString().orEmpty(),
                                room?.server.orEmpty(),
                                room?.language.orEmpty(),
                                playback.url,
                            ).joinToString("|")
                            key(playbackIdentity) {
                                val playbackUrl = remember(playback.url, playback.headers) {
                                    StreamProxy.proxyUrl(playback.url, playback.headers)
                                }
                                val videoState = rememberVideoPlayerState(
                                    url = playbackUrl,
                                    showControls = false,
                                    autoPlay = true,
                                    headers = playback.headers,
                                )
                                DisposableEffect(playbackUrl) {
                                    onDispose { StreamProxy.release(playback.url) }
                                }
                                VideoPlayerSurface(
                                    state = videoState,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                videoState.error?.let { err ->
                                    Text(
                                        err,
                                        color = Color(0xFFFFB74D),
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.75f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }

                                // W2GPlayerControls overlay
                                W2gPlayerControls(
                                    playerState = videoState,
                                    streamingData = null,
                                    // Avoid duplicate title — room chrome already shows anime when windowed.
                                    title = if (isFullscreen) (state.roomDetail?.animeTitle ?: "") else "",
                                    isFullscreen = isFullscreen,
                                    showMediaControls = state.isHost,
                                    showFullscreenButton = true,
                                    showLibraryActions = false,
                                    compactControls = !isFullscreen,
                                    // Keep host transport visible while room chat is open (side panel reflow).
                                    keepChromeVisible = state.chatSheetOpen,
                                    onFullscreenToggle = { isFullscreen = !isFullscreen },
                                    onBack = {},
                                    onChatClick = {
                                        viewModel.setChatSheetOpen(!state.chatSheetOpen)
                                    },
                                    onSettingsClick = {},
                                    onExit = onExit,
                                    onPlayPause = if (state.isHost) { shouldPlay ->
                                        hostShouldPlay = shouldPlay
                                        if (shouldPlay) viewModel.play(videoState.position)
                                        else viewModel.pause(videoState.position)
                                    } else null,
                                    onSeek = if (state.isHost) { pos ->
                                        viewModel.seek(pos, playing = hostShouldPlay)
                                    } else null,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                // Load external/soft subtitles from the streaming response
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

                                // Host: periodic position broadcast so non-hosts can correct drift
                                if (state.isHost) {
                                    LaunchedEffect(playbackIdentity) {
                                        hostShouldPlay = true
                                        while (true) {
                                            delay(3_000)
                                            val syncPosition = if (hostShouldPlay) {
                                                val ledPosition = videoState.position + 2.0
                                                if (videoState.duration > 0) ledPosition.coerceAtMost(videoState.duration) else ledPosition
                                            } else {
                                                videoState.position
                                            }
                                            viewModel.syncPosition(syncPosition, playing = hostShouldPlay)
                                        }
                                    }
                                }

                                // Non-host remote sync
                                if (!state.isHost) {
                                    LaunchedEffect(state.playerState, playbackIdentity) {
                                        val ps = state.playerState
                                        if (ps.timestamp > 0) {
                                            val target = estimateW2gHostPosition(ps, videoState.duration)
                                            if (target > 0) {
                                                val diff = abs(videoState.position - target)
                                                val threshold = if (ps.playing) 1.25 else 0.75
                                                val now = currentTimeMillis()
                                                val cooldownElapsed = now - lastRemoteSeekAtMs >= 2_000
                                                val isLargeJump = diff > 12.0
                                                if (diff > threshold && (!ps.playing || cooldownElapsed || isLargeJump)) {
                                                    videoState.seekTarget = target
                                                    lastRemoteSeekAtMs = now
                                                }
                                            }
                                            if (ps.playing && videoState.isPaused) {
                                                videoState.pauseRequested = false
                                            } else if (!ps.playing && videoState.isPlaying) {
                                                videoState.pauseRequested = true
                                            }
                                        } else if (videoState.isPaused) {
                                            videoState.pauseRequested = false
                                        }
                                    }
                                }
                            }
                        } else {
                            // No stream yet — lobby / loading / error (never pure black + false errors).
                            val hasAnime = !animeId.isNullOrBlank()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 28.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                when {
                                    state.isLoadingPlayback -> {
                                        CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            state.loadingMessage ?: "Loading stream…",
                                            color = AppColors.textMuted,
                                            fontSize = 13.sp,
                                        )
                                    }
                                    // Stream errors only make sense when an anime was chosen
                                    state.error != null && hasAnime -> {
                                        Text(
                                            state.error ?: "Playback error",
                                            color = Color(0xFFFFB74D),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        if (state.isHost) {
                                            Button(
                                                onClick = { viewModel.openHostPicker() },
                                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent),
                                                shape = RoundedCornerShape(999.dp),
                                            ) { Text("Pick another anime") }
                                            Spacer(Modifier.height(6.dp))
                                            TextButton(
                                                onClick = {
                                                    viewModel.changeEpisode(
                                                        animeId = animeId.orEmpty(),
                                                        episodeNumber = state.roomDetail?.episodeNumber ?: 1,
                                                        server = state.roomDetail?.server ?: "suzu",
                                                        language = state.roomDetail?.language,
                                                        quality = state.roomDetail?.quality,
                                                        animeTitle = state.roomDetail?.animeTitle,
                                                        animePoster = state.roomDetail?.animePoster,
                                                        anilistId = state.roomDetail?.anilistId,
                                                        malId = state.roomDetail?.malId,
                                                    )
                                                },
                                            ) { Text("Retry stream", color = AppColors.textMuted) }
                                        }
                                    }
                                    hasAnime -> {
                                        Text(
                                            "${state.roomDetail?.animeTitle ?: animeId} — Ep ${state.roomDetail?.episodeNumber ?: 1}",
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            listOfNotNull(
                                                state.roomDetail?.server,
                                                state.roomDetail?.language,
                                            ).joinToString(" · ").ifBlank { "Preparing stream…" },
                                            color = AppColors.textMuted,
                                            fontSize = 13.sp,
                                        )
                                    }
                                    state.isHost -> {
                                        // Empty room lobby — host must pick anime first
                                        Box(
                                            Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(AppColors.accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.PlayArrow,
                                                null,
                                                tint = AppColors.accent,
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(16.dp))
                                        Text(
                                            "You're the host",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Pick an anime to start the watch party.",
                                            color = AppColors.textMuted,
                                            fontSize = 13.sp,
                                        )
                                        Spacer(Modifier.height(18.dp))
                                        Button(
                                            onClick = { viewModel.openHostPicker() },
                                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent),
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                        ) {
                                            Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Choose anime", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    else -> {
                                        Text(
                                            "Waiting for host to pick an anime…",
                                            color = AppColors.textMuted,
                                            fontSize = 14.sp,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (state.isConnected) Color(0xFF4CAF50) else Color(0xFFFFA500),
                                            ),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (state.isConnected) "Connected"
                                        else (state.loadingMessage ?: "Connecting…"),
                                        color = if (state.isConnected) Color(0xFF75D37A) else Color(0xFFFFA500),
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Compact members row under player (host controls are above player)
                    if (!isFullscreen && state.members.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.surface)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "In room",
                                color = AppColors.textDim,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            state.members.take(8).forEach { member ->
                                ProfileAvatar(
                                    url = member.avatarUrl,
                                    avatarSize = 28.dp,
                                    contentDescription = member.username ?: "Member",
                                    backgroundColor = Color.White.copy(alpha = 0.08f),
                                    playVideo = false,
                                )
                            }
                            if (state.members.size > 8) {
                                Text(
                                    "+${state.members.size - 8}",
                                    color = AppColors.textMuted,
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            if (state.isHost) {
                                TextButton(onClick = { viewModel.openHostPicker() }) {
                                    Text("Change anime", color = AppColors.accent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                if (showSideChat) {
                    Box(
                        modifier = Modifier
                            .width(sideChatWidth)
                            .fillMaxHeight()
                            .padding(top = 12.dp, bottom = 12.dp, end = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(AppColors.surface)
                            .border(1.dp, AppColors.border, RoundedCornerShape(20.dp)),
                    ) {
                        RoomChatPanel(
                            chatMessages = state.chatMessages,
                            chatListState = chatListState,
                            hostUserId = state.roomDetail?.hostUserId,
                            chatInput = chatInput,
                            onChatInputChange = { chatInput = it },
                            onSend = {
                                if (chatInput.isNotBlank()) {
                                    viewModel.sendMessage(chatInput.trim())
                                    chatInput = ""
                                }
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

    if (showHostLeaveDialog) {
        HostLeaveRoomDialog(
            hasOtherMembers = hasOtherMembers,
            isLeaving = isLeavingRoom,
            onDismiss = { if (!isLeavingRoom) showHostLeaveDialog = false },
            onTransferHost = { leaveCurrentRoom(closeRoom = false) },
            onCloseRoom = { leaveCurrentRoom(closeRoom = true) },
        )
    }

    if (state.hostPicker.isOpen) {
        HostEpisodeSheet(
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

    // Phone/tablet: modal sheet. Desktop uses side panel above.
    if (state.chatSheetOpen && !useSideChat) {
        ChatSheet(
            chatMessages = state.chatMessages,
            chatListState = chatListState,
            hostUserId = state.roomDetail?.hostUserId,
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
            onSend = { body ->
                if (body.isNotBlank()) {
                    viewModel.sendMessage(body.trim())
                }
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

@Composable
private fun HostLeaveRoomDialog(
    hasOtherMembers: Boolean,
    isLeaving: Boolean,
    onDismiss: () -> Unit,
    onTransferHost: () -> Unit,
    onCloseRoom: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF161622),
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("Leave room?", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Text(
                if (hasOtherMembers) {
                    "You are the host. Would you like to pass host privileges to another member or close the room?"
                } else {
                    "No other members are in this room. Leaving will close it."
                },
                color = AppColors.textMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasOtherMembers) {
                    Button(
                        onClick = onTransferHost,
                        enabled = !isLeaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                    ) {
                        Text("Pass Host", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = onCloseRoom,
                    enabled = !isLeaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                ) {
                    Text(
                        if (isLeaving) "Closing..." else "Close room",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLeaving) {
                Text("Cancel", color = AppColors.textMuted, fontSize = 13.sp)
            }
        },
    )
}

@Composable
private fun NowPlayingCard(
    room: W2gRoomDetail?,
    isHost: Boolean,
    isLoadingPlayback: Boolean,
    error: String?,
    onPickAnime: () -> Unit,
    onChatClick: () -> Unit,
) {
    val hasAnime = !room?.animeId.isNullOrBlank()
    val title = room?.animeTitle?.takeIf { it.isNotBlank() }
    val meta = listOfNotNull(
        room?.episodeNumber?.takeIf { it > 0 }?.let { "Ep $it" },
        room?.language?.takeIf { it.isNotBlank() }?.uppercase(),
        room?.server?.takeIf { it.isNotBlank() },
        room?.quality?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.surfaceVariant.copy(alpha = 0.86f))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Now Playing",
                color = AppColors.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Button(
                onClick = onChatClick,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black,
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                modifier = Modifier.height(44.dp),
            ) {
                Text("chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            W2gNowPlayingPoster(
                posterUrl = w2gPosterUrl(room?.animePoster),
                title = title,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title ?: if (isHost) "Pick something to watch" else "Waiting for host",
                    color = AppColors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        color = AppColors.textMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                room?.hostUsername?.takeIf { it.isNotBlank() }?.let { host ->
                    Text(
                        "Host: $host",
                        color = AppColors.textMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                when {
                    error != null -> Text(
                        error,
                        color = AppColors.error,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    isLoadingPlayback -> Text("Loading stream...", color = AppColors.accent, fontSize = 12.sp)
                    hasAnime -> Text("Synced with the room", color = Color(0xFF4CAF50), fontSize = 12.sp)
                    isHost -> Button(
                        onClick = onPickAnime,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick anime", fontSize = 12.sp, maxLines = 1)
                    }

                    else -> Text(
                        "The host has not selected an episode yet.",
                        color = AppColors.textMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun W2gNowPlayingPoster(
    posterUrl: String?,
    title: String?,
) {
    Box(
        modifier = Modifier
            .size(width = 96.dp, height = 126.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF31435F)),
        contentAlignment = Alignment.Center,
    ) {
        if (posterUrl != null) {
            AsyncImage(
                model = posterUrl,
                contentDescription = title ?: "Current anime poster",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                "pic",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 30.sp,
                fontWeight = FontWeight.Light,
            )
        }
    }
}

private fun w2gPosterUrl(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return when {
        clean.startsWith("http://") || clean.startsWith("https://") -> clean
        clean.startsWith("/") -> "https://api.reanime.to$clean"
        else -> "https://api.reanime.to/img/poster/$clean"
    }
}

@Composable
private fun HostControlBar(
    hasAnime: Boolean,
    animeId: String,
    episodeNumber: Int,
    server: String,
    language: String?,
    quality: String?,
    availableServers: List<ServerInfo>,
    onPickAnime: () -> Unit,
    onChangeEpisode: (String, Int, String, String?, String?) -> Unit,
    onServerChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
) {
    var serverMenuExpanded by remember { mutableStateOf(false) }
    var langMenuExpanded by remember { mutableStateOf(false) }
    val currentServerId = server.let { if (it.endsWith("-dub", ignoreCase = true)) it.dropLast(4) else it }
    val currentServerLabel = availableServers.firstOrNull {
        it.id.equals(currentServerId, true) || it.id.equals(server, true)
    }?.label?.let { lbl ->
        lbl.removeSuffix(" (Sub)").removeSuffix(" (Dub)").trim().ifBlank { lbl }
    } ?: currentServerId
    val baseServers = availableServers
        .filter { !it.id.endsWith("-dub", ignoreCase = true) }
        .map { srv ->
            val cl = srv.label.removeSuffix(" (Sub)").removeSuffix(" (Dub)").trim()
            srv.copy(
                label = cl.ifBlank { srv.label },
                id = if (srv.id.endsWith("-dub", true)) srv.id.dropLast(4) else srv.id,
            )
        }
        .distinctBy { it.id.lowercase() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surfaceVariant.copy(alpha = 0.95f))
            .border(width = 1.dp, color = AppColors.border)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AppColors.accent)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                "HOST",
                color = AppColors.onAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
        }

        if (!hasAnime) {
            Text(
                "Pick a show to start streaming together",
                color = AppColors.textMuted,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onPickAnime,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent, contentColor = AppColors.onAccent),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Text("Choose anime", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            return@Row
        }

        // Episode Stepper (- Ep N +)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.surface.copy(alpha = 0.8f))
                .border(1.dp, AppColors.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            IconButton(
                onClick = { onChangeEpisode(animeId, (episodeNumber - 1).coerceAtLeast(1), server, language, quality) },
                modifier = Modifier.size(28.dp),
            ) {
                Text("−", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "Ep $episodeNumber",
                color = AppColors.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            IconButton(
                onClick = { onChangeEpisode(animeId, episodeNumber + 1, server, language, quality) },
                modifier = Modifier.size(28.dp),
            ) {
                Text("+", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Audio Dropdown
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.surface.copy(alpha = 0.8f))
                    .border(1.dp, AppColors.border, RoundedCornerShape(8.dp))
                    .clickable { langMenuExpanded = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text((language ?: "sub").uppercase(), color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.KeyboardArrowDown, null, tint = AppColors.textMuted, modifier = Modifier.size(14.dp))
            }
            DropdownMenu(expanded = langMenuExpanded, onDismissRequest = { langMenuExpanded = false }) {
                listOf("sub", "dub").forEach { lang ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                lang.uppercase(),
                                color = if (lang == (language ?: "sub")) AppColors.accent else AppColors.text,
                                fontWeight = if (lang == (language ?: "sub")) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            langMenuExpanded = false
                            if (lang != (language ?: "sub")) onLanguageChange(lang)
                        },
                    )
                }
            }
        }

        // Server Dropdown
        if (baseServers.isNotEmpty()) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.surface.copy(alpha = 0.8f))
                        .border(1.dp, AppColors.border, RoundedCornerShape(8.dp))
                        .clickable { serverMenuExpanded = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(currentServerLabel, color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = AppColors.textMuted, modifier = Modifier.size(14.dp))
                }
                DropdownMenu(expanded = serverMenuExpanded, onDismissRequest = { serverMenuExpanded = false }) {
                    baseServers.forEach { srv ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    srv.label,
                                    color = if (srv.id == currentServerId) AppColors.accent else AppColors.text,
                                    fontWeight = if (srv.id == currentServerId) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                serverMenuExpanded = false
                                if (srv.id != currentServerId) onServerChange(srv.id)
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = onPickAnime,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text("Change anime", color = AppColors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RoomControls(
    animeId: String,
    episodeNumber: Int,
    server: String,
    language: String?,
    quality: String?,
    availableServers: List<ServerInfo> = emptyList(),
    onChangeAnime: () -> Unit,
    onChangeEpisode: (String, Int, String, String?, String?) -> Unit,
    onServerChange: (String) -> Unit = {},
    onLanguageChange: (String) -> Unit = {},
) {
    var serverMenuExpanded by remember { mutableStateOf(false) }
    var langMenuExpanded by remember { mutableStateOf(false) }
    val currentServerId = server.let { if (it.endsWith("-dub", ignoreCase = true)) it.dropLast(4) else it }
    val currentServerLabel = availableServers.firstOrNull {
        it.id.equals(currentServerId, true) || it.id.equals(server, true)
    }?.label?.let { lbl ->
        lbl.removeSuffix(" (Sub)").removeSuffix(" (Dub)").trim().ifBlank { lbl }
    } ?: currentServerId

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, AppColors.border, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Host controls", color = AppColors.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            TextButton(onClick = onChangeAnime, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("Change anime", color = AppColors.accent, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(8.dp))

        // Audio + Server side-by-side in one line to save space
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Audio (sub/dub) - small compact dropdown on the left
            val currentLangLabel = (language ?: "sub").uppercase()
            val audioWeight = if (availableServers.isNotEmpty()) 0.38f else 1f
            Box(modifier = Modifier.weight(audioWeight)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { langMenuExpanded = true }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Audio: $currentLangLabel",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Change audio",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(13.dp),
                    )
                }
                DropdownMenu(
                    expanded = langMenuExpanded,
                    onDismissRequest = { langMenuExpanded = false },
                ) {
                    Text(
                        "Audio",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                    listOf("sub", "dub").forEach { lang ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    lang.uppercase(),
                                    color = if (lang == (language ?: "sub")) AppColors.accent else Color.White,
                                    fontWeight = if (lang == (language
                                            ?: "sub")
                                    ) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                )
                            },
                            onClick = {
                                langMenuExpanded = false
                                if (lang != (language ?: "sub")) {
                                    onLanguageChange(lang)
                                }
                            }
                        )
                    }
                }
            }

            // Server dropdown - takes remaining space (only base names; audio chosen separately)
            val baseServers = availableServers
                .filter { !it.id.endsWith("-dub", ignoreCase = true) }
                .map { srv ->
                    val cl = srv.label.removeSuffix(" (Sub)").removeSuffix(" (Dub)").trim()
                    srv.copy(
                        label = cl.ifBlank { srv.label },
                        id = if (srv.id.endsWith("-dub", true)) srv.id.dropLast(4) else srv.id
                    )
                }
                .distinctBy { it.id.lowercase() }
            if (baseServers.isNotEmpty()) {
                Box(modifier = Modifier.weight(0.62f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { serverMenuExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Server: $currentServerLabel",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = serverMenuExpanded,
                        onDismissRequest = { serverMenuExpanded = false },
                    ) {
                        baseServers.forEach { srv ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        srv.label,
                                        color = if (srv.id == currentServerId) AppColors.accent else Color.White,
                                        fontWeight = if (srv.id == currentServerId) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    serverMenuExpanded = false
                                    if (srv.id != currentServerId) onServerChange(srv.id)
                                }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onChangeAnime,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.weight(1f).height(40.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text("Change", fontSize = 11.sp, color = Color.White, maxLines = 1)
            }
            Button(
                onClick = { onChangeEpisode(animeId, episodeNumber + 1, server, language, quality) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.weight(1f).height(40.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text("Next", fontSize = 11.sp, color = Color.White, maxLines = 1)
            }
            Button(
                onClick = { onChangeEpisode(animeId, (episodeNumber - 1).coerceAtLeast(1), server, language, quality) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.weight(1f).height(40.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text("Prev", fontSize = 11.sp, color = Color.White, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HostEpisodeSheet(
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

    ModalBottomSheet(
        onDismissRequest = {
            focusManager.safeClearFocus(force = true)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = AppColors.surface,
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AppColors.border),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Search Anime to Watch", color = AppColors.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = picker.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search anime", color = AppColors.textDim) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = w2gFieldColors(),
            )

            Spacer(Modifier.height(12.dp))

            if (picker.selectedAnime == null) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (picker.isSearching) {
                        item {
                            Text(
                                "Searching...",
                                color = AppColors.textMuted,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else if (picker.results.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AppColors.surfaceVariant.copy(alpha = 0.5f))
                                    .border(1.dp, AppColors.border, RoundedCornerShape(12.dp))
                                    .padding(16.dp),
                            ) {
                                Text(
                                    "No anime found",
                                    color = AppColors.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Try searching with a shorter title or the romaji name.",
                                    color = AppColors.textMuted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    items(picker.results) { anime ->
                        W2gAnimeSearchRow(anime = anime, onClick = { onAnimeSelected(anime) })
                    }
                }
            } else {
                W2gSelectedAnimeSummary(anime = picker.selectedAnime, onChangeAnime = onChangeAnime)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = picker.episode,
                    onValueChange = onEpisodeChange,
                    placeholder = { Text("Episode number", color = AppColors.textDim) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    colors = w2gFieldColors(),
                )

                Spacer(Modifier.height(14.dp))
                Text("Audio", color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    W2gChoiceButton("Sub", picker.language == "sub", Modifier.weight(1f)) { onLanguageSelected("sub") }
                    W2gChoiceButton("Dub", picker.language == "dub", Modifier.weight(1f)) { onLanguageSelected("dub") }
                }

                if (picker.language != null) {
                    Spacer(Modifier.height(14.dp))
                    Text("Server", color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (picker.servers.isEmpty()) {
                            item {
                                Text(
                                    "No active servers for ${picker.language.orEmpty().uppercase()}.",
                                    color = AppColors.textMuted,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                        items(picker.servers, key = { it.id }) { server ->
                            W2gServerRow(
                                server = server,
                                selected = picker.server == server.id,
                                onClick = { onServerSelected(server.id) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.accent,
                        contentColor = AppColors.onAccent,
                        disabledContainerColor = AppColors.accent.copy(alpha = 0.45f),
                        disabledContentColor = AppColors.onAccent.copy(alpha = 0.72f),
                    ),
                    enabled = picker.server != null && !picker.isApplying,
                ) {
                    Text(
                        if (picker.isApplying) "Starting…" else "Start Streaming",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (picker.error != null) {
                Spacer(Modifier.height(8.dp))
                Text(picker.error, color = AppColors.error, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun W2gAnimeSearchRow(anime: AnimeItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .background(AppColors.surfaceVariant.copy(alpha = 0.5f))
            .border(width = 1.dp, color = AppColors.border, shape = RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = anime.imageUrl,
            contentDescription = anime.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 46.dp, height = 62.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.surface)
                .border(width = 1.dp, color = AppColors.border, shape = RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                anime.displayTitle,
                color = AppColors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            val meta = listOfNotNull(
                anime.format.takeIf { it.isNotBlank() },
                anime.seasonYear?.toString(),
                anime.epCount?.let { "$it eps" },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, color = AppColors.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun estimateW2gHostPosition(
    playerState: com.r3ap3redit.anisurgex.data.models.W2gPlayerState,
    duration: Double,
): Double {
    if (playerState.currentTime <= 0) return 0.0
    val elapsedSeconds = if (playerState.playing && playerState.timestamp > 0) {
        ((currentTimeMillis() - playerState.timestamp).coerceAtLeast(0L) / 1000.0)
    } else {
        0.0
    }
    val target = playerState.currentTime + elapsedSeconds
    return if (duration > 0) target.coerceIn(0.0, duration) else target.coerceAtLeast(0.0)
}

@Composable
private fun W2gSelectedAnimeSummary(anime: AnimeItem, onChangeAnime: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.surfaceVariant.copy(alpha = 0.6f))
            .border(width = 1.dp, color = AppColors.accent.copy(alpha = 0.35f), shape = RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = anime.imageUrl,
            contentDescription = anime.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 44.dp, height = 58.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.surface),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                anime.displayTitle,
                color = AppColors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text("Sub ${anime.subbed} · Dub ${anime.dubbed}", color = AppColors.textMuted, fontSize = 12.sp)
        }
        TextButton(onClick = onChangeAnime, shape = RoundedCornerShape(8.dp)) {
            Text("Change", color = AppColors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun RoomChatPanel(
    chatMessages: List<W2gChatMessage>,
    chatListState: androidx.compose.foundation.lazy.LazyListState,
    hostUserId: String?,
    chatInput: String,
    onChatInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenStickers: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(AppColors.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    "Room Chat",
                    color = AppColors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (chatMessages.isEmpty()) "Say hi to the room"
                    else "${chatMessages.size} ${if (chatMessages.size == 1) "message" else "messages"}",
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AppColors.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                Icon(Icons.Default.Close, "Close chat", tint = AppColors.textMuted, modifier = Modifier.size(16.dp))
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AppColors.border),
        )

        if (chatMessages.isEmpty()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(AppColors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            null,
                            tint = AppColors.accent,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "No messages yet",
                        color = AppColors.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Reactions and spoilers welcome — keep it fun.",
                        color = AppColors.textMuted,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                state = chatListState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(chatMessages, key = { it.id }) { msg ->
                    W2gChatMessageBubble(
                        msg = msg,
                        isHost = msg.userId == hostUserId,
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AppColors.border),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = onChatInputChange,
                placeholder = {
                    Text("Message the room…", color = AppColors.textDim, fontSize = 13.sp)
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AppColors.text,
                    unfocusedTextColor = AppColors.text,
                    focusedBorderColor = AppColors.accent,
                    unfocusedBorderColor = AppColors.border,
                    cursorColor = AppColors.accent,
                    focusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.5f),
                    unfocusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.35f),
                ),
            )
            IconButton(
                onClick = onOpenStickers,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppColors.surfaceVariant.copy(alpha = 0.6f)),
            ) {
                Icon(Icons.Default.EmojiEmotions, "Stickers", tint = AppColors.accent, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = onSend,
                enabled = chatInput.isNotBlank(),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (chatInput.isNotBlank()) AppColors.accent
                        else AppColors.surfaceVariant.copy(alpha = 0.3f),
                    ),
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Send,
                    "Send",
                    tint = if (chatInput.isNotBlank()) AppColors.onAccent else AppColors.textDim,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun W2gChatMessageBubble(
    msg: W2gChatMessage,
    isHost: Boolean,
) {
    val name = msg.username?.takeIf { it.isNotBlank() } ?: "User"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(AppColors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.take(1).uppercase(),
                color = AppColors.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.surfaceVariant.copy(alpha = 0.6f))
                .border(1.dp, AppColors.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = AppColors.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (isHost) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "HOST",
                        color = AppColors.onAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AppColors.accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            if (msg.body.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    msg.body,
                    color = AppColors.text.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
            msg.sticker?.let { sticker ->
                Spacer(Modifier.height(6.dp))
                StickerInline(sticker = sticker)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatSheet(
    chatMessages: List<W2gChatMessage>,
    chatListState: androidx.compose.foundation.lazy.LazyListState,
    hostUserId: String?,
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
        containerColor = AppColors.surface,
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.2f)),
            )
        },
    ) {
        RoomChatPanel(
            chatMessages = chatMessages,
            chatListState = chatListState,
            hostUserId = hostUserId,
            chatInput = chatInput,
            onChatInputChange = { chatInput = it },
            onSend = {
                onSend(chatInput)
                chatInput = ""
            },
            onOpenStickers = {
                stickerPickerOpen = true
                onLoadStickers()
            },
            onClose = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 480.dp)
                .padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun W2gChoiceButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) AppColors.accent.copy(alpha = 0.16f)
                else AppColors.surfaceVariant.copy(alpha = 0.4f)
            )
            .border(
                width = 1.dp,
                color = if (selected) AppColors.accent.copy(alpha = 0.6f) else AppColors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) AppColors.accent else AppColors.textMuted,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun W2gServerRow(server: ServerInfo, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .background(if (selected) AppColors.accent.copy(alpha = 0.16f) else AppColors.surfaceVariant.copy(alpha = 0.4f))
            .border(
                width = 1.dp,
                color = if (selected) AppColors.accent.copy(alpha = 0.5f) else AppColors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (selected) AppColors.accent else AppColors.textDim.copy(alpha = 0.4f))
        )
        Spacer(Modifier.width(10.dp))
        Text(
            server.displayName,
            color = AppColors.text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) {
            Text("Active", color = AppColors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun w2gFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AppColors.text,
    unfocusedTextColor = AppColors.text,
    focusedLabelColor = AppColors.accent,
    unfocusedLabelColor = AppColors.textMuted,
    focusedBorderColor = AppColors.accent,
    unfocusedBorderColor = AppColors.border,
    focusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.5f),
    unfocusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.3f),
    cursorColor = AppColors.accent,
)

private fun formatDuration(seconds: Long): String {
    val m = (seconds / 60).coerceAtLeast(0)
    val s = (seconds % 60).coerceAtLeast(0)
    return "%d:%02d".format(m, s)
}
