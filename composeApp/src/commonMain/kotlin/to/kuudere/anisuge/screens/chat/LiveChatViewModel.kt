package com.r3ap3redit.anisurgex.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import com.r3ap3redit.anisurgex.data.models.ChatLiveEvent
import com.r3ap3redit.anisurgex.data.models.ChatModerationEntry
import com.r3ap3redit.anisurgex.data.models.ChatAnimeCard
import com.r3ap3redit.anisurgex.data.models.ChatImageAttachment
import com.r3ap3redit.anisurgex.data.models.ChatMemberProfile
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.ChatMessageMetadata
import com.r3ap3redit.anisurgex.data.models.ChatReadReceipt
import com.r3ap3redit.anisurgex.data.models.ChatReaction
import com.r3ap3redit.anisurgex.data.models.ChatReactionCount
import com.r3ap3redit.anisurgex.data.models.ChatReplyTo
import com.r3ap3redit.anisurgex.data.models.ChatTypingUser
import com.r3ap3redit.anisurgex.data.models.ChatPinnedMessage
import com.r3ap3redit.anisurgex.data.models.ChatOnlineMember
import com.r3ap3redit.anisurgex.data.models.ChatReportEntry
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.data.models.UserProfile
import com.r3ap3redit.anisurgex.data.services.AuthService
import com.r3ap3redit.anisurgex.data.services.ChatService
import com.r3ap3redit.anisurgex.data.services.SearchService
import com.r3ap3redit.anisurgex.data.services.StickerService
import com.r3ap3redit.anisurgex.data.services.toSticker
import com.r3ap3redit.anisurgex.screens.settings.LevelUpTrigger
import com.r3ap3redit.anisurgex.platform.openUrl
import com.r3ap3redit.anisurgex.platform.postLocalChatNotification
import com.r3ap3redit.anisurgex.navigation.Screen
import com.r3ap3redit.anisurgex.platform.CHAT_IMAGE_MAX_BYTES
import com.r3ap3redit.anisurgex.platform.ChatImagePick
import com.r3ap3redit.anisurgex.ui.ChatFramePrefetch
import com.r3ap3redit.anisurgex.AppComponent

enum class LiveChatConnectionState {
    Connecting,
    Connected,
    Disconnected,
    Error,
}

data class LiveChatUiState(
    val isLoading: Boolean = true,
    val needsAuth: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val isSending: Boolean = false,
    val onlineCount: Int = 0,
    val roomName: String = Screen.LiveChat.displayName,
    val connectionState: LiveChatConnectionState = LiveChatConnectionState.Connecting,
    val error: String? = null,
    /** Community chat wallpaper preset (`default` / gradients / `custom`). */
    val wallpaperPreset: String = "default",
    /** Custom image URL when [wallpaperPreset] is `custom` (premium). */
    val wallpaperUrl: String? = null,
    val wallpaperSaving: Boolean = false,
    val wallpaperNotice: String? = null,
    val currentUserId: String? = null,
    val currentUserAvatar: String? = null,
    val currentUserFrameUrl: String? = null,
    val currentUserOuterFrameUrl: String? = null,
    val currentUsername: String? = null,
    /** Local profile fields used to paint own-message name row / badges when WS payload is thin. */
    val currentUserLevel: Int = 1,
    val currentUserRankTitle: String? = null,
    val currentUserRankTier: String? = null,
    val hasMoreOlder: Boolean = false,
    val hasMoreNewer: Boolean = false,
    val isLoadingOlder: Boolean = false,
    val isLoadingNewer: Boolean = false,
    val selectedMember: ChatMemberProfile? = null,
    val animePickerOpen: Boolean = false,
    val animePickerQuery: String = "",
    val animePickerResults: List<AnimeItem> = emptyList(),
    val animePickerLoading: Boolean = false,
    val animePickerError: String? = null,
    val cooldownSecondsLeft: Int = 0,
    /** Messages from other users received while the chat screen was not open. */
    val unreadCount: Int = 0,
    val isCurrentUserStaff: Boolean = false,
    val isCurrentUserDev: Boolean = false,
    /** Level ≥ 10 (from BFF) or staff — unlocks chat image attach. */
    val canSendChatImages: Boolean = false,
    val stickers: List<Sticker> = emptyList(),
    val stickerCoins: Int = 0,
    val isPremium: Boolean = false,
    val isLoadingStickers: Boolean = false,
    val stickerError: String? = null,
    val purchasingStickerId: String? = null,
    val pendingImage: ChatImagePick? = null,
    val isPreparingVideo: Boolean = false,
    val typingUsers: List<ChatTypingUser> = emptyList(),
    val readReceipts: List<ChatReadReceipt> = emptyList(),
    val pinnedMessage: ChatPinnedMessage? = null,
    val dismissedPinId: String? = null,
    /** Message the user is composing a reply to. */
    val replyingTo: ChatMessage? = null,
    /** Deep-link / notification target to scroll+highlight once history is ready. */
    val highlightMessageId: String? = null,
    /** Monotonic id for [highlightMessageId] so stale targets are not reused on reopen. */
    val highlightRequestId: Int = 0,
    /**
     * Bumped when history is ready for a normal "open at latest" landing.
     * Chat UI keys scroll-to-bottom on this so reopen after leave always re-jumps
     * (not only when the newest message id changes).
     */
    val openSeq: Int = 0,
    /** First message id the user has not scrolled past yet (resume point). */
    val firstUnreadMessageId: String? = null,
    /** Persisted last-seen id (for "New messages" divider). */
    val lastSeenMessageId: String? = null,
    /** List of unread message IDs where the user was mentioned or @staff was tagged. */
    val unreadMentionIds: List<String> = emptyList(),
    /** Set of known staff usernames in lowercase for auto-staff tag matching. */
    val knownStaffUsernames: Set<String> = emptySet(),
    /** Active room slowmode in seconds (0 = off). Broadcast by staff. */
    val slowmodeSeconds: Int = 0,
    /** Current staff announcement banner text (null = none). */
    val staffAnnouncement: String? = null,
    /** Transient staff-action confirmation shown in the admin sheet. */
    val moderationNotice: String? = null,
    /** Active bans / timeouts for the staff moderation list. */
    val moderationEntries: List<ChatModerationEntry> = emptyList(),
    val moderationListLoading: Boolean = false,
    /** Currently-connected room members, for the online-members roster sheet. */
    val onlineMembers: List<ChatOnlineMember> = emptyList(),
    val onlineMembersOpen: Boolean = false,
    val isLoadingOnlineMembers: Boolean = false,
    /** External user ids the local user has blocked — client-local only, no backend concept of blocking. */
    val blockedUserIds: Set<String> = emptySet(),
    /** Transient confirmation/error after filing a report. */
    val reportNotice: String? = null,
    /** Staff: open member reports shown in the admin sheet's Reports tab. */
    val staffReports: List<ChatReportEntry> = emptyList(),
    val staffReportsLoading: Boolean = false,
) {
    /** True while the live WebSocket is down and we're actively retrying — drives the connection banner. */
    val isReconnecting: Boolean
        get() = !isLoading && !needsAuth &&
            (connectionState == LiveChatConnectionState.Disconnected || connectionState == LiveChatConnectionState.Error)
}

/**
 * Community Chat state machine.
 *
 * Organized into clearly-scoped regions:
 *  - Bootstrap/lifecycle (cold start, resume, screen visibility, background unread watch)
 *  - Connection (WS connect + capped-exponential-backoff reconnect — see [ChatConnectionManager])
 *  - Sending (one funnel per content type through [performSend])
 *  - Live event reducer (WS events → state, via [applyLiveEvent] dispatching to `reduce*` functions)
 *  - Reactions / replies / pagination / read-receipts / moderation / member profile / wallpaper
 *
 * Hard constraint: every network call below goes through the unchanged [ChatService] contract
 * (same REST endpoints/params, same WS envelope parsing) — only the internal orchestration here
 * is new.
 */
