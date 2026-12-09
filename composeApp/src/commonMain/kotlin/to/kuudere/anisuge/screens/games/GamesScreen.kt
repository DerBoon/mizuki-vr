package com.r3ap3redit.anisurgex.screens.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Size as CoilSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Clock
import kotlin.time.Instant
import com.r3ap3redit.anisurgex.data.models.BffAnimeGameItem
import com.r3ap3redit.anisurgex.data.models.BffCoinFlipResponse
import com.r3ap3redit.anisurgex.data.models.BffWheelSpinResponse
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.screens.settings.BELI_SYMBOL
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.AppToastBand
import com.r3ap3redit.anisurgex.ui.AppToastKind
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ── Theme-Adaptive Semantic Colors ───────────────────────────────────────────
private val GameColorEmerald: Color get() = if (AppColors.isDark) Color(0xFF34D399) else Color(0xFF059669)
private val GameColorCoral: Color get() = if (AppColors.isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
private val GameColorGold: Color get() = if (AppColors.isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
private val GameColorGoldLight: Color get() = if (AppColors.isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
private val GameColorViolet: Color get() = if (AppColors.isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
private val GameColorBlue: Color get() = if (AppColors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
private val GameColorCyan: Color get() = if (AppColors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
private val GameColorOrange: Color get() = if (AppColors.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)

// ── Tactile Interaction Modifiers & Helpers ──────────────────────────────────

@Composable
private fun Modifier.bouncyClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    hoverScale: Float = 1.025f,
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
        label = "bouncyScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

@Composable
private fun rememberFloatingOffset(amplitude: Float = 5f, durationMillis: Int = 2200): Float {
    val transition = rememberInfiniteTransition(label = "floating")
    val offset by transition.animateFloat(
        initialValue = -amplitude,
        targetValue = amplitude,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatingOffset",
    )
    return offset
}

@Composable
private fun rememberPulsingScale(minScale: Float = 0.96f, maxScale: Float = 1.04f, durationMillis: Int = 1200): Float {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )
    return scale
}

// ── Dedicated Tactile Buttons (Single Listener, No Dual-Click Conflict) ───────

@Composable
private fun ArcadeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = AppColors.accent,
    contentColor: Color = AppColors.onAccent,
    height: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.94f
            isHovered -> 1.025f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "arcadeBtnScale",
    )

    Surface(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        color = if (enabled) containerColor else AppColors.surfaceVariant,
        contentColor = if (enabled) contentColor else AppColors.textDim,
        shape = shape,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                icon?.invoke()
                Text(
                    text = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArcadeOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.94f
            isHovered -> 1.025f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "arcadeOutlinedScale",
    )

    Surface(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .border(1.dp, if (isHovered) AppColors.accent else AppColors.border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        color = if (isHovered) AppColors.surfaceVariant else AppColors.surface.copy(alpha = 0.85f),
        contentColor = AppColors.text,
        shape = shape,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                icon?.invoke()
                Text(
                    text = text,
                    color = AppColors.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ── Game Metadata ────────────────────────────────────────────────────────────

private enum class GameCategory(val label: String) {
    Trending("Trending"),
    PlayFun("Play & Fun"),
    Helper("Luck & Spin"),
    Originals("Originals"),
}

private enum class GameKind(
    val title: String,
    val subtitle: String,
    val category: GameCategory,
    val iconEmoji: String,
) {
    Wheel("Berry Wheel", "Daily free spin & prizes", GameCategory.Helper, "🎡"),
    HigherLower("Higher / Lower", "Compare ratings & build streaks", GameCategory.PlayFun, "⚔️"),
    Guess("Anime Guess", "Timed blur & pixel poster rounds", GameCategory.PlayFun, "🎨"),
    Mines("Mines Sweeper", "Reveal safe gems & cash out", GameCategory.Helper, "💣"),
    Coin("Coin Flip", "Pick a side & wager Berries", GameCategory.Helper, "🪙"),
    Crash("Crash Rocket", "Cash out before rocket breaks", GameCategory.Helper, "🚀"),
    Trivia("Anime Trivia", "Test knowledge for rewards", GameCategory.PlayFun, "🧠");

    val accent: Color
        get() = when (this) {
            Wheel -> GameColorGold
            HigherLower -> AppColors.accent
            Guess -> GameColorCyan
            Mines -> GameColorViolet
            Coin -> GameColorCoral
            Crash -> GameColorOrange
            Trivia -> GameColorEmerald
        }
}

private val visibleGames = listOf(
    GameKind.Wheel,
    GameKind.HigherLower,
    GameKind.Guess,
    GameKind.Mines,
    GameKind.Coin,
    GameKind.Crash,
    GameKind.Trivia,
)

private data class WheelSegmentUi(val label: String, val prize: Int, val color: Color)

private val fallbackWheelSegments: List<WheelSegmentUi>
    get() = listOf(
        WheelSegmentUi("Try Again", 0, GameColorCoral),
        WheelSegmentUi("฿1", 1, GameColorBlue),
        WheelSegmentUi("฿3", 3, GameColorEmerald),
        WheelSegmentUi("฿5", 5, GameColorGold),
        WheelSegmentUi("฿10", 10, GameColorViolet),
        WheelSegmentUi("฿25", 25, GameColorCyan),
        WheelSegmentUi("฿50", 50, GameColorOrange),
        WheelSegmentUi("JACKPOT", 100, AppColors.accent),
    )

private fun Float.norm360(): Float {
    var v = this % 360f
    if (v < 0f) v += 360f
    return v
}

private fun wheelLandingMod(segmentIndex: Int, segmentCount: Int): Float {
    if (segmentCount <= 0) return 0f
    val sweep = 360f / segmentCount
    val midFromTop = segmentIndex * sweep + sweep / 2f
    return (360f - midFromTop).norm360()
}

private fun resolveWheelSegmentIndex(
    segments: List<WheelSegmentUi>,
    result: BffWheelSpinResponse,
): Int {
    val label = result.prizeLabel.trim()
    if (label.isNotEmpty()) {
        val byExact = segments.indexOfFirst { it.label.equals(label, ignoreCase = true) }
        if (byExact >= 0) return byExact
        val byContains = segments.indexOfFirst {
            it.label.contains(label, ignoreCase = true) || label.contains(it.label, ignoreCase = true)
        }
        if (byContains >= 0) return byContains
        val byPrizeFromLabel = when {
            label.contains("jackpot", ignoreCase = true) -> segments.indexOfFirst { it.prize == 100 }
            else -> {
                val digits = Regex("(\\d+)").find(label)?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (digits != null) segments.indexOfFirst { it.prize == digits } else -1
            }
        }
        if (byPrizeFromLabel >= 0) return byPrizeFromLabel
    }
    val byPrize = segments.indexOfFirst { it.prize == result.prize }
    return byPrize.takeIf { it >= 0 } ?: 0
}

private fun advanceToLanding(current: Float, targetMod: Float, extraSpins: Int = 4): Float {
    val curMod = current.norm360()
    var delta = (targetMod - curMod).norm360()
    if (delta < 40f) delta += 360f
    return current + delta + extraSpins * 360f
}

// ── Root Games Screen ────────────────────────────────────────────────────────

@Composable
fun GamesScreen(
    viewModel: GamesViewModel,
    onBack: () -> Unit,
    onBuyBerries: () -> Unit = {},
    onExit: () -> Unit = {},
) {
    val state = viewModel.state
    var selectedGame by remember { mutableStateOf<GameKind?>(null) }
    var showSenseiModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }
    PlatformBackHandler(enabled = selectedGame != null || showSenseiModal) {
        if (showSenseiModal) {
            showSenseiModal = false
        } else {
            selectedGame = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.backgroundGradient),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ─── Header ─────────────────────────────────────────────────────
            IosGamesHeader(
                state = state,
                selectedGame = selectedGame,
                onBack = {
                    if (selectedGame == null) onBack() else selectedGame = null
                },
                onRefresh = { viewModel.loadStatus() },
                onBuyBerries = onBuyBerries,
                onOpenSensei = { showSenseiModal = true },
            )

            // ─── Toasts & Error Banners ─────────────────────────────────────
            state.error?.let { error ->
                AppToastBand(
                    message = error,
                    kind = AppToastKind.Error,
                    onDismiss = viewModel::clearError,
                )
            }
            state.toast?.let { toast ->
                AppToastBand(
                    message = toast,
                    onDismiss = viewModel::clearToast,
                )
            }

            // ─── Loading state ──────────────────────────────────────────────
            if (state.loading && state.status == null && state.isSignedIn) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.5.dp)
                }
                return@Column
            }

            // ─── Main Content with Responsive Centered Width ────────────────
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentWidth(Alignment.CenterHorizontally),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                ) {
                    AnimatedContent(
                        targetState = selectedGame,
                        label = "games-nav",
                        transitionSpec = {
                            if (targetState != null) {
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 4 })
                                    .togetherWith(fadeOut(tween(180)))
                            } else {
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 4 })
                                    .togetherWith(fadeOut(tween(180)))
                            }
                        },
                    ) { game ->
                        if (game == null) {
                            IosGamesLobby(
                                state = state,
                                onSelect = { selectedGame = it },
                                onBuyBerries = onBuyBerries,
                                onOpenSensei = { showSenseiModal = true },
                            )
                        } else {
                            IosGameDetailWrapper(
                                game = game,
                                viewModel = viewModel,
                                state = state,
                                onExitGame = { selectedGame = null },
                            )
                        }
                    }
                }
            }
        }

        // Retro AI Sensei Companion Dialog
        if (showSenseiModal) {
            RetroAiSenseiModal(
                viewModel = viewModel,
                state = state,
                onDismiss = { showSenseiModal = false },
            )
        }
    }
}

