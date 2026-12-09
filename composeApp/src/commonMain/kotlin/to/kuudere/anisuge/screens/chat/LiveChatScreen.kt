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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import kotlin.time.Instant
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
import com.r3ap3redit.anisurgex.data.models.DEFAULT_CHAT_REACTIONS
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.ChatTypingUser
import com.r3ap3redit.anisurgex.data.models.ChatPinnedMessage
import com.r3ap3redit.anisurgex.data.models.ChatReportEntry
import com.r3ap3redit.anisurgex.extensions.ExtensionEngine
import com.r3ap3redit.anisurgex.platform.ChatImagePick
import com.r3ap3redit.anisurgex.utils.Uri
import com.r3ap3redit.anisurgex.ui.ChatUsernameLabel
import com.r3ap3redit.anisurgex.ui.ChatDecoratedAvatar
import com.r3ap3redit.anisurgex.ui.StickerInline
import com.r3ap3redit.anisurgex.ui.ProfileVideoAvatar
import com.r3ap3redit.anisurgex.ui.ProfileVideoPoster
import com.r3ap3redit.anisurgex.ui.ChatMediaPickerDialog
import com.r3ap3redit.anisurgex.ui.ChatMediaPickerTab
import com.r3ap3redit.anisurgex.ui.chatAccentColor
import com.r3ap3redit.anisurgex.platform.copyToClipboard
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import com.r3ap3redit.anisurgex.platform.rememberChatImagePicker
import com.r3ap3redit.anisurgex.screens.watch.LocalMizukiHazeState
import com.r3ap3redit.anisurgex.screens.watch.mizukiGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private fun deepLinkChatLog(message: String) {
    println("[AnisurgeDeepLink] chat $message")
}

