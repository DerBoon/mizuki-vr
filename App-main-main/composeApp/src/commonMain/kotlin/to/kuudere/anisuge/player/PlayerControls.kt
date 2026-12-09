package com.r3ap3redit.anisurgex.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.models.SkipData
import com.r3ap3redit.anisurgex.data.models.StreamingData
import com.r3ap3redit.anisurgex.ui.TvTheme
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import androidx.compose.animation.core.*
import androidx.compose.foundation.focusable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import com.r3ap3redit.anisurgex.platform.CastManager
import com.r3ap3redit.anisurgex.platform.CastSessionState
import com.r3ap3redit.anisurgex.platform.PipManager

/**
 * Shared cross-platform player controls overlay.
 * Renders on top of VideoPlayerSurface in the Compose layer.
 */
@Composable
fun PlayerControls(
    playerState: VideoPlayerState,
    streamingData: StreamingData? = null,
    /** Persists across quality/server reload when [streamingData] is temporarily null. */
    introMarker: SkipData? = null,
    outroMarker: SkipData? = null,
    title: String = "",
    /** Small meta above title (Apple TV style), e.g. "Episode 3". */
    metaLine: String = "",
    isFullscreen: Boolean = false,
    onFullscreenToggle: () -> Unit = {},
    onBack: () -> Unit = {},
    onNextEpisode: () -> Unit = {},
    onPrevEpisode: () -> Unit = {},
    onCaptionsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onEpisodesClick: () -> Unit = {},
    onCommentsClick: () -> Unit = {},
    onWatchlistClick: () -> Unit = {},
    onBoostSpeedChange: (Boolean) -> Unit = {},
    isInWatchlist: Boolean = false,
    currentFolder: String? = null,
    isOffline: Boolean = false,
    onExit: () -> Unit = {},
    // Sync button callbacks
    onSyncMALClick: (() -> Unit)? = null,
    onSyncAniListClick: (() -> Unit)? = null,
    isSyncingMAL: Boolean = false,
    isSyncingAniList: Boolean = false,
    pipManager: PipManager? = null,
    castManager: CastManager? = null,
    castSession: CastSessionState = CastSessionState(),
    onCastClick: (() -> Unit)? = null,
    showLibraryActions: Boolean = true,
    showFullscreenButton: Boolean = com.r3ap3redit.anisurgex.platform.isDesktopPlatform,
    compactControls: Boolean = false,
    /**
     * Android TV lean chrome: back / play / seek / prev-next / settings only.
     * Hides cast, lock, comments, sync, PiP, watchlist, captions row clutter.
     */
    tvSimple: Boolean = false,
    /**
     * When true (e.g. Server/Captions/Quality sheet open), chrome and cursor stay visible.
     */
    keepChromeVisible: Boolean = false,
    /**
     * TV: surface focus target so chrome can return D-pad to the player after auto-hide.
     */
    playerFocusRequester: FocusRequester? = null,
    /** TV: report chrome visibility so the surface stops stealing D-pad focus. */
    onChromeVisibleChange: (Boolean) -> Unit = {},
    /**
     * Current stream server label for buffering / connecting pills
     * (same language as the "Anikage → Anitaku" chip).
     */
    streamServerLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    // Desktop: slightly longer idle before chrome hides so the bottom bar is usable.
    // TV lean: longer still. Phone/tablet: snappy 1.5s.
    val hideDelayMillis = when {
        tvSimple -> 4000L
        com.r3ap3redit.anisurgex.platform.isDesktopPlatform -> 3500L
        else -> 1500L
    }
    val simple = tvSimple
    val pointerMoveThrottleMillis = 200L
    var controlsVisible by remember { mutableStateOf(true) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekValue by remember { mutableStateOf(0f) }
    var expectedPosition by remember { mutableStateOf<Double?>(null) }
    val scope = rememberCoroutineScope()
    var lastInteractionAt by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    var lastPointerMoveWakeAt by remember { mutableStateOf(0L) }
    var suppressPointerWakeUntil by remember { mutableStateOf(0L) }

    // TV 10-foot focus targets (only attached when [simple]).
    val frClose = remember { FocusRequester() }
    val frSettings = remember { FocusRequester() }
    val frSeekBack = remember { FocusRequester() }
    val frPlay = remember { FocusRequester() }
    val frSeekFwd = remember { FocusRequester() }
    val frScrub = remember { FocusRequester() }
    val frEpisodes = remember { FocusRequester() }
    val frPrev = remember { FocusRequester() }
    val frNext = remember { FocusRequester() }
    var scrubFocused by remember { mutableStateOf(false) }

    // Report chrome visibility to host (WatchScreen) so surface focus is not forced over buttons.
    LaunchedEffect(controlsVisible, simple) {
        if (simple) onChromeVisibleChange(controlsVisible)
    }

    // When chrome appears, land focus based on D-pad hint (↑ top / ↓ bottom / default Play).
    // When it hides, return D-pad to the surface so OK / ← / → work without an extra press.
    LaunchedEffect(
        controlsVisible,
        simple,
        playerState.isLocked,
        keepChromeVisible,
        playerState.tvChromeFocusHint,
    ) {
        if (!simple) return@LaunchedEffect
        delay(60)
        when {
            controlsVisible && !playerState.isLocked && !keepChromeVisible -> {
                // 1 = top (Close → Settings), 2 = bottom (Episodes → Prev/Next), else Play
                val target = when (playerState.tvChromeFocusHint) {
                    1 -> frClose
                    2 -> frEpisodes
                    else -> frPlay
                }
                // Retry focus a few times — AnimatedVisibility may not have attached requesters yet.
                var ok = false
                repeat(4) { attempt ->
                    if (ok) return@repeat
                    delay(if (attempt == 0) 40L else 50L)
                    ok = runCatching { target.requestFocus() }.isSuccess
                }
                if (!ok) runCatching { frPlay.requestFocus() }
            }
            !controlsVisible && !keepChromeVisible -> {
                playerFocusRequester?.let { runCatching { it.requestFocus() } }
            }
        }
    }

    val isLoading =
        playerState.isBuffering || (!playerState.isPlaying && playerState.duration <= 0.0) || expectedPosition != null

    fun shouldKeepControlsVisible(): Boolean =
        playerState.isLocked || isSeeking || isLoading || keepChromeVisible
    fun recordInteraction(forceShow: Boolean = true) {
        lastInteractionAt = Clock.System.now().toEpochMilliseconds()
        if (forceShow) controlsVisible = true
    }

    // Clear expected position when actual catches up
    LaunchedEffect(playerState.position) {
        val expected = expectedPosition
        if (expected != null && kotlin.math.abs(playerState.position - expected) < 2.0) {
            expectedPosition = null
        }
    }

    // Timeout expected position after 10s (increased from 3s) to prevent infinite freeze
    LaunchedEffect(expectedPosition) {
        if (expectedPosition != null) {
            delay(10000)
            expectedPosition = null
        }
    }

    // Show controls initially, then let idle timer handle auto-hide.
    LaunchedEffect(Unit) {
        controlsVisible = true
        recordInteraction(forceShow = false)
    }

    // Keep controls visible while loading, then restart idle timer once loading settles.
    LaunchedEffect(isLoading) {
        if (isLoading) {
            controlsVisible = true
        } else {
            recordInteraction(forceShow = false)
        }
    }

    // Restart idle timer after scrubbing ends.
    LaunchedEffect(isSeeking) {
        if (!isSeeking) recordInteraction(forceShow = false)
    }

    // Keep controls visible while locked and reset idle baseline on lock changes.
    LaunchedEffect(playerState.isLocked) {
        if (playerState.isLocked) controlsVisible = true
        recordInteraction(forceShow = false)
    }

    // Settings/Server/Captions sheets: always show chrome + cursor.
    LaunchedEffect(keepChromeVisible) {
        if (keepChromeVisible) {
            controlsVisible = true
            recordInteraction(forceShow = true)
        } else {
            recordInteraction(forceShow = false)
        }
    }

    // Single auto-hide owner with final-state guards.
    LaunchedEffect(lastInteractionAt, playerState.isLocked, isSeeking, isLoading, keepChromeVisible) {
        if (shouldKeepControlsVisible()) {
            controlsVisible = true
            return@LaunchedEffect
        }
        val now = Clock.System.now().toEpochMilliseconds()
        val remaining = (hideDelayMillis - (now - lastInteractionAt)).coerceAtLeast(0L)
        if (remaining > 0L) delay(remaining)
        if (!shouldKeepControlsVisible()) {
            controlsVisible = false
        }
    }

    // Hook up desktop AWT Canvas clicks to toggle visibility
    LaunchedEffect(playerState.canvasClicked) {
        if (playerState.canvasClicked > 0) {
            if (playerState.isLocked) {
                controlsVisible = true
                recordInteraction(forceShow = false)
            } else {
                controlsVisible = !controlsVisible
                if (controlsVisible) recordInteraction(forceShow = false)
            }
        }
    }

    // Double Tap Seek State
    var doubleTapSide by remember { mutableStateOf<String?>(null) } // "left", "right"
    var doubleTapAmount by remember { mutableStateOf(0) }
    var doubleTapCounter by remember { mutableStateOf(0) } // To trigger re-animation
    var doubleTapResetJob by remember { mutableStateOf<Job?>(null) }

    // Hook up desktop AWT Canvas pointer moves to wake up controls
    LaunchedEffect(playerState.canvasPointerMoved) {
        if (playerState.canvasPointerMoved > 0) {
            recordInteraction()
        }
    }

    val deviceControls = com.r3ap3redit.anisurgex.platform.rememberDeviceControls()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput("hover") {
                if (!com.r3ap3redit.anisurgex.platform.isDesktopPlatform) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                        if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Move ||
                            event.type == androidx.compose.ui.input.pointer.PointerEventType.Enter
                        ) {
                            val now = Clock.System.now().toEpochMilliseconds()
                            if (now < suppressPointerWakeUntil) continue
                            if (now - lastPointerMoveWakeAt >= pointerMoveThrottleMillis) {
                                lastPointerMoveWakeAt = now
                                // Always re-show chrome on mouse activity (cursor visibility
                                // follows controlsVisible + fullscreen via SyncCursorHidden).
                                recordInteraction(forceShow = true)
                            }
                        }
                    }
                }
            }
            .pointerInput(playerState.isLocked) {
                detectTapGestures(
                    onPress = {
                        if (!playerState.isLocked && !isLoading) {
                            val pressStart = Clock.System.now().toEpochMilliseconds()
                            tryAwaitRelease()
                            val heldForMs = Clock.System.now().toEpochMilliseconds() - pressStart
                            if (heldForMs >= 350L) onBoostSpeedChange(false)
                        }
                    },
                    onLongPress = {
                        if (!playerState.isLocked && !isLoading) {
                            onBoostSpeedChange(true)
                            recordInteraction(forceShow = false)
                        }
                    },
                    onTap = {
                        val now = Clock.System.now().toEpochMilliseconds()
                        if (playerState.isLocked) {
                            controlsVisible = !controlsVisible
                            if (controlsVisible) {
                                recordInteraction(forceShow = false)
                            } else {
                                suppressPointerWakeUntil = now + 400L
                            }
                            return@detectTapGestures
                        }

                        if (isLoading) {
                            controlsVisible = true
                            recordInteraction(forceShow = false)
                        } else {
                            controlsVisible = !controlsVisible
                            if (controlsVisible) {
                                recordInteraction(forceShow = false)
                            } else {
                                suppressPointerWakeUntil = now + 400L
                            }
                        }
                    },
                    onDoubleTap = { offset ->
                        if (playerState.isLocked) return@detectTapGestures
                        val width = size.width
                        val side = if (offset.x < width / 3) "left"
                        else if (offset.x > width * 2 / 3) "right"
                        else "center"

                        if (side == "left") {
                            val seekSeconds = playerState.utilities.doubleTapSeekSeconds
                            doubleTapSide = "left"
                            doubleTapAmount += seekSeconds
                            doubleTapCounter++
                            val newPos = (playerState.position - seekSeconds).coerceAtLeast(0.0)
                            playerState.seekTarget = newPos
                            expectedPosition = newPos

                            doubleTapResetJob?.cancel()
                            doubleTapResetJob = scope.launch {
                                delay(650)
                                doubleTapSide = null
                                doubleTapAmount = 0
                            }
                        } else if (side == "right") {
                            val seekSeconds = playerState.utilities.doubleTapSeekSeconds
                            doubleTapSide = "right"
                            doubleTapAmount += seekSeconds
                            doubleTapCounter++
                            val newPos = (playerState.position + seekSeconds).coerceAtMost(playerState.duration)
                            playerState.seekTarget = newPos
                            expectedPosition = newPos

                            doubleTapResetJob?.cancel()
                            doubleTapResetJob = scope.launch {
                                delay(650)
                                doubleTapSide = null
                                doubleTapAmount = 0
                            }
                        } else {
                            // Center double tap toggles play/pause
                            playerState.pauseRequested = !playerState.isPaused
                        }

                        controlsVisible = true
                        recordInteraction(forceShow = false)
                    }
                )
            }
            .pointerInput(playerState.isLocked) {
                if (playerState.isLocked) return@pointerInput
                var startVolume = 100.0
                var startBrightness = 0.0
                var isVolumeDrag = false

                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                            startVolume = playerState.volume
                            startBrightness = playerState.brightness
                        } else {
                            startVolume = deviceControls.currentVolume.toDouble()
                            startBrightness = deviceControls.currentBrightness.toDouble()
                        }
                        isVolumeDrag = offset.x > size.width / 2f
                    },
                    onDragEnd = {
                        playerState.indicatorText = null
                    },
                    onDragCancel = {
                        playerState.indicatorText = null
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = -(dragAmount / size.height)
                        if (isVolumeDrag) {
                            if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                                val deltaVol = delta * 150.0
                                val newVol = (startVolume + deltaVol).coerceIn(0.0, 130.0)
                                startVolume = newVol
                                playerState.volume = newVol
                                playerState.indicatorText = "Volume: ${newVol.toInt()}%"
                            } else {
                                val deltaVol = delta * 1.5
                                val newVol = (startVolume + deltaVol).coerceIn(0.0, 1.0)
                                startVolume = newVol
                                deviceControls.setVolume(newVol.toFloat())
                                playerState.indicatorText = "Volume: ${(newVol * 100).toInt()}%"
                            }
                        } else {
                            if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                                val deltaBri = delta * 150.0
                                val newBri = (startBrightness + deltaBri).coerceIn(-100.0, 100.0)
                                startBrightness = newBri
                                playerState.brightness = newBri
                                playerState.indicatorText = "Brightness: ${((newBri + 100) / 2).toInt()}%"
                            } else {
                                val deltaBri = delta * 1.5
                                val newBri = (startBrightness + deltaBri).coerceIn(0.0, 1.0)
                                startBrightness = newBri
                                deviceControls.setBrightness(newBri.toFloat())
                                playerState.indicatorText = "Brightness: ${(newBri * 100).toInt()}%"
                            }
                        }
                    }
                )
            }
    ) {
        // Desktop: never hide the OS cursor. Auto-hiding chrome is fine, but a
        // transparent AWT cursor sticks under settings sheets (Server/Captions) and
        // leaves the user editing menus with an invisible pointer.
        // (Phone/TV do not use SyncCursorHidden.)
        com.r3ap3redit.anisurgex.platform.SyncCursorHidden(
            hidden = false
        )

        // Double Tap Seek Animation Overlay
        DoubleTapSeekOverlay(
            side = doubleTapSide,
            amount = doubleTapAmount,
            counter = doubleTapCounter
        )

        // macOS player chrome tokens
        val chromeIcon = Color.White.copy(alpha = 0.92f)
        val chromeIconMuted = Color.White.copy(alpha = 0.55f)
        val chromeIconDisabled = Color.White.copy(alpha = 0.22f)

        AnimatedVisibility(
            visible = playerState.indicatorText != null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.Center).padding(bottom = 72.dp)
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = playerState.indicatorText ?: "",
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    letterSpacing = (-0.1).sp,
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                val duration = playerState.duration
                val activePosition =
                    if (isSeeking) seekValue.toDouble() else expectedPosition ?: playerState.position
                val progress =
                    if (duration > 0) (activePosition / duration).toFloat().coerceIn(0f, 1f) else 0f
                val remaining = (duration - activePosition).coerceAtLeast(0.0)
                val introRange = introMarker ?: streamingData?.intro
                val outroRange = outroMarker ?: streamingData?.outro
                val showPlayIcon = if (castSession.isCasting) {
                    !playerState.isPlaying
                } else {
                    playerState.pauseRequested || !playerState.isPlaying
                }

                // ── Top bar (Apple TV: liquid glass close left, volume/settings right) ──
                if (!playerState.isLocked) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.70f),
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Transparent,
                                    )
                                )
                            )
                            .then(if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
                    ) {
                        com.r3ap3redit.anisurgex.platform.DraggableWindowArea(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Apple TV Liquid Glass Close Button
                                Box(
                                    modifier = Modifier
                                        .size(if (simple) 48.dp else 38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(
                                            BorderStroke(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.38f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .chromeActivate(
                                            tv = simple,
                                            focusRequester = frClose,
                                            focusProps = {
                                                // Top row: Close ←→ Settings (far ends of bar).
                                                right = frSettings
                                                down = frSeekBack
                                                left = FocusRequester.Cancel
                                                up = FocusRequester.Cancel
                                            },
                                            onClick = {
                                                recordInteraction(forceShow = false)
                                                onBack()
                                            },
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = chromeIcon,
                                        modifier = Modifier.size(if (simple) 24.dp else 20.dp),
                                    )
                                }

                                Spacer(Modifier.weight(1f))

                                // Volume: desktop always; phone only when fullscreen (hardware
                                // keys cover volume in the compact in-page player).
                                val showVolumeChrome = !simple &&
                                    (!compactControls || com.r3ap3redit.anisurgex.platform.isDesktopPlatform)
                                if (showVolumeChrome) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(
                                                BorderStroke(
                                                    width = 1.dp,
                                                    brush = Brush.verticalGradient(
                                                        listOf(
                                                            Color.White.copy(alpha = 0.28f),
                                                            Color.White.copy(alpha = 0.06f)
                                                        )
                                                    )
                                                ),
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        // Mini volume track
                                        Box(
                                            Modifier
                                                .width(72.dp)
                                                .height(20.dp)
                                                .pointerInput(playerState.volume, playerState.isMuted) {
                                                    detectTapGestures { offset ->
                                                        val v = (offset.x / size.width * 100.0)
                                                            .coerceIn(0.0, 100.0)
                                                        playerState.volume = v
                                                        playerState.isMuted = v <= 0.5
                                                        recordInteraction(forceShow = false)
                                                    }
                                                }
                                                .pointerInput(Unit) {
                                                    detectDragGestures { change, _ ->
                                                        change.consume()
                                                        val v = (change.position.x / size.width * 100.0)
                                                            .coerceIn(0.0, 100.0)
                                                        playerState.volume = v
                                                        playerState.isMuted = v <= 0.5
                                                        recordInteraction(forceShow = false)
                                                    }
                                                },
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            val vol = if (playerState.isMuted) 0f
                                            else (playerState.volume / 100.0).toFloat().coerceIn(0f, 1f)
                                            Canvas(Modifier.fillMaxWidth().height(3.dp)) {
                                                val corner = CornerRadius(size.height / 2f)
                                                drawRoundRect(
                                                    Color.White.copy(alpha = 0.22f),
                                                    size = size,
                                                    cornerRadius = corner,
                                                )
                                                drawRoundRect(
                                                    Color.White,
                                                    size = Size(size.width * vol, size.height),
                                                    cornerRadius = corner,
                                                )
                                            }
                                            Box(Modifier.fillMaxWidth(vol).wrapContentWidth(Alignment.End)) {
                                                Box(
                                                    Modifier
                                                        .size(10.dp)
                                                        .background(Color.White, CircleShape)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                playerState.isMuted = !playerState.isMuted
                                                recordInteraction(forceShow = false)
                                            },
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Icon(
                                                if (playerState.isMuted) Icons.AutoMirrored.Filled.VolumeOff
                                                else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Mute",
                                                tint = chromeIcon,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .size(if (simple) 48.dp else 38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(
                                            BorderStroke(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.35f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .chromeActivate(
                                            tv = simple,
                                            focusRequester = frSettings,
                                            focusProps = {
                                                left = frClose
                                                down = frSeekFwd
                                                right = FocusRequester.Cancel
                                                up = FocusRequester.Cancel
                                            },
                                            onClick = {
                                                recordInteraction(forceShow = false)
                                                onSettingsClick()
                                            },
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = chromeIcon,
                                        modifier = Modifier.size(if (simple) 22.dp else 18.dp),
                                    )
                                }
                                if (!simple) {
                                    // Flat chrome: no dark pill over the top gradient (reads as a
                                    // separate “player tab” / fake minimizer next to Settings).
                                    com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                                        onClose = onExit,
                                        flat = true,
                                    )
                                }
                            }
                        }
                    }
                }

                // Mid-play rebuffer: glass pill (same UX as server failover), not a naked spinner.
                val showBufferPill = playerState.isBuffering &&
                    playerState.hasLoadedMedia &&
                    playerState.duration > 0.5 &&
                    !playerState.isPaused
                if (showBufferPill && !playerState.isLocked) {
                    com.r3ap3redit.anisurgex.ui.PlaybackStatusPill(
                        kind = com.r3ap3redit.anisurgex.ui.PlaybackStatusKind.Buffering,
                        toLabel = streamServerLabel?.takeIf { it.isNotBlank() },
                        message = if (streamServerLabel.isNullOrBlank()) "Buffering" else null,
                        animated = false,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 72.dp),
                    )
                }

                // ── Center transport (Apple TV: ±10 + large liquid glass play/pause) ──
                // On TV always keep focus targets composed (even while buffering) so D-pad
                // can reach −10 / Play / +10. First-load uses a compact spinner; mid-play
                // buffering uses the top pill instead of hiding transport.
                if (!playerState.isLocked) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        val coldLoading = isLoading && !showBufferPill
                        if (coldLoading && !simple) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = Color.White.copy(alpha = 0.95f),
                                strokeWidth = 2.5.dp,
                                trackColor = Color.White.copy(alpha = 0.15f),
                                strokeCap = StrokeCap.Round,
                            )
                        } else {
                            if (coldLoading && simple) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(36.dp)
                                        .offset(y = (-56).dp),
                                    color = Color.White.copy(alpha = 0.95f),
                                    strokeWidth = 2.5.dp,
                                    trackColor = Color.White.copy(alpha = 0.15f),
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (simple) 40.dp else 32.dp),
                            ) {
                                // Replay 10s Liquid Glass Circle
                                Box(
                                    modifier = Modifier
                                        .size(if (simple) 56.dp else 48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(
                                            BorderStroke(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.35f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .chromeActivate(
                                            tv = simple,
                                            focusRequester = frSeekBack,
                                            focusProps = {
                                                right = frPlay
                                                up = frClose
                                                // TV: down → Episodes row (not scrub seek).
                                                down = if (simple) frEpisodes else frScrub
                                                left = FocusRequester.Cancel
                                            },
                                            onClick = {
                                                val nPos = (playerState.position - 10).coerceAtLeast(0.0)
                                                playerState.seekTarget = nPos
                                                expectedPosition = nPos
                                                recordInteraction(forceShow = false)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Replay10,
                                        contentDescription = "Back 10s",
                                        tint = chromeIcon,
                                        modifier = Modifier.size(if (simple) 32.dp else 28.dp),
                                    )
                                }

                                // Apple TV Large Play/Pause Liquid Glass Button
                                Box(
                                    modifier = Modifier
                                        .size(if (simple) 76.dp else 64.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .border(
                                            BorderStroke(
                                                width = 1.2.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.50f),
                                                        Color.White.copy(alpha = 0.12f)
                                                    )
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .chromeActivate(
                                            tv = simple,
                                            focusRequester = frPlay,
                                            focusProps = {
                                                left = frSeekBack
                                                right = frSeekFwd
                                                // Prefer Settings only from +10; Play goes to Close.
                                                up = frClose
                                                down = if (simple) frEpisodes else frScrub
                                            },
                                            onClick = {
                                                if (castSession.isCasting) {
                                                    playerState.pauseRequested = playerState.isPlaying
                                                } else {
                                                    playerState.pauseRequested = !playerState.isPaused
                                                }
                                                recordInteraction(forceShow = false)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (showPlayIcon) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = if (showPlayIcon) "Play" else "Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(if (simple) 42.dp else 36.dp),
                                    )
                                }

                                // Forward 10s Liquid Glass Circle
                                Box(
                                    modifier = Modifier
                                        .size(if (simple) 56.dp else 48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(
                                            BorderStroke(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.35f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .chromeActivate(
                                            tv = simple,
                                            focusRequester = frSeekFwd,
                                            focusProps = {
                                                left = frPlay
                                                up = frSettings
                                                down = if (simple) frEpisodes else frScrub
                                                right = FocusRequester.Cancel
                                            },
                                            onClick = {
                                                val nPos = (playerState.position + 10)
                                                    .coerceAtMost(duration.coerceAtLeast(0.0))
                                                playerState.seekTarget = nPos
                                                expectedPosition = nPos
                                                recordInteraction(forceShow = false)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Forward10,
                                        contentDescription = "Forward 10s",
                                        tint = chromeIcon,
                                        modifier = Modifier.size(if (simple) 32.dp else 28.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Bottom chrome (title · scrubber · chips) ──
                Box(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.5f),
                                    Color.Black.copy(alpha = 0.88f),
                                )
                            )
                        )
                        .then(if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
                ) {
                    if (playerState.isLocked) {
                        Row(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalArrangement = Arrangement.Start,
                        ) {
                            IconButton(
                                onClick = { playerState.isLocked = false; recordInteraction(forceShow = false) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color.White.copy(alpha = 0.12f), CircleShape)
                                    .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                            ) {
                                Icon(Icons.Default.Lock, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (compactControls) 12.dp else 20.dp)
                                .padding(
                                    bottom = if (compactControls) 10.dp else 16.dp,
                                    top = if (compactControls) 12.dp else 20.dp,
                                ),
                        ) {
                            // Title row + trailing utilities
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column(Modifier.weight(1f).padding(end = if (compactControls) 8.dp else 16.dp)) {
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            metaLine.uppercase(),
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = if (compactControls) 10.sp else 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(if (compactControls) 2.dp else 3.dp))
                                    }
                                    if (title.isNotBlank()) {
                                        Text(
                                            title,
                                            color = Color.White,
                                            fontSize = if (compactControls) 15.sp else 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.3).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (!simple) {
                                        IconButton(onClick = onCaptionsClick, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                getCCIcon(),
                                                contentDescription = "Captions",
                                                tint = chromeIconMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    // Compact mobile watch page already has a Comments action
                                    // under the player — skip the duplicate in-player icon.
                                    if (!isOffline && !simple && !compactControls) {
                                        IconButton(
                                            onClick = { onCommentsClick(); recordInteraction(forceShow = false) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.ChatBubbleOutline,
                                                contentDescription = "Comments",
                                                tint = chromeIconMuted,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                    if (!compactControls && !simple) {
                                        IconButton(
                                            onClick = {
                                                if (!isOffline) onWatchlistClick()
                                                recordInteraction(forceShow = false)
                                            },
                                            modifier = Modifier.size(34.dp),
                                            enabled = !isOffline,
                                        ) {
                                            Icon(
                                                if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "Watchlist",
                                                tint = if (isOffline) chromeIconDisabled else chromeIconMuted,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                    if (castManager?.isAvailable == true && onCastClick != null && !simple) {
                                        IconButton(
                                            onClick = {
                                                onCastClick()
                                                recordInteraction(forceShow = false)
                                            },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                if (castSession.isConnected || castSession.isCasting) {
                                                    Icons.Default.CastConnected
                                                } else {
                                                    Icons.Default.Cast
                                                },
                                                contentDescription = "Cast",
                                                tint = if (castSession.isCasting || castSession.isConnected) {
                                                    Color(0xFF64D2FF)
                                                } else {
                                                    chromeIconMuted
                                                },
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                    if (showFullscreenButton) {
                                        IconButton(
                                            onClick = {
                                                onFullscreenToggle()
                                                recordInteraction(forceShow = false)
                                            },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                                contentDescription = "Fullscreen",
                                                tint = chromeIcon,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Full-width scrubber (TV: focusable; ←/→ seek 10s while focused)
                            val thumbSize = when {
                                isSeeking || (simple && scrubFocused) -> 14.dp
                                else -> 9.dp
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (simple) 36.dp else 28.dp)
                                    .then(
                                        if (simple) {
                                            // TV: scrub is display-only for focus — seek via ±10 buttons
                                            // or when chrome is hidden (surface ←/→). Avoid L/R seeking
                                            // while trying to reach Episodes / Prev / Next.
                                            Modifier
                                                .focusRequester(frScrub)
                                                .focusProperties {
                                                    canFocus = false
                                                    up = frPlay
                                                    down = frEpisodes
                                                }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .pointerInput(duration) {
                                        detectTapGestures(
                                            onTap = { offset ->
                                                if (duration <= 0) return@detectTapGestures
                                                val tapValue =
                                                    ((offset.x / size.width) * duration).coerceIn(0.0, duration)
                                                playerState.seekTarget = tapValue
                                                expectedPosition = tapValue
                                                recordInteraction(forceShow = false)
                                            },
                                        )
                                    }
                                    .pointerInput(duration) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                if (duration <= 0) return@detectDragGestures
                                                isSeeking = true
                                                controlsVisible = true
                                                recordInteraction(forceShow = false)
                                                seekValue = ((offset.x / size.width) * duration).toFloat()
                                                    .coerceIn(0f, duration.toFloat())
                                            },
                                            onDrag = { change, _ ->
                                                if (duration <= 0) return@detectDragGestures
                                                seekValue = ((change.position.x / size.width) * duration).toFloat()
                                                    .coerceIn(0f, duration.toFloat())
                                            },
                                            onDragEnd = {
                                                if (duration > 0) {
                                                    playerState.seekTarget = seekValue.toDouble()
                                                    expectedPosition = seekValue.toDouble()
                                                    isSeeking = false
                                                    recordInteraction(forceShow = false)
                                                }
                                            },
                                            onDragCancel = {
                                                isSeeking = false
                                                recordInteraction(forceShow = false)
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                val bufferedProgress =
                                    if (duration > 0) (playerState.bufferedPosition / duration).toFloat()
                                        .coerceIn(0f, 1f) else 0f
                                val trackH = if (isSeeking) 4.dp else 3.dp
                                Canvas(Modifier.fillMaxWidth().height(trackH)) {
                                    val w = size.width
                                    val h = size.height
                                    val corner = CornerRadius(h / 2f)
                                    drawRoundRect(
                                        Color.White.copy(alpha = 0.18f),
                                        size = size,
                                        cornerRadius = corner,
                                    )
                                    if (bufferedProgress > progress) {
                                        drawRoundRect(
                                            Color.White.copy(alpha = 0.32f),
                                            size = Size(w * bufferedProgress, h),
                                            cornerRadius = corner,
                                        )
                                    }
                                    fun drawSkipSpan(startSec: Double, endSec: Double, color: Color) {
                                        if (duration <= 0) return
                                        val endClamped = endSec.coerceAtMost(duration)
                                        val startClamped = startSec.coerceIn(0.0, endClamped)
                                        val x0 = ((startClamped / duration).toFloat() * w).coerceIn(0f, w)
                                        val x1 = ((endClamped / duration).toFloat() * w).coerceIn(0f, w)
                                        if (x1 > x0) drawRect(color, Offset(x0, 0f), Size(x1 - x0, h))
                                    }
                                    drawRoundRect(
                                        Color.White,
                                        size = Size(w * progress, h),
                                        cornerRadius = corner,
                                    )
                                    if (introRange?.start != null && introRange.end != null) {
                                        drawSkipSpan(
                                            introRange.start,
                                            introRange.end,
                                            Color(0xFFFFD60A).copy(alpha = 0.7f),
                                        )
                                    }
                                    if (outroRange?.start != null && outroRange.end != null) {
                                        drawSkipSpan(
                                            outroRange.start,
                                            outroRange.end,
                                            Color(0xFFFF9F0A).copy(alpha = 0.65f),
                                        )
                                    }
                                    streamingData?.chapters?.forEach { ch ->
                                        if (ch.start_time != null && ch.start_time > 0 && duration > 0) {
                                            val x = (ch.start_time / duration).toFloat() * w
                                            if (x > 1f && x < w - 1f) {
                                                drawRect(
                                                    Color.White.copy(alpha = 0.5f),
                                                    Offset(x - 0.5.dp.toPx(), 0f),
                                                    Size(1.dp.toPx(), h),
                                                )
                                            }
                                        }
                                    }
                                }
                                Box(Modifier.fillMaxWidth(progress).wrapContentWidth(Alignment.End)) {
                                    Box(Modifier.size(thumbSize).background(Color.White, CircleShape))
                                }
                            }

                            // Times under bar: elapsed · remaining
                            Row(
                                Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    formatDuration(activePosition),
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    if (duration > 0) "-${formatDuration(remaining)}" else "00:00",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            // Outline chips (Info / Episodes / prev-next when needed)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (simple) 12.dp else 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (showLibraryActions && !simple) {
                                    OutlinedPlayerChip(
                                        label = "Info",
                                        enabled = !isOffline,
                                        onClick = {
                                            if (!isOffline) onInfoClick()
                                            recordInteraction(forceShow = false)
                                        },
                                    )
                                }
                                if (showLibraryActions || simple) {
                                    OutlinedPlayerChip(
                                        label = "Episodes",
                                        enabled = !isOffline,
                                        tv = simple,
                                        focusRequester = frEpisodes,
                                        focusProps = {
                                            // Bottom row: ←/→ between Episodes · Prev · Next (no seek).
                                            up = frPlay
                                            right = if (playerState.hasPrevEpisode) frPrev
                                            else if (playerState.hasNextEpisode) frNext
                                            else FocusRequester.Cancel
                                            left = FocusRequester.Cancel
                                            down = FocusRequester.Cancel
                                        },
                                        onClick = {
                                            if (!isOffline) onEpisodesClick()
                                            recordInteraction(forceShow = false)
                                        },
                                    )
                                }
                                // Phone compact hides prev/next; TV simple always shows them.
                                if ((!compactControls && !simple) || simple) {
                                    if (playerState.hasPrevEpisode) {
                                        OutlinedPlayerChip(
                                            label = "Previous",
                                            enabled = true,
                                            tv = simple,
                                            focusRequester = frPrev,
                                            focusProps = {
                                                left = frEpisodes
                                                right = if (playerState.hasNextEpisode) frNext
                                                else FocusRequester.Cancel
                                                up = frPlay
                                                down = FocusRequester.Cancel
                                            },
                                            onClick = {
                                                onPrevEpisode()
                                                recordInteraction(forceShow = false)
                                            },
                                        )
                                    }
                                    if (playerState.hasNextEpisode) {
                                        OutlinedPlayerChip(
                                            label = "Next Episode",
                                            enabled = true,
                                            tv = simple,
                                            focusRequester = frNext,
                                            focusProps = {
                                                left = if (playerState.hasPrevEpisode) frPrev else frEpisodes
                                                up = frPlay
                                                down = FocusRequester.Cancel
                                            },
                                            onClick = {
                                                onNextEpisode()
                                                recordInteraction(forceShow = false)
                                            },
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (!compactControls && !simple) {
                                    IconButton(
                                        onClick = {
                                            playerState.isLocked = true
                                            recordInteraction(forceShow = false)
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.LockOpen,
                                            contentDescription = "Lock",
                                            tint = chromeIconMuted,
                                            modifier = Modifier.size(16.dp),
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
}

/**
 * TV / touch activator for liquid-glass chrome circles.
 * On TV: focus ring + OK/Enter; elsewhere: plain clickable.
 */
private fun Modifier.chromeActivate(
    tv: Boolean,
    focusRequester: FocusRequester? = null,
    focusProps: (FocusProperties.() -> Unit)? = null,
    shape: Shape = CircleShape,
    onClick: () -> Unit,
): Modifier = if (tv) {
    tvFocusableClick(
        shape = shape,
        focusRequester = focusRequester,
        focusProps = focusProps,
        scaleOnFocus = 1.1f,
        borderWidth = TvTheme.focusBorder,
        onClick = onClick,
    )
} else {
    clickable(onClick = onClick)
}

@Composable
private fun OutlinedPlayerChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tv: Boolean = false,
    focusRequester: FocusRequester? = null,
    focusProps: (FocusProperties.() -> Unit)? = null,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val bgAlpha by animateFloatAsState(
        targetValue = if (hovered && enabled) 0.22f else if (enabled) 0.12f else 0.04f,
        animationSpec = tween(160),
        label = "chip_bg"
    )
    val pill = RoundedCornerShape(999.dp)

    Box(
        Modifier
            .clip(pill)
            .background(Color.White.copy(alpha = bgAlpha))
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (enabled) 0.38f else 0.10f),
                            Color.White.copy(alpha = if (enabled) 0.10f else 0.03f)
                        )
                    )
                ),
                shape = pill,
            )
            .hoverable(inter)
            .then(
                when {
                    !enabled -> Modifier
                    tv -> Modifier.tvFocusableClick(
                        enabled = true,
                        shape = pill,
                        focusRequester = focusRequester,
                        focusProps = focusProps,
                        scaleOnFocus = 1.06f,
                        onClick = onClick,
                    )
                    else -> Modifier.clickable(onClick = onClick)
                }
            )
            .padding(
                horizontal = if (tv) 20.dp else 16.dp,
                vertical = if (tv) 10.dp else 7.dp,
            ),
    ) {
        Text(
            label,
            color = Color.White.copy(alpha = if (enabled) 0.95f else 0.35f),
            fontSize = if (tv) 15.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun DoubleTapSeekOverlay(
    side: String?,
    amount: Int,
    counter: Int
) {
    if (side == null) return

    val isLeft = side == "left"
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.95f) }

    // Icon sequence animation
    val arrow1Alpha = remember { Animatable(0f) }
    val arrow2Alpha = remember { Animatable(0f) }
    val arrow3Alpha = remember { Animatable(0f) }

    LaunchedEffect(counter) {
        // Reset and run animations
        launch {
            alpha.snapTo(0.4f)
            alpha.animateTo(0f, tween(600, easing = LinearOutSlowInEasing))
        }
        launch {
            scale.snapTo(0.95f)
            scale.animateTo(1.05f, tween(600, easing = LinearOutSlowInEasing))
        }

        // Sequenced arrows like YT
        val arrowTween = 150
        launch {
            arrow1Alpha.snapTo(0f)
            arrow1Alpha.animateTo(1f, tween(arrowTween))
            arrow1Alpha.animateTo(0.2f, tween(arrowTween))
        }
        launch {
            delay(100)
            arrow2Alpha.snapTo(0f)
            arrow2Alpha.animateTo(1f, tween(arrowTween))
            arrow2Alpha.animateTo(0.2f, tween(arrowTween))
        }
        launch {
            delay(200)
            arrow3Alpha.snapTo(0f)
            arrow3Alpha.animateTo(1f, tween(arrowTween))
            arrow3Alpha.animateTo(0.2f, tween(arrowTween))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                val rippleWidth = w * 0.45f
                if (isLeft) {
                    drawArc(
                        color = Color.White.copy(alpha = alpha.value),
                        startAngle = 90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        size = Size(rippleWidth * 2, h * 1.5f),
                        topLeft = Offset(-rippleWidth, -h * 0.25f)
                    )
                } else {
                    drawArc(
                        color = Color.White.copy(alpha = alpha.value),
                        startAngle = 270f,
                        sweepAngle = 180f,
                        useCenter = true,
                        size = Size(rippleWidth * 2, h * 1.5f),
                        topLeft = Offset(w - rippleWidth, -h * 0.25f)
                    )
                }
            },
        contentAlignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .width(120.dp)
                .graphicsLayer {
                    this.alpha = (alpha.value * 2.5f).coerceIn(0f, 1f)
                    this.scaleX = scale.value
                    this.scaleY = scale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.Center) {
                val icon = if (isLeft) Icons.Default.FastRewind else Icons.Default.FastForward
                Icon(icon, null, tint = Color.White.copy(alpha = arrow1Alpha.value), modifier = Modifier.size(24.dp))
                Icon(icon, null, tint = Color.White.copy(alpha = arrow2Alpha.value), modifier = Modifier.size(24.dp))
                Icon(icon, null, tint = Color.White.copy(alpha = arrow3Alpha.value), modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${if (isLeft) "-" else "+"}$amount s",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

private fun formatDuration(seconds: Double): String = com.r3ap3redit.anisurgex.utils.formatDuration(seconds)

private fun getPictureInPictureIcon(): ImageVector {
    return ImageVector.Builder(
        name = "PictureInPictureCustom",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 6f)
            horizontalLineTo(20f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 2f)
            verticalLineTo(16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, 2f)
            horizontalLineTo(4f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, -2f)
            verticalLineTo(8f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, -2f)
            close()
            moveTo(13f, 12f)
            horizontalLineTo(19f)
            verticalLineTo(16f)
            horizontalLineTo(13f)
            close()
        }
    }.build()
}

private fun getCCIcon(): ImageVector {
    return ImageVector.Builder(
        name = "ClosedCaption",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(10f, 9.17f)
            arcToRelative(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 5.66f)
            moveTo(17f, 9.17f)
            arcToRelative(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 5.66f)

            moveTo(4f, 5f)
            horizontalLineToRelative(16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 2f)
            verticalLineToRelative(10f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, 2f)
            horizontalLineToRelative(-16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, -2f)
            verticalLineToRelative(-10f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, -2f)
            close()
        }
    }.build()
}
