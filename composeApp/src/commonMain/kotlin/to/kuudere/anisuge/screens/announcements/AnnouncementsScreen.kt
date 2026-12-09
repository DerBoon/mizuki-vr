package com.r3ap3redit.anisurgex.screens.announcements

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.data.models.Announcement
import com.r3ap3redit.anisurgex.data.models.AnnouncementPoll
import com.r3ap3redit.anisurgex.platform.rememberChatImagePicker
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.ui.ProfileAvatar
import com.r3ap3redit.anisurgex.ui.AppToastCard
import com.r3ap3redit.anisurgex.ui.inferAppToastKind
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import com.r3ap3redit.anisurgex.screens.watch.LocalMizukiHazeState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.time.Clock
import kotlin.time.Instant

private object MizukiNotifTokens {
    val Oled: Color get() = AppColors.background
    val CardBg: Color get() = AppColors.surfaceVariant.copy(alpha = 0.82f)
    val CardBorder: Color get() = AppColors.text.copy(alpha = 0.12f)
    val Crimson = Color(0xFFE50914)
    val Amber = Color(0xFFF59E0B)
    val Primary: Color get() = AppColors.text
    val Secondary: Color get() = AppColors.textMuted
    val Muted: Color get() = AppColors.textDim
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementsScreen(
    viewModel: AnnouncementsViewModel,
    onBack: () -> Unit,
    onWatchAnime: (String, Int) -> Unit = { _, _ -> },
    onOpenAnimeInfo: (String) -> Unit = {},
    onOpenChat: (String?) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current
    val pickImage = rememberChatImagePicker(
        allowVideo = false,
        onResult = viewModel::uploadImage,
    )

    LaunchedEffect(Unit) {
        viewModel.load(force = false)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.refreshStatus() }
    }

    state.toast?.let { toast ->
        LaunchedEffect(toast) {
            kotlinx.coroutines.delay(2400)
            viewModel.clearToast()
        }
    }

    if (state.composer.open) {
        AnnouncementComposerDialog(
            state = state.composer,
            saving = state.saving,
            onDismiss = viewModel::dismissComposer,
            onChange = viewModel::updateComposer,
            onPickImage = pickImage,
            onAddPollOption = viewModel::addPollOption,
            onRemovePollOption = viewModel::removePollOption,
            onPollOptionChange = viewModel::updatePollOption,
            onSave = viewModel::saveAnnouncement,
        )
    }

    val mizukiHazeState = remember { HazeState() }
    CompositionLocalProvider(LocalMizukiHazeState provides mizukiHazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(mizukiHazeState)
            .background(AppColors.backgroundGradient),
    ) {
        // A restrained ambient glow keeps this screen aligned with the player surfaces.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            MizukiNotifTokens.Amber.copy(alpha = 0.075f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NotificationInboxTopBar(
                    selectedTab = state.selectedTab,
                    unreadCount = state.unreadCount,
                    isStaff = state.isStaff,
                    isRefreshing = state.isLoading || state.isLoadingAnime || state.isLoadingCommunity,
                    onBack = onBack,
                    onRefresh = { viewModel.loadAll(force = true) },
                    onNewNotice = viewModel::openComposer,
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MizukiNotificationTabs(
                            selectedTab = state.selectedTab,
                            unreadTeamCount = state.announcements.count { !it.read },
                            communityCount = state.communityMentions.count { !it.isRead },
                            animeCount = state.animeReleases.count { !it.isRead },
                            onSelectTab = { viewModel.selectTab(it) },
                            modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        )
                        TextButton(
                            onClick = viewModel::markAllRead,
                            modifier = Modifier.height(30.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        ) {
                            Text("Mark all as read", color = MizukiNotifTokens.Amber, fontSize = 11.sp)
                        }
                    }

                    // Show one category at a time; the tabs choose the visible column.
                    AnimatedContent(
                        targetState = state.selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) { tab ->
                        when (tab) {
                            NotificationTab.Anime -> AnimeReleasesTabContent(
                                releases = state.animeReleases,
                                isLoading = state.isLoadingAnime,
                                onWatch = onWatchAnime,
                                onInfo = onOpenAnimeInfo,
                                onMarkRead = { viewModel.markAnimeRead(it.animeId, it.episodeNumber) },
                                onRetry = { viewModel.loadAnimeReleases(force = true) },
                            )
                            NotificationTab.Community -> CommunityMentionsTabContent(
                                mentions = state.communityMentions,
                                isLoading = state.isLoadingCommunity,
                                onOpenChat = onOpenChat,
                                onRetry = { viewModel.loadCommunityMentions(force = true) },
                            )
                            NotificationTab.Team -> TeamAnnouncementsTabContent(
                                state = state,
                                viewModel = viewModel,
                                uriHandler = uriHandler,
                            )
                        }
                    }
                }