class LiveChatViewModel(
    private val chatService: ChatService,
    private val authService: AuthService,
    private val searchService: SearchService,
    private val stickerService: StickerService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LiveChatUiState())
    val uiState: StateFlow<LiveChatUiState> = _uiState.asStateFlow()

    // ─────────────────────────────────────────── internal job/flag bookkeeping ───────────────────────────────────────────
    private var wsJob: Job? = null
    private var loadOlderJob: Job? = null
    private var reconnectJob: Job? = null
    private var animeSearchJob: Job? = null
    private var memberProfileJob: Job? = null
    private var cooldownJob: Job? = null
    private var backgroundJob: Job? = null
    private var backgroundAssetsJob: Job? = null
    private var typingStopJob: Job? = null
    private var stickersLoadJob: Job? = null

    private var screenActive = false
    private var hasInitialized = false
    private var lastSentAtMs: Long = 0L
    private var isCurrentUserPremium: Boolean = false
    private var isCurrentUserStaff: Boolean = false
    private var lastTypingSentMs: Long = 0L
    private var isTyping: Boolean = false
    private var stickersLoadedAtMs: Long = 0L
    private var localMessageSeq: Long = 0L
    private var lastConsumedHighlightRequestId: Int = 0
    private val stickersRefreshWindowMs = 60_000L
    private val sentReadReceipts = mutableSetOf<String>()
    private val connection = ChatConnectionManager()

    init {
        viewModelScope.launch {
            authService.authState.collect { result ->
                if (result is SessionCheckResult.Valid) applyCurrentUserProfile(result.user)
            }
        }
        viewModelScope.launch {
            AppComponent.settingsStore.chatWallpaperPresetFlow.collect { preset ->
                _uiState.update { it.copy(wallpaperPreset = preset) }
            }
        }
        viewModelScope.launch {
            AppComponent.settingsStore.chatWallpaperUrlFlow.collect { url ->
                _uiState.update { it.copy(wallpaperUrl = url.takeIf { u -> u.isNotBlank() }) }
            }
        }
        viewModelScope.launch {
            AppComponent.settingsStore.chatBlockedUserIdsFlow.collect { ids ->
                _uiState.update { it.copy(blockedUserIds = ids) }
            }
        }
    }

    // ══════════════════════════════════════════════ Lifecycle / bootstrap ══════════════════════════════════════════════

    /** Called when the chat screen enters composition (including return from back stack). */
    fun onScreenVisible() {
        screenActive = true
        loadStickers()
        if (_uiState.value.unreadCount != 0) _uiState.update { it.copy(unreadCount = 0) }
        backgroundJob?.cancel()
        backgroundJob = null
        viewModelScope.launch {
            runCatching {
                val settings = AppComponent.settingsStore
                AppComponent.notificationService.ensureRegisteredOnAppOpen(
                    enabled = settings.notificationsEnabledFlow.first(),
                    newEpisodes = settings.notificationsNewEpisodeFlow.first(),
                    reminderMinutes = settings.notificationReminderMinutesFlow.first(),
                    force = true,
                )
            }
        }
        // Only a *fresh* deep-link/pin highlight owns the open path. Stale ids (already scrolled
        // once, or left mid-flash) must not reload mid-history.
        val freshHighlight = hasFreshHighlight()
        if (!freshHighlight && _uiState.value.highlightMessageId != null) {
            _uiState.update { it.copy(highlightMessageId = null) }
        }
        if (!hasInitialized || _uiState.value.needsAuth || freshHighlight) {
            start()
        } else {
            val state = _uiState.value
            val hasUnreadAnchor = state.unreadCount > 0 ||
                !state.firstUnreadMessageId.isNullOrBlank() ||
                !state.lastSeenMessageId.isNullOrBlank()
            resumeSession(forceLatest = !hasUnreadAnchor)
        }
    }

    /**
     * Called when leaving the chat screen. We keep a lightweight background WebSocket alive so the
     * unread badge keeps counting messages from others; the foreground WS is torn down so the chat
     * screen reconnects cleanly on return.
     */
    fun onScreenHidden() {
        screenActive = false
        connection.stop()
        loadOlderJob?.cancel()
        loadOlderJob = null
        val reqAtHide = _uiState.value.highlightRequestId
        val hadHighlight = !_uiState.value.highlightMessageId.isNullOrBlank()
        _uiState.update { state ->
            // Discard the highlight we left with, but do not clobber a newer request
            // (notification can arrive in the same frame as dispose → navigate).
            val clearStale = hadHighlight &&
                state.highlightRequestId == reqAtHide &&
                !state.highlightMessageId.isNullOrBlank()
            if (clearStale) lastConsumedHighlightRequestId = reqAtHide
            state.copy(
                highlightMessageId = if (clearStale) null else state.highlightMessageId,
                isLoadingOlder = false,
                isLoadingNewer = false,
                hasMoreNewer = false,
            )
        }
        if (hasInitialized && !_uiState.value.needsAuth) startBackgroundUnreadWatch()
    }

    fun start() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    connectionState = LiveChatConnectionState.Connecting,
                    messages = emptyList(),
                    hasMoreOlder = false,
                    hasMoreNewer = false,
                )
            }

            if (!ensureAuthenticated()) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        needsAuth = true,
                        connectionState = LiveChatConnectionState.Disconnected,
                    )
                }
                return@launch
            }

            val room = chatService.fetchRoom()
            val targetId = _uiState.value.highlightMessageId
            val context = targetId?.let { chatService.fetchMessageContext(it) }
            val history = if (targetId == null) chatService.fetchHistory(limit = 50) else null
            val initialMessages = (context?.messages ?: history?.messages.orEmpty())
                .distinctBy { it.id }
                .map { enrichOwnMessage(it, _uiState.value) }
            prefetchChatFrames(initialMessages)
            detectStaffStatus(initialMessages)

            _uiState.update {
                val landingLatest = targetId == null
                it.copy(
                    isLoading = false,
                    roomName = room?.name ?: Screen.LiveChat.displayName,
                    onlineCount = room?.onlineCount ?: 0,
                    slowmodeSeconds = room?.slowmode ?: it.slowmodeSeconds,
                    staffAnnouncement = room?.announcement?.takeIf { a -> a.isNotBlank() } ?: it.staffAnnouncement,
                    pinnedMessage = room?.pinned,
                    messages = initialMessages,
                    hasMoreOlder = context?.hasMoreOlder ?: (history?.hasMore == true),
                    hasMoreNewer = context?.hasMoreNewer == true,
                    error = when {
                        targetId != null && context == null -> "That chat message is no longer available."
                        targetId == null && history == null -> "Could not load chat history. Pull to refresh after the server is updated."
                        else -> null
                    },
                    highlightMessageId = if (targetId != null && context == null) null else it.highlightMessageId,
                    openSeq = if (landingLatest) it.openSeq + 1 else it.openSeq,
                )
            }
            if (targetId == null) applyUnreadResume(initialMessages)

            hasInitialized = true
            connection.start()
        }
    }

    fun refresh() {
        connection.stop()
        loadOlderJob?.cancel()
        memberProfileJob?.cancel()
        start()
    }

    private fun resumeSession(forceLatest: Boolean = false) {
        viewModelScope.launch {
            connection.cancelPendingReconnect()
            loadOlderJob?.cancel()
            loadOlderJob = null
            _uiState.update {
                it.copy(
                    error = null,
                    connectionState = LiveChatConnectionState.Connecting,
                    isLoadingOlder = false,
                    isLoadingNewer = false,
                )
            }
            if (!ensureAuthenticated()) {
                _uiState.update {
                    it.copy(needsAuth = true, connectionState = LiveChatConnectionState.Disconnected)
                }
                return@launch
            }
            // If a fresh deep-link arrived mid-resume, hand off to full start with context.
            if (hasFreshHighlight()) {
                start()
                return@launch
            }
            refreshRoomAndHistory(forceLatest = forceLatest)
            connection.start()
        }
    }

    /**
     * @param forceLatest When true (normal chat open), replace with the newest page so we never
     * stay stuck on a deep-link mid-history window or a stale partial list.
     */
    private suspend fun refreshRoomAndHistory(forceLatest: Boolean = false) {
        val room = chatService.fetchRoom()
        val history = chatService.fetchHistory(limit = 50)
        _uiState.update { state ->
            val merged = when {
                history == null -> state.messages
                forceLatest -> {
                    // Prefer server's latest page; keep only live WS rows newer than that page.
                    val newestHistory = history.messages.maxOfOrNull { it.createdAt }.orEmpty()
                    val liveTail = state.messages.filter { m ->
                        newestHistory.isNotBlank() && m.createdAt > newestHistory
                    }
                    mergeMessages(history.messages, liveTail)
                }
                else -> mergeMessages(state.messages, history.messages)
            }
            val enriched = merged.map { enrichOwnMessage(it, state) }
            prefetchChatFrames(enriched)
            detectStaffStatus(enriched)
            state.copy(
                roomName = room?.name ?: state.roomName,
                onlineCount = room?.onlineCount ?: state.onlineCount,
                slowmodeSeconds = room?.slowmode ?: state.slowmodeSeconds,
                staffAnnouncement = room?.announcement?.takeIf { a -> a.isNotBlank() } ?: state.staffAnnouncement,
                pinnedMessage = room?.pinned ?: state.pinnedMessage,
                messages = enriched,
                hasMoreOlder = history?.hasMore ?: state.hasMoreOlder,
                hasMoreNewer = if (forceLatest || history != null) false else state.hasMoreNewer,
                openSeq = if (forceLatest) state.openSeq + 1 else state.openSeq,
            )
        }
        if (forceLatest) applyUnreadResume(_uiState.value.messages)
    }

    private suspend fun ensureAuthenticated(): Boolean {
        return when (val auth = authService.checkSession()) {
            is SessionCheckResult.Valid -> {
                applyCurrentUserProfile(auth.user)
                _uiState.update { it.copy(needsAuth = false) }
                true
            }
            else -> false
        }
    }

    /**
     * Keep counting unread messages while the chat screen is closed. Safe to call when signed in;
     * no-op if a background watch is already running, the screen is active, or auth is missing.
     */
    fun startBackgroundUnreadWatch() {
        if (screenActive) return
        if (_uiState.value.needsAuth || _uiState.value.currentUserId == null) return
        if (backgroundJob?.isActive == true) return
        backgroundJob = viewModelScope.launch {
            chatService.connectLive().collect { event ->
                if (event !is ChatLiveEvent.Message) return@collect
                val msg = event.message
                val snap = _uiState.value
                val selfId = snap.currentUserId
                if (selfId != null && msg.userId == selfId) return@collect
                val mention = detectMention(msg.body, snap)
                if (mention.any) trackUnreadMention(msg.id)
                if (!screenActive) {
                    if (mention.any) {
                        postLocalChatNotification(
                            title = if (mention.staff) "${msg.username} tagged @staff" else "${msg.username} mentioned you",
                            body = msg.body.take(120).ifBlank { "New message in Community Chat" },
                            messageId = msg.id,
                            type = "CHAT_MENTION",
                        )
                    }
                    _uiState.update { it.copy(unreadCount = (it.unreadCount + 1).coerceAtMost(99)) }
                }
            }
        }
    }

    /**
     * Bootstraps a background chat connection so the unread badge works even before the chat screen
     * is ever opened. Call when the user is signed in (e.g. from the home screen). No-op when the
     * chat screen is already active or a background watch is running.
     *
     * Note: this intentionally does NOT set [hasInitialized] — that flag controls whether the
     * foreground screen does a full [start] (with history + isLoading handling) vs a lighter
     * [resumeSession]. Marking it here would leave the chat screen stuck on its loading spinner.
     */
    fun ensureBackgroundConnection() {
        if (screenActive) return
        if (backgroundJob?.isActive == true) return
        viewModelScope.launch {
            when (val auth = authService.checkSession()) {
                is SessionCheckResult.Valid -> {
                    applyCurrentUserProfile(auth.user)
                    _uiState.update { it.copy(needsAuth = false) }
                    warmBackgroundAssets()
                    startBackgroundUnreadWatch()
                }
                else -> _uiState.update { it.copy(needsAuth = true) }
            }
        }
    }

    /**
     * Warm the animated assets used by the first chat page while Home is visible.
     * APNG bytes use the persistent AnimatedFrameBytesCache; Coil separately handles
     * normal PFP disk/memory caching when the rows are composed.
     */
    private fun warmBackgroundAssets() {
        if (backgroundAssetsJob?.isActive == true) return
        backgroundAssetsJob = viewModelScope.launch {
            val history = chatService.fetchHistory(limit = 50) ?: return@launch
            prefetchChatFrames(history.messages)
        }
    }

    override fun onCleared() {
        screenActive = false
        connection.stop()
        loadOlderJob?.cancel()
        animeSearchJob?.cancel()
        memberProfileJob?.cancel()
        cooldownJob?.cancel()
        backgroundJob?.cancel()
        super.onCleared()
    }

    // ══════════════════════════════════════════════ Connection manager ══════════════════════════════════════════════

    /**
     * Owns the live WebSocket's lifecycle: connect, and on drop, reconnect. The first retry
     * is almost immediate so an idle 30s close does not leave the room blank. Later retries
     * back off (1.5s → 3s → 6s → 12s → capped at 15s) so a real outage does not hammer the
     * server. Backoff resets on every successful [ChatLiveEvent.Connected].
     */
    private inner class ChatConnectionManager {
        private var attempt = 0
        private val firstDelayMs = 150L
        private val baseDelayMs = 1_500L
        private val maxDelayMs = 15_000L

        fun start() {
            wsJob?.cancel()
            wsJob = viewModelScope.launch {
                chatService.connectLive().collect { event -> applyLiveEvent(event) }
            }
        }

        fun stop() {
            cancelPendingReconnect()
            wsJob?.cancel()
            wsJob = null
        }

        fun cancelPendingReconnect() {
            reconnectJob?.cancel()
            reconnectJob = null
        }

        fun onConnected() {
            attempt = 0
            cancelPendingReconnect()
        }

        fun scheduleReconnect() {
            if (!screenActive || _uiState.value.needsAuth) return
            reconnectJob?.cancel()
            val delayMs = if (attempt == 0) {
                firstDelayMs
            } else {
                (baseDelayMs shl (attempt - 1).coerceAtMost(4)).coerceAtMost(maxDelayMs)
            }
            attempt += 1
            reconnectJob = viewModelScope.launch {
                delay(delayMs)
                if (!screenActive || _uiState.value.needsAuth) return@launch
                if (_uiState.value.connectionState != LiveChatConnectionState.Connected) {
                    _uiState.update { it.copy(connectionState = LiveChatConnectionState.Connecting, error = null) }
                    start()
                }
            }
        }
    }

    // ══════════════════════════════════════════════ Live event reducer ══════════════════════════════════════════════

    private fun applyLiveEvent(event: ChatLiveEvent) {
        when (event) {
            is ChatLiveEvent.Connected -> reduceConnected()
            is ChatLiveEvent.Disconnected -> reduceDisconnected()
            is ChatLiveEvent.Error -> reduceError(event)
            is ChatLiveEvent.Message -> reduceIncomingMessage(event)
            is ChatLiveEvent.Typing -> reduceTyping(event)
            is ChatLiveEvent.ReadReceipt -> reduceReadReceipt(event)
            is ChatLiveEvent.Pinned -> reducePinned(event)
            is ChatLiveEvent.Delete -> reduceDelete(event)
            is ChatLiveEvent.Reaction -> applyReactionUpdate(
                messageId = event.messageId,
                remote = event.reactions,
                toggledEmoji = event.emoji,
                reactorUserId = event.reactorUserId,
                added = event.added,
            )
            is ChatLiveEvent.Slowmode -> reduceSlowmode(event)
            is ChatLiveEvent.Announcement -> reduceAnnouncement(event)
            is ChatLiveEvent.Moderated -> reduceModerated(event)
        }
    }

    private fun reduceConnected() {
        connection.onConnected()
        _uiState.update { it.copy(connectionState = LiveChatConnectionState.Connected, error = null) }
    }

    private fun reduceDisconnected() {
        _uiState.update { it.copy(connectionState = LiveChatConnectionState.Disconnected) }
        connection.scheduleReconnect()
    }

    private fun reduceError(event: ChatLiveEvent.Error) {
        _uiState.update { it.copy(connectionState = LiveChatConnectionState.Error, error = event.message) }
        connection.scheduleReconnect()
    }

    private fun reduceIncomingMessage(event: ChatLiveEvent.Message) {
        val snapshot = _uiState.value
        val senderId = event.message.userId
        val selfId = snapshot.currentUserId
        val updatedTyping = snapshot.typingUsers.filter { it.userId != senderId }

        val incoming = enrichOwnMessage(event.message, snapshot)
        // Prefetch only frames we have not seen — skip own echoes (already cached).
        if (senderId != selfId) prefetchChatFrames(listOf(incoming))
        detectStaffStatus(listOf(incoming))

        _uiState.update { state ->
            val base = if (selfId != null && senderId == selfId) {
                stripOptimisticPlaceholders(state.messages, localId = null, confirmed = incoming)
            } else {
                state.messages
            }
            // Fast append when already at the live tail; avoid full re-sort/re-enrich.
            val merged = if (
                base.isNotEmpty() && base.none { it.id == incoming.id } && incoming.createdAt >= base.last().createdAt
            ) {
                base + incoming
            } else {
                mergeMessages(base, listOf(incoming))
            }
            // Cosmetics remap is O(n) — only when frame/avatar fields present on payload.
            val withCosmetics = if (
                !incoming.avatarFrameUrl.isNullOrBlank() || !incoming.avatarOuterUrl.isNullOrBlank() || !incoming.avatarUrl.isNullOrBlank()
            ) {
                applyLatestUserCosmetics(merged, listOf(incoming))
            } else {
                merged
            }
            state.copy(
                messages = withCosmetics,
                typingUsers = updatedTyping,
                error = null,
                connectionState = LiveChatConnectionState.Connected,
            )
        }

        val isReplyToMe = selfId != null && incoming.replyTo?.userId == selfId
        val mention = detectMention(incoming.body, snapshot)
        if ((isReplyToMe || mention.any) && senderId != selfId) trackUnreadMention(incoming.id)

        // Background / other screens: system notify for tags, pinned posts, and announcements.
        if (!screenActive && selfId != null && senderId != selfId) {
            if (mention.any) {
                postLocalChatNotification(
                    title = if (mention.staff) "${incoming.username} tagged @staff" else "${incoming.username} mentioned you",
                    body = incoming.body.take(120).ifBlank { "New message in Community Chat" },
                    messageId = incoming.id,
                    type = "CHAT_MENTION",
                )
            }
            _uiState.update { it.copy(unreadCount = (it.unreadCount + 1).coerceAtMost(99)) }
        }
    }

    private fun reduceTyping(event: ChatLiveEvent.Typing) {
        val selfId = _uiState.value.currentUserId
        _uiState.update { it.copy(typingUsers = event.users.filter { u -> u.userId != selfId }) }
    }

    private fun reduceReadReceipt(event: ChatLiveEvent.ReadReceipt) {
        _uiState.update { state ->
            val existing = state.readReceipts.toMutableList()
            existing.removeAll { it.messageId == event.receipt.messageId && it.readByUserId == event.receipt.readByUserId }
            existing.add(event.receipt)
            state.copy(readReceipts = existing.takeLast(200))
        }
    }

    private fun reducePinned(event: ChatLiveEvent.Pinned) {
        _uiState.update { it.copy(pinnedMessage = event.pinned) }
        val pinned = event.pinned
        if (!screenActive && pinned != null && pinned.messageId.isNotBlank()) {
            postLocalChatNotification(
                title = "Pinned message",
                body = pinned.body.take(120).ifBlank { "Pinned message in Community Chat" },
                messageId = pinned.messageId,
                type = "CHAT_PINNED",
            )
        }
    }

    private fun reduceDelete(event: ChatLiveEvent.Delete) {
        _uiState.update { state -> state.copy(messages = state.messages.filter { it.id != event.messageId }) }
    }

    private fun reduceSlowmode(event: ChatLiveEvent.Slowmode) {
        _uiState.update { it.copy(slowmodeSeconds = event.seconds.coerceAtLeast(0)) }
    }

    private fun reduceAnnouncement(event: ChatLiveEvent.Announcement) {
        val announcement = event.text?.takeIf { it.isNotBlank() }
        _uiState.update { it.copy(staffAnnouncement = announcement) }
        if (!screenActive && !announcement.isNullOrBlank()) {
            postLocalChatNotification(
                title = "Chat announcement",
                body = announcement.take(140),
                messageId = null,
                type = "CHAT_ANNOUNCEMENT",
            )
        }
    }

    private fun reduceModerated(event: ChatLiveEvent.Moderated) {
        val base = when (event.action) {
            "ban" -> "You have been banned from the chat."
            "timeout" -> {
                val secs = event.until?.let { ((it - Clock.System.now().toEpochMilliseconds()) / 1000).toInt() } ?: 0
                if (secs > 0) "You have been timed out for ${secs}s." else "You have been timed out."
            }
            "unban" -> "Your chat access has been restored."
            else -> null
        }
        val notice = base?.let {
            val reason = event.reason?.takeIf { r -> r.isNotBlank() }
            if (reason != null && event.action != "unban") "$it Reason: $reason" else it
        }
        if (notice != null) _uiState.update { it.copy(error = notice) }
    }

    private data class MentionResult(val user: Boolean, val staff: Boolean) {
        val any: Boolean get() = user || staff
    }

    private fun detectMention(body: String, state: LiveChatUiState): MentionResult {
        val usernameMention = state.currentUsername?.takeIf { it.isNotBlank() }?.let { "@$it" }
        val isUserMention = !usernameMention.isNullOrBlank() && body.contains(usernameMention, ignoreCase = true)
        val isStaffMention = state.isCurrentUserStaff && body.contains("@staff", ignoreCase = true)
        return MentionResult(isUserMention, isStaffMention)
    }

    private fun trackUnreadMention(messageId: String) {
        _uiState.update { s ->
            val next = if (messageId in s.unreadMentionIds) s.unreadMentionIds else s.unreadMentionIds + messageId
            s.copy(unreadMentionIds = next)
        }
    }

    private fun detectStaffStatus(messages: List<ChatMessage>) {
        val newStaff = messages.filter { it.isStaff && it.username.isNotBlank() }
            .map { it.username.lowercase() }
            .toSet()
        val selfId = _uiState.value.currentUserId
        val isSelfStaff = selfId != null && messages.any { it.userId == selfId && (it.isStaff || it.isDev) }
        val isSelfDev = selfId != null && messages.any { it.userId == selfId && it.isDev }
        if (isSelfStaff) isCurrentUserStaff = true
        _uiState.update { state ->
            state.copy(
                isCurrentUserStaff = isCurrentUserStaff || isSelfStaff,
                isCurrentUserDev = state.isCurrentUserDev || isSelfDev,
                knownStaffUsernames = state.knownStaffUsernames + newStaff,
            )
        }
    }

    // ══════════════════════════════════════════════ Profile / cosmetics ══════════════════════════════════════════════

    private fun applyCurrentUserProfile(profile: UserProfile?) {
        isCurrentUserPremium = profile?.isPremium == true
        prefetchChatFrameEntries(
            ChatFramePrefetch.entriesFromProfile(
                frameUrl = profile?.equippedFrameUrl,
                outerFrameUrl = profile?.equippedOuterFrameUrl,
                userId = profile?.effectiveId,
            ),
        )
        // Premium: hydrate wallpaper from account so devices stay in sync.
        if (profile?.isPremium == true) {
            val remotePreset = profile.chatWallpaperPreset?.trim().orEmpty()
            val remoteUrl = profile.chatWallpaperUrl?.trim().orEmpty()
            if (remotePreset.isNotEmpty()) {
                viewModelScope.launch {
                    AppComponent.settingsStore.setChatWallpaper(
                        preset = remotePreset,
                        url = remoteUrl.takeIf { it.isNotEmpty() },
                    )
                }
            }
        }
        _uiState.update { state ->
            val staff = profile?.isStaff == true || profile?.isDev == true
            val dev = profile?.isDev == true
            if (staff) isCurrentUserStaff = true
            // BFF: canSendChatImages when level ≥ 10; staff always allowed (upload route bypass).
            val canImages = staff || profile?.canSendChatImages == true || (profile?.level ?: 0) >= 10
            val next = state.copy(
                currentUserId = profile?.effectiveId,
                currentUserAvatar = profile?.effectiveAvatar,
                currentUserFrameUrl = profile?.equippedFrameUrl,
                currentUserOuterFrameUrl = profile?.equippedOuterFrameUrl,
                currentUsername = profile?.displayName ?: profile?.username,
                currentUserLevel = profile?.level?.takeIf { it > 0 } ?: 1,
                currentUserRankTitle = profile?.rankTitle,
                currentUserRankTier = profile?.rankTier,
                isPremium = profile?.isPremium == true,
                isCurrentUserStaff = staff,
                isCurrentUserDev = dev,
                canSendChatImages = canImages,
            )
            next.copy(messages = next.messages.map { enrichOwnMessage(it, next) })
        }
    }

    private fun enrichOwnMessage(message: ChatMessage, state: LiveChatUiState): ChatMessage {
        val userId = state.currentUserId ?: return message
        if (message.userId != userId) return message
        return message.copy(
            username = message.username.ifBlank { state.currentUsername ?: message.username },
            avatarUrl = message.avatarUrl?.takeIf { it.isNotBlank() } ?: state.currentUserAvatar,
            avatarFrameUrl = state.currentUserFrameUrl ?: message.avatarFrameUrl,
            avatarOuterUrl = state.currentUserOuterFrameUrl ?: message.avatarOuterUrl,
            isPremium = message.isPremium || state.isPremium,
            isStaff = message.isStaff || state.isCurrentUserStaff,
            isDev = message.isDev || state.isCurrentUserDev,
            // Prefer richer of server payload vs local profile (defaults to 1 either side).
            level = maxOf(message.level.coerceAtLeast(1), state.currentUserLevel.coerceAtLeast(1)),
            rankTitle = message.rankTitle ?: state.currentUserRankTitle,
            rankTier = message.rankTier ?: state.currentUserRankTier,
        )
    }

    /**
     * When a user equips a new frame/PFP, BFF puts the live cosmetics on new messages.
     * Copy those onto all on-screen messages from the same user so older bubbles update.
     */
    private fun applyLatestUserCosmetics(messages: List<ChatMessage>, sources: List<ChatMessage>): List<ChatMessage> {
        if (messages.isEmpty() || sources.isEmpty()) return messages
        data class Cosmetics(
            val avatarUrl: String?,
            val avatarFrameUrl: String?,
            val avatarOuterUrl: String?,
            val username: String,
            val createdAt: String,
        )
        val latest = linkedMapOf<String, Cosmetics>()
        for (m in sources) {
            val uid = m.userId.takeIf { it.isNotBlank() } ?: continue
            val prev = latest[uid]
            if (prev == null || m.createdAt >= prev.createdAt) {
                latest[uid] = Cosmetics(m.avatarUrl, m.avatarFrameUrl, m.avatarOuterUrl, m.username, m.createdAt)
            }
        }
        if (latest.isEmpty()) return messages
        return messages.map { m ->
            val c = latest[m.userId] ?: return@map m
            val nextAvatar = c.avatarUrl?.takeIf { it.isNotBlank() } ?: m.avatarUrl
            val nextName = c.username.takeIf { it.isNotBlank() } ?: m.username
            if (m.avatarUrl == nextAvatar && m.avatarFrameUrl == c.avatarFrameUrl && m.avatarOuterUrl == c.avatarOuterUrl && m.username == nextName) {
                m
            } else {
                m.copy(avatarUrl = nextAvatar, avatarFrameUrl = c.avatarFrameUrl, avatarOuterUrl = c.avatarOuterUrl, username = nextName)
            }
        }
    }

    private fun prefetchChatFrames(messages: List<ChatMessage>) {
        if (messages.isEmpty()) return
        viewModelScope.launch { ChatFramePrefetch.prefetch(messages) }
    }

    private fun prefetchChatFrameEntries(entries: List<Pair<String, String?>>) {
        if (entries.isEmpty()) return
        viewModelScope.launch { ChatFramePrefetch.prefetchEntries(entries) }
    }

    // ══════════════════════════════════════════════ Composing / sending ══════════════════════════════════════════════

    fun onDraftChange(value: String) {
        val trimmed = value.trim()
        if (trimmed.equals("/anime", ignoreCase = true)) {
            _uiState.update { it.copy(draft = "", error = null) }
            openAnimePicker()
            return
        }
        _uiState.update { it.copy(draft = value.take(500), error = null) }

        // Typing indicator — send typing_start when user starts typing, throttled to every 3s.
        if (value.isNotBlank()) {
            val now = Clock.System.now().toEpochMilliseconds()
            if (!isTyping || now - lastTypingSentMs > 3_000L) {
                isTyping = true
                lastTypingSentMs = now
                sendWsEvent("{\"type\":\"typing_start\"}")
            }
            typingStopJob?.cancel()
            typingStopJob = viewModelScope.launch {
                delay(2_000L)
                if (isTyping) {
                    isTyping = false
                    sendWsEvent("{\"type\":\"typing_stop\"}")
                }
            }
        } else if (isTyping) {
            isTyping = false
            typingStopJob?.cancel()
            sendWsEvent("{\"type\":\"typing_stop\"}")
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun appendDraftEmoji(emoji: String) {
        if (emoji.isBlank()) return
        onDraftChange((_uiState.value.draft + emoji).take(500))
    }

    fun insertSurgeMention() = insertMention("@surge")
    fun insertStaffMention() = insertMention("@staff")

    private fun insertMention(tag: String) {
        val current = _uiState.value.draft
        val lastAt = current.lastIndexOf('@')
        val next = if (lastAt >= 0 && current.substring(lastAt).none { it.isWhitespace() }) {
            current.substring(0, lastAt) + "$tag "
        } else {
            (current.trimEnd() + " $tag ").trimStart()
        }
        _uiState.update { it.copy(draft = next.take(500), error = null) }
    }

    fun executeSlashCommand(command: String) {
        when (command.lowercase()) {
            "anime" -> openAnimePicker()
            "roll" -> {
                val value = kotlin.random.Random.nextInt(from = 1, until = 101)
                _uiState.update { it.copy(draft = "🎲 rolled **$value** (1–100)") }
                sendMessage()
            }
            "donate" -> openUrl("https://ai.xibebase.in")
        }
    }

    /**
     * The BFF enforces a hard 2s floor between messages for every non-premium user
     * (`checkRateLimit`/`MIN_INTERVAL_MS` in services/anisurge-api), on top of whatever
     * staff-configured slowmode is active — the two are independent server-side checks.
     * Mirror both here so the client cooldown never undershoots what the server will 429 on.
     */
    private val NON_PREMIUM_FLOOR_COOLDOWN_MS = 2_000L

    private fun effectiveCooldownMs(state: LiveChatUiState): Long =
        maxOf(NON_PREMIUM_FLOOR_COOLDOWN_MS, state.slowmodeSeconds.coerceAtLeast(0).toLong() * 1000L)

    /** Non-premium users wait out the cooldown; premium bypasses entirely. Returns true if allowed to send now. */
    private fun consumeSendCooldownOrBlock(onBlocked: (remainingSec: Int) -> Unit = {}): Boolean {
        if (isCurrentUserPremium) return true
        val now = Clock.System.now().toEpochMilliseconds()
        val elapsed = now - lastSentAtMs
        val cooldownMs = effectiveCooldownMs(_uiState.value)
        if (elapsed < cooldownMs) {
            val remainingSec = ((cooldownMs - elapsed) / 1000).toInt() + 1
            onBlocked(remainingSec)
            startCooldownTimer(cooldownMs - elapsed)
            return false
        }
        return true
    }

    private fun markSentAndStartCooldown() {
        lastSentAtMs = Clock.System.now().toEpochMilliseconds()
        if (!isCurrentUserPremium) {
            startCooldownTimer(effectiveCooldownMs(_uiState.value))
        }
    }

    private fun startCooldownTimer(remainingMs: Long) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            var left = remainingMs
            while (left > 0) {
                _uiState.update { it.copy(cooldownSecondsLeft = ((left + 999) / 1000).toInt()) }
                delay(1000)
                left -= 1000
            }
            _uiState.update { it.copy(cooldownSecondsLeft = 0, error = null) }
        }
    }

    fun sendMessage() {
        val state = _uiState.value
        val text = state.draft.trim()
        val image = state.pendingImage
        if (text.isEmpty() && image == null) return
        // Image upload still serializes via isSending; pure text is optimistic + concurrent.
        if (image != null && state.isSending) return
        if (text.equals("/anime", ignoreCase = true) || text.startsWith("/anime ", ignoreCase = true)) {
            val query = text.drop("/anime".length).trim()
            _uiState.update { it.copy(draft = "") }
            openAnimePicker(query)
            return
        }

        if (!consumeSendCooldownOrBlock(onBlocked = { remainingSec ->
                _uiState.update { it.copy(error = "Wait ${remainingSec}s before sending again", cooldownSecondsLeft = remainingSec) }
            })
        ) return

        if (image == null) {
            // WhatsApp-style: paint bubble + clear composer immediately for text (no image).
            val localId = nextLocalMessageId()
            val optimistic = buildOptimisticMessage(localId, text, metadata = null, replySource = state.replyingTo) ?: return
            markSentAndStartCooldown()
            _uiState.update {
                it.copy(
                    draft = "",
                    replyingTo = null,
                    error = null,
                    cooldownSecondsLeft = 0,
                    messages = appendMessageFast(it.messages, optimistic),
                )
            }
            viewModelScope.launch { postChatMessage(text, localId = localId, replyToIdOverride = optimistic.replyTo?.id) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, error = null, cooldownSecondsLeft = 0) }
            postChatMessage(text, imagePick = image)
            markSentAndStartCooldown()
        }
    }

    fun sendSticker(sticker: Sticker) {
        val state = _uiState.value
        if (!consumeSendCooldownOrBlock(onBlocked = { remainingSec ->
                _uiState.update { it.copy(error = "Wait ${remainingSec}s before sending again", cooldownSecondsLeft = remainingSec) }
            })
        ) return

        val text = state.draft.trim()
        val localId = nextLocalMessageId()
        val meta = ChatMessageMetadata(kind = "sticker", sticker = sticker.toMessage())
        val optimistic = buildOptimisticMessage(localId, text, meta, state.replyingTo) ?: return
        markSentAndStartCooldown()
        _uiState.update {
            it.copy(
                draft = "",
                replyingTo = null,
                error = null,
                cooldownSecondsLeft = 0,
                messages = appendMessageFast(it.messages, optimistic),
            )
        }
        viewModelScope.launch {
            postChatMessage(text, metadata = meta, stickerId = sticker.id, localId = localId, replyToIdOverride = optimistic.replyTo?.id)
        }
    }

    fun sendAnimeCard(anime: AnimeItem) {
        val title = anime.displayTitle.ifBlank { anime.animeId }
        val metadata = ChatMessageMetadata(
            kind = "anime_card",
            anime = ChatAnimeCard(
                animeId = anime.animeId,
                title = title,
                description = anime.description,
                imageUrl = anime.imageUrl,
                format = anime.format.takeIf { it.isNotBlank() },
                year = anime.seasonYear,
                score = anime.score,
                episodes = anime.epCount,
            ),
        )
        if (!consumeSendCooldownOrBlock(onBlocked = { remainingSec ->
                _uiState.update {
                    it.copy(animePickerOpen = false, error = "Wait ${remainingSec}s before sending again", cooldownSecondsLeft = remainingSec)
                }
            })
        ) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(animePickerOpen = false, animePickerLoading = false, isSending = true, error = null, cooldownSecondsLeft = 0)
            }
            postChatMessage("Shared an anime: $title", metadata)
            markSentAndStartCooldown()
        }
    }

    /** Single funnel every content type (text/sticker/image/anime-card) sends through. */
    private suspend fun postChatMessage(
        text: String,
        metadata: ChatMessageMetadata? = null,
        stickerId: String? = null,
        imagePick: ChatImagePick? = null,
        localId: String? = null,
        replyToIdOverride: String? = null,
    ) {
        val replyToId = replyToIdOverride ?: _uiState.value.replyingTo?.id?.takeIf { it.isNotBlank() }
        val sendMetadata = if (imagePick != null) {
            chatService.uploadChatImage(imagePick).fold(
                onSuccess = { attachment -> mergeImageMetadata(metadata, attachment) },
                onFailure = { e ->
                    _uiState.update { it.copy(isSending = false, error = e.message ?: "Image upload failed") }
                    return
                },
            )
        } else {
            metadata
        }

        chatService.postMessage(text, metadata = sendMetadata, stickerId = stickerId, replyToId = replyToId).fold(
            onSuccess = { postResult ->
                val message = postResult.message
                val snapshot = _uiState.value
                val enriched = enrichOwnMessage(
                    message.copy(
                        username = message.username.ifBlank { snapshot.currentUsername ?: message.username },
                        avatarUrl = message.avatarUrl?.takeIf { it.isNotBlank() } ?: snapshot.currentUserAvatar,
                    ),
                    snapshot,
                )
                // Frames already warm for own avatar; skip per-send prefetch fan-out.
                _uiState.update { state ->
                    val withoutLocal = stripOptimisticPlaceholders(state.messages, localId, enriched)
                    state.copy(
                        // Optimistic path already cleared draft; image path still clears here.
                        draft = if (localId != null) state.draft else "",
                        pendingImage = if (imagePick != null) null else state.pendingImage,
                        isSending = false,
                        messages = mergeMessages(withoutLocal, listOf(enriched)),
                        error = null,
                        replyingTo = if (localId != null) state.replyingTo else null,
                    )
                }
                // Trigger level-up overlay if chat XP caused a level-up; unlock images at 10+.
                postResult.xp?.let { xp ->
                    if (xp.didLevelUp && xp.level > 0) LevelUpTrigger.fire(xp.level)
                    if (xp.level >= 10) _uiState.update { it.copy(canSendChatImages = true, currentUserLevel = maxOf(it.currentUserLevel, xp.level)) }
                }
            },
            onFailure = { e ->
                _uiState.update { state ->
                    val restoredDraft = if (localId != null && state.draft.isBlank() && text.isNotBlank()) text else state.draft
                    state.copy(
                        isSending = false,
                        error = e.message ?: "Failed to send",
                        draft = restoredDraft,
                        messages = if (localId != null) state.messages.filter { it.id != localId } else state.messages,
                    )
                }
            },
        )
    }

    private fun nextLocalMessageId(): String {
        localMessageSeq += 1
        return "local-${Clock.System.now().toEpochMilliseconds()}-$localMessageSeq"
    }

    private fun buildOptimisticMessage(
        localId: String,
        body: String,
        metadata: ChatMessageMetadata?,
        replySource: ChatMessage?,
    ): ChatMessage? {
        val state = _uiState.value
        val userId = state.currentUserId?.takeIf { it.isNotBlank() } ?: return null
        val reply = replySource?.let { src ->
            ChatReplyTo(id = src.id, userId = src.userId, username = src.username, body = src.body.take(160))
        }
        return ChatMessage(
            id = localId,
            body = body,
            metadata = metadata ?: ChatMessageMetadata(),
            userId = userId,
            username = state.currentUsername.orEmpty().ifBlank { "You" },
            avatarUrl = state.currentUserAvatar,
            avatarFrameUrl = state.currentUserFrameUrl,
            avatarOuterUrl = state.currentUserOuterFrameUrl,
            createdAt = Clock.System.now().toString(),
            isPremium = state.isPremium,
            isStaff = state.isCurrentUserStaff,
            isDev = state.isCurrentUserDev,
            level = state.currentUserLevel.coerceAtLeast(1),
            rankTitle = state.currentUserRankTitle,
            rankTier = state.currentUserRankTier,
            replyTo = reply,
        )
    }

    /** O(1) append when list is already time-ordered (normal live chat path). */
    private fun appendMessageFast(existing: List<ChatMessage>, message: ChatMessage): List<ChatMessage> {
        if (message.id.isBlank()) return existing
        if (existing.any { it.id == message.id }) return existing
        val last = existing.lastOrNull()
        return if (last == null || message.createdAt >= last.createdAt) existing + message else mergeMessages(existing, listOf(message))
    }

    private fun stripOptimisticPlaceholders(messages: List<ChatMessage>, localId: String?, confirmed: ChatMessage): List<ChatMessage> {
        if (messages.isEmpty()) return messages
        val confirmedStickerId = confirmed.metadata.sticker?.id
        return messages.filterNot { m ->
            if (!m.id.startsWith("local-")) return@filterNot false
            if (localId != null && m.id == localId) return@filterNot true
            // HTTP + WS race: drop matching optimistic own bubble.
            if (m.userId != confirmed.userId || m.body != confirmed.body) return@filterNot false
            if (confirmedStickerId != null) m.metadata.sticker?.id == confirmedStickerId else m.metadata.sticker == null
        }
    }

    private fun mergeImageMetadata(metadata: ChatMessageMetadata?, image: ChatImageAttachment): ChatMessageMetadata =
        (metadata ?: ChatMessageMetadata()).copy(kind = metadata?.kind ?: "image", image = image)

    private fun mergeMessages(existing: List<ChatMessage>, incoming: List<ChatMessage>): List<ChatMessage> {
        if (incoming.isEmpty()) return existing
        // Hot path: single new id at the tail — no LinkedHashMap / full sort / re-enrich.
        if (incoming.size == 1 && existing.isNotEmpty()) {
            val m = incoming[0]
            if (m.id.isNotBlank() && existing.none { it.id == m.id } && m.createdAt >= existing.last().createdAt) {
                return existing + enrichOwnMessage(m, _uiState.value)
            }
        }
        val snapshot = _uiState.value
        val byId = linkedMapOf<String, ChatMessage>()
        // Keep existing rows as-is (already enriched when inserted). Re-mapping every
        // message on each WS tick was O(n) allocations and janked long sessions.
        for (m in existing) if (m.id.isNotBlank()) byId[m.id] = m
        for (m in incoming) {
            if (m.id.isBlank()) continue
            val prev = byId[m.id]
            // Keep existing reaction chips if a re-delivered message omits them.
            val merged = if (prev != null && m.reactions.isEmpty() && prev.reactions.isNotEmpty()) m.copy(reactions = prev.reactions) else m
            byId[m.id] = enrichOwnMessage(merged, snapshot)
        }
        return byId.values.sortedBy { it.createdAt }
    }

    // ══════════════════════════════════════════════ Images / stickers ══════════════════════════════════════════════

    private fun canSendChatVideo(): Boolean {
        val state = _uiState.value
        return state.isCurrentUserStaff || state.isCurrentUserDev ||
            state.currentUserLevel >= com.r3ap3redit.anisurgex.platform.CHAT_VIDEO_MIN_LEVEL
    }

    fun onChatMediaPicked(pick: ChatImagePick?) {
        if (pick == null) return
        if (!com.r3ap3redit.anisurgex.platform.isProfileVideoMime(pick.mimeType)) {
            onImagePicked(pick)
            return
        }
        if (!canSendChatVideo()) {
            onImagePickFailed("Reach level 30 to send videos in chat")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparingVideo = true, error = null) }
            val prepared = runCatching { com.r3ap3redit.anisurgex.platform.prepareChatVideo(pick) }
            _uiState.update { it.copy(isPreparingVideo = false) }
            prepared.fold(
                onSuccess = { onImagePicked(it) },
                onFailure = { onImagePickFailed(it.message ?: "Could not convert that video") },
            )
        }
    }

    fun onImagePicked(pick: ChatImagePick?) {
        // null = user cancelled the picker (not a prepare failure).
        if (pick == null) return
        if (!_uiState.value.canSendChatImages) {
            _uiState.update { it.copy(error = "Level 10 required to send images in chat") }
            return
        }
        if (pick.bytes.isEmpty()) {
            _uiState.update { it.copy(error = "Selected image is empty") }
            return
        }
        // Picker already converts to WebP under CHAT_IMAGE_MAX_BYTES; re-check for safety.
        if (com.r3ap3redit.anisurgex.platform.isProfileVideoMime(pick.mimeType)) {
            if (!canSendChatVideo()) {
                _uiState.update { it.copy(error = "Reach level 30 to send videos in chat") }
                return
            }
            if (pick.bytes.size > com.r3ap3redit.anisurgex.platform.CHAT_VIDEO_MAX_BYTES) {
                _uiState.update { it.copy(error = "Video must be less than 15 MB") }
                return
            }
            _uiState.update { it.copy(pendingImage = pick, error = null) }
            return
        }
        if (pick.bytes.size > CHAT_IMAGE_MAX_BYTES) {
            _uiState.update { it.copy(error = "Image is still too large after compression (max 2.5 MB)") }
            return
        }
        _uiState.update { it.copy(pendingImage = pick, error = null) }
    }

    fun onImagePickFailed(message: String = "Could not prepare that image. Try another photo.") {
        _uiState.update { it.copy(error = message) }
    }

    fun removePendingImage() {
        _uiState.update { it.copy(pendingImage = null, error = null) }
    }

    fun loadStickers(force: Boolean = false) {
        val now = Clock.System.now().toEpochMilliseconds()
        val state = _uiState.value
        val cacheIsFresh = stickersLoadedAtMs > 0L && now - stickersLoadedAtMs < stickersRefreshWindowMs
        if (!force && state.stickers.isNotEmpty() && cacheIsFresh) return
        if (state.isLoadingStickers) return

        stickersLoadJob?.cancel()
        stickersLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStickers = true, stickerError = null) }
            stickerService.fetchCatalog(catalogLimit = 100).fold(
                onSuccess = { res ->
                    stickersLoadedAtMs = Clock.System.now().toEpochMilliseconds()
                    _uiState.update {
                        it.copy(
                            stickers = res.catalog.map { item -> item.toSticker() },
                            stickerCoins = res.coins,
                            isPremium = res.isPremium,
                            isLoadingStickers = false,
                            stickerError = null,
                        )
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(isLoadingStickers = false, stickerError = e.message ?: "Failed to load stickers") } },
            )
        }
    }

    fun purchaseSticker(sticker: Sticker) {
        if (sticker.accessMode != "sell" || sticker.owned || _uiState.value.purchasingStickerId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(purchasingStickerId = sticker.id, stickerError = null) }
            stickerService.purchase(sticker.id).fold(
                onSuccess = { res ->
                    val purchased = res.item.toSticker()
                    _uiState.update {
                        it.copy(
                            purchasingStickerId = null,
                            stickerCoins = res.coins,
                            stickers = it.stickers.map { current -> if (current.id == purchased.id) purchased else current },
                        )
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(purchasingStickerId = null, stickerError = e.message ?: "Failed to buy sticker") } },
            )
        }
    }

    // ══════════════════════════════════════════════ Anime picker ══════════════════════════════════════════════

    fun openAnimePicker(initialQuery: String = "") {
        _uiState.update {
            it.copy(animePickerOpen = true, animePickerQuery = initialQuery, animePickerResults = emptyList(), animePickerError = null)
        }
        searchAnimeForPicker(initialQuery)
    }

    fun dismissAnimePicker() {
        animeSearchJob?.cancel()
        _uiState.update { it.copy(animePickerOpen = false, animePickerLoading = false, animePickerError = null) }
    }

    fun onAnimePickerQueryChange(value: String) {
        val query = value.take(80)
        _uiState.update { it.copy(animePickerQuery = query, animePickerError = null) }
        searchAnimeForPicker(query)
    }

    private fun searchAnimeForPicker(query: String) {
        animeSearchJob?.cancel()
        animeSearchJob = viewModelScope.launch {
            delay(if (query.isBlank()) 0 else 250)
            _uiState.update { it.copy(animePickerLoading = true, animePickerError = null) }
            val response = runCatching { searchService.search(q = query.takeIf { it.isNotBlank() }, limit = 12) }.getOrNull()
            _uiState.update {
                it.copy(
                    animePickerLoading = false,
                    animePickerResults = response?.results.orEmpty(),
                    animePickerError = if (response == null) "Could not search anime" else null,
                )
            }
        }
    }

    // ══════════════════════════════════════════════ Reply / highlight / pagination ══════════════════════════════════════════════

    fun startReply(message: ChatMessage) {
        if (message.id.isBlank()) return
        val mention = message.username.trim().takeIf { it.isNotBlank() && !message.effectiveIsBot }
        val draftPrefix = if (mention != null && !_uiState.value.draft.contains("@$mention")) "@$mention " else _uiState.value.draft
        _uiState.update {
            it.copy(
                replyingTo = message,
                draft = if (it.draft.isBlank() && mention != null) draftPrefix else it.draft,
                error = null,
            )
        }
    }

    fun cancelReply() {
        _uiState.update { it.copy(replyingTo = null) }
    }

    /** True when [LiveChatUiState.highlightMessageId] was requested and not yet consumed by scroll or leave. */
    private fun hasFreshHighlight(state: LiveChatUiState = _uiState.value): Boolean {
        val id = state.highlightMessageId
        return !id.isNullOrBlank() && state.highlightRequestId > lastConsumedHighlightRequestId
    }

    /** Open chat to a specific message (notification / deep link). */
    fun requestHighlightMessage(messageId: String?) {
        val id = messageId?.trim()?.takeIf { it.isNotBlank() } ?: return
        _uiState.update {
            it.copy(
                highlightMessageId = id,
                highlightRequestId = it.highlightRequestId + 1,
                // Don't land on unread-resume while a deep-link owns the viewport.
                firstUnreadMessageId = null,
            )
        }
        // LiveChatScreen owns the context fetch for this request. Starting another fetch here
        // races two context windows and can replace the exact target with a neighbouring page.
        // On cold open start() reads highlightMessageId before loading its first window.
    }

    fun clearHighlightMessage() {
        _uiState.update { state ->
            if (!state.highlightMessageId.isNullOrBlank()) {
                lastConsumedHighlightRequestId = maxOf(lastConsumedHighlightRequestId, state.highlightRequestId)
            }
            state.copy(highlightMessageId = null)
        }
    }

    /** Jump directly to the next unread mention (user tag, reply, or @staff tag). */
    fun jumpToNextMention() {
        val mentions = _uiState.value.unreadMentionIds
        if (mentions.isEmpty()) return
        val targetId = mentions.first()
        _uiState.update { it.copy(unreadMentionIds = mentions.drop(1)) }
        requestHighlightMessage(targetId)
    }

    fun loadOlderMessages() {
        val state = _uiState.value
        if (state.isLoadingOlder || !state.hasMoreOlder || state.messages.isEmpty()) return
        val before = state.messages.first().createdAt
        if (before.isBlank()) return

        loadOlderJob?.cancel()
        loadOlderJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOlder = true) }
            val page = chatService.fetchHistory(limit = 50, before = before)
            if (page == null) {
                _uiState.update { it.copy(isLoadingOlder = false) }
                return@launch
            }
            _uiState.update { current ->
                val merged = mergeMessages(current.messages, page.messages)
                prefetchChatFrames(merged)
                current.copy(isLoadingOlder = false, hasMoreOlder = page.hasMore, messages = merged)
            }
        }
    }

    fun loadNewerMessages() {
        val state = _uiState.value
        if (state.isLoadingNewer || !state.hasMoreNewer || state.messages.isEmpty()) return
        val after = state.messages.last().createdAt
        if (after.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingNewer = true) }
            val page = chatService.fetchHistory(limit = 50, after = after)
            if (page == null) {
                _uiState.update { it.copy(isLoadingNewer = false) }
                return@launch
            }
            _uiState.update { current ->
                val merged = mergeMessages(current.messages, page.messages)
                prefetchChatFrames(page.messages)
                current.copy(isLoadingNewer = false, hasMoreNewer = page.hasMore, messages = merged)
            }
        }
    }

    /**
     * Ensure [messageId] is in the loaded history window so the UI can scroll to it.
     * Uses the context API for very old replies (page-by-page loadOlder often never reaches them).
     * @return true if the message is present after this call.
     */
    suspend fun ensureMessageInWindow(messageId: String): Boolean {
        val id = messageId.trim()
        if (id.isEmpty()) return false
        if (_uiState.value.messages.any { it.id == id }) return true

        _uiState.update { it.copy(isLoadingOlder = true, error = null) }
        val context = chatService.fetchMessageContext(id)
        if (context == null || context.messages.none { it.id == id }) {
            _uiState.update { it.copy(isLoadingOlder = false, error = "Original message is too old or no longer available") }
            // Soft-clear so the banner doesn't stick forever.
            viewModelScope.launch {
                delay(3_500)
                _uiState.update { s ->
                    if (s.error == "Original message is too old or no longer available") s.copy(error = null) else s
                }
            }
            return false
        }

        val enriched = context.messages.distinctBy { it.id }.map { enrichOwnMessage(it, _uiState.value) }
        prefetchChatFrames(enriched)
        detectStaffStatus(enriched)
        _uiState.update { state ->
            state.copy(
                isLoadingOlder = false,
                messages = enriched,
                hasMoreOlder = context.hasMoreOlder,
                // Mid-history window — user can return via scroll-to-latest / load newer.
                hasMoreNewer = context.hasMoreNewer,
                error = null,
            )
        }
        return true
    }

    /** Jump back to the newest page (from a mid-history context window or scrolled-up list). */
    fun jumpToLatest() {
        if (_uiState.value.highlightMessageId != null) clearHighlightMessage()
        loadOlderJob?.cancel()
        loadOlderJob = null
        resumeSession(forceLatest = true)
    }

    // ══════════════════════════════════════════════ Read receipts / unread resume ══════════════════════════════════════════════

    /** Send read receipts for messages visible on screen. Called from the UI layer whenever visibleMessageIds changes. */
    fun onVisibleMessagesChanged(visibleIds: Set<String>) {
        val state = _uiState.value
        val selfId = state.currentUserId
        if (visibleIds.isEmpty()) return

        // Always advance last-seen from what's on screen — no need to tap the down-arrow.
        val latestVisible = state.messages.asReversed().firstOrNull { it.id in visibleIds }?.id
        if (!latestVisible.isNullOrBlank()) markMessagesSeenThrough(latestVisible)

        // A mention/staff-tag the user scrolls past and actually sees should drop off the
        // MentionJumpPill too — previously only an explicit jumpToNextMention() tap cleared it,
        // so a mention you noticed naturally while reading could stay "unread" indefinitely.
        if (state.unreadMentionIds.any { it in visibleIds }) {
            _uiState.update { it.copy(unreadMentionIds = it.unreadMentionIds.filterNot { id -> id in visibleIds }) }
        }

        if (selfId.isNullOrBlank()) return
        val newIds = visibleIds.filter { id -> id.isNotBlank() && id !in sentReadReceipts }
        if (newIds.isEmpty()) return

        val messagesById = state.messages.associateBy { it.id }
        val toSend = newIds.mapNotNull { id ->
            val msg = messagesById[id] ?: return@mapNotNull null
            if (msg.userId == selfId) return@mapNotNull null
            id to msg.userId
        }
        if (toSend.isNotEmpty()) {
            sentReadReceipts.addAll(newIds)
            toSend.forEach { (messageId, authorUserId) ->
                sendWsEvent("""{"type":"read_receipt","messageId":"$messageId","authorUserId":"$authorUserId"}""")
            }
        }
    }

    /** Persist last-seen watermark and clear first-unread once the user reaches the end (or explicitly jumps to latest). */
    fun markMessagesSeenThrough(messageId: String) {
        val id = messageId.trim()
        if (id.isBlank()) return
        val state = _uiState.value
        val msgs = state.messages
        val idx = msgs.indexOfFirst { it.id == id }
        if (idx < 0) return
        val prevIdx = state.lastSeenMessageId?.let { lid -> msgs.indexOfFirst { it.id == lid } } ?: -1
        if (idx < prevIdx) return // don't move watermark backwards
        // Scrolling past a message marks it (and everything above) as seen.
        val firstUnreadIdx = state.firstUnreadMessageId?.let { uid -> msgs.indexOfFirst { it.id == uid } } ?: -1
        val clearUnread = firstUnreadIdx < 0 || idx >= firstUnreadIdx || id == msgs.lastOrNull()?.id
        _uiState.update {
            it.copy(
                lastSeenMessageId = id,
                firstUnreadMessageId = if (clearUnread) null else it.firstUnreadMessageId,
                unreadCount = if (clearUnread) 0 else it.unreadCount,
            )
        }
        // Debounce: every scrolled-past message used to trigger a full DataStore
        // write (plus the SettingsStore collector storm). Latest-wins, 1.5 s.
        pendingLastSeenId = id
        pendingLastSeenJob?.cancel()
        pendingLastSeenJob = viewModelScope.launch {
            kotlinx.coroutines.delay(1_500)
            val toSave = pendingLastSeenId ?: return@launch
            pendingLastSeenId = null
            runCatching { AppComponent.settingsStore.setChatLastSeenMessageId(toSave) }
        }
    }

    /** Pending last-seen persistence — debounced so scrolling past N messages is ONE DataStore write. */
    private var pendingLastSeenJob: kotlinx.coroutines.Job? = null
    private var pendingLastSeenId: String? = null

    fun markAllChatSeen() {
        _uiState.value.messages.lastOrNull()?.id?.takeIf { it.isNotBlank() }?.let { markMessagesSeenThrough(it) }
        _uiState.update { it.copy(unreadCount = 0, firstUnreadMessageId = null) }
    }

    /** Compute first unread after history load using persisted last-seen id. */
    private suspend fun applyUnreadResume(messages: List<ChatMessage>) {
        if (messages.isEmpty()) return
        // Deep-link owns the open path — never fight it with unread resume.
        if (hasFreshHighlight() || !_uiState.value.highlightMessageId.isNullOrBlank()) {
            _uiState.update { it.copy(firstUnreadMessageId = null) }
            return
        }
        val lastSeen = runCatching { AppComponent.settingsStore.chatLastSeenMessageIdFlow.first() }.getOrNull().orEmpty()
        if (lastSeen.isBlank()) {
            _uiState.update { it.copy(lastSeenMessageId = null, firstUnreadMessageId = null) }
            return
        }
        val lastIdx = messages.indexOfFirst { it.id == lastSeen }
        // Last-seen older than this page → open at latest instead.
        val firstUnread = if (lastIdx < 0) null else messages.getOrNull(lastIdx + 1)?.id
        _uiState.update { it.copy(lastSeenMessageId = lastSeen, firstUnreadMessageId = firstUnread) }
    }

    // ══════════════════════════════════════════════ Reactions / pin / delete / member ══════════════════════════════════════════════

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            chatService.deleteMessage(messageId).onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to delete") } }
        }
    }

    /** Toggle a community-chat emoji reaction (REST). Optimistic UI; REST is authoritative. */
    fun toggleReaction(messageId: String, emoji: String) {
        if (messageId.isBlank() || emoji.isBlank() || _uiState.value.needsAuth) return
        viewModelScope.launch {
            _uiState.update { state -> state.copy(messages = state.messages.replaceReactions(messageId) { optimisticToggleReaction(it, emoji) }) }
            chatService.toggleReaction(messageId, emoji).fold(
                onSuccess = { reactions ->
                    _uiState.update { state -> state.copy(error = null, messages = state.messages.replaceReactions(messageId) { reactions }) }
                },
                onFailure = { e ->
                    // Revert by re-applying opposite optimistic toggle.
                    _uiState.update { state ->
                        state.copy(
                            error = e.message ?: "Failed to react",
                            messages = state.messages.replaceReactions(messageId) { optimisticToggleReaction(it, emoji) },
                        )
                    }
                    delay(4_000)
                    _uiState.update { state -> if (state.error == e.message || state.error == "Failed to react") state.copy(error = null) else state }
                },
            )
        }
    }

    private fun List<ChatMessage>.replaceReactions(messageId: String, transform: (List<ChatReaction>) -> List<ChatReaction>): List<ChatMessage> =
        map { msg -> if (msg.id == messageId) msg.copy(reactions = transform(msg.reactions)) else msg }

    private fun optimisticToggleReaction(current: List<ChatReaction>, emoji: String): List<ChatReaction> {
        val existing = current.find { it.emoji == emoji }
        return if (existing?.reactedByMe == true) {
            val nextCount = (existing.count - 1).coerceAtLeast(0)
            if (nextCount == 0) current.filter { it.emoji != emoji }
            else current.map { if (it.emoji == emoji) it.copy(count = nextCount, reactedByMe = false) else it }
        } else if (existing != null) {
            current.map { if (it.emoji == emoji) it.copy(count = it.count + 1, reactedByMe = true) else it }
        } else {
            current + ChatReaction(emoji = emoji, count = 1, reactedByMe = true)
        }.sortedWith(compareByDescending<ChatReaction> { it.count }.thenBy { it.emoji })
    }

    private fun applyReactionUpdate(
        messageId: String,
        remote: List<ChatReactionCount>,
        reactorUserId: String?,
        toggledEmoji: String?,
        added: Boolean?,
    ) {
        val selfId = _uiState.value.currentUserId
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id != messageId) return@map msg
                    val mine = msg.reactions.filter { it.reactedByMe }.map { it.emoji }.toMutableSet()
                    if (reactorUserId != null && reactorUserId == selfId && toggledEmoji != null) {
                        if (added == true) mine.add(toggledEmoji) else if (added == false) mine.remove(toggledEmoji)
                    }
                    val next = remote.map { r -> ChatReaction(emoji = r.emoji, count = r.count, reactedByMe = r.emoji in mine) }
                        .sortedWith(compareByDescending<ChatReaction> { it.count }.thenBy { it.emoji })
                    msg.copy(reactions = next)
                },
            )
        }
    }

    fun pinMessage(messageId: String, pin: Boolean = true) {
        viewModelScope.launch {
            chatService.togglePinMessage(messageId, pin).fold(
                onSuccess = { pinned -> _uiState.update { it.copy(pinnedMessage = pinned) } },
                onFailure = { e -> _uiState.update { it.copy(error = e.message ?: "Failed to pin message") } },
            )
        }
    }

    fun dismissPinnedMessage(messageId: String) {
        _uiState.update { it.copy(dismissedPinId = messageId) }
    }

    fun showMemberProfile(message: ChatMessage) {
        showMemberProfile(message.toMemberProfile())
    }

    /** Opens the profile sheet for a roster entry from [openOnlineMembers]. */
    fun showMemberProfile(member: ChatOnlineMember) {
        showMemberProfile(
            ChatMemberProfile(
                userId = member.userId,
                username = member.username.ifBlank { "User" },
                avatarUrl = member.avatarUrl,
                joinedAt = null,
                isPremium = false,
                nameStyle = null,
                isStaff = member.isStaff,
                isDev = member.isDev,
                isBot = member.isBot,
            ),
        )
    }

    private fun showMemberProfile(snapshotBase: ChatMemberProfile) {
        val snapshot = snapshotBase.copy(isLoadingDetails = true, detailError = null)
        memberProfileJob?.cancel()
        _uiState.update { it.copy(selectedMember = snapshot) }
        memberProfileJob = viewModelScope.launch {
            val profile = chatService.fetchMemberProfile(snapshot.userId)
            _uiState.update { state ->
                if (state.selectedMember?.userId != snapshot.userId) return@update state
                if (profile == null) {
                    state.copy(selectedMember = state.selectedMember.copy(isLoadingDetails = false, detailError = "Could not load profile details"))
                } else {
                    state.copy(selectedMember = profile.toProfile(state.selectedMember).copy(isLoadingDetails = false))
                }
            }
        }
    }

    fun dismissMemberProfile() {
        memberProfileJob?.cancel()
        memberProfileJob = null
        _uiState.update { it.copy(selectedMember = null) }
    }

    // ══════════════════════════════════════════════ Online members / block / report ══════════════════════════════════════════════

    fun openOnlineMembers() {
        _uiState.update { it.copy(onlineMembersOpen = true) }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOnlineMembers = true) }
            val response = chatService.fetchOnlineMembers()
            _uiState.update {
                it.copy(
                    isLoadingOnlineMembers = false,
                    onlineMembers = response?.members ?: it.onlineMembers,
                )
            }
        }
    }

    fun dismissOnlineMembers() {
        _uiState.update { it.copy(onlineMembersOpen = false) }
    }

    /** Client-local only — hides a user's messages in this chat on this device, no server-side concept of blocking. */
    fun toggleBlockUser(userId: String) {
        if (userId.isBlank()) return
        val blocked = userId !in _uiState.value.blockedUserIds
        viewModelScope.launch { AppComponent.settingsStore.setChatUserBlocked(userId, blocked) }
    }

    fun reportMessage(messageId: String, reason: String) {
        if (messageId.isBlank()) return
        viewModelScope.launch {
            chatService.reportMessage(messageId, reason).fold(
                onSuccess = { _uiState.update { it.copy(reportNotice = "Reported — staff will review it.") } },
                onFailure = { e -> _uiState.update { it.copy(reportNotice = e.message ?: "Failed to send report") } },
            )
            delay(3_500)
            _uiState.update { s -> if (s.reportNotice != null) s.copy(reportNotice = null) else s }
        }
    }

    fun clearReportNotice() {
        _uiState.update { it.copy(reportNotice = null) }
    }

    /** Staff: load open member reports for the admin sheet's Reports tab. */
    fun loadStaffReports() {
        viewModelScope.launch {
            _uiState.update { it.copy(staffReportsLoading = true) }
            chatService.getOpenReports().fold(
                onSuccess = { reports -> _uiState.update { it.copy(staffReports = reports, staffReportsLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(staffReportsLoading = false, moderationNotice = e.message ?: "Failed to load reports") } },
            )
        }
    }

    fun resolveReport(reportId: String) = closeStaffReport(reportId, resolve = true)
    fun dismissReport(reportId: String) = closeStaffReport(reportId, resolve = false)

    private fun closeStaffReport(reportId: String, resolve: Boolean) {
        viewModelScope.launch {
            chatService.closeReport(reportId, resolve).fold(
                onSuccess = {
                    _uiState.update { it.copy(staffReports = it.staffReports.filter { r -> r.id != reportId }) }
                },
                onFailure = { e -> _uiState.update { it.copy(moderationNotice = e.message ?: "Failed to update report") } },
            )
        }
    }

    // ══════════════════════════════════════════════ Wallpaper ══════════════════════════════════════════════

    fun clearWallpaperNotice() {
        _uiState.update { it.copy(wallpaperNotice = null) }
    }

    /** Apply a chat wallpaper. Free users may only use `default`. Premium presets sync to BFF `profileExtra`; custom uses uploaded image URL. */
    fun setChatWallpaper(preset: String, customUrl: String? = null) {
        viewModelScope.launch { applyChatWallpaper(preset, customUrl) }
    }

    private suspend fun applyChatWallpaper(preset: String, customUrl: String? = null) {
        val id = preset.trim().ifBlank { "default" }
        if (id != "default" && !isCurrentUserPremium && !_uiState.value.isPremium) {
            _uiState.update { it.copy(wallpaperSaving = false, wallpaperNotice = "Custom chat wallpapers are a Premium perk") }
            return
        }
        if (id == "custom" && customUrl.isNullOrBlank()) {
            _uiState.update { it.copy(wallpaperSaving = false, wallpaperNotice = "Pick an image for a custom wallpaper") }
            return
        }
        _uiState.update { it.copy(wallpaperSaving = true, wallpaperNotice = null) }
        val url = if (id == "custom") customUrl?.trim() else null
        AppComponent.settingsStore.setChatWallpaper(id, url)
        _uiState.update { it.copy(wallpaperPreset = id, wallpaperUrl = url, wallpaperSaving = false) }
        if (_uiState.value.isPremium || isCurrentUserPremium) {
            AppComponent.bffMeService.updateChatWallpaper(id, url).onFailure { e ->
                _uiState.update { it.copy(wallpaperNotice = e.message ?: "Saved on this device; account sync failed") }
            }
        }
    }

    fun setCustomChatWallpaperFromPick(pick: ChatImagePick) {
        if (!isCurrentUserPremium && !_uiState.value.isPremium) {
            _uiState.update { it.copy(wallpaperNotice = "Custom chat wallpapers are a Premium perk") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(wallpaperSaving = true, wallpaperNotice = null) }
            chatService.uploadChatImage(pick).fold(
                onSuccess = { att ->
                    val url = att.url.trim()
                    if (url.isEmpty()) {
                        _uiState.update { it.copy(wallpaperSaving = false, wallpaperNotice = "Upload returned an empty URL") }
                        return@fold
                    }
                    applyChatWallpaper("custom", url)
                },
                onFailure = { e -> _uiState.update { it.copy(wallpaperSaving = false, wallpaperNotice = e.message ?: "Failed to upload wallpaper") } },
            )
        }
    }

    // ══════════════════════════════════════════════ Staff moderation ══════════════════════════════════════════════

    /** Send a staff moderation WS event. Returns false (and sets a notice) if the socket isn't connected so the action is not silently dropped. */
    private fun sendModeration(json: String, successNotice: String): Boolean {
        if (wsJob?.isActive != true) {
            _uiState.update { it.copy(moderationNotice = "Not connected — reconnecting, try again in a moment.") }
            return false
        }
        sendWsEvent(json)
        _uiState.update { it.copy(moderationNotice = successNotice) }
        return true
    }

    fun clearModerationNotice() {
        _uiState.update { it.copy(moderationNotice = null) }
    }

    fun setSlowmode(seconds: Int) {
        if (sendModeration("{\"type\":\"slowmode\",\"seconds\":$seconds}", if (seconds > 0) "Slowmode set to ${seconds}s" else "Slowmode turned off")) {
            _uiState.update { it.copy(slowmodeSeconds = seconds.coerceAtLeast(0)) }
        }
    }

    fun purgeRecentMessages(count: Int) {
        if (count <= 0) return
        sendModeration("{\"type\":\"purge\",\"count\":$count}", "Purging last $count messages…")
    }

    fun setPinnedAnnouncement(text: String) {
        val trimmed = text.trim()
        sendModeration(
            "{\"type\":\"announce\",\"text\":${kotlinx.serialization.json.JsonPrimitive(trimmed)}}",
            if (trimmed.isBlank()) "Announcement cleared" else "Announcement posted",
        )
    }

    fun timeoutUser(username: String, durationMinutes: Int, reason: String) {
        if (username.isBlank()) return
        sendModeration(
            "{\"type\":\"timeout\",\"user\":${kotlinx.serialization.json.JsonPrimitive(username)},\"duration\":${durationMinutes * 60},\"reason\":${kotlinx.serialization.json.JsonPrimitive(reason)}}",
            "Timed out @$username for ${durationMinutes}m",
        )
        viewModelScope.launch {
            delay(600)
            loadModeration()
        }
    }

    fun banUser(username: String, reason: String) {
        if (username.isBlank()) return
        sendModeration(
            "{\"type\":\"ban\",\"user\":${kotlinx.serialization.json.JsonPrimitive(username)},\"reason\":${kotlinx.serialization.json.JsonPrimitive(reason)}}",
            "Banned @$username",
        )
        viewModelScope.launch {
            delay(600)
            loadModeration()
        }
    }

    /** Load the active bans/timeouts list (staff moderation section). */
    fun loadModeration() {
        viewModelScope.launch {
            _uiState.update { it.copy(moderationListLoading = true) }
            chatService.getChatModeration().fold(
                onSuccess = { entries -> _uiState.update { it.copy(moderationEntries = entries, moderationListLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(moderationListLoading = false, moderationNotice = e.message ?: "Failed to load moderation list") } },
            )
        }
    }

    fun unbanUser(userId: String, username: String) {
        viewModelScope.launch {
            chatService.chatUnban(userId).fold(
                onSuccess = { entries -> _uiState.update { it.copy(moderationEntries = entries, moderationNotice = "Unbanned @$username") } },
                onFailure = { e -> _uiState.update { it.copy(moderationNotice = e.message ?: "Failed to unban") } },
            )
        }
    }

    fun clearTimeout(userId: String, username: String) {
        viewModelScope.launch {
            chatService.chatUntimeout(userId).fold(
                onSuccess = { entries -> _uiState.update { it.copy(moderationEntries = entries, moderationNotice = "Timeout cleared for @$username") } },
                onFailure = { e -> _uiState.update { it.copy(moderationNotice = e.message ?: "Failed to clear timeout") } },
            )
        }
    }

    // ══════════════════════════════════════════════ Raw WS send ══════════════════════════════════════════════

    /** Send a raw JSON message over the active WebSocket. Used for typing_start/typing_stop/read_receipt/moderation events. */
    private fun sendWsEvent(json: String) {
        if (wsJob?.isActive == true) {
            viewModelScope.launch { chatService.sendLiveRaw(json) }
        }
    }
}
