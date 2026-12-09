package com.r3ap3redit.anisurgex.screens.chat

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import com.r3ap3redit.anisurgex.platform.isDesktopPlatform
import coil3.compose.AsyncImage
import com.r3ap3redit.anisurgex.theme.AppColors
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.chat_bg
import org.jetbrains.compose.resources.painterResource
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.ChatAction
import com.r3ap3redit.anisurgex.data.models.ChatAnimeCard
import com.r3ap3redit.anisurgex.data.models.ChatExtensionShare
import com.r3ap3redit.anisurgex.data.models.ChatImageAttachment
import com.r3ap3redit.anisurgex.data.models.CHAT_REACTION_EMOJIS
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.ChatTypingUser
import com.r3ap3redit.anisurgex.data.models.ChatPinnedMessage
import com.r3ap3redit.anisurgex.extensions.ExtensionEngine
import com.r3ap3redit.anisurgex.platform.ChatImagePick
import com.r3ap3redit.anisurgex.utils.Uri
import com.r3ap3redit.anisurgex.ui.ChatUsernameLabel
import com.r3ap3redit.anisurgex.ui.ChatDecoratedAvatar
import com.r3ap3redit.anisurgex.ui.StickerInline
import com.r3ap3redit.anisurgex.ui.StickerPickerDialog
import com.r3ap3redit.anisurgex.ui.chatAccentColor
import com.r3ap3redit.anisurgex.platform.copyToClipboard
import com.r3ap3redit.anisurgex.platform.rememberChatImagePicker

private fun deepLinkChatLog(message: String) {
    println("[AnisurgeDeepLink] chat $message")
}