// ── Apple iMessage Design Palette ────────────────────────────────────────────────
private val ChatBg get() = AppColors.background
private val ChatBgMid get() = AppColors.background
private val ChatBgDeep get() = AppColors.background
private val ChatSurface get() = AppColors.surfaceVariant
private val ChatSurfaceElevated get() = AppColors.surfaceVariant
private val ChatComposerBar get() = AppColors.surfaceVariant.copy(alpha = 0.95f)
/** Own messages — Apple System Blue (#007AFF) */
private val ChatBubbleMine = Color(0xFF007AFF)
private val ChatBubbleMineDeep = Color(0xFF0071E3)
private val ChatBubbleMineGlass = SolidColor(Color(0xFF007AFF))
/** Others — Apple dark gray container (#2C2C2E) */
private val ChatBubbleOther get() = AppColors.surfaceVariant
private val ChatBubbleOtherSoft get() = AppColors.surfaceVariant
private val ChatBubbleOtherGlass get() = SolidColor(AppColors.surfaceVariant)
private val ChatBrand = Color(0xFF0A84FF)
private val ChatBrandDeep = Color(0xFF0071E3)
private val ChatHairline get() = AppColors.text.copy(alpha = 0.15f)
private val ChatOnline = Color(0xFF30D158)
private val ChatConnecting = Color(0xFFFFD60A)
private val ChatOffline = Color(0xFF8E8E93)
private val ChatError = Color(0xFFFF453A)
private val ChatProGold = Color(0xFFFFD60A)
private val ChatStaffBlue = Color(0xFF64D2FF)
private val ChatLabel get() = AppColors.text
private val ChatSecondary get() = AppColors.textMuted
private val ChatIconCircle get() = AppColors.surfaceVariant
/** Side padding */
private val ChatListSidePad = 8.dp
private val ChatRowSidePad = 8.dp
/** Bubble corner radius */
private val ChatBubbleRadius = 18.dp
/** Bubble corner radius on the grouped side (tight) */
private val ChatBubbleGroupRadius = 4.dp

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
    LaunchedEffect(state.error) {
        if (!state.error.isNullOrBlank()) {
            delay(5_000)
            viewModel.clearError()
        }
    }
    val displayMessages = state.messages
    // How many messages have landed below the user's last-seen watermark during this live
    // session — `state.unreadCount` can't drive the scroll-to-latest pill here: it's the
    // cross-screen badge (shown on Home) and gets zeroed the instant this screen opens, and
    // the live-event reducer only bumps it while the screen is backgrounded. `lastSeenMessageId`
    // is kept accurate in real time by the read-receipt scroll listener regardless of whether
    // the user is at the bottom, so deriving the count from it works while actively scrolled up.
    val unseenBelowCount = remember(displayMessages, state.lastSeenMessageId, state.hasMoreNewer) {
        if (state.hasMoreNewer) return@remember 0 // mid-history window — count beyond it is unknown
        val seenId = state.lastSeenMessageId ?: return@remember 0
        val seenIdx = displayMessages.indexOfFirst { it.id == seenId }
        if (seenIdx < 0) 0 else (displayMessages.size - 1 - seenIdx).coerceIn(0, 99)
    }
    val listState = rememberLazyListState()
    var didInitialScroll by remember { mutableStateOf(false) }
    var messageCountBeforeOlder by remember { mutableIntStateOf(0) }
    var mediaPickerOpen by remember { mutableStateOf(false) }
    var mediaPickerInitialTab by remember { mutableStateOf(ChatMediaPickerTab.EMOJIS) }
    var mediaPickerIsReaction by remember { mutableStateOf(false) }
    var reactionTargetMessageId by remember { mutableStateOf<String?>(null) }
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
    val canAttachVideo = state.isCurrentUserStaff || state.isCurrentUserDev || state.currentUserLevel >= com.r3ap3redit.anisurgex.platform.CHAT_VIDEO_MIN_LEVEL
    val pickChatImage = rememberChatImagePicker(
        allowVideo = canAttachVideo,
        onError = viewModel::onImagePickFailed,
        onResult = viewModel::onChatMediaPicked,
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
            isBlocked = member.userId in state.blockedUserIds,
            onToggleBlock = if (!state.needsAuth) { { viewModel.toggleBlockUser(member.userId) } } else null,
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

    if (mediaPickerOpen) {
        ChatMediaPickerDialog(
            initialTab = mediaPickerInitialTab,
            isReactionPicker = mediaPickerIsReaction,
            stickers = state.stickers,
            isLoadingStickers = state.isLoadingStickers,
            stickerError = state.stickerError,
            coins = state.stickerCoins,
            isPremium = state.isPremium,
            purchasingStickerId = state.purchasingStickerId,
            onRefreshStickers = { viewModel.loadStickers(force = true) },
            onDismiss = {
                mediaPickerOpen = false
                mediaPickerIsReaction = false
                reactionTargetMessageId = null
            },
            onPurchaseSticker = viewModel::purchaseSticker,
            onSelectSticker = { sticker ->
                mediaPickerOpen = false
                viewModel.sendSticker(sticker)
            },
            onSelectEmoji = { emoji ->
                if (mediaPickerIsReaction) {
                    reactionTargetMessageId?.let { msgId ->
                        viewModel.toggleReaction(msgId, emoji)
                    }
                    mediaPickerOpen = false
                    mediaPickerIsReaction = false
                    reactionTargetMessageId = null
                } else {
                    viewModel.appendDraftEmoji(emoji)
                }
            },
        )
    }

    var showStaffAdminSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }

    if (showStaffAdminSheet) {
        StaffChatAdminSheet(
            notice = state.moderationNotice,
            currentSlowmode = state.slowmodeSeconds,
            currentAnnouncement = state.staffAnnouncement,
            entries = state.moderationEntries,
            listLoading = state.moderationListLoading,
            reports = state.staffReports,
            reportsLoading = state.staffReportsLoading,
            onLoadReports = viewModel::loadStaffReports,
            onResolveReport = viewModel::resolveReport,
            onDismissReport = viewModel::dismissReport,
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

    if (state.onlineMembersOpen) {
        ChatOnlineMembersSheet(
            members = state.onlineMembers,
            isLoading = state.isLoadingOnlineMembers,
            blockedUserIds = state.blockedUserIds,
            onDismiss = viewModel::dismissOnlineMembers,
            onMemberClick = { member ->
                viewModel.dismissOnlineMembers()
                viewModel.showMemberProfile(member)
            },
        )
    }

    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val isDesktopChat = isDesktopPlatform && windowWidth >= 840.dp

    // Free users always see default art; premium may use presets / custom image.
    val effectiveWallpaperPreset =
        if (state.isPremium) state.wallpaperPreset else "default"
    val effectiveWallpaperUrl =
        if (state.isPremium && state.wallpaperPreset == "custom") state.wallpaperUrl else null

    if (showWallpaperSheet) {
        ChatWallpaperSheet(
            isPremium = state.isPremium,
            selectedPreset = effectiveWallpaperPreset,
            customUrl = state.wallpaperUrl,
            isSaving = state.wallpaperSaving,
            notice = state.wallpaperNotice,
            onDismiss = {
                showWallpaperSheet = false
                viewModel.clearWallpaperNotice()
            },
            onSelectPreset = { preset ->
                viewModel.setChatWallpaper(preset)
            },
            onPickCustom = { pick ->
                viewModel.setCustomChatWallpaperFromPick(pick)
            },
            onResetDefault = {
                viewModel.setChatWallpaper("default")
            },
        )
    }

    val mizukiHazeState = remember { HazeState() }
    CompositionLocalProvider(LocalMizukiHazeState provides mizukiHazeState) {
    Box(Modifier.fillMaxSize().hazeSource(mizukiHazeState)) {
        // Wallpaper on all platforms (desktop + phone)
        LiveChatBackground(
            preset = effectiveWallpaperPreset,
            customUrl = effectiveWallpaperUrl,
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                LiveChatTopBar(
                    roomName = state.roomName.ifBlank { "Community" },
                    connectionState = state.connectionState,
                    onlineCount = state.onlineCount,
                    slowmodeSeconds = state.slowmodeSeconds,
                    announcementUnreadCount = announcementUnreadCount,
                    isStaff = state.isCurrentUserStaff,
                    isPremium = state.isPremium,
                    onBack = onBack,
                    onAnnouncementsClick = onAnnouncementsClick,
                    onStaffAdminClick = { showStaffAdminSheet = true },
                    onWallpaperClick = { showWallpaperSheet = true },
                    onMembersClick = { viewModel.openOnlineMembers() },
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
                                .padding(horizontal = 32.dp)
                                .widthIn(max = 360.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            AppColors.text.copy(alpha = 0.08f),
                                            AppColors.text.copy(alpha = 0.04f),
                                        )
                                    )
                                )
                                .border(0.5.dp, ChatHairline, RoundedCornerShape(24.dp))
                                .padding(horizontal = 28.dp, vertical = 36.dp),
                        ) {
                            // Icon with gradient ring
                            Box(
                                Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                ChatBrand.copy(alpha = 0.30f),
                                                ChatBrand.copy(alpha = 0.08f),
                                            )
                                        )
                                    )
                                    .border(1.dp, ChatBrand.copy(alpha = 0.40f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("💬", fontSize = 28.sp)
                            }
                            Spacer(Modifier.height(20.dp))
                            Text(
                                "Join the conversation",
                                color = AppColors.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Sign in with your Anisurge account to chat live with the community.",
                                color = AppColors.text.copy(alpha = 0.50f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Spacer(Modifier.height(24.dp))
                            Button(
                                onClick = onSignIn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChatBrand,
                                    contentColor = AppColors.text,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Sign in", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                }

                state.isLoading -> {
                    // Shimmer skeleton rows instead of a plain spinner
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            repeat(5) { idx ->
                                ChatShimmerRow(isRight = idx % 3 == 2)
                            }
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
                                .fillMaxSize(),
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = state.isReconnecting,
                                enter = fadeIn(tween(160)),
                                exit = fadeOut(tween(160)),
                            ) {
                                ChatConnectionBanner(
                                    connectionState = state.connectionState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                            if (state.error != null) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .widthIn(max = 520.dp)
                                        .mizukiGlass(RoundedCornerShape(999.dp))
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = null,
                                        tint = ChatError,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        state.error.orEmpty(),
                                        color = AppColors.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (state.reportNotice != null) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .widthIn(max = 520.dp)
                                        .mizukiGlass(RoundedCornerShape(999.dp))
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = ChatBrand,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        state.reportNotice.orEmpty(),
                                        color = AppColors.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            CompositionLocalProvider(LocalOverscrollFactory provides null) {
                                Column(modifier = Modifier.weight(1f)) {
                                    state.staffAnnouncement?.let { announcement ->
                                        ChatAnnouncementBanner(
                                            text = announcement,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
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
                                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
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
                                                start = 4.dp,
                                                end = 4.dp,
                                                top = 8.dp,
                                                bottom = 12.dp,
                                            ),
                                            // Tight base gap — grouped rows sit close together; each row
                                            // adds its own extra top margin when it starts a new sender
                                            // block, so blocks read as visually distinct without a
                                            // uniform 10dp gap flattening the grouping.
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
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
                                                                color = AppColors.text.copy(alpha = 0.4f),
                                                                strokeWidth = 1.5.dp,
                                                            )
                                                        } else {
                                                            Text(
                                                                "Earlier messages",
                                                                color = AppColors.text.copy(alpha = 0.32f),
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
                                                            color = AppColors.text.copy(alpha = 0.7f),
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                        Spacer(Modifier.height(6.dp))
                                                        Text(
                                                            "Be the first to say hi",
                                                            color = AppColors.text.copy(alpha = 0.38f),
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
                                                    val showNewDivider =
                                                        state.firstUnreadMessageId != null &&
                                                            message.id == state.firstUnreadMessageId
                                                    // Collapse consecutive same-sender messages within a
                                                    // short window into one grouped block (avatar/header
                                                    // shown once), like Discord/iMessage — instead of every
                                                    // row always repainting its own avatar+header+timestamp.
                                                    val isGrouped = !showNewDivider &&
                                                        isGroupedWithPrevious(displayMessages, index)
                                                    val showHeaderAndAvatar = !isGrouped

                                                    Column(
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = if (isGrouped || showNewDivider) 0.dp else 8.dp),
                                                    ) {
                                                        if (showNewDivider) {
                                                            NewMessagesDivider(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(vertical = 8.dp),
                                                            )
                                                        }
                                                        ChatMessageRow(
                                                            message = message,
                                                            isMine = message.userId == state.currentUserId,
                                                            showHeader = showHeaderAndAvatar,
                                                            showAvatar = showHeaderAndAvatar,
                                                            showTimestamp = true,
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
                                                            onOpenReactionPicker = if (!state.needsAuth) {
                                                                {
                                                                    reactionTargetMessageId = message.id
                                                                    mediaPickerIsReaction = true
                                                                    mediaPickerInitialTab = ChatMediaPickerTab.EMOJIS
                                                                    mediaPickerOpen = true
                                                                }
                                                            } else null,
                                                            readByUsername = if (index == displayMessages.lastIndex) {
                                                                lastMsgReadBy
                                                            } else {
                                                                null
                                                            },
                                                            isBlocked = message.userId in state.blockedUserIds,
                                                            onReport = if (!state.needsAuth) {
                                                                { reason -> viewModel.reportMessage(message.id, reason) }
                                                            } else {
                                                                null
                                                            },
                                                            onToggleBlock = if (!state.needsAuth) {
                                                                { viewModel.toggleBlockUser(message.userId) }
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
                                                    .align(Alignment.BottomEnd)
                                                    .padding(end = 16.dp, bottom = 12.dp),
                                            )
                                        }

                                        // Floating Mention Jump Pill (bottom-end above typing)
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = state.unreadMentionIds.isNotEmpty(),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(
                                                    end = 16.dp,
                                                    bottom = if (state.typingUsers.isNotEmpty()) 52.dp else 12.dp,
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

                                        // Round control to jump back to newest messages
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = didInitialScroll && (!isNearLatest || state.hasMoreNewer || unseenBelowCount > 0),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(
                                                    end = 16.dp,
                                                    bottom = if (state.typingUsers.isNotEmpty() || state.unreadMentionIds.isNotEmpty()) 92.dp else 12.dp,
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
                                                unreadCount = unseenBelowCount,
                                                onClick = { onScrollToLatestClick() },
                                            )
                                        }
                                    }
                                }
                            }

                            // ── Composer zone — elevated frosted bar ──────────────────────
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.55f),
                                                Color.Black.copy(alpha = 0.88f),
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
                                if (state.isPreparingVideo) {
                                    Text(
                                        "Converting video to WebM…",
                                        color = AppColors.text.copy(alpha = 0.7f),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(bottom = 6.dp),
                                    )
                                }
                                state.pendingImage?.let { pending ->
                                    PendingChatImageChip(
                                        pick = pending,
                                        onRemove = viewModel::removePendingImage,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                }
                                // Apple iMessage style composer dock
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(ChatSurfaceElevated)
                                        .border(0.5.dp, ChatHairline, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    // Attach image button
                                    if (state.canSendChatImages) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable(
                                                    enabled = !state.isSending && !state.isPreparingVideo && state.cooldownSecondsLeft == 0,
                                                    onClick = pickChatImage,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.AttachFile,
                                                contentDescription = "Attach image",
                                                tint = AppColors.text.copy(alpha = 0.60f),
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                    // Emoji/sticker button — glows when picker open
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                enabled = !state.isSending && state.cooldownSecondsLeft == 0,
                                                onClick = {
                                                    mediaPickerInitialTab = ChatMediaPickerTab.EMOJIS
                                                    mediaPickerIsReaction = false
                                                    reactionTargetMessageId = null
                                                    mediaPickerOpen = true
                                                    viewModel.loadStickers()
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.EmojiEmotions,
                                            contentDescription = "Emojis & Stickers",
                                            tint = if (mediaPickerOpen) ChatBrand else AppColors.text.copy(alpha = 0.60f),
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    // Text input
                                    val draftEnabled = !state.isSending
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (state.draft.isEmpty()) {
                                            Text(
                                                if (state.replyingTo != null) "Reply…"
                                                else "Message the community…",
                                                color = AppColors.text.copy(alpha = 0.30f),
                                                fontSize = 13.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        BasicTextField(
                                            value = state.draft,
                                            onValueChange = viewModel::onDraftChange,
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = draftEnabled,
                                            singleLine = true,
                                            maxLines = 1,
                                            textStyle = TextStyle(
                                                color = AppColors.text,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Normal,
                                            ),
                                            cursorBrush = SolidColor(ChatBrand),
                                        )
                                    }
                                    // Send button — glows white when active
                                    val canSend = (state.draft.isNotBlank() || state.pendingImage != null) &&
                                        !state.isSending &&
                                        state.cooldownSecondsLeft == 0
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .graphicsLayer {
                                                scaleX = sendScale
                                                scaleY = sendScale
                                                rotationZ = sendRotation
                                            }
                                            .background(
                                                if (canSend)
                                                    SolidColor(ChatBrand)
                                                else
                                                    SolidColor(Color(0xFF3A3A3C))
                                            )
                                            .clickable(enabled = canSend) { viewModel.sendMessage() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (state.isSending) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(15.dp),
                                                color = AppColors.text,
                                                strokeWidth = 1.5.dp,
                                            )
                                        } else {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Send",
                                                tint = if (canSend) AppColors.text else AppColors.text.copy(alpha = 0.28f),
                                                modifier = Modifier.size(16.dp),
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
    slowmodeSeconds: Int,
    announcementUnreadCount: Int,
    isStaff: Boolean = false,
    isPremium: Boolean = false,
    onBack: () -> Unit,
    onAnnouncementsClick: () -> Unit,
    onStaffAdminClick: () -> Unit = {},
    onWallpaperClick: () -> Unit = {},
    onMembersClick: () -> Unit = {},
    onExit: () -> Unit,
) {
    val statusColor = when (connectionState) {
        LiveChatConnectionState.Connected -> Color(0xFF10B981)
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

    // Transparent bar that fades over the wallpaper with a hairline bottom divider
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.70f),
                        Color.Black.copy(alpha = 0.0f),
                    ),
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        val isCompact = maxWidth < 460.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
        ) {
            // Back button
            ChatCircleIconButton(onClick = onBack, contentDescription = "Back", compact = isCompact) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppColors.text, modifier = Modifier.size(18.dp))
            }
            // Channel avatar — indigo-blue gradient circle with "A"
            Box(
                Modifier
                    .size(if (isCompact) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF3B82F6)))),
                contentAlignment = Alignment.Center,
            ) {
                Text("A", color = AppColors.text, fontSize = if (isCompact) 13.sp else 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            // Channel name + connection status
            Column(
                modifier = Modifier.weight(1f).widthIn(min = 0.dp),
            ) {
                Text(
                    if (roomName.startsWith("#")) roomName else "# $roomName",
                    color = AppColors.text,
                    fontSize = if (isCompact) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Animated pulse dot for connected state
                    val pulseTransition = rememberInfiniteTransition(label = "conn-dot")
                    val dotAlpha by pulseTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = if (connectionState == LiveChatConnectionState.Connected) 0.4f else 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "dot-alpha",
                    )
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = dotAlpha))
                    )
                    Text(
                        if (onlineCount > 0) "$onlineCount online" else statusLabel,
                        color = AppColors.text.copy(alpha = 0.55f),
                        fontSize = if (isCompact) 10.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (slowmodeSeconds > 0) {
                        Text(
                            "· ⏱ ${slowmodeSeconds}s",
                            color = AppColors.text.copy(alpha = 0.38f),
                            fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            softWrap = false,
                        )
                    }
                }
            }
            // Members
            ChatCircleIconButton(onClick = onMembersClick, contentDescription = "Room members", compact = isCompact) {
                Icon(Icons.Default.People, null, tint = AppColors.text, modifier = Modifier.size(17.dp))
            }
            // Wallpaper
            ChatCircleIconButton(
                onClick = onWallpaperClick,
                contentDescription = if (isPremium) "Chat wallpaper" else "Chat wallpaper (Premium)",
                compact = isCompact,
            ) {
                Icon(Icons.Default.Image, null, tint = Color(0xFFFFD60A), modifier = Modifier.size(17.dp))
            }
            // Staff admin
            if (isStaff) {
                ChatCircleIconButton(onClick = onStaffAdminClick, contentDescription = "Staff controls", compact = isCompact) {
                    Icon(Icons.Default.Security, null, tint = Color(0xFF64D2FF), modifier = Modifier.size(17.dp))
                }
            }
            // Announcements bell
            ChatCircleIconButton(onClick = onAnnouncementsClick, contentDescription = "Notifications", compact = isCompact) {
                Box {
                    Icon(Icons.Default.Notifications, null, tint = AppColors.text, modifier = Modifier.size(17.dp))
                    if (announcementUnreadCount > 0) {
                        Box(
                            Modifier.align(Alignment.TopEnd).size(7.dp).clip(CircleShape)
                                .background(Color(0xFFEF4444)).border(1.dp, Color.Black, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

/** Persistent, unobtrusive Connecting/Reconnecting/Offline indicator — the live WS has no visible state today beyond a 5s-clearing error pill. */
@Composable
private fun ChatConnectionBanner(
    connectionState: LiveChatConnectionState,
    modifier: Modifier = Modifier,
) {
    val (dotColor, label) = when (connectionState) {
        LiveChatConnectionState.Error -> ChatError to "Connection lost — reconnecting…"
        LiveChatConnectionState.Disconnected -> ChatOffline to "Offline — reconnecting…"
        else -> ChatConnecting to "Connecting…"
    }
    Row(
        modifier = modifier
            .mizukiGlass(RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(11.dp),
            color = dotColor,
            strokeWidth = 1.5.dp,
        )
        Text(
            label,
            color = AppColors.text.copy(alpha = 0.82f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ChatCircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessHigh,
        ),
        label = "chat-icon-scale",
    )
    Box(
        modifier = Modifier
            .size(if (compact) 32.dp else 36.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(ChatIconCircle.copy(alpha = if (isPressed) 0.90f else 0.70f))
            .border(0.5.dp, ChatHairline, CircleShape)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Online-members roster — the one thing "who's in this room" that never existed before: the app only ever showed a bare online *count*. */
@Composable
private fun ChatOnlineMembersSheet(
    members: List<com.r3ap3redit.anisurgex.data.models.ChatOnlineMember>,
    isLoading: Boolean,
    blockedUserIds: Set<String>,
    onDismiss: () -> Unit,
    onMemberClick: (com.r3ap3redit.anisurgex.data.models.ChatOnlineMember) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(members, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) members else members.filter { it.username.lowercase().contains(q) }
    }
    val sorted = remember(filtered) {
        filtered.sortedWith(
            compareByDescending<com.r3ap3redit.anisurgex.data.models.ChatOnlineMember> { it.isStaff || it.isDev }
                .thenByDescending { it.isBot }
                .thenBy { it.username.lowercase() },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .clip(shape)
                    .mizukiGlass(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .padding(20.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Members", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${members.size} online now",
                            color = AppColors.text.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                        )
                    }
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = AppColors.text.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp).clickable(onClick = onDismiss),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(1.dp, ChatHairline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Search, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(color = AppColors.text, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(ChatBrand),
                        decorationBox = { inner ->
                            if (query.isBlank()) Text("Search members…", color = Color(0xFF94A3B8), fontSize = 13.5.sp)
                            inner()
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    when {
                        isLoading && members.isEmpty() -> CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = AppColors.text,
                            strokeWidth = 2.dp,
                        )
                        sorted.isEmpty() -> Text(
                            if (query.isBlank()) "Nobody else is online right now" else "No members match \"$query\"",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(sorted, key = { it.userId }) { member ->
                                ChatOnlineMemberRow(
                                    member = member,
                                    isBlocked = member.userId in blockedUserIds,
                                    onClick = { onMemberClick(member) },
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
private fun ChatOnlineMemberRow(
    member: com.r3ap3redit.anisurgex.data.models.ChatOnlineMember,
    isBlocked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(AppColors.text.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!member.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = member.avatarUrl,
                    contentDescription = member.username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            } else {
                Text(
                    member.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    color = AppColors.text.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
                    .border(1.5.dp, AppColors.surface, CircleShape),
            )
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    member.username,
                    color = AppColors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (member.effectiveIsBot) com.r3ap3redit.anisurgex.ui.BotBadge(compact = true)
                else if (member.isDev) com.r3ap3redit.anisurgex.ui.DevBadge(compact = true)
                else if (member.isStaff) com.r3ap3redit.anisurgex.ui.StaffBadge(compact = true)
            }
            if (isBlocked) {
                Text("Blocked", color = ChatError.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

private val com.r3ap3redit.anisurgex.data.models.ChatOnlineMember.effectiveIsBot: Boolean
    get() = isBot || userId.equals(com.r3ap3redit.anisurgex.data.models.SURGE_BOT_USER_ID, ignoreCase = true) ||
        username.equals("surge", ignoreCase = true)

private data class ChatWallpaperPreset(
    val id: String,
    val label: String,
    val colors: List<Color>,
)

private val ChatWallpaperPresets = listOf(
    ChatWallpaperPreset("default", "Default", emptyList()),
    ChatWallpaperPreset(
        "midnight",
        "Midnight",
        listOf(AppColors.surfaceVariant, Color(0xFF1A2744), AppColors.surface),
    ),
    ChatWallpaperPreset(
        "ember",
        "Ember",
        listOf(AppColors.surfaceVariant, Color(0xFF6B1D1D), AppColors.surface),
    ),
    ChatWallpaperPreset(
        "aurora",
        "Aurora",
        listOf(AppColors.surfaceVariant, Color(0xFF1B3B4A), Color(0xFF2A1A3A)),
    ),
    ChatWallpaperPreset(
        "slate",
        "Slate",
        listOf(AppColors.surfaceVariant, Color(0xFF2A2F3A), AppColors.surface),
    ),
    ChatWallpaperPreset(
        "violet",
        "Violet",
        listOf(AppColors.surfaceVariant, Color(0xFF3D1F5C), AppColors.surfaceVariant),
    ),
)

@Composable
private fun LiveChatBackground(
    preset: String = "default",
    customUrl: String? = null,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.backgroundGradient)) {
        when {
            preset == "custom" && !customUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = customUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.40f),
                                    Color.Black.copy(alpha = 0.52f),
                                ),
                            ),
                        )
                )
            }
            preset != "default" -> {
                val colors = ChatWallpaperPresets.firstOrNull { it.id == preset }?.colors
                    ?: ChatWallpaperPresets.first { it.id == "midnight" }.colors
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(colors)),
                )
            }
            else -> {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val longSide = maxOf(widthPx, heightPx)
                // The bundled portrait artwork is the default Mizuki wallpaper. A
                // cropped underlay fills wide desktop windows while the fitted copy
                // keeps the actual composition visible instead of cropping it away.
                Image(
                    painter = painterResource(Res.drawable.chat_bg),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.36f,
                )
                Image(
                    painter = painterResource(Res.drawable.chat_bg),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    alpha = 0.58f,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Black.copy(alpha = 0.38f),
                                    Color.Black.copy(alpha = 0.52f),
                                ),
                            ),
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFF59E0B).copy(alpha = 0.12f), Color.Transparent),
                                center = androidx.compose.ui.geometry.Offset(widthPx * 0.50f, heightPx * 0.15f),
                                radius = longSide * 0.60f,
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF4F63D8).copy(alpha = 0.10f), Color.Transparent),
                                center = androidx.compose.ui.geometry.Offset(widthPx * 0.85f, heightPx * 0.85f),
                                radius = longSide * 0.50f,
                            )
                        )
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF64D2FF).copy(alpha = 0.06f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(widthPx * 0.15f, heightPx * 0.55f),
                            radius = longSide * 0.45f,
                        ),
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatWallpaperSheet(
    isPremium: Boolean,
    selectedPreset: String,
    customUrl: String?,
    isSaving: Boolean,
    notice: String?,
    onDismiss: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onPickCustom: (com.r3ap3redit.anisurgex.platform.ChatImagePick) -> Unit,
    onResetDefault: () -> Unit,
) {
    val pickWallpaper = com.r3ap3redit.anisurgex.platform.rememberChatImagePicker(
        allowVideo = false,
        onError = { /* sheet shows wallpaperNotice from ViewModel on upload fail */ },
        onResult = { pick ->
            if (isPremium && pick != null) onPickCustom(pick)
        },
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .clip(shape)
                    .mizukiGlass(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) {}
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Chat wallpaper",
                    color = AppColors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (isPremium) {
                    Text(
                        "PREMIUM",
                        color = ChatProGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ChatProGold.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = AppColors.text.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDismiss),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (isPremium) {
                    "Pick a gradient or upload your own image. Saved to your account."
                } else {
                    "Upgrade to Premium to unlock custom chat backgrounds."
                },
                color = AppColors.text.copy(alpha = 0.55f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
            if (!notice.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    notice,
                    color = AppColors.accent,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(16.dp))

            // Preset grid
            val rows = ChatWallpaperPresets.chunked(3)
            rows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { preset ->
                        val locked = !isPremium && preset.id != "default"
                        val selected = selectedPreset == preset.id ||
                            (preset.id == "default" && selectedPreset.isBlank())
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable(enabled = !isSaving) {
                                    if (locked) {
                                        // notice via viewModel only when selecting non-default without premium
                                        onSelectPreset(preset.id)
                                    } else {
                                        onSelectPreset(preset.id)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (preset.id == "default") {
                                            Modifier.background(AppColors.surfaceVariant)
                                        } else {
                                            Modifier.background(Brush.verticalGradient(preset.colors))
                                        },
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) AppColors.text
                                        else AppColors.text.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (preset.id == "default") {
                                    Image(
                                        painter = painterResource(Res.drawable.chat_bg),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.9f,
                                    )
                                }
                                if (locked) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "PRO",
                                            color = ChatProGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                preset.label,
                                color = AppColors.text.copy(alpha = 0.75f),
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        }
                    }
                    // pad incomplete rows
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Custom image
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isPremium) AppColors.text else AppColors.text.copy(alpha = 0.08f))
                    .clickable(enabled = !isSaving) {
                        if (isPremium) pickWallpaper() else onSelectPreset("custom")
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = if (isPremium) Color.Black else AppColors.text,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isPremium) {
                        if (!customUrl.isNullOrBlank() && selectedPreset == "custom") {
                            "Change custom image"
                        } else {
                            "Upload custom image"
                        }
                    } else {
                        "Upload custom image · Premium"
                    },
                    fontWeight = FontWeight.Medium,
                    color = if (isPremium) Color.Black else AppColors.text.copy(alpha = 0.5f),
                )
            }

            if (selectedPreset != "default") {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onResetDefault,
                    enabled = !isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Reset to default", color = AppColors.text.copy(alpha = 0.65f))
                }
            }
        }
    }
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
                            color = AppColors.text.copy(alpha = 0.7f),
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
                    color = AppColors.text.copy(alpha = 0.4f),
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
    // A single shared clock driving all three dots (one `rememberInfiniteTransition`, one
    // float) instead of the naive one-transition-per-dot version that used to jank the chat
    // under load — this composable is an isolated overlay leaf (not a LazyColumn item), so
    // its own recomposition never touches the message list.
    val transition = rememberInfiniteTransition(label = "typing-dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "typing-dots-phase",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            // Stagger each dot's bounce by a third of the cycle.
            val local = ((phase - index * 0.2f).mod(1f))
            val bounce = if (local < 0.5f) local * 2f else (1f - local) * 2f
            Box(
                Modifier
                    .size(6.dp)
                    .graphicsLayer {
                        translationY = -bounce * 3.dp.toPx()
                    }
                    .clip(CircleShape)
                    .background(AppColors.text.copy(alpha = 0.55f + bounce * 0.45f)),
            )
        }
    }
}

/** Staff broadcast announcement banner matching Image 2 1:1 */
@Composable
private fun ChatAnnouncementBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.text.copy(alpha = 0.035f))
            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF0284C7).copy(alpha = 0.20f))
                .border(0.8.dp, Color(0xFF38BDF8).copy(alpha = 0.50f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "📢 BROADCAST",
                color = AppColors.text,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
            )
        }
        Text(
            text = text,
            color = AppColors.text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF64D2FF),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Pinned message banner matching Image 2 1:1 */
@Composable
private fun PinnedMessageBanner(
    pinned: ChatPinnedMessage,
    isStaff: Boolean,
    onDismiss: () -> Unit,
    onDismissForMe: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.text.copy(alpha = 0.035f))
            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF59E0B).copy(alpha = 0.20f))
                .border(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.50f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "📌 PINNED",
                color = Color(0xFFFEF3C7),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
            )
        }
        Text(
            text = "${pinned.username}: ${pinned.body.take(140)}",
            color = AppColors.text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFFF59E0B),
            modifier = Modifier.size(18.dp),
        )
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
    onOpenReactionPicker: (() -> Unit)? = null,
    readByUsername: String? = null,
    isBlocked: Boolean = false,
    onReport: ((String) -> Unit)? = null,
    onToggleBlock: (() -> Unit)? = null,
) {
    val accent = remember(message.userId, isMine) { chatAccentColor(message.userId, isMine) }
    val timestamp = remember(message.createdAt) { formatChatTimestamp(message.createdAt) }
    var revealSpoilers by remember(message.id) { mutableStateOf(false) }
    val hasSpoilers = remember(message.body) { message.body.contains("||") }
    val renderedBody = remember(message.body, knownStaff, revealSpoilers) {
        markdownText(message.body, knownStaff, revealSpoilers)
    }
    val wideLayout = isDesktopPlatform && with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp() >= 840.dp
    }

    var showMessageMenu by remember { mutableStateOf(false) }
    var actionReaction by remember(message.id) {
        mutableStateOf<com.r3ap3redit.anisurgex.data.models.ChatReaction?>(null)
    }
    val canOpenOptions =
        onReply != null || onDelete != null || onPin != null || onReact != null || message.body.isNotBlank() ||
            onReport != null || onToggleBlock != null

    val hoverInteraction = remember { MutableInteractionSource() }
    val isRowHovered by hoverInteraction.collectIsHoveredAsState()

    val rowInteraction = remember { MutableInteractionSource() }
    val rowModifier = Modifier
        .combinedClickable(
            interactionSource = rowInteraction,
            indication = null,
            onClick = {},
            onLongClick = { if (canOpenOptions) showMessageMenu = true },
        )
        // Desktop convention: right-click opens the same message menu long-press does on touch.
        .pointerInput(canOpenOptions) {
            if (!canOpenOptions) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                        showMessageMenu = true
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }

    var showReportDialog by remember { mutableStateOf(false) }

    if (showMessageMenu) {
        ModernMessageActionSheet(
            onDismiss = { showMessageMenu = false },
            onReact = onReact,
            onOpenReactionPicker = onOpenReactionPicker,
            onReply = onReply,
            onPin = onPin,
            onDelete = onDelete,
            onCopy = if (message.body.isNotBlank()) {
                { copyToClipboard(message.body) }
            } else null,
            onViewProfile = onProfileClick,
            onWhoReacted = message.reactions.firstOrNull()?.let { first ->
                { actionReaction = first }
            },
            onReport = if (!isMine) onReport?.let { { showReportDialog = true } } else null,
            onToggleBlock = if (!isMine) onToggleBlock else null,
            isBlocked = isBlocked,
        )
    }
    actionReaction?.let { reaction ->
        WhoReactedSheet(
            reaction = reaction,
            allReactions = message.reactions,
            messageId = message.id,
            onDismiss = { actionReaction = null },
        )
    }
    if (showReportDialog && onReport != null) {
        ChatReportReasonDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                showReportDialog = false
                onReport(reason)
            },
        )
    }

    val isPendingSend = message.id.startsWith("local-")

    // ── Redesigned message bubble: own = right-aligned accent, others = left ghost ──
    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = ChatBubbleRadius, topEnd = if (showHeader) ChatBubbleRadius else ChatBubbleGroupRadius,
            bottomEnd = ChatBubbleRadius, bottomStart = ChatBubbleRadius,
        )
    } else {
        RoundedCornerShape(
            topStart = if (showHeader) ChatBubbleRadius else ChatBubbleGroupRadius, topEnd = ChatBubbleRadius,
            bottomEnd = ChatBubbleRadius, bottomStart = ChatBubbleRadius,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isHighlighted -> Color(0xFFF59E0B).copy(alpha = 0.10f)
                    isRowHovered -> AppColors.text.copy(alpha = 0.03f)
                    else -> Color.Transparent
                }
            )
            .hoverable(hoverInteraction)
            .then(rowModifier)
            .padding(horizontal = 0.dp, vertical = if (showHeader) 6.dp else 1.dp)
            .graphicsLayer { alpha = if (isPendingSend) 0.65f else 1f }
    ) {
        // Own messages: full-width row but content is right-aligned
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
        ) {
            // Avatar column — shown only for others
            if (!isMine) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .padding(top = 2.dp)
                        .then(if (showAvatar) Modifier.clickable(onClick = onProfileClick) else Modifier)
                        .align(Alignment.Top),
                    contentAlignment = Alignment.Center,
                ) {
                    if (showAvatar) {
                        ChatDecoratedAvatar(
                            avatarUrl = message.effectiveAvatarUrl,
                            frameUrl = message.avatarFrameUrl,
                            outerFrameUrl = message.avatarOuterUrl,
                            avatarSize = 36.dp,
                            contentDescription = message.username,
                            userId = message.userId,
                            playVideo = false,
                            animateFrames = true,
                        )
                    } else if (isRowHovered && showTimestamp) {
                        Text(
                            text = timestamp,
                            color = Color(0xFF64748B),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        // Grouped: show a thin left-border stripe instead of avatar
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent.copy(alpha = 0.35f))
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
            }

            // Bubble content column — constrained to ~80% width for a chat-like feel
            Column(
                modifier = Modifier.widthIn(max = with(LocalDensity.current) {
                    (LocalWindowInfo.current.containerSize.width * 0.78f).toDp()
                }),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            ) {
                // Header row: Username + Badges — shown only for first msg in group
                if (showHeader && !isMine) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                    ) {
                        ChatUsernameLabel(
                            message = message,
                            isMine = false,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (message.effectiveIsBot) com.r3ap3redit.anisurgex.ui.BotBadge(compact = true)
                        if (message.isDev && !message.effectiveIsBot) com.r3ap3redit.anisurgex.ui.DevBadge(compact = true)
                        else if (message.isStaff && !message.effectiveIsBot) com.r3ap3redit.anisurgex.ui.StaffBadge(compact = true)
                        if (message.effectivePremium && !message.effectiveIsBot) com.r3ap3redit.anisurgex.ui.ProBadge(compact = true)
                        if (!message.effectiveIsBot && message.level >= 1) {
                            com.r3ap3redit.anisurgex.ui.LevelRankTag(
                                level = message.level,
                                rankTitle = message.rankTitle,
                                rankTier = com.r3ap3redit.anisurgex.ui.RankTier.fromApi(message.rankTier, message.level),
                                showTitle = false,
                                compact = true,
                            )
                        }
                    }
                }

                // Blocked senders
                var revealBlocked by remember(message.id) { mutableStateOf(false) }
                if (isBlocked && !revealBlocked) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ChatBubbleRadius))
                            .background(AppColors.text.copy(alpha = 0.06f))
                            .border(0.5.dp, ChatHairline, RoundedCornerShape(ChatBubbleRadius))
                            .clickable { revealBlocked = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            "Blocked message — tap to view",
                            color = AppColors.text.copy(alpha = 0.38f),
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                } else {
                    // Bubble container — colored for own, ghost for others
                    Column(
                        modifier = Modifier
                            .clip(bubbleShape)
                            .background(
                                if (isMine) ChatBubbleMineGlass else ChatBubbleOtherGlass
                            )
                            .border(
                                0.5.dp,
                                if (isMine) ChatBrand.copy(alpha = 0.25f) else ChatHairline,
                                bubbleShape,
                            )
                            .padding(
                                horizontal = 12.dp,
                                vertical = 8.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Reply quote — colored left-border card
                        message.replyTo?.let { parent ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background((if (isMine) Color.White else AppColors.text).copy(alpha = 0.08f))
                                    .clickable {
                                        if (parent.id.isNotBlank()) onReplyQuoteClick?.invoke(parent.id)
                                    }
                                    .padding(horizontal = 0.dp, vertical = 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .width(3.dp)
                                        .height(32.dp)
                                        .background(accent, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                                )
                                Column(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = parent.username,
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = parent.body.take(80),
                                        color = (if (isMine) Color.White else AppColors.text).copy(alpha = 0.55f),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Message text body
                        if (message.body.isNotBlank()) {
                            Text(
                                text = renderedBody,
                                color = (if (isMine) Color.White else AppColors.text).copy(alpha = if (isMine) 0.97f else 0.90f),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                                modifier = Modifier.combinedClickable(
                                    enabled = true,
                                    onClick = { if (hasSpoilers) revealSpoilers = !revealSpoilers },
                                    onLongClick = { if (canOpenOptions) showMessageMenu = true },
                                ),
                            )
                        }

                        // Attachments
                        message.metadata.image?.let { image ->
                            ChatImageAttachmentView(image = image, onClick = { onImageClick(image) })
                        }
                        message.metadata.anime?.let { anime ->
                            ChatAnimeCardView(anime = anime, onClick = { onActionClick("anisurgex://anime/${anime.animeId}") })
                        }
                        message.metadata.extension?.let { ext ->
                            ChatExtensionCardView(ext = ext, onInstallClick = {
                                onActionClick(buildExtensionInstallDeeplink(ext))
                            })
                        }
                        if (message.metadata.actions.isNotEmpty()) {
                            ChatActionButtons(actions = message.metadata.actions, onActionClick = onActionClick)
                        }
                        message.metadata.sticker?.let { sticker ->
                            StickerInline(sticker = sticker, playAnimation = false)
                        }
                    }
                }

                // Timestamp — shown on hover (right for own, left for others)
                if (isRowHovered && showTimestamp) {
                    Text(
                        text = timestamp,
                        color = (if (isMine) Color.White else AppColors.text).copy(alpha = 0.35f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(
                            start = if (isMine) 0.dp else 4.dp,
                            end = if (isMine) 4.dp else 0.dp,
                        ),
                    )
                }

                // Reactions
                if (message.reactions.isNotEmpty()) {
                    ChatReactionRow(
                        reactions = message.reactions,
                        canReact = onReact != null,
                        onToggle = { onReact?.invoke(it) },
                        onAdd = if (onOpenReactionPicker != null) onOpenReactionPicker
                            else if (onReact != null) ({ showMessageMenu = true })
                            else null,
                        messageId = message.id,
                    )
                }

                // Read receipt
                if (isMine && !readByUsername.isNullOrBlank()) {
                    Text(
                        text = "✓ Seen by $readByUsername",
                        color = ChatBrand.copy(alpha = 0.60f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }

            // Own message avatar (small, bottom-right)
            if (isMine && showAvatar) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .align(Alignment.Bottom),
                    contentAlignment = Alignment.Center,
                ) {
                    ChatDecoratedAvatar(
                        avatarUrl = message.effectiveAvatarUrl,
                        frameUrl = message.avatarFrameUrl,
                        outerFrameUrl = message.avatarOuterUrl,
                        avatarSize = 26.dp,
                        contentDescription = message.username,
                        userId = message.userId,
                        playVideo = false,
                        animateFrames = true,
                    )
                }
            }
        }

        // Desktop hover quick action bar
        if (wideLayout && isRowHovered && canOpenOptions) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp),
            ) {
                QuickActionBar(
                    onReact = if (onOpenReactionPicker != null) onOpenReactionPicker else if (onReact != null) ({ showMessageMenu = true }) else null,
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
    onOpenReactionPicker: (() -> Unit)? = null,
    onReply: (() -> Unit)?,
    onPin: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onCopy: (() -> Unit)?,
    onViewProfile: (() -> Unit)? = null,
    onWhoReacted: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
    onToggleBlock: (() -> Unit)? = null,
    isBlocked: Boolean = false,
) {
    val mobileSheet = true
    val settingsStore = com.r3ap3redit.anisurgex.AppComponent.settingsStore
    val customReactions by settingsStore.chatCustomReactionsFlow.collectAsState(initial = emptyList())
    val reactionEmojis = remember(customReactions) {
        if (customReactions.isNotEmpty()) customReactions.take(8)
        else com.r3ap3redit.anisurgex.data.models.DEFAULT_CHAT_REACTIONS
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
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (mobileSheet) 14.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // ── Emoji reaction strip ──────────────────────────────────────
                onReact?.let { react ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mizukiGlass(RoundedCornerShape(18.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        reactionEmojis.forEach { emoji ->
                            val inter = remember { MutableInteractionSource() }
                            val hov by inter.collectIsHoveredAsState()
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hov) AppColors.text.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .hoverable(inter)
                                    .clickable {
                                        react(emoji)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, fontSize = if (emoji.length > 2) 14.sp else 24.sp)
                            }
                        }
                        if (onOpenReactionPicker != null) {
                            val moreInter = remember { MutableInteractionSource() }
                            val moreHov by moreInter.collectIsHoveredAsState()
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (moreHov) AppColors.text.copy(alpha = 0.16f)
                                        else AppColors.text.copy(alpha = 0.08f)
                                    )
                                    .hoverable(moreInter)
                                    .clickable {
                                        onDismiss()
                                        onOpenReactionPicker()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "More reactions",
                                    tint = AppColors.text.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp),
                                )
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
                        add(SheetAction(Icons.Default.ContentCopy, "Copy Text", AppColors.text.copy(alpha = 0.88f), false) {
                            onDismiss(); it()
                        })
                    }
                    onPin?.let {
                        add(SheetAction(Icons.Default.PushPin, "Pin for Everyone", Color(0xFFD0B0FF), false) {
                            onDismiss(); it()
                        })
                    }
                    onViewProfile?.let {
                        add(SheetAction(Icons.Default.AccountCircle, "View Member Profile", AppColors.text.copy(alpha = 0.88f), false) {
                            onDismiss(); it()
                        })
                    }
                    onWhoReacted?.let {
                        add(SheetAction(Icons.Default.People, "Who Reacted", Color(0xFF54D7FF), false) {
                            onDismiss(); it()
                        })
                    }
                    onToggleBlock?.let {
                        val label = if (isBlocked) "Unblock User" else "Block User"
                        add(SheetAction(Icons.Default.Security, label, Color(0xFFFF9F0A), false) {
                            onDismiss(); it()
                        })
                    }
                    onReport?.let {
                        add(SheetAction(Icons.Default.Campaign, "Report Message", Color(0xFFFF9F0A), false) {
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
                            .mizukiGlass(RoundedCornerShape(18.dp))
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
                        .mizukiGlass(RoundedCornerShape(16.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Cancel",
                        color = AppColors.text.copy(alpha = 0.80f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/** Optional reason prompt before filing a report — staff see whatever's typed (or blank) in the admin Reports tab. */
@Composable
private fun ChatReportReasonDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AppColors.surfaceVariant)
                .border(1.dp, ChatHairline, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Report message", color = AppColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Tell staff what's wrong (optional).",
                color = AppColors.text.copy(alpha = 0.55f),
                fontSize = 12.5.sp,
            )
            BasicTextField(
                value = reason,
                onValueChange = { reason = it.take(300) },
                textStyle = TextStyle(color = AppColors.text, fontSize = 14.sp),
                cursorBrush = SolidColor(Color(0xFFFF9F0A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .border(1.dp, ChatHairline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                decorationBox = { inner ->
                    if (reason.isEmpty()) {
                        Text("e.g. spam, harassment…", color = AppColors.text.copy(alpha = 0.3f), fontSize = 14.sp)
                    }
                    inner()
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.text.copy(alpha = 0.06f))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", color = AppColors.text.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF9F0A).copy(alpha = 0.85f))
                        .clickable { onSubmit(reason) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Submit", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
                .background(if (hov) AppColors.text.copy(alpha = 0.06f) else Color.Transparent)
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
                    color = if (destructive) Color(0xFFFF6B6B) else AppColors.text.copy(alpha = 0.95f),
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
                color = AppColors.text.copy(alpha = 0.07f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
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

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .padding(horizontal = 0.dp, vertical = 2.dp),
    ) {
        reactions.forEach { reaction ->
            val selected = reaction.reactedByMe
            val pillBg = if (selected)
                Brush.linearGradient(listOf(Color(0xFFF59E0B).copy(alpha = 0.20f), AppColors.surfaceVariant.copy(alpha = 0.90f)))
            else
                Brush.linearGradient(listOf(Color(0xFF242430).copy(alpha = 0.92f), AppColors.surfaceVariant.copy(alpha = 0.92f)))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(pillBg)
                    .border(
                        width = if (selected) 1.dp else 0.5.dp,
                        color = if (selected) Color(0xFFF59E0B) else AppColors.text.copy(alpha = 0.14f),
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
                        color = if (selected) Color(0xFFFBBF24) else AppColors.text.copy(alpha = 0.80f),
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = (-0.3).sp,
                    )
                }
            }
        }

        // + pill — add more reactions
        if (onAdd != null) {
            val interactionSource = remember { MutableInteractionSource() }
            val isHovered by interactionSource.collectIsHoveredAsState()
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isHovered) Color(0xFF323246) else Color(0xFF242430).copy(alpha = 0.92f))
                    .border(
                        0.5.dp,
                        if (isHovered) AppColors.accent.copy(alpha = 0.6f) else AppColors.text.copy(alpha = 0.14f),
                        CircleShape
                    )
                    .hoverable(interactionSource)
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.AddReaction,
                    contentDescription = "Add reaction",
                    tint = if (isHovered) AppColors.accent else AppColors.text.copy(alpha = 0.70f),
                    modifier = Modifier.size(16.dp),
                )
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
                        .background(AppColors.text.copy(alpha = 0.20f)),
                )

                // Sheet card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mizukiGlass(RoundedCornerShape(22.dp)),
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
                                        if (isSelected) AppColors.text
                                        else AppColors.text.copy(alpha = 0.06f)
                                    )
                                    .border(
                                        if (isSelected) 1.dp else 0.5.dp,
                                        if (isSelected) AppColors.text else AppColors.text.copy(alpha = 0.10f),
                                        RoundedCornerShape(20.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(r.emoji, fontSize = 18.sp)
                                Text(
                                    r.count.toString(),
                                    color = if (isSelected) Color.Black else AppColors.text.copy(alpha = 0.65f),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = AppColors.text.copy(alpha = 0.07f),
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
                                                listOf(AppColors.accent.copy(alpha = 0.40f), AppColors.surfaceVariant)
                                            )
                                        )
                                        .border(1.dp, AppColors.accent.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Y", color = AppColors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "You",
                                        color = AppColors.text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "reacted with ${reaction.emoji}",
                                        color = AppColors.text.copy(alpha = 0.45f),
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
                                        color = AppColors.text.copy(alpha = 0.05f),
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
                                            .background(AppColors.text.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            username.take(1).uppercase(),
                                            color = AppColors.text.copy(alpha = 0.7f),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            username,
                                            color = AppColors.text,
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
                                    color = AppColors.text.copy(alpha = 0.05f),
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
                                        .background(AppColors.text.copy(alpha = 0.08f))
                                        .border(0.5.dp, AppColors.text.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "+$othersCount",
                                        color = AppColors.text.copy(alpha = 0.70f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "$othersCount other${if (othersCount == 1) "" else "s"}",
                                        color = AppColors.text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "also reacted",
                                        color = AppColors.text.copy(alpha = 0.45f),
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
                                    color = AppColors.text.copy(alpha = 0.35f),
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
                        .background(AppColors.surfaceVariant.copy(alpha = 0.95f))
                        .border(0.5.dp, AppColors.text.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Done",
                        color = AppColors.text.copy(alpha = 0.80f),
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
                        AppColors.surfaceVariant.copy(alpha = 0.95f),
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
                        parent.metadata.anime != null -> parent.metadata.anime.title
                        else -> "Message"
                    }
                },
                color = AppColors.text.copy(alpha = 0.55f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Cancel reply",
                tint = AppColors.text.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun NewMessagesDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0xFFEF4444).copy(alpha = 0.60f))
                    )
                ),
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFEF4444).copy(alpha = 0.18f))
                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 2.dp),
        ) {
            Text(
                "NEW MESSAGES",
                color = Color(0xFFFCA5A5),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
            )
        }
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFEF4444).copy(alpha = 0.60f), Color.Transparent)
                    )
                ),
        )
    }
}

