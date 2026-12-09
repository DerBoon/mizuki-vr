package com.r3ap3redit.anisurgex.screens.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import com.r3ap3redit.anisurgex.data.models.BffAnimeGameItem
import com.r3ap3redit.anisurgex.data.models.BffCoinFlipResponse
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.screens.settings.BELI_SYMBOL
import com.r3ap3redit.anisurgex.theme.AppColors
import kotlin.math.min

// ── Theme-aware accent palette ─────────────────────────────────────────────────
// Games uses the app theme's accent as primary, with computed complementary colors.
private val IosNeonLime: Color get() = AppColors.accent
private val IosIceBlue = Color(0xFF93C5FD)
private val IosElectricViolet = Color(0xFFC084FC)
private val IosEmerald = Color(0xFF34D399)
private val IosCoralRed = Color(0xFFFB7185)
private val IosAmberGold = Color(0xFFFBBF24)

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
    val badge: String?,
    val accent: Color,
    val playersCount: String,
    val iconEmoji: String,
) {
    Wheel("Berry Wheel", "Daily free spin & prizes", GameCategory.Helper, "FREE DAILY", IosAmberGold, "98.4K Plays", "🎡"),
    HigherLower("Higher / Lower", "Compare ratings & build streaks", GameCategory.PlayFun, "HOT", IosNeonLime, "124.8K Plays", "⚔️"),
    Guess("Anime Guess", "Timed blur & pixel poster rounds", GameCategory.PlayFun, "POPULAR", IosIceBlue, "87.3K Plays", "🎨"),
    Mines("Mines Sweeper", "Reveal safe gems & cash out", GameCategory.Helper, "BETA", IosElectricViolet, "64.9K Plays", "💣"),
    Coin("Coin Flip", "Pick a side & wager Berries", GameCategory.Helper, "1.72x", IosCoralRed, "45.1K Plays", "🪙"),
    Crash("Crash Rocket", "Cash out before rocket breaks", GameCategory.Helper, "50x MAX", Color(0xFFFF8A65), "52.0K Plays", "🚀"),
    Trivia("Anime Trivia", "Test knowledge for rewards", GameCategory.PlayFun, "REWARDS", IosEmerald, "110.5K Plays", "🧠"),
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

private val fallbackWheelSegments = listOf(
    WheelSegmentUi("Try Again", 0, Color(0xFFFF3B5C)),
    WheelSegmentUi("฿1", 1, Color(0xFF3B82F6)),
    WheelSegmentUi("฿3", 3, Color(0xFF10B981)),
    WheelSegmentUi("฿5", 5, Color(0xFFF59E0B)),
    WheelSegmentUi("฿10", 10, Color(0xFF8B5CF6)),
    WheelSegmentUi("฿25", 25, Color(0xFF06B6D4)),
    WheelSegmentUi("฿50", 50, Color(0xFFEF4444)),
    WheelSegmentUi("JACKPOT", 100, Color(0xFFEC4899)),
)

@Composable
fun GamesScreen(
    viewModel: GamesViewModel,
    onBack: () -> Unit,
    onBuyBerries: () -> Unit = {},
    onExit: () -> Unit = {},
) {
    val state = viewModel.state
    var selectedGame by remember { mutableStateOf<GameKind?>(null) }
    PlatformBackHandler(enabled = selectedGame != null) {
        selectedGame = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ─── Clean iOS Header ──────────────────────────────────────────
            IosGamesHeader(
                state = state,
                selectedGame = selectedGame,
                onBack = {
                    if (selectedGame == null) onBack() else selectedGame = null
                },
                onRefresh = { viewModel.loadStatus() },
                onBuyBerries = onBuyBerries,
                onExit = onExit,
            )

            // ─── Banners ───────────────────────────────────────────────────
            state.error?.let { error ->
                MessageBand(text = error, color = AppColors.error, onDismiss = viewModel::clearError)
            }
            state.toast?.let { toast ->
                MessageBand(text = toast, color = AppColors.accent, onDismiss = viewModel::clearToast)
            }

            // ─── Loading state ─────────────────────────────────────────────
            if (state.loading && state.status == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.5.dp)
                }
                return@Column
            }

            // ─── Content with animated transition ──────────────────────────
            AnimatedContent(
                targetState = selectedGame,
                label = "games-nav",
                transitionSpec = {
                    if (targetState != null) {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(280)) { it / 4 })
                            .togetherWith(fadeOut(tween(180)))
                    } else {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(280)) { -it / 4 })
                            .togetherWith(fadeOut(tween(180)))
                    }
                },
            ) { game ->
                if (game == null) {
                    IosGamesLobby(
                        state = state,
                        onSelect = { selectedGame = it },
                        onBuyBerries = onBuyBerries,
                    )
                } else {
                    IosGameDetailWrapper(
                        game = game,
                        viewModel = viewModel,
                        state = state,
                    )
                }
            }
        }
    }
}