// ── Header Bar ───────────────────────────────────────────────────────────────

@Composable
private fun IosGamesHeader(
    state: GamesUiState,
    selectedGame: GameKind?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onBuyBerries: () -> Unit,
    onOpenSensei: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = 16.dp,
                top = 12.dp,
                bottom = 12.dp,
                end = if (isDesktopPlatform) 110.dp else 16.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Tactile circular back button
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AppColors.surfaceVariant.copy(alpha = 0.85f))
                .border(1.dp, AppColors.border, CircleShape)
                .bouncyClick(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, "Back",
                tint = AppColors.text,
                modifier = Modifier.size(20.dp),
            )
        }

        // Title with category icon
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selectedGame != null) {
                Text(selectedGame.iconEmoji, fontSize = 18.sp, modifier = Modifier.padding(end = 6.dp))
            }
            Text(
                text = selectedGame?.title ?: "Arcade Hub",
                color = AppColors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Balance Pill + AI Sensei + Refresh
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Tactile Berry Balance Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(AppColors.surfaceVariant)
                    .border(1.dp, AppColors.border, RoundedCornerShape(20.dp))
                    .bouncyClick(onClick = onBuyBerries)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(BELI_SYMBOL, color = AppColors.accent, fontWeight = FontWeight.Black, fontSize = 14.sp)
                Text(
                    formatBerries(state.status?.coins ?: 0),
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }

            // Retro AI Sensei Bot Trigger Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GameColorViolet.copy(alpha = 0.15f))
                    .border(1.dp, GameColorViolet.copy(alpha = 0.4f), CircleShape)
                    .bouncyClick(onClick = onOpenSensei),
                contentAlignment = Alignment.Center,
            ) {
                Text("👾", fontSize = 18.sp)
            }

            if (selectedGame == null) {
                val refreshRotation = remember { Animatable(0f) }
                val scope = rememberCoroutineScope()
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AppColors.surfaceVariant.copy(alpha = 0.85f))
                        .border(1.dp, AppColors.border, CircleShape)
                        .bouncyClick {
                            scope.launch {
                                refreshRotation.animateTo(
                                    refreshRotation.value + 360f,
                                    tween(550, easing = FastOutSlowInEasing),
                                )
                            }
                            onRefresh()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Refresh, "Refresh",
                        tint = AppColors.textMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(refreshRotation.value),
                    )
                }
            }
        }
    }
}

// ── Arcade Lobby ─────────────────────────────────────────────────────────────

@Composable
private fun IosGamesLobby(
    state: GamesUiState,
    onSelect: (GameKind) -> Unit,
    onBuyBerries: () -> Unit,
    onOpenSensei: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<GameCategory?>(null) }

    val filteredGames = remember(searchQuery, selectedCategory) {
        visibleGames.filter { game ->
            val matchesCategory = selectedCategory == null || game.category == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                game.title.contains(searchQuery, ignoreCase = true) ||
                game.subtitle.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Sign-in nudge if guest
        if (!state.isSignedIn && !state.loading) {
            SignedOutBanner()
        }

        // Bento Hero Spotlight
        if (searchQuery.isBlank() && selectedCategory == null) {
            BentoHeroSpotlight(
                canFreeWheel = state.status?.canFreeWheel == true,
                onWheelClick = { onSelect(GameKind.Wheel) },
                onHigherLowerClick = { onSelect(GameKind.HigherLower) },
            )
        }

        // Category Filter Pills
        IosCategoryPills(
            selectedCategory = selectedCategory,
            onSelectCategory = { selectedCategory = if (selectedCategory == it) null else it },
        )

        // Search Bar
        IosSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
        )

        // Bento Asymmetric Grid
        if (searchQuery.isBlank() && selectedCategory == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Featured Games",
                    color = AppColors.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Fast Play",
                    color = AppColors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            BentoAsymmetricGameGrid(onSelect = onSelect)
        }

        // Stats strip
        IosStatsStrip(state)

        // Active rounds
        ActiveSessionsStrip(state, onSelect = onSelect)

        // Retro AI Sensei Banner Card
        RetroSenseiBanner(onClick = onOpenSensei)

        // All Games List
        Text(
            text = selectedCategory?.let { "${it.label} Games" } ?: "All Arcade Games",
            color = AppColors.text,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
        )

        IosListGameRows(
            games = filteredGames,
            onSelect = onSelect,
        )

        Spacer(Modifier.height(30.dp))
    }
}

// ── Retro Sensei Banner ──────────────────────────────────────────────────────

