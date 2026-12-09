package com.r3ap3redit.anisurgex.screens.latest

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.theme.MizukiUi
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.OfflineState
import com.r3ap3redit.anisurgex.ui.AnimeCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LatestEpisodesScreen(
    viewModel: LatestViewModel,
    onAnimeClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberLazyGridState()

    // Infinite scroll listener
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.layoutInfo }.collect { layoutInfo ->
            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
            if (lastVisibleItem != null && lastVisibleItem.index >= layoutInfo.totalItemsCount - 5) {
                viewModel.loadMore()
            }
        }
    }

    Scaffold(
        topBar = {
            com.r3ap3redit.anisurgex.ui.MizukiPageHeader(
                title = "Latest Episodes",
                subtitle = "Freshly aired, newest first",
                onBack = onBack,
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            Modifier
                .fillMaxSize()
                .background(MizukiUi.Black)
                .padding(paddingValues)
        ) {
            // Filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LangFilter.values().forEach { filter ->
                    val isSelected = state.selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .clip(MizukiUi.CornerPill)
                            .background(if (isSelected) MizukiUi.Blue.copy(alpha = 0.22f) else MizukiUi.SurfaceElevated)
                            .border(
                                BorderStroke(if (isSelected) 1.dp else 0.5.dp, if (isSelected) MizukiUi.Blue.copy(alpha = 0.75f) else MizukiUi.Separator),
                                MizukiUi.CornerPill
                            )
                            .clickable { viewModel.setFilter(filter) }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Text(
                            filter.name,
                            color = if (isSelected) MizukiUi.LabelPrimary else MizukiUi.LabelSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
            ) {
                val isSmall = maxWidth < 800.dp
                val columns = if (isSmall) GridCells.Fixed(3) else GridCells.Adaptive(minSize = 160.dp)
                val hPadding = if (isSmall) 12.dp else 24.dp
                val itemSpacing = if (isSmall) 8.dp else 16.dp
                val showOffline = state.isOffline && state.results.isEmpty()

                if (showOffline) {
                    OfflineState(onRetry = { viewModel.refresh() }, isLoading = state.isLoading)
                } else if (state.error != null && state.results.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error!!, color = MizukiUi.LabelSecondary)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.refresh() },
                                shape = MizukiUi.CornerInput,
                                colors = ButtonDefaults.buttonColors(containerColor = MizukiUi.Blue, contentColor = AppColors.onAccent)
                            ) {
                                Text("Retry", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = columns,
                        state = scrollState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = hPadding,
                            end = hPadding,
                            top = 8.dp,
                            bottom = 100.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                        verticalArrangement = Arrangement.spacedBy(itemSpacing)
                    ) {
                    if (state.isLoading && state.results.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MizukiUi.Blue)
                            }
                        }
                    } else if (state.results.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "No episodes to show.",
                                        color = MizukiUi.LabelSecondary,
                                        fontSize = 14.sp
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.refresh() },
                                        shape = MizukiUi.CornerInput,
                                        colors = ButtonDefaults.buttonColors(containerColor = MizukiUi.Blue, contentColor = AppColors.onAccent)
                                    ) {
                                        Text("Retry", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.results) { anime ->
                            AnimeCard(
                                item = anime,
                                modifier = Modifier.fillMaxWidth().animateItem(),
                                showLatestLangBadge = true,
                                onClick = { onAnimeClick(anime.activeSlug) }
                            )
                        }
                    }

                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MizukiUi.Blue,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.dp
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
