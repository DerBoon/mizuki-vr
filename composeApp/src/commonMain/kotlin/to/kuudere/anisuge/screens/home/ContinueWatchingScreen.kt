package com.r3ap3redit.anisurgex.screens.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.theme.MizukiUi
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem
import com.r3ap3redit.anisurgex.utils.formatDuration
import com.r3ap3redit.anisurgex.utils.latestPerAnime

// ─── Apple iOS 18 Design Tokens ───────────────────────────────────────────────
private val LiquidGlassCardBg get() = MizukiUi.SurfaceGrouped
private val LiquidGlassPillBg get() = MizukiUi.SurfaceElevated
private val LiquidAmberPrimary get() = MizukiUi.Blue
private val LiquidAmberLight get() = MizukiUi.Blue
private val LiquidTextMuted get() = MizukiUi.LabelSecondary
private val LiquidTextDim get() = MizukiUi.LabelTertiary

private fun liquidGlassBorder(alphaTop: Float = 0.14f, alphaBottom: Float = 0.04f) =
    BorderStroke(0.5.dp, MizukiUi.Separator)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ContinueWatchingScreen(
    viewModel: HomeViewModel,
    onWatchClick: (String, String, Int, String?, Double?) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val preferDub by AppComponent.settingsStore.defaultLangFlow.collectAsState(initial = false)
    val preferredWatchLang = if (preferDub) "dub" else "sub"

    LaunchedEffect(Unit) {
        viewModel.refreshAllContinueWatching()
    }

    val rawItems = remember(state.continueWatchingAll) {
        state.continueWatchingAll.latestPerAnime()
    }

    val heroItem = rawItems.firstOrNull()
    val remainingItems = if (rawItems.size > 1) rawItems.drop(1) else emptyList()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MizukiUi.Black)
    ) {
        val isSmall = maxWidth < 720.dp
        val isWideDesktop = maxWidth >= 960.dp

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                com.r3ap3redit.anisurgex.ui.MizukiPageHeader(
                    title = "Continue Watching",
                    subtitle = if (rawItems.isNotEmpty()) "${rawItems.size} series in progress" else null,
                    onBack = onBack,
                    endPadding = if (isWideDesktop) 96.dp else 16.dp,
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .mizukiGlass(shape = CircleShape)
                            .clickable { viewModel.refreshAllContinueWatching() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = MizukiUi.LabelPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when {
                    state.isLoading && rawItems.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidAmberPrimary, strokeWidth = 2.5.dp)
                        }
                    }

                    rawItems.isEmpty() -> {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(LiquidGlassCardBg)
                                    .border(liquidGlassBorder(0.12f, 0.04f), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 36.dp, vertical = 44.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(LiquidAmberPrimary.copy(alpha = 0.12f))
                                        .border(1.dp, LiquidAmberPrimary.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PlayCircleFilled,
                                        contentDescription = null,
                                        tint = LiquidAmberPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Text(
                                    "No anime in progress",
                                    color = AppColors.text,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Episodes you start watching will appear here\nso you can easily jump right back into the action.",
                                    color = LiquidTextMuted,
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    // Mobile Layout: Liquid Hero + Sleek Glass List Tiles
                    isSmall -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 90.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (heroItem != null) {
                                item(key = "hero_continue") {
                                    LiquidFeaturedHeroCard(
                                        item = heroItem,
                                        isSmall = true,
                                        onDelete = { viewModel.removeContinueItem(heroItem) },
                                        onClick = {
                                            onWatchClick(
                                                heroItem.effectiveAnimeId.ifBlank { heroItem.animeId },
                                                heroItem.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                                                    ?: preferredWatchLang,
                                                heroItem.displayEpisode.coerceAtLeast(1),
                                                heroItem.server,
                                                heroItem.progress,
                                            )
                                        }
                                    )
                                }
                            }

                            if (remainingItems.isNotEmpty()) {
                                item(key = "more_header") {
                                    Text(
                                        "RECENTLY WATCHED",
                                        color = LiquidTextDim,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 2.dp)
                                    )
                                }
                                items(remainingItems, key = { "${it.effectiveAnimeId}:${it.displayEpisode}:${it.server.orEmpty()}" }) { item ->
                                    LiquidMobileListCard(
                                        item = item,
                                        onDelete = { viewModel.removeContinueItem(item) },
                                        onClick = {
                                            onWatchClick(
                                                item.effectiveAnimeId.ifBlank { item.animeId },
                                                item.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                                                    ?: preferredWatchLang,
                                                item.displayEpisode.coerceAtLeast(1),
                                                item.server,
                                                item.progress,
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Desktop / Tablet Layout: Centered Showcase
                    else -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 340.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 1440.dp),
                                contentPadding = PaddingValues(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 90.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                if (heroItem != null) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "desktop_hero") {
                                        LiquidFeaturedHeroCard(
                                            item = heroItem,
                                            isSmall = false,
                                            onDelete = { viewModel.removeContinueItem(heroItem) },
                                            onClick = {
                                                onWatchClick(
                                                    heroItem.effectiveAnimeId.ifBlank { heroItem.animeId },
                                                    heroItem.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                                                        ?: preferredWatchLang,
                                                    heroItem.displayEpisode.coerceAtLeast(1),
                                                    heroItem.server,
                                                    heroItem.progress,
                                                )
                                            }
                                        )
                                    }
                                }

                                if (remainingItems.isNotEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "desktop_shelf_header") {
                                        Text(
                                            "MORE IN PROGRESS",
                                            color = LiquidTextDim,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                        )
                                    }
                                    items(remainingItems, key = { "${it.effectiveAnimeId}:${it.displayEpisode}:${it.server.orEmpty()}" }) { item ->
                                        LiquidDesktopCinematicCard(
                                            item = item,
                                            onDelete = { viewModel.removeContinueItem(item) },
                                            onClick = {
                                                onWatchClick(
                                                    item.effectiveAnimeId.ifBlank { item.animeId },
                                                    item.language?.takeIf { it.equals("sub", true) || it.equals("dub", true) }
                                                        ?: preferredWatchLang,
                                                    item.displayEpisode.coerceAtLeast(1),
                                                    item.server,
                                                    item.progress,
                                                )
                                            }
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
 * Featured Hero Continue Card (Top most recently watched series in Liquid Glass).
 */
@Composable
private fun LiquidFeaturedHeroCard(
    item: ContinueWatchingItem,
    isSmall: Boolean,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val progressFraction = parseProgressFraction(item.progress, item.duration)
    val ep = item.displayEpisode.coerceAtLeast(1)
    val pct = (progressFraction * 100).toInt()
    val remainingSec = (item.duration - item.progress).coerceAtLeast(0.0)
    val remainingText = if (remainingSec > 60) "${(remainingSec / 60).toInt()}m remaining" else ""

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isSmall) 175.dp else 230.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LiquidGlassCardBg)
            .border(
                liquidGlassBorder(
                    if (hovered) 0.35f else 0.16f,
                    0.04f,
                ),
                RoundedCornerShape(18.dp)
            )
            .hoverable(inter)
            .clickable(interactionSource = inter, indication = null, onClick = onClick)
    ) {
        // High-res Background Image
        AsyncImage(
            model = item.bannerUrl?.ifBlank { null } ?: item.imageUrl.ifBlank { item.cover },
            contentDescription = item.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Smooth Liquid OS cinematic gradient scrims
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.92f),
                            Color.Black.copy(alpha = 0.65f),
                            Color.Black.copy(alpha = 0.35f),
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.30f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.88f),
                        )
                    )
                )
        )

        // Frosted Delete button top right
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.50f))
                .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove",
                tint = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.size(14.dp)
            )
        }

        // Hero Details
        Column(
            Modifier
                .fillMaxSize()
                .padding(if (isSmall) 14.dp else 24.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(LiquidAmberPrimary)
                )
                Text(
                    "CONTINUE WATCHING",
                    color = LiquidAmberPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                item.displayTitle,
                color = Color.White,
                fontSize = if (isSmall) 17.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Episode $ep · $pct% watched" + if (remainingText.isNotBlank()) " · $remainingText" else "",
                color = Color(0xFFCBD5E1),
                fontSize = if (isSmall) 11.5.sp else 13.sp,
            )
            Spacer(Modifier.height(10.dp))

            // Action Row: Glowing Amber Pill
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiquidAmberPrimary,
                    contentColor = Color.Black,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        "Resume Episode $ep",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }

        // Bottom Amber Progress Line
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(3.5.dp)
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progressFraction)
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(LiquidAmberPrimary, LiquidAmberLight)
                        )
                    )
            )
        }
    }
}