@Composable
private fun RetroSenseiBanner(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .bouncyClick(pressedScale = 0.97f, onClick = onClick),
        color = AppColors.surface,
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            GameColorViolet.copy(alpha = 0.16f),
                            AppColors.surfaceVariant.copy(alpha = 0.8f),
                        )
                    )
                )
                .border(1.dp, GameColorViolet.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(GameColorViolet.copy(alpha = 0.2f))
                    .border(1.dp, GameColorViolet.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("👾", fontSize = 24.sp)
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Arcade Sensei AI", color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(GameColorViolet)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("AI BOT", color = if (AppColors.isDark) AppColors.surfaceVariant else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text(
                    "Stuck on trivia? Need a hint for Guess or game advice? Chat with Sensei.",
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AppColors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text("↗", color = GameColorViolet, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// ── Signed-Out Banner ────────────────────────────────────────────────────────

@Composable
private fun SignedOutBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.surfaceVariant.copy(alpha = 0.85f),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AppColors.accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(AppColors.accent.copy(alpha = 0.15f))
                    .border(1.dp, AppColors.accent.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("🕹️", fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Play & Earn Berries",
                    color = AppColors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Sign in to your Anisurge account to spin the daily wheel, claim prizes, and keep high scores.",
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

// ── Search Bar ───────────────────────────────────────────────────────────────

@Composable
private fun IosSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search arcade games...", color = AppColors.textDim, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Default.Search, "Search", tint = AppColors.textMuted, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, "Clear", tint = AppColors.textMuted, modifier = Modifier.size(16.dp))
                }
            }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(999.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AppColors.surface,
            unfocusedContainerColor = AppColors.surface.copy(alpha = 0.7f),
            focusedBorderColor = AppColors.accent.copy(alpha = 0.7f),
            unfocusedBorderColor = AppColors.border,
            focusedTextColor = AppColors.text,
            unfocusedTextColor = AppColors.text,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ── Category Pills ───────────────────────────────────────────────────────────

@Composable
private fun IosCategoryPills(
    selectedCategory: GameCategory?,
    onSelectCategory: (GameCategory) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CategoryPillChip(
            label = "All Arcade",
            selected = selectedCategory == null,
            onClick = { if (selectedCategory != null) onSelectCategory(selectedCategory) },
        )

        GameCategory.entries.forEach { category ->
            CategoryPillChip(
                label = category.label,
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun CategoryPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) AppColors.accent else AppColors.surface,
        animationSpec = tween(180),
        label = "pillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) AppColors.onAccent else AppColors.text,
        animationSpec = tween(180),
        label = "pillFg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) AppColors.accent else AppColors.border,
        animationSpec = tween(180),
        label = "pillBorder",
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            fontSize = 13.sp,
        )
    }
}

// ── Bento Hero Spotlight ─────────────────────────────────────────────────────

@Composable
private fun BentoHeroSpotlight(
    canFreeWheel: Boolean,
    onWheelClick: () -> Unit,
    onHigherLowerClick: () -> Unit,
) {
    val floatingOffset = rememberFloatingOffset(amplitude = 6f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .bouncyClick(
                pressedScale = 0.97f,
                onClick = if (canFreeWheel) onWheelClick else onHigherLowerClick,
            ),
        color = AppColors.surface,
        shape = RoundedCornerShape(28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppColors.accent.copy(alpha = 0.12f),
                            AppColors.surfaceVariant.copy(alpha = 0.75f),
                            AppColors.surface,
                        ),
                        radius = 800f,
                    ),
                )
                .border(1.dp, AppColors.accent.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
                .padding(22.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (canFreeWheel) GameColorEmerald else AppColors.accent),
                        )
                        Text(
                            if (canFreeWheel) "FREE DAILY SPIN READY" else "DAILY SPOTLIGHT",
                            color = AppColors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            if (canFreeWheel) "Berry Wheel of Fortune" else "Anime Higher / Lower",
                            color = AppColors.text,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            if (canFreeWheel) "Spin daily for free Berries & rare prize rewards" else "Compare anime ratings & build global streaks",
                            color = AppColors.textMuted,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AppColors.accent)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            if (canFreeWheel) "Spin Free Wheel" else "Play Challenge",
                            color = AppColors.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            "Go",
                            tint = AppColors.onAccent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .offset(y = floatingOffset.dp)
                        .clip(CircleShape)
                        .background(AppColors.accent.copy(alpha = 0.15f))
                        .border(2.dp, AppColors.accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (canFreeWheel) "🎡" else "⚔️",
                        fontSize = 44.sp,
                    )
                }
            }
        }
    }
}

// ── Bento Asymmetric Game Grid ───────────────────────────────────────────────

