package com.r3ap3redit.anisurgex.screens.w2g

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.FALLBACK_SERVERS
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.Sticker
import com.r3ap3redit.anisurgex.data.models.StickerMessage
import com.r3ap3redit.anisurgex.data.models.StreamHeaders
import com.r3ap3redit.anisurgex.data.models.W2gRoomCreateRequest
import com.r3ap3redit.anisurgex.data.models.W2gPlayerState
import com.r3ap3redit.anisurgex.data.models.W2gRoomDetail
import com.r3ap3redit.anisurgex.data.models.W2gRoomMember
import com.r3ap3redit.anisurgex.data.models.W2gRoomSummary
import com.r3ap3redit.anisurgex.data.models.SubtitleData
import com.r3ap3redit.anisurgex.data.models.W2gRoomUpdateRequest
import com.r3ap3redit.anisurgex.data.models.asHttpHeaderMap
import com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract
import com.r3ap3redit.anisurgex.data.repository.ServerRepository
import com.r3ap3redit.anisurgex.data.services.InfoService
import com.r3ap3redit.anisurgex.data.services.SearchService
import com.r3ap3redit.anisurgex.data.services.SessionStore
import com.r3ap3redit.anisurgex.data.services.StickerService
import com.r3ap3redit.anisurgex.data.services.W2gRoomService
import com.r3ap3redit.anisurgex.data.services.W2gWsClient
import com.r3ap3redit.anisurgex.data.services.toSticker

import com.r3ap3redit.anisurgex.data.models.StreamingData
import com.r3ap3redit.anisurgex.data.models.SourceData
import com.r3ap3redit.anisurgex.data.models.StreamInfo

data class W2gChatMessage(
    val id: String,
    val userId: String,
    val username: String?,
    val avatarUrl: String?,
    val body: String,
    val sticker: StickerMessage? = null,
    val createdAt: String,
)

data class W2gPlaybackSource(
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleData> = emptyList(),
    val streamingData: StreamingData? = null,
)

data class W2gHostPickerState(
    val isOpen: Boolean = false,
    val query: String = "",
    val results: List<AnimeItem> = emptyList(),
    val isSearching: Boolean = false,
    val isApplying: Boolean = false,
    val error: String? = null,
    val selectedAnime: AnimeItem? = null,
    val episode: String = "1",
    val language: String? = null,
    val server: String? = null,
    val servers: List<ServerInfo> = emptyList(),
)

data class W2gUiState(
    val rooms: List<W2gRoomSummary> = emptyList(),
    val searchQuery: String = "",
    val isLoadingRooms: Boolean = false,
    val roomDetail: W2gRoomDetail? = null,
    val playerState: W2gPlayerState = W2gPlayerState(),
    val members: List<W2gRoomMember> = emptyList(),
    val chatMessages: List<W2gChatMessage> = emptyList(),
    val isHost: Boolean = false,
    val isConnected: Boolean = false,
    val playbackSource: W2gPlaybackSource? = null,
    val isLoadingPlayback: Boolean = false,
    val hostPicker: W2gHostPickerState = W2gHostPickerState(),
    val error: String? = null,
    val loadingMessage: String? = null,
    val chatSheetOpen: Boolean = false,
    val stickers: List<Sticker> = emptyList(),
    val stickerCoins: Int = 0,
    val isPremium: Boolean = false,
    val isLoadingStickers: Boolean = false,
    val stickerError: String? = null,
    val purchasingStickerId: String? = null,
    val availableServers: List<ServerInfo> = emptyList(),
) {
    val filteredRooms: List<W2gRoomSummary>
        get() = if (searchQuery.isBlank()) rooms
        else rooms.filter { room ->
            listOf(
                room.roomName,
                room.inviteCode,
                room.hostUsername,
                room.animeTitle,
            ).any { it?.contains(searchQuery, ignoreCase = true) == true }
        }
}

private data class W2gResolvedIds(
    val anilistId: Int?,
    val malId: Int?,
)

