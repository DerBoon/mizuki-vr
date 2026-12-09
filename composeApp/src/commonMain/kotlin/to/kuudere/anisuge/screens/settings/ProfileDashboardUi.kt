package com.r3ap3redit.anisurgex.screens.settings

import androidx.compose.material.icons.automirrored.rounded.Chat
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.chat_bg
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.UserProfile
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.ProfileAvatar
import org.jetbrains.compose.resources.painterResource

// ── Theme-aware Accent Colors ───────────────────────────────────────────────
internal val ProfileOnlineGreen = Color(0xFF22C55E)
internal val ProfileGoldAccent = Color(0xFFF59E0B)

/**
 * Modern Anime Profile Cover Banner with theme-aware bottom gradient fade.
 */
@Composable
internal fun ProfileCoverBanner(
    coverUrl: String?,
    height: Int = 180,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = "Profile Cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(Res.drawable.chat_bg),
                contentDescription = "Profile Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Cinematic gradient wash that fades directly into the current active theme's surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (AppColors.isDark) 0.20f else 0.10f),
                            Color.Black.copy(alpha = if (AppColors.isDark) 0.45f else 0.25f),
                            AppColors.background.copy(alpha = 0.95f),
                        ),
                    ),
                ),
        )
    }
}

/**
 * Real user badges derived from genuine account properties.
 */
internal data class ProfileBadge(
    val label: String,
    val color: Color,
    val icon: ImageVector? = null,
)

internal fun resolveUserBadges(user: UserProfile?): List<ProfileBadge> {
    if (user == null) return listOf(ProfileBadge("GUEST", AppColors.textMuted, Icons.Rounded.Person))
    return buildList {
        if (user.isDev) {
            add(ProfileBadge("DEVELOPER", Color(0xFFA855F7), Icons.Rounded.Code))
        }
        if (user.isStaff) {
            add(ProfileBadge("STAFF", Color(0xFFEF4444), Icons.Rounded.Shield))
        }
        if (user.isPremium) {
            val planLabel = user.premiumPlan?.uppercase()?.takeIf { it.isNotBlank() } ?: "PRO"
            add(ProfileBadge(planLabel, ProfileGoldAccent, Icons.Rounded.WorkspacePremium))
        }
        if (!user.rankTitle.isNullOrBlank()) {
            add(ProfileBadge(user.rankTitle, AppColors.accent, Icons.Rounded.MilitaryTech))
        }
        if (!user.rankTier.isNullOrBlank()) {
            val tierColor = when (user.rankTier.lowercase()) {
                "diamond" -> Color(0xFF38BDF8)
                "gold" -> Color(0xFFF59E0B)
                "silver" -> Color(0xFF94A3B8)
                "bronze" -> Color(0xFFD97706)
                else -> Color(0xFF10B981)
            }
            add(ProfileBadge(user.rankTier.uppercase(), tierColor, Icons.Rounded.EmojiEvents))
        }
        if (user.reanimeConnected) {
            add(ProfileBadge("REANIME", Color(0xFFE11D48), Icons.Rounded.Sync))
        }
        if (user.discordConnected) {
            add(ProfileBadge("DISCORD", Color(0xFF5865F2), Icons.AutoMirrored.Rounded.Chat))
        }
        if (user.isEmailVerified == true) {
            add(ProfileBadge("VERIFIED", Color(0xFF22C55E), Icons.Rounded.Verified))
        }
        if (isEmpty()) {
            add(ProfileBadge("MEMBER", AppColors.textMuted, Icons.Rounded.Person))
        }
    }
}

/**
 * Glowing Badge Pill (Theme-adaptive).
 */
@Composable
internal fun ProfileBadgePill(
    text: String,
    accentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = if (AppColors.isDark) 0.16f else 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (AppColors.isDark) 0.65f else 0.50f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(12.dp))
            }
            Text(
                text = text,
                color = accentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            )
        }
    }
}

/**
 * Left-side action pill buttons stack using the active theme's DockFrost glass tokens.
 */