@Composable
private fun BentoAsymmetricGameGrid(
    onSelect: (GameKind) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Tall Left Card (Higher / Lower - Accent Glass Bento Card)
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(230.dp)
                .clip(RoundedCornerShape(26.dp))
                .bouncyClick(pressedScale = 0.95f) { onSelect(GameKind.HigherLower) },
            color = AppColors.surface,
            shape = RoundedCornerShape(26.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AppColors.accent.copy(alpha = 0.18f),
                                AppColors.surfaceVariant,
                            ),
                        ),
                    )
                    .border(1.dp, AppColors.accent.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                    .padding(16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AppColors.accent.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("⚔️", fontSize = 20.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(AppColors.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("↗", color = AppColors.accent, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "Higher / Lower",
                            color = AppColors.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "Rating score duel & win streaks",
                            color = AppColors.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Right Stack (2 Bento Cards: Anime Guess + Mines Sweeper)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Right Card (Anime Guess - Cyan Glass Bento Card)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(109.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .bouncyClick(pressedScale = 0.95f) { onSelect(GameKind.Guess) },
                color = AppColors.surface,
                shape = RoundedCornerShape(22.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    GameColorCyan.copy(alpha = 0.16f),
                                    AppColors.surfaceVariant,
                                ),
                            ),
                        )
                        .border(1.dp, GameColorCyan.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("🎨", fontSize = 18.sp)
                            Text("↗", color = GameColorCyan, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text("Anime Guess", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Blur & Pixel rounds", color = AppColors.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Bottom Right Card (Mines Sweeper - Violet Glass Bento Card)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(109.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .bouncyClick(pressedScale = 0.95f) { onSelect(GameKind.Mines) },
                color = AppColors.surface,
                shape = RoundedCornerShape(22.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    GameColorViolet.copy(alpha = 0.16f),
                                    AppColors.surfaceVariant,
                                ),
                            ),
                        )
                        .border(1.dp, GameColorViolet.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("💣", fontSize = 18.sp)
                            Text("↗", color = GameColorViolet, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text("Mines Sweeper", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Reveal gems & cash out", color = AppColors.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// ── Stats Strip ──────────────────────────────────────────────────────────────

@Composable
private fun IosStatsStrip(state: GamesUiState) {
    val status = state.status
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IosStatWidget("Earned", "${BELI_SYMBOL}${formatBerries(status?.totalEarned ?: 0)}", "📈", GameColorEmerald, Modifier.weight(1f))
        IosStatWidget("Lost", "${BELI_SYMBOL}${formatBerries(status?.totalLost ?: 0)}", "📉", GameColorCoral, Modifier.weight(1f))
        IosStatWidget("Best Streak", "${status?.bestStreak ?: 0}", "🔥", GameColorGold, Modifier.weight(1f))
    }
}

@Composable
private fun IosStatWidget(label: String, value: String, emoji: String, accentColor: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(76.dp),
        color = AppColors.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(18.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, AppColors.border, RoundedCornerShape(18.dp))
                .padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.Center) {
                    Text(label, color = AppColors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text(value, color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Text(emoji, fontSize = 18.sp)
            }
        }
    }
}

// ── Active Sessions Strip ────────────────────────────────────────────────────

@Composable
private fun ActiveSessionsStrip(state: GamesUiState, onSelect: (GameKind) -> Unit) {
    val active = state.status?.activeSessions.orEmpty()
    if (active.isEmpty()) return

    val pulseAlpha = rememberPulsingScale(minScale = 0.7f, maxScale = 1.0f, durationMillis = 900)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .bouncyClick {
                val firstType = active.firstOrNull()?.gameType
                when (firstType) {
                    "mines" -> onSelect(GameKind.Mines)
                    "crash" -> onSelect(GameKind.Crash)
                    "higher-lower" -> onSelect(GameKind.HigherLower)
                    "guess" -> onSelect(GameKind.Guess)
                    "trivia" -> onSelect(GameKind.Trivia)
                    else -> {}
                }
            },
        color = AppColors.surface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier
                .border(1.5.dp, AppColors.accent.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "${active.size} active round${if (active.size == 1) "" else "s"} in progress",
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Text(
                    "Tap to resume your round and cash out Berries",
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                )
            }
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = pulseAlpha }
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.accent)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text("Resume", color = AppColors.onAccent, fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }
    }
}

// ── All Games List ───────────────────────────────────────────────────────────

@Composable
private fun IosListGameRows(
    games: List<GameKind>,
    onSelect: (GameKind) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        games.forEach { game ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .bouncyClick(pressedScale = 0.96f) { onSelect(game) },
                color = AppColors.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AppColors.border, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(game.accent.copy(alpha = 0.18f))
                            .border(1.dp, game.accent.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(game.iconEmoji, fontSize = 22.sp)
                    }

                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(game.title, color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            game.subtitle,
                            color = AppColors.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AppColors.surfaceVariant)
                            .border(1.dp, AppColors.border, RoundedCornerShape(999.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Play", color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ── Game Detail Container ────────────────────────────────────────────────────

@Composable
private fun IosGameDetailWrapper(
    game: GameKind,
    viewModel: GamesViewModel,
    state: GamesUiState,
    onExitGame: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Quick Return to Lobby Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppColors.surface.copy(alpha = 0.6f))
                .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                .bouncyClick(pressedScale = 0.98f, onClick = onExitGame)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(game.iconEmoji, fontSize = 18.sp)
                Text(game.title, color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text("Arcade Lobby ↗", color = AppColors.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }

        when (game) {
            GameKind.Wheel -> WheelGame(viewModel, state)
            GameKind.Coin -> CoinFlipGame(viewModel, state)
            GameKind.HigherLower -> HigherLowerGame(viewModel, state)
            GameKind.Guess -> AnimeGuessGame(viewModel, state)
            GameKind.Mines -> MinesGame(viewModel, state)
            GameKind.Crash -> CrashGame(viewModel, state)
            GameKind.Trivia -> TriviaGame(viewModel, state)
        }
        Spacer(Modifier.height(30.dp))
    }
}

// ── Info Chip Helper ─────────────────────────────────────────────────────────

@Composable
private fun IosInfoChip(
    label: String,
    value: String,
    accentColor: Color = AppColors.text,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(60.dp),
        color = AppColors.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(label, color = AppColors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                if (value.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(value, color = accentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

// ── Result Panel ─────────────────────────────────────────────────────────────

@Composable
private fun ResultPanel(title: String, body: String, positive: Boolean) {
    val color = if (positive) GameColorEmerald else GameColorCoral
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(200)) + scaleIn(tween(250, easing = FastOutSlowInEasing), initialScale = 0.85f),
    ) {
        Surface(
            color = color.copy(alpha = 0.14f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
        ) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = color, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(body, color = AppColors.text, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

// ── SUBGAME 1: Berry Wheel ───────────────────────────────────────────────────

@Composable
private fun WheelGame(viewModel: GamesViewModel, state: GamesUiState) {
    val status = state.status
    val segments = status?.config?.wheel?.segments
        ?.takeIf { it.isNotEmpty() }
        ?.mapIndexed { index, segment ->
            fallbackWheelSegments[index % fallbackWheelSegments.size].copy(label = segment.label, prize = segment.prize)
        }
        ?: fallbackWheelSegments
    val busy = state.busyAction == "wheel"
    var spinRotation by remember { mutableFloatStateOf(0f) }
    var lastSpinKey by remember { mutableStateOf<String?>(null) }
    var revealedSpinKey by remember { mutableStateOf<String?>(null) }
    var landingAnim by remember { mutableStateOf(false) }
    val resultKey = state.wheelResult?.let { "${it.prize}:${it.prizeLabel}:${it.coins}" }

    // Spin during network in-flight
    LaunchedEffect(busy, resultKey) {
        if (busy && resultKey == null) {
            revealedSpinKey = null
            landingAnim = false
            while (isActive) {
                spinRotation += 360f
                delay(260)
            }
        }
    }

    // Land smoothly when prize arrives
    LaunchedEffect(resultKey) {
        val result = state.wheelResult
        if (result == null || resultKey == null) {
            revealedSpinKey = null
            return@LaunchedEffect
        }
        if (resultKey == lastSpinKey) return@LaunchedEffect
        revealedSpinKey = null
        landingAnim = true
        val segmentIndex = resolveWheelSegmentIndex(segments, result)
        val targetMod = wheelLandingMod(segmentIndex, segments.size)
        spinRotation = advanceToLanding(spinRotation, targetMod, extraSpins = 4)
        lastSpinKey = resultKey
        delay(2600)
        if (isActive) {
            revealedSpinKey = resultKey
            landingAnim = false
        }
    }

    val rotation by animateFloatAsState(
        targetValue = spinRotation,
        animationSpec = tween(
            durationMillis = if (landingAnim) 2600 else if (busy) 260 else 380,
            easing = if (landingAnim) FastOutSlowInEasing else LinearEasing,
        ),
        label = "wheel",
    )

    // Calculate pointer deflection flipper physics
    val sweepAngle = 360f / segments.size
    val pegPhase = (rotation % sweepAngle) / sweepAngle
    val pointerDeflect = if (pegPhase > 0.82f && landingAnim) {
        ((pegPhase - 0.82f) / 0.18f) * -16f
    } else 0f

    val goldRingColor = GameColorGold
    val goldLightColor = GameColorGoldLight

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        val textMeasurer = rememberTextMeasurer()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppColors.accent.copy(alpha = 0.08f),
                            AppColors.surface,
                            AppColors.background,
                        ),
                    ),
                )
                .border(1.dp, AppColors.accent.copy(alpha = 0.2f), RoundedCornerShape(32.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f - 14f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val sweep = 360f / segments.size

                    // Outer ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                goldRingColor.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                            center = c,
                            radius = r + 24f,
                        ),
                        radius = r + 24f,
                        center = c,
                    )

                    // Outer metallic rim
                    drawCircle(
                        color = goldRingColor,
                        radius = r + 6f,
                        center = c,
                        style = Stroke(10f),
                    )
                    drawCircle(
                        color = goldLightColor.copy(alpha = 0.6f),
                        radius = r + 10f,
                        center = c,
                        style = Stroke(2f),
                    )

                    // Segments
                    rotate(rotation, c) {
                        segments.forEachIndexed { index, segment ->
                            drawArc(
                                color = segment.color,
                                startAngle = -90f + index * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2, r * 2),
                                style = Fill,
                            )
                            drawArc(
                                color = Color.Black.copy(alpha = 0.22f),
                                startAngle = -90f + index * sweep,
                                sweepAngle = 1f,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2, r * 2),
                                style = Fill,
                            )
                        }

                        // Segment text labels
                        segments.forEachIndexed { index, segment ->
                            val angle = -90f + index * sweep + sweep / 2f
                            val rad = Math.toRadians(angle.toDouble()).toFloat()
                            val textR = r * 0.62f
                            val tx = c.x + textR * cos(rad)
                            val ty = c.y + textR * sin(rad)

                            val labelStyle = TextStyle(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                            )
                            val measured = textMeasurer.measure(segment.label, labelStyle, maxLines = 1)
                            rotate(angle + 90f, Offset(tx, ty)) {
                                drawText(
                                    measured,
                                    topLeft = Offset(tx - measured.size.width / 2f, ty - measured.size.height / 2f),
                                )
                            }
                        }
                    }

                    // Depth ring
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = r * 0.24f,
                        center = c,
                    )
                    // Gold center hub
                    drawCircle(goldRingColor, r * 0.18f, c)
                    drawCircle(goldLightColor, r * 0.13f, c)
                    drawCircle(Color.White.copy(alpha = 0.4f), r * 0.13f, c, style = Stroke(1.5f))

                    // Pointer with flipper physics
                    rotate(pointerDeflect, Offset(c.x, c.y - r + 8f)) {
                        val pointer = Path().apply {
                            moveTo(c.x - 14f, c.y - r - 4f)
                            lineTo(c.x + 14f, c.y - r - 4f)
                            lineTo(c.x, c.y - r + 24f)
                            close()
                        }
                        drawPath(pointer, goldRingColor)
                        drawPath(pointer, Color.White.copy(alpha = 0.7f), style = Stroke(2f))
                    }
                }

                if (busy) {
                    CircularProgressIndicator(
                        color = AppColors.accent,
                        modifier = Modifier.size(46.dp),
                        strokeWidth = 3.dp,
                    )
                }
            }
        }

        // Result Panel
        state.wheelResult?.takeIf { revealedSpinKey == resultKey }?.let {
            ResultPanel(
                title = it.prizeLabel,
                body = if (it.prize > 0) "+$BELI_SYMBOL${it.prize} Berries" else "Spin again tomorrow or spend Berries.",
                positive = it.prize > 0,
            )
        }

        // Action Buttons using ArcadeButton (no double-click conflict)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ArcadeButton(
                text = if (status?.canFreeWheel == true) "🎰  Free Spin" else "Used Today",
                onClick = { viewModel.spinWheel(true) },
                enabled = !busy && status?.canFreeWheel == true,
                containerColor = AppColors.accent,
                contentColor = AppColors.onAccent,
                modifier = Modifier.weight(1f),
            )
            val spinCost = status?.config?.wheel?.paidSpinCost ?: 8
            ArcadeButton(
                text = "✨  Spin $BELI_SYMBOL$spinCost",
                onClick = { viewModel.spinWheel(false) },
                enabled = !busy && (status?.coins ?: 0) >= spinCost,
                containerColor = GameColorViolet,
                contentColor = Color.White,
                modifier = Modifier.weight(1f),
            )
        }

        // Prize Breakdown Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AppColors.surface,
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, AppColors.border, RoundedCornerShape(24.dp))
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Prizes", color = AppColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("${segments.size} segments", color = AppColors.textDim, fontSize = 11.sp)
                }
                segments.forEach { segment ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(segment.color),
                            )
                            Text(segment.label, color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            if (segment.prize > 0) "$BELI_SYMBOL${segment.prize}" else "—",
                            color = if (segment.prize > 0) AppColors.accent else AppColors.textDim,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// ── SUBGAME 2: Coin Flip ─────────────────────────────────────────────────────

@Composable
private fun CoinFlipGame(viewModel: GamesViewModel, state: GamesUiState) {
    var bet by remember { mutableStateOf(10) }
    var choice by remember { mutableStateOf("heads") }
    val coins = state.status?.coins ?: 0
    val maxBet = min(coins, state.status?.config?.coinFlip?.maxBet ?: 5000).coerceAtLeast(1)
    val busy = state.busyAction == "coin"
    var revealedCoinKey by remember { mutableStateOf<String?>(null) }
    val coinResultKey = state.coinFlipResult?.let { "${it.result}:${it.won}:${it.coins}" }

    LaunchedEffect(coinResultKey, busy) {
        if (busy || coinResultKey == null) {
            revealedCoinKey = null
        } else {
            delay(1700)
            revealedCoinKey = coinResultKey
        }
    }
    val visibleCoinResult = state.coinFlipResult?.takeIf { revealedCoinKey == coinResultKey }
    bet = bet.coerceIn(1, maxBet)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Heads / Tails Choice Pills
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceButton("🪙  Heads", choice == "heads", Modifier.weight(1f)) { choice = "heads" }
            ChoiceButton("🪙  Tails", choice == "tails", Modifier.weight(1f)) { choice = "tails" }
        }

        // 3D Parabolic Coin
        CoinFace(
            bffResult = state.coinFlipResult,
            revealedResult = visibleCoinResult,
            busy = busy,
        )

        // Bet Stepper
        BetStepper(bet = bet, maxBet = maxBet, onChange = { bet = it })

        // Potential Win Surface
        val payoutMultiplier = state.status?.config?.coinFlip?.payoutMultiplier ?: 1.72
        Surface(
            color = AppColors.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier
                    .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Potential Win", color = AppColors.textMuted, fontSize = 13.sp)
                Text(
                    "$BELI_SYMBOL${(bet * payoutMultiplier).toInt()}  (×$payoutMultiplier)",
                    color = AppColors.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Flip Button using ArcadeButton
        ArcadeButton(
            text = if (busy) "Flipping..." else "🎲  Flip Coin ($BELI_SYMBOL$bet)",
            onClick = { viewModel.flipCoin(bet, choice) },
            enabled = !busy && coins >= bet,
            containerColor = GameColorCoral,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
            height = 54.dp,
        )

        visibleCoinResult?.let {
            ResultPanel(
                title = if (it.won) "You won!" else "You lost",
                body = "Result: ${it.result.uppercase()}  ·  Payout: $BELI_SYMBOL${it.payout}",
                positive = it.won,
            )
        }
    }
}

@Composable
private fun CoinFace(
    bffResult: BffCoinFlipResponse?,
    revealedResult: BffCoinFlipResponse?,
    busy: Boolean,
) {
    var coinTurns by remember { mutableFloatStateOf(0f) }
    var lastResultKey by remember { mutableStateOf<String?>(null) }
    var landingAnim by remember { mutableStateOf(false) }
    val resultKey = bffResult?.let { "${it.result}:${it.won}:${it.coins}" }
    val density = LocalDensity.current.density

    // Spin during network wait
    LaunchedEffect(busy, resultKey) {
        if (busy && resultKey == null) {
            landingAnim = false
            while (isActive) {
                coinTurns += 360f
                delay(200)
            }
        }
    }

    // Land on server outcome
    LaunchedEffect(resultKey) {
        val result = bffResult
        if (result == null || resultKey == null || resultKey == lastResultKey) return@LaunchedEffect
        landingAnim = true
        val targetMod = if (result.result.equals("tails", ignoreCase = true)) 180f else 0f
        coinTurns = advanceToLanding(coinTurns, targetMod, extraSpins = 4)
        lastResultKey = resultKey
        delay(1600)
        if (isActive) landingAnim = false
    }

    val rotation by animateFloatAsState(
        targetValue = coinTurns,
        animationSpec = tween(
            durationMillis = if (landingAnim) 1600 else if (busy) 200 else 280,
            easing = if (landingAnim) FastOutSlowInEasing else LinearEasing,
        ),
        label = "coin",
    )

    // Parabolic toss height & drop shadow
    val isFlipping = busy || landingAnim
    val tossHeight by animateFloatAsState(
        targetValue = if (isFlipping) -42f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "tossHeight",
    )
    val shadowScale by animateFloatAsState(
        targetValue = if (isFlipping) 0.65f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "shadowScale",
    )

    val norm = rotation.norm360()
    val showingBack = norm > 90f && norm < 270f
    val settled = revealedResult != null

    val colors = when {
        settled && revealedResult.won -> listOf(GameColorEmerald, GameColorEmerald.copy(alpha = 0.75f))
        settled && !revealedResult.won -> listOf(GameColorCoral, GameColorCoral.copy(alpha = 0.75f))
        else -> listOf(GameColorGold, GameColorGoldLight)
    }
    val faceLetter = if (showingBack) "T" else "H"
    val faceName = if (showingBack) "TAILS" else "HEADS"
    val statusLine = when {
        settled -> if (revealedResult.won) "WIN" else "LOSE"
        busy -> "FLIPPING"
        else -> faceName
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .graphicsLayer {
                    translationY = tossHeight * density
                    rotationY = rotation
                    cameraDistance = 16f * density
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (showingBack) rotationY = 180f
                    }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(colors = colors))
                    .border(5.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        faceLetter,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 48.sp,
                    )
                    Text(
                        statusLine,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        }

        // Dynamic Drop Shadow
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size(width = (90 * shadowScale).dp, height = (14 * shadowScale).dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = if (isFlipping) 0.18f else 0.45f)),
        )
    }
}