class W2gViewModel(
    private val sessionStore: SessionStore,
    private val roomService: W2gRoomService,
    private val searchService: SearchService,
    private val serverRepository: ServerRepository,
    private val infoService: InfoService,
    private val stickerService: StickerService,
) : ViewModel() {
    private val _state = MutableStateFlow(W2gUiState())
    val state: StateFlow<W2gUiState> = _state.asStateFlow()
    private val json = Json { ignoreUnknownKeys = true }

    private var wsClient: W2gWsClient? = null
    private var wsJob: Job? = null
    private var hostPickerSearchJob: Job? = null
    private var roomsRefreshJob: Job? = null
    private var roomSearchJob: Job? = null
    private var playbackLoadJob: Job? = null
    private var playbackSubtitlesJob: Job? = null
    private var currentUserId: String? = null
    private var shouldReconnect = false
    private var reconnectAttempt = 0
    private var reconnectInviteCode: String? = null

    private fun isCurrentUserHost(hostUserId: String?): Boolean {
        val userId = currentUserId?.takeIf { it.isNotBlank() } ?: return false
        return hostUserId == userId
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun anisurgeUserIdFromJwt(token: String?): String? {
        val payload = token
            ?.takeIf { it.isNotBlank() }
            ?.split(".")
            ?.getOrNull(1)
            ?: return null
        return runCatching {
            val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
            val raw = Base64.UrlSafe.decode(padded).decodeToString()
            json.parseToJsonElement(raw).jsonObject["sub"]?.jsonPrimitive?.content
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private suspend fun resolveCurrentUserId(fallbackUserId: String? = null) {
        val stored = sessionStore.get()
        anisurgeUserIdFromJwt(stored?.anisurgeToken)?.let {
            setCurrentUserId(it)
            return
        }
        fallbackUserId?.takeIf { it.isNotBlank() }?.let { setCurrentUserId(it) }
    }

    private fun clearActiveRoom(error: String? = null, loadingMessage: String? = null) {
        _state.value = _state.value.copy(
            roomDetail = null,
            playerState = W2gPlayerState(),
            members = emptyList(),
            chatMessages = emptyList(),
            isHost = false,
            isConnected = false,
            playbackSource = null,
            isLoadingPlayback = false,
            error = error,
            loadingMessage = loadingMessage,
        )
    }

    /**
     * Streaming uses AniList id (`batch_scrape&anilistId=`). Search rows often omit
     * `anilist_id`, so we resolve via details → watch endpoint → numeric slug.
     */
    private suspend fun resolveStreamingIds(
        animeId: String?,
        anilistId: Int?,
        malId: Int?,
    ): W2gResolvedIds {
        val directAnilistId = anilistId?.takeIf { it > 0 }
        val directMalId = malId?.takeIf { it > 0 }
        if (directAnilistId != null) {
            return W2gResolvedIds(directAnilistId, directMalId)
        }

        val slug = animeId?.takeIf { it.isNotBlank() }
        if (slug == null) {
            println("[W2gVM] resolveStreamingIds: no animeId/anilistId")
            return W2gResolvedIds(null, directMalId)
        }

        // 1) /anime/{slug} details (canonical anilist_id)
        val details = runCatching {
            infoService.getAnimeDetails(slug, includeEpisodes = false)
        }.getOrNull()
        var resolvedAnilistId = details?.anilistId?.takeIf { it > 0 }
        var resolvedMalId = directMalId ?: details?.malId?.takeIf { it > 0 }

        // 2) /watch/{slug} — nested anime often carries anilist_id when details are thin
        if (resolvedAnilistId == null) {
            val watch = runCatching { infoService.getWatchInfo(slug) }.getOrNull()
            resolvedAnilistId = watch?.anilistId?.takeIf { it > 0 }
                ?: watch?.anime?.anilistId?.takeIf { it > 0 }
            if (resolvedMalId == null) {
                resolvedMalId = watch?.malId?.takeIf { it > 0 }
                    ?: watch?.anime?.malId?.takeIf { it > 0 }
            }
        }

        // 3) Numeric slug as AniList id (some catalog rows use id as anime_id)
        if (resolvedAnilistId == null) {
            resolvedAnilistId = slug.toIntOrNull()?.takeIf { it > 0 }
        }

        println(
            "[W2gVM] resolveStreamingIds slug=$slug " +
                "anilist=$resolvedAnilistId mal=$resolvedMalId " +
                "detailsAl=${details?.anilistId}",
        )
        return W2gResolvedIds(resolvedAnilistId, resolvedMalId)
    }

    private suspend fun loadPlaybackFor(room: W2gRoomDetail?) {
        playbackSubtitlesJob?.cancel()
        val animeId = room?.animeId?.takeIf { it.isNotBlank() }
        val initialAnilistId = room?.anilistId
        val initialMalId = room?.malId
        val episode = room?.episodeNumber?.takeIf { it > 0 }
        val server = room?.server?.takeIf { it.isNotBlank() }
        val language = room?.language
        val roomStreamUrl = room?.streamUrl?.takeIf { it.isNotBlank() }
        // Fresh rooms have no anime yet — do not attempt stream resolve or set a fake error.
        if (animeId == null || episode == null) {
            _state.value = _state.value.copy(
                playbackSource = null,
                isLoadingPlayback = false,
                error = null,
            )
            return
        }

        // Guests can start playing the shared URL while captions are fetched.
        if (!isCurrentUserHost(room.hostUserId) && roomStreamUrl != null) {
            val headers = room.streamHeaders.orEmpty()
            val source = W2gPlaybackSource(
                url = roomStreamUrl,
                headers = headers,
                streamingData = StreamingData(sources = listOf(SourceData(url = roomStreamUrl, headers = headers)), headers = headers),
            )
            _state.value = _state.value.copy(isLoadingPlayback = false, playbackSource = source, error = null)
            playbackSubtitlesJob = viewModelScope.launch {
                val ids = resolveStreamingIds(animeId, initialAnilistId, initialMalId)
                val id = ids.anilistId ?: return@launch
                val apiSource = (server ?: "anikage").removeSuffix("-dub").removeSuffix(":dub")
                val wantsDub = server?.let { it.endsWith("-dub", true) || it.endsWith(":dub", true) } == true ||
                    language.equals("dub", true)
                val response = infoService.getVideoStream(id, episode, apiSource, ids.malId,
                    requestedLanguage = if (wantsDub) "dub" else "sub")
                val section = (if (wantsDub) response?.dub else response?.sub)?.takeIf { it.streams.isNotEmpty() }
                    ?: if (wantsDub) response?.sub else response?.dub
                val subtitles = section?.let { BatchSubtitleExtract.forPlayback(it, room.quality) }.orEmpty()
                val current = _state.value
                if (current.playbackSource === source && subtitles.isNotEmpty()) {
                    _state.value = current.copy(playbackSource = source.copy(
                        subtitles = subtitles,
                        streamingData = source.streamingData?.copy(subtitles = subtitles),
                    ))
                }
            }
            return
        }

        _state.value = _state.value.copy(isLoadingPlayback = true, playbackSource = null, error = null)
        val resolvedIds = resolveStreamingIds(animeId, initialAnilistId, initialMalId)
        val anilistId = resolvedIds.anilistId
        if (anilistId == null) {
            _state.value = _state.value.copy(
                isLoadingPlayback = false,
                playbackSource = null,
                error = "Could not resolve streaming ID for this anime",
            )
            return
        }
        if (resolvedIds.anilistId != initialAnilistId || resolvedIds.malId != initialMalId) {
            val current = _state.value.roomDetail
            if (current != null && current.inviteCode == room.inviteCode) {
                _state.value = _state.value.copy(
                    roomDetail = current.copy(
                        anilistId = resolvedIds.anilistId,
                        malId = resolvedIds.malId,
                    ),
                )
            }
        }

        val malForStream = resolvedIds.malId
        val requestedServer = server?.takeIf { it.isNotBlank() } ?: "anikage"

        // Candidate server list for failover:
        // Priority: requestedServer, requestedServer base, common reliable batch_scrape servers, then available servers
        val activeServerIds = _state.value.availableServers.map { it.id }.filter { it.isNotBlank() }
        val candidateServers = buildList {
            add(requestedServer)
            if (requestedServer.endsWith("-dub", ignoreCase = true)) {
                add(requestedServer.dropLast(4))
            }
            if (requestedServer.startsWith("anitaku", ignoreCase = true) && requestedServer != "anitaku") {
                add("anitaku")
            }
            val priorityFallbacks = listOf("anikage", "hd1", "hd2", "anikoto-m3", "suzu", "anitaku", "miruro", "2dhive", "allmanga")
            for (id in priorityFallbacks) {
                if (!contains(id)) add(id)
            }
            for (id in activeServerIds) {
                val base = if (id.endsWith("-dub", ignoreCase = true)) id.dropLast(4) else id
                if (!contains(base)) add(base)
            }
        }

        val wantsDub = requestedServer.endsWith("-dub", ignoreCase = true) || language == "dub"
        suspend fun resolveCandidate(candidate: String): com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData? {
            val apiSource = candidate.lowercase().removeSuffix("-dub").removeSuffix(":dub")
            val requestedLanguage = if (wantsDub) "dub" else "sub"
            var resp = infoService.getVideoStream(anilistId, episode, apiSource, malForStream, requestedLanguage)
            if (resp?.sub?.streams.isNullOrEmpty() && resp?.dub?.streams.isNullOrEmpty() &&
                apiSource in setOf("anitaku-1", "anitaku-2")
            ) {
                resp = infoService.getVideoStream(anilistId, episode, "anitaku", malForStream, requestedLanguage)
            }

            var subStreams = resp?.sub
            var dubStreams = resp?.dub

            if (apiSource.equals("suzu", ignoreCase = true)) {
                val embedUrl = subStreams?.episodeId ?: dubStreams?.episodeId
                if (!embedUrl.isNullOrBlank() && embedUrl.startsWith("http", ignoreCase = true)) {
                    val fresh = infoService.fetchSuzuEmbedStreams(embedUrl).orEmpty()
                    if (fresh.isNotEmpty()) {
                        val referer = embedUrl.substringBeforeLast("/", "https://senshi.live")
                        val mapped = fresh.map {
                            StreamInfo(
                                url = it.url,
                                quality = it.status ?: "Auto",
                                headers = StreamHeaders(Referer = referer),
                            )
                        }
                        val dubFresh = mapped.filter { it.quality.equals("Dub", ignoreCase = true) }
                        val subFresh = mapped.filter { !it.quality.equals("Dub", ignoreCase = true) }
                        if (subFresh.isNotEmpty()) subStreams = (subStreams ?: com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData()).copy(streams = subFresh)
                        if (dubFresh.isNotEmpty()) dubStreams = (dubStreams ?: com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData()).copy(streams = dubFresh)
                    }
                }
            }

            currentCoroutineContext().ensureActive()
            val preferred = if (wantsDub) dubStreams else subStreams
            val alternate = if (wantsDub) subStreams else dubStreams
            return preferred?.takeIf { it.streams.any { stream -> stream.url.isNotBlank() } }
                ?: alternate?.takeIf { it.streams.any { stream -> stream.url.isNotBlank() } }
        }

        suspend fun probe(candidate: String) = try {
            withTimeoutOrNull(8_000L) { resolveCandidate(candidate)?.let { candidate to it } }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

        val candidates = candidateServers.distinctBy { it.lowercase().removeSuffix("-dub").removeSuffix(":dub") }
        var resolved = probe(candidates.first())
        for (batch in candidates.drop(1).chunked(4)) {
            if (resolved != null) break
            resolved = coroutineScope {
                val probes = batch.map { candidate -> async { probe(candidate) } }
                try {
                    // Overlap requests while respecting the room's server priority.
                    probes.firstNotNullOfOrNull { it.await() }
                } finally {
                    probes.forEach { it.cancel() }
                }
            }
        }
        currentCoroutineContext().ensureActive()

        val workingServer = resolved?.first ?: requestedServer
        val section = resolved?.second
        val foundStream = section?.streams?.firstOrNull { it.url.isNotBlank() }
        val resolvedUrl = foundStream?.url
        val resolvedHeaders = foundStream?.headers.asHttpHeaderMap()
        val resolvedSubtitles = section?.let { BatchSubtitleExtract.forPlayback(it, room.quality) }.orEmpty()
        val foundStreamingData = section?.let {
            StreamingData(
                sources = it.streams.map { stream ->
                    SourceData(quality = stream.quality, url = stream.url, headers = stream.headers.asHttpHeaderMap())
                },
                subtitles = resolvedSubtitles,
                intro = it.intro,
                outro = it.outro,
                headers = resolvedHeaders,
            )
        }
        _state.value = _state.value.copy(
            isLoadingPlayback = false,
            playbackSource = resolvedUrl?.let { W2gPlaybackSource(it, resolvedHeaders, resolvedSubtitles, foundStreamingData) },
            error = if (foundStream == null) "No active streams found for episode $episode. Try another anime or episode." else null,
        )

        // Host: store resolved stream URL & working server on the room so late joiners can use it
        if (resolvedUrl != null && isCurrentUserHost(room.hostUserId)) {
            val detail = _state.value.roomDetail
            if (detail != null) {
                _state.value = _state.value.copy(
                    roomDetail = detail.copy(
                        streamUrl = resolvedUrl,
                        streamHeaders = resolvedHeaders,
                        server = workingServer,
                    ),
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        roomSearchJob?.cancel()
        roomSearchJob = viewModelScope.launch {
            delay(if (query.isBlank()) 0 else 250)
            loadRooms()
        }
    }

    private suspend fun refreshRooms() {
        _state.value = _state.value.copy(isLoadingRooms = true, error = null)
        val response = roomService.listRooms(query = _state.value.searchQuery.takeIf { it.isNotBlank() })
        println("[W2gViewModel] loaded rooms count=${response?.rooms?.size ?: -1}")
        _state.value = _state.value.copy(
            rooms = response?.rooms ?: emptyList(),
            isLoadingRooms = false,
            error = if (response == null) "Failed to load rooms" else null,
        )
    }

    fun loadRooms() {
        viewModelScope.launch {
            refreshRooms()
        }
    }

    fun startRoomAutoRefresh() {
        roomsRefreshJob?.cancel()
        roomsRefreshJob = viewModelScope.launch {
            refreshRooms()
            while (true) {
                delay(15_000)
                refreshRooms()
            }
        }
    }

    fun stopRoomAutoRefresh() {
        roomsRefreshJob?.cancel()
        roomsRefreshJob = null
    }

    fun openHostPicker() {
        val servers = serverRepository.getAvailableServers().ifEmpty { FALLBACK_SERVERS }
        val detail = _state.value.roomDetail
        val initialLanguage = detail?.language?.takeIf { it == "sub" || it == "dub" }
        val initialServers = servers.toBaseServersForW2g()
        _state.value = _state.value.copy(
            hostPicker = W2gHostPickerState(
                isOpen = true,
                episode = (detail?.episodeNumber ?: 1).toString(),
                language = initialLanguage,
                server = detail?.server?.takeIf { id ->
                    initialServers.any {
                        it.id.equals(
                            id.removeSuffix("-dub"),
                            true
                        )
                    }
                },
                servers = initialServers,
            ),
        )
        searchHostAnime("")
    }

    fun dismissHostPicker() {
        hostPickerSearchJob?.cancel()
        _state.value = _state.value.copy(hostPicker = W2gHostPickerState())
    }

    fun updateHostPickerQuery(query: String) {
        _state.value = _state.value.copy(
            hostPicker = _state.value.hostPicker.copy(query = query),
        )
        searchHostAnime(query)
    }

    private fun searchHostAnime(query: String) {
        hostPickerSearchJob?.cancel()
        hostPickerSearchJob = viewModelScope.launch {
            delay(if (query.isBlank()) 0 else 250)
            _state.value = _state.value.copy(
                hostPicker = _state.value.hostPicker.copy(isSearching = true, error = null),
            )
            val response = runCatching {
                searchService.search(q = query.takeIf { it.isNotBlank() }, limit = 12)
            }.getOrNull()
            _state.value = _state.value.copy(
                hostPicker = _state.value.hostPicker.copy(
                    isSearching = false,
                    results = response?.results.orEmpty(),
                    error = if (response == null) "Could not search anime" else null,
                ),
            )
        }
    }

    fun selectHostAnime(anime: AnimeItem) {
        val episode = anime.episode?.episodeNumber?.takeIf { it > 0 } ?: 1
        val language = when {
            anime.subbed >= episode -> "sub"
            anime.dubbed >= episode -> "dub"
            else -> null
        }
        val servers = serverRepository.getAvailableServers().ifEmpty { FALLBACK_SERVERS }.toBaseServersForW2g()
        _state.value = _state.value.copy(
            hostPicker = _state.value.hostPicker.copy(
                selectedAnime = anime,
                episode = episode.toString(),
                language = language,
                server = null,
                servers = servers,
                error = null,
            ),
        )
        // Prefetch AniList id — search hits often omit anilist_id until /anime details.
        if ((anime.anilistId == null || anime.anilistId <= 0) && anime.animeId.isNotBlank()) {
            viewModelScope.launch {
                val resolved = resolveStreamingIds(anime.animeId, anime.anilistId, anime.malId)
                val al = resolved.anilistId ?: return@launch
                val current = _state.value.hostPicker.selectedAnime
                if (current?.animeId != anime.animeId) return@launch
                _state.value = _state.value.copy(
                    hostPicker = _state.value.hostPicker.copy(
                        selectedAnime = current.copy(
                            anilistId = al,
                            malId = resolved.malId ?: current.malId,
                        ),
                    ),
                )
            }
        }
    }

    fun clearHostAnimeSelection() {
        val picker = _state.value.hostPicker
        _state.value = _state.value.copy(
            hostPicker = picker.copy(
                selectedAnime = null,
                episode = "1",
                language = null,
                server = null,
                servers = emptyList(),
                error = null,
            ),
        )
        if (picker.results.isEmpty()) {
            searchHostAnime(picker.query)
        }
    }

    fun setHostEpisode(value: String) {
        _state.value = _state.value.copy(
            hostPicker = _state.value.hostPicker.copy(
                episode = value.filter { it.isDigit() }.take(4),
                server = null,
            ),
        )
    }

    fun setHostLanguage(language: String) {
        val servers = serverRepository.getAvailableServers().ifEmpty { FALLBACK_SERVERS }.toBaseServersForW2g()
        _state.value = _state.value.copy(
            hostPicker = _state.value.hostPicker.copy(
                language = language,
                server = null,
                servers = servers,
                error = null,
            ),
        )
    }

    fun setHostServer(serverId: String) {
        _state.value = _state.value.copy(
            hostPicker = _state.value.hostPicker.copy(server = serverId, error = null),
        )
    }

    fun applyHostPickerSelection() {
        val picker = _state.value.hostPicker
        val anime = picker.selectedAnime
        val episode = picker.episode.toIntOrNull()
        val language = picker.language
        val server = picker.server
        val inviteCode = _state.value.roomDetail?.inviteCode
        when {
            anime == null -> {
                _state.value = _state.value.copy(hostPicker = picker.copy(error = "Choose an anime"))
                return
            }

            episode == null || episode <= 0 -> {
                _state.value = _state.value.copy(hostPicker = picker.copy(error = "Choose a valid episode"))
                return
            }

            language == null -> {
                _state.value = _state.value.copy(hostPicker = picker.copy(error = "Choose sub or dub"))
                return
            }

            server == null -> {
                _state.value = _state.value.copy(hostPicker = picker.copy(error = "Choose a server"))
                return
            }
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(hostPicker = picker.copy(isApplying = true, error = null))
            val resolvedIds = resolveStreamingIds(anime.animeId, anime.anilistId, anime.malId)
            val anilistId = resolvedIds.anilistId
            if (anilistId == null) {
                _state.value = _state.value.copy(
                    hostPicker = _state.value.hostPicker.copy(
                        isApplying = false,
                        error = "Could not resolve streaming ID for this anime",
                    ),
                )
                return@launch
            }

            _state.value = _state.value.copy(hostPicker = W2gHostPickerState())
            changeEpisode(
                anime.animeId,
                episode,
                server,
                language,
                "auto",
                anime.displayTitle,
                anime.imageUrl,
                anilistId,
                resolvedIds.malId,
            )
            // Always persist IDs on the room so guests / rejoin can resolve streams.
            if (inviteCode != null) {
                viewModelScope.launch {
                    roomService.updateRoom(
                        inviteCode,
                        W2gRoomUpdateRequest(
                            animeId = anime.animeId,
                            episodeNumber = episode,
                            server = server,
                            language = language,
                            quality = "auto",
                            animeTitle = anime.displayTitle,
                            animePoster = anime.imageUrl,
                            anilistId = anilistId,
                            malId = resolvedIds.malId,
                        ),
                    )
                }
            }
        }
    }

    private fun List<ServerInfo>.filterForLanguage(language: String?): List<ServerInfo> {
        return when (language) {
            "sub" -> filter { it.supportsSub && !it.id.endsWith("-dub", ignoreCase = true) }
            "dub" -> filter { it.supportsDub || it.id.endsWith("-dub", ignoreCase = true) }
            else -> this
        }.filter { it.active }.ifEmpty { this }
    }

    /** For W2G server list: always show only base server names (no -dub variants).
     *  Audio (sub/dub) is chosen in separate dropdown. */
    private fun List<ServerInfo>.toBaseServersForW2g(): List<ServerInfo> {
        val seen = mutableSetOf<String>()
        return mapNotNull { srv ->
            val baseId = if (srv.id.endsWith("-dub", ignoreCase = true)) srv.id.dropLast(4) else srv.id
            if (baseId in seen) return@mapNotNull null
            seen.add(baseId)
            val cleanLabel = srv.label
                .removeSuffix(" (Sub)")
                .removeSuffix(" (Dub)")
                .trim()
            srv.copy(
                id = baseId,
                label = cleanLabel.ifEmpty { srv.label },
                type = "sub_dub"
            )
        }
    }

    suspend fun createRoom(request: W2gRoomCreateRequest): String? {
        disconnect()
        clearActiveRoom(loadingMessage = "Creating room...")
        resolveCurrentUserId()
        val response = roomService.createRoom(request)
        val room = response?.room
        if (room != null && currentUserId.isNullOrBlank()) {
            setCurrentUserId(room.hostUserId)
        }
        if (room != null) {
            val servers = serverRepository.getAvailableServers().ifEmpty { FALLBACK_SERVERS }
            _state.value = _state.value.copy(
                loadingMessage = null,
                roomDetail = room,
                members = room.members,
                playerState = room.playerState ?: W2gPlayerState(),
                isHost = isCurrentUserHost(room.hostUserId),
                error = null,
                playbackSource = null,
                isLoadingPlayback = false,
                availableServers = servers,
            )
            // Only resolve a stream when the room already has an anime (rejoin / hot-start).
            if (!room.animeId.isNullOrBlank() && (room.episodeNumber ?: 0) > 0) {
                loadPlaybackFor(room)
            }
            loadRooms()
        } else {
            clearActiveRoom(error = "Failed to create room")
        }
        return response?.inviteCode
    }

    suspend fun joinRoom(inviteCode: String, password: String? = null): Result<W2gRoomDetail> {
        _state.value = _state.value.copy(error = null)
        val response = roomService.joinRoom(inviteCode, password)
        val room = response?.room
        if (room != null) {
            val servers = serverRepository.getAvailableServers().ifEmpty { FALLBACK_SERVERS }
            _state.value = _state.value.copy(
                roomDetail = room,
                members = room.members,
                playerState = room.playerState ?: W2gPlayerState(),
                isHost = isCurrentUserHost(room.hostUserId),
                availableServers = servers,
            )
            loadPlaybackFor(room)
            return Result.success(room)
        }
        val error = roomService.lastError ?: "Failed to join room"
        _state.value = _state.value.copy(error = error)
        return Result.failure(Exception(error))
    }

    fun setCurrentUserId(userId: String) {
        currentUserId = userId.takeIf { it.isNotBlank() }
    }

    suspend fun enterRoom(inviteCode: String, fallbackUserId: String? = null): Result<W2gRoomDetail> {
        val previousRoom = _state.value.roomDetail
        if (previousRoom?.inviteCode != null && previousRoom.inviteCode != inviteCode) {
            disconnect()
            clearActiveRoom(loadingMessage = "Joining room...")
        } else {
            _state.value = _state.value.copy(error = null, loadingMessage = "Joining room...")
        }
        resolveCurrentUserId(fallbackUserId)

        println("[W2gViewModel] enterRoom invite=$inviteCode user=${currentUserId ?: "<missing>"}")
        val existingRoom = _state.value.roomDetail
        val userId = currentUserId
        val alreadyInRoom = existingRoom?.inviteCode == inviteCode &&
                userId != null &&
                (existingRoom.hostUserId == userId || existingRoom.members.any { it.userId == userId })
        if (alreadyInRoom) {
            val servers = if (_state.value.availableServers.isNotEmpty()) _state.value.availableServers else serverRepository.getAvailableServers().ifEmpty { FALLBACK_SERVERS }
            _state.value = _state.value.copy(
                loadingMessage = null,
                isHost = isCurrentUserHost(existingRoom.hostUserId),
                availableServers = servers,
            )
            println("[W2gViewModel] using existing room invite=$inviteCode host=${existingRoom.hostUserId} self=$userId isHost=${_state.value.isHost}")
            connect(inviteCode)
            return Result.success(existingRoom)
        }

        val result = joinRoom(inviteCode)
        _state.value = _state.value.copy(loadingMessage = null)
        result
            .onSuccess {
                println("[W2gViewModel] joined room invite=$inviteCode host=${it.hostUserId} self=${currentUserId ?: "<missing>"} isHost=${_state.value.isHost}")
                connect(inviteCode)
            }
            .onFailure {
                println("[W2gViewModel] join room failed invite=$inviteCode: ${it.message}")
            }
        return result
    }

    /**
     * Force a fresh membership + socket.
     *
     * The server deletes the `w2g_room_members` row when a socket closes, so the
     * WS backoff loop can never recover on its own — it reconnects to a room it is
     * no longer a member of and gets closed with 4403. [enterRoom] can't be reused
     * because its `alreadyInRoom` shortcut trusts the cached member list and would
     * skip the re-join. This re-issues the HTTP join, then reconnects, keeping the
     * chat log and room detail already on screen.
     */
    suspend fun rejoinRoom(inviteCode: String): Boolean {
        _state.value = _state.value.copy(error = null, loadingMessage = "Rejoining…")
        val response = roomService.joinRoom(inviteCode, null)
        if (response?.room == null) {
            _state.value = _state.value.copy(
                loadingMessage = null,
                error = roomService.lastError ?: "Couldn't rejoin the room",
            )
            return false
        }
        val room = response.room
        _state.value = _state.value.copy(
            roomDetail = room,
            members = room.members,
            isHost = isCurrentUserHost(room.hostUserId),
            loadingMessage = null,
            error = null,
        )
        connect(inviteCode)
        return true
    }

    suspend fun leaveRoom(inviteCode: String, closeRoom: Boolean = false): Boolean {
        val left = roomService.leaveRoom(inviteCode, action = if (closeRoom) "close" else "transfer")
        if (!left) {
            _state.value = _state.value.copy(error = roomService.lastError ?: "Failed to leave room")
            return false
        }
        disconnect()
        clearActiveRoom()
        _state.value = _state.value.copy(searchQuery = "")
        refreshRooms()
        return left
    }

    fun connect(inviteCode: String) {
        disconnect()
        viewModelScope.launch {
            val stored = sessionStore.get()
            if (stored?.anisurgeToken.isNullOrBlank()) {
                _state.value = _state.value.copy(error = "Missing Anisurge session token")
                println("[W2gViewModel] connect skipped: missing Anisurge token")
                return@launch
            }
            println("[W2gViewModel] connecting websocket invite=$inviteCode")
            doConnect(inviteCode, stored.anisurgeToken)
        }
    }


    private fun doConnect(inviteCode: String, token: String) {
        shouldReconnect = true
        reconnectInviteCode = inviteCode
        reconnectAttempt = 0

        wsJob = viewModelScope.launch {
            while (shouldReconnect && isActive) {
                wsClient = W2gWsClient(inviteCode, sessionStore, AppComponent.httpClient)
                wsClient?.connect()?.collect { event ->
                    when (event) {
                        is W2gWsClient.Event.Connected -> {
                            reconnectAttempt = 0
                            _state.value = _state.value.copy(isConnected = true, error = null)
                        }

                        is W2gWsClient.Event.Disconnected -> {
                            _state.value = _state.value.copy(isConnected = false)
                        }

                        is W2gWsClient.Event.RoomInfo -> {
                            _state.value = _state.value.copy(
                                roomDetail = event.room,
                                members = event.room.members,
                                playerState = event.room.playerState ?: W2gPlayerState(),
                                isHost = isCurrentUserHost(event.room.hostUserId),
                            )
                            loadPlaybackFor(event.room)
                        }

                        is W2gWsClient.Event.PlayerState -> {
                            _state.value = _state.value.copy(playerState = event.state)
                        }

                        is W2gWsClient.Event.EpisodeChange -> {
                            playbackLoadJob?.cancel()
                            val current = _state.value.roomDetail
                            _state.value = _state.value.copy(
                                roomDetail = current?.copy(
                                    animeId = event.animeId,
                                    animeTitle = event.animeTitle,
                                    animePoster = event.animePoster,
                                    anilistId = event.anilistId,
                                    malId = event.malId,
                                    episodeNumber = event.episodeNumber,
                                    server = event.server,
                                    language = event.language,
                                    quality = event.quality,
                                    streamUrl = event.streamUrl,
                                    streamHeaders = event.streamHeaders,
                                ),
                                playerState = W2gPlayerState(),
                                playbackSource = null,
                                isLoadingPlayback = true,
                                error = null,
                            )
                            playbackLoadJob = viewModelScope.launch {
                                loadPlaybackFor(_state.value.roomDetail)
                            }
                        }

                        is W2gWsClient.Event.RoomClosed -> {
                            _state.value = _state.value.copy(
                                error = "Room was closed by the host",
                                isConnected = false,
                            )
                            disconnect()
                        }

                        is W2gWsClient.Event.MemberJoined -> {
                            val newMember = W2gRoomMember(
                                userId = event.userId,
                                username = event.username,
                                avatarUrl = event.avatarUrl,
                            )
                            val updated = _state.value.members.toMutableList()
                            if (updated.none { it.userId == event.userId }) {
                                updated.add(newMember)
                            }
                            _state.value = _state.value.copy(members = updated)
                        }

                        is W2gWsClient.Event.MemberLeft -> {
                            _state.value = _state.value.copy(
                                members = _state.value.members.filter { it.userId != event.userId }
                            )
                        }

                        is W2gWsClient.Event.HostChanged -> {
                            val current = _state.value.roomDetail
                            _state.value = _state.value.copy(
                                roomDetail = current?.copy(
                                    hostUserId = event.userId,
                                    hostUsername = event.username,
                                ),
                                isHost = isCurrentUserHost(event.userId),
                            )
                        }

                        is W2gWsClient.Event.ChatMessage -> {
                            val msg = W2gChatMessage(
                                id = event.id,
                                userId = event.userId,
                                username = event.username,
                                avatarUrl = event.avatarUrl,
                                body = event.body,
                                sticker = event.sticker,
                                createdAt = event.createdAt,
                            )
                            _state.value = _state.value.copy(
                                chatMessages = _state.value.chatMessages + msg
                            )
                        }

                        is W2gWsClient.Event.Error -> {
                            _state.value = _state.value.copy(error = event.message)
                        }
                    }
                }

                if (shouldReconnect && isActive) {
                    reconnectAttempt++
                    val delayMs = (1_000L * (1 shl minOf(reconnectAttempt - 1, 5))).coerceAtMost(30_000L)
                    _state.value = _state.value.copy(loadingMessage = "Reconnecting in ${delayMs / 1000}s...")
                    delay(delayMs)
                    val stored = sessionStore.get()
                    if (stored?.anisurgeToken.isNullOrBlank()) {
                        _state.value = _state.value.copy(error = "Session expired, reconnection failed")
                        break
                    }
                }
            }
        }
    }

    fun disconnect() {
        shouldReconnect = false
        reconnectInviteCode = null
        wsJob?.cancel()
        wsJob = null
        wsClient?.disconnect()
        wsClient = null
        _state.value = _state.value.copy(isConnected = false, loadingMessage = null)
    }

    fun play(currentTime: Double) = wsClient?.sendPlay(currentTime)
    fun pause(currentTime: Double) = wsClient?.sendPause(currentTime)
    fun seek(currentTime: Double, playing: Boolean = true) = wsClient?.sendSeek(currentTime, playing)
    fun syncPosition(currentTime: Double, playing: Boolean) = wsClient?.sendSeek(currentTime, playing)
    fun changeEpisode(
        animeId: String,
        episodeNumber: Int,
        server: String,
        language: String?,
        quality: String?,
        animeTitle: String? = _state.value.roomDetail?.animeTitle,
        animePoster: String? = _state.value.roomDetail?.animePoster,
        anilistId: Int? = _state.value.roomDetail?.anilistId,
        malId: Int? = _state.value.roomDetail?.malId,
    ) {
        val current = _state.value.roomDetail
        _state.value = _state.value.copy(
            roomDetail = current?.copy(
                animeId = animeId,
                animeTitle = animeTitle,
                animePoster = animePoster,
                anilistId = anilistId,
                malId = malId,
                episodeNumber = episodeNumber,
                server = server,
                language = language,
                quality = quality,
                streamUrl = null,
                streamHeaders = null,
            ),
            playerState = W2gPlayerState(),
            playbackSource = null,
            isLoadingPlayback = true,
            error = null,
        )
        playbackLoadJob?.cancel()
        playbackLoadJob = viewModelScope.launch {
            loadPlaybackFor(_state.value.roomDetail)
            val detail = _state.value.roomDetail
            wsClient?.sendChangeEpisode(
                animeId,
                episodeNumber,
                server,
                language,
                quality,
                animeTitle,
                animePoster,
                anilistId,
                malId,
                streamUrl = detail?.streamUrl,
                streamHeaders = detail?.streamHeaders,
            )
        }
    }

    fun stepEpisode(delta: Int) {
        val detail = _state.value.roomDetail ?: return
        val animeId = detail.animeId?.takeIf { it.isNotBlank() } ?: return
        val currentEp = detail.episodeNumber ?: 1
        val newEp = (currentEp + delta).coerceAtLeast(1)
        if (newEp == currentEp) return
        changeEpisode(
            animeId = animeId,
            episodeNumber = newEp,
            server = detail.server ?: "anikage",
            language = detail.language,
            quality = detail.quality,
            animeTitle = detail.animeTitle,
            animePoster = detail.animePoster,
            anilistId = detail.anilistId,
            malId = detail.malId,
        )
    }

    fun changeServer(newServerId: String) {
        val detail = _state.value.roomDetail ?: return
        val animeId = detail.animeId ?: return
        val ep = detail.episodeNumber ?: 1
        val lang = detail.language
        val quality = detail.quality
        changeEpisode(animeId, ep, newServerId, lang, quality)
    }

    fun changeLanguage(newLanguage: String) {
        val detail = _state.value.roomDetail ?: return
        val animeId = detail.animeId ?: return
        val ep = detail.episodeNumber ?: 1
        val quality = detail.quality

        // Select a server appropriate for the new language (sub/dub kept as separate concept per preference)
        val serversForLang = _state.value.availableServers.filterForLanguage(newLanguage)
        val preferredServer = serversForLang.firstOrNull { it.id == detail.server }?.id
            ?: serversForLang.firstOrNull()?.id
            ?: detail.server
            ?: "suzu"

        changeEpisode(animeId, ep, preferredServer, newLanguage, quality)
    }

    fun sendMessage(body: String) = wsClient?.sendChat(body)

    fun sendSticker(sticker: Sticker, body: String = "") {
        wsClient?.sendChat(body.trim(), sticker.id)
    }

    fun loadStickers(force: Boolean = false) {
        val current = _state.value
        if (!force && (current.stickers.isNotEmpty() || current.isLoadingStickers)) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoadingStickers = true, stickerError = null)
            stickerService.fetchCatalog(catalogLimit = 100).fold(
                onSuccess = { res ->
                    _state.value = _state.value.copy(
                        stickers = res.catalog.map { it.toSticker() },
                        stickerCoins = res.coins,
                        isPremium = res.isPremium,
                        isLoadingStickers = false,
                        stickerError = null,
                    )
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        isLoadingStickers = false,
                        stickerError = e.message ?: "Failed to load stickers",
                    )
                },
            )
        }
    }

    fun purchaseSticker(sticker: Sticker) {
        if (sticker.accessMode != "sell" || sticker.owned || _state.value.purchasingStickerId != null) return
        viewModelScope.launch {
            _state.value = _state.value.copy(purchasingStickerId = sticker.id, stickerError = null)
            stickerService.purchase(sticker.id).fold(
                onSuccess = { res ->
                    val purchased = res.item.toSticker()
                    _state.value = _state.value.copy(
                        purchasingStickerId = null,
                        stickerCoins = res.coins,
                        stickers = _state.value.stickers.map {
                            if (it.id == purchased.id) purchased else it
                        },
                    )
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        purchasingStickerId = null,
                        stickerError = e.message ?: "Failed to buy sticker",
                    )
                },
            )
        }
    }

    fun setChatSheetOpen(open: Boolean) {
        _state.value = _state.value.copy(chatSheetOpen = open)
    }

    val amIHost: Boolean get() = _state.value.isHost

    override fun onCleared() {
        super.onCleared()
        shouldReconnect = false
        reconnectInviteCode = null
        roomSearchJob?.cancel()
        stopRoomAutoRefresh()
        disconnect()
    }
}