@Composable
internal fun ProfileActionButtonsColumn(
    onEditProfile: () -> Unit,
    onTabSelect: (SettingsTab) -> Unit,
    coins: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(175.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProfileActionButton(
            label = "Edit Profile",
            icon = Icons.Rounded.Edit,
            onClick = onEditProfile,
        )
        ProfileActionButton(
            label = "Appearance",
            icon = Icons.Rounded.Palette,
            onClick = { onTabSelect(SettingsTab.Appearance) },
        )
        ProfileActionButton(
            label = "Store",
            icon = Icons.Rounded.ShoppingBag,
            onClick = { onTabSelect(SettingsTab.Shop) },
        )
        ProfileActionButton(
            label = "Berries",
            icon = Icons.Rounded.MonetizationOn,
            badge = "฿$coins",
            badgeColor = ProfileGoldAccent,
            onClick = { onTabSelect(SettingsTab.Berries) },
        )
        ProfileActionButton(
            label = "Community",
            icon = Icons.Rounded.Forum,
            onClick = { onTabSelect(SettingsTab.Community) },
        )
    }
}

/**
 * Theme-aware Liquid Glass Action Button Pill.
 */
@Composable
internal fun ProfileActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
    badgeColor: Color = Color(0xFFEC4899),
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DockFrostCardBrush)
            .border(BorderStroke(1.dp, DockFrostBorderBrush), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = AppColors.text.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                color = AppColors.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (badge != null) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                ) {
                    Text(
                        text = badge,
                        color = Color.Black,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * Mobile-friendly quick action shortcut pill button.
 */
@Composable
internal fun ProfileQuickPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.text.copy(alpha = 0.08f),
                        AppColors.text.copy(alpha = 0.03f),
                    )
                )
            )
            .border(
                BorderStroke(0.75.dp, AppColors.text.copy(alpha = 0.14f)),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = AppColors.accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (badge != null) "$label ($badge)" else label,
                color = AppColors.text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Theme-aware Stat Counter Tile using DockFrost glass styling.
 */
@Composable
internal fun ProfileStatCounterTile(
    icon: ImageVector,
    iconColor: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.text.copy(alpha = 0.07f),
                        AppColors.text.copy(alpha = 0.03f),
                    )
                )
            )
            .border(
                BorderStroke(0.75.dp, AppColors.text.copy(alpha = 0.12f)),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = iconColor.copy(alpha = 0.16f),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(17.dp))
                }
            }
            Column {
                Text(
                    text = value,
                    color = AppColors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = label,
                    color = AppColors.textMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Level & XP Progress Bar using genuine user data and theme-adaptive styling.
 */
@Composable
internal fun ProfileLevelProgressBar(
    level: Int,
    xp: Long,
    xpToNext: Int,
    modifier: Modifier = Modifier,
) {
    val totalRequired = if (xpToNext > 0) xp + xpToNext else xp.coerceAtLeast(1)
    val fraction = if (totalRequired > 0) (xp.toFloat() / totalRequired.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        AppColors.text.copy(alpha = 0.07f),
                        AppColors.text.copy(alpha = 0.03f),
                    )
                )
            )
            .border(
                BorderStroke(0.75.dp, AppColors.text.copy(alpha = 0.12f)),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.ElectricBolt, contentDescription = null, tint = ProfileGoldAccent, modifier = Modifier.size(16.dp))
                Text("Level $level", color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                if (xpToNext > 0) "$xpToNext XP to Level ${level + 1}" else "$xp Total XP",
                color = AppColors.textMuted,
                fontSize = 11.5.sp,
            )
        }

        // Glowing progress track with amber gradient fill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(AppColors.text.copy(alpha = 0.10f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFFDF7D), ProfileGoldAccent, Color(0xFFF97316)),
                        ),
                    ),
            )
        }
    }
}

/**
 * Real About Me Card with bio, website link, and location.
 */