                state.toast?.let {
                    AppToastCard(
                        kind = inferAppToastKind(it),
                        message = it,
                        onDismiss = viewModel::clearToast,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp),
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun NotificationInboxTopBar(
    selectedTab: NotificationTab,
    unreadCount: Int,
    isStaff: Boolean,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onNewNotice: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .mizukiGlass(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        val compact = maxWidth < 520.dp
        val veryCompact = maxWidth < 340.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(if (veryCompact) 38.dp else 42.dp)
                    .mizukiGlass(CircleShape),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AppColors.text,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Notification",
                        color = AppColors.text,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (veryCompact) 16.sp else if (compact) 19.sp else 23.sp,
                        maxLines = 1,
                    )
                    if (!compact) {
                        Text(
                            "INBOX",
                            color = MizukiNotifTokens.Amber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(AppColors.text.copy(alpha = 0.07f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (!veryCompact) {
                    Text(
                        when (selectedTab) {
                            NotificationTab.Anime -> "New episode releases"
                            NotificationTab.Community -> "Mentions, replies and pinned messages"
                            NotificationTab.Team -> if (unreadCount > 0) "$unreadCount unread team notices" else "Official team notices"
                        },
                        color = MizukiNotifTokens.Secondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isRefreshing) {
                Box(
                    modifier = Modifier.size(if (veryCompact) 38.dp else 42.dp).clip(CircleShape).background(MizukiNotifTokens.CardBg),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MizukiNotifTokens.Amber,
                        strokeWidth = 2.dp,
                    )
                }
            } else if (!(veryCompact && selectedTab == NotificationTab.Team && isStaff)) {
                HeaderIconButton(Icons.Default.Refresh, "Refresh", onRefresh)
            }

            if (selectedTab == NotificationTab.Team && isStaff) {
                if (compact) {
                    HeaderIconButton(Icons.Default.Add, "New notice", onNewNotice, emphasized = true)
                } else {
                    Button(
                        onClick = onNewNotice,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MizukiNotifTokens.Amber, contentColor = AppColors.onAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(42.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("New notice", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    emphasized: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(42.dp)
            .then(
                if (emphasized) Modifier.clip(CircleShape).background(AppColors.text)
                else Modifier.mizukiGlass(CircleShape),
            ),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (emphasized) AppColors.background else AppColors.text,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MizukiNotificationTabs(
    selectedTab: NotificationTab,
    unreadTeamCount: Int,
    communityCount: Int,
    animeCount: Int,
    onSelectTab: (NotificationTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 480.dp
        val veryCompact = maxWidth < 310.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(if (AppColors.isDark) 18.dp else 6.dp, RoundedCornerShape(18.dp), spotColor = Color.Black.copy(alpha = if (AppColors.isDark) 1f else 0.25f))
                .mizukiGlass(RoundedCornerShape(18.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        NotificationTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val badgeCount = when (tab) {
                NotificationTab.Team -> if (unreadTeamCount > 0) unreadTeamCount else null
                NotificationTab.Community -> if (communityCount > 0) communityCount else null
                NotificationTab.Anime -> if (animeCount > 0) animeCount else null
            }

            val containerColor = if (isSelected) MizukiNotifTokens.Amber else Color.Transparent
            val contentColor = if (isSelected) AppColors.onAccent else MizukiNotifTokens.Secondary

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(containerColor)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = if (veryCompact) 5.dp else 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = when (tab) {
                        NotificationTab.Anime -> Icons.Outlined.Tv
                        NotificationTab.Community -> Icons.Outlined.AlternateEmail
                        NotificationTab.Team -> Icons.Outlined.Campaign
                    },
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(if (veryCompact) 3.dp else 6.dp))
                Text(
                    text = if (!compact) tab.label else when (tab) {
                        NotificationTab.Anime -> "Anime"
                        NotificationTab.Community -> "Chat"
                        NotificationTab.Team -> "Team"
                    },
                    color = contentColor,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                )
                if (badgeCount != null && !veryCompact) {
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) AppColors.onAccent.copy(alpha = 0.85f) else MizukiNotifTokens.Amber.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            color = MizukiNotifTokens.Amber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AnimeReleasesTabContent(
    releases: List<AnimeEpisodeRelease>,
    isLoading: Boolean,
    onWatch: (String, Int) -> Unit,
    onInfo: (String) -> Unit,
    onMarkRead: (AnimeEpisodeRelease) -> Unit,
    onRetry: () -> Unit,
) {
    when {
        isLoading && releases.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MizukiNotifTokens.Amber, strokeWidth = 3.dp)
            }
        }
        releases.isEmpty() -> {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.05f))
                            .border(1.dp, MizukiNotifTokens.CardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Tv, contentDescription = null, tint = MizukiNotifTokens.Secondary, modifier = Modifier.size(28.dp))
                    }
                    Text("No episode releases right now", color = MizukiNotifTokens.Secondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MizukiNotifTokens.Amber, contentColor = AppColors.onAccent),
                    ) {
                        Text("Check for updates", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        else -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier.fillMaxHeight().widthIn(max = 920.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(releases, key = { "${it.animeId}-${it.episodeNumber}" }) { release ->
                        AnimeReleaseMizukiCard(
                            release = release,
                            onWatch = { onWatch(release.animeId, release.episodeNumber) },
                            onInfo = { onInfo(release.animeId) },
                            onMarkRead = { onMarkRead(release) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeReleaseMizukiCard(
    release: AnimeEpisodeRelease,
    onWatch: () -> Unit,
    onInfo: () -> Unit,
    onMarkRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .mizukiGlass(RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        val compact = maxWidth < 420.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 11.dp else 16.dp),
        ) {
            // Poster thumbnail with subtle border
            Box(
                modifier = Modifier
                    .size(width = if (compact) 64.dp else 76.dp, height = if (compact) 88.dp else 102.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, AppColors.text.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                    .background(AppColors.surfaceVariant)
                    .clickable(onClick = onInfo),
            ) {
                AsyncImage(
                    model = release.posterUrl,
                    contentDescription = release.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    "NEW",
                    color = AppColors.onAccent,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MizukiNotifTokens.Amber)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            // Anime details and action buttons
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MizukiNotifTokens.Amber.copy(alpha = 0.16f))
                            .border(1.dp, MizukiNotifTokens.Amber.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            release.latestEpisode ?: "Episode ${release.episodeNumber}",
                            color = MizukiNotifTokens.Amber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (!compact) release.format?.let { fmt ->
                        Text(
                            fmt,
                            color = MizukiNotifTokens.Secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (!compact) Text(
                        "• ${release.airTime ?: "Recently released"}",
                        color = MizukiNotifTokens.Muted,
                        fontSize = 11.sp,
                    )
                }

                Text(
                    text = release.title,
                    color = MizukiNotifTokens.Primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onInfo),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onWatch,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MizukiNotifTokens.Amber, contentColor = AppColors.onAccent),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Watch Now", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    if (!compact) OutlinedButton(
                        onClick = onInfo,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                        border = BorderStroke(1.dp, MizukiNotifTokens.CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.text),
                    ) {
                        Text("Details", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onMarkRead,
                        modifier = Modifier.size(36.dp).mizukiGlass(CircleShape),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Mark as read", tint = MizukiNotifTokens.Secondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityMentionsTabContent(
    mentions: List<CommunityMentionItem>,
    isLoading: Boolean,
    onOpenChat: (String?) -> Unit,
    onRetry: () -> Unit,
) {
    when {
        isLoading && mentions.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MizukiNotifTokens.Amber, strokeWidth = 3.dp)
            }
        }
        mentions.isEmpty() -> {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(AppColors.text.copy(alpha = 0.05f))
                            .border(1.dp, MizukiNotifTokens.CardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = MizukiNotifTokens.Secondary, modifier = Modifier.size(28.dp))
                    }
                    Text("No tagged messages or pinned alerts", color = MizukiNotifTokens.Secondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("You'll see alerts here when someone tags you (@username), replies, or when staff pins a chat alert.", color = MizukiNotifTokens.Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Button(
                        onClick = { onOpenChat(null) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MizukiNotifTokens.Amber, contentColor = AppColors.onAccent),
                    ) {
                        Text("Open Live Chat", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        else -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier.fillMaxHeight().widthIn(max = 920.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(mentions, key = { it.id }) { item ->
                        CommunityMentionMizukiCard(
                            mention = item,
                            onClick = { onOpenChat(item.targetMessageId) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityMentionMizukiCard(
    mention: CommunityMentionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeColor = Color(mention.type.badgeColorHex)

    BoxWithConstraints(
        modifier = modifier
            .alpha(if (mention.isRead) 0.52f else 1f)
            .mizukiGlass(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        val compact = maxWidth < 390.dp
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
            ) {
                ProfileAvatar(
                    url = mention.authorAvatarUrl,
                    avatarSize = if (compact) 38.dp else 44.dp,
                    frameUrl = mention.authorFrameUrl,
                    contentDescription = mention.authorUsername,
                    playVideo = false,
                    animateFrames = false,
                )

                Column(
                    modifier = Modifier.weight(1f).widthIn(min = 0.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            mention.authorUsername,
                            color = MizukiNotifTokens.Primary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!mention.isRead) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(MizukiNotifTokens.Amber))
                        }
                    }
                    Text(
                        "${mention.contextType} • ${mention.timestamp}",
                        color = MizukiNotifTokens.Muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .border(1.dp, badgeColor.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                        .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (compact) mention.type.compactLabel else mention.type.label,
                        color = badgeColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (compact) 32.dp else 36.dp)
                        .clip(CircleShape)
                        .background(AppColors.text.copy(alpha = 0.08f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Open message",
                        tint = AppColors.text,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Message quote bubble
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.text.copy(alpha = 0.05f))
                    .border(BorderStroke(1.dp, AppColors.text.copy(alpha = 0.08f)), RoundedCornerShape(12.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(badgeColor),
                    )
                    Text(
                        text = mention.snippet,
                        color = AppColors.text.copy(alpha = 0.90f),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        maxLines = if (compact) 3 else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamAnnouncementsTabContent(
    state: AnnouncementsUiState,
    viewModel: AnnouncementsViewModel,
    uriHandler: androidx.compose.ui.platform.UriHandler,
) {
    when {
        state.isLoading && state.announcements.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MizukiNotifTokens.Crimson, strokeWidth = 3.dp)
            }
        }
        state.error != null && state.announcements.isEmpty() -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 80.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(state.error, color = MizukiNotifTokens.Secondary)
                Button(
                    onClick = { viewModel.loadAnnouncements(force = true) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MizukiNotifTokens.Amber, contentColor = AppColors.onAccent),
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            }
        }
        state.announcements.isEmpty() -> {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No official team notices yet", color = MizukiNotifTokens.Secondary, fontSize = 14.sp)
            }
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = 16.dp,
                    vertical = 10.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items(state.announcements, key = { it.id }) { announcement ->
                    AnnouncementMizukiCard(
                        announcement = announcement,
                        onUpvote = { viewModel.toggleUpvote(announcement.id) },
                        onPollVote = { optionId -> viewModel.votePoll(announcement.id, optionId) },
                        onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                    )
                }
                if (state.hasMore) {
                    item {
                        TextButton(
                            onClick = viewModel::loadMore,
                            modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        ) {
                            Text(
                                if (state.isLoading) "Loading…" else "Load more notices",
                                color = MizukiNotifTokens.Crimson,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementMizukiCard(
    announcement: Announcement,
    onUpvote: () -> Unit,
    onPollVote: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .alpha(if (announcement.read) 0.52f else 1f)
            .mizukiGlass(RoundedCornerShape(18.dp), selected = announcement.pinned)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileAvatar(
                    url = announcement.author.avatarUrl,
                    avatarSize = 40.dp,
                    contentDescription = announcement.author.username,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        announcement.author.username,
                        color = MizukiNotifTokens.Primary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatAnnouncementDate(announcement.publishedAt ?: announcement.createdAt),
                        color = MizukiNotifTokens.Muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!announcement.read) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(MizukiNotifTokens.Amber))
                }
                if (announcement.pinned) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MizukiNotifTokens.Amber.copy(alpha = 0.16f))
                            .border(1.dp, MizukiNotifTokens.Amber.copy(alpha = 0.38f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = MizukiNotifTokens.Amber, modifier = Modifier.size(12.dp))
                        Text("PINNED", color = MizukiNotifTokens.Amber, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Text(
                announcement.title,
                color = MizukiNotifTokens.Primary,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
            )

            MarkdownText(announcement.body)

            announcement.media.imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = announcement.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 280.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                        .background(AppColors.surfaceVariant)
                        .clickable { onOpenUrl(url) },
                )
            }

            announcement.media.videoUrl?.takeIf { it.isNotBlank() }?.let { url ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.text.copy(alpha = 0.05f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                        .clickable { onOpenUrl(url) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = MizukiNotifTokens.Amber, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Watch media", color = MizukiNotifTokens.Primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(url, color = MizukiNotifTokens.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            announcement.poll?.takeIf { it.options.isNotEmpty() }?.let { poll ->
                AnnouncementPollMizukiView(poll = poll, onVote = onPollVote)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (announcement.upvoted) Color(0xFFFF5A7D).copy(alpha = 0.18f)
                            else AppColors.text.copy(alpha = 0.06f),
                        )
                        .border(
                            1.dp,
                            if (announcement.upvoted) Color(0xFFFF5A7D).copy(alpha = 0.40f) else AppColors.text.copy(alpha = 0.08f),
                            RoundedCornerShape(999.dp),
                        )
                        .clickable(onClick = onUpvote)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (announcement.upvoted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Upvote",
                        tint = if (announcement.upvoted) Color(0xFFFF5A7D) else MizukiNotifTokens.Secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = announcement.upvoteCount.toString(),
                        color = if (announcement.upvoted) Color(0xFFFF5A7D) else MizukiNotifTokens.Secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnouncementPollMizukiView(
    poll: AnnouncementPoll,
    onVote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalVotes = poll.options.sumOf { it.votes }.coerceAtLeast(1)
    val hasVoted = poll.myOptionId != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.text.copy(alpha = 0.05f))
            .border(1.dp, AppColors.text.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        poll.question.takeIf { it.isNotBlank() }?.let { q ->
            Text(q, color = MizukiNotifTokens.Primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        poll.options.forEach { opt ->
            val percent = (opt.votes.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f)
            val selected = poll.myOptionId == opt.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) MizukiNotifTokens.Amber.copy(alpha = 0.20f) else AppColors.text.copy(alpha = 0.04f),
                    )
                    .border(
                        1.dp,
                        if (selected) MizukiNotifTokens.Amber.copy(alpha = 0.50f) else AppColors.text.copy(alpha = 0.06f),
                        RoundedCornerShape(10.dp),
                    )
                    .clickable { onVote(opt.id) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        opt.text,
                        color = if (selected) AppColors.text else MizukiNotifTokens.Secondary,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = 13.sp,
                    )
                    if (hasVoted) {
                        Text(
                            "${(percent * 100).toInt()}%",
                            color = if (selected) MizukiNotifTokens.Amber else MizukiNotifTokens.Muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (hasVoted) {
                    LinearProgressIndicator(
                        progress = { percent },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                        color = if (selected) MizukiNotifTokens.Amber else MizukiNotifTokens.Secondary.copy(alpha = 0.6f),
                        trackColor = AppColors.text.copy(alpha = 0.08f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = AppColors.text.copy(alpha = 0.85f),
        fontSize = 14.sp,
        lineHeight = 21.sp,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnouncementComposerDialog(
    state: AnnouncementComposerState,
    saving: Boolean,
    onDismiss: () -> Unit,
    onChange: ((AnnouncementComposerState) -> AnnouncementComposerState) -> Unit,
    onPickImage: () -> Unit,
    onAddPollOption: () -> Unit,
    onRemovePollOption: (Int) -> Unit,
    onPollOptionChange: (Int, String) -> Unit,
    onSave: () -> Unit,
) {
    val validPoll = state.pollOptions.isEmpty() || state.pollOptions.count { it.isNotBlank() } >= 2
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        containerColor = AppColors.surface,
        tonalElevation = 0.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("New announcement", color = AppColors.text, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text("Publish an official Team Notice", color = MizukiNotifTokens.Secondary, fontSize = 12.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = { t -> onChange { it.copy(title = t) } },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = state.body,
                    onValueChange = { b -> onChange { it.copy(body = b) } },
                    label = { Text("Message") },
                    placeholder = { Text("Write the announcement…") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                )

                Text("Publishing", color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(true to "Publish now", false to "Save draft").forEach { (publishNow, label) ->
                        FilterChip(
                            selected = state.publishNow == publishNow,
                            onClick = { onChange { it.copy(publishNow = publishNow) } },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.text,
                                selectedLabelColor = AppColors.background,
                                containerColor = AppColors.text.copy(alpha = 0.05f),
                                labelColor = MizukiNotifTokens.Secondary,
                            ),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .mizukiGlass(RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Pin to top", color = AppColors.text, fontWeight = FontWeight.SemiBold)
                        Text("Keep this notice above newer posts", color = MizukiNotifTokens.Secondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.pinned,
                        onCheckedChange = { p -> onChange { it.copy(pinned = p) } },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = MizukiNotifTokens.Amber,
                            checkedThumbColor = Color.Black,
                        ),
                    )
                }

                HorizontalDivider(color = AppColors.text.copy(alpha = 0.08f))
                Text("Media", color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                if (state.imageUrl.isNotBlank()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black),
                    ) {
                        AsyncImage(
                            model = state.imageUrl,
                            contentDescription = "Attached announcement image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { onChange { it.copy(imageUrl = "") } },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f)),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove image", tint = AppColors.text)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onPickImage,
                        enabled = !state.uploadingImage,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MizukiNotifTokens.CardBorder),
                    ) {
                        if (state.uploadingImage) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.text)
                        } else {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(if (state.uploadingImage) "Uploading…" else "Attach image")
                    }
                }
                OutlinedTextField(
                    value = state.videoUrl,
                    onValueChange = { value -> onChange { it.copy(videoUrl = value) } },
                    label = { Text("Video URL (optional)") },
                    placeholder = { Text("https://…") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                HorizontalDivider(color = AppColors.text.copy(alpha = 0.08f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Poll", color = AppColors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Add 2–6 choices", color = MizukiNotifTokens.Secondary, fontSize = 11.sp)
                    }
                    TextButton(
                        onClick = {
                            if (state.pollOptions.isEmpty()) {
                                onAddPollOption()
                                onAddPollOption()
                            } else {
                                onAddPollOption()
                            }
                        },
                        enabled = state.pollOptions.size < 6,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.pollOptions.isEmpty()) "Add poll" else "Add choice")
                    }
                }
                if (state.pollOptions.isNotEmpty()) {
                    OutlinedTextField(
                        value = state.pollQuestion,
                        onValueChange = { value -> onChange { it.copy(pollQuestion = value) } },
                        label = { Text("Question (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    state.pollOptions.forEachIndexed { index, option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = option,
                                onValueChange = { value -> onPollOptionChange(index, value) },
                                label = { Text("Choice ${index + 1}") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            IconButton(onClick = { onRemovePollOption(index) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove choice", tint = MizukiNotifTokens.Secondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !saving && !state.uploadingImage && validPoll &&
                    state.title.trim().length >= 3 && state.body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MizukiNotifTokens.Amber, contentColor = AppColors.onAccent),
                shape = RoundedCornerShape(13.dp),
            ) {
                Text(
                    if (saving) "Saving…" else if (state.publishNow) "Publish notice" else "Save draft",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("Cancel", color = MizukiNotifTokens.Secondary)
            }
        },
    )
}

private fun formatAnnouncementDate(isoString: String): String {
    val instant = runCatching { Instant.parse(isoString) }.getOrNull()
        ?: return isoString.take(10).ifBlank { "Recent" }
    val elapsedSeconds = ((Clock.System.now().toEpochMilliseconds() - instant.toEpochMilliseconds()) / 1_000L)
        .coerceAtLeast(0L)
    return when {
        elapsedSeconds < 60 -> "Just now"
        elapsedSeconds < 3_600 -> "${elapsedSeconds / 60}m ago"
        elapsedSeconds < 86_400 -> "${elapsedSeconds / 3_600}h ago"
        elapsedSeconds < 604_800 -> "${elapsedSeconds / 86_400}d ago"
        else -> isoString.take(10)
    }
}
