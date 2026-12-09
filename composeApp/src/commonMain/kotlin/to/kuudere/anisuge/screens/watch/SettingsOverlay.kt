package com.r3ap3redit.anisurgex.screens.watch

import androidx.compose.animation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import com.r3ap3redit.anisurgex.theme.AppUiMetrics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.player.ColorPreset
import com.r3ap3redit.anisurgex.player.PlayerEnhancementOptions
import com.r3ap3redit.anisurgex.player.PlayerEnhancementSettings
import com.r3ap3redit.anisurgex.player.ShaderCost
import com.r3ap3redit.anisurgex.player.ShaderPreset
import com.r3ap3redit.anisurgex.player.PlayerUtilitySettings
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.ui.TvTheme
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SettingsMenuPage {
    MAIN, MORE, SERVER, QUALITY, AUDIO, SUBTITLES, SPEED, SCALE, WATCHLIST, AUTOPLAY,
    ENHANCEMENTS, SHADERS, COLOR_PRESETS, VISUAL, ADVANCED,
    UTILITIES, AV_SYNC, SUBTITLE_STYLE, SLEEP_TIMER, SEEK_DURATION
}

private val settingsOverlayExitAnim = tween<Float>(durationMillis = 85, easing = FastOutSlowInEasing)

private val settingsPopSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessHigh
)

// macOS / Apple TV settings sheet tokens
private val SettingsPanel = Color(0xE00E0E12)
private val SettingsPanelSolid = Color(0xFF0E0E12)
private val SettingsHairline = Color.White.copy(alpha = 0.08f)
private val SettingsLabel = Color.White
private val SettingsSecondary = Color(0xFF94A3B8)
private val SettingsIcon = Color.White.copy(alpha = 0.82f)
private val SettingsHover = Color.White.copy(alpha = 0.08f)
private val SettingsRowRadius = 12.dp

@Composable
fun AnimatedWatchSettingsOverlay(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.86f, animationSpec = settingsPopSpring) +
                fadeIn(animationSpec = tween(70)),
        exit = scaleOut(targetScale = 0.80f, animationSpec = settingsOverlayExitAnim) +
                fadeOut(animationSpec = tween(55)),
    ) {
        content()
    }
}

