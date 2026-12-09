package com.r3ap3redit.anisurgex.screens.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Instant
import com.r3ap3redit.anisurgex.data.models.Announcement
import com.r3ap3redit.anisurgex.data.models.AnnouncementCreatePoll
import com.r3ap3redit.anisurgex.data.models.AnnouncementCreatePollOption
import com.r3ap3redit.anisurgex.data.models.AnnouncementCreateRequest
import com.r3ap3redit.anisurgex.data.models.AnnouncementPoll
import com.r3ap3redit.anisurgex.data.models.AnnouncementPollOption
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.data.services.AnnouncementService
import com.r3ap3redit.anisurgex.data.services.AuthService
import com.r3ap3redit.anisurgex.data.services.ChatService
import com.r3ap3redit.anisurgex.data.services.HomeService
import com.r3ap3redit.anisurgex.data.services.NotificationService
import com.r3ap3redit.anisurgex.data.services.SettingsStore
import com.r3ap3redit.anisurgex.data.services.WatchlistService
import com.r3ap3redit.anisurgex.platform.ChatImagePick

enum class NotificationTab(val label: String) {
    Anime("Anime"),
    Community("Community"),
    Team("Notifications"),
}

enum class CommunityNoticeType(
    val label: String,
    val compactLabel: String,
    val badgeColorHex: Long,
) {
    Pinned("Pinned Message", "Pinned", 0xFFF59E0B),
    Announcement("Chat Announcement", "Notice", 0xFFE50914),
    Mention("Tagged You", "Tagged", 0xFF3B82F6),
    Reply("Replied to You", "Reply", 0xFF10B981),
    StaffTag("Staff Tag", "Staff", 0xFF8B5CF6),
}

data class AnimeEpisodeRelease(
    val animeId: String,
    val title: String,
    val posterUrl: String?,
    val episodeNumber: Int,
    val latestEpisode: String?,
    val format: String?,
    val airTime: String?,
    val anilistId: Int? = null,
    val malId: Int? = null,
    val isRead: Boolean = false,
)

data class CommunityMentionItem(
    val id: String,
    val type: CommunityNoticeType,
    val authorUsername: String,
    val authorAvatarUrl: String?,
    val authorFrameUrl: String? = null,
    val snippet: String,
    val contextType: String = "Global Chat",
    val timestamp: String,
    val targetMessageId: String?,
    val isRead: Boolean = false,
)

data class AnnouncementComposerState(
    val open: Boolean = false,
    val title: String = "",
    val body: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    val pinned: Boolean = false,
    val publishNow: Boolean = true,
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val uploadingImage: Boolean = false,
)

data class AnnouncementsUiState(
    val selectedTab: NotificationTab = NotificationTab.Anime,
    val isLoading: Boolean = false,
    val isRefreshingStatus: Boolean = false,
    // Team announcements
    val announcements: List<Announcement> = emptyList(),
    val unreadCount: Int = 0,
    val latestId: String? = null,
    val hasMore: Boolean = false,
    val isStaff: Boolean = false,
    // Anime releases
    val animeReleases: List<AnimeEpisodeRelease> = emptyList(),
    val isLoadingAnime: Boolean = false,
    // Community mentions
    val communityMentions: List<CommunityMentionItem> = emptyList(),
    val isLoadingCommunity: Boolean = false,
    // General
    val error: String? = null,
    val toast: String? = null,
    val composer: AnnouncementComposerState = AnnouncementComposerState(),
    val saving: Boolean = false,
)