@Composable
internal fun ProfileAboutMeCard(
    bio: String?,
    website: String?,
    location: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DockFrostCardBrush)
            .border(BorderStroke(1.dp, DockFrostBorderBrush), RoundedCornerShape(18.dp))
            .padding(18.dp),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = AppColors.accent, modifier = Modifier.size(18.dp))
                Text("About Me", color = AppColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            if (!bio.isNullOrBlank()) {
                Text(
                    text = bio,
                    color = AppColors.text.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            } else {
                Text(
                    text = "No bio added yet. Tap Edit Profile to set your bio.",
                    color = AppColors.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
            if (!website.isNullOrBlank() || !location.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!website.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = AppColors.accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = website.removePrefix("https://").removePrefix("http://"),
                                color = AppColors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (!location.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFFF472B6), modifier = Modifier.size(14.dp))
                            Text(
                                text = location,
                                color = AppColors.textMuted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full Desktop Anime Profile Dashboard.
 * Includes the complete Anime Profile Card + ALL 4 Bento Sections across all 16 settings categories.
 * Fully follows the active app theme.
 */
@Composable
internal fun ModernDesktopProfileDashboard(
    uiState: SettingsUiState,
    onTabSelect: (SettingsTab) -> Unit,
    onOpenAccount: () -> Unit,
    onBuyPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val user = uiState.userProfile
    val displayName = user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.username?.takeIf { it.isNotBlank() }
        ?: user?.name?.takeIf { it.isNotBlank() }
        ?: if (uiState.isSignedIn) "User" else "Guest"
    val level = user?.level ?: 1
    val xp = user?.xp ?: 0L
    val xpToNext = user?.xpToNext ?: 0
    val coins = user?.coins ?: 0

    val isOnline = !uiState.isOffline && uiState.isSignedIn
    val statusText = when {
        uiState.isOffline -> "Offline"
        uiState.isSignedIn -> "Online"
        else -> "Guest"
    }
    val statusColor = if (isOnline) ProfileOnlineGreen else AppColors.textMuted
    val badges = resolveUserBadges(user)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Master Profile Card with Cover Banner & Theme-adaptive Liquid Glass Styling
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = Color.Black.copy(alpha = if (AppColors.isDark) 0.50f else 0.15f),
                    spotColor = Color.Black.copy(alpha = if (AppColors.isDark) 0.70f else 0.25f),
                )
                .clip(RoundedCornerShape(24.dp))
                .background(DockFrostCardBrush)
                .border(BorderStroke(1.dp, DockFrostBorderBrush), RoundedCornerShape(24.dp)),
        ) {
            Column(Modifier.fillMaxWidth()) {
                // Cover Art Header with Gradient Scrim
                ProfileCoverBanner(coverUrl = user?.chatWallpaperUrl, height = 200)

                // Main Profile Body (Two-Column Layout)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // LEFT COLUMN: Avatar + Real Action Stack
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Offset Avatar with Glow
                        Box(
                            modifier = Modifier
                                .offset(y = (-44).dp)
                                .shadow(18.dp, CircleShape, ambientColor = AppColors.accent.copy(alpha = 0.4f)),
                        ) {
                            ProfileAvatar(
                                url = user?.effectiveAvatar,
                                avatarSize = 100.dp,
                                frameUrl = user?.equippedFrameUrl,
                                frameCacheKey = user?.equippedFrameItemId,
                                contentDescription = displayName,
                            )
                        }

                        // Real Action Buttons Pill Stack
                        Box(Modifier.offset(y = (-32).dp)) {
                            ProfileActionButtonsColumn(
                                onEditProfile = onOpenAccount,
                                onTabSelect = onTabSelect,
                                coins = coins,
                            )
                        }
                    }

                    // RIGHT COLUMN: Username, Real Badges, Stats, Level Progress, About Me
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Username + Real Status Badge + PRO Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = displayName,
                                color = AppColors.text,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                            )
                            if (user?.isPremium == true) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ProfileGoldAccent,
                                ) {
                                    Text(
                                        "PRO",
                                        color = Color.Black,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.40f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                                    Text(statusText, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (!user?.username.isNullOrBlank() && user.username != displayName) {
                            Text(
                                text = "@${user.username}",
                                color = AppColors.textMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.offset(y = (-8).dp),
                            )
                        }

                        // Real Badges Showcase with FlowRow
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            badges.forEach { badge ->
                                ProfileBadgePill(badge.label, badge.color, icon = badge.icon)
                            }
                        }

                        // Real Stat Counters Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ProfileStatCounterTile(
                                icon = Icons.Rounded.Star,
                                iconColor = ProfileGoldAccent,
                                value = "Level $level",
                                label = "User Level",
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatCounterTile(
                                icon = Icons.Rounded.MonetizationOn,
                                iconColor = ProfileGoldAccent,
                                value = "฿ $coins",
                                label = "Berries",
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatCounterTile(
                                icon = Icons.Rounded.Bolt,
                                iconColor = Color(0xFFA855F7),
                                value = "$xp XP",
                                label = "Experience",
                                modifier = Modifier.weight(1f),
                            )
                            val joinedDate = user?.joinDate?.split("T")?.firstOrNull() ?: user?.ago
                            ProfileStatCounterTile(
                                icon = if ((user?.karmaPoints ?: 0) > 0) Icons.Rounded.Favorite else Icons.Rounded.CalendarMonth,
                                iconColor = AppColors.accent,
                                value = if ((user?.karmaPoints ?: 0) > 0) "${user?.karmaPoints} Karma" else joinedDate ?: "Active",
                                label = if ((user?.karmaPoints ?: 0) > 0) "Reputation" else "Joined",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Real Level Progress Bar
                        ProfileLevelProgressBar(
                            level = level,
                            xp = xp,
                            xpToNext = xpToNext,
                        )

                        // Real About Me Card
                        ProfileAboutMeCard(
                            bio = user?.bio,
                            website = user?.website,
                            location = user?.location,
                        )
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════════
        // SECTION 1: Economy & Social
        // ══════════════════════════════════════════════════════════════════════════
        BentoSectionHeader("Economy & Social")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Store",
                subtitle = "Frames & Cosmetics",
                icon = Icons.Rounded.ShoppingBag,
                iconColor = Color(0xFFEC4899),
                onClick = { onTabSelect(SettingsTab.Shop) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Berries",
                subtitle = "Balance & Claim",
                icon = Icons.Rounded.Star,
                iconColor = Color(0xFFF59E0B),
                onClick = { onTabSelect(SettingsTab.Berries) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Level",
                subtitle = "Rank & Leaderboard",
                icon = Icons.Rounded.EmojiEvents,
                iconColor = Color(0xFFEAB308),
                onClick = { onTabSelect(SettingsTab.Level) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Sessions",
                subtitle = "Active Devices",
                icon = Icons.Rounded.Devices,
                iconColor = Color(0xFF8B5CF6),
                onClick = { onTabSelect(SettingsTab.Sessions) },
                modifier = Modifier.weight(1f),
            )
        }

        // ══════════════════════════════════════════════════════════════════════════
        // SECTION 2: Streaming & Interface
        // ══════════════════════════════════════════════════════════════════════════
        BentoSectionHeader("Streaming & Interface")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Servers",
                subtitle = "Source Priority",
                icon = Icons.Rounded.Dns,
                iconColor = Color(0xFF3B82F6),
                onClick = { onTabSelect(SettingsTab.Servers) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Preferences",
                subtitle = "Playback & Audio",
                icon = Icons.Rounded.Settings,
                iconColor = Color(0xFFA855F7),
                onClick = { onTabSelect(SettingsTab.Preferences) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Appearance",
                subtitle = "Theme & Layout",
                icon = Icons.Rounded.Palette,
                iconColor = Color(0xFF6366F1),
                onClick = { onTabSelect(SettingsTab.Appearance) },
                modifier = Modifier.weight(1f),
            )
        }

        // ══════════════════════════════════════════════════════════════════════════
        // SECTION 3: Data & Integrations
        // ══════════════════════════════════════════════════════════════════════════
        BentoSectionHeader("Data & Integrations")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Sync",
                subtitle = "MAL & AniList",
                icon = Icons.Rounded.Sync,
                iconColor = Color(0xFF14B8A6),
                onClick = { onTabSelect(SettingsTab.Sync) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Backup",
                subtitle = "Restore & Export",
                icon = Icons.Rounded.Storage,
                iconColor = Color(0xFF0EA5E9),
                onClick = { onTabSelect(SettingsTab.Backup) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Discord",
                subtitle = "Rich Presence",
                icon = Icons.Rounded.Link,
                iconColor = Color(0xFF5865F2),
                onClick = { onTabSelect(SettingsTab.Discord) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Storage",
                subtitle = "Cache & Downloads",
                icon = Icons.Rounded.Storage,
                iconColor = Color(0xFF64748B),
                onClick = { onTabSelect(SettingsTab.Storage) },
                modifier = Modifier.weight(1f),
            )
        }

        // ══════════════════════════════════════════════════════════════════════════
        // SECTION 4: System & Diagnostics
        // ══════════════════════════════════════════════════════════════════════════
        BentoSectionHeader("System & Diagnostics")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoNavCard(
                title = "Security",
                subtitle = "App Lock & Password",
                icon = Icons.Rounded.Security,
                iconColor = Color(0xFFEF4444),
                onClick = { onTabSelect(SettingsTab.Security) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Notifications",
                subtitle = "Episode Alerts",
                icon = Icons.Rounded.Notifications,
                iconColor = Color(0xFFF43F5E),
                onClick = { onTabSelect(SettingsTab.Notifications) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Status",
                subtitle = "Service Health",
                icon = Icons.Rounded.Info,
                iconColor = Color(0xFF10B981),
                onClick = { onTabSelect(SettingsTab.Status) },
                modifier = Modifier.weight(1f),
            )
            BentoNavCard(
                title = "Developer",
                subtitle = "Debug Tools & Logs",
                icon = Icons.Rounded.BugReport,
                iconColor = Color(0xFFE11D48),
                onClick = { onTabSelect(SettingsTab.Developer) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Mobile-Optimized Anime Profile Dashboard.
 * Fluidly responsive and theme-adaptive.
 */
@Composable
internal fun ModernMobileProfileDashboard(
    uiState: SettingsUiState,
    onTabSelect: (SettingsTab) -> Unit,
    onOpenAccount: () -> Unit,
    onBuyPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val user = uiState.userProfile
    val displayName = user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.username?.takeIf { it.isNotBlank() }
        ?: user?.name?.takeIf { it.isNotBlank() }
        ?: if (uiState.isSignedIn) "User" else "Guest"
    val level = user?.level ?: 1
    val xp = user?.xp ?: 0L
    val xpToNext = user?.xpToNext ?: 0
    val coins = user?.coins ?: 0

    val isOnline = !uiState.isOffline && uiState.isSignedIn
    val statusText = when {
        uiState.isOffline -> "Offline"
        uiState.isSignedIn -> "Online"
        else -> "Guest"
    }
    val statusColor = if (isOnline) ProfileOnlineGreen else AppColors.textMuted
    val badges = resolveUserBadges(user)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Mobile Profile Hero Card with Banner & Liquid Glass Border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = Color.Black.copy(alpha = if (AppColors.isDark) 0.45f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (AppColors.isDark) 0.65f else 0.20f),
                )
                .clip(RoundedCornerShape(22.dp))
                .background(DockFrostCardBrush)
                .border(BorderStroke(1.dp, DockFrostBorderBrush), RoundedCornerShape(22.dp)),
        ) {
            Column(Modifier.fillMaxWidth()) {
                // Banner area with Seated Avatar & Edit Profile Button
                Box(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ProfileCoverBanner(coverUrl = user?.chatWallpaperUrl, height = 130)

                    // Seated Row anchored over the banner seam
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 82.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Avatar with glowing ambient halo
                        val hasFrame = !user?.equippedFrameUrl.isNullOrBlank()
                        Box(
                            modifier = Modifier
                                .shadow(12.dp, CircleShape, ambientColor = AppColors.accent.copy(alpha = if (hasFrame) 0.25f else 0.45f))
                                .then(
                                    if (!hasFrame) {
                                        Modifier.border(2.5.dp, AppColors.background, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            ProfileAvatar(
                                url = user?.effectiveAvatar,
                                avatarSize = 74.dp,
                                frameUrl = user?.equippedFrameUrl,
                                frameCacheKey = user?.equippedFrameItemId,
                                contentDescription = displayName,
                            )
                        }

                        // Tactile Edit Profile Button seated gracefully beside avatar on banner seam
                        Box(
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            AppColors.text.copy(alpha = 0.16f),
                                            AppColors.text.copy(alpha = 0.08f),
                                        )
                                    )
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(
                                                AppColors.text.copy(alpha = 0.35f),
                                                AppColors.text.copy(alpha = 0.12f),
                                            )
                                        )
                                    ),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(onClick = onOpenAccount)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = AppColors.text,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    "Edit Profile",
                                    color = AppColors.text,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Profile Details Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 10.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    // Display Name + PRO Badge + Handle + Online Status
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text(
                                text = displayName,
                                color = AppColors.text,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.4).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (user?.isPremium == true) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = ProfileGoldAccent,
                                ) {
                                    Text(
                                        "PRO",
                                        color = Color.Black,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!user?.username.isNullOrBlank() && user.username != displayName) {
                                Text(
                                    text = "@${user.username}",
                                    color = AppColors.textMuted,
                                    fontSize = 12.5.sp,
                                )
                                Box(Modifier.size(3.dp).clip(CircleShape).background(AppColors.textMuted.copy(alpha = 0.5f)))
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.5.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                        .shadow(4.dp, CircleShape, ambientColor = statusColor)
                                )
                                Text(
                                    statusText,
                                    color = statusColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Badges Shelf using FlowRow (Never cuts off or truncates!)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        badges.forEach { badge ->
                            ProfileBadgePill(badge.label, badge.color, icon = badge.icon)
                        }
                    }

                    // Symmetrical Quick Action Pills (Appearance, Store, Berries)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileQuickPill(
                            label = "Appearance",
                            icon = Icons.Rounded.Palette,
                            onClick = { onTabSelect(SettingsTab.Appearance) },
                            modifier = Modifier.weight(1f),
                        )
                        ProfileQuickPill(
                            label = "Store",
                            icon = Icons.Rounded.ShoppingBag,
                            onClick = { onTabSelect(SettingsTab.Shop) },
                            modifier = Modifier.weight(1f),
                        )
                        ProfileQuickPill(
                            label = "Berries",
                            icon = Icons.Rounded.MonetizationOn,
                            badge = "฿$coins",
                            onClick = { onTabSelect(SettingsTab.Berries) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Genuine 2x2 Stats Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileStatCounterTile(
                            icon = Icons.Rounded.Star,
                            iconColor = ProfileGoldAccent,
                            value = "Level $level",
                            label = "User Level",
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatCounterTile(
                            icon = Icons.Rounded.MonetizationOn,
                            iconColor = ProfileGoldAccent,
                            value = "฿ $coins",
                            label = "Berries",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileStatCounterTile(
                            icon = Icons.Rounded.Bolt,
                            iconColor = Color(0xFFA855F7),
                            value = "$xp XP",
                            label = "Experience",
                            modifier = Modifier.weight(1f),
                        )
                        val joinedDate = user?.joinDate?.split("T")?.firstOrNull() ?: user?.ago
                        ProfileStatCounterTile(
                            icon = if ((user?.karmaPoints ?: 0) > 0) Icons.Rounded.Favorite else Icons.Rounded.CalendarMonth,
                            iconColor = AppColors.accent,
                            value = if ((user?.karmaPoints ?: 0) > 0) "${user?.karmaPoints} Karma" else joinedDate ?: "Active",
                            label = if ((user?.karmaPoints ?: 0) > 0) "Reputation" else "Joined",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Level Progress Bar
                    ProfileLevelProgressBar(
                        level = level,
                        xp = xp,
                        xpToNext = xpToNext,
                    )

                    // Genuine About Me Card (only if profile info is present)
                    if (!user?.bio.isNullOrBlank() || !user?.website.isNullOrBlank() || !user?.location.isNullOrBlank()) {
                        ProfileAboutMeCard(
                            bio = user.bio,
                            website = user.website,
                            location = user.location,
                        )
                    }
                }
            }
        }
    }
}
