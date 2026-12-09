package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r3ap3redit.anisurgex.data.services.LevelLeaderboardEntry
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.LevelRankTag
import com.r3ap3redit.anisurgex.ui.RankTier
import com.r3ap3redit.anisurgex.ui.rankRoadmap
import com.r3ap3redit.anisurgex.ui.rankTitleForLevel

private val BG_CARD: Color get() = AppColors.surfaceVariant
private val TEXT: Color get() = AppColors.text
private val MUTED: Color get() = AppColors.textMuted

private val XP_COLOR = Color(0xFFBF80FF)
private val DAILY_COLOR = Color(0xFF4ADE80)
private val GOLD_COLOR = Color(0xFFFFD54F)
private val LOCKED_COLOR = Color(0xFF2A2A2A)

private data class PerkItem(val level: Int, val title: String, val desc: String)

private val XP_SOURCES = listOf(
    Triple("💬", "Chat Message", "+10 XP  ·  per message"),
    Triple("📺", "Watch Episode", "+75 XP  ·  once per episode"),
    Triple("📆", "Daily Login", "+15 XP  ·  once per day"),
    Triple("🎮", "Game Win", "+10 XP  ·  per win"),
    Triple("📋", "Add Watchlist", "+5 XP  ·  once per anime"),
)

private val PERKS = listOf(
    PerkItem(3, "Custom Name Color", "Unlock color presets"),
    PerkItem(5, "50 Berries", "Bonus reward"),
    PerkItem(10, "Chat Image Upload", "Send images in community chat"),
    PerkItem(20, "Free Name Color", "Unlimited color picker"),
    PerkItem(35, "200 Berries + Frame", "Rare cosmetic"),
    PerkItem(40, "Reduced Cooldown", "15s chat cooldown (legacy)"),
    PerkItem(45, "Animated Glow", "Profile effect"),
    PerkItem(50, "Legendary Frame", "Veteran badge"),
)