// ── Messaging palette — Talkior-inspired: art dominates, bubbles are ghost-thin ─
private val ChatBg = Color(0xFF000000)
private val ChatBgMid = Color(0xFF010408)
private val ChatBgDeep = Color(0xFF000000)
private val ChatSurface = Color(0x22000000)         // nearly transparent — art shows through everything
private val ChatSurfaceElevated = Color(0x55000000)  // sheets only
private val ChatComposerBar = Color(0xCC000000)      // composer bottom strip
/** Outgoing — very dark translucent ghost bubble */
private val ChatBubbleMine = Color(0xAA000000)       // near-black @ 67%
private val ChatBubbleMineDeep = Color(0x88000000)
private val ChatBubbleMineGlass = Brush.verticalGradient(
    listOf(Color(0xBB0D1220), Color(0x99080E1A))
)
/** Incoming — ultra-light frosted translucent teal-indigo */
private val ChatBubbleOther = Color(0xFF4F63D8)
private val ChatBubbleOtherSoft = Color(0x88203058)  // very translucent
private val ChatBubbleOtherGlass = Brush.verticalGradient(
    listOf(Color(0x991B2B54), Color(0x77162244))
)
private val ChatBrand = Color(0xFF8B9CF8)
private val ChatBrandDeep = Color(0xFF5B6FE0)
private val ChatHairline = Color.White.copy(alpha = 0.08f)
private val ChatOnline = Color(0xFF34C759)
private val ChatConnecting = Color(0xFFFFD60A)
private val ChatOffline = Color(0xFF8E8E93)
private val ChatError = Color(0xFFFF453A)
private val ChatProGold = Color(0xFFFFD60A)
private val ChatStaffBlue = Color(0xFF64D2FF)
private val ChatLabel = Color.White.copy(alpha = 0.97f)
private val ChatSecondary = Color.White.copy(alpha = 0.60f)
private val ChatIconCircle = Color(0x55000000)
/** Side padding */
private val ChatListSidePad = 6.dp
private val ChatRowSidePad = 6.dp
/** Bubble corner radius — full pill */
private val ChatBubbleRadius = 22.dp

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiveChatScreen(
    viewModel: LiveChatViewModel,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onAction: (String) -> Unit = {},
    announcementUnreadCount: Int = 0,
    onAnnouncementsClick: () -> Unit = {},
    onExit: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val displayMessages = state.messages
    val listState = rememberLazyListState()
    var didInitialScroll by remember { mutableStateOf(false) }
    var messageCountBeforeOlder by remember { mutableIntStateOf(0) }
    var stickerPickerOpen by remember { mutableStateOf(false) }
    var previewChatImage by remember { mutableStateOf<ChatImageAttachment?>(null) }
    var highlightMessageId by remember { mutableStateOf<String?>(null) }
    /** Local jump target when user taps a reply quote (not a deep-link). */
    var jumpToMessageId by remember { mutableStateOf<String?>(null) }
    /** True when the list is near the newest row and not in a mid-history context window. */
    var isNearLatest by remember { mutableStateOf(true) }
    var sendPulse by remember { mutableStateOf(false) }
    val chatScope = rememberCoroutineScope()
    val composerLift by animateDpAsState(
        targetValue = if (state.isSending) 6.dp else 0.dp,
        animationSpec = tween(180),
        label = "chat-composer-lift",
    )
    val sendScale by animateFloatAsState(
        targetValue = when {
            state.isSending -> 0.88f
            sendPulse -> 1.12f
            else -> 1f
        },
        animationSpec = tween(150),
        label = "chat-send-scale",
    )
    val sendRotation by animateFloatAsState(
        targetValue = if (sendPulse) -18f else 0f,
        animationSpec = tween(150),
        label = "chat-send-rotation",
    )
    val pickChatImage = rememberChatImagePicker(
        allowVideo = false,
        onError = viewModel::onImagePickFailed,
        onResult = viewModel::onImagePicked,
    )

    DisposableEffect(Unit) {
        didInitialScroll = false
        viewModel.onScreenVisible()
        onDispose { viewModel.onScreenHidden() }
    }

    // When ViewModel signals a fresh "open at latest" (reopen / first load), re-allow bottom jump.
    LaunchedEffect(state.openSeq) {
        if (state.openSeq > 0 && state.highlightMessageId == null) {
            didInitialScroll = false
        }
    }

    /** LazyColumn prepends a "load older" header when history can page up — adjust indices. */
    fun lazyIndexForMessage(messageIndex: Int): Int {
        val header = if (state.hasMoreOlder || state.isLoadingOlder) 1 else 0
        return (messageIndex + header).coerceAtLeast(0)
    }

    suspend fun scrollToLatest() {
        // Read live state — forceLatest may have replaced the composition-time list.
        val snap = viewModel.uiState.value
        if (snap.messages.isEmpty()) return
        val header = if (snap.hasMoreOlder || snap.isLoadingOlder) 1 else 0
        val target = (snap.messages.lastIndex + header).coerceAtLeast(0)
        listState.scrollToItem(target)
    }

    // Open / reopen → land on first unread if any, else newest.
    // Keyed on openSeq so exit→reopen always re-jumps even when the newest message id is unchanged.
    LaunchedEffect(
        state.openSeq,
        state.isLoading,
        state.highlightMessageId,
        state.firstUnreadMessageId,
        displayMessages.size,
    ) {
        if (state.isLoading || displayMessages.isEmpty()) return@LaunchedEffect
        if (state.highlightMessageId != null) {
            // Deep-link path handles scroll; don't mark ready until it does.
            return@LaunchedEffect
        }
        // openSeq == 0 only before first history load; still try after messages appear.
        if (didInitialScroll) return@LaunchedEffect
        // Settle layout then jump — never leave index 0 (that triggers loadOlder).
        snapshotFlow { listState.layoutInfo.totalItemsCount }
            .filter { it > 0 }
            .first()
        delay(16)
        val unreadId = state.firstUnreadMessageId
        val unreadIdx = unreadId?.let { id -> displayMessages.indexOfFirst { it.id == id } } ?: -1
        if (unreadIdx >= 0) {
            // Resume where the user left off (first unseen message).
            listState.scrollToItem(lazyIndexForMessage(unreadIdx))
            isNearLatest = false
        } else {
            scrollToLatest()
            viewModel.markAllChatSeen()
        }
        // Confirm we're not stuck at top before enabling load-older / auto-follow.
        delay(48)
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        val lastItem = listState.layoutInfo.totalItemsCount - 1
        if (unreadIdx < 0 && lastVisible < lastItem - 2 && lastItem > 0) {
            scrollToLatest()
            delay(32)
        }
        didInitialScroll = true
    }

    // Stick to bottom for new messages when user is already near the latest.
    LaunchedEffect(displayMessages.lastOrNull()?.id, state.highlightMessageId) {
        if (!didInitialScroll || displayMessages.isEmpty()) return@LaunchedEffect
        if (state.highlightMessageId != null || highlightMessageId != null) return@LaunchedEffect
        val total = listState.layoutInfo.totalItemsCount
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        val nearBottom = total <= 0 || lastVisible >= total - 3
        if (nearBottom) {
            scrollToLatest()
        }
    }

    LaunchedEffect(state.isLoadingOlder) {
        if (state.isLoadingOlder) {
            messageCountBeforeOlder = displayMessages.size
        }
    }

    LaunchedEffect(state.isLoadingOlder, displayMessages.size) {
        if (!state.isLoadingOlder && messageCountBeforeOlder > 0) {
            val added = displayMessages.size - messageCountBeforeOlder
            if (added > 0) {
                // Preserve viewport after prepending older pages (header stays at 0).
                val header = if (state.hasMoreOlder || state.isLoadingOlder) 1 else 0
                val newIndex = (listState.firstVisibleItemIndex + added).coerceAtLeast(header)
                listState.scrollToItem(
                    newIndex,
                    listState.firstVisibleItemScrollOffset,
                )
            }
            messageCountBeforeOlder = 0
        }
    }

    LaunchedEffect(state.isSending) {
        if (state.isSending) {
            sendPulse = true
            delay(130)
            sendPulse = false
        }
    }

    // Load older only when the user deliberately scrolls to the top — never on first open.
    LaunchedEffect(didInitialScroll, state.hasMoreOlder, state.isLoadingOlder) {
        if (!didInitialScroll) return@LaunchedEffect
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .filter { (index, offset) ->
                !state.isLoadingOlder &&
                    state.hasMoreOlder &&
                    displayMessages.isNotEmpty() &&
                    // Header item only (index 0). Avoid index<=1 which fired while still settling.
                    index == 0 &&
                    offset < 48
            }
            .collect {
                viewModel.loadOlderMessages()
            }
    }

    // Keep this entirely out of composition. Reading visible rows as a composable state
    // invalidated the whole chat screen on every scroll tick, which made even an empty chat
    // feel sticky. Read receipts do not need to redraw anything.
    // Scrolling through messages marks them seen (no down-arrow required).
    LaunchedEffect(listState) {
        snapshotFlow {
            val ids = listState.layoutInfo.visibleItemsInfo
                .mapNotNull { info ->
                    // Prefer item keys (message ids); fall back to content type/index mapping.
                    (info.key as? String)?.takeIf { it.isNotBlank() && it != "load-older-header" }
                }
                .toSet()
            // Mark as soon as layout has items — don't wait for openSeq settle so
            // reading unread mid-list advances the watermark immediately.
            val ready = listState.layoutInfo.totalItemsCount > 0
            ready to ids
        }
            .distinctUntilChanged()
            .collect { (ready, ids) ->
                if (ready && ids.isNotEmpty()) {
                    viewModel.onVisibleMessagesChanged(ids)
                }
            }
    }

    // Track whether user is at the live latest (for scroll-to-bottom chip).
    LaunchedEffect(listState, state.hasMoreNewer, displayMessages.lastOrNull()?.id) {
        snapshotFlow {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val nearEnd = total <= 0 || lastVisible >= total - 2
            // Mid-history context (after jumping to an old reply) is never "at latest".
            nearEnd && !viewModel.uiState.value.hasMoreNewer
        }
            .distinctUntilChanged()
            .collect { isNearLatest = it }
    }

    // Scroll + flash a message by id (deep-link OR reply-quote tap).
    suspend fun scrollAndFlashMessage(targetId: String, fromDeepLink: Boolean) {
        if (targetId.isBlank()) return
        if (fromDeepLink) {
            snapshotFlow {
                val s = viewModel.uiState.value
                Triple(s.isLoading, s.needsAuth, s.messages.size)
            }
                .filter { (loading, needsAuth, count) -> !loading && !needsAuth && count > 0 }
                .first()
        }

        var idx = viewModel.uiState.value.messages.indexOfFirst { it.id == targetId }

        // In-list miss → load a context window around the target (handles very old replies).
        // Page-by-page loadOlder rarely reaches far-back messages and just "does nothing".
        if (idx < 0) {
            val loaded = viewModel.ensureMessageInWindow(targetId)
            idx = viewModel.uiState.value.messages.indexOfFirst { it.id == targetId }
            if (!loaded || idx < 0) {
                deepLinkChatLog("highlight miss id=$targetId (context unavailable)")
                if (fromDeepLink) viewModel.clearHighlightMessage()
                return
            }
        }

        deepLinkChatLog("highlight hit id=$targetId idx=$idx")
        didInitialScroll = true
        isNearLatest = false
        highlightMessageId = targetId
        snapshotFlow { listState.layoutInfo.totalItemsCount }
            .filter { it > 0 }
            .first()
        delay(16)
        val snap = viewModel.uiState.value
        val displayIdx = snap.messages.indexOfFirst { it.id == targetId }.takeIf { it >= 0 } ?: idx
        val header = if (snap.hasMoreOlder || snap.isLoadingOlder) 1 else 0
        val lazyIdx = (displayIdx + header).coerceAtLeast(0)
        listState.animateScrollToItem(lazyIdx)
        delay(450)
        highlightMessageId = null
        delay(140)
        highlightMessageId = targetId
        delay(1100)
        highlightMessageId = null
        if (fromDeepLink) viewModel.clearHighlightMessage()
    }

    // Deep-link / notification: wait until history is ready, then scroll + flash the message.
    // Key on highlightRequestId so a second notification for the same id still re-jumps.
    LaunchedEffect(state.highlightRequestId, state.highlightMessageId) {
        val targetId = state.highlightMessageId ?: return@LaunchedEffect
        if (state.highlightRequestId <= 0) return@LaunchedEffect
        scrollAndFlashMessage(targetId, fromDeepLink = true)
    }

    // Tap reply quote → jump to original message
    LaunchedEffect(jumpToMessageId) {
        val targetId = jumpToMessageId ?: return@LaunchedEffect
        scrollAndFlashMessage(targetId, fromDeepLink = false)
        jumpToMessageId = null
    }

    fun onScrollToLatestClick() {
        chatScope.launch {
            if (viewModel.uiState.value.hasMoreNewer) {
                // Mid-history after a reply jump — reload newest page.
                val seqBefore = viewModel.uiState.value.openSeq
                viewModel.jumpToLatest()
                snapshotFlow { viewModel.uiState.value.openSeq }
                    .filter { it > seqBefore }
                    .first()
                delay(40)
            }
            scrollToLatest()
            viewModel.markAllChatSeen()
            isNearLatest = true
        }
    }

    state.selectedMember?.let { member ->
        ChatMemberSheet(
            member = member,
            onDismiss = viewModel::dismissMemberProfile,
            onAnimeClick = { animeId ->
                viewModel.dismissMemberProfile()
                onAction("anisurgex://anime/$animeId")
            },
        )
    }

    if (state.animePickerOpen) {
        AnimePickerDialog(
            query = state.animePickerQuery,
            results = state.animePickerResults,
            isLoading = state.animePickerLoading,
            error = state.animePickerError,
            onQueryChange = viewModel::onAnimePickerQueryChange,
            onSelect = viewModel::sendAnimeCard,
            onDismiss = viewModel::dismissAnimePicker,
        )
    }

    if (stickerPickerOpen) {
        StickerPickerDialog(
            stickers = state.stickers,
            isLoading = state.isLoadingStickers,
            error = state.stickerError,
            coins = state.stickerCoins,
            isPremium = state.isPremium,
            purchasingStickerId = state.purchasingStickerId,
            onRefresh = { viewModel.loadStickers(force = true) },
            onDismiss = { stickerPickerOpen = false },
            onPurchase = viewModel::purchaseSticker,
            onSelect = { sticker ->
                stickerPickerOpen = false
                viewModel.sendSticker(sticker)
            },
        )
    }

    var showStaffAdminSheet by remember { mutableStateOf(false) }

    if (showStaffAdminSheet) {
        StaffChatAdminSheet(
            notice = state.moderationNotice,
            currentSlowmode = state.slowmodeSeconds,
            currentAnnouncement = state.staffAnnouncement,
            entries = state.moderationEntries,
            listLoading = state.moderationListLoading,
            onLoadModeration = viewModel::loadModeration,
            onUnban = viewModel::unbanUser,
            onUntimeout = viewModel::clearTimeout,
            onDismiss = {
                showStaffAdminSheet = false
                viewModel.clearModerationNotice()
            },
            onSetSlowmode = viewModel::setSlowmode,
            onPurgeMessages = viewModel::purgeRecentMessages,
            onSetPinnedAnnouncement = viewModel::setPinnedAnnouncement,
            onTimeoutUser = viewModel::timeoutUser,
            onBanUser = viewModel::banUser,
        )
    }

    val isDesktopChat = isDesktopPlatform

    Box(Modifier.fillMaxSize()) {
        // Wallpaper on all platforms (desktop + phone)
        LiveChatBackground(desktop = isDesktopChat)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                LiveChatTopBar(
                    roomName = state.roomName.ifBlank { "Community" },
                    connectionState = state.connectionState,
                    onlineCount = state.onlineCount,
                    announcementUnreadCount = announcementUnreadCount,
                    isStaff = state.isCurrentUserStaff,
                    onBack = onBack,
                    onAnnouncementsClick = onAnnouncementsClick,
                    onStaffAdminClick = { showStaffAdminSheet = true },
                    onExit = onExit,
                )
            },
            containerColor = Color.Transparent,
        ) { padding ->
            when {
                state.needsAuth -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(horizontal = 36.dp)
                                .widthIn(max = 360.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ChatSurfaceElevated)
                                .border(1.dp, ChatHairline, RoundedCornerShape(16.dp))
                                .padding(horizontal = 28.dp, vertical = 32.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.EmojiEmotions,
                                    contentDescription = null,
                                    tint = AppColors.accent,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "Join the conversation",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Sign in with your Anisurge account to chat with the community.",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = onSignIn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.accent,
                                    contentColor = AppColors.onAccent,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Sign in", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                state.isLoading -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = AppColors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Loading chat…",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                else -> {
                    // ── Structured zones: [messages] / [composer] ─────────────────
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .imePadding()
                            .then(
                                if (!isDesktopChat) Modifier.navigationBarsPadding()
                                else Modifier,
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .then(
                                    // Full width on all platforms — no centered island.
                                    Modifier,
                                ),
                        ) {
                            if (state.error != null) {
                                Text(
                                    state.error ?: "",
                                    color = AppColors.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (isDesktopChat) 4.dp else 16.dp, vertical = 8.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppColors.error.copy(alpha = 0.1f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }

                            CompositionLocalProvider(LocalOverscrollFactory provides null) {
                                Column(modifier = Modifier.weight(1f)) {
                                    state.staffAnnouncement?.let { announcement ->
                                        ChatAnnouncementBanner(
                                            text = announcement,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    horizontal = if (isDesktopChat) 0.dp else 12.dp,
                                                    vertical = if (isDesktopChat) 6.dp else 4.dp,
                                                ),
                                        )
                                    }
                                    state.pinnedMessage?.let { pinned ->
                                        if (pinned.messageId != state.dismissedPinId) {
                                            PinnedMessageBanner(
                                                pinned = pinned,
                                                isStaff = state.isCurrentUserStaff,
                                                onDismiss = { viewModel.pinMessage(pinned.messageId, pin = false) },
                                                onDismissForMe = { viewModel.dismissPinnedMessage(pinned.messageId) },
                                                onClick = { viewModel.requestHighlightMessage(pinned.messageId) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isDesktopChat) 0.dp else 12.dp,
                                                        vertical = if (isDesktopChat) 8.dp else 4.dp,
                                                    ),
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            // No opaque panel — wallpaper stays visible behind messages.
                                            .then(
                                                if (isDesktopChat) {
                                                    Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        val lastMsgReadBy = remember(
                                            state.readReceipts,
                                            displayMessages.lastOrNull()?.id,
                                        ) {
                                            val lastMsg = displayMessages.lastOrNull()
                                            if (lastMsg != null) {
                                                state.readReceipts
                                                    .firstOrNull { it.messageId == lastMsg.id }
                                                    ?.readByUsername
                                            } else {
                                                null
                                            }
                                        }

                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(
                                                start = ChatListSidePad,
                                                end = ChatListSidePad,
                                                top = if (isDesktopChat) 8.dp else 4.dp,
                                                bottom = if (isDesktopChat) 10.dp else 8.dp,
                                            ),
                                            // Per-row topPadding handles group gaps; keep list spacing zero
                                            verticalArrangement = Arrangement.spacedBy(0.dp),
                                        ) {
                                            if (state.isLoadingOlder || state.hasMoreOlder) {
                                                item(key = "load-older-header") {
                                                    Box(
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (state.isLoadingOlder) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(16.dp),
                                                                color = Color.White.copy(alpha = 0.4f),
                                                                strokeWidth = 1.5.dp,
                                                            )
                                                        } else {
                                                            Text(
                                                                "Earlier messages",
                                                                color = Color.White.copy(alpha = 0.32f),
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Medium,
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            if (displayMessages.isEmpty()) {
                                                item {
                                                    Column(
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 56.dp, horizontal = 24.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Text(
                                                            "No messages yet",
                                                            color = Color.White.copy(alpha = 0.7f),
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                        Spacer(Modifier.height(6.dp))
                                                        Text(
                                                            "Be the first to say hi",
                                                            color = Color.White.copy(alpha = 0.38f),
                                                            fontSize = 13.sp,
                                                        )
                                                    }
                                                }
                                            } else {
                                                itemsIndexed(
                                                    displayMessages,
                                                    key = { _, msg -> msg.id },
                                                    contentType = { _, msg ->
                                                        var ct = if (msg.userId == state.currentUserId) 0 else 8
                                                        if (!msg.avatarFrameUrl.isNullOrBlank() ||
                                                            !msg.avatarOuterUrl.isNullOrBlank()
                                                        ) {
                                                            ct += 1
                                                        }
                                                        if (msg.metadata.sticker != null) ct += 2
                                                        if (msg.metadata.image != null) ct += 4
                                                        ct
                                                    },
                                                ) { index, message ->
                                                    val prevMessage = displayMessages.getOrNull(index - 1)
                                                    val nextMessage = displayMessages.getOrNull(index + 1)
                                                    val isFirstInGroup = prevMessage?.userId != message.userId
                                                    val isLastInGroup = nextMessage?.userId != message.userId
                                                    val showNewDivider =
                                                        state.firstUnreadMessageId != null &&
                                                            message.id == state.firstUnreadMessageId

                                                    Column(Modifier.fillMaxWidth()) {
                                                        if (showNewDivider) {
                                                            NewMessagesDivider(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(vertical = 10.dp),
                                                            )
                                                        }
                                                        ChatMessageRow(
                                                            message = message,
                                                            isMine = message.userId == state.currentUserId,
                                                            showHeader = isFirstInGroup,
                                                            showAvatar = isFirstInGroup,
                                                            showTimestamp = isLastInGroup,
                                                            isHighlighted = message.id == highlightMessageId,
                                                            knownStaff = state.knownStaffUsernames,
                                                            onProfileClick = { viewModel.showMemberProfile(message) },
                                                            onImageClick = { previewChatImage = it },
                                                            onActionClick = onAction,
                                                            onReply = if (!state.needsAuth) {
                                                                { viewModel.startReply(message) }
                                                            } else {
                                                                null
                                                            },
                                                            onReplyQuoteClick = { parentId ->
                                                                if (parentId.isNotBlank()) {
                                                                    jumpToMessageId = parentId
                                                                }
                                                            },
                                                            onDelete = if (state.isCurrentUserStaff) {
                                                                { viewModel.deleteMessage(message.id) }
                                                            } else {
                                                                null
                                                            },
                                                            onPin = if (state.isCurrentUserStaff) {
                                                                { viewModel.pinMessage(message.id, true) }
                                                            } else {
                                                                null
                                                            },
                                                            onReact = if (!state.needsAuth) {
                                                                { emoji -> viewModel.toggleReaction(message.id, emoji) }
                                                            } else {
                                                                null
                                                            },
                                                            readByUsername = if (index == displayMessages.lastIndex) {
                                                                lastMsgReadBy
                                                            } else {
                                                                null
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (state.typingUsers.isNotEmpty()) {
                                            TypingIndicatorOverlay(
                                                users = state.typingUsers,
                                                messages = displayMessages,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                                            )
                                        }

                                        // Floating Mention Jump Pill (top-right)
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = state.unreadMentionIds.isNotEmpty(),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(
                                                    end = if (isDesktopChat) 14.dp else 12.dp,
                                                    top = 10.dp,
                                                ),
                                            enter = fadeIn(tween(180)) + scaleIn(
                                                initialScale = 0.85f,
                                                animationSpec = tween(180),
                                            ),
                                            exit = fadeOut(tween(140)) + scaleOut(
                                                targetScale = 0.85f,
                                                animationSpec = tween(140),
                                            ),
                                        ) {
                                            MentionJumpPill(
                                                count = state.unreadMentionIds.size,
                                                isStaff = state.isCurrentUserStaff,
                                                onClick = { viewModel.jumpToNextMention() },
                                            )
                                        }

                                        // Round or pill control to jump back to newest messages / unread count.
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = didInitialScroll && (!isNearLatest || state.hasMoreNewer || state.unreadCount > 0),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(
                                                    end = if (isDesktopChat) 14.dp else 12.dp,
                                                    bottom = if (state.typingUsers.isNotEmpty()) 36.dp else 12.dp,
                                                ),
                                            enter = fadeIn(tween(160)) + scaleIn(
                                                initialScale = 0.82f,
                                                animationSpec = tween(160),
                                            ),
                                            exit = fadeOut(tween(120)) + scaleOut(
                                                targetScale = 0.82f,
                                                animationSpec = tween(120),
                                            ),
                                        ) {
                                            ScrollToLatestButton(
                                                unreadCount = state.unreadCount,
                                                onClick = { onScrollToLatestClick() },
                                            )
                                        }
                                    }
                                }
                            }

                            // ── Composer zone — barely-there gradient so art shows through ──
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.40f),
                                                Color.Black.copy(alpha = 0.65f),
                                            ),
                                        ),
                                    )
                                    .padding(
                                        horizontal = ChatListSidePad + 2.dp,
                                        vertical = if (isDesktopChat) 10.dp else 8.dp,
                                    ),
                            ) {
                                if (state.cooldownSecondsLeft > 0) {
                                    Text(
                                        "Slow mode · ${state.cooldownSecondsLeft}s",
                                        color = ChatError.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                                    )
                                }
                                state.replyingTo?.let { parent ->
                                    ReplyComposerBanner(
                                        parent = parent,
                                        onCancel = viewModel::cancelReply,
                                    )
                                    Spacer(Modifier.height(if (isDesktopChat) 8.dp else 6.dp))
                                }
                                if (shouldShowStaffSuggestion(state.draft) || shouldShowSurgeSuggestion(state.draft)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (shouldShowStaffSuggestion(state.draft)) {
                                            StaffMentionSuggestion(onClick = viewModel::insertStaffMention)
                                        }
                                        if (shouldShowSurgeSuggestion(state.draft)) {
                                            SurgeMentionSuggestion(onClick = viewModel::insertSurgeMention)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                                if (shouldShowCommandSuggestion(state.draft)) {
                                    CommandSuggestionRow(onCommand = viewModel::executeSlashCommand)
                                    Spacer(Modifier.height(6.dp))
                                }
                                state.pendingImage?.let { pending ->
                                    PendingChatImageChip(
                                        pick = pending,
                                        onRemove = viewModel::removePendingImage,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                }
                                // Liquid-glass composer pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.12f),
                                                    Color.White.copy(alpha = 0.05f),
                                                    ChatSurfaceElevated.copy(alpha = 0.88f),
                                                ),
                                            ),
                                        )
                                        .border(
                                            1.dp,
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.28f),
                                                    Color.White.copy(alpha = 0.08f),
                                                ),
                                            ),
                                            RoundedCornerShape(999.dp),
                                        )
                                        .padding(
                                            start = 8.dp,
                                            end = 6.dp,
                                            top = 5.dp,
                                            bottom = 5.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (state.canSendChatImages) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(ChatIconCircle)
                                                .clickable(
                                                    enabled = !state.isSending && state.cooldownSecondsLeft == 0,
                                                    onClick = pickChatImage,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.AttachFile,
                                                contentDescription = "Attach",
                                                tint = ChatSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            stickerPickerOpen = true
                                            viewModel.loadStickers()
                                        },
                                        enabled = !state.isSending && state.cooldownSecondsLeft == 0,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.EmojiEmotions,
                                            contentDescription = "Stickers",
                                            tint = ChatSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    val draftEnabled = !state.isSending
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (state.draft.isEmpty()) {
                                            Text(
                                                if (state.replyingTo != null) "Reply…" else "Message community…",
                                                color = Color.White.copy(alpha = 0.30f),
                                                fontSize = 15.sp,
                                            )
                                        }
                                        BasicTextField(
                                            value = state.draft,
                                            onValueChange = viewModel::onDraftChange,
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = draftEnabled,
                                            textStyle = TextStyle(
                                                color = ChatLabel,
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                            ),
                                            cursorBrush = SolidColor(ChatBrand),
                                            maxLines = 4,
                                        )
                                    }
                                    val canSend = (state.draft.isNotBlank() || state.pendingImage != null) &&
                                        !state.isSending &&
                                        state.cooldownSecondsLeft == 0
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .graphicsLayer {
                                                scaleX = sendScale
                                                scaleY = sendScale
                                                rotationZ = sendRotation
                                            }
                                            .background(
                                                if (canSend) ChatBubbleMine
                                                else ChatIconCircle,
                                            )
                                            .clickable(enabled = canSend) { viewModel.sendMessage() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (state.isSending) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = Color.White,
                                                strokeWidth = 1.5.dp,
                                            )
                                        } else {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Send",
                                                tint = if (canSend) Color.White
                                                else Color.White.copy(alpha = 0.28f),
                                                modifier = Modifier.size(17.dp),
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
        previewChatImage?.let { image ->
            FullScreenChatImagePreview(
                image = image,
                onDismiss = { previewChatImage = null },
            )
        }
    }

    LaunchedEffect(didInitialScroll, state.hasMoreNewer, state.isLoadingNewer) {
        if (!didInitialScroll) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .filter { index ->
                !state.isLoadingNewer &&
                    state.hasMoreNewer &&
                    displayMessages.isNotEmpty() &&
                    index >= displayMessages.lastIndex - 1
            }
            .collect {
                viewModel.loadNewerMessages()
            }
    }
}

@Composable
private fun LiveChatTopBar(
    roomName: String,
    connectionState: LiveChatConnectionState,
    onlineCount: Int,
    announcementUnreadCount: Int,
    isStaff: Boolean = false,
    onBack: () -> Unit,
    onAnnouncementsClick: () -> Unit,
    onStaffAdminClick: () -> Unit = {},
    onExit: () -> Unit,
) {
    val statusColor = when (connectionState) {
        LiveChatConnectionState.Connected -> ChatOnline
        LiveChatConnectionState.Connecting -> ChatConnecting
        LiveChatConnectionState.Disconnected -> ChatOffline
        LiveChatConnectionState.Error -> ChatError
    }
    val statusLabel = when (connectionState) {
        LiveChatConnectionState.Connected ->
            if (onlineCount > 0) "$onlineCount online" else "Online"
        LiveChatConnectionState.Connecting -> "Connecting"
        LiveChatConnectionState.Disconnected -> "Offline"
        LiveChatConnectionState.Error -> "Reconnecting"
    }

    // ── Clean minimal top bar — inspired design: back + avatar + name/status + icons ──
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.75f),
                        Color.Black.copy(alpha = 0.45f),
                        Color.Transparent,
                    )
                )
            )
            .statusBarsPadding()
            .padding(
                start = if (isDesktopPlatform) 14.dp else 12.dp,
                end = if (isDesktopPlatform) 10.dp else 10.dp,
                top = 10.dp,
                bottom = 14.dp,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // Back arrow — compact icon, no circle frame
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onBack),
            )
            Spacer(Modifier.width(14.dp))
            // Avatar circle — small (34dp) to keep header lean
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF8B9CF8), Color(0xFF4F63D8))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "A",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            // Name + status inline — grows to fill available space
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    roomName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        statusLabel,
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                    )
                }
            }
            // Bell icon — plain, no circle frame
            Box {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = "Announcements",
                    tint = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onAnnouncementsClick),
                )
                if (announcementUnreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ChatError)
                            .border(1.dp, Color.Black.copy(alpha = 0.5f), CircleShape),
                    )
                }
            }
            if (isStaff) {
                Spacer(Modifier.width(16.dp))
                Icon(
                    Icons.Default.Security,
                    contentDescription = "Staff admin",
                    tint = ChatProGold,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onStaffAdminClick),
                )
            }
            if (isDesktopPlatform) {
                Spacer(Modifier.width(12.dp))
                com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                    onClose = onExit,
                )
            }
        }
    }
}

