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
import kotlinx.datetime.Clock
import com.r3ap3redit.anisurgex.data.models.ChatLiveEvent
import com.r3ap3redit.anisurgex.data.models.ChatModerationEntry
import com.r3ap3redit.anisurgex.data.models.ChatAnimeCard
import com.r3ap3redit.anisurgex.data.models.ChatImageAttachment
import com.r3ap3redit.anisurgex.data.models.ChatMemberProfile
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.ChatMessageMetadata
import com.r3ap3redit.anisurgex.data.models.ChatReadReceipt
import com.r3ap3redit.anisurgex.data.models.ChatTypingUser
import com.r3ap3redit.anisurgex.data.models.ChatPinnedMessage
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.data.services.AuthService
import com.r3ap3redit.anisurgex.data.services.ChatService
import com.r3ap3redit.anisurgex.data.services.SearchService
import com.r3ap3redit.anisurgex.data.services.StickerService
import com.r3ap3redit.anisurgex.data.services.toSticker
import com.r3ap3redit.anisurgex.screens.settings.LevelUpTrigger
import com.r3ap3redit.anisurgex.platform.openUrl
import com.r3ap3redit.anisurgex.navigation.Screen
import com.r3ap3redit.anisurgex.platform.CHAT_IMAGE_MAX_BYTES
import com.r3ap3redit.anisurgex.platform.ChatImagePick
import com.r3ap3redit.anisurgex.ui.ChatFramePrefetch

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
    val currentUserId: String? = null,
    val currentUserAvatar: String? = null,
    val currentUserFrameUrl: String? = null,
    val currentUserOuterFrameUrl: String? = null,
    val currentUsername: String? = null,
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
    /** Level ≥ 10 (from BFF) or staff — unlocks chat image attach. */
    val canSendChatImages: Boolean = false,
    val stickers: List<Sticker> = emptyList(),
    val stickerCoins: Int = 0,
    val isPremium: Boolean = false,
    val isLoadingStickers: Boolean = false,
    val stickerError: String? = null,
    val purchasingStickerId: String? = null,
    val pendingImage: ChatImagePick? = null,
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
)

