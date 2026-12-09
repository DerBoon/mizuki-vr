package com.r3ap3redit.anisurgex.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.ChatMemberProfile
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.ChatProfileLibraryItem
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.BotBadge
import com.r3ap3redit.anisurgex.ui.ChatDecoratedAvatar
import com.r3ap3redit.anisurgex.ui.ChatUsernameLabel
import com.r3ap3redit.anisurgex.ui.LevelRankTag
import com.r3ap3redit.anisurgex.ui.ProBadge
import com.r3ap3redit.anisurgex.ui.RankTier
import com.r3ap3redit.anisurgex.ui.safeClearFocus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMemberSheet(
    member: ChatMemberProfile,
    onDismiss: () -> Unit,
    onAnimeClick: (String) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    var watchlistQuery by remember(member.userId) { mutableStateOf("") }
    val filteredWatchlist by remember(member.watchlist, watchlistQuery) {
        derivedStateOf {
            val query = watchlistQuery.trim()
            if (query.isBlank()) {
                member.watchlist
            } else {
                member.watchlist.filter {
                    it.title.contains(query, ignoreCase = true) ||
                            it.animeId.contains(query, ignoreCase = true) ||
                            (it.subtitle?.contains(query, ignoreCase = true) == true)
                }
            }
        }
    }
    val watchlistRows by remember(filteredWatchlist) {
        derivedStateOf { filteredWatchlist.chunked(2) }
    }

    LaunchedEffect(member.userId) {
        runCatching { sheetState.expand() }
    }

    val sheetFraction = if (isDesktopPlatform) 0.92f else 0.88f
    ModalBottomSheet(
        onDismissRequest = {
            focusManager.safeClearFocus(force = true)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xFF0E0E14),
        modifier = Modifier.fillMaxHeight(sheetFraction),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = if (isDesktopPlatform) 18.dp else 14.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isDesktopPlatform) 12.dp else 10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
        ) {
            item {
                ProfileHeader(member, compact = !isDesktopPlatform)
            }

            item { Spacer(Modifier.height(if (isDesktopPlatform) 10.dp else 4.dp)) }

            when {
                member.isLoadingDetails -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }

                member.detailError != null -> item {
                    Text(
                        member.detailError,
                        color = AppColors.error,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                member.hidden -> item {
                    EmptyProfileText("Watch activity hidden")
                }

                member.isBot -> item {
                    BotSupportSection()
                }

                !member.isBot -> {
                    item {
                        ProfileStatsRow(member)
                    }

                    item {
                        ProfileAboutBlock(member)
                    }

                    item {
                        ProfileSectionTitle("Watch History", "${member.watchHistory.size} recent")
                        if (member.watchHistory.isEmpty()) {
                            EmptyProfileText("No recent watch history")
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(
                                    member.watchHistory,
                                    key = { "history-${it.animeId}-${it.subtitle}-${it.updatedAt ?: it.hashCode()}" },
                                ) { item ->
                                    ProfileAnimeTile(
                                        item = item,
                                        onClick = { onAnimeClick(item.animeId) },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ProfileSectionTitle(
                            "Watchlist",
                            if (watchlistQuery.isBlank()) {
                                "${member.watchlist.size} saved"
                            } else {
                                "${filteredWatchlist.size}/${member.watchlist.size}"
                            },
                        )
                        OutlinedTextField(
                            value = watchlistQuery,
                            onValueChange = { watchlistQuery = it.take(80) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            placeholder = {
                                Text(
                                    "Search ${member.watchlist.size} saved titles",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 13.sp,
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = AppColors.accent,
                                focusedBorderColor = AppColors.accent.copy(alpha = 0.6f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                            ),
                            shape = RoundedCornerShape(99.dp),
                        )
                    }

                    if (filteredWatchlist.isEmpty()) {
                        item { EmptyProfileText("No watchlist matches") }
                    } else {
                        items(
                            watchlistRows,
                            key = { row -> row.joinToString("|") { "${it.animeId}-${it.updatedAt}" } },
                            contentType = { "watchlist-grid-row" },
                        ) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                row.forEach { item ->
                                    ProfileWatchlistTile(
                                        item = item,
                                        onClick = { onAnimeClick(item.animeId) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (row.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHeader(
    member: ChatMemberProfile,
    compact: Boolean = false,
) {
    val accent = AppColors.accent
    val corner = if (compact) 24.dp else 28.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.25f),
                        Color(0xFF12121A),
                    ),
                ),
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(corner)),
    ) {
        // Soft ambient top glow
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 100.dp else 130.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.35f),
                            accent.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 18.dp else 24.dp,
                    vertical = if (compact) 18.dp else 24.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 14.dp),
        ) {
            ChatDecoratedAvatar(
                avatarUrl = member.effectiveAvatarUrl,
                frameUrl = member.avatarFrameUrl,
                outerFrameUrl = member.avatarOuterUrl,
                userId = member.userId,
                avatarSize = if (compact) 82.dp else 100.dp,
                contentDescription = member.username,
                playVideo = true,
                animateFrames = true,
            )

            val labelMessage = ChatMessage(
                userId = member.userId,
                username = member.username,
                avatarUrl = member.effectiveAvatarUrl,
                isPremium = member.isPremium,
                isBot = member.isBot,
                nameStyle = member.nameStyle,
            )
            ChatUsernameLabel(
                message = labelMessage,
                isMine = false,
                fontSize = if (compact) 21.sp else 25.sp,
                fontWeight = FontWeight.Bold,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (member.isBot) BotBadge(compact = false)
                if (member.isPremium) ProBadge(compact = false)
                if (!member.isBot && member.level >= 1) {
                    LevelRankTag(
                        level = member.level,
                        rankTitle = member.rankTitle,
                        rankTier = RankTier.fromApi(member.rankTier, member.level),
                        showTitle = true,
                        compact = false,
                        fontSize = 11.sp,
                    )
                }
            }

            member.joinedAt?.let { joined ->
                Text(
                    text = "Joined ${formatJoinDate(joined)}",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            val hasAnilist = member.anilistId != null || member.anilistUsername != null
            val hasMal = member.malId != null || member.malUsername != null
            if (!member.isBot && (hasAnilist || hasMal)) {
                val uriHandler = LocalUriHandler.current
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasAnilist) {
                        val userIdent = member.anilistId ?: member.anilistUsername
                        val anilistUrl = "https://anilist.co/user/$userIdent"
                        val label = member.anilistUsername?.let { "@$it" } ?: "AniList"
                        ProfileLinkChip(
                            label = label,
                            color = Color(0xFF3DB4F2),
                            bg = Color(0xFF0A1A2A),
                            onClick = { uriHandler.openUri(anilistUrl) },
                        )
                    }
                    if (hasMal) {
                        val userIdent = member.malUsername ?: member.malId
                        val malUrl = "https://myanimelist.net/profile/$userIdent"
                        val label = member.malUsername?.let { "@$it" } ?: "MAL"
                        ProfileLinkChip(
                            label = label,
                            color = Color(0xFF2E51A2),
                            bg = Color(0xFF0A1020),
                            onClick = { uriHandler.openUri(malUrl) },
                        )
                    }
                }
            }

            // ── 3-Stat Counter Pill Card (Matching Inspiration 3-column pill container!) ──
            if (!member.isBot) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                        .padding(vertical = 14.dp, horizontal = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                formatBerries(member.coins),
                                color = Color(0xFFFFD54F),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                "Berries",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color.White.copy(alpha = 0.12f)),
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${member.karmaPoints}",
                                color = Color(0xFFBF80FF),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                "Karma",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color.White.copy(alpha = 0.12f)),
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                formatXp(member.xp),
                                color = Color(0xFF4ADE80),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                "Total XP",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            color = color,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            label,
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ProfileLinkChip(
    label: String,
    color: Color,
    bg: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(0.5.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    color: Color,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.5.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            label.uppercase(),
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        )
    }
}

@Composable
private fun ProfileStatsRow(member: ChatMemberProfile) {
    val accent = AppColors.accent
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        Color(0xFF141420),
                    ),
                ),
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(vertical = 14.dp, horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileMiniStat("Watchlist", member.watchlist.size.toString(), Color(0xFFFFD54F), Modifier.weight(1f))
            
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(Color.White.copy(alpha = 0.12f)),
            )

            ProfileMiniStat("Recent", member.watchHistory.size.toString(), Color(0xFF4ADE80), Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(Color.White.copy(alpha = 0.12f)),
            )

            ProfileMiniStat("XP", formatXpCompact(member.xp), Color(0xFF38BDF8), Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(Color.White.copy(alpha = 0.12f)),
            )

            ProfileMiniStat("Karma", member.karmaPoints.toString(), Color(0xFFBF80FF), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileMiniStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            value,
            color = color,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            label.uppercase(),
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileAboutBlock(member: ChatMemberProfile) {
    val uriHandler = LocalUriHandler.current
    val bio = member.bio?.takeIf { it.isNotBlank() }
    val website = member.website?.takeIf { it.isNotBlank() }
    if (bio == null && website == null) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF14141F))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "💬",
                fontSize = 12.sp,
            )
            Text(
                "ABOUT YOU",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
            )
        }
        bio?.let {
            Text(
                it,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        website?.let {
            val displayUrl = it.removePrefix("https://").removePrefix("http://")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFBF80FF).copy(alpha = 0.15f))
                    .border(1.dp, Color(0xFFBF80FF).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable {
                        val target = if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
                        runCatching { uriHandler.openUri(target) }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("🔗", fontSize = 11.sp)
                    Text(
                        displayUrl,
                        color = Color(0xFFD8B4FE),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSectionTitle(text: String, meta: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
        meta?.let {
            Text(
                it,
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun EmptyProfileText(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.5f),
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    )
}

@Composable
private fun ProfileAnimeTile(
    item: ChatProfileLibraryItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(106.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
        ) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                contentScale = ContentScale.Crop,
            )
            item.subtitle?.takeIf { it.isNotBlank() }?.let { ep ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(ep, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            item.title,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun ProfileWatchlistTile(
    item: ChatProfileLibraryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                contentScale = ContentScale.Crop,
            )
        }

        Text(
            item.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            item.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                val upper = sub.uppercase()
                val pillBg = when (upper) {
                    "COMPLETED" -> Color(0xFFBF80FF).copy(alpha = 0.2f)
                    "WATCHING" -> Color(0xFF4ADE80).copy(alpha = 0.2f)
                    "PLANNING" -> Color(0xFF38BDF8).copy(alpha = 0.2f)
                    else -> Color.White.copy(alpha = 0.1f)
                }
                val pillTextColor = when (upper) {
                    "COMPLETED" -> Color(0xFFBF80FF)
                    "WATCHING" -> Color(0xFF4ADE80)
                    "PLANNING" -> Color(0xFF38BDF8)
                    else -> Color.White
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pillBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        upper,
                        color = pillTextColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            item.updatedAt?.takeIf { it.isNotBlank() }?.let { date ->
                Text(
                    formatProfileDate(date),
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BotSupportSection() {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Anisurge Support & Community",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = "Need help, want to suggest features, or support the project? Use the official links below to get in touch with our community and developer team.",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Donate button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE91E63))
                    .clickable { runCatching { uriHandler.openUri("https://anisurge.lol/donate") } }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Donate", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            // Premium button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFD54F))
                    .clickable { runCatching { uriHandler.openUri("https://anisurge.lol") } }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Get Premium", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Discord button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF5865F2))
                    .clickable { runCatching { uriHandler.openUri("https://discord.gg/yR4T2dbeCx") } }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Discord", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            // Telegram button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF24A1DE))
                    .clickable { runCatching { uriHandler.openUri("https://t.me/anisurge") } }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Telegram", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatJoinDate(iso: String): String {
    val day = iso.substringBefore('T').ifBlank { iso }
    return day
}

private fun formatBerries(amount: Int): String {
    val n = kotlin.math.abs(amount)
    val grouped = n.toString().reversed().chunked(3).joinToString(",").reversed()
    val word = if (amount == 1) "Berry" else "Berries"
    return "$grouped $word"
}

private fun formatProfileDate(iso: String): String {
    return iso.substringBefore('T').takeIf { it.isNotBlank() } ?: iso
}

private fun formatXp(xp: Long): String {
    val n = kotlin.math.abs(xp)
    val grouped = n.toString().reversed().chunked(3).joinToString(",").reversed()
    return "$grouped XP"
}

private fun formatXpCompact(xp: Long): String {
    if (xp >= 1_000_000) return "${xp / 1_000_000}.${(xp % 1_000_000) / 100_000}M"
    if (xp >= 1_000) return "${xp / 1_000}.${(xp % 1_000) / 100}K"
    return xp.toString()
}