@Composable
private fun ChatCircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ChatIconCircle)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // contentDescription used by a11y tooling via Icon inside [content]
        content()
    }
}

@Composable
private fun LiveChatBackground(desktop: Boolean = false) {
    // Full-bleed wallpaper with a noticeably darker scrim for readability.
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(Res.drawable.chat_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 1.0f,
        )
        // Darker scrim — art visible but chat bubbles are clearly readable
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.30f),
                            0.30f to Color.Black.copy(alpha = 0.22f),
                            0.60f to Color.Black.copy(alpha = 0.42f),
                            1.0f to Color.Black.copy(alpha = 0.82f),
                        ),
                    ),
                ),
        )
    }
}

/**
 * Discord-style typing cue: small PFP(s) + bouncing "…" bubble.
 * Drawn as an overlay so the message list never jumps when people start/stop typing.
 */
@Composable
private fun TypingIndicatorOverlay(
    users: List<ChatTypingUser>,
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
) {
    if (users.isEmpty()) return
    val avatarByUserId = remember(messages) {
        val map = LinkedHashMap<String, String?>()
        // Newest first so we keep the latest avatar for each typer.
        for (i in messages.lastIndex downTo 0) {
            val m = messages[i]
            if (m.userId.isNotBlank() && m.userId !in map) {
                map[m.userId] = m.effectiveAvatarUrl
            }
        }
        map
    }
    val shown = users.take(3)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(width = 32.dp, height = 32.dp)) {
            shown.forEachIndexed { index, user ->
                val avatarUrl = avatarByUserId[user.userId]
                val offsetX = (index * 9).dp
                Box(
                    Modifier
                        .padding(start = offsetX)
                        .size(26.dp)
                        .align(Alignment.BottomStart)
                        .clip(CircleShape)
                        .background(ChatSurfaceElevated)
                        .border(1.5.dp, ChatSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = user.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = user.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(ChatBubbleOther.copy(alpha = 0.95f))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TypingDots()
            if (users.size > 1) {
                Spacer(Modifier.width(2.dp))
                Text(
                    text = if (users.size == 2) {
                        "${users[0].username}, ${users[1].username}"
                    } else {
                        "${users[0].username} +${users.size - 1}"
                    },
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp),
                )
            }
        }
    }
}