@Composable
fun SettingsOverlay(
    uiState: WatchUiState,
    servers: List<com.r3ap3redit.anisurgex.data.models.ServerInfo>,
    onDismiss: () -> Unit,
    onQualitySelected: (String) -> Unit,
    onSubtitleSelected: (String?) -> Unit,
    onServerSelected: (String) -> Unit,
    onSpeedSelected: (Double) -> Unit,
    onCycleAudio: () -> Unit,
    audioTracks: List<Pair<Int, String>> = emptyList(),
    selectedAudioTrack: Int? = null,
    onAudioTrackSelected: (Int) -> Unit = {},
    /** Active sub/dub language ("sub"/"dub") — drives the Language section on the Audio page. */
    currentLang: String = "sub",
    /** Show the Japanese/English switch on the Audio page (dub-capable stream). */
    showAudioLangSelector: Boolean = false,
    /** Switch sub/dub like the episode-line pill; reloads the stream. Null hides the section. */
    onAudioLangSelected: ((String) -> Unit)? = null,
    subtitleTracks: List<Pair<Int, String>> = emptyList(),
    selectedSubtitleTrack: Int? = null,
    onSubtitleTrackSelected: (Int?) -> Unit = {},
    onSubtitleSizeSelected: (Int) -> Unit = {},
    /** Open system file picker for external .ass/.srt/.vtt softsubs. Null = unsupported. */
    onAddExternalSubtitle: (() -> Unit)? = null,
    onWatchlistStatusSelected: (String) -> Unit = {},
    onAutoPlayToggle: (Boolean) -> Unit = {},
    onAutoNextToggle: (Boolean) -> Unit = {},
    onAutoSkipIntroToggle: (Boolean) -> Unit = {},
    onAutoSkipOutroToggle: (Boolean) -> Unit = {},
    onVideoScaleModeSelected: (String) -> Unit = {},
    onPlayerEnhancementsChanged: (PlayerEnhancementSettings) -> Unit = {},
    onPlayerUtilitiesChanged: (PlayerUtilitySettings) -> Unit = {},
    onScreenshot: () -> Unit = {},
    onSleepTimerChanged: (Int?) -> Unit = {},
    onSleepAfterEpisodeChanged: (Boolean) -> Unit = {},
    onPlayExternal: (() -> Unit)? = null,
    onDownloadSubtitle: ((String?) -> Unit)? = null,
    /** One-tap "Report a playback problem" — opens the sanitized report dialog. Null hides the row. */
    onReportPlayback: (() -> Unit)? = null,
) {
    var currentPage by remember { mutableStateOf(uiState.initialSettingsPage ?: SettingsMenuPage.MAIN) }
    var subtitleToolsParent by remember { mutableStateOf(SettingsMenuPage.SUBTITLES) }
    var isSubtitleSizeDragging by remember { mutableStateOf(false) }
    var pendingHeavyShader by remember { mutableStateOf<ShaderPreset?>(null) }
    val enhancementsSupported = isAndroidPlatform || isDesktopPlatform
    // Reused as the first focus target on whatever page is currently shown.
    val pageFirstFocus = remember { FocusRequester() }
    val headerBackFocus = remember { FocusRequester() }
    LaunchedEffect(currentPage) {
        if (!isAndroidTvPlatform) return@LaunchedEffect
        // Wait for AnimatedContent to attach the new page's focusables.
        kotlinx.coroutines.delay(140)
        val ok = runCatching { pageFirstFocus.requestFocus() }.isSuccess
        if (!ok) runCatching { headerBackFocus.requestFocus() }
    }
    val scrimAlpha by animateFloatAsState(
        targetValue = when {
            isSubtitleSizeDragging && currentPage == SettingsMenuPage.SUBTITLES -> 0.1f
            isDesktopPlatform -> 0.22f
            else -> 0.55f
        },
        animationSpec = tween(durationMillis = 150)
    )
    val panelAlpha by animateFloatAsState(
        targetValue = if (isSubtitleSizeDragging && currentPage == SettingsMenuPage.SUBTITLES) 0.22f else 1f,
        animationSpec = tween(durationMillis = 150)
    )
    val isLandscape = uiState.isFullscreen || isDesktopPlatform
    val sheetShape = if (isLandscape) {
        RoundedCornerShape(24.dp)
    } else {
        RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isLandscape) 0.42f else (scrimAlpha * 0.70f)))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = if (isLandscape) Alignment.Center else Alignment.BottomCenter
    ) {
        pendingHeavyShader?.let { preset ->
            AlertDialog(
                onDismissRequest = { pendingHeavyShader = null },
                title = { Text("Use ${preset.cost.label} shader?") },
                text = {
                    Text("This Anime4K mode can increase heat and battery use, and may drop frames on some devices.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        onPlayerEnhancementsChanged(uiState.playerEnhancements.copy(shaderPreset = preset.id))
                        pendingHeavyShader = null
                    }) { Text("Use shader") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingHeavyShader = null }) { Text("Cancel") }
                },
            )
        }
        Box(
            modifier = Modifier
                .then(
                    if (isLandscape) {
                        Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth(0.94f)
                            .heightIn(max = 480.dp)
                            .fillMaxHeight(0.92f)
                    } else {
                        Modifier
                            .widthIn(max = 540.dp)
                            .fillMaxWidth()
                            .fillMaxHeight(0.85f)
                    }
                )
                .graphicsLayer { alpha = panelAlpha }
                .mizukiGlass(sheetShape)
                .clickable(enabled = false, onClick = {}) // block touch propagation
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = if (isLandscape) 0.dp else 8.dp)
        ) {
            // AnimatedContent owns the size animation via SizeTransform(clip = true) below —
            // an outer animateContentSize() here used to race it, letting the exiting page's
            // rows render at a different, unclipped offset than the entering page's for a
            // couple frames (the "doubled/ghosted text" bug).
            AnimatedContent(
                modifier = Modifier.fillMaxSize(),
                targetState = currentPage,
                transitionSpec = {
                    val dur = 120
                    if (targetState != SettingsMenuPage.MAIN && initialState == SettingsMenuPage.MAIN) {
                        (slideInHorizontally(
                            animationSpec = tween(dur),
                            initialOffsetX = { it }
                        ) + fadeIn(tween(dur))).togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(dur),
                                targetOffsetX = { -it }
                            ) + fadeOut(tween(dur - 30))
                        ).using(SizeTransform(clip = true))
                    } else if (targetState == SettingsMenuPage.MAIN && initialState != SettingsMenuPage.MAIN) {
                        (slideInHorizontally(
                            animationSpec = tween(dur),
                            initialOffsetX = { -it }
                        ) + fadeIn(tween(dur))).togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(dur),
                                targetOffsetX = { it }
                            ) + fadeOut(tween(dur - 30))
                        ).using(SizeTransform(clip = true))
                    } else {
                        fadeIn(tween(dur)).togetherWith(fadeOut(tween(dur - 30)))
                            .using(SizeTransform(clip = true))
                    }
                }
            ) { page ->
                when (page) {
                    SettingsMenuPage.MAIN -> {
                        if (isLandscape) {
                            MizukiDesktopSettingsMainPage(
                                uiState = uiState,
                                servers = servers,
                                audioTracks = audioTracks,
                                selectedAudioTrack = selectedAudioTrack,
                                selectedSubtitleTrack = selectedSubtitleTrack,
                                subtitleTracks = subtitleTracks,
                                enhancementsSupported = enhancementsSupported,
                                currentLang = currentLang,
                                showAudioLangSelector = showAudioLangSelector,
                                onAudioLangSelected = onAudioLangSelected,
                                onNavigate = { currentPage = it },
                                onPlayExternal = onPlayExternal,
                                onReset = {
                                    onPlayerEnhancementsChanged(PlayerEnhancementSettings.DEFAULT)
                                    onPlayerUtilitiesChanged(PlayerUtilitySettings.DEFAULT)
                                },
                                onDismiss = onDismiss,
                            )
                        } else {
                            MizukiSettingsMainPage(
                                uiState = uiState,
                                servers = servers,
                                audioTracks = audioTracks,
                                selectedAudioTrack = selectedAudioTrack,
                                selectedSubtitleTrack = selectedSubtitleTrack,
                                subtitleTracks = subtitleTracks,
                                enhancementsSupported = enhancementsSupported,
                                currentLang = currentLang,
                                showAudioLangSelector = showAudioLangSelector,
                                onAudioLangSelected = onAudioLangSelected,
                                firstFocus = pageFirstFocus,
                                onNavigate = { currentPage = it },
                                onAutoPlayToggle = onAutoPlayToggle,
                                onPlayExternal = onPlayExternal,
                                onDismiss = onDismiss,
                            )
                        }
                    }

                    SettingsMenuPage.MORE -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "More Settings",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                if (enhancementsSupported) {
                                    val activeShader = ShaderPreset.fromId(uiState.playerEnhancements.shaderPreset)
                                    SettingsMenuItem(
                                        icon = { Icon(Icons.Default.AutoFixHigh, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                        title = "Video Enhancements",
                                        subtitle = activeShader.label,
                                        onClick = { currentPage = SettingsMenuPage.ENHANCEMENTS },
                                    )
                                    SettingsMenuItem(
                                        icon = { Icon(Icons.Default.Build, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                        title = "Player Utilities",
                                        subtitle = "Sync, Subtitle Style, Sleep timer",
                                        onClick = { currentPage = SettingsMenuPage.UTILITIES },
                                    )
                                }
                                onReportPlayback?.let { report ->
                                    SettingsMenuItem(
                                        icon = { Icon(Icons.Default.BugReport, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                        title = "Report a playback problem",
                                        subtitle = "Copy or send a sanitized diagnostics report",
                                        onClick = report,
                                    )
                                }
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.TouchApp, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                    title = "Double-tap seek",
                                    subtitle = "${uiState.playerUtilities.doubleTapSeekSeconds} seconds",
                                    onClick = { currentPage = SettingsMenuPage.SEEK_DURATION },
                                )
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.Bedtime, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                    title = "Sleep timer",
                                    subtitle = when {
                                        uiState.sleepAfterEpisode -> "End of episode"
                                        uiState.sleepTimerMinutes != null -> "${uiState.sleepTimerMinutes} minutes"
                                        else -> "Off"
                                    },
                                    onClick = { currentPage = SettingsMenuPage.SLEEP_TIMER },
                                )
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.PhotoCamera, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                    title = "Screenshot",
                                    subtitle = "Video + subtitles",
                                    onClick = {
                                        onScreenshot()
                                        onDismiss()
                                    },
                                )
                                if (onPlayExternal != null) {
                                    SettingsMenuItem(
                                        icon = { Icon(Icons.Default.PlayArrow, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                                        title = "Open in external player",
                                        subtitle = "VLC, MPV, Just Player",
                                        onClick = { onPlayExternal(); onDismiss() },
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.SERVER -> {
                        val wantDub = when (uiState.targetLang?.lowercase()) {
                            "dub" -> true
                            "sub" -> false
                            else -> uiState.defaultLang
                        }
                        val langServers = servers.filter { s ->
                            if (s.id.equals(com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_ID, ignoreCase = true)) {
                                true
                            } else if (wantDub) {
                                com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(s.id) ||
                                    s.type == "dub"
                            } else {
                                !com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(s.id) &&
                                    s.type != "dub"
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Server",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(langServers) { server ->
                                    val isAuto = server.id.equals(
                                        com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_ID,
                                        ignoreCase = true,
                                    )
                                    val selected = if (isAuto) {
                                        uiState.autoServerMode
                                    } else {
                                        !uiState.autoServerMode &&
                                            server.id.equals(uiState.currentServer, ignoreCase = true)
                                    }
                                    SubMenuItem(
                                        // Language (Sub/Dub) is shown separately — keep server names clean.
                                        title = if (isAuto) "Auto" else server.baseDisplayName,
                                        isSelected = selected,
                                        focusRequester = if (server.id == langServers.firstOrNull()?.id) pageFirstFocus else null,
                                        onClick = { onServerSelected(server.id); onDismiss() }
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.QUALITY -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Quality",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(uiState.availableQualities) { (quality, _) ->
                                    SubMenuItem(
                                        title = quality,
                                        isSelected = quality == uiState.currentQuality,
                                        focusRequester = if (quality == uiState.availableQualities.firstOrNull()?.first) pageFirstFocus else null,
                                        onClick = { onQualitySelected(quality); onDismiss() }
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.AUDIO -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Audio Track",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                // Language switch — same action as the DUB/SUB pill on the episode
                                // line, so dual-audio streams (flix) are switchable without leaving
                                // the player. The switch reloads the stream, hence full dismiss.
                                if (showAudioLangSelector && onAudioLangSelected != null) {
                                    item(key = "lang-jp") {
                                        SubMenuItem(
                                            title = "Japanese",
                                            isSelected = !currentLang.equals("dub", true),
                                            focusRequester = pageFirstFocus,
                                            onClick = {
                                                if (!currentLang.equals("dub", true)) {
                                                    currentPage = SettingsMenuPage.MAIN
                                                } else {
                                                    onAudioLangSelected("sub")
                                                    onDismiss()
                                                }
                                            },
                                        )
                                    }
                                    item(key = "lang-en") {
                                        SubMenuItem(
                                            title = "English",
                                            isSelected = currentLang.equals("dub", true),
                                            onClick = {
                                                if (currentLang.equals("dub", true)) {
                                                    currentPage = SettingsMenuPage.MAIN
                                                } else {
                                                    onAudioLangSelected("dub")
                                                    onDismiss()
                                                }
                                            },
                                        )
                                    }
                                }
                                items(audioTracks) { (id, label) ->
                                    SubMenuItem(
                                        title = label,
                                        isSelected = id == selectedAudioTrack ||
                                            (selectedAudioTrack == null && id == audioTracks.firstOrNull()?.first),
                                        focusRequester = if (id == audioTracks.firstOrNull()?.first &&
                                            !(showAudioLangSelector && onAudioLangSelected != null)
                                        ) pageFirstFocus else null,
                                        onClick = {
                                            // Stay in settings — only change track (no full dismiss stutter).
                                            onAudioTrackSelected(id)
                                            currentPage = SettingsMenuPage.MAIN
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.SPEED -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            PlaybackSpeedSettingsPage(
                                currentSpeed = uiState.playbackSpeed,
                                onSpeedSelected = onSpeedSelected,
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                                firstFocusRequester = pageFirstFocus,
                            )
                        }
                    }

                    SettingsMenuPage.SCALE -> {
                        val modes = listOf("Fit" to "Screen fit", "Zoom" to "Screen fill", "Stretch" to "Stretch")
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Screen mode",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(modes) { (mode, label) ->
                                    SubMenuItem(
                                        title = label,
                                        isSelected = mode == uiState.videoScaleMode,
                                        focusRequester = if (mode == modes.first().first) pageFirstFocus else null,
                                        onClick = { onVideoScaleModeSelected(mode); onDismiss() }
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.SUBTITLES -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Captions",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Size",
                                                color = Color.White,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text("${uiState.subtitleSize}%", color = Color.Gray, fontSize = 14.sp)
                                        }
                                        val subtitleSizeInteractionSource = remember { MutableInteractionSource() }
                                        val isDraggingSubtitleSize by subtitleSizeInteractionSource.collectIsDraggedAsState()
                                        LaunchedEffect(isDraggingSubtitleSize) {
                                            isSubtitleSizeDragging = isDraggingSubtitleSize
                                        }

                                        if (!isAndroidTvPlatform) {
                                            Slider(
                                                value = uiState.subtitleSize.toFloat(),
                                                onValueChange = { onSubtitleSizeSelected(it.toInt()) },
                                                valueRange = 60f..200f,
                                                steps = 13,
                                                interactionSource = subtitleSizeInteractionSource,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color.White,
                                                    activeTrackColor = MizukiPlayerTokens.Amber,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            // TV: size row is focusable; ← → steps 10%.
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .onPreviewKeyEvent { event ->
                                                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                                        when (event.key) {
                                                            Key.DirectionLeft -> {
                                                                 onSubtitleSizeSelected((uiState.subtitleSize - 10).coerceIn(60, 200))
                                                                true
                                                            }
                                                            Key.DirectionRight -> {
                                                                onSubtitleSizeSelected((uiState.subtitleSize + 10).coerceIn(60, 200))
                                                                true
                                                            }
                                                            else -> false
                                                        }
                                                    }
                                                    .tvFocusableClick(
                                                        shape = RoundedCornerShape(SettingsRowRadius),
                                                        focusRequester = pageFirstFocus,
                                                        scaleOnFocus = 1.02f,
                                                        onClick = {},
                                                    )
                                                    .padding(vertical = 8.dp),
                                            ) {
                                                Text(
                                                    "Size  ${uiState.subtitleSize}%  ·  ← →",
                                                    color = SettingsSecondary,
                                                    fontSize = 13.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                                item {
                                    SubMenuItem(
                                        title = "Off",
                                        isSelected = uiState.subtitlesDisabled ||
                                            (uiState.currentSubtitleUrl == null && selectedSubtitleTrack == null),
                                        onClick = {
                                            onSubtitleSelected(null)
                                            onSubtitleTrackSelected(null)
                                            onDismiss()
                                        }
                                    )
                                }
                                // Softsubs from scrape/offline/external always listed by real language name.
                                if (uiState.availableSubtitles.isNotEmpty()) {
                                    items(uiState.availableSubtitles) { subData ->
                                        val url = subData.url
                                        val label = subData.displayLabel
                                        Column {
                                            SubMenuItem(
                                                title = label,
                                                isSelected = !uiState.subtitlesDisabled && url == uiState.currentSubtitleUrl,
                                                onClick = {
                                                    onSubtitleSelected(url)
                                                    onDismiss()
                                                }
                                            )
                                            if (subData.isOnline && onDownloadSubtitle != null && !url.isNullOrBlank()) {
                                                Text(
                                                    "Download then use",
                                                    color = MizukiPlayerTokens.Amber,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier
                                                        .padding(start = 20.dp, bottom = 8.dp)
                                                        .clickable {
                                                            onDownloadSubtitle.invoke(url)
                                                        },
                                                )
                                            }
                                        }
                                    }
                                } else if (subtitleTracks.isNotEmpty()) {
                                    // Container / HLS-only tracks when no API softsub list exists.
                                    items(subtitleTracks) { (id, label) ->
                                        SubMenuItem(
                                            title = label,
                                            isSelected = id == selectedSubtitleTrack,
                                            onClick = { onSubtitleTrackSelected(id); onDismiss() }
                                        )
                                    }
                                }
                                if (onAddExternalSubtitle != null) {
                                    item {
                                        SubMenuItem(
                                            title = "Add external subtitle…",
                                            isSelected = false,
                                            onClick = {
                                                onAddExternalSubtitle.invoke()
                                            }
                                        )
                                    }
                                }
                                item {
                                    CompactCaptionSettingsRow(
                                        onAppearance = {
                                            subtitleToolsParent = SettingsMenuPage.SUBTITLES
                                            currentPage = SettingsMenuPage.SUBTITLE_STYLE
                                        },
                                        onTiming = {
                                            subtitleToolsParent = SettingsMenuPage.SUBTITLES
                                            currentPage = SettingsMenuPage.AV_SYNC
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.WATCHLIST -> {
                        val folders = listOf("Watching", "On Hold", "Plan To Watch", "Dropped", "Completed", "Remove")
                        val currentFolder = uiState.episodeData?.folder
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Watchlist",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(folders) { folder ->
                                    SubMenuItem(
                                        title = folder,
                                        isSelected = if (folder == "Remove") uiState.episodeData?.folder == null else folder == currentFolder,
                                        focusRequester = if (folder == folders.first()) pageFirstFocus else null,
                                        onClick = { onWatchlistStatusSelected(folder); onDismiss() }
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.AUTOPLAY -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Playback settings",
                                onBack = { currentPage = SettingsMenuPage.MAIN },
                                onClose = onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                item {
                                    ToggleMenuItem(
                                        icon = {
                                            Icon(
                                                Icons.Default.PlayCircleFilled,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        },
                                        title = "Auto Play",
                                        isChecked = uiState.autoPlay,
                                        onToggle = { onAutoPlayToggle(it) },
                                        focusRequester = pageFirstFocus,
                                    )
                                }
                                item {
                                    ToggleMenuItem(
                                        icon = {
                                            Icon(
                                                Icons.Default.SkipNext,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        },
                                        title = "Auto next",
                                        isChecked = uiState.autoNext,
                                        onToggle = { onAutoNextToggle(it) }
                                    )
                                }
                                item {
                                    ToggleMenuItem(
                                        icon = {
                                            Icon(
                                                Icons.Default.FastForward,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        },
                                        title = "Skip intro",
                                        isChecked = uiState.autoSkipIntro,
                                        onToggle = { onAutoSkipIntroToggle(it) }
                                    )
                                }
                                item {
                                    ToggleMenuItem(
                                        icon = {
                                            Icon(
                                                Icons.Default.FastForward,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        },
                                        title = "Skip outro",
                                        isChecked = uiState.autoSkipOutro,
                                        onToggle = { onAutoSkipOutroToggle(it) }
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.ENHANCEMENTS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Enhancements",
                                { currentPage = SettingsMenuPage.MAIN },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                val shader = ShaderPreset.fromId(uiState.playerEnhancements.shaderPreset)
                                SettingsMenuItem(
                                    icon = {
                                        Icon(
                                            Icons.Default.Visibility,
                                            null,
                                            tint = SettingsIcon,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    title = "Shaders",
                                    subtitle = if (shader == ShaderPreset.OFF) "Off" else shader.label
                                        .removePrefix("Anime4K: ")
                                        .take(22),
                                    focusRequester = pageFirstFocus,
                                    onClick = { currentPage = SettingsMenuPage.SHADERS },
                                )
                                SettingsMenuItem(
                                    icon = {
                                        Icon(
                                            Icons.Default.Palette,
                                            null,
                                            tint = SettingsIcon,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    title = "Color presets",
                                    subtitle = ColorPreset.fromId(uiState.playerEnhancements.colorPreset).label,
                                    onClick = { currentPage = SettingsMenuPage.COLOR_PRESETS },
                                )
                                SettingsMenuItem(
                                    icon = {
                                        Icon(
                                            Icons.Default.Tune,
                                            null,
                                            tint = SettingsIcon,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    title = "Visual",
                                    subtitle = "Brightness · contrast",
                                    onClick = { currentPage = SettingsMenuPage.VISUAL },
                                )
                                SettingsMenuItem(
                                    icon = {
                                        Icon(
                                            Icons.Default.SettingsSuggest,
                                            null,
                                            tint = SettingsIcon,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    title = "Advanced",
                                    subtitle = "Rendering",
                                    onClick = { currentPage = SettingsMenuPage.ADVANCED },
                                )
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    onClick = { onPlayerEnhancementsChanged(PlayerEnhancementSettings.DEFAULT) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = SettingsSecondary,
                                    ),
                                ) {
                                    Icon(Icons.Default.RestartAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset enhancements", fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    SettingsMenuPage.SHADERS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Anime4K shaders",
                                { currentPage = SettingsMenuPage.ENHANCEMENTS },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(ShaderPreset.entries) { preset ->
                                    val isFirst = preset == ShaderPreset.entries.first()
                                    SubMenuItem(
                                        title = "${preset.label}  •  ${preset.cost.label}",
                                        isSelected = preset.id == uiState.playerEnhancements.shaderPreset,
                                        focusRequester = if (isFirst) pageFirstFocus else null,
                                        onClick = {
                                            if (preset.cost == ShaderCost.HEAVY || preset.cost == ShaderCost.VERY_HEAVY) {
                                                pendingHeavyShader = preset
                                            } else {
                                                onPlayerEnhancementsChanged(
                                                    uiState.playerEnhancements.copy(shaderPreset = preset.id),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.COLOR_PRESETS -> {
                        val colorEntries = ColorPreset.entries.filter { it != ColorPreset.CUSTOM }
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Color presets",
                                { currentPage = SettingsMenuPage.ENHANCEMENTS },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(colorEntries) { preset ->
                                    SubMenuItem(
                                        title = preset.label,
                                        isSelected = preset.id == uiState.playerEnhancements.colorPreset,
                                        focusRequester = if (preset == colorEntries.first()) pageFirstFocus else null,
                                        onClick = {
                                            onPlayerEnhancementsChanged(
                                                uiState.playerEnhancements.withColorPreset(
                                                    preset
                                                )
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.VISUAL -> {
                        val value = uiState.playerEnhancements
                        if (isDesktopPlatform) {
                            MizukiDesktopVisualSettings(
                                value = value,
                                onValueChanged = onPlayerEnhancementsChanged,
                                onBack = { currentPage = SettingsMenuPage.ENHANCEMENTS },
                                onPresets = { currentPage = SettingsMenuPage.COLOR_PRESETS },
                                onDone = onDismiss,
                            )
                        } else Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Visual",
                                { currentPage = SettingsMenuPage.ENHANCEMENTS },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 4.dp),
                            ) {
                                EnhancementSlider(
                                    "Brightness",
                                    value.brightness,
                                    focusRequester = pageFirstFocus,
                                ) {
                                    onPlayerEnhancementsChanged(
                                        value.copy(
                                            brightness = it,
                                            colorPreset = ColorPreset.CUSTOM.id
                                        )
                                    )
                                }
                                EnhancementSlider("Contrast", value.contrast) {
                                    onPlayerEnhancementsChanged(
                                        value.copy(
                                            contrast = it,
                                            colorPreset = ColorPreset.CUSTOM.id
                                        )
                                    )
                                }
                                EnhancementSlider("Saturation", value.saturation) {
                                    onPlayerEnhancementsChanged(
                                        value.copy(
                                            saturation = it,
                                            colorPreset = ColorPreset.CUSTOM.id
                                        )
                                    )
                                }
                                EnhancementSlider("Gamma", value.gamma) {
                                    onPlayerEnhancementsChanged(
                                        value.copy(
                                            gamma = it,
                                            colorPreset = ColorPreset.CUSTOM.id
                                        )
                                    )
                                }
                                EnhancementSlider("Hue", value.hue) {
                                    onPlayerEnhancementsChanged(
                                        value.copy(
                                            hue = it,
                                            colorPreset = ColorPreset.CUSTOM.id
                                        )
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.ADVANCED -> {
                        val value = uiState.playerEnhancements
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Advanced",
                                { currentPage = SettingsMenuPage.ENHANCEMENTS },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                EnhancementToggle(
                                    "Debanding",
                                    value.deband,
                                    focusRequester = pageFirstFocus,
                                ) {
                                    onPlayerEnhancementsChanged(value.copy(deband = it))
                                }
                                EnhancementChoice(
                                    "Interpolation mode",
                                    value.interpolationMode,
                                    mapOf(
                                        "off" to "Off",
                                        "auto" to "Auto",
                                        "60" to "60fps",
                                        "90" to "90fps",
                                        "120" to "120fps",
                                    ),
                                ) { onPlayerEnhancementsChanged(value.copy(interpolationMode = it)) }
                                if (value.interpolationMode != "off") {
                                    EnhancementChoice(
                                        "Interpolation quality",
                                        value.interpolationQuality,
                                        mapOf(
                                            "oversample" to "Fast",
                                            "mitchell" to "Balanced",
                                            "spline36" to "Quality",
                                            "ginseng" to "Best",
                                        ),
                                    ) { onPlayerEnhancementsChanged(value.copy(interpolationQuality = it)) }
                                }
                                if (value.interpolationMode == "auto") {
                                    Text(
                                        "Uses extra GPU — recommended for powerful devices",
                                        color = Color.Gray,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                                    )
                                }
                                if (value.interpolationMode != "off" && value.interpolationMode != "auto") {
                                    Text(
                                        "Explicit FPS targets are heavy — use Auto on mobile",
                                        color = Color.Gray,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                                    )
                                }
                                EnhancementToggle("Temporal dithering", value.temporalDither) {
                                    onPlayerEnhancementsChanged(value.copy(temporalDither = it))
                                }
                                EnhancementChoice("Upscaling", value.scale, PlayerEnhancementOptions.scalers) {
                                    onPlayerEnhancementsChanged(value.copy(scale = it))
                                }
                                EnhancementChoice("Chroma scaling", value.cscale, PlayerEnhancementOptions.scalers) {
                                    onPlayerEnhancementsChanged(value.copy(cscale = it))
                                }
                                EnhancementChoice("Downscaling", value.dscale, PlayerEnhancementOptions.downscalers) {
                                    onPlayerEnhancementsChanged(value.copy(dscale = it))
                                }
                                EnhancementChoice(
                                    "Dither depth",
                                    value.ditherDepth,
                                    PlayerEnhancementOptions.ditherDepths
                                ) {
                                    onPlayerEnhancementsChanged(value.copy(ditherDepth = it))
                                }
                                EnhancementChoice(
                                    "Tone mapping",
                                    value.toneMapping,
                                    PlayerEnhancementOptions.toneMappings
                                ) {
                                    onPlayerEnhancementsChanged(value.copy(toneMapping = it))
                                }
                                EnhancementChoice(
                                    "Video sync",
                                    value.videoSync,
                                    PlayerEnhancementOptions.videoSyncModes
                                ) {
                                    onPlayerEnhancementsChanged(value.copy(videoSync = it))
                                }
                                EnhancementChoice("Decoder", value.decoder, PlayerEnhancementOptions.decoders) {
                                    onPlayerEnhancementsChanged(value.copy(decoder = it))
                                }
                            }
                        }
                    }

                    SettingsMenuPage.UTILITIES -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Player utilities",
                                { currentPage = SettingsMenuPage.MAIN },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.Sync, null, tint = Color.White) },
                                    title = "Audio & subtitle sync",
                                    subtitle = "${signedDelay(uiState.playerUtilities.subtitleDelaySeconds)}s",
                                    focusRequester = pageFirstFocus,
                                    onClick = {
                                        subtitleToolsParent = SettingsMenuPage.UTILITIES
                                        currentPage = SettingsMenuPage.AV_SYNC
                                    },
                                )
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.Subtitles, null, tint = Color.White) },
                                    title = "Subtitle style",
                                    subtitle = uiState.playerUtilities.subtitleFont,
                                    onClick = {
                                        subtitleToolsParent = SettingsMenuPage.UTILITIES
                                        currentPage = SettingsMenuPage.SUBTITLE_STYLE
                                    },
                                )
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.TouchApp, null, tint = Color.White) },
                                    title = "Double-tap seek",
                                    subtitle = "${uiState.playerUtilities.doubleTapSeekSeconds} seconds",
                                    onClick = { currentPage = SettingsMenuPage.SEEK_DURATION },
                                )
                                EnhancementChoice(
                                    label = "Playback buffer",
                                    selected = PlayerUtilitySettings.bufferLabel(
                                        uiState.playerUtilities.playbackBufferMb,
                                    ),
                                    values = PlayerUtilitySettings.bufferSizesMb.map(
                                        PlayerUtilitySettings::bufferLabel,
                                    ),
                                ) { label ->
                                    val size = PlayerUtilitySettings.bufferSizesMb.first {
                                        PlayerUtilitySettings.bufferLabel(it) == label
                                    }
                                    onPlayerUtilitiesChanged(
                                        uiState.playerUtilities.copy(playbackBufferMb = size),
                                    )
                                }
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.Bedtime, null, tint = Color.White) },
                                    title = "Sleep timer",
                                    subtitle = when {
                                        uiState.sleepAfterEpisode -> "End of episode"
                                        uiState.sleepTimerMinutes != null -> "${uiState.sleepTimerMinutes} minutes"
                                        else -> "Off"
                                    },
                                    onClick = { currentPage = SettingsMenuPage.SLEEP_TIMER },
                                )
                                SettingsMenuItem(
                                    icon = { Icon(Icons.Default.PhotoCamera, null, tint = Color.White) },
                                    title = "Screenshot",
                                    subtitle = "Video + subtitles",
                                    onClick = {
                                        onScreenshot()
                                        onDismiss()
                                    },
                                )
                                TextButton(
                                    onClick = { onPlayerUtilitiesChanged(PlayerUtilitySettings.DEFAULT) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) {
                                    Icon(Icons.Default.RestartAlt, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Reset player utilities")
                                }
                            }
                        }
                    }

                    SettingsMenuPage.AV_SYNC -> {
                        val value = uiState.playerUtilities
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Audio & subtitle sync",
                                { currentPage = subtitleToolsParent },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp),
                            ) {
                                UtilityDelaySlider("Subtitle delay", value.subtitleDelaySeconds) {
                                    onPlayerUtilitiesChanged(value.copy(subtitleDelaySeconds = it))
                                }
                                UtilityDelaySlider(
                                    "Audio delay",
                                    value.audioDelaySeconds,
                                    enabled = !uiState.isCasting,
                                    disabledNote = "Not available while casting",
                                ) {
                                    onPlayerUtilitiesChanged(value.copy(audioDelaySeconds = it))
                                }
                                Text(
                                    "Positive values delay the track; negative values play it earlier.",
                                    color = Color.Gray,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }

                    SettingsMenuPage.SUBTITLE_STYLE -> {
                        val value = uiState.playerUtilities
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Subtitle appearance",
                                { currentPage = subtitleToolsParent },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            Column(
                                modifier = settingsPageBody()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                SubtitleStylePreview(value)
                                EnhancementChoice(
                                    "Font",
                                    value.subtitleFont,
                                    PlayerUtilitySettings.fonts,
                                    focusRequester = pageFirstFocus,
                                ) {
                                    onPlayerUtilitiesChanged(value.copy(subtitleFont = it))
                                }
                                EnhancementChoice(
                                    "Horizontal alignment",
                                    value.subtitleHorizontalAlignment,
                                    mapOf("left" to "Left", "center" to "Center", "right" to "Right"),
                                ) { onPlayerUtilitiesChanged(value.copy(subtitleHorizontalAlignment = it)) }
                                EnhancementToggle("Bold text", value.subtitleBold) {
                                    onPlayerUtilitiesChanged(value.copy(subtitleBold = it))
                                }
                                UtilityIntSlider("Line spacing", value.subtitleLineSpacing, 0..20, suffix = " px") {
                                    onPlayerUtilitiesChanged(value.copy(subtitleLineSpacing = it))
                                }
                                UtilityIntSlider("Maximum text width", value.subtitleMaxWidthPercent, 50..100, 5, "%") {
                                    onPlayerUtilitiesChanged(value.copy(subtitleMaxWidthPercent = it))
                                }
                                EnhancementChoice(
                                    "Background mode",
                                    value.subtitleBackgroundMode,
                                    mapOf("none" to "None", "outline" to "Outline", "box" to "Box"),
                                ) { onPlayerUtilitiesChanged(value.copy(subtitleBackgroundMode = it)) }
                                EnhancementChoice(
                                    "Shadow",
                                    value.subtitleShadow,
                                    mapOf("off" to "Off", "soft" to "Soft", "strong" to "Strong"),
                                ) { onPlayerUtilitiesChanged(value.copy(subtitleShadow = it)) }
                                EnhancementChoice(
                                    "Text color",
                                    value.subtitleColor,
                                    PlayerUtilitySettings.colors.toMap(),
                                ) { onPlayerUtilitiesChanged(value.copy(subtitleColor = it)) }
                                EnhancementChoice(
                                    "Outline color",
                                    value.subtitleOutlineColor,
                                    PlayerUtilitySettings.colors.toMap(),
                                ) { onPlayerUtilitiesChanged(value.copy(subtitleOutlineColor = it)) }
                                EnhancementChoice(
                                    "Background color",
                                    value.subtitleBackgroundColor,
                                    PlayerUtilitySettings.colors.toMap(),
                                ) { onPlayerUtilitiesChanged(value.copy(subtitleBackgroundColor = it)) }
                                UtilityIntSlider("Outline width", value.subtitleOutlineWidth, 0..10) {
                                    onPlayerUtilitiesChanged(value.copy(subtitleOutlineWidth = it))
                                }
                                UtilityIntSlider("Text opacity", value.subtitleOpacity, 10..100, suffix = "%") {
                                    onPlayerUtilitiesChanged(value.copy(subtitleOpacity = it))
                                }
                                UtilityIntSlider("Background opacity", value.subtitleBackgroundOpacity, 0..100, suffix = "%") {
                                    onPlayerUtilitiesChanged(value.copy(subtitleBackgroundOpacity = it))
                                }
                                UtilityIntSlider("Vertical position from bottom", value.subtitleBottomMargin, 0..25, suffix = "%") {
                                    onPlayerUtilitiesChanged(value.copy(subtitleBottomMargin = it))
                                }
                                TextButton(
                                    onClick = { onPlayerUtilitiesChanged(value.resetSubtitleAppearance()) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 44.dp),
                                ) {
                                    Icon(Icons.Default.RestartAlt, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Reset subtitle appearance")
                                }
                            }
                        }
                    }

                    SettingsMenuPage.SLEEP_TIMER -> {
                        val timers = listOf<Int?>(null, 15, 30, 45, 60, 90)
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Sleep timer",
                                { currentPage = SettingsMenuPage.UTILITIES },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(timers) { minutes ->
                                    SubMenuItem(
                                        title = minutes?.let { "$it minutes" } ?: "Off",
                                        isSelected = !uiState.sleepAfterEpisode && uiState.sleepTimerMinutes == minutes,
                                        focusRequester = if (minutes == timers.first()) pageFirstFocus else null,
                                        onClick = {
                                            onSleepTimerChanged(minutes)
                                            onDismiss()
                                        },
                                    )
                                }
                                item {
                                    SubMenuItem(
                                        title = "End of episode",
                                        isSelected = uiState.sleepAfterEpisode,
                                        onClick = {
                                            onSleepAfterEpisodeChanged(true)
                                            onDismiss()
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SettingsMenuPage.SEEK_DURATION -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SubMenuHeader(
                                "Double-tap seek",
                                { currentPage = SettingsMenuPage.UTILITIES },
                                onDismiss,
                                backFocusRequester = headerBackFocus,
                            )
                            LazyColumn(modifier = settingsPageBody()) {
                                items(PlayerUtilitySettings.seekDurations) { seconds ->
                                    SubMenuItem(
                                        title = "$seconds seconds",
                                        isSelected = seconds == uiState.playerUtilities.doubleTapSeekSeconds,
                                        focusRequester = if (seconds == PlayerUtilitySettings.seekDurations.first()) {
                                            pageFirstFocus
                                        } else null,
                                        onClick = {
                                            onPlayerUtilitiesChanged(
                                                uiState.playerUtilities.copy(doubleTapSeekSeconds = seconds),
                                            )
                                        },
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
private fun MizukiDesktopVisualSettings(
    value: PlayerEnhancementSettings,
    onValueChanged: (PlayerEnhancementSettings) -> Unit,
    onBack: () -> Unit,
    onPresets: () -> Unit,
    onDone: () -> Unit,
) {
    fun update(transform: PlayerEnhancementSettings.() -> PlayerEnhancementSettings) {
        onValueChanged(value.transform().copy(colorPreset = ColorPreset.CUSTOM.id))
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(7.dp))
                Text("Enhancements", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Visual Tuning", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Custom color profile", color = SettingsSecondary, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onDone,
                modifier = Modifier
                    .size(44.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.13f), androidx.compose.foundation.shape.CircleShape),
            ) { Icon(Icons.Default.Close, "Close settings", tint = Color.White, modifier = Modifier.size(19.dp)) }
        }

        Spacer(Modifier.height(18.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DesktopSettingsSectionLabel("LIGHT & DETAIL")
                DesktopVisualSlider("Brightness", value.brightness) { newValue -> update { copy(brightness = newValue) } }
                DesktopVisualSlider("Contrast", value.contrast) { newValue -> update { copy(contrast = newValue) } }
                DesktopVisualSlider("Gamma", value.gamma) { newValue -> update { copy(gamma = newValue) } }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.10f)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DesktopSettingsSectionLabel("COLOR")
                DesktopVisualSlider("Saturation", value.saturation) { newValue -> update { copy(saturation = newValue) } }
                DesktopVisualSlider("Hue", value.hue) { newValue -> update { copy(hue = newValue) } }
                Spacer(Modifier.height(4.dp))
                SettingsMenuItem(
                    icon = { Icon(Icons.Default.Palette, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                    title = "Color presets",
                    subtitle = ColorPreset.fromId(value.colorPreset).label,
                    onClick = onPresets,
                )
                Text(
                    "Use presets for a quick baseline, then fine-tune each value. Zero keeps the source unchanged.",
                    color = SettingsSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onValueChanged(PlayerEnhancementSettings.DEFAULT) },
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Icon(Icons.Default.RestartAlt, null, tint = SettingsSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset visual settings", color = SettingsSecondary)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onDone,
                modifier = Modifier.width(190.dp).height(46.dp),
                colors = ButtonDefaults.buttonColors(Color.White.copy(alpha = 0.17f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            ) { Text("Done", color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun DesktopVisualSlider(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (value > 0) "+$value" else value.toString(),
                color = if (value == 0) SettingsSecondary else MizukiPlayerTokens.AmberSoft,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = -100f..100f,
            modifier = Modifier.fillMaxWidth().height(34.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MizukiPlayerTokens.Amber,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
    }
}

/**
 * Nested settings consume available height cleanly without artificial small caps.
 */
private fun ColumnScope.settingsPageBody(phoneMaxHeight: Dp? = null): Modifier =
    Modifier
        .weight(1f, fill = false)
        .fillMaxWidth()

@Composable
private fun MizukiDesktopSettingsMainPage(
    uiState: WatchUiState,
    servers: List<com.r3ap3redit.anisurgex.data.models.ServerInfo>,
    audioTracks: List<Pair<Int, String>>,
    selectedAudioTrack: Int?,
    selectedSubtitleTrack: Int?,
    subtitleTracks: List<Pair<Int, String>>,
    enhancementsSupported: Boolean,
    currentLang: String = "sub",
    showAudioLangSelector: Boolean = false,
    onAudioLangSelected: ((String) -> Unit)? = null,
    onNavigate: (SettingsMenuPage) -> Unit,
    onPlayExternal: (() -> Unit)?,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val serverLabel = if (uiState.autoServerMode) {
        "Auto"
    } else {
        servers.firstOrNull { it.id.equals(uiState.currentServer, ignoreCase = true) }
            ?.let { it.baseDisplayName }
            ?: uiState.currentServer.ifBlank { "Auto" }
    }
    val captionLabel = when {
        uiState.subtitlesDisabled -> "Off"
        uiState.currentSubtitleUrl != null -> uiState.availableSubtitles
            .firstOrNull { it.url == uiState.currentSubtitleUrl }
            ?.let { it.title ?: it.resolvedLang }
            ?: "On"
        selectedSubtitleTrack != null -> subtitleTracks
            .firstOrNull { it.first == selectedSubtitleTrack }?.second ?: "On"
        else -> "Off"
    }
    val autoplayOn = uiState.autoPlay || uiState.autoNext || uiState.autoSkipIntro || uiState.autoSkipOutro
    val audioLabel = when {
        showAudioLangSelector -> if (currentLang.equals("dub", true)) "English" else "Japanese"
        else -> audioTracks.firstOrNull { it.first == selectedAudioTrack }?.second
            ?: audioTracks.firstOrNull()?.second
            ?: "Default"
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Playback Settings", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Episode ${uiState.currentEpisodeNumber}",
                    color = SettingsSecondary,
                    fontSize = 11.5.sp,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), androidx.compose.foundation.shape.CircleShape),
            ) {
                Icon(Icons.Default.Close, "Close settings", tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.weight(1f)) {
                DesktopSettingsSectionLabel("STREAM")
                SettingsMenuItem(
                    icon = { Icon(getServerIcon(), null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Source",
                    subtitle = serverLabel,
                    onClick = { onNavigate(SettingsMenuPage.SERVER) },
                )
                SettingsMenuItem(
                    icon = { Icon(getSignalIcon(), null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Quality",
                    subtitle = uiState.currentQuality.ifBlank { "Auto" },
                    subtitleColor = MizukiPlayerTokens.AmberSoft,
                    onClick = { onNavigate(SettingsMenuPage.QUALITY) },
                )
                if (audioTracks.isNotEmpty() || (showAudioLangSelector && onAudioLangSelected != null)) {
                    SettingsMenuItem(
                        icon = { Icon(getLanguagesIcon(), null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                        title = "Audio",
                        subtitle = audioLabel,
                        onClick = { onNavigate(SettingsMenuPage.AUDIO) },
                    )
                }
                SettingsMenuItem(
                    icon = { Icon(Icons.Default.PlayCircleFilled, null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Playback",
                    subtitle = if (autoplayOn) "Autoplay On" else "Autoplay Off",
                    onClick = { onNavigate(SettingsMenuPage.AUTOPLAY) },
                )
                SettingsMenuItem(
                    icon = { Icon(getClosedCaptionIcon(), null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Captions",
                    subtitle = captionLabel,
                    onClick = { onNavigate(SettingsMenuPage.SUBTITLES) },
                )
                if (onPlayExternal != null) {
                    SettingsMenuItem(
                        icon = { Icon(Icons.Default.PlayArrow, null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                        title = "Open in",
                        subtitle = "External player",
                        onClick = { onPlayExternal(); onDismiss() },
                    )
                }
            }

            Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.08f)))

            Column(Modifier.weight(1f)) {
                DesktopSettingsSectionLabel("VIEWING")
                SettingsMenuItem(
                    icon = { Icon(getGaugeIcon(), null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Speed",
                    subtitle = formatPlaybackSpeedLabel(uiState.playbackSpeed),
                    onClick = { onNavigate(SettingsMenuPage.SPEED) },
                )
                SettingsMenuItem(
                    icon = { Icon(Icons.Default.AspectRatio, null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Screen",
                    subtitle = when (uiState.videoScaleMode) { "Zoom" -> "Fill"; "Stretch" -> "Stretch"; else -> "Fit" },
                    onClick = { onNavigate(SettingsMenuPage.SCALE) },
                )
                if (enhancementsSupported) {
                    SettingsMenuItem(
                        icon = { Icon(Icons.Default.AutoFixHigh, null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                        title = "Enhancements",
                        subtitle = ShaderPreset.fromId(uiState.playerEnhancements.shaderPreset).label,
                        onClick = { onNavigate(SettingsMenuPage.ENHANCEMENTS) },
                    )
                }
                SettingsMenuItem(
                    icon = { Icon(Icons.Default.Timer, null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                    title = "Seek interval",
                    subtitle = "${uiState.playerUtilities.doubleTapSeekSeconds} seconds",
                    onClick = { onNavigate(SettingsMenuPage.SEEK_DURATION) },
                )
                if (uiState.episodeData != null) {
                    val isWatchlistAdded = uiState.episodeData.folder != null
                    SettingsMenuItem(
                        icon = {
                            Icon(
                                if (isWatchlistAdded) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                null,
                                tint = if (isWatchlistAdded) MizukiPlayerTokens.Amber else SettingsIcon,
                                modifier = Modifier.size(17.dp),
                            )
                        },
                        title = "Watchlist",
                        subtitle = if (isWatchlistAdded) "Added ✓" else "Not added",
                        subtitleColor = if (isWatchlistAdded) MizukiPlayerTokens.AmberSoft else SettingsSecondary,
                        onClick = { onNavigate(SettingsMenuPage.WATCHLIST) },
                    )
                } else {
                    SettingsMenuItem(
                        icon = { Icon(Icons.Default.Tune, null, tint = SettingsIcon, modifier = Modifier.size(17.dp)) },
                        title = "Player utilities",
                        subtitle = "Sync, subtitles, sleep timer",
                        onClick = { onNavigate(SettingsMenuPage.UTILITIES) },
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onReset,
                modifier = Modifier.heightIn(min = 34.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Default.RestartAlt, null, tint = SettingsSecondary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset", color = SettingsSecondary, fontSize = 12.5.sp)
            }
            TextButton(
                onClick = { onNavigate(SettingsMenuPage.MORE) },
                modifier = Modifier.heightIn(min = 34.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Default.MoreHoriz, null, tint = SettingsSecondary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("More settings", color = SettingsSecondary, fontSize = 12.5.sp)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onDismiss,
                modifier = Modifier.width(100.dp).height(34.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.18f),
                    contentColor = Color.White,
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            ) { Text("Done", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun DesktopSettingsSectionLabel(label: String) {
    Text(
        label,
        color = SettingsSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
    )
}

@Composable
private fun MizukiSettingsMainPage(
    uiState: WatchUiState,
    servers: List<com.r3ap3redit.anisurgex.data.models.ServerInfo>,
    audioTracks: List<Pair<Int, String>>,
    selectedAudioTrack: Int?,
    selectedSubtitleTrack: Int?,
    subtitleTracks: List<Pair<Int, String>>,
    enhancementsSupported: Boolean,
    currentLang: String = "sub",
    showAudioLangSelector: Boolean = false,
    onAudioLangSelected: ((String) -> Unit)? = null,
    firstFocus: FocusRequester,
    onNavigate: (SettingsMenuPage) -> Unit,
    onAutoPlayToggle: (Boolean) -> Unit,
    onPlayExternal: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val serverLabel = if (uiState.autoServerMode) {
        "Auto"
    } else {
        servers.firstOrNull { it.id.equals(uiState.currentServer, ignoreCase = true) }
            ?.let { it.baseDisplayName }
            ?: uiState.currentServer.ifBlank { "Auto" }
    }
    val captionLabel = when {
        uiState.subtitlesDisabled -> "Off"
        uiState.currentSubtitleUrl != null -> uiState.availableSubtitles
            .firstOrNull { it.url == uiState.currentSubtitleUrl }
            ?.let { it.title ?: it.resolvedLang }
            ?: "On"
        selectedSubtitleTrack != null -> subtitleTracks.firstOrNull { it.first == selectedSubtitleTrack }?.second ?: "On"
        else -> "Off"
    }
    val autoplayOn = uiState.autoPlay || uiState.autoNext || uiState.autoSkipIntro || uiState.autoSkipOutro
    val audioLabel = when {
        showAudioLangSelector -> if (currentLang.equals("dub", true)) "English" else "Japanese"
        else -> audioTracks.firstOrNull { it.first == selectedAudioTrack }?.second
            ?: audioTracks.firstOrNull()?.second
            ?: "Default"
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 12.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Playback Settings",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Episode ${uiState.currentEpisodeNumber}",
                    color = SettingsSecondary,
                    fontSize = 12.sp,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(40.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.12f),
                        androidx.compose.foundation.shape.CircleShape,
                    ),
            ) {
                Icon(Icons.Default.Close, "Close settings", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        if (servers.isNotEmpty()) {
            SettingsMenuItem(
                icon = { Icon(getServerIcon(), null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                title = "Source",
                subtitle = serverLabel,
                onClick = { onNavigate(SettingsMenuPage.SERVER) },
            )
        }

        SettingsMenuItem(
            icon = { Icon(getSignalIcon(), null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = "Quality",
            subtitle = "Auto · ${uiState.currentQuality.ifBlank { "Best" }}",
            subtitleColor = MizukiPlayerTokens.AmberSoft,
            focusRequester = firstFocus,
            onClick = { onNavigate(SettingsMenuPage.QUALITY) },
        )

        if (audioTracks.isNotEmpty() || (showAudioLangSelector && onAudioLangSelected != null)) {
            SettingsMenuItem(
                icon = { Icon(getLanguagesIcon(), null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                title = "Audio",
                subtitle = audioLabel,
                onClick = { onNavigate(SettingsMenuPage.AUDIO) },
            )
        }

        SettingsMenuItem(
            icon = { Icon(Icons.Default.PlayCircleFilled, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = "Playback",
            subtitle = if (autoplayOn) "Autoplay On" else "Autoplay Off",
            onClick = { onNavigate(SettingsMenuPage.AUTOPLAY) },
        )

        SettingsMenuItem(
            icon = { Icon(getClosedCaptionIcon(), null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = "Captions",
            subtitle = captionLabel,
            onClick = { onNavigate(SettingsMenuPage.SUBTITLES) },
        )

        SettingsMenuItem(
            icon = { Icon(getGaugeIcon(), null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = "Speed",
            subtitle = formatPlaybackSpeedLabel(uiState.playbackSpeed),
            onClick = { onNavigate(SettingsMenuPage.SPEED) },
        )

        SettingsMenuItem(
            icon = { Icon(Icons.Default.AspectRatio, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = "Screen",
            subtitle = when (uiState.videoScaleMode) { "Zoom" -> "Fill"; "Stretch" -> "Stretch"; else -> "Fit" },
            onClick = { onNavigate(SettingsMenuPage.SCALE) },
        )

        if (enhancementsSupported) {
            val activeShader = ShaderPreset.fromId(uiState.playerEnhancements.shaderPreset)
            SettingsMenuItem(
                icon = { Icon(Icons.Default.AutoFixHigh, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                title = "Enhancements",
                subtitle = activeShader.label,
                onClick = { onNavigate(SettingsMenuPage.ENHANCEMENTS) },
            )
            SettingsMenuItem(
                icon = { Icon(Icons.Default.Build, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                title = "Utilities",
                subtitle = "${uiState.playerUtilities.doubleTapSeekSeconds}s seek",
                onClick = { onNavigate(SettingsMenuPage.UTILITIES) },
            )
        }

        if (onPlayExternal != null) {
            SettingsMenuItem(
                icon = { Icon(Icons.Default.PlayArrow, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
                title = "Open in",
                subtitle = "External player",
                onClick = { onPlayExternal(); onDismiss() },
            )
        }

        SettingsMenuItem(
            icon = {
                Icon(
                    if (uiState.episodeData?.folder != null) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    null,
                    tint = if (uiState.episodeData?.folder != null) MizukiPlayerTokens.Amber else SettingsIcon,
                    modifier = Modifier.size(20.dp),
                )
            },
            title = "Watchlist",
            subtitle = if (uiState.episodeData?.folder != null) "Added" else "Not added",
            subtitleColor = if (uiState.episodeData?.folder != null) MizukiPlayerTokens.AmberSoft else SettingsSecondary,
            onClick = { onNavigate(SettingsMenuPage.WATCHLIST) },
        )

        SettingsMenuItem(
            icon = { Icon(Icons.Default.MoreHoriz, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = "More Settings",
            subtitle = "Advanced video & buffer options",
            onClick = { onNavigate(SettingsMenuPage.MORE) },
        )
    }
}

@Composable
private fun CompactCaptionSettingsRow(
    onAppearance: () -> Unit,
    onTiming: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsMenuItem(
            icon = { Icon(Icons.Default.FormatPaint, null, tint = SettingsIcon, modifier = Modifier.size(18.dp)) },
            title = "Appearance",
            subtitle = "Style",
            onClick = onAppearance,
            modifier = Modifier.weight(1f),
        )
        SettingsMenuItem(
            icon = { Icon(Icons.Default.Sync, null, tint = SettingsIcon, modifier = Modifier.size(18.dp)) },
            title = "Timing",
            subtitle = "Sync",
            onClick = onTiming,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SubtitleStylePreview(value: PlayerUtilitySettings) {
    val horizontalAlignment = when (value.subtitleHorizontalAlignment) {
        "left" -> Alignment.CenterStart
        "right" -> Alignment.CenterEnd
        else -> Alignment.Center
    }
    val textAlign = when (value.subtitleHorizontalAlignment) {
        "left" -> TextAlign.Left
        "right" -> TextAlign.Right
        else -> TextAlign.Center
    }
    val previewBackground = when (value.subtitleBackgroundMode) {
        "box" -> Color.Black.copy(alpha = (value.subtitleBackgroundOpacity.coerceIn(20, 100) / 100f))
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .height(74.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF20242B))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(Modifier.fillMaxWidth(value.subtitleMaxWidthPercent.coerceIn(50, 100) / 100f), contentAlignment = horizontalAlignment) {
            Text(
                text = "Subtitle appearance preview",
                color = Color.White.copy(alpha = value.subtitleOpacity.coerceIn(10, 100) / 100f),
                fontSize = 14.sp,
                fontWeight = if (value.subtitleBold) FontWeight.Bold else FontWeight.Normal,
                lineHeight = (18f + value.subtitleLineSpacing).coerceAtLeast(10f).sp,
                textAlign = textAlign,
                modifier = Modifier
                    .background(previewBackground, RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
    }
}

private fun signedDelay(value: Double): String =
    if (value > 0) "+${value.formatOneDecimal()}" else value.formatOneDecimal()

private fun Double.formatOneDecimal(): String =
    ((this * 10).toInt() / 10.0).toString()

@Composable
private fun UtilityDelaySlider(
    label: String,
    value: Double,
    enabled: Boolean = true,
    disabledNote: String? = null,
    onValueChange: (Double) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).alpha(if (enabled) 1f else 0.4f)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = SettingsLabel, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("${signedDelay(value)}s", color = SettingsSecondary, fontSize = 13.sp)
        }
        if (!enabled && disabledNote != null) {
            Text(disabledNote, color = SettingsSecondary, fontSize = 12.sp)
        }
        Slider(
            value = value.toFloat(),
            enabled = enabled,
            onValueChange = { onValueChange((it * 10).toInt() / 10.0) },
            valueRange = -10f..10f,
            steps = 199,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
        )
    }
}

@Composable
private fun UtilityIntSlider(
    label: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    suffix: String = "",
    onValueChange: (Int) -> Unit,
) {
    val isTv = isAndroidTvPlatform
    val shape = RoundedCornerShape(SettingsRowRadius)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp)
            .then(
                if (isTv) Modifier
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionLeft -> { onValueChange((value - step).coerceIn(range)); true }
                            Key.DirectionRight -> { onValueChange((value + step).coerceIn(range)); true }
                            else -> false
                        }
                    }
                    .tvFocusableClick(shape = shape, scaleOnFocus = 1.02f, onClick = {})
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                else Modifier
            ),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = SettingsLabel, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("$value$suffix${if (isTv) "  ·  ← →" else ""}", color = SettingsSecondary, fontSize = 13.sp)
        }
        if (!isTv) {
            Slider(
                value = value.toFloat(),
                onValueChange = { raw ->
                    val stepped = ((raw / step).roundToInt() * step).coerceIn(range)
                    onValueChange(stepped)
                },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = (((range.last - range.first) / step) - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
            )
        }
    }
}

@Composable
private fun UtilityFloatSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    suffix: String = "",
    onValueChange: (Float) -> Unit,
) {
    val isTv = isAndroidTvPlatform
    val display = if (value % 1f == 0f) value.toInt().toString() else value.toString()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp)
            .then(
                if (isTv) Modifier
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionLeft -> { onValueChange((value - step).coerceIn(range)); true }
                            Key.DirectionRight -> { onValueChange((value + step).coerceIn(range)); true }
                            else -> false
                        }
                    }
                    .tvFocusableClick(shape = RoundedCornerShape(SettingsRowRadius), scaleOnFocus = 1.02f, onClick = {})
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                else Modifier
            ),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = SettingsLabel, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("$display$suffix${if (isTv) "  ·  ← →" else ""}", color = SettingsSecondary, fontSize = 13.sp)
        }
        if (!isTv) {
            Slider(
                value = value,
                onValueChange = { onValueChange(((it / step).roundToInt() * step).coerceIn(range)) },
                valueRange = range,
                steps = (((range.endInclusive - range.start) / step).roundToInt() - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
            )
        }
    }
}

@Composable
private fun EnhancementSlider(
    label: String,
    value: Int,
    focusRequester: FocusRequester? = null,
    onValueChange: (Int) -> Unit,
) {
    val isTv = isAndroidTvPlatform
    val shape = RoundedCornerShape(SettingsRowRadius)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .then(
                if (isTv) {
                    // L/R nudge value; ↑↓ leave free for focus between sliders.
                    Modifier
                        .clip(shape)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    onValueChange((value - 5).coerceIn(-100, 100))
                                    true
                                }
                                Key.DirectionRight -> {
                                    onValueChange((value + 5).coerceIn(-100, 100))
                                    true
                                }
                                else -> false
                            }
                        }
                        .tvFocusableClick(
                            shape = shape,
                            focusRequester = focusRequester,
                            scaleOnFocus = 1.02f,
                            onClick = { /* select only — adjust with ← → */ },
                        )
                } else Modifier
            )
            .padding(horizontal = if (isTv) 8.dp else 0.dp, vertical = if (isTv) 4.dp else 0.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = SettingsLabel, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                if (isTv) "$value  ·  ← →" else value.toString(),
                color = SettingsSecondary,
                fontSize = 13.sp,
            )
        }
        if (!isTv) {
            Slider(
                value = value.toFloat(),
                onValueChange = { onValueChange(it.toInt()) },
                valueRange = -100f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
            )
        } else {
            // Read-only track — value changes via D-pad L/R on the focused row.
            val t = ((value + 100) / 200f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(t)
                        .fillMaxHeight()
                        .background(Color.White, RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}

@Composable
private fun EnhancementToggle(
    label: String,
    checked: Boolean,
    focusRequester: FocusRequester? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    ToggleMenuItem(
        icon = { Icon(Icons.Default.Tune, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
        title = label,
        isChecked = checked,
        onToggle = onCheckedChange,
        focusRequester = focusRequester,
    )
}

@Composable
private fun EnhancementChoice(
    label: String,
    selected: String,
    values: List<String>,
    focusRequester: FocusRequester? = null,
    onSelected: (String) -> Unit,
) = EnhancementChoice(label, selected, values.associateWith { it }, focusRequester, onSelected)

@Composable
private fun EnhancementChoice(
    label: String,
    selected: String,
    values: Map<String, String>,
    focusRequester: FocusRequester? = null,
    onSelected: (String) -> Unit,
) {
    // Inline expand — DropdownMenu is unreliable inside the scaled settings overlay on desktop
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        SettingsMenuItem(
            icon = { Icon(Icons.Default.Tune, null, tint = SettingsIcon, modifier = Modifier.size(20.dp)) },
            title = label,
            subtitle = values[selected] ?: selected,
            focusRequester = focusRequester,
            onClick = { expanded = !expanded },
        )
        AnimatedVisibility(visible = expanded) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(vertical = 4.dp),
            ) {
                values.forEach { (key, displayLabel) ->
                    SubMenuItem(
                        title = displayLabel,
                        isSelected = key == selected,
                        onClick = {
                            onSelected(key)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuItem(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    subtitleColor: Color = SettingsSecondary,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isDesktop = isDesktopPlatform
    val bgColor by animateColorAsState(
        targetValue = when {
            isHovered -> Color.White.copy(alpha = 0.12f)
            isDesktop -> Color.White.copy(alpha = 0.06f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140)
    )
    val shape = RoundedCornerShape(SettingsRowRadius)
    val isTv = com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isDesktop) 8.dp else 10.dp, vertical = if (isDesktop) 1.5.dp else 2.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (isDesktop) {
                    Modifier.border(
                        1.dp,
                        Color.White.copy(alpha = if (isHovered) 0.20f else 0.08f),
                        shape,
                    )
                } else Modifier
            )
            .then(
                if (isTv) {
                    Modifier.tvFocusableClick(
                        shape = shape,
                        focusRequester = focusRequester,
                        onClick = onClick,
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                        onClick = onClick,
                    )
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (isDesktop) 40.dp else 0.dp)
                .padding(horizontal = if (isDesktop) 10.dp else 12.dp, vertical = if (isDesktop) 6.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(if (isDesktop) 18.dp else 22.dp),
                contentAlignment = Alignment.Center,
            ) { icon() }
            Spacer(modifier = Modifier.width(if (isDesktop) 10.dp else 12.dp))
            Text(
                title,
                color = SettingsLabel,
                fontSize = if (isDesktop) 14.sp else 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                subtitle,
                color = subtitleColor,
                fontSize = if (isDesktop) 12.5.sp else 13.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = if (isDesktop) 170.dp else 148.dp),
            )
            Spacer(modifier = Modifier.width(if (isDesktop) 6.dp else 4.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SettingsSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(if (isDesktop) 16.dp else 18.dp)
            )
        }
    }
}

private fun formatPlaybackSpeedLabel(speed: Double): String {
    val rounded = (speed * 100.0).roundToInt() / 100.0
    return if (abs(rounded - 1.0) < 0.001) "1.0x (Normal)"
    else if (rounded % 1.0 == 0.0) "${rounded.toInt()}.0x"
    else "${rounded}x"
}

@Composable
private fun ColumnScope.PlaybackSpeedSettingsPage(
    currentSpeed: Double,
    onSpeedSelected: (Double) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    backFocusRequester: FocusRequester? = null,
    firstFocusRequester: FocusRequester? = null,
) {
    val isTv = isAndroidTvPlatform

    SubMenuHeader(
        title = "Playback speed",
        onBack = onBack,
        onClose = onClose,
        backFocusRequester = backFocusRequester,
    )

    LazyColumn(modifier = settingsPageBody()) {
        item {
            // MX Player Style Custom Speed Hero Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF13151F))
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top status bar with dynamic badges & Reset button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusText, statusBg, statusFg) = when {
                        abs(currentSpeed - 1.0) < 0.01 -> Triple("NORMAL", Color(0xFF22C55E).copy(alpha = 0.15f), Color(0xFF22C55E))
                        currentSpeed < 1.0 -> Triple("SLOW MOTION", Color(0xFF0EA5E9).copy(alpha = 0.15f), Color(0xFF38BDF8))
                        currentSpeed in 1.01..2.0 -> Triple("FAST", Color(0xFFF59E0B).copy(alpha = 0.15f), Color(0xFFF59E0B))
                        currentSpeed in 2.01..2.99 -> Triple("DOUBLE SPEED", Color(0xFFF59E0B).copy(alpha = 0.20f), Color(0xFFFBBF24))
                        else -> Triple("3X+ REWATCH SPEED", Color(0xFFEF4444).copy(alpha = 0.20f), Color(0xFFF87171))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusBg)
                            .border(0.5.dp, statusFg.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            statusText,
                            color = statusFg,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        )
                    }

                    if (abs(currentSpeed - 1.0) >= 0.01) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable { onSpeedSelected(1.0) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Reset",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                "Reset 1.0x",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Giant Speed Display
                val displaySpeedStr = if (abs(currentSpeed - currentSpeed.toInt().toDouble()) < 0.001) {
                    "${currentSpeed.toInt()}.0x"
                } else {
                    "${((currentSpeed * 100.0).roundToInt() / 100.0)}x"
                }

                Text(
                    text = displaySpeedStr,
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                )

                Spacer(Modifier.height(14.dp))

                // Stepper & Slider Row (MX Player layout)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // [-] 0.05x Stepper
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable {
                                val next = ((currentSpeed - 0.05) * 100.0).roundToInt() / 100.0
                                onSpeedSelected(next.coerceIn(0.25, 4.0))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Decrease speed",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Continuous Custom Slider
                    Box(modifier = Modifier.weight(1f)) {
                        if (!isTv) {
                            Slider(
                                value = currentSpeed.toFloat().coerceIn(0.25f, 4.00f),
                                onValueChange = { raw ->
                                    val stepped = ((raw * 20.0).roundToInt() / 20.0).coerceIn(0.25, 4.0)
                                    onSpeedSelected(stepped)
                                },
                                valueRange = 0.25f..4.00f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color(0xFFF59E0B),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .onPreviewKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (event.key) {
                                            Key.DirectionLeft -> {
                                                val next = ((currentSpeed - 0.1) * 10.0).roundToInt() / 10.0
                                                onSpeedSelected(next.coerceIn(0.25, 4.0))
                                                true
                                            }
                                            Key.DirectionRight -> {
                                                val next = ((currentSpeed + 0.1) * 10.0).roundToInt() / 10.0
                                                onSpeedSelected(next.coerceIn(0.25, 4.0))
                                                true
                                            }
                                            else -> false
                                        }
                                    }
                                    .tvFocusableClick(
                                        shape = RoundedCornerShape(SettingsRowRadius),
                                        focusRequester = firstFocusRequester,
                                        scaleOnFocus = 1.02f,
                                        onClick = {},
                                    )
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "Speed: $displaySpeedStr  ·  ← →",
                                    color = SettingsSecondary,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }

                    // [+] 0.05x Stepper
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable {
                                val next = ((currentSpeed + 0.05) * 100.0).roundToInt() / 100.0
                                onSpeedSelected(next.coerceIn(0.25, 4.0))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Increase speed",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Slider Scale Ticks
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("0.25x", "1.0x", "2.0x", "3.0x", "4.0x").forEach { tick ->
                        Text(
                            text = tick,
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "PRESET SPEEDS",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                )

                val presets = listOf(
                    0.25, 0.5, 0.75, 1.0,
                    1.25, 1.5, 1.75, 2.0,
                    2.25, 2.5, 3.0, 4.0
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.chunked(4).forEach { rowSpeeds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSpeeds.forEach { speed ->
                                val isSelected = abs(currentSpeed - speed) < 0.02
                                val label = if (speed == 1.0) "1.0x" else "${speed}x"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) Color(0xFFF59E0B)
                                            else Color.White.copy(alpha = 0.08f)
                                        )
                                        .border(
                                            width = 0.5.dp,
                                            color = if (isSelected) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSpeedSelected(speed) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.20f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(44.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    "Done",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SubMenuHeader(
    title: String,
    onBack: () -> Unit,
    onClose: () -> Unit,
    backFocusRequester: FocusRequester? = null,
) {
    val isTv = isAndroidTvPlatform
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isTv) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .tvFocusableClick(
                        shape = shape,
                        focusRequester = backFocusRequester,
                        scaleOnFocus = 1.08f,
                        borderWidth = TvTheme.focusBorder,
                        onClick = onBack,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = SettingsLabel,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = SettingsLabel,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            title,
            color = SettingsLabel,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            modifier = Modifier
                .padding(start = 4.dp)
                .weight(1f)
        )
        if (isTv) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .tvFocusableClick(
                        shape = shape,
                        scaleOnFocus = 1.08f,
                        borderWidth = TvTheme.focusBorder,
                        onClick = onClose,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close settings",
                    tint = SettingsSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close settings",
                    tint = SettingsSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SubMenuItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isTv = isAndroidTvPlatform
    val shape = RoundedCornerShape(SettingsRowRadius)
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White.copy(alpha = 0.1f)
            isHovered -> SettingsHover
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (isTv) {
                    Modifier.tvFocusableClick(
                        shape = shape,
                        focusRequester = focusRequester,
                        scaleOnFocus = 1.02f,
                        onClick = onClick,
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                        onClick = onClick
                    )
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = SettingsLabel,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            } else {
                Spacer(modifier = Modifier.width(30.dp))
            }
            Text(
                title,
                color = if (isSelected) SettingsLabel else SettingsLabel.copy(alpha = 0.88f),
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ToggleMenuItem(
    icon: @Composable () -> Unit,
    title: String,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isTv = isAndroidTvPlatform
    val shape = RoundedCornerShape(SettingsRowRadius)
    val bgColor by animateColorAsState(
        targetValue = if (isHovered) SettingsHover else Color.Transparent,
        animationSpec = tween(durationMillis = 140)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (isTv) {
                    Modifier.tvFocusableClick(
                        shape = shape,
                        focusRequester = focusRequester,
                        scaleOnFocus = 1.02f,
                        onClick = { onToggle(!isChecked) },
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                        onClick = { onToggle(!isChecked) }
                    )
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { icon() }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                title,
                color = SettingsLabel,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = isChecked,
                onCheckedChange = { onToggle(it) },
                // Nested Switch focus steals D-pad from the row on TV — row OK toggles instead.
                modifier = Modifier
                    .scale(0.78f)
                    .then(
                        if (isTv) Modifier.focusProperties { canFocus = false } else Modifier
                    ),
                colors = SwitchDefaults.colors(
                    uncheckedThumbColor = Color(0xFFE5E5EA),
                    uncheckedTrackColor = Color(0xFF39393D),
                    uncheckedBorderColor = Color.Transparent,
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF34C759),
                    checkedBorderColor = Color.Transparent,
                )
            )
        }
    }
}

private fun getLanguagesIcon(): ImageVector {
    return ImageVector.Builder(
        name = "Languages",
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
            moveTo(5f, 8f); lineToRelative(6f, 6f)
            moveTo(4f, 14f); lineToRelative(6f, -6f); lineToRelative(2f, -3f)
            moveTo(2f, 5f); horizontalLineToRelative(12f)
            moveTo(7f, 2f); horizontalLineToRelative(1f)
            moveTo(22f, 22f); lineToRelative(-5f, -10f); lineToRelative(-5f, 10f)
            moveTo(14f, 18f); horizontalLineToRelative(6f)
        }
    }.build()
}

private fun getClosedCaptionIcon(): ImageVector {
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

private fun getGaugeIcon(): ImageVector {
    return ImageVector.Builder(
        name = "Gauge",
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
            moveTo(12f, 14f)
            lineToRelative(4f, -4f)
            moveTo(3.34f, 19f)
            arcToRelative(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17.32f, 0f)
        }
    }.build()
}

private fun getSignalIcon(): ImageVector {
    return ImageVector.Builder(
        name = "Signal",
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
            moveTo(2f, 20f); horizontalLineToRelative(0.01f)
            moveTo(7f, 20f); verticalLineToRelative(-4f)
            moveTo(12f, 20f); verticalLineToRelative(-8f)
            moveTo(17f, 20f); verticalLineTo(8f)
            moveTo(22f, 4f); verticalLineToRelative(16f)
        }
    }.build()
}

private fun getServerIcon(): ImageVector {
    return ImageVector.Builder(
        name = "Server",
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
            moveTo(4f, 2f)
            horizontalLineToRelative(16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 2f)
            verticalLineToRelative(4f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, 2f)
            horizontalLineToRelative(-16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, -2f)
            verticalLineToRelative(-4f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, -2f)
            close()

            moveTo(4f, 14f)
            horizontalLineToRelative(16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 2f)
            verticalLineToRelative(4f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, 2f)
            horizontalLineToRelative(-16f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -2f, -2f)
            verticalLineToRelative(-4f)
            arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, -2f)
            close()

            moveTo(6f, 6f); lineToRelative(0.01f, 0f)
            moveTo(6f, 18f); lineToRelative(0.01f, 0f)
        }
    }.build()
}

private fun getBookmarkIcon(isFilled: Boolean): ImageVector {
    return if (isFilled) Icons.Default.Bookmark else Icons.Default.BookmarkBorder
}