@Composable
private fun IosGamesHeader(
    state: GamesUiState,
    selectedGame: GameKind?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onBuyBerries: () -> Unit,
    onExit: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Back button — clean circle
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, "Back",
                tint = AppColors.text,
                modifier = Modifier.size(20.dp),
            )
        }

        // Centered title
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = selectedGame?.title ?: "Arcade",
                color = AppColors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Right side: balance + refresh
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Balance pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(AppColors.surfaceVariant)
                    .clickable(onClick = onBuyBerries)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(BELI_SYMBOL, color = AppColors.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(formatBerries(state.status?.coins ?: 0), color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            if (selectedGame == null) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Default.Refresh, "Refresh", tint = AppColors.textMuted, modifier = Modifier.size(18.dp))
                }
            }

            if (com.r3ap3redit.anisurgex.platform.isDesktopPlatform) {
                com.r3ap3redit.anisurgex.platform.WindowManagementButtons(onClose = onExit)
            }
        }
    }
}

@Composable
private fun MessageBand(
    text: String,
    color: Color,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        TextButton(onClick = onDismiss) { Text("OK", color = color, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun IosGamesLobby(
    state: GamesUiState,
    onSelect: (GameKind) -> Unit,
    onBuyBerries: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Bento Featured Hero Card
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

        // iOS Search Field
        IosSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
        )

        // Discover section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedCategory?.label ?: "Discover",
                color = AppColors.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "See all",
                color = AppColors.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        // Asymmetric Bento Game Cards Grid
        BentoAsymmetricGameGrid(onSelect = onSelect)

        // Stats
        IosStatsStrip(state)

        // Active Sessions
        ActiveSessionsStrip(state)

        // All Games List
        Text(
            text = "All Games",
            color = AppColors.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )

        IosListGameRows(
            games = filteredGames,
            onSelect = onSelect,
        )

        Spacer(Modifier.height(30.dp))
    }
}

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
    val bg = if (selected) AppColors.accent else AppColors.surface
    val fg = if (selected) AppColors.onAccent else AppColors.text
    val border = if (selected) AppColors.accent else AppColors.border

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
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

@Composable
private fun BentoHeroSpotlight(
    canFreeWheel: Boolean,
    onWheelClick: () -> Unit,
    onHigherLowerClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = if (canFreeWheel) onWheelClick else onHigherLowerClick),
        color = AppColors.surface,
        shape = RoundedCornerShape(28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AppColors.surfaceVariant,
                            AppColors.surface,
                        ),
                    ),
                )
                .border(1.dp, AppColors.border, RoundedCornerShape(28.dp))
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AppColors.accent)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            if (canFreeWheel) "FREE SPIN READY" else "FEATURED GAME",
                            color = AppColors.onAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (canFreeWheel) "Berry Daily Wheel" else "Anime Higher / Lower",
                            color = AppColors.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            if (canFreeWheel) "Spin daily for free Berries & prize rewards" else "Compare anime ratings & build global streaks",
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
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(AppColors.accent.copy(alpha = 0.15f))
                        .border(2.dp, AppColors.accent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (canFreeWheel) "🎡" else "⚔️",
                        fontSize = 42.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoAsymmetricGameGrid(
    onSelect: (GameKind) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Tall Left Card (Higher / Lower - Neon Lime Bento Card)
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(230.dp)
                .clip(RoundedCornerShape(28.dp))
                .clickable { onSelect(GameKind.HigherLower) },
            color = IosNeonLime,
            shape = RoundedCornerShape(28.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("⚔️", fontSize = 18.sp)
                        }
                        Text("↗", color = Color.Black, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text("HOT", color = IosNeonLime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            "Higher / Lower",
                            color = Color.Black,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "Rating score duel",
                            color = Color.Black.copy(alpha = 0.7f),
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
            // Top Right Card (Anime Guess - Ice Blue Bento Card)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(109.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onSelect(GameKind.Guess) },
                color = IosIceBlue,
                shape = RoundedCornerShape(24.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("🎨", fontSize = 16.sp)
                            Text("↗", color = Color(0xFF0F172A), fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text("Anime Guess", color = Color(0xFF0F172A), fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("Blur & Pixel rounds", color = Color(0xFF334155), fontSize = 10.sp)
                        }
                    }
                }
            }

            // Bottom Right Card (Mines Sweeper - Electric Violet Bento Card)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(109.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onSelect(GameKind.Mines) },
                color = IosElectricViolet,
                shape = RoundedCornerShape(24.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("💣", fontSize = 16.sp)
                            Text("↗", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text("Mines Sweeper", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("Reveal gems & cash out", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosStatsStrip(state: GamesUiState) {
    val status = state.status
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IosStatWidget("Earned", "${BELI_SYMBOL}${formatBerries(status?.totalEarned ?: 0)}", "📈", Color(0xFF4ADE80), Modifier.weight(1f))
        IosStatWidget("Lost", "${BELI_SYMBOL}${formatBerries(status?.totalLost ?: 0)}", "📉", Color(0xFFF87171), Modifier.weight(1f))
        IosStatWidget("Best Streak", "${status?.bestStreak ?: 0}", "🔥", IosAmberGold, Modifier.weight(1f))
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

@Composable
private fun ActiveSessionsStrip(state: GamesUiState) {
    val active = state.status?.activeSessions.orEmpty()
    if (active.isEmpty()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.surface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, AppColors.accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    "${active.size} active round${if (active.size == 1) "" else "s"} in progress",
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Text(
                    "Resume your round to cash out Berries",
                    color = AppColors.textMuted,
                    fontSize = 12.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.accent)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Active", color = AppColors.onAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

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
                    .clickable { onSelect(game) },
                color = AppColors.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AppColors.border, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(game.accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(game.iconEmoji, fontSize = 20.sp)
                    }

                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(game.title, color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            game.badge?.let { badgeText ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(game.accent)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(badgeText, color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        Text(game.subtitle, color = AppColors.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = { onSelect(game) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.surfaceVariant,
                            contentColor = AppColors.text,
                        ),
                    ) {
                        Text("Play", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun IosGameDetailWrapper(
    game: GameKind,
    viewModel: GamesViewModel,
    state: GamesUiState,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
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

// ── Clean iOS Glass Info Chip Helper for Subgame Round Headers ──────────────

@Composable
private fun IosInfoChip(
    label: String,
    value: String,
    accentColor: Color = AppColors.text,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(56.dp),
        color = AppColors.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, color = AppColors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                if (value.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(value, color = accentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

// ── Sub-Game Implementations (Ultra-Refined Apple iOS Glass Design) ─────────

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
    var spinRotation by remember { mutableStateOf(0f) }
    var lastSpinKey by remember { mutableStateOf<String?>(null) }
    var revealedSpinKey by remember { mutableStateOf<String?>(null) }
    val resultKey = state.wheelResult?.let { "${it.prize}:${it.prizeLabel}:${it.coins}" }
    LaunchedEffect(busy, resultKey) {
        if (busy) {
            revealedSpinKey = null
            spinRotation += 1260f
        } else if (resultKey != null && resultKey != lastSpinKey) {
            revealedSpinKey = null
            val segmentIndex = segments.indexOfFirst { it.prize == state.wheelResult.prize }
                .takeIf { it >= 0 }
                ?: 0
            val sweep = 360f / segments.size
            val targetInsideSegment = segmentIndex * sweep + sweep / 2f
            spinRotation += 1080f + (360f - targetInsideSegment)
            lastSpinKey = resultKey
        }
    }
    LaunchedEffect(resultKey) {
        if (resultKey == null) {
            revealedSpinKey = null
        } else {
            delay(2300)
            revealedSpinKey = resultKey
        }
    }
    val rotation by animateFloatAsState(
        targetValue = spinRotation,
        animationSpec = tween(if (busy) 1200 else 2200),
        label = "wheel",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // ─── Premium Wheel Container ───────────────────────────────────
        val textMeasurer = rememberTextMeasurer()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppColors.accent.copy(alpha = 0.06f),
                            AppColors.surface,
                            AppColors.background,
                        ),
                    ),
                )
                .border(1.dp, AppColors.accent.copy(alpha = 0.15f), RoundedCornerShape(32.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f - 14f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val sweep = 360f / segments.size

                    // Outer glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = c,
                            radius = r + 20f,
                        ),
                        radius = r + 20f,
                        center = c,
                    )

                    // Gold outer rim
                    drawCircle(
                        color = Color(0xFFD4A446),
                        radius = r + 6f,
                        center = c,
                        style = Stroke(10f),
                    )
                    drawCircle(
                        color = Color(0xFFF5D472).copy(alpha = 0.5f),
                        radius = r + 10f,
                        center = c,
                        style = Stroke(2f),
                    )

                    rotate(rotation, c) {
                        segments.forEachIndexed { index, segment ->
                            // Draw segment
                            drawArc(
                                color = segment.color,
                                startAngle = -90f + index * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2, r * 2),
                                style = Fill,
                            )
                            // Inner shadow on each segment edge
                            drawArc(
                                color = Color.Black.copy(alpha = 0.2f),
                                startAngle = -90f + index * sweep,
                                sweepAngle = 1f,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2, r * 2),
                                style = Fill,
                            )
                        }

                        // Draw text labels on each segment
                        segments.forEachIndexed { index, segment ->
                            val angle = -90f + index * sweep + sweep / 2f
                            val rad = Math.toRadians(angle.toDouble()).toFloat()
                            val textR = r * 0.62f
                            val tx = c.x + textR * kotlin.math.cos(rad)
                            val ty = c.y + textR * kotlin.math.sin(rad)

                            val labelStyle = TextStyle(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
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

                    // Inner dark ring (depth)
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.3f),
                        radius = r * 0.22f,
                        center = c,
                    )
                    // Center hub - gold
                    drawCircle(Color(0xFFD4A446), r * 0.17f, c)
                    drawCircle(Color(0xFFF5D472), r * 0.12f, c)
                    drawCircle(Color.White.copy(alpha = 0.25f), r * 0.12f, c, style = Stroke(1.5f))

                    // Pointer triangle
                    val pointer = Path().apply {
                        moveTo(c.x - 14f, c.y - r - 4f)
                        lineTo(c.x + 14f, c.y - r - 4f)
                        lineTo(c.x, c.y - r + 22f)
                        close()
                    }
                    drawPath(pointer, Color(0xFFD4A446))
                    drawPath(pointer, Color.White.copy(alpha = 0.6f), style = Stroke(2f))
                }
                if (busy) {
                    CircularProgressIndicator(
                        color = AppColors.accent,
                        modifier = Modifier.size(44.dp),
                        strokeWidth = 3.dp,
                    )
                }
            }
        }

        // ─── Result Panel ──────────────────────────────────────────────
        state.wheelResult?.takeIf { revealedSpinKey == resultKey }?.let {
            ResultPanel(
                title = it.prizeLabel,
                body = if (it.prize > 0) "+$BELI_SYMBOL${it.prize}" else "Spin again tomorrow or spend Berries.",
                positive = it.prize > 0,
            )
        }

        // ─── Action Buttons ────────────────────────────────────────────
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { viewModel.spinWheel(true) },
                enabled = !busy && status?.canFreeWheel == true,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent,
                    disabledContainerColor = AppColors.surfaceVariant,
                    disabledContentColor = AppColors.textDim,
                ),
            ) {
                Text(
                    if (status?.canFreeWheel == true) "🎰  Free Spin" else "Used Today",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
            Button(
                onClick = { viewModel.spinWheel(false) },
                enabled = !busy && (status?.coins ?: 0) >= (status?.config?.wheel?.paidSpinCost ?: 8),
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IosElectricViolet,
                    contentColor = Color.White,
                    disabledContainerColor = AppColors.surfaceVariant,
                    disabledContentColor = AppColors.textDim,
                ),
            ) {
                Text("✨  Spin ${BELI_SYMBOL}${status?.config?.wheel?.paidSpinCost ?: 8}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        // ─── Prize Breakdown Card ──────────────────────────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AppColors.surface,
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, AppColors.border, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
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
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

@Composable
private fun CoinFlipGame(viewModel: GamesViewModel, state: GamesUiState) {
    var bet by remember { mutableStateOf(10) }
    var choice by remember { mutableStateOf("heads") }
    val coins = state.status?.coins ?: 0
    val maxBet = min(coins, state.status?.config?.coinFlip?.maxBet ?: 5000).coerceAtLeast(1)
    val busy = state.busyAction == "coin"
    var revealedCoinKey by remember { mutableStateOf<String?>(null) }
    val coinResultKey = state.coinFlipResult?.let { "${it.result}:${it.won}:${it.coins}" }
    LaunchedEffect(busy, coinResultKey) {
        if (busy || coinResultKey == null) {
            revealedCoinKey = null
        } else {
            delay(1400)
            revealedCoinKey = coinResultKey
        }
    }
    val visibleCoinResult = state.coinFlipResult?.takeIf { revealedCoinKey == coinResultKey }
    bet = bet.coerceIn(1, maxBet)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Choice selector
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceButton("🪙  Heads", choice == "heads", Modifier.weight(1f)) { choice = "heads" }
            ChoiceButton("🪙  Tails", choice == "tails", Modifier.weight(1f)) { choice = "tails" }
        }

        CoinFace(result = visibleCoinResult, spinResult = state.coinFlipResult, choice = choice, busy = busy)
        BetStepper(bet = bet, maxBet = maxBet, onChange = { bet = it })

        // Payout info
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
                    "${BELI_SYMBOL}${(bet * (state.status?.config?.coinFlip?.payoutMultiplier ?: 1.72)).toInt()}  (×${state.status?.config?.coinFlip?.payoutMultiplier ?: 1.72})",
                    color = AppColors.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Button(
            onClick = { viewModel.flipCoin(bet, choice) },
            enabled = !busy && coins >= bet,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IosCoralRed,
                contentColor = Color.White,
                disabledContainerColor = AppColors.surfaceVariant,
                disabledContentColor = AppColors.textDim,
            ),
        ) {
            if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("🎲  Flip Coin", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        visibleCoinResult?.let {
            ResultPanel(
                title = if (it.won) "You won!" else "You lost",
                body = "Result: ${it.result.uppercase()}  ·  Payout: ${BELI_SYMBOL}${it.payout}",
                positive = it.won,
            )
        }
    }
}

@Composable
private fun CoinFace(result: BffCoinFlipResponse?, spinResult: BffCoinFlipResponse?, choice: String, busy: Boolean) {
    var coinTurns by remember { mutableStateOf(0f) }
    var lastResultKey by remember { mutableStateOf<String?>(null) }
    val resultKey = spinResult?.let { "${it.result}:${it.won}:${it.coins}" }
    LaunchedEffect(busy, resultKey) {
        if (busy) {
            coinTurns += 900f
        } else if (resultKey != null && resultKey != lastResultKey) {
            val finalSide = if (spinResult.result == "tails") 180f else 0f
            coinTurns = (coinTurns + 1080f).let { base ->
                base - (base % 360f) + finalSide
            }
            lastResultKey = resultKey
        }
    }
    val rotation by animateFloatAsState(
        targetValue = coinTurns,
        animationSpec = tween(if (busy) 900 else 1300),
        label = "coin",
    )
    Box(
        modifier = Modifier
            .size(150.dp)
            .graphicsLayer { rotationY = rotation }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (result?.won == true) {
                        listOf(Color(0xFF4ADE80), Color(0xFF16A34A))
                    } else if (result != null) {
                        listOf(IosCoralRed, Color(0xFFBE123C))
                    } else {
                        listOf(Color(0xFFFCD34D), Color(0xFFD97706))
                    },
                ),
            )
            .border(5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (result?.result ?: choice) {
                    "heads" -> "H"
                    "tails" -> "T"
                    else -> "?"
                },
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 48.sp,
            )
            Text(
                result?.let { if (it.won) "WIN" else "LOSE" } ?: choice.uppercase(),
                color = Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }
    }
}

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
            val totalReturned = cashout?.winAmount
                ?: revealWin?.winAmount
                ?: 0
            val profit = minesProfit(game.bet, totalReturned)
            ResultPanel(
                title = when (game.state) {
                    "lost" -> "Mine hit"
                    "won" -> "Board cleared"
                    "cashed_out" -> "Cashed out"
                    else -> "Round ended"
                },
                body = when {
                    game.state == "lost" -> "Bet lost. Mines flash for ~1s."
                    cashout != null -> {
                        val mult = formatMultiplier(cashout.multiplier)
                        if (profit > 0) {
                            "+${BELI_SYMBOL}$profit profit · ${BELI_SYMBOL}$totalReturned returned (x$mult)"
                        } else {
                            "${BELI_SYMBOL}$totalReturned returned at x$mult"
                        }
                    }
                    revealWin != null -> {
                        if (profit > 0) {
                            "+${BELI_SYMBOL}$profit profit · ${BELI_SYMBOL}$totalReturned returned"
                        } else {
                            "Payout ${BELI_SYMBOL}$totalReturned"
                        }
                    }
                    else -> "Start a fresh board."
                },
                positive = game.state != "lost",
            )
            if (showEndedBoard) {
                MinesBoard(game = game, busy = true, onReveal = {})
            }
            OutlinedButton(onClick = viewModel::resetMines, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                Text("New Mines Round", color = AppColors.text)
            }
        }

        if (game == null || !isPlaying) {
            BetStepper(bet = bet, maxBet = maxBet, onChange = { bet = it })
            RiskInfoRow("10 bombs", "40% of board", "Fixed house odds")
            Button(
                onClick = { viewModel.createMines(bet) },
                enabled = !busy && coins >= bet,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosElectricViolet, contentColor = Color.White),
            ) {
                Text("Start Mines", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            val cashoutTotal = minesCashoutTotal(game.bet, game.currentMultiplier)
            val profit = minesProfit(game.bet, cashoutTotal)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosInfoChip("Bet", "${BELI_SYMBOL}${game.bet}", Color.White, Modifier.weight(1f))
                IosInfoChip("Multiplier", "x${formatMultiplier(game.currentMultiplier)}", IosNeonLime, Modifier.weight(1f))
                IosInfoChip(
                    label = if (game.revealedTiles.isEmpty()) "Next" else "Profit",
                    value = if (game.revealedTiles.isEmpty()) "x${formatMultiplier(game.nextMultiplier)}" else "+${BELI_SYMBOL}$profit",
                    accentColor = IosEmerald,
                    modifier = Modifier.weight(1f),
                )
            }
            MinesBoard(game = game, busy = busy, onReveal = viewModel::revealMinesTile)
            Button(
                onClick = viewModel::cashoutMines,
                enabled = !busy && game.revealedTiles.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosAmberGold, contentColor = Color.Black),
            ) {
                val label = if (profit > 0) {
                    "Cash Out +${BELI_SYMBOL}$profit  (${BELI_SYMBOL}$cashoutTotal total)"
                } else {
                    "Cash Out ${BELI_SYMBOL}$cashoutTotal"
                }
                Text(label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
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
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    mine -> IosCoralRed
                                    revealed -> IosEmerald
                                    else -> AppColors.surface.copy(alpha = 0.8f)
                                },
                            )
                            .border(1.dp, AppColors.border, RoundedCornerShape(16.dp))
                            .clickable(enabled = !busy && game.state == "playing" && !revealed) { onReveal(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when {
                                mine -> "💣"
                                revealed -> "💎"
                                else -> ""
                            },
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
                    title = if (it.crashed) "Crashed" else "Cashed out",
                    body = if (it.crashed) "Crash point x${formatMultiplier(it.crashPoint)}" else "Payout ${BELI_SYMBOL}${it.payout} at x${formatMultiplier(it.multiplier)}",
                    positive = !it.crashed,
                )
                OutlinedButton(onClick = viewModel::resetCrash, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                    Text("New Crash Round", color = AppColors.text)
                }
            }
            BetStepper(bet = bet, maxBet = maxBet, onChange = { bet = it })
            Button(
                onClick = { viewModel.startCrash(bet) },
                enabled = !busy && coins >= bet,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A65), contentColor = Color.Black),
            ) {
                Text("Start Crash", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    } else {
        var now by remember(game.gameId) { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
        LaunchedEffect(game.gameId, game.state) {
            while (game.state == "playing") {
                now = Clock.System.now().toEpochMilliseconds()
                delay(80)
            }
        }
        val multiplier = crashMultiplier(game.startedAt, game.growthPerSecond, now)
        val progress = ((multiplier - 1.0) / 10.0).toFloat().coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AppColors.surface,
                                Color(0xFFFF8A65).copy(alpha = 0.08f),
                            ),
                        ),
                    )
                    .border(1.dp, Color(0xFFFF8A65).copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🚀", fontSize = 36.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("x${formatMultiplier(multiplier)}", color = Color(0xFFFF8A65), fontSize = 52.sp, fontWeight = FontWeight.Black)
                    Text("Cash out before it crashes!", color = AppColors.textMuted, fontSize = 12.sp)
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                color = Color(0xFFFF8A65),
                trackColor = AppColors.surface,
            )
            Button(
                onClick = viewModel::cashoutCrash,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosAmberGold, contentColor = Color.Black),
            ) {
                Text("Cash Out ${BELI_SYMBOL}${(game.bet * multiplier).toInt()}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun HigherLowerGame(viewModel: GamesViewModel, state: GamesUiState) {
    val game = state.higherLowerState
    val busy = state.busyAction?.startsWith("higher") == true
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (game == null || game.state != "playing") {
            state.higherLowerResult?.let {
                ResultPanel(
                    title = if (it.correct) "Correct!" else "Wrong",
                    body = "Streak ${it.streak}. Reward ${BELI_SYMBOL}${it.reward}.",
                    positive = it.correct,
                )
                OutlinedButton(onClick = viewModel::resetHigherLower, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                    Text("New Higher/Lower Round", color = AppColors.text)
                }
            }
            Button(
                onClick = viewModel::startHigherLower,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosNeonLime, contentColor = Color.Black),
            ) {
                Text("Start Round (${BELI_SYMBOL}${state.status?.config?.skillGames?.higherLowerEntryCost ?: 10})", fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimeScoreCard(game.current, showScore = true, modifier = Modifier.weight(1f))
                AnimeScoreCard(game.next, showScore = state.higherLowerResult?.correct == false, modifier = Modifier.weight(1f))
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
                IosInfoChip("Streak", "${game.streak}", IosNeonLime, Modifier.weight(1f))
                IosInfoChip("Entry", "${BELI_SYMBOL}${state.status?.config?.skillGames?.higherLowerEntryCost ?: 10}", Color.White, Modifier.weight(1f))
                IosInfoChip("Reward", "Scales", IosEmerald, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.answerHigherLower("higher") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosEmerald, contentColor = Color.Black),
                ) { Text("Higher ▲", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                Button(
                    onClick = { viewModel.answerHigherLower("lower") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosCoralRed, contentColor = Color.White),
                ) { Text("Lower ▼", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }
    }
}

@Composable
private fun AnimeScoreCard(anime: BffAnimeGameItem, showScore: Boolean, modifier: Modifier = Modifier) {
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
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(anime.title, color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (showScore) "Score ${anime.score}%" else "Score ??", color = AppColors.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun AnimeGuessGame(viewModel: GamesViewModel, state: GamesUiState) {
    val game = state.animeGuessState
    val result = state.animeGuessResult
    val busy = state.busyAction?.startsWith("guess") == true
    var typedAnswer by remember(game?.gameId) { mutableStateOf("") }
    var mode by remember { mutableStateOf("blur") }
    var guessSecondsLeft by remember(game?.gameId) { mutableStateOf(6) }

    LaunchedEffect(game?.gameId, game?.state) {
        val activeGame = game ?: return@LaunchedEffect
        if (activeGame.state != "playing") return@LaunchedEffect
        guessSecondsLeft = 6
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
                    title = if (it.correct) "Correct!" else "Revealed",
                    body = "${it.answer.title}  Reward ${BELI_SYMBOL}${it.reward}",
                    positive = it.correct,
                )
                OutlinedButton(onClick = viewModel::resetAnimeGuess, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                    Text("New Guess Round", color = AppColors.text)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("blur", "pixel").forEach { item ->
                    ChoiceButton(item.replaceFirstChar { it.uppercase() }, mode == item, Modifier.weight(1f)) { mode = item }
                }
            }
            Button(
                onClick = { viewModel.startAnimeGuess(mode) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosIceBlue, contentColor = Color(0xFF0F172A)),
            ) {
                Text("Start Guess (${BELI_SYMBOL}${state.status?.config?.skillGames?.animeGuessEntryCost ?: 12})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosInfoChip("Timer", "${guessSecondsLeft}s", IosNeonLime, Modifier.weight(1f))
                IosInfoChip("Entry", "${BELI_SYMBOL}${state.status?.config?.skillGames?.animeGuessEntryCost ?: 12}", Color.White, Modifier.weight(1f))
                IosInfoChip("Rule", "No repeats", IosIceBlue, Modifier.weight(1f))
            }
            GuessPoster(imageUrl = game.imageUrl, mode = game.mode)
            if (game.hints.isNotEmpty()) {
                Surface(color = AppColors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        game.hints.forEach { Text(it, color = AppColors.textMuted, fontSize = 13.sp) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = typedAnswer,
                    onValueChange = { typedAnswer = it },
                    placeholder = { Text("Anime title...", color = Color(0xFF7A9E7B)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.surface,
                        unfocusedContainerColor = AppColors.surface.copy(alpha = 0.7f),
                        focusedBorderColor = IosNeonLime,
                        unfocusedBorderColor = AppColors.border,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                )
                Button(
                    onClick = { viewModel.revealGuessHint() },
                    enabled = !busy && guessSecondsLeft > 0 && game.hints.size < 2,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosIceBlue, contentColor = Color(0xFF0F172A)),
                ) { Text("Hint") }
            }
            Button(
                onClick = { viewModel.answerAnimeGuess(typedAnswer) },
                enabled = !busy && guessSecondsLeft > 0 && typedAnswer.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosNeonLime, contentColor = Color.Black),
            ) { Text("Submit Guess", fontWeight = FontWeight.Bold) }
            Text("Or choose one:", color = AppColors.textMuted, fontSize = 12.sp)
            game.choices.forEach { choice ->
                OutlinedButton(
                    onClick = { viewModel.answerAnimeGuess(animeId = choice.animeId) },
                    enabled = !busy && guessSecondsLeft > 0,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(choice.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun GuessPoster(imageUrl: String, mode: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(AppColors.surface),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = "Anime guess poster",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (mode == "blur") Modifier.blur(24.dp) else Modifier)
                .then(if (mode == "pixel") Modifier.blur(10.dp) else Modifier),
        )
        if (mode == "pixel") {
            Canvas(Modifier.fillMaxSize()) {
                val step = 28.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(Color.Black.copy(alpha = 0.22f), Offset(x, 0f), Offset(x, size.height), 3f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), 3f)
                    y += step
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
    }
}

@Composable
private fun TriviaGame(viewModel: GamesViewModel, state: GamesUiState) {
    val game = state.triviaState
    val result = state.triviaResult
    val busy = state.busyAction?.startsWith("trivia") == true
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (game == null || game.state != "playing") {
            result?.let {
                ResultPanel(
                    title = if (it.correct) "Correct!" else "Wrong",
                    body = it.explanation,
                    positive = it.correct,
                )
                OutlinedButton(onClick = viewModel::resetTrivia, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                    Text("New Trivia Round", color = AppColors.text)
                }
            }
            Button(
                onClick = viewModel::startTrivia,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosEmerald, contentColor = Color.Black),
            ) {
                Text("Start Trivia (${BELI_SYMBOL}${state.status?.config?.skillGames?.triviaEntryCost ?: 8})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            Surface(color = AppColors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Text(game.question, color = AppColors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(18.dp))
            }
            game.choices.forEachIndexed { index, choice ->
                val selected = game.selectedIndex == index
                val correct = result?.correctIndex == index
                val color = when {
                    correct -> IosEmerald
                    selected && result != null -> IosCoralRed
                    else -> AppColors.surface.copy(alpha = 0.7f)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !busy && result == null) { viewModel.answerTrivia(index) },
                    color = color,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = choice,
                        color = if (correct || selected) Color.Black else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .border(1.dp, Color(0xFF2B4D2C), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BetStepper(bet: Int, maxBet: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                Text("$BELI_SYMBOL${formatBerries(bet)}", color = AppColors.accent, fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
            StepButton("+", enabled = bet < maxBet) { onChange((bet + 5).coerceAtMost(maxBet)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(10, 25, 50, 100).forEach { value ->
                OutlinedButton(
                    onClick = { onChange(value.coerceAtMost(maxBet).coerceAtLeast(1)) },
                    enabled = maxBet >= value,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                ) { Text("$BELI_SYMBOL$value", color = Color.White, fontSize = 12.sp) }
            }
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

@Composable
private fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.surfaceVariant),
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        Text(text, fontWeight = FontWeight.Black, color = AppColors.text, fontSize = 18.sp)
    }
}

@Composable
private fun ChoiceButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = if (selected) AppColors.accent else AppColors.surface,
        shape = RoundedCornerShape(999.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = if (selected) AppColors.onAccent else AppColors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ResultPanel(title: String, body: String, positive: Boolean) {
    val color = if (positive) IosEmerald else IosCoralRed
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = color, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(body, color = AppColors.text, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

private fun crashMultiplier(startedAt: String, growthPerSecond: Double, nowMs: Long): Double {
    val startedMs = runCatching { Instant.parse(startedAt).toEpochMilliseconds() }
        .getOrDefault(nowMs)
    val elapsed = ((nowMs - startedMs).coerceAtLeast(0)).toDouble() / 1000.0
    return (1.0 + elapsed * growthPerSecond).coerceAtMost(50.0)
}

private fun formatMultiplier(value: Double): String =
    ((value * 100.0).toInt() / 100.0).toString()

private fun formatBerries(amount: Int): String =
    amount.toString().reversed().chunked(3).joinToString(",").reversed()