@Composable
private fun TypingDots() {
    // Static dots — infinite bounce animations jank the chat list on desktop under load.
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.7f)),
            )
        }
    }
}

/** Staff broadcast announcement banner (set via the admin panel). */
@Composable
private fun ChatAnnouncementBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        AppColors.accent.copy(alpha = 0.22f),
                        AppColors.accent.copy(alpha = 0.08f),
                    )
                )
            )
            .border(1.dp, AppColors.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            Icons.Default.Campaign,
            contentDescription = "Announcement",
            tint = AppColors.accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun PinnedMessageBanner(
    pinned: ChatPinnedMessage,
    isStaff: Boolean,
    onDismiss: () -> Unit,
    onDismissForMe: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Premium glass card — pin icon + left accent bar + truncated body
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF818CF8).copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f),
                    )
                )
            )
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF818CF8).copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.08f),
                    )
                ),
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left accent bar
        Box(
            Modifier
                .width(3.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                .background(Color(0xFF818CF8)),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF818CF8).copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.PushPin,
                contentDescription = null,
                tint = Color(0xFFA5B4FC),
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(
                text = "Pinned · ${pinned.username}",
                color = Color(0xFFA5B4FC),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = pinned.body.take(140),
                color = ChatLabel.copy(alpha = 0.88f),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isStaff) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Unpin",
                    tint = ChatSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else {
            TextButton(
                onClick = onDismissForMe,
                modifier = Modifier.height(28.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    "Hide",
                    color = Color(0xFFA5B4FC),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageRow(
    message: ChatMessage,
    isMine: Boolean,
    showHeader: Boolean,
    showAvatar: Boolean,
    showTimestamp: Boolean = true,
    isHighlighted: Boolean = false,
    knownStaff: Set<String> = emptySet(),
    onProfileClick: () -> Unit,
    onImageClick: (ChatImageAttachment) -> Unit,
    onActionClick: (String) -> Unit,
    onReply: (() -> Unit)? = null,
    onReplyQuoteClick: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onPin: (() -> Unit)? = null,
    onReact: ((String) -> Unit)? = null,
    readByUsername: String? = null,
) {
    val accent = remember(message.userId, isMine) { chatAccentColor(message.userId, isMine) }
    val timestamp = remember(message.createdAt) { formatChatTimestamp(message.createdAt) }
    val renderedBody = remember(message.body, knownStaff) { markdownText(message.body, knownStaff) }

    // Spacing: airy between authors, tight within a run (reference messaging)
    val topPadding = when {
        showHeader && isDesktopPlatform -> 14.dp
        showHeader -> 16.dp
        isDesktopPlatform -> 3.dp
        else -> 4.dp
    }
    // Keep chat avatars compact — frames still render but base size stays tight.
    val avatarSize = if (isDesktopPlatform) 28.dp else 28.dp
    // Match ProfileAvatar frame scale (~1.28 ring) so consecutive rows align.
    val avatarGutter = avatarSize * 1.28f + 6.dp

    val highlightBorder = if (isHighlighted) {
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ChatBubbleOther.copy(alpha = 0.12f))
            .border(1.dp, ChatBubbleOther.copy(alpha = 0.40f), RoundedCornerShape(18.dp))
    } else {
        Modifier
    }

    var showMessageMenu by remember { mutableStateOf(false) }
    val canOpenOptions =
        onReply != null || onDelete != null || onPin != null || onReact != null || message.body.isNotBlank()

    // Desktop has no touch long-press, so reveal a quick React/Reply/More bar on hover.
    val hoverInteraction = remember { MutableInteractionSource() }
    val isRowHovered by hoverInteraction.collectIsHoveredAsState()

    val rowInteraction = remember { MutableInteractionSource() }
    val rowModifier = Modifier.combinedClickable(
        interactionSource = rowInteraction,
        indication = null,
        onClick = {},
        onLongClick = { if (canOpenOptions) showMessageMenu = true },
    )

    if (showMessageMenu) {
        ModernMessageActionSheet(
            onDismiss = { showMessageMenu = false },
            onReact = onReact,
            onReply = onReply,
            onPin = onPin,
            onDelete = onDelete,
            onCopy = if (message.body.isNotBlank()) {
                { copyToClipboard(message.body) }
            } else null,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(hoverInteraction)
            .then(rowModifier)
            .then(highlightBorder)
            .padding(top = topPadding)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ChatRowSidePad),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            // Avatar sits on the bubble baseline (reference messaging apps)
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!isMine) {
                if (showAvatar) {
                    ChatDecoratedAvatar(
                        avatarUrl = message.effectiveAvatarUrl,
                        frameUrl = message.avatarFrameUrl,
                        // Outer frame is huge in lists — keep only the ring for compact rows.
                        outerFrameUrl = null,
                        modifier = Modifier
                            .padding(bottom = if (showTimestamp) 16.dp else 2.dp)
                            .clickable(onClick = onProfileClick),
                        avatarSize = avatarSize,
                        contentDescription = message.username,
                        userId = message.userId,
                        playVideo = false,
                        animateFrames = true,
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Spacer(Modifier.width(avatarGutter))
                }
            }

            // Grow into remaining row width (no artificial 300dp / 0.78f island).
            // weight(fill=false) sizes to content but can expand up to sibling leftover space.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = if (isDesktopPlatform) 900.dp else 520.dp)
                    .padding(end = if (isMine) 2.dp else 0.dp, start = if (isMine) 24.dp else 0.dp),
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            ) {
                val stickerOnly = message.body.isBlank() &&
                        message.metadata.sticker != null &&
                        message.metadata.anime == null &&
                        message.metadata.actions.isEmpty()
                if (showHeader && !isMine) {
                    Row(
                        modifier = Modifier
                            .padding(bottom = 4.dp, start = 2.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ChatUsernameLabel(
                            message = message,
                            isMine = isMine,
                            modifier = Modifier.weight(1f, fill = false),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        // Compact chips only — keep header light
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (message.effectiveIsBot) {
                                com.r3ap3redit.anisurgex.ui.BotBadge(compact = true)
                            }
                            if (message.isStaff && !message.effectiveIsBot) {
                                com.r3ap3redit.anisurgex.ui.StaffBadge(compact = true)
                            }
                            if (message.effectivePremium && !message.effectiveIsBot) {
                                com.r3ap3redit.anisurgex.ui.ProBadge(compact = true)
                            }
                            if (!message.effectiveIsBot && message.level >= 1) {
                                com.r3ap3redit.anisurgex.ui.LevelRankTag(
                                    level = message.level,
                                    rankTitle = message.rankTitle,
                                    rankTier = com.r3ap3redit.anisurgex.ui.RankTier.fromApi(
                                        message.rankTier,
                                        message.level,
                                    ),
                                    showTitle = false,
                                    compact = true,
                                )
                            }
                        }
                    }
                }
                if (stickerOnly) {
                    Column(
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        message.replyTo?.let { parent ->
                            ChatReplyQuote(
                                username = parent.username,
                                body = parent.body,
                                accent = accent,
                                onClick = {
                                    if (parent.id.isNotBlank()) {
                                        onReplyQuoteClick?.invoke(parent.id)
                                    }
                                },
                            )
                        }
                        StickerInline(
                            sticker = message.metadata.sticker,
                            playAnimation = false,
                        )
                        if (showTimestamp) {
                            Text(
                                text = timestamp,
                                color = Color.White.copy(alpha = 0.32f),
                                fontSize = 10.5.sp,
                            )
                        }
                        if (message.reactions.isNotEmpty()) {
                            ChatReactionRow(
                                reactions = message.reactions,
                                canReact = onReact != null,
                                onToggle = { onReact?.invoke(it) },
                                onAdd = if (onReact != null) {
                                    { showMessageMenu = true }
                                } else null,
                                messageId = message.id,
                            )
                        }
                    }
                } else {
                    // ─── Soft full-round bubbles (reference messaging) ───
                    val r = ChatBubbleRadius
                    val bubbleShape = if (isMine) {
                        RoundedCornerShape(
                            topStart = r,
                            topEnd = r,
                            bottomStart = r,
                            bottomEnd = 6.dp,
                        )
                    } else {
                        RoundedCornerShape(
                            topStart = r,
                            topEnd = r,
                            bottomStart = 6.dp,
                            bottomEnd = r,
                        )
                    }
                    // iOS-style frosted glass bubbles — background shows through
                    val bubbleCardModifier = if (isMine) {
                        Modifier
                            .clip(bubbleShape)
                            .background(Color(0x55FFFFFF))
                    } else {
                        Modifier
                            .clip(bubbleShape)
                            .background(Color(0x44000000))
                    }
                    val finalBubbleCardModifier = if (canOpenOptions) {
                        bubbleCardModifier
                            .pointerInput(message.id) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                            showMessageMenu = true
                                        }
                                    }
                                }
                            }
                            .combinedClickable(
                                onLongClick = { showMessageMenu = true },
                                onClick = {},
                            )
                    } else bubbleCardModifier

                    // The bubble
                    Box(
                        modifier = finalBubbleCardModifier
                            .widthIn(min = if (isDesktopPlatform) 48.dp else 52.dp)
                            .padding(
                                horizontal = 14.dp,
                                vertical = 10.dp,
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                bottom = if (isMine && readByUsername != null) 12.dp else 0.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            message.replyTo?.let { parent ->
                                ChatReplyQuote(
                                    username = parent.username,
                                    body = parent.body.ifBlank { "Original message" },
                                    accent = if (isMine) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                                    onClick = {
                                        if (parent.id.isNotBlank()) {
                                            onReplyQuoteClick?.invoke(parent.id)
                                        }
                                    },
                                )
                            }
                            if (message.body.isNotBlank()) {
                                Text(
                                    renderedBody,
                                    color = Color.White.copy(alpha = 0.97f),
                                    fontSize = if (isDesktopPlatform) 14.5.sp else 15.sp,
                                    lineHeight = if (isDesktopPlatform) 20.sp else 21.sp,
                                    style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                                )
                            }
                            message.metadata.image?.let { image ->
                                ChatImageAttachmentView(
                                    image = image,
                                    onClick = { onImageClick(image) },
                                )
                            }
                            message.metadata.anime?.let { anime ->
                                ChatAnimeCardView(
                                    anime = anime,
                                    onClick = { onActionClick("anisurgex://anime/${anime.animeId}") },
                                )
                            }
                            message.metadata.extension?.let { ext ->
                                ChatExtensionCardView(
                                    ext = ext,
                                    onInstallClick = {
                                        val deeplink = buildExtensionInstallDeeplink(ext)
                                        onActionClick(deeplink)
                                    },
                                )
                            }
                            if (message.metadata.actions.isNotEmpty()) {
                                ChatActionButtons(
                                    actions = message.metadata.actions,
                                    onActionClick = onActionClick,
                                )
                            }
                            message.metadata.sticker?.let { sticker ->
                                StickerInline(sticker = sticker, playAnimation = false)
                            }
                        }
                        // ✓✓ read receipt inside bubble bottom-right
                        if (isMine && readByUsername != null) {
                            Text(
                                text = "✓✓",
                                color = Color(0xFFA5D8FF),
                                fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.BottomEnd),
                            )
                        }
                    }
                    // Timestamp — centered frosted pill (iOS style)
                    if (showTimestamp) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x33000000))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = timestamp,
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    if (message.reactions.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        ChatReactionRow(
                            reactions = message.reactions,
                            canReact = onReact != null,
                            onToggle = { onReact?.invoke(it) },
                            onAdd = if (onReact != null) {
                                { showMessageMenu = true }
                            } else null,
                            messageId = message.id,
                        )
                    }
                }
            }

            // Sent: small trailing inset
            if (isMine) {
                Spacer(Modifier.width(4.dp))
            }
        }

        // Desktop hover: compact glass chips under bubble (no layout jump)
        if (isDesktopPlatform && isRowHovered && canOpenOptions) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isMine) 0.dp else avatarGutter,
                        end = if (isMine) 8.dp else 0.dp,
                        top = 4.dp,
                    ),
                contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                QuickActionBar(
                    // If reactions already exist, the '+' button in reaction row handles adding more.
                    // Don't show React icon in QuickActionBar to avoid double UI.
                    onReact = if (onReact != null && message.reactions.isEmpty()) ({ showMessageMenu = true }) else null,
                    onReply = onReply,
                    onOptions = { showMessageMenu = true },
                )
            }
        }
    }
}