@Composable
fun LevelSettingsTab(
    uiState: SettingsUiState,
    onClearClaimResult: () -> Unit,
    onRefresh: () -> Unit,
    onSaveNameColor: (String?) -> Unit = {},
    onOpenNameColorPicker: () -> Unit = {},
    showPageHeader: Boolean = true,
) {
    val user = uiState.userProfile

    LaunchedEffect(uiState.levelClaimResult) {
        if (uiState.levelClaimResult != null) {
            kotlinx.coroutines.delay(2500)
            onClearClaimResult()
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        if (showPageHeader) {
            SettingsPageHeader(
                title = "Level",
                subtitle = "XP, ranks, perks, and leaderboard",
                icon = Icons.Default.EmojiEvents,
                iconColor = Color(0xFFEAB308),
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = MUTED)
                    }
                },
            )
        } else {
            // Mobile: outer bar has title; keep a compact refresh control.
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, "Refresh", tint = MUTED)
                }
            }
        }

        if (user == null) {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                Text("Please log in to view your level", color = MUTED, fontSize = 14.sp)
            }
            return
        }

        uiState.levelClaimResult?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(XP_COLOR.copy(alpha = 0.15f))
                    .padding(14.dp),
            ) {
                Text(msg, color = XP_COLOR, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LevelProgressCard(user)
            RankRoadmapCard(user.level)
            if (user.level >= 3 || user.level >= 20) {
                NameColorCard(
                    currentColor = user.nameColor,
                    unlockedFree = user.level >= 20,
                    onSelect = onSaveNameColor,
                    onOpenPicker = onOpenNameColorPicker,
                    isSaving = uiState.isSavingNameColor,
                    pickerOpen = uiState.nameColorPickerOpen,
                )
            }
            HowToGainXpCard()
            PerksCard(user.level)
            LeaderboardCard(uiState.levelLeaderboard, uiState.isLoadingLevel, user.id)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LevelProgressCard(user: com.r3ap3redit.anisurgex.data.models.UserProfile) {
    val tier = RankTier.fromApi(user.rankTier, user.level)
    val title = rankTitleForLevel(user.level, user.rankTitle)
    val accent = AppColors.accent
    val isDark = AppColors.isDark

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(26.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isDark) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.15f),
                            AppColors.surfaceVariant,
                        ),
                    ),
                )
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                .padding(20.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Level Badge Circle
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.25f))
                            .border(2.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${user.level}", color = TEXT, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Level ${user.level}",
                            color = accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(title, color = TEXT, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("${user.xp} Total XP", color = MUTED, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LevelRankTag(
                            level = user.level,
                            rankTitle = user.rankTitle,
                            rankTier = tier,
                            showTitle = false,
                            compact = false,
                            fontSize = 11.sp,
                        )
                        if (user.canSendChatImages) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DAILY_COLOR.copy(alpha = 0.2f))
                                    .border(0.5.dp, DAILY_COLOR.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("Chat Images 📸", color = DAILY_COLOR, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                val totalForThisLevel = if (user.xpToNext > 0) user.xp + user.xpToNext else user.xp.coerceAtLeast(1)
                val progress = (user.xp.toFloat() / totalForThisLevel.toFloat()).coerceIn(0f, 1f)

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = accent,
                    trackColor = Color.Black.copy(alpha = 0.3f),
                )

                Spacer(Modifier.height(10.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${user.xp} XP", color = TEXT, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${user.xpToNext} XP to Level ${user.level + 1}", color = MUTED, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun RankRoadmapCard(currentLevel: Int) {
    val accent = AppColors.accent
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BG_CARD),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Rank Roadmap", color = TEXT, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                "Bronze 1–19 · Silver 20–39 · Gold 40–49 · Diamond 50+",
                color = MUTED,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
            )

            Spacer(Modifier.height(14.dp))

            rankRoadmap().forEach { (minLevel, title) ->
                val unlocked = currentLevel >= minLevel
                val tier = RankTier.fromLevel(minLevel)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (unlocked) accent.copy(alpha = 0.08f) else Color.Transparent)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LevelRankTag(
                        level = minLevel,
                        rankTier = tier,
                        showTitle = false,
                        compact = true,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            color = if (unlocked) TEXT else MUTED,
                            fontSize = 14.sp,
                            fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium,
                        )
                        Text(
                            "Unlocks at Level $minLevel",
                            color = MUTED,
                            fontSize = 11.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (unlocked) DAILY_COLOR.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (unlocked) "✓" else "·",
                            color = if (unlocked) DAILY_COLOR else MUTED,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HowToGainXpCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BG_CARD),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("How to earn XP", color = TEXT, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            XP_SOURCES.forEach { (icon, title, sub) -> XpSourceRow(icon, title, sub) }
        }
    }
}

@Composable
private fun XpSourceRow(icon: String, title: String, subtitle: String) {
    val accent = AppColors.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(icon, fontSize = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MUTED, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PerksCard(currentLevel: Int) {
    val accent = AppColors.accent
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BG_CARD),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Unlocks & Perks", color = TEXT, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            PERKS.forEach { perk ->
                val unlocked = currentLevel >= perk.level
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (unlocked) accent.copy(alpha = 0.08f) else Color.Transparent)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (unlocked) accent.copy(alpha = 0.22f) else LOCKED_COLOR),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (unlocked) {
                            Text("✓", color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text("${perk.level}", color = MUTED, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Level ${perk.level}",
                            color = if (unlocked) DAILY_COLOR else MUTED,
                            fontSize = 11.sp,
                            fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                        )
                        Text(
                            perk.title,
                            color = if (unlocked) TEXT else MUTED.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(perk.desc, color = MUTED.copy(alpha = 0.7f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardCard(
    leaderboard: List<LevelLeaderboardEntry>,
    isLoading: Boolean,
    currentUserId: String?,
) {
    var selectedFilter by remember { mutableStateOf("Top Members") }
    val filters = remember { listOf("Top Members", "Gem Elite") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BG_CARD),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header Bar with Title + Info
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GOLD_COLOR.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = GOLD_COLOR,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Leaderboard", color = TEXT, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Top community members", color = MUTED, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Category Filter Pills (Matches Image 2 Middle Phone: Top Lumés | Gem Elite)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                filters.forEach { filter ->
                    val isSelected = filter == selectedFilter
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color(0xFFA3E635) else Color.White.copy(alpha = 0.08f)
                            )
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            filter,
                            color = if (isSelected) Color.Black else TEXT,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            if (isLoading && leaderboard.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = XP_COLOR, modifier = Modifier.size(28.dp))
                }
            } else if (leaderboard.isEmpty()) {
                Text(
                    "No leaderboard data yet",
                    color = MUTED,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                )
            } else {
                val top1 = leaderboard.getOrNull(0)
                val top2 = leaderboard.getOrNull(1)
                val top3 = leaderboard.getOrNull(2)

                // ── TOP 3 PODIUM SECTION (Matches Inspiration Center Podium) ──
                if (top1 != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        // #2 Rank (Left)
                        top2?.let { entry ->
                            LeaderboardPodiumItem(
                                entry = entry,
                                rank = 2,
                                badgeColor = Color(0xFF94A3B8),
                                avatarSize = 64.dp,
                                isMe = entry.userId == currentUserId,
                            )
                        }

                        // #1 Rank (Center - Largest)
                        LeaderboardPodiumItem(
                            entry = top1,
                            rank = 1,
                            badgeColor = GOLD_COLOR,
                            avatarSize = 82.dp,
                            isMe = top1.userId == currentUserId,
                        )

                        // #3 Rank (Right)
                        top3?.let { entry ->
                            LeaderboardPodiumItem(
                                entry = entry,
                                rank = 3,
                                badgeColor = Color(0xFFF97316),
                                avatarSize = 64.dp,
                                isMe = entry.userId == currentUserId,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }

                // ── RANKINGS LIST (#4+) (Matches Image 2 Middle Phone List Cards) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    leaderboard.drop(3).take(17).forEach { entry ->
                        val isMe = entry.userId == currentUserId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (isMe) XP_COLOR.copy(alpha = 0.15f) else if (AppColors.isDark) Color(0xFF14141F) else AppColors.surface)
                                .border(1.dp, if (isMe) XP_COLOR.copy(alpha = 0.4f) else if (AppColors.isDark) Color.White.copy(alpha = 0.08f) else AppColors.border, RoundedCornerShape(22.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Avatar
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    (entry.username ?: "U").take(1).uppercase(),
                                    color = TEXT,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.username ?: "User",
                                    color = if (isMe) XP_COLOR else TEXT,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 2.dp),
                                ) {
                                    Text(
                                        "${formatXpShort(entry.xp)} XP · Level ${entry.level}",
                                        color = GOLD_COLOR,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text("✴️", fontSize = 11.sp)
                                }
                            }

                            // Rank Badge Pill on Right (Matches Image 2 rank circle pill)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${entry.rank}",
                                    color = TEXT,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardPodiumItem(
    entry: LevelLeaderboardEntry,
    rank: Int,
    badgeColor: Color,
    avatarSize: androidx.compose.ui.unit.Dp,
    isMe: Boolean,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(96.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .border(2.5.dp, badgeColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (entry.username ?: "U").take(1).uppercase(),
                    color = TEXT,
                    fontSize = if (rank == 1) 24.sp else 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            // Rank Badge Number
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$rank",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            entry.username ?: "User",
            color = if (isMe) XP_COLOR else TEXT,
            fontSize = if (rank == 1) 14.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatXpShort(entry.xp),
                color = GOLD_COLOR,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(2.dp))
            Text("✴️", fontSize = 10.sp)
        }
    }
}

private fun formatXpShort(xp: Long): String {
    return when {
        xp >= 1_000_000 -> "${(xp / 100_000) / 10.0}M"
        xp >= 1_000 -> "${(xp / 100) / 10.0}k"
        else -> xp.toString()
    }
}

private val NAME_COLOR_PRESETS = listOf(
    "#E50914", // Red
    "#6C4AB6", // Purple
    "#3B82F6", // Blue
    "#10B981", // Emerald
    "#F59E0B", // Amber
    "#EC4899", // Pink
    "#14B8A6", // Teal
    "#8B5CF6", // Violet
    "#F97316", // Orange
    "#06B6D4", // Cyan
)

@Composable
private fun NameColorCard(
    currentColor: String?,
    unlockedFree: Boolean,
    onSelect: (String?) -> Unit,
    onOpenPicker: () -> Unit,
    isSaving: Boolean,
    pickerOpen: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BG_CARD),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Palette,
                    contentDescription = null,
                    tint = DAILY_COLOR,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Chat name color", color = TEXT, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                if (currentColor != null) {
                    Text(
                        "Clear",
                        color = MUTED,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onSelect(null) },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (unlockedFree) "Custom color or pick a preset" else "Pick a preset color (unlock free picker at Lv.20)",
                color = MUTED,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NAME_COLOR_PRESETS.forEach { hex ->
                    val isSelected = currentColor?.equals(hex, ignoreCase = true) == true
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(hex.toColorInt()))
                            .then(
                                if (isSelected) Modifier.border(3.dp, Color.White, CircleShape)
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                            )
                            .clickable(enabled = !isSaving) { onSelect(hex) },
                    )
                }
            }

            if (unlockedFree) {
                Spacer(Modifier.height(14.dp))
                var hexInput by remember { mutableStateOf("") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextField(
                        value = hexInput,
                        onValueChange = { hexInput = it.take(7) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("#FF5733", color = MUTED, fontSize = 13.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = TEXT,
                            unfocusedTextColor = TEXT,
                            cursorColor = XP_COLOR,
                            focusedContainerColor = LOCKED_COLOR,
                            unfocusedContainerColor = LOCKED_COLOR,
                            focusedIndicatorColor = XP_COLOR,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    )
                    Button(
                        onClick = {
                            val trimmed = hexInput.trim()
                            if (Regex("^#[0-9a-fA-F]{6}$").matches(trimmed)) {
                                onSelect(trimmed)
                            }
                        },
                        enabled = !isSaving && Regex("^#[0-9a-fA-F]{6}$").matches(hexInput.trim()),
                        colors = ButtonDefaults.buttonColors(containerColor = XP_COLOR),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Apply", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun String.toColorInt(): Int {
    val hex = removePrefix("#")
    val r = hex.substring(0, 2).toInt(16)
    val g = hex.substring(2, 4).toInt(16)
    val b = hex.substring(4, 6).toInt(16)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