/** Shimmer skeleton row shown while chat messages are loading — avoids a plain spinner. */
@Composable
private fun ChatShimmerRow(isRight: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer-alpha",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        horizontalArrangement = if (isRight) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isRight) {
            // Avatar placeholder
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AppColors.text.copy(alpha = shimmerAlpha))
            )
            Spacer(Modifier.width(8.dp))
        }
        Column(
            modifier = Modifier.widthIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
        ) {
            if (!isRight) {
                // Username placeholder
                Box(
                    Modifier
                        .width(80.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(AppColors.text.copy(alpha = shimmerAlpha))
                )
            }
            // Bubble placeholder
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(ChatBubbleRadius))
                    .background(AppColors.text.copy(alpha = shimmerAlpha))
            )
        }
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
                else AppColors.surfaceVariant.copy(alpha = 0.90f)
            )
            .border(
                1.dp,
                if (unreadCount > 0) AppColors.accent.copy(alpha = 0.65f) else AppColors.text.copy(alpha = 0.16f),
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
                tint = if (unreadCount > 0) AppColors.onAccent else AppColors.text.copy(alpha = 0.92f),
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
            .mizukiGlass(pillShape)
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
                if (hovered) AppColors.text.copy(alpha = 0.12f)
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
            tint = if (hovered) AppColors.text else AppColors.text.copy(alpha = 0.72f),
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
            .background(AppColors.surfaceVariant.copy(alpha = 0.93f))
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
                color = AppColors.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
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
            .mizukiGlass(RoundedCornerShape(16.dp))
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
                color = AppColors.text.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Text(
                formatChatImageBytes(pick.sizeBytes),
                color = AppColors.text.copy(alpha = 0.4f),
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
                tint = AppColors.text.copy(alpha = 0.5f),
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
    if (chatAttachmentIsVideo(image)) {
        Box(
            Modifier
                .widthIn(max = 352.dp)
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
        ) {
            ProfileVideoPoster(
                url = image.url,
                contentDescription = image.fileName ?: "Chat video",
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        return
    }
    AsyncImage(
        model = image.url,
        contentDescription = image.fileName ?: "Chat image",
        modifier = Modifier
            .widthIn(max = 352.dp)
            .heightIn(min = 112.dp, max = 260.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, AppColors.text.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(3.dp),
        contentScale = ContentScale.Crop,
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
    val isVideo = chatAttachmentIsVideo(image)
    val mediaName = image.fileName?.takeIf { it.isNotBlank() } ?: if (isVideo) "Video" else "Image"

    PlatformBackHandler(onBack = onDismiss)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
                .mizukiGlass(RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(if (isVideo) "Video" else "Image", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    mediaName,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isVideo) {
                ProfileVideoAvatar(
                    url = image.url,
                    contentDescription = mediaName,
                    muted = false,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AsyncImage(
                    model = image.url,
                    contentDescription = mediaName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 28.dp, top = 12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White)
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
                                "$safeName-${kotlin.time.Clock.System.now().toEpochMilliseconds()}.$extension"
                            val dir = com.r3ap3redit.anisurgex.utils.getDownloadsDirectory()
                            val folder = if (isVideo) "$dir/Videos" else "$dir/Images"
                            com.r3ap3redit.anisurgex.platform.KmpFileSystem.createDirectories(folder)
                            com.r3ap3redit.anisurgex.platform.KmpFileSystem.write(
                                "$folder/$fileName",
                                bytes,
                            )
                            saveMessage = "Saved to $folder"
                        } catch (e: Exception) {
                            e.printStackTrace()
                            saveMessage = if (isVideo) "Failed to save video" else "Failed to save image"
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
                    color = Color.Black,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    Icons.Default.Download,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = saveMessage ?: if (isVideo) "Save Video" else "Save Image",
                color = Color.Black,
                fontSize = 14.sp,
            )
        }
    }
}

private fun chatAttachmentIsVideo(image: ChatImageAttachment): Boolean {
    return com.r3ap3redit.anisurgex.platform.isProfileVideoMime(image.mimeType) ||
        image.url.endsWith(".webm", true) ||
        image.url.endsWith(".mp4", true)
}

private fun formatChatImageBytes(bytes: Long): String =
    if (bytes >= 1024 * 1024) {
        "${(bytes / (1024f * 1024f)).let { kotlin.math.round(it * 10) / 10 }} MB"
    } else {
        "${(bytes / 1024f).let { kotlin.math.round(it).toInt().coerceAtLeast(1) }} KB"
    }





/** Consecutive-message grouping window — same sender within this gap collapses into one block. */
private const val CHAT_GROUPING_WINDOW_MS = 5 * 60 * 1000L

/**
 * True when the message at [index] should collapse its avatar/header because it's a direct
 * continuation of the previous row: same sender, no reply quote of its own (a reply always
 * gets its own header for context), and sent within [CHAT_GROUPING_WINDOW_MS] of the prior message.
 */
private fun isGroupedWithPrevious(messages: List<ChatMessage>, index: Int): Boolean {
    val current = messages.getOrNull(index) ?: return false
    val previous = messages.getOrNull(index - 1) ?: return false
    if (current.userId.isBlank() || current.userId != previous.userId) return false
    if (current.replyTo != null) return false
    val currentAt = runCatching { Instant.parse(current.createdAt) }.getOrNull() ?: return false
    val previousAt = runCatching { Instant.parse(previous.createdAt) }.getOrNull() ?: return false
    return (currentAt - previousAt).inWholeMilliseconds in 0..CHAT_GROUPING_WINDOW_MS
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
        val now = kotlin.time.Clock.System.now().toLocalDateTime(localZone)

        val hour = localDt.hour.toString().padStart(2, '0')
        val minute = localDt.minute.toString().padStart(2, '0')
        val time = "$hour:$minute"

        if (localDt.date == now.date) {
            time
        } else {
            val day = localDt.day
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
            color = AppColors.text.copy(alpha = 0.7f),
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
            color = AppColors.text.copy(alpha = 0.55f),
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
    SlashCommand("/roll", "/roll", "Roll a number from 1 to 100"),
    SlashCommand("/donate", "/donate", "Support the project"),
)

private fun shouldShowCommandSuggestion(draft: String): Boolean {
    val trimmed = draft.trim()
    if (trimmed.equals("/", ignoreCase = true)) return true
    if (!trimmed.startsWith("/")) return false
    if (trimmed.contains(" ")) return false
    return SLASH_COMMANDS.any { it.trigger.startsWith(trimmed, ignoreCase = true) }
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
                    .background(AppColors.text.copy(alpha = 0.04f))
                    .clickable { onCommand(cmd.trigger.removePrefix("/")) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    cmd.label,
                    color = ChatBrand,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    cmd.description,
                    color = AppColors.text.copy(alpha = 0.4f),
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
            Row(
                modifier = Modifier
                    .widthIn(max = 352.dp)
                    .fillMaxWidth()
                    .mizukiGlass(RoundedCornerShape(14.dp))
                    .clickable { onActionClick(action.deeplink) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    action.label,
                    color = AppColors.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppColors.text.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun markdownText(
    raw: String,
    knownStaff: Set<String> = emptySet(),
    revealSpoilers: Boolean = false,
): AnnotatedString {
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
        appendMarkdownInline(normalized, knownStaff, revealSpoilers)
    }
}

private fun AnnotatedString.Builder.appendMarkdownInline(
    text: String,
    knownStaff: Set<String> = emptySet(),
    revealSpoilers: Boolean = false,
) {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("||", i) -> {
                val end = text.indexOf("||", startIndex = i + 2)
                if (end > i + 2) {
                    val start = length
                    append(text.substring(i + 2, end))
                    addStyle(
                        SpanStyle(
                            color = if (revealSpoilers) AppColors.text else AppColors.surfaceVariant,
                            background = if (revealSpoilers) AppColors.text.copy(alpha = 0.14f) else AppColors.surfaceVariant,
                        ),
                        start,
                        length,
                    )
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }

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
            .widthIn(max = 352.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .mizukiGlass(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier
                .width(52.dp)
                .height(74.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, AppColors.text.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                .background(AppColors.text.copy(alpha = 0.08f)),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                anime.title.ifBlank { "Anime" },
                color = AppColors.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            chatAnimeMetaLine(anime)?.let {
                Text(
                    it,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.text)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "▶ Watch Episode",
                    color = Color.Black,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.2.sp,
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
    val accent = Color(0xFF8B9CF8)

    Row(
        modifier = Modifier
            .widthIn(max = 352.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .mizukiGlass(RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Icon area
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706))))
                .border(1.dp, AppColors.text.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (!ext.iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ext.iconUrl,
                    contentDescription = ext.name,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text("AP", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
        }

        Column(Modifier.weight(1f)) {
            Text(
                ext.name.ifBlank { if (isRepo) "Extension Repository" else "Extension" },
                color = AppColors.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                (if (isRepo) "Repository" else "Extension") + (ext.version?.let { " · v$it" } ?: ""),
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                maxLines = 1,
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF8B9CF8).copy(alpha = 0.20f))
                .border(1.dp, Color(0xFF8B9CF8).copy(alpha = 0.50f), RoundedCornerShape(999.dp))
                .clickable(onClick = onInstallClick)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (isRepo) "Add Repo" else "Install",
                color = Color(0xFF8B9CF8),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
            )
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
    val compact = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp() < 600.dp
    }
    Dialog(
        onDismissRequest = { focusManager.safeClearFocus(force = true); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { focusManager.safeClearFocus(force = true); onDismiss() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .clip(shape)
                    .mizukiGlass(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .padding(horizontal = if (compact) 16.dp else 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(4.dp)
                        .clip(CircleShape).background(AppColors.text.copy(alpha = 0.24f)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Anime cards", color = AppColors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("Search and share a card in #global-lounge", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .mizukiGlass(CircleShape)
                            .clickable { focusManager.safeClearFocus(force = true); onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close anime picker",
                            tint = AppColors.text,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(1.dp, ChatHairline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Search, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(color = AppColors.text, fontSize = 14.sp),
                        cursorBrush = SolidColor(ChatBrand),
                        decorationBox = { inner ->
                            if (query.isBlank()) Text("Search anime title…", color = Color(0xFF94A3B8), fontSize = 14.sp)
                            inner()
                        },
                    )
                }
                if (error != null) Text(error, color = AppColors.error, fontSize = 12.sp)
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    when {
                        isLoading -> CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center), color = AppColors.text, strokeWidth = 2.dp,
                        )
                        results.isEmpty() -> Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Movie, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(28.dp))
                            Text(if (query.isBlank()) "Start typing to find an anime" else "No anime found", color = Color(0xFF94A3B8))
                        }
                        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(results, key = { it.animeId }) { anime ->
                                AnimePickerResultRow(anime = anime, onClick = { onSelect(anime) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimePickerResultRow(
    anime: AnimeItem,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.surface.copy(alpha = 0.79f))
            .border(1.dp, ChatHairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = anime.imageUrl,
            contentDescription = anime.displayTitle,
            modifier = Modifier
                .width(64.dp)
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.text.copy(alpha = 0.08f)),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                anime.displayTitle.ifBlank { anime.animeId },
                color = AppColors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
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
                    color = AppColors.text.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            val description = plainChatDescription(anime.description)
            if (description.isNotBlank()) {
                Text(
                    description,
                    color = AppColors.text.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(AppColors.text)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Share", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    reports: List<ChatReportEntry> = emptyList(),
    reportsLoading: Boolean = false,
    onLoadReports: () -> Unit = {},
    onResolveReport: (String) -> Unit = {},
    onDismissReport: (String) -> Unit = {},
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
        if (selectedTab == 3) onLoadReports()
    }

    val sheetBg = AppColors.surface
    val cardBg = AppColors.surfaceVariant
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
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isDesktopPlatform) Modifier else Modifier.navigationBarsPadding()
                    )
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
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(sheetBg)
                        .border(
                            0.5.dp,
                            AppColors.text.copy(alpha = 0.10f),
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 10.dp)
                            .width(36.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(AppColors.text.copy(alpha = 0.18f)),
                    )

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
                                            listOf(gold.copy(alpha = 0.22f), AppColors.surfaceVariant)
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
                                    color = AppColors.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                )
                                Text(
                                    "Chat moderation",
                                    color = AppColors.text.copy(alpha = 0.38f),
                                    fontSize = 12.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.text.copy(alpha = 0.08f))
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = AppColors.text.copy(alpha = 0.55f),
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
                                    color = AppColors.text.copy(alpha = 0.90f),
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
                            listOf("Room" to 0, "Users" to 1, "Restrictions" to 2, "Reports" to 3).forEach { (label, idx) ->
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
                                        color = if (sel) AppColors.text else AppColors.text.copy(alpha = 0.45f),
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
                                        color = AppColors.text.copy(alpha = 0.35f),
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
                                                        else AppColors.text.copy(alpha = 0.08f),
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
                                                    color = if (sel) accent else AppColors.text.copy(alpha = 0.70f),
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
                                        color = AppColors.text.copy(alpha = 0.35f),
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
                                            .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(12.dp)),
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
                                                color = AppColors.text,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = purgeCountText,
                                                onValueChange = { purgeCountText = it.filter { c -> c.isDigit() }.take(3) },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = AppColors.text.copy(alpha = 0.50f),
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
                                                            color = AppColors.text.copy(alpha = 0.25f),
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
                                        color = AppColors.text.copy(alpha = 0.35f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                    BasicTextField(
                                        value = announcementText,
                                        onValueChange = { announcementText = it },
                                        textStyle = TextStyle(
                                            color = AppColors.text,
                                            fontSize = 15.sp,
                                            letterSpacing = (-0.2).sp,
                                        ),
                                        cursorBrush = SolidColor(accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(cardBg)
                                            .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 18.dp, vertical = 14.dp)
                                            .heightIn(min = 72.dp),
                                        decorationBox = { inner ->
                                            if (announcementText.isEmpty()) {
                                                Text(
                                                    "Announcement text…",
                                                    color = AppColors.text.copy(alpha = 0.28f),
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
                                        color = AppColors.text.copy(alpha = 0.35f),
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
                                            .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(16.dp)),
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
                                                color = AppColors.text,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = targetUsername,
                                                onValueChange = { targetUsername = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = AppColors.text.copy(alpha = 0.50f),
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
                                                            color = AppColors.text.copy(alpha = 0.25f),
                                                            fontSize = 17.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                        HorizontalDivider(
                                            color = AppColors.text.copy(alpha = 0.05f),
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
                                                color = AppColors.text,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = modReason,
                                                onValueChange = { modReason = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = AppColors.text.copy(alpha = 0.50f),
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
                                                            color = AppColors.text.copy(alpha = 0.25f),
                                                            fontSize = 17.sp,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                        HorizontalDivider(
                                            color = AppColors.text.copy(alpha = 0.05f),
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
                                                color = AppColors.text,
                                                fontSize = 17.sp,
                                                letterSpacing = (-0.3).sp,
                                            )
                                            BasicTextField(
                                                value = timeoutDurationText,
                                                onValueChange = { timeoutDurationText = it.filter { c -> c.isDigit() }.take(4) },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = AppColors.text.copy(alpha = 0.50f),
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
                                                            color = AppColors.text.copy(alpha = 0.25f),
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

                            2 -> {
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
                                            color = AppColors.text.copy(alpha = 0.35f),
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
                                                    .background(AppColors.text.copy(alpha = 0.06f))
                                                    .clickable(onClick = onLoadModeration),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Default.Refresh,
                                                    contentDescription = "Refresh",
                                                    tint = AppColors.text.copy(alpha = 0.50f),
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
                                                .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                                                .padding(vertical = 28.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "No active restrictions",
                                                color = AppColors.text.copy(alpha = 0.30f),
                                                fontSize = 15.sp,
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cardBg)
                                                .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(16.dp)),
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
                                                        color = AppColors.text.copy(alpha = 0.05f),
                                                        thickness = 0.5.dp,
                                                        modifier = Modifier.padding(start = 18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Reports tab — member-filed reports, previously nowhere to review them at all.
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
                                            "OPEN REPORTS",
                                            color = AppColors.text.copy(alpha = 0.35f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (reportsLoading) {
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
                                                    .background(AppColors.text.copy(alpha = 0.06f))
                                                    .clickable(onClick = onLoadReports),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Default.Refresh,
                                                    contentDescription = "Refresh",
                                                    tint = AppColors.text.copy(alpha = 0.50f),
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (reports.isEmpty() && !reportsLoading) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cardBg)
                                                .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                                                .padding(vertical = 28.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "No open reports",
                                                color = AppColors.text.copy(alpha = 0.30f),
                                                fontSize = 15.sp,
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cardBg)
                                                .border(0.5.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(16.dp)),
                                        ) {
                                            reports.forEachIndexed { i, report ->
                                                ChatReportRow(
                                                    report = report,
                                                    danger = danger,
                                                    accent = accent,
                                                    onResolve = { onResolveReport(report.id) },
                                                    onDismiss = { onDismissReport(report.id) },
                                                )
                                                if (i < reports.lastIndex) {
                                                    HorizontalDivider(
                                                        color = AppColors.text.copy(alpha = 0.05f),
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
private fun ChatReportRow(
    report: ChatReportEntry,
    danger: Color,
    accent: Color,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "@${report.reportedUsername ?: "user"}",
                color = AppColors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "reported by @${report.reporterUsername}",
                color = AppColors.text.copy(alpha = 0.4f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            report.messageBody.ifBlank { "(no text — image/sticker/card)" },
            color = AppColors.text.copy(alpha = 0.7f),
            fontSize = 12.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (report.reason.isNotBlank()) {
            Text(
                "Reason: ${report.reason}",
                color = Color(0xFFFF9F0A),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .clickable(onClick = onResolve)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("Resolve", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.text.copy(alpha = 0.06f))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("Dismiss", color = AppColors.text.copy(alpha = 0.65f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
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
                color = AppColors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = buildString {
                append(if (isBan) "Banned" else "Timed out")
                if (!isBan && entry.until != null) {
                    val mins = ((entry.until - kotlin.time.Clock.System.now().toEpochMilliseconds()) / 60000).toInt()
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