@Composable
private fun ModernMessageActionSheet(
    onDismiss: () -> Unit,
    onReact: ((String) -> Unit)?,
    onReply: (() -> Unit)?,
    onPin: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onCopy: (() -> Unit)?,
) {
    val mobileSheet = !isDesktopPlatform
    val sheetMax = if (mobileSheet) 380.dp else 340.dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .then(if (mobileSheet) Modifier.navigationBarsPadding() else Modifier),
            contentAlignment = if (mobileSheet) Alignment.BottomCenter else Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 280.dp, max = sheetMax)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = if (mobileSheet) 14.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // ── Emoji reaction strip ──────────────────────────────────────
                onReact?.let { react ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xF0181824))
                            .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CHAT_REACTION_EMOJIS.forEach { emoji ->
                            val inter = remember { MutableInteractionSource() }
                            val hov by inter.collectIsHoveredAsState()
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hov) Color.White.copy(alpha = 0.10f)
                                        else Color.Transparent
                                    )
                                    .hoverable(inter)
                                    .clickable {
                                        react(emoji)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, fontSize = 26.sp)
                            }
                        }
                    }
                }

                // ── Actions card (iOS UIMenu style) ───────────────────────────
                val actions = buildList {
                    onReply?.let {
                        add(SheetAction(Icons.AutoMirrored.Filled.Reply, "Reply", Color(0xFF9AA0FF), false) {
                            onDismiss(); it()
                        })
                    }
                    onCopy?.let {
                        add(SheetAction(Icons.Default.ContentCopy, "Copy Text", Color.White.copy(alpha = 0.88f), false) {
                            onDismiss(); it()
                        })
                    }
                    onPin?.let {
                        add(SheetAction(Icons.Default.PushPin, "Pin for Everyone", Color(0xFFD0B0FF), false) {
                            onDismiss(); it()
                        })
                    }
                    onDelete?.let {
                        add(SheetAction(Icons.Default.Delete, "Delete", Color(0xFFFF6B6B), true) {
                            onDismiss(); it()
                        })
                    }
                }

                if (actions.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xF0181824))
                            .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        actions.forEachIndexed { index, action ->
                            ModernSheetAction(
                                icon = action.icon,
                                label = action.label,
                                tint = action.tint,
                                destructive = action.destructive,
                                showDivider = index < actions.lastIndex,
                                onClick = action.onClick,
                            )
                        }
                    }
                }

                // ── Cancel pill ───────────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xF0181824))
                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Cancel",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private data class SheetAction(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val tint: Color,
    val destructive: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun ModernSheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    destructive: Boolean = false,
    showDivider: Boolean = false,
    onClick: () -> Unit,
) {
    val inter = remember { MutableInteractionSource() }
    val hov by inter.collectIsHoveredAsState()
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(if (hov) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                .hoverable(inter)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    label,
                    color = if (destructive) Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.95f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.3).sp,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (destructive) Color(0xFFFF6B6B) else tint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.07f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

@Composable
private fun ChatReactionRow(
    reactions: List<com.r3ap3redit.anisurgex.data.models.ChatReaction>,
    canReact: Boolean,
    onToggle: (String) -> Unit,
    onAdd: (() -> Unit)?,
    messageId: String = "",
) {
    if (reactions.isEmpty()) return

    var showInlinePicker by remember { mutableStateOf(false) }
    // Long-press a pill → show the who-reacted sheet
    var whoReactedFor by remember { mutableStateOf<com.r3ap3redit.anisurgex.data.models.ChatReaction?>(null) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 0.dp, vertical = 2.dp),
    ) {
        reactions.forEach { reaction ->
            val selected = reaction.reactedByMe
            val pillBg = if (selected)
                Brush.linearGradient(listOf(AppColors.accent.copy(alpha = 0.32f), Color(0xFF1C1C22).copy(alpha = 0.90f)))
            else
                Brush.linearGradient(listOf(Color(0xFF242430).copy(alpha = 0.92f), Color(0xFF1A1A24).copy(alpha = 0.92f)))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(pillBg)
                    .border(
                        width = if (selected) 1.dp else 0.5.dp,
                        color = if (selected) AppColors.accent.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .combinedClickable(
                        enabled = true,
                        onClick = { if (canReact) onToggle(reaction.emoji) },
                        onLongClick = { whoReactedFor = reaction },
                    )
                    .padding(horizontal = 9.dp, vertical = 5.dp),
            ) {
                Text(reaction.emoji, fontSize = 15.sp, lineHeight = 18.sp)
                if (reaction.count > 0) {
                    Spacer(Modifier.width(5.dp))
                    Text(
                        reaction.count.toString(),
                        color = if (selected) AppColors.accent else Color.White.copy(alpha = 0.80f),
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = (-0.3).sp,
                    )
                }
            }
        }

        // + pill — inline picker (only shows remaining emojis not yet used)
        if (onAdd != null && reactions.size < CHAT_REACTION_EMOJIS.size) {
            Box {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF242430).copy(alpha = 0.92f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { showInlinePicker = !showInlinePicker },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (showInlinePicker) Icons.Default.Close else Icons.Default.AddReaction,
                        contentDescription = "Add reaction",
                        tint = if (showInlinePicker) AppColors.accent else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (showInlinePicker) {
                    val alreadyReacted = reactions.map { it.emoji }.toSet()
                    val remaining = CHAT_REACTION_EMOJIS.filter { it !in alreadyReacted }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .absoluteOffset(y = (-40).dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1A1A26))
                            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            .padding(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            remaining.forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .clickable {
                                            onToggle(emoji)
                                            showInlinePicker = false
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Who reacted — proper modal sheet
    whoReactedFor?.let { reaction ->
        WhoReactedSheet(
            reaction = reaction,
            allReactions = reactions,
            messageId = messageId,
            onDismiss = { whoReactedFor = null },
        )
    }
}

/** Full modal showing who reacted to a message emoji. */
@Composable
private fun WhoReactedSheet(
    reaction: com.r3ap3redit.anisurgex.data.models.ChatReaction,
    allReactions: List<com.r3ap3redit.anisurgex.data.models.ChatReaction>,
    messageId: String = "",
    onDismiss: () -> Unit,
) {
    // Fetch reactor usernames from BFF
    var reactorNames by remember(reaction.emoji, messageId) { mutableStateOf<List<String>>(emptyList()) }
    var loadingNames by remember(reaction.emoji, messageId) { mutableStateOf(false) }
    LaunchedEffect(reaction.emoji, messageId) {
        if (messageId.isNotBlank() && reaction.count > 0) {
            loadingNames = true
            com.r3ap3redit.anisurgex.AppComponent.chatService
                .getReactionUsers(messageId, reaction.emoji)
                .onSuccess { reactorNames = it }
            loadingNames = false
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .then(if (isDesktopPlatform) Modifier else Modifier.navigationBarsPadding())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.20f)),
                )

                // Sheet card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xF2181824))
                        .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp)),
                ) {
                    // Header: emoji tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        allReactions.forEach { r ->
                            val isSelected = r.emoji == reaction.emoji
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isSelected) AppColors.accent.copy(alpha = 0.18f)
                                        else Color.White.copy(alpha = 0.06f)
                                    )
                                    .border(
                                        if (isSelected) 1.dp else 0.5.dp,
                                        if (isSelected) AppColors.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f),
                                        RoundedCornerShape(20.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(r.emoji, fontSize = 18.sp)
                                Text(
                                    r.count.toString(),
                                    color = if (isSelected) AppColors.accent else Color.White.copy(alpha = 0.65f),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.07f),
                        thickness = 0.5.dp,
                    )

                    // Reactor list section
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        // "You" row if reactedByMe
                        if (reaction.reactedByMe) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(AppColors.accent.copy(alpha = 0.40f), Color(0xFF1C1C22))
                                            )
                                        )
                                        .border(1.dp, AppColors.accent.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Y", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "You",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "reacted with ${reaction.emoji}",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 12.sp,
                                    )
                                }
                                Text(reaction.emoji, fontSize = 18.sp)
                            }
                        }

                        // Others — show actual usernames if fetched
                        val othersCount = if (reaction.reactedByMe) reaction.count - 1 else reaction.count
                        if (loadingNames && reactorNames.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = AppColors.accent,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        } else if (reactorNames.isNotEmpty()) {
                            // Show individual reactor names
                            val namesToShow = if (reaction.reactedByMe) {
                                reactorNames.filter { it != "You" }
                            } else {
                                reactorNames
                            }
                            namesToShow.forEach { username ->
                                if (reaction.reactedByMe || username != "You") {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.05f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            username.take(1).uppercase(),
                                            color = Color.White.copy(alpha = 0.7f),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            username,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                    Text(reaction.emoji, fontSize = 18.sp)
                                }
                            }
                        } else if (othersCount > 0) {
                            if (reaction.reactedByMe) {
                                HorizontalDivider(
                                    color = Color.White.copy(alpha = 0.05f),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "+$othersCount",
                                        color = Color.White.copy(alpha = 0.70f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "$othersCount other${if (othersCount == 1) "" else "s"}",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "also reacted",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 12.sp,
                                    )
                                }
                                Text(reaction.emoji, fontSize = 18.sp)
                            }
                        }

                        if (reaction.count == 0) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "No reactions yet",
                                    color = Color.White.copy(alpha = 0.35f),
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }

                // Cancel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xF2181824))
                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Done",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplyComposerBanner(
    parent: ChatMessage,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        AppColors.accent.copy(alpha = 0.16f),
                        Color(0xFF1C1C22).copy(alpha = 0.95f),
                    ),
                ),
            )
            .border(0.5.dp, AppColors.accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(start = 0.dp, end = 4.dp, top = 0.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(48.dp)
                .background(AppColors.accent),
        )
        Icon(
            Icons.AutoMirrored.Filled.Reply,
            contentDescription = null,
            tint = AppColors.accent.copy(alpha = 0.9f),
            modifier = Modifier
                .padding(start = 10.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(
                "Replying to ${parent.username.ifBlank { "message" }}",
                color = AppColors.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                parent.body.ifBlank {
                    when {
                        parent.metadata.sticker != null -> "Sticker"
                        parent.metadata.image != null -> "Photo"
                        parent.metadata.anime != null -> parent.metadata.anime?.title ?: "Anime"
                        else -> "Message"
                    }
                },
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Cancel reply",
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun NewMessagesDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color(0xFF5B5CF0).copy(alpha = 0.45f)),
        )
        Text(
            "New messages",
            color = Color(0xFFA5B4FC),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
        )
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color(0xFF5B5CF0).copy(alpha = 0.45f)),
        )
    }
}