class AnnouncementsViewModel(
    private val announcementService: AnnouncementService,
    private val chatService: ChatService,
    private val homeService: HomeService,
    private val authService: AuthService,
    private val settingsStore: SettingsStore,
    private val notificationService: NotificationService,
    private val watchlistService: WatchlistService? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AnnouncementsUiState())
    val uiState: StateFlow<AnnouncementsUiState> = _uiState.asStateFlow()

    /** animeId → last dismissed episode (server, with local fallback). */
    private var animeReadEpisodes: Map<String, Int> = emptyMap()

    // No init { loadAll() }: the VM is constructed eagerly at App root, and three
    // network calls there raced the splash session check + home fetch. Tabs lazy-load
    // in [selectTab] and `load(force)` covers pull-to-refresh.

    fun selectTab(tab: NotificationTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            NotificationTab.Anime -> if (_uiState.value.animeReleases.isEmpty()) loadAnimeReleases()
            NotificationTab.Community -> if (_uiState.value.communityMentions.isEmpty()) loadCommunityMentions()
            NotificationTab.Team -> {
                if (_uiState.value.announcements.isEmpty()) loadAnnouncements() else markAllRead()
            }
        }
    }

    fun loadAll(force: Boolean = false) {
        loadAnnouncements(force)
        loadAnimeReleases(force)
        loadCommunityMentions(force)
    }

    fun refreshStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingStatus = true) }
            val status = announcementService.getStatus()
            _uiState.update {
                it.copy(
                    isRefreshingStatus = false,
                    unreadCount = status?.unreadCount ?: it.unreadCount,
                    latestId = status?.latestId ?: it.latestId,
                )
            }
        }
    }

    fun load(force: Boolean = false) {
        loadAll(force)
    }

    fun loadAnnouncements(force: Boolean = false) {
        if (_uiState.value.isLoading && !force) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            announcementService.list(includeDrafts = true)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            announcements = response.announcements,
                            hasMore = response.hasMore,
                            unreadCount = response.unreadCount,
                            isStaff = response.isStaff,
                            error = null,
                        )
                    }
                    // Reading Anime or Community must not silently clear Team notices.
                    if (_uiState.value.selectedTab == NotificationTab.Team) markAllRead()
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Failed to load announcements",
                        )
                    }
                }
        }
    }

    fun loadAnimeReleases(force: Boolean = false) {
        if (_uiState.value.isLoadingAnime && !force) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAnime = true) }
            try {
                val latest = homeService.fetchLatestAired(limit = 50)
                val releases = latest?.episodes?.mapNotNull { item ->
                    val epNum = item.episode?.episodeNumber
                        ?: item.episodes
                        ?: item.episodesTotal
                        ?: 1
                    val title = item.title.english.ifBlank {
                        item.title.romaji.ifBlank { item.title.userPreferred }
                    }.ifBlank { "Episode $epNum" }
                    val poster = item.coverImage.bestUrl.takeIf { it.isNotBlank() }
                        ?: item.bannerImage.takeIf { it.isNotBlank() }
                    AnimeEpisodeRelease(
                        animeId = item.animeId.ifBlank { item.title.romaji },
                        title = title,
                        posterUrl = poster,
                        episodeNumber = epNum,
                        latestEpisode = "Episode $epNum",
                        format = item.format.takeIf { it.isNotBlank() },
                        airTime = "Recently released",
                        anilistId = item.anilistId,
                        malId = item.malId,
                    )
                }.orEmpty()
                val watchlistMatches = fetchWatchlistMatches()
                val myReleases = releases.filter { matchesWatchlist(it, watchlistMatches) }
                refreshAnimeReads(myReleases)
                _uiState.update {
                    it.copy(
                        isLoadingAnime = false,
                        animeReleases = visibleAnimeReleases(myReleases),
                    )
                }
            } catch (e: Exception) {
                println("[AnnouncementsVM] loadAnimeReleases error: ${e.message}")
                _uiState.update { it.copy(isLoadingAnime = false) }
            }
        }
    }

    /**
     * Ids of the user's watchlist entries (excluding the DROPPED folder, matching
     * the server-side push job). Null when the watchlist can't be fetched —
     * callers then keep the previous behavior instead of showing everyone's anime.
     */
    private suspend fun fetchWatchlistMatches(): Map<String, String>? {
        val service = watchlistService ?: return null
        val entries = runCatching { service.getWatchlist(limit = 200)?.entries.orEmpty() }
            .getOrDefault(emptyList())
        if (entries.isEmpty()) return null
        val matches = mutableMapOf<String, String>()
        for (entry in entries) {
            if (entry.displayFolder == "DROPPED") continue
            entry.effectiveAnimeId.takeIf { it.isNotBlank() }?.let { matches[it] = it }
            entry.anime.animeId.takeIf { it.isNotBlank() }?.let { matches[it] = it }
            entry.anime.anilistId?.let { matches["anilist:$it"] = it.toString() }
            entry.anime.malId?.let { matches["mal:$it"] = it.toString() }
        }
        return matches
    }

    private fun matchesWatchlist(release: AnimeEpisodeRelease, watchlist: Map<String, String>?): Boolean {
        // Without a watchlist we can't tell what's "mine" — show nothing rather
        // than the whole site feed, so this tab only ever reflects the user's list.
        if (watchlist == null) return false
        if (release.animeId in watchlist) return true
        release.anilistId?.let { if ("anilist:$it" in watchlist) return true }
        release.malId?.let { if ("mal:$it" in watchlist) return true }
        return false
    }

    fun loadCommunityMentions(force: Boolean = false) {
        if (_uiState.value.isLoadingCommunity && !force) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCommunity = true) }
            try {
                val user = (authService.authState.value as? SessionCheckResult.Valid)?.user
                val myName = user?.username?.trim()?.lowercase().orEmpty()
                val myId = user?.id?.trim().orEmpty()
                val isStaffUser = user?.isStaff == true

                val items = mutableListOf<CommunityMentionItem>()
                val pinnedItems = mutableListOf<CommunityMentionItem>()

                // Room-wide announcements do not have a concrete chat message id, so they
                // belong in the Team/room banners rather than this exact-message inbox.
                // Keeping them here made a tap open the chat at an arbitrary position.
                val room = chatService.fetchRoom()
                if (room != null) {
                    room.pinned?.let { pinned ->
                        if (pinned.messageId.isNotBlank() && pinned.body.isNotBlank()) {
                            pinnedItems.add(
                                CommunityMentionItem(
                                    id = "room-pinned-${pinned.messageId}",
                                    type = CommunityNoticeType.Pinned,
                                    authorUsername = pinned.username.ifBlank { "Staff" },
                                    authorAvatarUrl = pinned.avatarUrl,
                                    authorFrameUrl = null,
                                    snippet = pinned.body,
                                    contextType = "Pinned in Global Chat",
                                    timestamp = "Pinned Notice",
                                    targetMessageId = pinned.messageId,
                                )
                            )
                        }
                    }
                }

                // 2. Chat history strictly filtered for tagged mentions and direct replies
                val history = chatService.fetchHistory(limit = 80)
                val messages = history?.messages.orEmpty().sortedByDescending { message ->
                    runCatching { Instant.parse(message.createdAt).toEpochMilliseconds() }
                        .getOrDefault(Long.MIN_VALUE)
                }
                for (msg in messages) {
                    val text = msg.body
                    val isDirectMention = myName.isNotBlank() && text.contains("@$myName", ignoreCase = true)
                    val isReplyToMe = (myId.isNotBlank() && msg.replyTo?.userId == myId) ||
                                      (myName.isNotBlank() && msg.replyTo?.username?.equals(myName, ignoreCase = true) == true)
                    val isStaffTag = isStaffUser && (text.contains("@staff", ignoreCase = true) || text.contains("@admin", ignoreCase = true) || text.contains("@mods", ignoreCase = true))

                    if (isDirectMention || isReplyToMe || isStaffTag) {
                        val noticeType = when {
                            isDirectMention -> CommunityNoticeType.Mention
                            isReplyToMe -> CommunityNoticeType.Reply
                            else -> CommunityNoticeType.StaffTag
                        }
                        if (items.none { it.targetMessageId == msg.id }) {
                            items.add(
                                CommunityMentionItem(
                                    id = "msg-${msg.id}",
                                    type = noticeType,
                                    authorUsername = msg.username.ifBlank { "Community Member" },
                                    authorAvatarUrl = msg.effectiveAvatarUrl,
                                    authorFrameUrl = msg.avatarFrameUrl,
                                    snippet = text,
                                    contextType = "Global Chat",
                                    timestamp = formatAnnouncementDate(msg.createdAt),
                                    targetMessageId = msg.id,
                                )
                            )
                        }
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoadingCommunity = false,
                        // Real notifications are strictly newest-first. A room pin remains
                        // available after them and still carries its exact target message id.
                        communityMentions = items + pinnedItems.filter { pin ->
                            items.none { it.targetMessageId == pin.targetMessageId }
                        },
                    )
                }
            } catch (e: Exception) {
                println("[AnnouncementsVM] loadCommunityMentions error: ${e.message}")
                _uiState.update { it.copy(isLoadingCommunity = false) }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || !state.hasMore || state.announcements.isEmpty()) return
        val before = state.announcements.lastOrNull { it.publishedAt != null }?.publishedAt ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            announcementService.list(before = before, includeDrafts = state.isStaff)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            announcements = it.announcements + response.announcements,
                            hasMore = response.hasMore,
                            unreadCount = response.unreadCount,
                            isStaff = response.isStaff,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, toast = e.message ?: "Failed to load more")
                    }
                }
        }
    }

    fun markAnimeRead(animeId: String, episodeNumber: Int = 0) {
        val ep = episodeNumber.coerceAtLeast(
            _uiState.value.animeReleases.firstOrNull { it.animeId == animeId }?.episodeNumber ?: 0,
        )
        rememberAnimeRead(animeId, ep)
        _uiState.update { state ->
            state.copy(animeReleases = visibleAnimeReleases(state.animeReleases))
        }
        viewModelScope.launch {
            settingsStore.setAnimeNotificationRead(animeId)
            // Retry once so a failed POST doesn't resurrect the item on next load.
            if (!notificationService.markAnimeRead(animeId, ep)) {
                notificationService.markAnimeRead(animeId, ep)
            }
        }
    }

    fun markCommunityRead(id: String) {
        _uiState.update { state -> state.copy(communityMentions = state.communityMentions.map { if (it.id == id) it.copy(isRead = true) else it }) }
    }

    fun markTeamRead(id: String) {
        _uiState.update { state -> state.copy(announcements = state.announcements.map { if (it.id == id) it.copy(read = true) else it }, unreadCount = state.unreadCount - if (state.announcements.any { it.id == id && !it.read }) 1 else 0) }
        viewModelScope.launch {
            announcementService.markRead(id)
        }
    }

    /** Marks every notification in the currently selected tab as read. */
    fun markAllRead() {
        when (_uiState.value.selectedTab) {
            NotificationTab.Anime -> markAllAnimeRead()
            NotificationTab.Community -> _uiState.update { state ->
                state.copy(communityMentions = state.communityMentions.map { it.copy(isRead = true) })
            }
            NotificationTab.Team -> markAllTeamRead()
        }
    }

    private fun markAllTeamRead() {
        _uiState.update { state ->
            state.copy(announcements = state.announcements.map { it.copy(read = true) })
        }
        viewModelScope.launch {
            announcementService.markAllRead().onSuccess { response ->
                _uiState.update { it.copy(unreadCount = response.unreadCount) }
            }
        }
    }

    private fun markAllAnimeRead() {
        val animeBatch = _uiState.value.animeReleases.map {
            NotificationService.AnimeNotificationRead(it.animeId, it.episodeNumber)
        }
        if (animeBatch.isEmpty()) return
        animeBatch.forEach { rememberAnimeRead(it.animeId, it.episodeNumber) }
        _uiState.update { state -> state.copy(animeReleases = emptyList()) }
        viewModelScope.launch {
            animeBatch.forEach { settingsStore.setAnimeNotificationRead(it.animeId) }
            // Retry once: a lost POST would resurrect everything on next load.
            val sent = notificationService.markAnimeReads(animeBatch)
            if (!sent) notificationService.markAnimeReads(animeBatch)
        }
    }

    private fun rememberAnimeRead(animeId: String, episodeNumber: Int) {
        if (animeId.isBlank()) return
        val current = animeReadEpisodes[animeId] ?: 0
        animeReadEpisodes = animeReadEpisodes + (animeId to maxOf(current, episodeNumber))
    }

    private fun isAnimeDismissed(release: AnimeEpisodeRelease): Boolean {
        val last = animeReadEpisodes[release.animeId] ?: return false
        return release.episodeNumber <= last
    }

    private fun visibleAnimeReleases(releases: List<AnimeEpisodeRelease>): List<AnimeEpisodeRelease> =
        releases.filterNot(::isAnimeDismissed)

    private suspend fun refreshAnimeReads(releases: List<AnimeEpisodeRelease>) {
        val remoteMap = notificationService.fetchAnimeReads()
            .associate { it.animeId to it.episodeNumber }
            .toMutableMap()
        val localIds = runCatching { settingsStore.readAnimeNotificationIdsFlow.first() }
            .getOrDefault(emptySet())
        for (id in localIds) {
            if (id in remoteMap) continue
            val ep = releases.filter { it.animeId == id }.maxOfOrNull { it.episodeNumber } ?: continue
            remoteMap[id] = ep
        }
        animeReadEpisodes = remoteMap
    }

    fun toggleUpvote(id: String) {
        val current = _uiState.value.announcements.firstOrNull { it.id == id } ?: return
        _uiState.update { state ->
            state.copy(
                announcements = state.announcements.map {
                    if (it.id == id) {
                        it.copy(
                            upvoted = !it.upvoted,
                            upvoteCount = (it.upvoteCount + if (it.upvoted) -1 else 1).coerceAtLeast(0),
                        )
                    } else it
                },
            )
        }
        viewModelScope.launch {
            announcementService.toggleUpvote(id)
                .onSuccess { response ->
                    _uiState.update { state ->
                        state.copy(
                            announcements = state.announcements.map {
                                if (it.id == id) it.copy(upvoted = response.upvoted, upvoteCount = response.upvoteCount) else it
                            },
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { state ->
                        state.copy(
                            announcements = state.announcements.map { if (it.id == id) current else it },
                            toast = e.message ?: "Could not update vote",
                        )
                    }
                }
        }
    }

    fun votePoll(announcementId: String, optionId: String) {
        viewModelScope.launch {
            announcementService.votePoll(announcementId, optionId)
                .onSuccess { response ->
                    _uiState.update { state ->
                        state.copy(
                            announcements = state.announcements.map { announcement ->
                                if (announcement.id != announcementId) return@map announcement
                                val poll = announcement.poll ?: return@map announcement
                                val counts = response.options.associateBy { it.id }
                                announcement.copy(
                                    poll = AnnouncementPoll(
                                        question = poll.question,
                                        myOptionId = response.myOptionId,
                                        options = poll.options.map { option ->
                                            AnnouncementPollOption(
                                                id = option.id,
                                                text = option.text,
                                                votes = counts[option.id]?.votes ?: option.votes,
                                            )
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(toast = e.message ?: "Could not vote in poll") }
                }
        }
    }

    fun openComposer() {
        _uiState.update { it.copy(composer = it.composer.copy(open = true)) }
    }

    fun dismissComposer() {
        _uiState.update { it.copy(composer = AnnouncementComposerState()) }
    }

    fun updateComposer(transform: (AnnouncementComposerState) -> AnnouncementComposerState) {
        _uiState.update { it.copy(composer = transform(it.composer)) }
    }

    fun addPollOption() {
        _uiState.update {
            val options = it.composer.pollOptions
            if (options.size >= 6) return@update it.copy(toast = "Polls can have up to 6 options")
            it.copy(composer = it.composer.copy(pollOptions = options + ""))
        }
    }

    fun removePollOption(index: Int) {
        _uiState.update {
            it.copy(composer = it.composer.copy(pollOptions = it.composer.pollOptions.filterIndexed { i, _ -> i != index }))
        }
    }

    fun updatePollOption(index: Int, value: String) {
        _uiState.update {
            it.copy(
                composer = it.composer.copy(
                    pollOptions = it.composer.pollOptions.mapIndexed { i, option -> if (i == index) value else option },
                ),
            )
        }
    }

    fun uploadImage(pick: ChatImagePick?) {
        if (pick == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(composer = it.composer.copy(uploadingImage = true)) }
            chatService.uploadChatImage(pick)
                .onSuccess { image ->
                    _uiState.update {
                        it.copy(
                            composer = it.composer.copy(imageUrl = image.url, uploadingImage = false),
                            toast = "Image attached",
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            composer = it.composer.copy(uploadingImage = false),
                            toast = e.message ?: "Image upload failed",
                        )
                    }
                }
        }
    }

    fun saveAnnouncement() {
        val composer = _uiState.value.composer
        val title = composer.title.trim()
        val body = composer.body.trim()
        if (title.length < 3 || body.isBlank()) {
            _uiState.update { it.copy(toast = "Add a title and body first") }
            return
        }
        val image = composer.imageUrl.trim().takeIf { it.isNotBlank() }
        val video = composer.videoUrl.trim().takeIf { it.isNotBlank() }
        if ((image != null && !image.startsWith("http")) || (video != null && !video.startsWith("http"))) {
            _uiState.update { it.copy(toast = "Media links must start with http") }
            return
        }
        val pollOptions = composer.pollOptions.map { it.trim() }.filter { it.isNotBlank() }
        if (composer.pollOptions.isNotEmpty() && pollOptions.size < 2) {
            _uiState.update { it.copy(toast = "A poll needs at least 2 choices") }
            return
        }
        val poll = if (pollOptions.size >= 2) {
            AnnouncementCreatePoll(
                question = composer.pollQuestion.trim().takeIf { it.isNotBlank() },
                options = pollOptions.take(6).mapIndexed { index, text ->
                    AnnouncementCreatePollOption(id = "opt-${index + 1}", text = text)
                },
            )
        } else null
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, toast = null) }
            announcementService.create(
                AnnouncementCreateRequest(
                    title = title,
                    body = body,
                    status = if (composer.publishNow) "published" else "draft",
                    pinned = composer.pinned,
                    imageUrl = image,
                    videoUrl = video,
                    poll = poll,
                ),
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        saving = false,
                        composer = AnnouncementComposerState(),
                        toast = "Announcement posted",
                    )
                }
                loadAnnouncements(force = true)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(saving = false, toast = e.message ?: "Could not post announcement")
                }
            }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toast = null) }
    }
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