// ── SUBGAME 3: Mines Sweeper ─────────────────────────────────────────────────

@Composable
private fun MinesGame(viewModel: GamesViewModel, state: GamesUiState) {
    var bet by remember { mutableStateOf(10) }
    val coins = state.status?.coins ?: 0
    val maxBet = min(coins, state.status?.config?.mines?.maxBet ?: 5000).coerceAtLeast(1)
    val game = state.minesState
    val busy = state.busyAction?.startsWith("mines") == true
    bet = bet.coerceIn(1, maxBet)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val isPlaying = game?.state == "playing"
        val showEndedBoard = game != null && !isPlaying && (game.flashMines || game.revealedTiles.isNotEmpty())

        if (game != null && !isPlaying) {
            val cashout = state.minesCashoutResult
            val revealWin = state.minesRevealResult?.takeIf { it.state == "won" }
            val totalReturned = cashout?.winAmount ?: revealWin?.winAmount ?: 0
            val profit = minesProfit(game.bet, totalReturned)

            ResultPanel(
                title = when (game.state) {
                    "lost" -> "Mine Hit!"
                    "won" -> "Board Cleared!"
                    "cashed_out" -> "Cashed Out!"
                    else -> "Round Ended"
                },
                body = when {
                    game.state == "lost" -> "Bet lost. Mines briefly revealed."
                    cashout != null -> {
                        val mult = formatMultiplier(cashout.multiplier)
                        if (profit > 0) "+$BELI_SYMBOL$profit profit · $BELI_SYMBOL$totalReturned returned (x$mult)"
                        else "$BELI_SYMBOL$totalReturned returned at x$mult"
                    }
                    revealWin != null -> {
                        if (profit > 0) "+$BELI_SYMBOL$profit profit · $BELI_SYMBOL$totalReturned returned"
                        else "Payout $BELI_SYMBOL$totalReturned"
                    }
                    else -> "Start a fresh board to play again."
                },
                positive = game.state != "lost",
            )

            if (showEndedBoard) {
                MinesBoard(game = game, busy = true, onReveal = {})
            }

            ArcadeOutlinedButton(
                text = "New Mines Round",
                onClick = viewModel::resetMines,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (game == null || !isPlaying) {
            BetStepper(bet = bet, maxBet = maxBet, onChange = { bet = it })
            RiskInfoRow("10 bombs", "40% of board", "Fixed house odds")

            ArcadeButton(
                text = "Start Mines Round ($BELI_SYMBOL$bet)",
                onClick = { viewModel.createMines(bet) },
                enabled = !busy && coins >= bet,
                containerColor = GameColorViolet,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
            )
        } else {
            val cashoutTotal = minesCashoutTotal(game.bet, game.currentMultiplier)
            val profit = minesProfit(game.bet, cashoutTotal)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosInfoChip("Bet", "$BELI_SYMBOL${game.bet}", AppColors.text, Modifier.weight(1f))
                IosInfoChip("Multiplier", "x${formatMultiplier(game.currentMultiplier)}", AppColors.accent, Modifier.weight(1f))
                IosInfoChip(
                    label = if (game.revealedTiles.isEmpty()) "Next" else "Profit",
                    value = if (game.revealedTiles.isEmpty()) "x${formatMultiplier(game.nextMultiplier)}" else "+$BELI_SYMBOL$profit",
                    accentColor = GameColorEmerald,
                    modifier = Modifier.weight(1f),
                )
            }

            MinesBoard(game = game, busy = busy, onReveal = viewModel::revealMinesTile)

            val pulseBorder = rememberPulsingScale(0.85f, 1.0f, 800)

            val label = if (profit > 0) {
                "Cash Out +$BELI_SYMBOL$profit  ($BELI_SYMBOL$cashoutTotal total)"
            } else {
                "Cash Out $BELI_SYMBOL$cashoutTotal"
            }

            ArcadeButton(
                text = label,
                onClick = viewModel::cashoutMines,
                enabled = !busy && game.revealedTiles.isNotEmpty(),
                containerColor = GameColorGold,
                contentColor = Color.Black,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (profit > 0) 2.dp else 0.dp,
                        color = if (profit > 0) GameColorGold.copy(alpha = pulseBorder) else Color.Transparent,
                        shape = RoundedCornerShape(16.dp),
                    ),
                height = 54.dp,
            )
        }
    }
}