/** Compact control to jump back to the newest messages or unread count. */
@Composable
private fun ScrollToLatestButton(
    unreadCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerShape = if (unreadCount > 0) RoundedCornerShape(20.dp) else CircleShape
    Box(
        modifier = modifier
            .clip(containerShape)
            .background(
                if (unreadCount > 0) AppColors.accent.copy(alpha = 0.94f)
                else Color(0xE61E1E28)
            )
            .border(
                1.dp,
                if (unreadCount > 0) AppColors.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                containerShape
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (unreadCount > 0) 14.dp else 0.dp,
                vertical = if (unreadCount > 0) 8.dp else 0.dp,
            )
            .then(if (unreadCount == 0) Modifier.size(40.dp) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Scroll to latest",
                tint = if (unreadCount > 0) AppColors.onAccent else Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(20.dp),
            )
            if (unreadCount > 0) {
                Text(
                    text = if (unreadCount > 99) "99+ new messages" else "$unreadCount new message${if (unreadCount == 1) "" else "s"}",
                    color = AppColors.onAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Desktop floating liquid-glass quick actions under a bubble. */
@Composable
private fun QuickActionBar(
    onReact: (() -> Unit)?,
    onReply: (() -> Unit)?,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .clip(pillShape)
            .background(Color(0xE8161620))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onReact != null) {
            QuickAction(
                icon = Icons.Outlined.AddReaction,
                label = "React",
                onClick = onReact,
            )
        }
        if (onReply != null) {
            QuickAction(
                icon = Icons.AutoMirrored.Filled.Reply,
                label = "Reply",
                onClick = onReply,
            )
        }
        QuickAction(
            icon = Icons.Default.MoreHoriz,
            label = "More",
            onClick = onOptions,
        )
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (hovered) Color.White.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .size(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (hovered) Color.White else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Floating pill to jump directly to unread mentions or @staff tags. */
@Composable
private fun MentionJumpPill(
    count: Int,
    isStaff: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = if (isStaff) Color(0xFFFFD60A) else Color(0xFF818CF8)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xEE1A1A24))
            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "@",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = if (isStaff) "@staff ($count)" else "Mentions ($count)",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ChatReplyQuote(
    username: String,
    body: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(start = 0.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Thin frosted accent bar
        Box(
            Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent.copy(alpha = 0.7f)),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                username.ifBlank { "User" },
                color = accent.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                body.ifBlank { "Original message" },
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp,
            )
        }
    }
}

@Composable
private fun PendingChatImageChip(
    pick: ChatImagePick,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ChatSurfaceElevated)
            .border(1.dp, ChatHairline, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Default.Image,
            contentDescription = null,
            tint = AppColors.accent.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                pick.fileName.ifBlank { "Image attached" },
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Text(
                formatChatImageBytes(pick.sizeBytes),
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp,
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove image",
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun ChatImageAttachmentView(
    image: ChatImageAttachment,
    onClick: () -> Unit,
) {
    if (image.url.isBlank()) return
    AsyncImage(
        model = image.url,
        contentDescription = image.fileName ?: "Chat image",
        modifier = Modifier
            .widthIn(max = 220.dp)
            .heightIn(min = 96.dp, max = 180.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun FullScreenChatImagePreview(
    image: ChatImageAttachment,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }

    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offsetX += pan.x
                        offsetY += pan.y
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = image.url,
                contentDescription = image.fileName ?: "Chat image",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (scale.compareTo(1.01f) <= 0) {
                            onDismiss()
                        } else {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                },
        )

        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape),
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(enabled = !isSaving) {
                    scope.launch {
                        isSaving = true
                        saveMessage = null
                        try {
                            val response = com.r3ap3redit.anisurgex.AppComponent.httpClient.get(image.url)
                            val bytes = response.body<ByteArray>()
                            val safeName = image.fileName
                                ?.substringBeforeLast('.')
                                ?.take(50)
                                ?.replace(Regex("[^a-zA-Z0-9 ]"), "")
                                ?.trim()
                                ?.ifBlank { null }
                                ?: "chat-image"
                            val extension = image.fileName
                                ?.substringAfterLast('.', "")
                                ?.takeIf { it.length in 2..5 }
                                ?: "jpg"
                            val fileName =
                                "$safeName-${kotlinx.datetime.Clock.System.now().toEpochMilliseconds()}.$extension"
                            val dir = com.r3ap3redit.anisurgex.utils.getDownloadsDirectory()
                            val imagesDir = "$dir/Images"
                            com.r3ap3redit.anisurgex.platform.KmpFileSystem.createDirectories(imagesDir)
                            com.r3ap3redit.anisurgex.platform.KmpFileSystem.write(
                                "$imagesDir/$fileName",
                                bytes,
                            )
                            saveMessage = "Saved to $imagesDir"
                        } catch (e: Exception) {
                            e.printStackTrace()
                            saveMessage = "Failed to save image"
                        } finally {
                            isSaving = false
                        }
                    }
                }
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    Icons.Default.Download,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = saveMessage ?: "Save Image",
                color = Color.White,
                fontSize = 14.sp,
            )
        }
    }
}

private fun formatChatImageBytes(bytes: Long): String =
    if (bytes >= 1024 * 1024) {
        "${(bytes / (1024f * 1024f)).let { kotlin.math.round(it * 10) / 10 }} MB"
    } else {
        "${(bytes / 1024f).let { kotlin.math.round(it).toInt().coerceAtLeast(1) }} KB"
    }





/**
 * Formats a chat message timestamp (ISO-8601) into the device's local time.
 * Shows "HH:mm" for today, "dd MMM, HH:mm" for older messages.
 */
private fun formatChatTimestamp(isoTimestamp: String): String {
    if (isoTimestamp.isBlank()) return ""
    return try {
        val localZone = TimeZone.currentSystemDefault()
        val instant = Instant.parse(isoTimestamp)
        val localDt = instant.toLocalDateTime(localZone)
        val now = kotlinx.datetime.Clock.System.now().toLocalDateTime(localZone)

        val hour = localDt.hour.toString().padStart(2, '0')
        val minute = localDt.minute.toString().padStart(2, '0')
        val time = "$hour:$minute"

        if (localDt.date == now.date) {
            time
        } else {
            val day = localDt.dayOfMonth
            val month = localDt.month.name.take(3).lowercase()
                .replaceFirstChar { it.uppercase() }
            "$day $month, $time"
        }
    } catch (_: Exception) {
        ""
    }
}

@Composable
private fun StaffMentionSuggestion(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF3B2E10))
            .border(1.dp, Color(0xFFFFD60A).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "@staff",
            color = Color(0xFFFFD60A),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Notify All Staff",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp,
        )
    }
}