/**
 * Mobile Horizontal List Card in Liquid Glass style.
 */
@Composable
private fun LiquidMobileListCard(
    item: ContinueWatchingItem,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val progressFraction = parseProgressFraction(item.progress, item.duration)
    val ep = item.displayEpisode.coerceAtLeast(1)
    val pct = (progressFraction * 100).toInt()
    val remainingSec = (item.duration - item.progress).coerceAtLeast(0.0)
    val remainingText = if (remainingSec > 60) "${(remainingSec / 60).toInt()}m left" else ""

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LiquidGlassCardBg)
            .border(liquidGlassBorder(0.10f, 0.03f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left 16:9 Thumbnail
            Box(
                Modifier
                    .width(108.dp)
                    .height(61.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1A1D27))
            ) {
                AsyncImage(
                    model = item.imageUrl.ifBlank { item.cover },
                    contentDescription = item.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Dark gradient
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.70f),
                                )
                            )
                        )
                )

                // Top-left EP pill
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(LiquidGlassPillBg)
                        .border(0.5.dp, AppColors.text.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.5.dp, vertical = 1.dp)
                ) {
                    Text("EP $ep", color = AppColors.text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }

                // Bottom amber progress track
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(AppColors.text.copy(alpha = 0.18f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LiquidAmberPrimary, LiquidAmberLight)
                                )
                            )
                    )
                }
            }

            // Right details column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        item.displayTitle,
                        color = AppColors.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(Modifier.width(4.dp))

                    // Minimal subtle delete icon
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove",
                            tint = LiquidTextDim,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Text(
                    "Episode $ep · $pct% watched",
                    color = LiquidTextMuted,
                    fontSize = 11.5.sp,
                )

                if (remainingText.isNotBlank()) {
                    Text(
                        remainingText,
                        color = LiquidAmberLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/**
 * Desktop Cinematic Card with Rich Hover, Reveal Buttons, and Structured Metadata.
 */
@Composable
private fun LiquidDesktopCinematicCard(
    item: ContinueWatchingItem,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()

    val cardScale by animateFloatAsState(
        targetValue = if (hovered) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "desktop_cw_scale"
    )

    val hoverOverlayAlpha by animateFloatAsState(
        targetValue = if (hovered) 1f else 0f,
        animationSpec = tween(140),
        label = "hover_overlay"
    )

    val progressFraction = parseProgressFraction(item.progress, item.duration)
    val ep = item.displayEpisode.coerceAtLeast(1)
    val pct = (progressFraction * 100).toInt()
    val remainingSec = (item.duration - item.progress).coerceAtLeast(0.0)
    val remainingText = if (remainingSec > 60) "${(remainingSec / 60).toInt()}m left" else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(LiquidGlassCardBg)
            .border(
                liquidGlassBorder(
                    if (hovered) 0.40f else 0.14f,
                    if (hovered) 0.18f else 0.04f,
                ),
                RoundedCornerShape(16.dp)
            )
            .hoverable(inter)
            .clickable(
                interactionSource = inter,
                indication = null,
                onClick = onClick,
            )
    ) {
        // Top 16:9 Thumbnail Box
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF181A24))
        ) {
            AsyncImage(
                model = item.imageUrl.ifBlank { item.cover },
                contentDescription = item.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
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

            // Top Badges Row
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // EP badge
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LiquidGlassPillBg)
                        .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "EP $ep",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Time badge
                if (item.duration > 0) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LiquidGlassPillBg)
                            .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "${formatDuration(item.progress)} / ${formatDuration(item.duration)}",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (hoverOverlayAlpha > 0.01f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = hoverOverlayAlpha }
                        .background(Color.Black.copy(alpha = 0.40f)),
                    contentAlignment = Alignment.Center
                ) {
                    // Center Resume Pill
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(LiquidGlassPillBg)
                            .border(1.dp, LiquidAmberPrimary.copy(alpha = 0.70f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = LiquidAmberPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Resume EP $ep",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Top-right Delete Button
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.75f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Bottom amber progress track
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(LiquidAmberPrimary, LiquidAmberLight)
                            )
                        )
                )
            }
        }

        // Bottom Details Area
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                item.displayTitle,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(LiquidAmberPrimary)
                )
                Text(
                    "Episode $ep · $pct% watched" + if (remainingText.isNotBlank()) " · $remainingText" else "",
                    color = LiquidTextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun parseProgressFraction(progress: Double, duration: Double): Float {
    return if (duration > 0) (progress / duration).toFloat().coerceIn(0f, 1f) else 0f
}