@Composable
private fun MinesBoard(game: MinesGameState, busy: Boolean, onReveal: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(game.gridSize) { y ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(game.gridSize) { x ->
                    val index = y * game.gridSize + x
                    val revealed = index in game.revealedTiles
                    val mine = game.flashMines && index in game.mineTiles

                    val tileScale by animateFloatAsState(
                        targetValue = if (revealed || mine) 1.0f else 0.98f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "tileScale",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                scaleX = tileScale
                                scaleY = tileScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    mine -> GameColorCoral
                                    revealed -> GameColorEmerald
                                    else -> AppColors.surfaceVariant
                                },
                            )
                            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                            .bouncyClick(
                                enabled = !busy && game.state == "playing" && !revealed,
                                pressedScale = 0.90f,
                            ) { onReveal(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = when {
                                mine -> "💣"
                                revealed -> "💎"
                                else -> ""
                            },
                            label = "tileContent",
                        ) { emoji ->
                            Text(
                                emoji,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── SUBGAME 4: Crash Rocket ──────────────────────────────────────────────────

@Composable
private fun CrashGame(viewModel: GamesViewModel, state: GamesUiState) {
    var bet by remember { mutableStateOf(10) }
    val coins = state.status?.coins ?: 0
    val maxBet = min(coins, state.status?.config?.crash?.maxBet ?: 5000).coerceAtLeast(1)
    val game = state.crashState
    val busy = state.busyAction?.startsWith("crash") == true
    bet = bet.coerceIn(1, maxBet)

    if (game == null || game.state != "playing") {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            state.crashResult?.let {
                ResultPanel(
                    title = if (it.crashed) "Crashed!" else "Cashed Out!",
                    body = if (it.crashed) "Rocket crashed at x${formatMultiplier(it.crashPoint)}" else "Won $BELI_SYMBOL${it.payout} at x${formatMultiplier(it.multiplier)}",
                    positive = !it.crashed,
                )
                ArcadeOutlinedButton(
                    text = "New Crash Round",
                    onClick = viewModel::resetCrash,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            BetStepper(bet = bet, maxBet = maxBet, onChange = { bet = it })

            ArcadeButton(
                text = "Launch Rocket ($BELI_SYMBOL$bet)",
                onClick = { viewModel.startCrash(bet) },
                enabled = !busy && coins >= bet,
                containerColor = GameColorOrange,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
            )
        }
    } else {
        var now by remember(game.gameId) { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
        LaunchedEffect(game.gameId, game.state) {
            while (game.state == "playing") {
                now = Clock.System.now().toEpochMilliseconds()
                delay(60)
            }
        }
        val multiplier = crashMultiplier(game.startedAt, game.growthPerSecond, now)
        val progress = ((multiplier - 1.0) / 10.0).toFloat().coerceIn(0f, 1f)

        Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Live Rocket Trajectory Canvas
            CrashRocketCanvas(multiplier = multiplier, progress = progress)

            // Dynamic Cashout Button with Live Value
            val liveCashout = (game.bet * multiplier).toInt()
            ArcadeButton(
                text = "Cash Out $BELI_SYMBOL$liveCashout  (x${formatMultiplier(multiplier)})",
                onClick = viewModel::cashoutCrash,
                enabled = !busy,
                containerColor = GameColorGold,
                contentColor = Color.Black,
                modifier = Modifier.fillMaxWidth(),
                height = 56.dp,
            )
        }
    }
}

@Composable
private fun CrashRocketCanvas(multiplier: Double, progress: Float) {
    val textMeasurer = rememberTextMeasurer()
    val thrusterFlicker = rememberPulsingScale(0.7f, 1.3f, 120)

    Box(
        Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(AppColors.surface)
            .border(1.dp, GameColorOrange.copy(alpha = 0.35f), RoundedCornerShape(26.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = 30.dp.toPx()
            val w = size.width - pad * 2
            val h = size.height - pad * 2

            // Grid lines
            val gridColor = Color.White.copy(alpha = 0.05f)
            for (i in 1..4) {
                val y = pad + (h / 4f) * i
                drawLine(gridColor, Offset(pad, y), Offset(pad + w, y), 1f)
            }

            // Exponential Trajectory Curve
            val path = Path()
            val startX = pad
            val startY = pad + h
            path.moveTo(startX, startY)

            val headX = pad + w * progress.coerceIn(0.08f, 0.95f)
            val headY = pad + h * (1f - (progress * progress).coerceIn(0.08f, 0.92f))

            path.quadraticTo(pad + w * 0.4f, pad + h * 0.9f, headX, headY)

            // Neon stroke
            drawPath(
                path = path,
                color = GameColorOrange,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )

            // Rocket at tip
            val rocketStyle = TextStyle(fontSize = 32.sp)
            val measuredRocket = textMeasurer.measure("🚀", rocketStyle)
            drawText(
                measuredRocket,
                topLeft = Offset(headX - measuredRocket.size.width / 2f, headY - measuredRocket.size.height / 2f),
            )

            // Thruster exhaust flame
            drawCircle(
                color = GameColorGoldLight.copy(alpha = 0.8f),
                radius = 8.dp.toPx() * thrusterFlicker,
                center = Offset(headX - 18.dp.toPx(), headY + 12.dp.toPx()),
            )
        }

        // Big Live Multiplier
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "x${formatMultiplier(multiplier)}",
                color = GameColorOrange,
                fontSize = 52.sp,
                fontWeight = FontWeight.Black,
            )
            Text("Cash out before crash!", color = AppColors.textMuted, fontSize = 12.sp)
        }
    }
}

// ── SUBGAME 5: Higher / Lower ────────────────────────────────────────────────

@Composable
private fun HigherLowerGame(viewModel: GamesViewModel, state: GamesUiState) {
    val game = state.higherLowerState
    val busy = state.busyAction?.startsWith("higher") == true
    val entryCost = state.status?.config?.skillGames?.higherLowerEntryCost ?: 10

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (game == null || game.state != "playing") {
            state.higherLowerResult?.let { result ->
                ResultPanel(
                    title = if (result.correct) "Correct!" else "Game Over!",
                    body = "Streak: ${result.streak} 🔥 · Reward: $BELI_SYMBOL${result.reward}",
                    positive = result.correct,
                )

                // Show the final duel comparison if game finished
                if (game != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AnimeScoreCard(game.current, score = game.current.score, isRevealed = true, modifier = Modifier.weight(1f))
                        AnimeScoreCard(game.next, score = game.next.score, isRevealed = true, modifier = Modifier.weight(1f))
                    }
                }

                ArcadeOutlinedButton(
                    text = "New Higher/Lower Round",
                    onClick = viewModel::resetHigherLower,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ArcadeButton(
                text = "Start Duel ($BELI_SYMBOL$entryCost)",
                onClick = viewModel::startHigherLower,
                enabled = !busy,
                containerColor = AppColors.accent,
                contentColor = AppColors.onAccent,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
            )
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimeScoreCard(game.current, score = game.current.score, isRevealed = true, modifier = Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AppColors.surfaceVariant)
                        .border(1.dp, AppColors.border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("VS", color = AppColors.accent, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }

                AnimeScoreCard(
                    game.next,
                    score = game.next.score,
                    isRevealed = false,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                "Is the next anime rated higher or lower?",
                color = AppColors.text,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosInfoChip("Streak", "${game.streak} 🔥", AppColors.accent, Modifier.weight(1f))
                IosInfoChip("Entry", "$BELI_SYMBOL$entryCost", AppColors.text, Modifier.weight(1f))
                IosInfoChip("Reward", "Progressive", GameColorEmerald, Modifier.weight(1f))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ArcadeButton(
                    text = "Higher ▲",
                    onClick = { viewModel.answerHigherLower("higher") },
                    enabled = !busy,
                    containerColor = GameColorEmerald,
                    contentColor = Color.Black,
                    modifier = Modifier.weight(1f),
                    height = 52.dp,
                )
                ArcadeButton(
                    text = "Lower ▼",
                    onClick = { viewModel.answerHigherLower("lower") },
                    enabled = !busy,
                    containerColor = GameColorCoral,
                    contentColor = AppColors.text,
                    modifier = Modifier.weight(1f),
                    height = 52.dp,
                )
            }
        }
    }
}

@Composable
private fun AnimeScoreCard(anime: BffAnimeGameItem, score: Int, isRevealed: Boolean, modifier: Modifier = Modifier) {
    val animatedScore by animateIntAsState(
        targetValue = if (isRevealed) score else 0,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "scoreRoll",
    )

    Surface(
        modifier = modifier.height(260.dp),
        color = AppColors.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.border(1.dp, AppColors.border, RoundedCornerShape(22.dp))) {
            AsyncImage(
                model = anime.imageUrl,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            )
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    anime.title,
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (isRevealed) "Score: $animatedScore%" else "Score: ???",
                    color = AppColors.accent,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

// ── SUBGAME 6: Anime Guess ───────────────────────────────────────────────────

@Composable
private fun AnimeGuessGame(viewModel: GamesViewModel, state: GamesUiState) {
    val game = state.animeGuessState
    val result = state.animeGuessResult
    val busy = state.busyAction?.startsWith("guess") == true
    var typedAnswer by remember(game?.gameId) { mutableStateOf("") }
    var mode by remember { mutableStateOf("blur") }
    var guessSecondsLeft by remember(game?.gameId) { mutableStateOf(10) }
    val entryCost = state.status?.config?.skillGames?.animeGuessEntryCost ?: 12

    LaunchedEffect(game?.gameId, game?.state) {
        val activeGame = game ?: return@LaunchedEffect
        if (activeGame.state != "playing") return@LaunchedEffect
        guessSecondsLeft = 10
        while (guessSecondsLeft > 0 && activeGame.state == "playing") {
            delay(1000)
            guessSecondsLeft -= 1
        }
        if (guessSecondsLeft <= 0 && activeGame.state == "playing") {
            viewModel.answerAnimeGuess("")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (game == null || game.state != "playing") {
            result?.let {
                ResultPanel(
                    title = if (it.correct) "Correct!" else "Round Over!",
                    body = "${it.answer.title} · Reward: $BELI_SYMBOL${it.reward}",
                    positive = it.correct,
                )

                // High-res reveal poster
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(AppColors.surface)
                        .border(1.dp, AppColors.border, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = it.answer.imageUrl,
                        contentDescription = it.answer.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                ArcadeOutlinedButton(
                    text = "New Guess Round",
                    onClick = viewModel::resetAnimeGuess,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("blur", "pixel").forEach { item ->
                    ChoiceButton(item.replaceFirstChar { it.uppercase() }, mode == item, Modifier.weight(1f)) { mode = item }
                }
            }
            ArcadeButton(
                text = "Start Guess ($BELI_SYMBOL$entryCost)",
                onClick = { viewModel.startAnimeGuess(mode) },
                enabled = !busy,
                containerColor = GameColorCyan,
                contentColor = Color.Black,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
            )
        } else {
            // Live Countdown Bar
            val timerProgress = (guessSecondsLeft / 10f).coerceIn(0f, 1f)
            val timerColor = when {
                guessSecondsLeft > 5 -> AppColors.accent
                guessSecondsLeft > 2 -> GameColorGold
                else -> GameColorCoral
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Timer", color = AppColors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("${guessSecondsLeft}s remaining", color = timerColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { timerProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = timerColor,
                    trackColor = AppColors.surfaceVariant,
                )
            }

            GuessPoster(imageUrl = game.imageUrl, mode = game.mode)

            if (game.hints.isNotEmpty()) {
                Surface(
                    color = AppColors.surfaceVariant.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        game.hints.forEach { Text("💡  $it", color = AppColors.text, fontSize = 13.sp) }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = typedAnswer,
                    onValueChange = { typedAnswer = it },
                    placeholder = { Text("Anime title...", color = AppColors.textDim) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.surface,
                        unfocusedContainerColor = AppColors.surface.copy(alpha = 0.7f),
                        focusedBorderColor = AppColors.accent,
                        unfocusedBorderColor = AppColors.border,
                        focusedTextColor = AppColors.text,
                        unfocusedTextColor = AppColors.text,
                    ),
                )
                ArcadeButton(
                    text = "Hint (${game.hints.size}/2)",
                    onClick = { viewModel.revealGuessHint() },
                    enabled = !busy && guessSecondsLeft > 0 && game.hints.size < 2,
                    containerColor = GameColorCyan,
                    contentColor = Color.Black,
                    height = 48.dp,
                )
            }

            if (typedAnswer.isNotBlank()) {
                ArcadeButton(
                    text = "Submit Guess",
                    onClick = { viewModel.answerAnimeGuess(typedAnswer) },
                    enabled = !busy && guessSecondsLeft > 0,
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp,
                )
            }

            Text("Or choose one below:", color = AppColors.textMuted, fontSize = 12.sp)

            game.choices.forEachIndexed { index, choice ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .bouncyClick(enabled = !busy && guessSecondsLeft > 0) {
                            viewModel.answerAnimeGuess(animeId = choice.animeId)
                        },
                    color = AppColors.surface,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(AppColors.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(('A' + index).toString(), color = AppColors.accent, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                        Text(choice.title, color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuessPoster(imageUrl: String, mode: String) {
    val context = LocalPlatformContext.current
    val request = remember(imageUrl, mode) {
        val decodeSize = when (mode.lowercase()) {
            "pixel" -> CoilSize(10, 14)
            "blur" -> CoilSize(18, 26)
            else -> CoilSize.ORIGINAL
        }
        ImageRequest.Builder(context)
            .data(imageUrl)
            .size(decodeSize)
            .build()
    }
    val filter = when (mode.lowercase()) {
        "pixel" -> FilterQuality.None
        "blur" -> FilterQuality.Low
        else -> FilterQuality.Medium
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(AppColors.surface),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = request,
            contentDescription = "Anime guess poster",
            contentScale = ContentScale.Crop,
            filterQuality = filter,
            modifier = Modifier.fillMaxSize(),
        )
        if (mode.equals("blur", ignoreCase = true)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.55f),
                            ),
                        ),
                    ),
            )
        }
        if (mode.equals("pixel", ignoreCase = true)) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 16.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(Color.Black.copy(alpha = 0.18f), Offset(x, 0f), Offset(x, size.height), 1.5f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.18f), Offset(0f, y), Offset(size.width, y), 1.5f)
                    y += step
                }
            }
        }
    }
}

// ── SUBGAME 7: Anime Trivia ──────────────────────────────────────────────────

@Composable
private fun TriviaGame(viewModel: GamesViewModel, state: GamesUiState) {
    val game = state.triviaState
    val result = state.triviaResult
    val busy = state.busyAction?.startsWith("trivia") == true
    val entryCost = state.status?.config?.skillGames?.triviaEntryCost ?: 8

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (game == null || game.state != "playing") {
            result?.let {
                ResultPanel(
                    title = if (it.correct) "Correct!" else "Wrong!",
                    body = it.explanation,
                    positive = it.correct,
                )
                ArcadeOutlinedButton(
                    text = "New Trivia Round",
                    onClick = viewModel::resetTrivia,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ArcadeButton(
                text = "Start Trivia ($BELI_SYMBOL$entryCost)",
                onClick = viewModel::startTrivia,
                enabled = !busy,
                containerColor = GameColorEmerald,
                contentColor = Color.Black,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
            )
        } else {
            Surface(
                color = AppColors.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    game.question,
                    color = AppColors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(18.dp),
                )
            }

            game.choices.forEachIndexed { index, choice ->
                val selected = game.selectedIndex == index
                val correct = result?.correctIndex == index
                val choiceColor by animateColorAsState(
                    targetValue = when {
                        correct -> GameColorEmerald
                        selected && result != null -> GameColorCoral
                        else -> AppColors.surfaceVariant
                    },
                    label = "choiceBg",
                )
                val choiceBorderColor = when {
                    correct -> GameColorEmerald
                    selected && result != null -> GameColorCoral
                    else -> AppColors.border
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .bouncyClick(enabled = !busy && result == null) { viewModel.answerTrivia(index) },
                    color = choiceColor,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .border(1.dp, choiceBorderColor, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // A, B, C, D index circle
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (correct || selected) AppColors.text.copy(alpha = 0.25f) else AppColors.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            val letter = ('A' + index).toString()
                            Text(
                                letter,
                                color = if (correct || selected) AppColors.text else AppColors.textMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }

                        Text(
                            text = choice,
                            color = if (correct || selected) AppColors.text else AppColors.text,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )

                        if (correct) {
                            Icon(Icons.Default.Check, "Correct", tint = AppColors.text, modifier = Modifier.size(18.dp))
                        } else if (selected && result != null) {
                            Icon(Icons.Default.Close, "Wrong", tint = AppColors.text, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

// ── Retro AI Sensei Companion Modal ──────────────────────────────────────────

@Composable
private fun RetroAiSenseiModal(
    viewModel: GamesViewModel,
    state: GamesUiState,
    onDismiss: () -> Unit,
) {
    var promptInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.retroAiChat.size) {
        if (state.retroAiChat.isNotEmpty()) {
            listState.animateScrollToItem(state.retroAiChat.size - 1)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .clip(RoundedCornerShape(28.dp)),
            color = AppColors.surface,
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.5.dp, GameColorViolet.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                    .padding(18.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("👾", fontSize = 24.sp)
                        Column {
                            Text("Arcade Sensei AI", color = AppColors.text, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text("Your retro gaming assistant", color = AppColors.textMuted, fontSize = 11.sp)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close", tint = AppColors.textMuted)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Chat message stream
                if (state.retroAiChat.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text("🕹️", fontSize = 36.sp)
                            Text(
                                "Ask Sensei anything!",
                                color = AppColors.text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                            Text(
                                "Get tips on Anime Higher/Lower, trivia hints, or anime trivia lore.",
                                color = AppColors.textMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(8.dp))

                            // Quick suggestion chips
                            listOf(
                                "Give me a tip for Crash Rocket",
                                "How do I win Higher / Lower?",
                                "Recommend me a retro anime",
                            ).forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(AppColors.surfaceVariant)
                                        .border(1.dp, AppColors.border, RoundedCornerShape(999.dp))
                                        .bouncyClick {
                                            viewModel.sendRetroAiMessage(chip)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(chip, color = AppColors.text, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.retroAiChat) { msg ->
                            val isUser = msg.isUser
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 16.dp,
                                                topEnd = 16.dp,
                                                bottomStart = if (isUser) 16.dp else 4.dp,
                                                bottomEnd = if (isUser) 4.dp else 16.dp,
                                            )
                                        )
                                        .background(if (isUser) AppColors.accent else AppColors.surfaceVariant)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = msg.body,
                                        color = if (isUser) AppColors.onAccent else AppColors.text,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                        if (state.retroAiBusy) {
                            item {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = GameColorViolet,
                                        strokeWidth = 2.dp,
                                    )
                                    Text("Sensei is thinking...", color = AppColors.textMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Input bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        placeholder = { Text("Ask Sensei...", color = AppColors.textDim, fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AppColors.surfaceVariant,
                            unfocusedContainerColor = AppColors.surfaceVariant.copy(alpha = 0.7f),
                            focusedBorderColor = GameColorViolet,
                            unfocusedBorderColor = AppColors.border,
                            focusedTextColor = AppColors.text,
                            unfocusedTextColor = AppColors.text,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(GameColorViolet)
                            .bouncyClick(enabled = promptInput.isNotBlank() && !state.retroAiBusy) {
                                val text = promptInput
                                promptInput = ""
                                viewModel.sendRetroAiMessage(text)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

// ── Shared UI Widgets ────────────────────────────────────────────────────────

@Composable
private fun BetStepper(bet: Int, maxBet: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Wager", color = AppColors.textMuted, fontSize = 13.sp, modifier = Modifier.width(52.dp))
            StepButton("-", enabled = bet > 1) { onChange((bet - 5).coerceAtLeast(1)) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.surface)
                    .border(1.dp, AppColors.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$BELI_SYMBOL${formatBerries(bet)}",
                    color = AppColors.accent,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                )
            }
            StepButton("+", enabled = bet < maxBet) { onChange((bet + 5).coerceAtMost(maxBet)) }
        }

        // Quick Bet Chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(10, 25, 50, 100).forEach { value ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppColors.surface)
                        .border(1.dp, AppColors.border, RoundedCornerShape(999.dp))
                        .bouncyClick(enabled = maxBet >= value) {
                            onChange(value.coerceAtMost(maxBet).coerceAtLeast(1))
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$BELI_SYMBOL$value", color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(AppColors.surfaceVariant)
            .border(1.dp, AppColors.border, CircleShape)
            .bouncyClick(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontWeight = FontWeight.Black, color = if (enabled) AppColors.text else AppColors.textDim, fontSize = 18.sp)
    }
}

@Composable
private fun ChoiceButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) AppColors.accent else AppColors.surface,
        animationSpec = tween(180),
        label = "choiceBtnBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) AppColors.onAccent else AppColors.text,
        animationSpec = tween(180),
        label = "choiceBtnFg",
    )

    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(999.dp))
            .bouncyClick(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, if (selected) AppColors.accent else AppColors.border, RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun RiskInfoRow(left: String, center: String, right: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(left, center, right).forEach { label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.surface.copy(alpha = 0.7f))
                    .border(1.dp, AppColors.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = AppColors.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

private fun crashMultiplier(startedAt: String, growthPerSecond: Double, nowMs: Long): Double {
    val startedMs = runCatching { Instant.parse(startedAt).toEpochMilliseconds() }
        .getOrDefault(nowMs)
    val elapsed = ((nowMs - startedMs).coerceAtLeast(0)).toDouble() / 1000.0
    return (1.0 + elapsed * growthPerSecond).coerceAtMost(50.0)
}

private fun formatMultiplier(value: Double): String {
    val cents = (value * 100).toLong()
    val whole = cents / 100
    val frac = kotlin.math.abs(cents % 100)
    return "$whole.${if (frac < 10) "0$frac" else "$frac"}"
}

private fun formatBerries(amount: Int): String =
    amount.toString().reversed().chunked(3).joinToString(",").reversed()