private fun shouldShowStaffSuggestion(draft: String): Boolean {
    // Only while the user is actively typing an @mention — not persistently.
    val lastAt = draft.lastIndexOf('@')
    if (lastAt < 0) return false
    val token = draft.substring(lastAt)
    if (token.any { it.isWhitespace() }) return false
    return "@staff".startsWith(token.lowercase())
}

@Composable
private fun SurgeMentionSuggestion(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ChatSurfaceElevated)
            .border(1.dp, AppColors.accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "@surge",
            color = AppColors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Anisurge AI",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 12.sp,
        )
    }
}

private fun shouldShowSurgeSuggestion(draft: String): Boolean {
    val lastAt = draft.lastIndexOf('@')
    if (lastAt < 0) return false
    val token = draft.substring(lastAt)
    if (token.any { it.isWhitespace() }) return false
    return "@surge".startsWith(token.lowercase()) && token.lowercase() != "@surge"
}

data class SlashCommand(val trigger: String, val label: String, val description: String)

private val SLASH_COMMANDS = listOf(
    SlashCommand("/anime", "/anime", "Search and share an anime card"),
    SlashCommand("/donate", "/donate", "Support the project"),
)

private fun shouldShowCommandSuggestion(draft: String): Boolean {
    val trimmed = draft.trim()
    if (trimmed.equals("/", ignoreCase = true)) return true
    if (!trimmed.startsWith("/")) return false
    if (trimmed.contains(" ")) return false
    return false
}