class LiveChatViewModel(
    private val chatService: ChatService,
    private val authService: AuthService,
    private val searchService: SearchService,
    private val stickerService: StickerService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LiveChatUiState())
    val uiState: StateFlow<LiveChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authService.authState.collect { result ->
                if (result is SessionCheckResult.Valid) {
                    applyCurrentUserProfile(result.user)
                }
            }
        }
    }

    private fun applyCurrentUserProfile(profile: com.r3ap3redit.anisurgex.data.models.UserProfile?) {
        isCurrentUserPremium = profile?.isPremium == true
        prefetchChatFrameEntries(
            ChatFramePrefetch.entriesFromProfile(
                frameUrl = profile?.equippedFrameUrl,
                outerFrameUrl = profile?.equippedOuterFrameUrl,
                userId = profile?.effectiveId,
            ),
        )
        _uiState.update { state ->
            val staff = profile?.isStaff == true
            if (staff) {
                isCurrentUserStaff = true
            }
            // BFF: canSendChatImages when level ≥ 10; staff always allowed (upload route bypass).
            val canImages = staff ||
                profile?.canSendChatImages == true ||
                (profile?.level ?: 0) >= 10
            val next = state.copy(
                currentUserId = profile?.effectiveId,
                currentUserAvatar = profile?.effectiveAvatar,
                currentUserFrameUrl = profile?.equippedFrameUrl,
                currentUserOuterFrameUrl = profile?.equippedOuterFrameUrl,
                currentUsername = profile?.displayName ?: profile?.username,
                isPremium = profile?.isPremium == true,
                isCurrentUserStaff = staff,
                canSendChatImages = canImages,
            )
            next.copy(messages = next.messages.map { enrichOwnMessage(it, next) })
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

    private fun enrichOwnMessage(message: ChatMessage, state: LiveChatUiState): ChatMessage {
        val userId = state.currentUserId ?: return message
        if (message.userId != userId) return message
        return message.copy(
            username = message.username.ifBlank { state.currentUsername ?: message.username },
            avatarUrl = message.avatarUrl?.takeIf { it.isNotBlank() } ?: state.currentUserAvatar,
            avatarFrameUrl = state.currentUserFrameUrl ?: message.avatarFrameUrl,
            avatarOuterUrl = state.currentUserOuterFrameUrl ?: message.avatarOuterUrl,
        )
    }

    private var wsJob: Job? = null
    private var loadOlderJob: Job? = null
    private var reconnectJob: Job? = null
    private var animeSearchJob: Job? = null
    private var memberProfileJob: Job? = null
    private var cooldownJob: Job? = null
    private var backgroundJob: Job? = null
    private var backgroundAssetsJob: Job? = null
    private var screenActive = false
    private var hasInitialized = false
    private var lastSentAtMs: Long = 0L
    private var isCurrentUserPremium: Boolean = false
    private var isCurrentUserStaff: Boolean = false
    private var lastTypingSentMs: Long = 0L
    private var isTyping: Boolean = false
    private var typingStopJob: Job? = null
    private val sentReadReceipts = mutableSetOf<String>()
    /** Last highlight request we already landed on (or discarded on leave). */
    private var lastConsumedHighlightRequestId: Int = 0

    /**
     * Cooldown between messages for the local user. Premium bypass it entirely;
     * free users follow the admin-set slowmode (0 = no cooldown). Replaces the old
     * hardcoded 5s so the composer reflects the actual slowmode value.
     */
    private val COOLDOWN_MS: Long
        get() = if (isCurrentUserPremium) 0L
        else _uiState.value.slowmodeSeconds.coerceAtLeast(0).toLong() * 1000L

    /** True when [highlightMessageId] was requested and not yet consumed by scroll or leave. */
    private fun hasFreshHighlight(state: LiveChatUiState = _uiState.value): Boolean {
        val id = state.highlightMessageId
        return !id.isNullOrBlank() && state.highlightRequestId > lastConsumedHighlightRequestId
    }

    /** Called when the chat screen enters composition (including return from back stack). */
    fun onScreenVisible() {
        screenActive = true
        // Opening chat clears the unread badge.
        if (_uiState.value.unreadCount != 0) {
            _uiState.update { it.copy(unreadCount = 0) }
        }
        backgroundJob?.cancel()
        backgroundJob = null
        // Opening chat: ensure this account has an FCM device on the BFF.
        viewModelScope.launch {
            runCatching {
                val settings = com.r3ap3redit.anisurgex.AppComponent.settingsStore
                com.r3ap3redit.anisurgex.AppComponent.notificationService.ensureRegisteredOnAppOpen(
                    enabled = settings.notificationsEnabledFlow.first(),
                    newEpisodes = settings.notificationsNewEpisodeFlow.first(),
                    reminderMinutes = settings.notificationReminderMinutesFlow.first(),
                    force = true,
                )
            }
        }
        // Only a *fresh* deep-link/pin highlight owns the open path.
        // Stale ids (already scrolled once, or left mid-flash) must not reload mid-history.
        val freshHighlight = hasFreshHighlight()
        if (!freshHighlight && _uiState.value.highlightMessageId != null) {
            _uiState.update { it.copy(highlightMessageId = null) }
        }
        if (!hasInitialized || _uiState.value.needsAuth || freshHighlight) {
            start()
        } else {
            // Returning to chat: do NOT force latest if the user has an unread resume anchor or unread messages
            val state = _uiState.value
            val hasUnreadAnchor = state.unreadCount > 0 || !state.firstUnreadMessageId.isNullOrBlank() || !state.lastSeenMessageId.isNullOrBlank()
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
        reconnectJob?.cancel()
        reconnectJob = null
        wsJob?.cancel()
        wsJob = null
        // Stop any in-flight history page so reopen doesn't race with a mid-list prepend.
        loadOlderJob?.cancel()
        loadOlderJob = null
        val reqAtHide = _uiState.value.highlightRequestId
        val hadHighlight = !_uiState.value.highlightMessageId.isNullOrBlank()
        _uiState.update { state ->
            // Discard the highlight we left with, but do not clobber a newer request
            // (notification can arrive in the same frame as dispose → navigate).
            val clearStale =
                hadHighlight &&
                    state.highlightRequestId == reqAtHide &&
                    !state.highlightMessageId.isNullOrBlank()
            if (clearStale) {
                lastConsumedHighlightRequestId = reqAtHide
            }
            state.copy(
                highlightMessageId = if (clearStale) null else state.highlightMessageId,
                isLoadingOlder = false,
                isLoadingNewer = false,
                hasMoreNewer = false,
            )
        }
        if (hasInitialized && !_uiState.value.needsAuth) {
            startBackgroundUnreadWatch()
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
                if (event is ChatLiveEvent.Message) {
                    val msg = event.message
                    val snap = _uiState.value
                    val selfId = snap.currentUserId
                    // Don't count our own echoed messages.
                    if (selfId != null && msg.userId == selfId) return@collect
                    val isReplyToMe = selfId != null && msg.replyTo?.userId == selfId
                    val usernameMention = snap.currentUsername?.takeIf { it.isNotBlank() }?.let { "@$it" }
                    val isUserMention = !usernameMention.isNullOrBlank() &&
                        msg.body.contains(usernameMention, ignoreCase = true)
                    val isStaffMention = snap.isCurrentUserStaff &&
                        msg.body.contains("@staff", ignoreCase = true)

                    if (isReplyToMe || isUserMention || isStaffMention) {
                        _uiState.update { s ->
                            val nextMentions = if (msg.id in s.unreadMentionIds) s.unreadMentionIds else s.unreadMentionIds + msg.id
                            s.copy(unreadMentionIds = nextMentions)
                        }
                    }

                    if (!screenActive) {
                        if (isReplyToMe || isUserMention || isStaffMention) {
                            val title = when {
                                isStaffMention -> "${msg.username} tagged @staff"
                                isReplyToMe -> "${msg.username} replied"
                                else -> "${msg.username} mentioned you"
                            }
                            com.r3ap3redit.anisurgex.platform.postLocalChatNotification(
                                title = title,
                                body = msg.body.take(120).ifBlank { "New message in Community Chat" },
                                messageId = msg.id,
                            )
                        }
                        _uiState.update { it.copy(unreadCount = (it.unreadCount + 1).coerceAtMost(99)) }
                    }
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

                else -> {
                    _uiState.update { it.copy(needsAuth = true) }
                }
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

            when (val auth = authService.checkSession()) {
                is SessionCheckResult.Valid -> {
                    applyCurrentUserProfile(auth.user)
                    _uiState.update { it.copy(needsAuth = false) }
                }

                else -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            needsAuth = true,
                            connectionState = LiveChatConnectionState.Disconnected,
                        )
                    }
                    return@launch
                }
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
                    // Only mid-history deep-links leave a "newer" gap; normal open is already latest.
                    hasMoreNewer = context?.hasMoreNewer == true,
                    error = when {
                        targetId != null && context == null -> "That chat message is no longer available."
                        targetId == null && history == null -> "Could not load chat history. Pull to refresh after the server is updated."
                        else -> null
                    },
                    highlightMessageId = if (targetId != null && context == null) null else it.highlightMessageId,
                    // Signal UI to jump to bottom for normal open (not mid-history deep-link).
                    openSeq = if (landingLatest) it.openSeq + 1 else it.openSeq,
                )
            }
            if (targetId == null) {
                applyUnreadResume(initialMessages)
            }

            hasInitialized = true
            connectWebSocket()
        }
    }

    private fun resumeSession(forceLatest: Boolean = false) {
        viewModelScope.launch {
            reconnectJob?.cancel()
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
            when (val auth = authService.checkSession()) {
                is SessionCheckResult.Valid -> {
                    applyCurrentUserProfile(auth.user)
                    _uiState.update { it.copy(needsAuth = false) }
                }

                else -> {
                    _uiState.update {
                        it.copy(
                            needsAuth = true,
                            connectionState = LiveChatConnectionState.Disconnected,
                        )
                    }
                    return@launch
                }
            }
            // If a fresh deep-link arrived mid-resume, hand off to full start with context.
            if (hasFreshHighlight()) {
                start()
                return@launch
            }
            refreshRoomAndHistory(forceLatest = forceLatest)
            connectWebSocket()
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
                // Latest history page has no "newer" gap unless deep-link context.
                hasMoreNewer = if (forceLatest || history != null) false else state.hasMoreNewer,
                // Always re-signal bottom landing after a forced latest refresh.
                openSeq = if (forceLatest) state.openSeq + 1 else state.openSeq,
            )
        }
        if (forceLatest) {
            applyUnreadResume(_uiState.value.messages)
        }
    }

    fun onDraftChange(value: String) {
        val trimmed = value.trim()
        if (trimmed.equals("/anime", ignoreCase = true)) {
            _uiState.update { it.copy(draft = "", error = null) }
            openAnimePicker()
            return
        }
        _uiState.update { it.copy(draft = value.take(500), error = null) }

        // Typing indicator — send typing_start when user starts typing, throttled to every 3s
        if (value.isNotBlank()) {
            val now = Clock.System.now().toEpochMilliseconds()
            if (!isTyping || now - lastTypingSentMs > 3_000L) {
                isTyping = true
                lastTypingSentMs = now
                sendWsEvent("{\"type\":\"typing_start\"}")
            }
            // Auto-stop typing after 2s of no new keystrokes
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

    fun insertSurgeMention() {
        val current = _uiState.value.draft
        val lastAt = current.lastIndexOf('@')
        val next = if (lastAt >= 0 && current.substring(lastAt).none { it.isWhitespace() }) {
            current.substring(0, lastAt) + "@surge "
        } else {
            (current.trimEnd() + " @surge ").trimStart()
        }
        _uiState.update { it.copy(draft = next.take(500), error = null) }
    }

    fun insertStaffMention() {
        val current = _uiState.value.draft
        val lastAt = current.lastIndexOf('@')
        val next = if (lastAt >= 0 && current.substring(lastAt).none { it.isWhitespace() }) {
            current.substring(0, lastAt) + "@staff "
        } else {
            (current.trimEnd() + " @staff ").trimStart()
        }
        _uiState.update { it.copy(draft = next.take(500), error = null) }
    }

    /**
     * Send a staff moderation WS event. Returns false (and sets a notice) if the
     * socket isn't connected so the action is not silently dropped.
     */
    private fun sendModeration(json: String, successNotice: String): Boolean {
        val active = wsJob?.isActive == true
        if (!active) {
            _uiState.update {
                it.copy(moderationNotice = "Not connected — reconnecting, try again in a moment.")
            }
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
        if (sendModeration(
                "{\"type\":\"slowmode\",\"seconds\":$seconds}",
                if (seconds > 0) "Slowmode set to ${seconds}s" else "Slowmode turned off",
            )
        ) {
            _uiState.update { it.copy(slowmodeSeconds = seconds.coerceAtLeast(0)) }
        }
    }

    fun purgeRecentMessages(count: Int) {
        if (count <= 0) return
        sendModeration(
            "{\"type\":\"purge\",\"count\":$count}",
            "Purging last $count messages…",
        )
    }

    fun setPinnedAnnouncement(text: String) {
        val trimmed = text.trim()
        sendModeration(
            "{\"type\":\"announce\",\"text\":${kotlinx.serialization.json.Json.encodeToString(trimmed)}}",
            if (trimmed.isBlank()) "Announcement cleared" else "Announcement posted",
        )
    }

    fun timeoutUser(username: String, durationMinutes: Int, reason: String) {
        if (username.isBlank()) return
        sendModeration(
            "{\"type\":\"timeout\",\"user\":${kotlinx.serialization.json.Json.encodeToString(username)},\"duration\":${durationMinutes * 60},\"reason\":${kotlinx.serialization.json.Json.encodeToString(reason)}}",
            "Timed out @$username for ${durationMinutes}m",
        )
        viewModelScope.launch {
            kotlinx.coroutines.delay(600)
            loadModeration()
        }
    }

    fun banUser(username: String, reason: String) {
        if (username.isBlank()) return
        sendModeration(
            "{\"type\":\"ban\",\"user\":${kotlinx.serialization.json.Json.encodeToString(username)},\"reason\":${kotlinx.serialization.json.Json.encodeToString(reason)}}",
            "Banned @$username",
        )
        // Refresh the managed list shortly after so the new entry appears.
        viewModelScope.launch {
            kotlinx.coroutines.delay(600)
            loadModeration()
        }
    }

    /** Load the active bans/timeouts list (staff moderation section). */
    fun loadModeration() {
        viewModelScope.launch {
            _uiState.update { it.copy(moderationListLoading = true) }
            chatService.getChatModeration().fold(
                onSuccess = { entries ->
                    _uiState.update {
                        it.copy(moderationEntries = entries, moderationListLoading = false)
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            moderationListLoading = false,
                            moderationNotice = e.message ?: "Failed to load moderation list",
                        )
                    }
                },
            )
        }
    }

    fun unbanUser(userId: String, username: String) {
        viewModelScope.launch {
            chatService.chatUnban(userId).fold(
                onSuccess = { entries ->
                    _uiState.update {
                        it.copy(moderationEntries = entries, moderationNotice = "Unbanned @$username")
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(moderationNotice = e.message ?: "Failed to unban") }
                },
            )
        }
    }

    fun clearTimeout(userId: String, username: String) {
        viewModelScope.launch {
            chatService.chatUntimeout(userId).fold(
                onSuccess = { entries ->
                    _uiState.update {
                        it.copy(moderationEntries = entries, moderationNotice = "Timeout cleared for @$username")
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(moderationNotice = e.message ?: "Failed to clear timeout") }
                },
            )
        }
    }

    fun startReply(message: ChatMessage) {
        if (message.id.isBlank()) return
        val mention = message.username.trim().takeIf { it.isNotBlank() && !message.effectiveIsBot }
        val draftPrefix = if (mention != null && !_uiState.value.draft.contains("@$mention")) {
            "@$mention "
        } else {
            _uiState.value.draft
        }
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
        // Already on chat (or VM already warm): load context around the target instead of
        // only relying on onScreenVisible — that can miss when launchSingleTop keeps the route.
        if (screenActive && hasInitialized) {
            viewModelScope.launch {
                ensureMessageInWindow(id)
            }
        } else if (!hasInitialized || screenActive) {
            // Cold open: start() will pick up highlightMessageId.
            // If screen is active but not initialized yet, start() is about to run.
        }
    }

    fun clearHighlightMessage() {
        _uiState.update { state ->
            if (!state.highlightMessageId.isNullOrBlank()) {
                lastConsumedHighlightRequestId =
                    maxOf(lastConsumedHighlightRequestId, state.highlightRequestId)
            }
            state.copy(highlightMessageId = null)
        }
    }

    /** Jump directly to the next unread mention (user tag, reply, or @staff tag). */
    fun jumpToNextMention() {
        val state = _uiState.value
        val mentions = state.unreadMentionIds
        if (mentions.isEmpty()) return
        val targetId = mentions.first()
        _uiState.update { it.copy(unreadMentionIds = mentions.drop(1)) }
        requestHighlightMessage(targetId)
    }

    fun sendMessage() {
        val text = _uiState.value.draft.trim()
        val image = _uiState.value.pendingImage
        if ((text.isEmpty() && image == null) || _uiState.value.isSending) return
        if (text.equals("/anime", ignoreCase = true) || text.startsWith("/anime ", ignoreCase = true)) {
            val query = text.drop("/anime".length).trim()
            _uiState.update { it.copy(draft = "") }
            openAnimePicker(query)
            return
        }

        // Cooldown check for non-premium users (5 seconds between messages)
        if (!isCurrentUserPremium) {
            val now = Clock.System.now().toEpochMilliseconds()
            val elapsed = now - lastSentAtMs
            if (elapsed < COOLDOWN_MS) {
                val remainingSec = ((COOLDOWN_MS - elapsed) / 1000).toInt() + 1
                _uiState.update {
                    it.copy(
                        error = "Wait ${remainingSec}s before sending again",
                        cooldownSecondsLeft = remainingSec
                    )
                }
                startCooldownTimer(COOLDOWN_MS - elapsed)
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, error = null, cooldownSecondsLeft = 0) }
            postChatMessage(text, imagePick = image)
            lastSentAtMs = Clock.System.now().toEpochMilliseconds()
            if (!isCurrentUserPremium) {
                startCooldownTimer(COOLDOWN_MS)
            }
        }
    }

    fun onImagePicked(pick: ChatImagePick?) {
        // null = user cancelled the picker (not a prepare failure).
        if (pick == null) return
        if (!_uiState.value.canSendChatImages) {
            _uiState.update {
                it.copy(error = "Level 10 required to send images in chat")
            }
            return
        }
        if (pick.bytes.isEmpty()) {
            _uiState.update { it.copy(error = "Selected image is empty") }
            return
        }
        // Picker already converts to WebP under CHAT_IMAGE_MAX_BYTES; re-check for safety.
        if (pick.bytes.size > CHAT_IMAGE_MAX_BYTES) {
            _uiState.update {
                it.copy(error = "Image is still too large after compression (max 2.5 MB)")
            }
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
        val state = _uiState.value
        if (!force && (state.stickers.isNotEmpty() || state.isLoadingStickers)) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStickers = true, stickerError = null) }
            stickerService.fetchCatalog(catalogLimit = 100).fold(
                onSuccess = { res ->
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
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoadingStickers = false,
                            stickerError = e.message ?: "Failed to load stickers",
                        )
                    }
                },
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
                            stickers = it.stickers.map { current ->
                                if (current.id == purchased.id) purchased else current
                            },
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            purchasingStickerId = null,
                            stickerError = e.message ?: "Failed to buy sticker",
                        )
                    }
                },
            )
        }
    }

    fun sendSticker(sticker: Sticker) {
        if (_uiState.value.isSending) return
        if (!isCurrentUserPremium) {
            val now = Clock.System.now().toEpochMilliseconds()
            val elapsed = now - lastSentAtMs
            if (elapsed < COOLDOWN_MS) {
                val remainingSec = ((COOLDOWN_MS - elapsed) / 1000).toInt() + 1
                _uiState.update {
                    it.copy(
                        error = "Wait ${remainingSec}s before sending again",
                        cooldownSecondsLeft = remainingSec,
                    )
                }
                startCooldownTimer(COOLDOWN_MS - elapsed)
                return
            }
        }

        val text = _uiState.value.draft.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, error = null, cooldownSecondsLeft = 0) }
            postChatMessage(text, stickerId = sticker.id)
            lastSentAtMs = Clock.System.now().toEpochMilliseconds()
            if (!isCurrentUserPremium) {
                startCooldownTimer(COOLDOWN_MS)
            }
        }
    }

    fun openAnimePicker(initialQuery: String = "") {
        _uiState.update {
            it.copy(
                animePickerOpen = true,
                animePickerQuery = initialQuery,
                animePickerResults = emptyList(),
                animePickerError = null,
            )
        }
        searchAnimeForPicker(initialQuery)
    }

    fun dismissAnimePicker() {
        animeSearchJob?.cancel()
        _uiState.update {
            it.copy(
                animePickerOpen = false,
                animePickerLoading = false,
                animePickerError = null,
            )
        }
    }

    fun executeSlashCommand(command: String) {
        when (command.lowercase()) {
            "anime" -> this.openAnimePicker()
            "donate" -> openUrl("https://ai.xibebase.in")
        }
    }

    fun onAnimePickerQueryChange(value: String) {
        val query = value.take(80)
        _uiState.update { it.copy(animePickerQuery = query, animePickerError = null) }
        searchAnimeForPicker(query)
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

        // Cooldown check for non-premium users
        if (!isCurrentUserPremium) {
            val now = Clock.System.now().toEpochMilliseconds()
            val elapsed = now - lastSentAtMs
            if (elapsed < COOLDOWN_MS) {
                val remainingSec = ((COOLDOWN_MS - elapsed) / 1000).toInt() + 1
                _uiState.update {
                    it.copy(
                        animePickerOpen = false,
                        error = "Wait ${remainingSec}s before sending again",
                        cooldownSecondsLeft = remainingSec,
                    )
                }
                startCooldownTimer(COOLDOWN_MS - elapsed)
                return
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    animePickerOpen = false,
                    animePickerLoading = false,
                    isSending = true,
                    error = null,
                    cooldownSecondsLeft = 0,
                )
            }
            postChatMessage("Shared an anime: $title", metadata)
            lastSentAtMs = Clock.System.now().toEpochMilliseconds()
            if (!isCurrentUserPremium) {
                startCooldownTimer(COOLDOWN_MS)
            }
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

    private suspend fun postChatMessage(
        text: String,
        metadata: ChatMessageMetadata? = null,
        stickerId: String? = null,
        imagePick: ChatImagePick? = null,
    ) {
        val replyToId = _uiState.value.replyingTo?.id?.takeIf { it.isNotBlank() }
        val sendMetadata = if (imagePick != null) {
            chatService.uploadChatImage(imagePick).fold(
                onSuccess = { attachment ->
                    mergeImageMetadata(metadata, attachment)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            error = e.message ?: "Image upload failed",
                        )
                    }
                    return
                },
            )
        } else {
            metadata
        }

        val result = chatService.postMessage(
            text,
            metadata = sendMetadata,
            stickerId = stickerId,
            replyToId = replyToId,
        )
        result.fold(
            onSuccess = { postResult ->
                val message = postResult.message
                val snapshot = _uiState.value
                val enriched = enrichOwnMessage(
                    message.copy(
                        username = message.username.ifBlank {
                            snapshot.currentUsername ?: message.username
                        },
                        avatarUrl = message.avatarUrl?.takeIf { it.isNotBlank() }
                            ?: snapshot.currentUserAvatar,
                    ),
                    snapshot,
                )
                prefetchChatFrames(listOf(enriched))
                _uiState.update { state ->
                    val merged = mergeMessages(state.messages, listOf(enriched))
                    state.copy(
                        draft = "",
                        pendingImage = if (imagePick != null) null else state.pendingImage,
                        isSending = false,
                        messages = merged,
                        error = null,
                        replyingTo = null,
                    )
                }
                // Trigger level-up overlay if chat XP caused a level-up; unlock images at 10+.
                val xp = postResult.xp
                if (xp != null) {
                    if (xp.didLevelUp && xp.level > 0) {
                        LevelUpTrigger.fire(xp.level)
                    }
                    if (xp.level >= 10) {
                        _uiState.update { it.copy(canSendChatImages = true) }
                    }
                }
            },
            onFailure = { e ->
                _uiState.update {
                    it.copy(
                        isSending = false,
                        error = e.message ?: "Failed to send",
                    )
                }
            },
        )
    }

    private fun mergeImageMetadata(
        metadata: ChatMessageMetadata?,
        image: ChatImageAttachment,
    ): ChatMessageMetadata =
        (metadata ?: ChatMessageMetadata()).copy(
            kind = metadata?.kind ?: "image",
            image = image,
        )

    private fun searchAnimeForPicker(query: String) {
        animeSearchJob?.cancel()
        animeSearchJob = viewModelScope.launch {
            delay(if (query.isBlank()) 0 else 250)
            _uiState.update { it.copy(animePickerLoading = true, animePickerError = null) }
            val response = runCatching {
                searchService.search(q = query.takeIf { it.isNotBlank() }, limit = 12)
            }.getOrNull()
            _uiState.update {
                it.copy(
                    animePickerLoading = false,
                    animePickerResults = response?.results.orEmpty(),
                    animePickerError = if (response == null) "Could not search anime" else null,
                )
            }
        }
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
                current.copy(
                    isLoadingOlder = false,
                    hasMoreOlder = page.hasMore,
                    messages = merged,
                )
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
            _uiState.update {
                it.copy(
                    isLoadingOlder = false,
                    error = "Original message is too old or no longer available",
                )
            }
            // Soft-clear so the banner doesn't stick forever.
            viewModelScope.launch {
                delay(3_500)
                _uiState.update { s ->
                    if (s.error == "Original message is too old or no longer available") {
                        s.copy(error = null)
                    } else {
                        s
                    }
                }
            }
            return false
        }

        val enriched = context.messages
            .distinctBy { it.id }
            .map { enrichOwnMessage(it, _uiState.value) }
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
        if (_uiState.value.highlightMessageId != null) {
            clearHighlightMessage()
        }
        loadOlderJob?.cancel()
        loadOlderJob = null
        resumeSession(forceLatest = true)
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
                current.copy(
                    isLoadingNewer = false,
                    hasMoreNewer = page.hasMore,
                    messages = merged,
                )
            }
        }
    }

    fun showMemberProfile(message: ChatMessage) {
        val snapshot = message.toMemberProfile().copy(isLoadingDetails = true, detailError = null)
        memberProfileJob?.cancel()
        _uiState.update { it.copy(selectedMember = snapshot) }
        memberProfileJob = viewModelScope.launch {
            val profile = chatService.fetchMemberProfile(snapshot.userId)
            _uiState.update { state ->
                if (state.selectedMember?.userId != snapshot.userId) return@update state
                if (profile == null) {
                    state.copy(
                        selectedMember = state.selectedMember.copy(
                            isLoadingDetails = false,
                            detailError = "Could not load profile details",
                        ),
                    )
                } else {
                    state.copy(
                        selectedMember = profile.toProfile(state.selectedMember)
                            .copy(isLoadingDetails = false),
                    )
                }
            }
        }
    }

    fun dismissMemberProfile() {
        memberProfileJob?.cancel()
        memberProfileJob = null
        _uiState.update { it.copy(selectedMember = null) }
    }

    fun refresh() {
        reconnectJob?.cancel()
        wsJob?.cancel()
        loadOlderJob?.cancel()
        memberProfileJob?.cancel()
        start()
    }

    override fun onCleared() {
        screenActive = false
        reconnectJob?.cancel()
        wsJob?.cancel()
        loadOlderJob?.cancel()
        animeSearchJob?.cancel()
        memberProfileJob?.cancel()
        cooldownJob?.cancel()
        backgroundJob?.cancel()
        super.onCleared()
    }

    private fun scheduleReconnect() {
        if (!screenActive || _uiState.value.needsAuth) return
        reconnectJob?.cancel()
        reconnectJob = viewModelScope.launch {
            delay(1_500)
            if (!screenActive || _uiState.value.needsAuth) return@launch
            val state = _uiState.value.connectionState
            if (state != LiveChatConnectionState.Connected) {
                _uiState.update {
                    it.copy(
                        connectionState = LiveChatConnectionState.Connecting,
                        error = null,
                    )
                }
                connectWebSocket()
            }
        }
    }

    private fun connectWebSocket() {
        wsJob?.cancel()
        wsJob = viewModelScope.launch {
            chatService.connectLive().collect { event ->
                when (event) {
                    is ChatLiveEvent.Connected -> {
                        reconnectJob?.cancel()
                        _uiState.update {
                            it.copy(
                                connectionState = LiveChatConnectionState.Connected,
                                error = null,
                            )
                        }
                    }

                    is ChatLiveEvent.Disconnected -> {
                        _uiState.update {
                            it.copy(connectionState = LiveChatConnectionState.Disconnected)
                        }
                        scheduleReconnect()
                    }

                    is ChatLiveEvent.Error -> {
                        _uiState.update {
                            it.copy(
                                connectionState = LiveChatConnectionState.Error,
                                error = event.message,
                            )
                        }
                        scheduleReconnect()
                    }

                    is ChatLiveEvent.Message -> {
                        // Clear typing for this user when they send a message
                        val snapshot = _uiState.value
                        val senderId = event.message.userId
                        val selfId = snapshot.currentUserId
                        val updatedTyping = snapshot.typingUsers.filter { it.userId != senderId }

                        val incoming = enrichOwnMessage(event.message, snapshot)
                        prefetchChatFrames(listOf(incoming))
                        detectStaffStatus(listOf(incoming))
                        _uiState.update { state ->
                            // New/live rows carry current equipped frames from BFF — apply to
                            // that user's older bubbles already on screen so equip swaps show.
                            val merged = mergeMessages(state.messages, listOf(incoming))
                            state.copy(
                                messages = applyLatestUserCosmetics(merged, listOf(incoming)),
                                typingUsers = updatedTyping,
                                error = null,
                                connectionState = LiveChatConnectionState.Connected,
                            )
                        }
                        val isReplyToMe = selfId != null && incoming.replyTo?.userId == selfId
                        val usernameMention = snapshot.currentUsername?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        val isUserMention = !usernameMention.isNullOrBlank() &&
                            incoming.body.contains(usernameMention, ignoreCase = true)
                        val isStaffMention = snapshot.isCurrentUserStaff &&
                            incoming.body.contains("@staff", ignoreCase = true)

                        if ((isReplyToMe || isUserMention || isStaffMention) && senderId != selfId) {
                            _uiState.update { s ->
                                val nextMentions = if (incoming.id in s.unreadMentionIds) s.unreadMentionIds else s.unreadMentionIds + incoming.id
                                s.copy(unreadMentionIds = nextMentions)
                            }
                        }

                        // Background / other screens: system notify for replies & @mentions.
                        if (!screenActive && selfId != null && senderId != selfId) {
                            if (isReplyToMe || isUserMention || isStaffMention) {
                                val title = when {
                                    isStaffMention -> "${incoming.username} tagged @staff"
                                    isReplyToMe -> "${incoming.username} replied"
                                    else -> "${incoming.username} mentioned you"
                                }
                                val body = incoming.body.take(120).ifBlank { "New message in Community Chat" }
                                com.r3ap3redit.anisurgex.platform.postLocalChatNotification(
                                    title = title,
                                    body = body,
                                    messageId = incoming.id,
                                )
                            }
                            _uiState.update {
                                it.copy(unreadCount = (it.unreadCount + 1).coerceAtMost(99))
                            }
                        }
                    }

                    is ChatLiveEvent.Typing -> {
                        val selfId = _uiState.value.currentUserId
                        _uiState.update { state ->
                            state.copy(
                                typingUsers = event.users.filter { it.userId != selfId },
                            )
                        }
                    }

                    is ChatLiveEvent.ReadReceipt -> {
                        _uiState.update { state ->
                            val existing = state.readReceipts.toMutableList()
                            existing.removeAll { it.messageId == event.receipt.messageId && it.readByUserId == event.receipt.readByUserId }
                            existing.add(event.receipt)
                            state.copy(readReceipts = existing.takeLast(200))
                        }
                    }

                    is ChatLiveEvent.Pinned -> {
                        _uiState.update { state ->
                            state.copy(
                                pinnedMessage = event.pinned,
                            )
                        }
                    }

                    is ChatLiveEvent.Delete -> {
                        _uiState.update { state ->
                            state.copy(
                                messages = state.messages.filter { it.id != event.messageId },
                            )
                        }
                    }

                    is ChatLiveEvent.Reaction -> {
                        applyReactionUpdate(
                            messageId = event.messageId,
                            remote = event.reactions,
                            toggledEmoji = event.emoji,
                            reactorUserId = event.reactorUserId,
                            added = event.added,
                        )
                    }

                    is ChatLiveEvent.Slowmode -> {
                        _uiState.update { it.copy(slowmodeSeconds = event.seconds.coerceAtLeast(0)) }
                    }

                    is ChatLiveEvent.Announcement -> {
                        _uiState.update { it.copy(staffAnnouncement = event.text?.takeIf { t -> t.isNotBlank() }) }
                    }

                    is ChatLiveEvent.Moderated -> {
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
                        if (notice != null) {
                            _uiState.update { it.copy(error = notice) }
                        }
                    }
                }
            }
        }
    }

    private fun detectStaffStatus(messages: List<ChatMessage>) {
        val newStaff = messages.filter { it.isStaff && it.username.isNotBlank() }
            .map { it.username.lowercase() }
            .toSet()
        val selfId = _uiState.value.currentUserId
        val isSelfStaff = selfId != null && messages.any { it.userId == selfId && it.isStaff }
        if (isSelfStaff) {
            isCurrentUserStaff = true
        }
        _uiState.update { state ->
            state.copy(
                isCurrentUserStaff = isCurrentUserStaff || isSelfStaff,
                knownStaffUsernames = state.knownStaffUsernames + newStaff,
            )
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            val result = chatService.deleteMessage(messageId)
            result.onFailure { e ->
                _uiState.update { it.copy(error = e.message ?: "Failed to delete") }
            }
        }
    }

    /** Toggle a community-chat emoji reaction (REST). Optimistic UI; REST is authoritative. */
    fun toggleReaction(messageId: String, emoji: String) {
        if (messageId.isBlank() || emoji.isBlank()) return
        if (_uiState.value.needsAuth) return
        viewModelScope.launch {
            // Optimistic local toggle
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id != messageId) msg
                        else msg.copy(reactions = optimisticToggleReaction(msg.reactions, emoji))
                    },
                )
            }
            chatService.toggleReaction(messageId, emoji).fold(
                onSuccess = { reactions ->
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id != messageId) msg
                                else msg.copy(reactions = reactions)
                            },
                        )
                    }
                },
                onFailure = { e ->
                    // Revert by re-applying opposite optimistic toggle
                    _uiState.update { state ->
                        state.copy(
                            error = e.message ?: "Failed to react",
                            messages = state.messages.map { msg ->
                                if (msg.id != messageId) msg
                                else msg.copy(reactions = optimisticToggleReaction(msg.reactions, emoji))
                            },
                        )
                    }
                },
            )
        }
    }

    private fun optimisticToggleReaction(
        current: List<com.r3ap3redit.anisurgex.data.models.ChatReaction>,
        emoji: String,
    ): List<com.r3ap3redit.anisurgex.data.models.ChatReaction> {
        val existing = current.find { it.emoji == emoji }
        return if (existing?.reactedByMe == true) {
            val nextCount = (existing.count - 1).coerceAtLeast(0)
            if (nextCount == 0) current.filter { it.emoji != emoji }
            else current.map {
                if (it.emoji == emoji) it.copy(count = nextCount, reactedByMe = false) else it
            }
        } else if (existing != null) {
            current.map {
                if (it.emoji == emoji) it.copy(count = it.count + 1, reactedByMe = true) else it
            }
        } else {
            current + com.r3ap3redit.anisurgex.data.models.ChatReaction(
                emoji = emoji,
                count = 1,
                reactedByMe = true,
            )
        }.sortedWith(compareByDescending<com.r3ap3redit.anisurgex.data.models.ChatReaction> { it.count }.thenBy { it.emoji })
    }

    private fun applyReactionUpdate(
        messageId: String,
        remote: List<com.r3ap3redit.anisurgex.data.models.ChatReactionCount>,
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
                    val next = remote.map { r ->
                        com.r3ap3redit.anisurgex.data.models.ChatReaction(
                            emoji = r.emoji,
                            count = r.count,
                            reactedByMe = r.emoji in mine,
                        )
                    }.sortedWith(
                        compareByDescending<com.r3ap3redit.anisurgex.data.models.ChatReaction> { it.count }
                            .thenBy { it.emoji },
                    )
                    msg.copy(reactions = next)
                },
            )
        }
    }

    fun pinMessage(messageId: String, pin: Boolean = true) {
        viewModelScope.launch {
            chatService.togglePinMessage(messageId, pin).fold(
                onSuccess = { pinned ->
                    _uiState.update { it.copy(pinnedMessage = pinned) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(error = e.message ?: "Failed to pin message") }
                },
            )
        }
    }

    fun dismissPinnedMessage(messageId: String) {
        _uiState.update { it.copy(dismissedPinId = messageId) }
    }

    private fun mergeMessages(
        existing: List<ChatMessage>,
        incoming: List<ChatMessage>,
    ): List<ChatMessage> {
        if (incoming.isEmpty()) return existing
        val snapshot = _uiState.value
        val byId = linkedMapOf<String, ChatMessage>()
        for (m in existing) {
            if (m.id.isNotBlank()) byId[m.id] = enrichOwnMessage(m, snapshot)
        }
        for (m in incoming) {
            if (m.id.isBlank()) continue
            val prev = byId[m.id]
            // Keep existing reaction chips if a re-delivered message omits them.
            val merged = if (
                prev != null &&
                m.reactions.isEmpty() &&
                prev.reactions.isNotEmpty()
            ) {
                m.copy(reactions = prev.reactions)
            } else {
                m
            }
            byId[m.id] = enrichOwnMessage(merged, snapshot)
        }
        return byId.values.sortedBy { it.createdAt }
    }

    /**
     * When a user equips a new frame/PFP, BFF puts the live cosmetics on new messages.
     * Copy those onto all on-screen messages from the same user so older bubbles update.
     */
    private fun applyLatestUserCosmetics(
        messages: List<ChatMessage>,
        sources: List<ChatMessage>,
    ): List<ChatMessage> {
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
                latest[uid] = Cosmetics(
                    avatarUrl = m.avatarUrl,
                    avatarFrameUrl = m.avatarFrameUrl,
                    avatarOuterUrl = m.avatarOuterUrl,
                    username = m.username,
                    createdAt = m.createdAt,
                )
            }
        }
        if (latest.isEmpty()) return messages
        return messages.map { m ->
            val c = latest[m.userId] ?: return@map m
            val nextAvatar = c.avatarUrl?.takeIf { it.isNotBlank() } ?: m.avatarUrl
            val nextName = c.username.takeIf { it.isNotBlank() } ?: m.username
            if (
                m.avatarUrl == nextAvatar &&
                m.avatarFrameUrl == c.avatarFrameUrl &&
                m.avatarOuterUrl == c.avatarOuterUrl &&
                m.username == nextName
            ) {
                m
            } else {
                m.copy(
                    avatarUrl = nextAvatar,
                    avatarFrameUrl = c.avatarFrameUrl,
                    avatarOuterUrl = c.avatarOuterUrl,
                    username = nextName,
                )
            }
        }
    }

    /**
     * Send a raw JSON message over the active WebSocket. Used for typing_start/typing_stop events.
     */
    private fun sendWsEvent(json: String) {
        wsJob?.let {
            if (it.isActive) {
                viewModelScope.launch {
                    chatService.sendLiveRaw(json)
                }
            }
        }
    }

    /**
     * Send read receipts for messages visible on screen. Called from the UI layer
     * whenever visibleMessageIds changes.
     */
    fun onVisibleMessagesChanged(visibleIds: Set<String>) {
        val state = _uiState.value
        val selfId = state.currentUserId
        if (visibleIds.isEmpty()) return

        // Always advance last-seen from what's on screen — no need to tap the down-arrow.
        // (Even before auth settles we persist watermark when possible.)
        val latestVisible = state.messages
            .asReversed()
            .firstOrNull { it.id in visibleIds }
            ?.id
        if (!latestVisible.isNullOrBlank()) {
            markMessagesSeenThrough(latestVisible)
        }

        if (selfId.isNullOrBlank()) return
        val newIds = visibleIds.filter { id ->
            id.isNotBlank() && id !in sentReadReceipts
        }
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

    /**
     * Persist last-seen watermark and clear first-unread once the user reaches the end
     * (or explicitly jumps to latest).
     */
    fun markMessagesSeenThrough(messageId: String) {
        val id = messageId.trim()
        if (id.isBlank()) return
        val state = _uiState.value
        val msgs = state.messages
        val idx = msgs.indexOfFirst { it.id == id }
        if (idx < 0) return
        val prevIdx = state.lastSeenMessageId?.let { lid ->
            msgs.indexOfFirst { it.id == lid }
        } ?: -1
        if (idx < prevIdx) return // don't move watermark backwards
        // Scrolling past a message marks it (and everything above) as seen.
        // Clear the "new messages" divider once first-unread is at or above the viewport.
        val firstUnreadIdx = state.firstUnreadMessageId?.let { uid ->
            msgs.indexOfFirst { it.id == uid }
        } ?: -1
        val clearUnread = firstUnreadIdx < 0 || idx >= firstUnreadIdx || id == msgs.lastOrNull()?.id
        _uiState.update {
            it.copy(
                lastSeenMessageId = id,
                firstUnreadMessageId = if (clearUnread) null else it.firstUnreadMessageId,
                unreadCount = if (clearUnread) 0 else it.unreadCount,
            )
        }
        viewModelScope.launch {
            runCatching {
                com.r3ap3redit.anisurgex.AppComponent.settingsStore.setChatLastSeenMessageId(id)
            }
        }
    }

    fun markAllChatSeen() {
        val last = _uiState.value.messages.lastOrNull()?.id
        if (!last.isNullOrBlank()) {
            markMessagesSeenThrough(last)
        }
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
        val lastSeen = runCatching {
            com.r3ap3redit.anisurgex.AppComponent.settingsStore.chatLastSeenMessageIdFlow.first()
        }.getOrNull().orEmpty()
        if (lastSeen.isBlank()) {
            _uiState.update {
                it.copy(lastSeenMessageId = null, firstUnreadMessageId = null)
            }
            return
        }
        val lastIdx = messages.indexOfFirst { it.id == lastSeen }
        val firstUnread = if (lastIdx < 0) {
            // Last-seen is older than this page. Open at latest instead.
            null
        } else {
            messages.getOrNull(lastIdx + 1)?.id
        }
        _uiState.update {
            it.copy(
                lastSeenMessageId = lastSeen,
                firstUnreadMessageId = firstUnread,
            )
        }
    }
}