@Composable
private fun CommandSuggestionRow(onCommand: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ChatSurfaceElevated)
            .border(1.dp, ChatHairline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (cmd in SLASH_COMMANDS) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .clickable { onCommand(cmd.trigger.removePrefix("/")) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    cmd.label,
                    color = AppColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    cmd.description,
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ChatActionButtons(
    actions: List<ChatAction>,
    onActionClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        actions.filter { it.label.isNotBlank() && it.deeplink.isNotBlank() }.forEach { action ->
            OutlinedButton(
                onClick = { onActionClick(action.deeplink) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(action.label, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

private fun markdownText(raw: String, knownStaff: Set<String> = emptySet()): AnnotatedString {
    val normalized = raw
        .replace("\r\n", "\n")
        .lines()
        .joinToString("\n") { line ->
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("- ") -> "• ${trimmed.drop(2)}"
                trimmed.startsWith("* ") -> "• ${trimmed.drop(2)}"
                else -> line
            }
        }

    return buildAnnotatedString {
        appendMarkdownInline(normalized, knownStaff)
    }
}

private fun AnnotatedString.Builder.appendMarkdownInline(text: String, knownStaff: Set<String> = emptySet()) {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", startIndex = i + 2)
                if (end > i + 2) {
                    val start = length
                    append(text.substring(i + 2, end))
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }

            text[i] == '`' -> {
                val end = text.indexOf('`', startIndex = i + 1)
                if (end > i + 1) {
                    val start = length
                    append(text.substring(i + 1, end))
                    addStyle(SpanStyle(color = Color(0xFFFFD166)), start, length)
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }

            text[i] == '*' -> {
                val end = text.indexOf('*', startIndex = i + 1)
                if (end > i + 1 && (i + 1 >= text.length || text[i + 1] != '*')) {
                    val start = length
                    append(text.substring(i + 1, end))
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }

            text[i] == '@' -> {
                var end = i + 1
                while (end < text.length && (text[end].isLetterOrDigit() || text[end] == '_' || text[end] == '-')) {
                    end++
                }
                if (end > i + 1) {
                    val handle = text.substring(i, end)
                    val username = handle.drop(1).lowercase()
                    val isStaffTag = handle.equals("@staff", ignoreCase = true) ||
                        handle.equals("@surge", ignoreCase = true) ||
                        username in knownStaff
                    val start = length
                    append(handle)
                    if (isStaffTag) {
                        addStyle(
                            SpanStyle(
                                color = Color(0xFFFFD60A),
                                fontWeight = FontWeight.Bold,
                                background = Color(0x3DFFD60A),
                            ),
                            start,
                            length,
                        )
                    } else {
                        addStyle(
                            SpanStyle(
                                color = Color(0xFF93C5FD),
                                fontWeight = FontWeight.SemiBold,
                                background = Color(0x333B82F6),
                            ),
                            start,
                            length,
                        )
                    }
                    i = end
                } else {
                    append(text[i])
                    i++
                }
            }

            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
private fun ChatAnimeCardView(
    anime: ChatAnimeCard,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AsyncImage(
            model = anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier
                .width(58.dp)
                .height(82.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                anime.title.ifBlank { "Anime" },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
            )
            chatAnimeMetaLine(anime)?.let {
                Text(
                    it,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            val description = plainChatDescription(anime.description)
            if (description.isNotBlank()) {
                Text(
                    description,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 3,
                )
            }
        }
    }
}

private fun buildExtensionInstallDeeplink(ext: ChatExtensionShare): String {
    val type = if (ext.type == "repo") "repo" else "source"
    val params = buildList {
        add("type=$type")
        if (ext.url.isNotBlank()) add("url=${Uri.encodeForQuery(ext.url)}")
        if (ext.name.isNotBlank()) add("name=${Uri.encodeForQuery(ext.name)}")
        ext.engine?.let { add("engine=${Uri.encodeForQuery(it)}") }
        ext.iconUrl?.takeIf { it.isNotBlank() }?.let { add("iconUrl=${Uri.encodeForQuery(it)}") }
        ext.version?.takeIf { it.isNotBlank() }?.let { add("version=${Uri.encodeForQuery(it)}") }
        ext.repoUrl?.takeIf { it.isNotBlank() }?.let { add("repoUrl=${Uri.encodeForQuery(it)}") }
    }.joinToString("&")
    return "anisurgex://extensions/install?$params"
}

@Composable
private fun ChatExtensionCardView(
    ext: ChatExtensionShare,
    onInstallClick: () -> Unit,
) {
    val isRepo = ext.type.equals("repo", ignoreCase = true)
    val accent = when (ext.engine?.uppercase()) {
        "ANIYOMI" -> Color(0xFF3F51B5)
        "CLOUDSTREAM" -> Color(0xFF42A5F5)
        "MANGAYOMI" -> Color(0xFFE53935)
        "SORA" -> Color(0xFF8D6E63)
        else -> AppColors.accent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Icon area
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!ext.iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ext.iconUrl,
                    contentDescription = ext.name,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    Icons.Default.Extension,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(Modifier.weight(1f)) {
            Text(
                ext.name.ifBlank { if (isRepo) "Extension Repository" else "Extension" },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                (if (isRepo) "Repository" else "Extension") + (ext.engine?.let { " · $it" } ?: ""),
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 1,
            )
            if (ext.version?.isNotBlank() == true) {
                Text(
                    "v${ext.version}",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                )
            }
        }

        Button(
            onClick = onInstallClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(32.dp),
        ) {
            Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isRepo) "Add Repo" else "Install", fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AnimePickerDialog(
    query: String,
    results: List<AnimeItem>,
    isLoading: Boolean,
    error: String?,
    onQueryChange: (String) -> Unit,
    onSelect: (AnimeItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    AlertDialog(
        onDismissRequest = { focusManager.safeClearFocus(force = true); onDismiss() },
        containerColor = AppColors.surface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text("Share anime") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search anime", color = Color.White.copy(alpha = 0.45f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = AppColors.accent,
                        focusedBorderColor = AppColors.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    ),
                )

                if (error != null) {
                    Text(error, color = AppColors.error, fontSize = 12.sp)
                }

                Box(Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 390.dp)) {
                    when {
                        isLoading -> CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = Color.White,
                        )

                        results.isEmpty() -> Text(
                            "No results yet",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.Center),
                        )

                        else -> LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(results) { anime ->
                                AnimePickerResultRow(
                                    anime = anime,
                                    onClick = { onSelect(anime) },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun AnimePickerResultRow(
    anime: AnimeItem,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = anime.imageUrl,
            contentDescription = anime.displayTitle,
            modifier = Modifier
                .width(48.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                anime.displayTitle.ifBlank { anime.animeId },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
            )
            val meta = listOfNotNull(
                anime.format.takeIf { it.isNotBlank() },
                anime.seasonYear?.toString(),
                anime.epCount?.let { "$it eps" },
            ).joinToString(" / ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            val description = plainChatDescription(anime.description)
            if (description.isNotBlank()) {
                Text(
                    description,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun chatAnimeMetaLine(anime: ChatAnimeCard): String? {
    val pieces = listOfNotNull(
        anime.format?.takeIf { it.isNotBlank() },
        anime.year?.toString(),
        anime.episodes?.let { "$it eps" },
        anime.score?.let { "$it%" },
    )
    return pieces.joinToString(" / ").takeIf { it.isNotBlank() }
}

private fun plainChatDescription(raw: String): String {
    return raw
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .trim()
        .take(180)
}

/** Staff Chat Admin Panel — complete iOS-native redesign. */
@Composable
private fun StaffChatAdminSheet(
    notice: String? = null,
    currentSlowmode: Int = 0,
    currentAnnouncement: String? = null,
    entries: List<com.r3ap3redit.anisurgex.data.models.ChatModerationEntry> = emptyList(),
    listLoading: Boolean = false,
    onLoadModeration: () -> Unit = {},
    onUnban: (String, String) -> Unit = { _, _ -> },
    onUntimeout: (String, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onSetSlowmode: (Int) -> Unit,
    onPurgeMessages: (Int) -> Unit,
    onSetPinnedAnnouncement: (String) -> Unit,
    onTimeoutUser: (String, Int, String) -> Unit,
    onBanUser: (String, String) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    var slowmodeSeconds by remember { mutableStateOf(currentSlowmode) }
    var purgeCountText by remember { mutableStateOf("10") }
    var announcementText by remember { mutableStateOf(currentAnnouncement ?: "") }
    var targetUsername by remember { mutableStateOf("") }
    var timeoutDurationText by remember { mutableStateOf("15") }
    var modReason by remember { mutableStateOf("") }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2) onLoadModeration()
    }

    val sheetBg = Color(0xFF101014)
    val cardBg = Color(0xFF1C1C1E)
    val gold = Color(0xFFFFD60A)
    val accent = ChatBrand
    val danger = Color(0xFFFF453A)
    val warn = Color(0xFFFF9F0A)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = if (isDesktopPlatform) Alignment.Center else Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 320.dp, max = 460.dp)
                    .fillMaxWidth()
                    .then(
                        if (isDesktopPlatform) Modifier else Modifier.navigationBarsPadding()
                    )
                    .padding(horizontal = if (isDesktopPlatform) 24.dp else 0.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                // Sheet surface
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(
                            if (isDesktopPlatform) RoundedCornerShape(24.dp)
                            else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                        .background(sheetBg)
                        .border(
                            0.5.dp,
                            Color.White.copy(alpha = 0.10f),
                            if (isDesktopPlatform) RoundedCornerShape(24.dp)
                            else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        ),
                ) {
                    // Drag handle (mobile)
                    if (!isDesktopPlatform) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 10.dp)
                                .width(36.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = if (isDesktopPlatform) 20.dp else 14.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // ── Header ────────────────────────────────────────────
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(gold.copy(alpha = 0.22f), Color(0xFF1C1C1E))
                                        )
                                    )
                                    .border(0.5.dp, gold.copy(alpha = 0.30f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = gold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Staff Admin",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                )
                                Text(
                                    "Chat moderation",
                                    color = Color.White.copy(alpha = 0.38f),
                                    fontSize = 12.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }

                        // ── Notice banner ────────────────────────────────────
                        if (!notice.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.12f))
                                    .border(0.5.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    notice,
                                    color = Color.White.copy(alpha = 0.90f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }

                        // ── iOS Segmented control ────────────────────────────
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2C2C2E))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf("Room" to 0, "Users" to 1, "Restrictions" to 2).forEach { (label, idx) ->
                                val sel = selectedTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (sel) Color(0xFF3A3A3C)
                                            else Color.Transparent
                                        )
                                        .clickable { selectedTab = idx }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label,
                                        color = if (sel) Color.White else Color.White.copy(alpha = 0.45f),
                                        fontSize = 13.sp,
                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                        letterSpacing = (-0.2).sp,
                                    )
                                }
                            }
                        }

                        // ── Tab content ──────────────────────────────────────
                        when (selectedTab) {
                                // Room tab — Slowmode
                            0 -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        "SLOWMODE",
                                        color = Color.White.copy(alpha = 0.35f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 4.dp),
                                    )
                                    // Horizontal chip row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(0 to "Off", 3 to "3s", 5 to "5s", 10 to "10s", 30 to "30s").forEach { (sec, label) ->
                                            val sel = slowmodeSeconds == sec
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (sel) accent.copy(alpha = 0.20f)
                                                        else cardBg
                                                    )
                                                    .border(
                                                        if (sel) 1.dp else 0.5.dp,
                                                        if (sel) accent.copy(alpha = 0.55f)
                                                        else Color.White.copy(alpha = 0.08f),
                                                        RoundedCornerShape(10.dp),
                                                    )
                                                    .clickable {
                                                        slowmodeSeconds = sec
                                                        onSetSlowmode(sec)
                                                    }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    label,
                                                    color = if (sel) accent else Color.White.copy(alpha = 0.70f),
                                                    fontSize = 13.sp,
                                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Purge
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        "PURGE MESSAGES",
                                        color = Color.White.copy(alpha = 0.35f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 4.dp),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cardBg)
                                            .border(0.5.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "Message count",
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = purgeCountText,
                                                onValueChange = { purgeCountText = it.filter { c -> c.isDigit() }.take(3) },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = Color.White.copy(alpha = 0.50f),
                                                    fontSize = 17.sp,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                    letterSpacing = (-0.3).sp,
                                                ),
                                                cursorBrush = SolidColor(accent),
                                                modifier = Modifier.width(64.dp),
                                                decorationBox = { inner ->
                                                    if (purgeCountText.isEmpty()) {
                                                        Text(
                                                            "10",
                                                            color = Color.White.copy(alpha = 0.25f),
                                                            fontSize = 17.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(danger.copy(alpha = 0.15f))
                                            .border(0.5.dp, danger.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                            .clickable { onPurgeMessages(purgeCountText.toIntOrNull() ?: 10) }
                                            .padding(vertical = 15.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "Purge Messages",
                                            color = danger,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.2).sp,
                                        )
                                    }
                                }

                                // Pinned announcement
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        "PINNED ANNOUNCEMENT",
                                        color = Color.White.copy(alpha = 0.35f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                    BasicTextField(
                                        value = announcementText,
                                        onValueChange = { announcementText = it },
                                        textStyle = TextStyle(
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            letterSpacing = (-0.2).sp,
                                        ),
                                        cursorBrush = SolidColor(accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(cardBg)
                                            .border(0.5.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 18.dp, vertical = 14.dp)
                                            .heightIn(min = 72.dp),
                                        decorationBox = { inner ->
                                            if (announcementText.isEmpty()) {
                                                Text(
                                                    "Announcement text…",
                                                    color = Color.White.copy(alpha = 0.28f),
                                                    fontSize = 15.sp,
                                                )
                                            }
                                            inner()
                                        },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accent.copy(alpha = 0.18f))
                                            .border(0.5.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                            .clickable { onSetPinnedAnnouncement(announcementText) }
                                            .padding(vertical = 15.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            if (announcementText.isBlank()) "Clear Announcement" else "Post Announcement",
                                            color = accent,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.2).sp,
                                        )
                                    }
                                }
                            }

                            1 -> {
                                // Users tab
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        "MODERATION",
                                        color = Color.White.copy(alpha = 0.35f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(cardBg)
                                            .border(0.5.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp)),
                                    ) {
                                        // Username row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .padding(horizontal = 18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "Username",
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = targetUsername,
                                                onValueChange = { targetUsername = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = Color.White.copy(alpha = 0.50f),
                                                    fontSize = 17.sp,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                    letterSpacing = (-0.3).sp,
                                                ),
                                                cursorBrush = SolidColor(accent),
                                                modifier = Modifier.weight(1f).padding(start = 16.dp),
                                                decorationBox = { inner ->
                                                    if (targetUsername.isEmpty()) {
                                                        Text(
                                                            "@username",
                                                            color = Color.White.copy(alpha = 0.25f),
                                                            fontSize = 17.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                        HorizontalDivider(
                                            color = Color.White.copy(alpha = 0.05f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 18.dp),
                                        )
                                        // Reason row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .padding(horizontal = 18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "Reason",
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = modReason,
                                                onValueChange = { modReason = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = Color.White.copy(alpha = 0.50f),
                                                    fontSize = 17.sp,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                    letterSpacing = (-0.3).sp,
                                                ),
                                                cursorBrush = SolidColor(accent),
                                                modifier = Modifier.weight(1f).padding(start = 16.dp),
                                                decorationBox = { inner ->
                                                    if (modReason.isEmpty()) {
                                                        Text(
                                                            "Optional",
                                                            color = Color.White.copy(alpha = 0.25f),
                                                            fontSize = 17.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                        HorizontalDivider(
                                            color = Color.White.copy(alpha = 0.05f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 18.dp),
                                        )
                                        // Timeout duration row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .padding(horizontal = 18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "Timeout (min)",
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = timeoutDurationText,
                                                onValueChange = { timeoutDurationText = it.filter { c -> c.isDigit() }.take(4) },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = Color.White.copy(alpha = 0.50f),
                                                    fontSize = 17.sp,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                    letterSpacing = (-0.3).sp,
                                                ),
                                                cursorBrush = SolidColor(accent),
                                                modifier = Modifier.width(80.dp),
                                                decorationBox = { inner ->
                                                    if (timeoutDurationText.isEmpty()) {
                                                        Text(
                                                            "15",
                                                            color = Color.White.copy(alpha = 0.25f),
                                                            fontSize = 17.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                    }

                                    // Timeout button (amber)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(warn.copy(alpha = 0.14f))
                                            .border(0.5.dp, warn.copy(alpha = 0.26f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                val mins = timeoutDurationText.toIntOrNull() ?: 15
                                                onTimeoutUser(targetUsername.removePrefix("@"), mins, modReason)
                                            }
                                            .padding(vertical = 15.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "Timeout User",
                                            color = warn,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.2).sp,
                                        )
                                    }

                                    // Ban button (red destructive)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(danger.copy(alpha = 0.15f))
                                            .border(0.5.dp, danger.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                            .clickable { onBanUser(targetUsername.removePrefix("@"), modReason) }
                                            .padding(vertical = 15.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "Ban User",
                                            color = danger,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.2).sp,
                                        )
                                    }
                                }
                            }

                            else -> {
                                // Restrictions tab
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "ACTIVE RESTRICTIONS",
                                            color = Color.White.copy(alpha = 0.35f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (listLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                color = accent,
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.06f))
                                                    .clickable(onClick = onLoadModeration),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Default.Refresh,
                                                    contentDescription = "Refresh",
                                                    tint = Color.White.copy(alpha = 0.50f),
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (entries.isEmpty() && !listLoading) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cardBg)
                                                .border(0.5.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                                                .padding(vertical = 28.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "No active restrictions",
                                                color = Color.White.copy(alpha = 0.30f),
                                                fontSize = 15.sp,
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cardBg)
                                                .border(0.5.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp)),
                                        ) {
                                            entries.forEachIndexed { i, entry ->
                                                ModerationListRow(
                                                    entry = entry,
                                                    fieldBg = cardBg,
                                                    accent = accent,
                                                    onReverse = {
                                                        if (entry.type == "ban") onUnban(entry.userId, entry.username)
                                                        else onUntimeout(entry.userId, entry.username)
                                                    },
                                                )
                                                if (i < entries.lastIndex) {
                                                    HorizontalDivider(
                                                        color = Color.White.copy(alpha = 0.05f),
                                                        thickness = 0.5.dp,
                                                        modifier = Modifier.padding(start = 18.dp),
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
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.5.sp,
                )
            }
        }
        content()
    }
}

@Composable
private fun AdminTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    fieldBg: Color = Color(0xFF1A2438),
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
        cursorBrush = SolidColor(ChatBrand),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(fieldBg)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(placeholder, color = Color.White.copy(alpha = 0.35f), fontSize = 14.sp)
            }
            inner()
        },
    )
}

@Composable
private fun AdminActionButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ModerationListRow(
    entry: com.r3ap3redit.anisurgex.data.models.ChatModerationEntry,
    fieldBg: Color,
    accent: Color,
    onReverse: () -> Unit,
) {
    val isBan = entry.type == "ban"
    val tagColor = if (isBan) Color(0xFFFF453A) else Color(0xFFFF9F0A)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Type dot
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(tagColor),
        )
        Column(Modifier.weight(1f)) {
            Text(
                entry.username.ifBlank { "User" },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = buildString {
                append(if (isBan) "Banned" else "Timed out")
                if (!isBan && entry.until != null) {
                    val mins = ((entry.until - kotlinx.datetime.Clock.System.now().toEpochMilliseconds()) / 60000).toInt()
                    append(" · ${if (mins > 0) "${mins}m left" else "expiring"}")
                }
                if (entry.reason.isNotBlank()) append(" · ${entry.reason}")
            }
            Text(
                sub,
                color = tagColor.copy(alpha = 0.70f),
                fontSize = 12.sp,
                letterSpacing = (-0.1).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            if (isBan) "Unban" else "Untimeout",
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable(onClick = onReverse),
        )
    }
}
