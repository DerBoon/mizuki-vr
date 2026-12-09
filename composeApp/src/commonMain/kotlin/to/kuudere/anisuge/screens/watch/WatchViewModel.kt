package com.r3ap3redit.anisurgex.screens.watch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse
import com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData
import com.r3ap3redit.anisurgex.data.models.asHttpHeaderMap
import com.r3ap3redit.anisurgex.data.services.DebugCaptureManager
import com.r3ap3redit.anisurgex.data.models.EpisodeItem
import com.r3ap3redit.anisurgex.data.models.resolvedTitleOrNull
import com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_ID
import com.r3ap3redit.anisurgex.data.models.AUTO_SERVER_INFO
import com.r3ap3redit.anisurgex.data.models.BUILTIN_DEFAULT_STREAM_SOURCE_ID
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.isAutoServer
import com.r3ap3redit.anisurgex.data.models.StreamingData
import com.r3ap3redit.anisurgex.data.models.WatchInfoResponse

import com.r3ap3redit.anisurgex.data.models.expandForSelection
import com.r3ap3redit.anisurgex.data.models.excludingUnsupportedPlatformServers
import com.r3ap3redit.anisurgex.data.models.filterForHentaiPreference
import com.r3ap3redit.anisurgex.data.models.filterForDonghua
import com.r3ap3redit.anisurgex.data.models.filterIdsForDonghua
import com.r3ap3redit.anisurgex.data.models.isDonghuaServer
import com.r3ap3redit.anisurgex.data.models.isDonghuaServerId
import com.r3ap3redit.anisurgex.data.models.filterIdsForHentaiPreference
import com.r3ap3redit.anisurgex.data.models.hidesServer
import com.r3ap3redit.anisurgex.data.models.isHentaiServer
import com.r3ap3redit.anisurgex.data.models.orderSelectableServerIds
import com.r3ap3redit.anisurgex.data.models.SubtitleData
import com.r3ap3redit.anisurgex.data.models.SourceData
import com.r3ap3redit.anisurgex.data.repository.ServerRepository
import com.r3ap3redit.anisurgex.extensions.ExtensionStreamResult
import com.r3ap3redit.anisurgex.extensions.ExtensionVideo
import com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId
import com.r3ap3redit.anisurgex.extensions.parseExtensionServerId
import kotlinx.coroutines.flow.first
import com.r3ap3redit.anisurgex.data.services.InfoService
import com.r3ap3redit.anisurgex.data.services.LocalProgressStore
import com.r3ap3redit.anisurgex.data.services.HomeService
import com.r3ap3redit.anisurgex.data.services.SyncManager
import com.r3ap3redit.anisurgex.data.services.TrackingService
import com.r3ap3redit.anisurgex.data.services.WatchlistService
import com.r3ap3redit.anisurgex.screens.settings.LevelUpTrigger
import okio.Path.Companion.toPath
import com.r3ap3redit.anisurgex.platform.KmpFileSystem
import com.r3ap3redit.anisurgex.utils.DownloadManager
import com.r3ap3redit.anisurgex.player.ExternalPlayerSettings
import com.r3ap3redit.anisurgex.player.VideoPlayerConfig
import com.r3ap3redit.anisurgex.player.VideoPlayerState
import com.r3ap3redit.anisurgex.player.PlayerEnhancementSettings
import com.r3ap3redit.anisurgex.player.PlayerUtilitySettings

import com.r3ap3redit.anisurgex.screens.watch.SettingsMenuPage

data class ServerFailoverStatus(
    val failedServer: String,
    val nextServer: String,
    val isAutoSwitching: Boolean = true,
    val message: String = "Server unavailable — auto-switching",
)

data class WatchUiState(
    val animeId: String = "",
    val isLoading: Boolean = true,
    val isLoadingVideo: Boolean = false,
    val loadingMessage: String? = null,
    val episodeData: WatchInfoResponse? = null,
    val thumbnails: Map<String, String> = emptyMap(),
    val episodeProgress: Map<Int, WatchEpisodeProgress> = emptyMap(),
    val currentEpisodeNumber: Int = 1,
    val currentServer: String = "",
    /** Bumps on every server/episode stream request so the player remounts immediately. */
    val streamEpoch: Int = 0,
    val streamingData: StreamingData? = null,
    /** Aniskip intro/outro — kept when [streamingData] is cleared during quality/server reload. */
    val introSkip: com.r3ap3redit.anisurgex.data.models.SkipData? = null,
    val outroSkip: com.r3ap3redit.anisurgex.data.models.SkipData? = null,
    val availableQualities: List<Pair<String, String>> = emptyList(), // Pair(Quality, URL)
    val currentQuality: String = "Auto",
    val availableSubtitles: List<com.r3ap3redit.anisurgex.data.models.SubtitleData> = emptyList(), // Store the full data object
    val currentSubtitleUrl: String? = null,
    /** User picked "Off" in settings; avoids forcing sid=0 while embed subs are still loading. */
    val subtitlesDisabled: Boolean = false,
    val currentFontsDir: String? = null,
    val playbackSpeed: Double = 1.0,
    val videoScaleMode: String = "Fit",
    val isBoostSpeedActive: Boolean = false,
    val savedWatchPosition: Double = 0.0,
    /** Bumps per playback session; observers compare generations instead of profile scopes. */
    val playbackGeneration: Int = 0,
    val externalPlayerSettings: ExternalPlayerSettings? = null,
    val externalPlayerLaunchAttempted: Boolean = false,
    val externalPlayerActive: Boolean = false,
    val authoritativeResumeSeconds: Double? = null,
    val streamingAnilistId: Int? = null,
    val showSettingsOverlay: Boolean = false,
    val initialSettingsPage: SettingsMenuPage? = SettingsMenuPage.MAIN,
    val activeSidePanel: String? = null, // "episodes" or "comments"
    val isFullscreen: Boolean = false,
    val targetLang: String? = null,
    val targetSubtitleLang: String? = null,
    val targetSubtitleLangCode: String? = null,
    val isUpdatingWatchlist: Boolean = false,
    val autoPlay: Boolean = true,
    val autoNext: Boolean = true,
    /** A Chromecast session is playing this screen's media (settings that cannot apply are disabled). */
    val isCasting: Boolean = false,
    val autoSkipIntro: Boolean = false,
    val autoSkipOutro: Boolean = false,
    val defaultLang: Boolean = false,
    val syncPercentage: Int = 80,
    val subtitleSize: Int = 100,
    val playerEnhancements: PlayerEnhancementSettings = PlayerEnhancementSettings.DEFAULT,
    val playerUtilities: PlayerUtilitySettings = PlayerUtilitySettings.DEFAULT,
    val sleepTimerMinutes: Int? = null,
    val sleepTimerDeadlineMs: Long? = null,
    val sleepAfterEpisode: Boolean = false,
    val didMarkWatched: Boolean = false,
    val offlinePath: String? = null,
    // Offline metadata
    val offlineTitle: String? = null,
    // Sync state
    val hasMalToken: Boolean = false,
    val hasAnilistToken: Boolean = false,
    val isSyncingMal: Boolean = false,
    val isSyncingAnilist: Boolean = false,
    val syncSnackbar: String? = null,
    val berriesToast: String? = null,
    val reportSnackbar: String? = null,
    /** One-tap playback report dialog (sanitized diagnostics snapshot). */
    val playbackReportOpen: Boolean = false,
    val servers: List<ServerInfo> = emptyList(),
    /** Preferences → Include Hentai. */
    val includeHentai: Boolean = false,
    /** Current title is adult (is_adult / Hentai genre). */
    val isAdultContent: Boolean = false,
    /** Current title is Chinese donghua (country_of_origin == "CN") — CN-suffixed servers first. */
    val isDonghuaContent: Boolean = false,
    /** Server IDs that returned no streams for this specific episode (catalog miss — not playback failure). */
    val noStreamServersThisEpisode: Set<String> = emptySet(),
    /**
     * Selectable server ids that **have** streams for this episode (from parallel probe).
     * Empty until probe results arrive; Auto mode prefers these.
     */
    val availableStreamServersThisEpisode: Set<String> = emptySet(),
    /** True while Auto is probing which mirrors have this episode. */
    val isProbingServers: Boolean = false,
    /**
     * When true, failed streams rotate automatically (virtual "Auto" server).
     * When false, user pinned a real server — never thrash away without their consent.
     */
    val autoServerMode: Boolean = true,
    val pendingExtensionStreams: PendingExtensionStreams? = null,
    val standaloneExtensionTitle: String? = null,
    /** Non-null when the current server is a WebView/iframe server. Contains the embed page URL. */
    val embedUrl: String? = null,
    val serverFailoverStatus: ServerFailoverStatus? = null,
) {
    /**
     * Servers list for the picker: virtual **Auto** first, then the full catalog.
     * Probe misses ([noStreamServersThisEpisode]) only guide Auto failover — they must not
     * hide rows from the picker (false empty probes made working servers "disappear").
     */
    val visibleServers: List<ServerInfo>
        get() {
            val catalog = servers.filterNot { it.isAutoServer() }
            // The picker should retain the regular mirrors alongside title-specific sources.
            // For adult titles with Include Hentai enabled, put hentai sources first, then
            // home (Flix), then the remaining catalog. Auto selection keeps its own priority.
            val real = (if (includeHentai && isAdultContent) catalog else
                catalog.filterNot { it.isHentaiServer() })
                .filterForDonghua(isDonghuaContent)
                .sortedWith(
                    compareBy<ServerInfo>(
                        { server ->
                            when {
                                includeHentai && isAdultContent && server.isHentaiServer() -> 0
                                isDonghuaContent && server.isDonghuaServer() -> 0
                                else -> 1
                            }
                        },
                        // Outside Auto mode, respect the user's saved priority order
                        // (the servers flow is already sorted by it) — no forced home-first.
                        // In Auto mode, home2 → home lead the list.
                        { server ->
                            val homeIdx = com.r3ap3redit.anisurgex.screens.watch.homeServerBaseRank(server.id)
                            if (autoServerMode && homeIdx < Int.MAX_VALUE) homeIdx else 1
                        },
                    ),
                )
            return listOf(AUTO_SERVER_INFO) + real
        }

    /** Label for UI: "Auto" while auto-failover is on, else clean server name. */
    val selectedServerDisplayName: String
        get() = when {
            autoServerMode -> "Auto"
            else -> {
                val match = servers.find { it.id.equals(currentServer, ignoreCase = true) }
                match?.baseDisplayName ?: currentServer.ifBlank { "Server" }
            }
        }
}

data class WatchEpisodeProgress(
    val currentTime: Double,
    val duration: Double,
)

data class PendingExtensionStreams(
    val sourceName: String,
    val videos: List<ExtensionVideo>,
    val isLoading: Boolean = false,
)

class WatchViewModel(
    private val infoService: InfoService,
    private val homeService: HomeService,
    private val watchlistService: WatchlistService,
    private val settingsStore: com.r3ap3redit.anisurgex.data.services.SettingsStore,
    private val settingsService: com.r3ap3redit.anisurgex.data.services.SettingsService,
    private val serverRepository: ServerRepository,
    private val extensionManager: com.r3ap3redit.anisurgex.extensions.ExtensionManager,
    private val aniskipService: com.r3ap3redit.anisurgex.data.services.AniskipService,
    private val anizipService: com.r3ap3redit.anisurgex.data.services.AniZipService,
    private val syncManager: SyncManager? = null,
    private val trackingService: TrackingService? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WatchUiState())
    val uiState = _uiState.asStateFlow()

    private var currentAnimeId: String = ""
    private var loadJob: kotlinx.coroutines.Job? = null
    private var scopeCaptured = false
    private var playbackGeneration = 0
    private var lastProgressSnapshot: WatchPlaybackSnapshot? = null
    private var shareNowPlaying = false
    private var nowPlayingLive = false
    private var lastNowPlayingSentAt = 0L
    private var lastNowPlayingPaused: Boolean? = null

    fun playbackSnapshot(state: WatchUiState = _uiState.value): WatchPlaybackSnapshot? {
        val anime = state.episodeData?.anime
        return WatchPlaybackSnapshot(
            ownerKey = LocalProgressStore.ACCOUNT_OWNER_KEY,
            playbackGeneration = state.playbackGeneration,
            routeAnimeId = state.animeId,
            animeId = anime?.animeId?.takeIf(String::isNotBlank) ?: state.animeId,
            episodeNumber = state.currentEpisodeNumber,
            title = anime?.title?.displayTitle?.takeIf(String::isNotBlank) ?: state.offlineTitle ?: "Anime",
            genres = anime?.genres?.toList().orEmpty(),
            server = state.currentServer.takeIf(String::isNotBlank),
            language = state.targetLang,
            anilistId = anime?.anilistId,
            malId = anime?.malId,
            offline = state.offlinePath != null,
            standalone = !state.standaloneExtensionTitle.isNullOrBlank(),
        )
    }

    fun isCurrentPlayback(snapshot: WatchPlaybackSnapshot): Boolean {
        val state = _uiState.value
        return snapshot.matchesPlayback(
            state.playbackGeneration, state.animeId, state.currentEpisodeNumber,
        )
    }

    fun consumeAuthoritativeResume(snapshot: WatchPlaybackSnapshot, seconds: Double) {
        if (!isCurrentPlayback(snapshot)) return
        _uiState.update { state ->
            if (state.authoritativeResumeSeconds == seconds) state.copy(authoritativeResumeSeconds = null) else state
        }
    }

    /** Bumps when a new stream fetch starts; stale loads must not publish UI state. */
    private var streamLoadGeneration = 0

    private fun nextStreamGeneration(): Int {
        streamLoadGeneration += 1
        return streamLoadGeneration
    }

    private fun isCurrentStream(generation: Int): Boolean {
        return generation == streamLoadGeneration
    }
    private var lastAutoEpisodeAdvanceMs = 0L
    private var lastPlaybackSurfaceChangeMs = 0L
    private var pendingQualitySelection: String? = null

    /** Last batch_scrape section (for per-stream subtitles when switching quality). */
    private var cachedStreamSection: BatchScrapeStreamData? = null
    private var cachedExtensionVideos: List<ExtensionVideo>? = null
    private var cachedExtensionStreamResult: ExtensionStreamResult? = null
    private var cachedEpisodeList: List<EpisodeItem>? = null
    private var cachedEpisodeListKey: String? = null
    private var skipTimesJob: kotlinx.coroutines.Job? = null
    private var lastSkipEpisodeLengthSec = 0.0
    private var lastKnownDurationSec = 0.0
    private var lastPlaybackPositionSec = 0.0
    private var lastPlaybackLanguage = "sub"
    private var lastSavedProgressKey: String? = null
    /** Latest-wins save job — under slow networks, saves queue unboundedly without it. */
    private var progressSaveJob: kotlinx.coroutines.Job? = null

    /** Server explicitly chosen in player settings (not the Settings → priority list default). */
    private var userPinnedStreamServer: String? = null
    /** Cached Settings → Servers "start playback with" mode: "auto" (default) or "priority". */
    private var defaultServerMode: String = "auto"
    /** Servers already tried for this episode when Auto failover is running. */
    private var failedAutoServersThisEpisode: MutableSet<String> = linkedSetOf()
    private var autoServerEpisodeKey: String = ""
    /** Background job that probes all servers to find catalog-miss ones for this episode. */
    private var serverProbeJob: kotlinx.coroutines.Job? = null
    /** Delayed Auto failover — cancelled if playback recovers or user picks a server. */
    private var failoverJob: kotlinx.coroutines.Job? = null
    /** Wall-clock when the current real server load began (for 10s min dwell). */
    private var currentServerAttemptStartedAtMs: Long = 0L
    private var hasSessionEnhancementOverride = false

    init {
        viewModelScope.launch {
}
        viewModelScope.launch {
            settingsStore.shareNowPlayingFlow.collect { enabled ->
                shareNowPlaying = enabled
                if (!enabled && nowPlayingLive) stopNowPlaying()
            }
        }
        viewModelScope.launch {
            settingsStore.externalPlayerSettingsFlow.collect { settings ->
                // Quest build: external players are disabled; always use the built-in player.
                val effective = if (com.r3ap3redit.anisurgex.platform.isQuestBuild) ExternalPlayerSettings() else settings
                _uiState.update { it.copy(externalPlayerSettings = effective) }
            }
        }
        viewModelScope.launch { settingsStore.autoPlayFlow.collect { v -> _uiState.update { it.copy(autoPlay = v) } } }
        viewModelScope.launch { settingsStore.autoNextFlow.collect { v -> _uiState.update { it.copy(autoNext = v) } } }
        viewModelScope.launch { settingsStore.autoSkipIntroFlow.collect { v -> _uiState.update { it.copy(autoSkipIntro = v) } } }
        viewModelScope.launch { settingsStore.autoSkipOutroFlow.collect { v -> _uiState.update { it.copy(autoSkipOutro = v) } } }
        viewModelScope.launch { settingsStore.defaultLangFlow.collect { v -> _uiState.update { it.copy(defaultLang = v) } } }
        viewModelScope.launch { settingsStore.defaultServerModeFlow.collect { v -> defaultServerMode = v } }
        viewModelScope.launch {
            settingsStore.includeHentaiFlow.collect { v ->
                _uiState.update { it.copy(includeHentai = v) }
            }
        }
        viewModelScope.launch { settingsStore.syncPercentageFlow.collect { v -> _uiState.update { it.copy(syncPercentage = v) } } }
        viewModelScope.launch { settingsStore.subtitleSizeFlow.collect { v -> _uiState.update { it.copy(subtitleSize = v) } } }
        viewModelScope.launch { settingsStore.videoScaleModeFlow.collect { v -> _uiState.update { it.copy(videoScaleMode = v) } } }
        viewModelScope.launch { settingsStore.defaultPlaybackSpeedFlow.collect { v -> _uiState.update { it.copy(playbackSpeed = v) } } }
        viewModelScope.launch {
            settingsStore.playerEnhancementsFlow.collect { value ->
                if (!hasSessionEnhancementOverride) {
                    _uiState.update { it.copy(playerEnhancements = value) }
                }
            }
        }
        viewModelScope.launch {
            settingsStore.playerUtilitiesFlow.collect { value ->
                _uiState.update { state ->
                    val languageChanged = state.playerUtilities.preferredSubtitleLanguage != value.preferredSubtitleLanguage
                    state.copy(
                        playerUtilities = value,
                        currentSubtitleUrl = if (languageChanged && !state.subtitlesDisabled) {
                            com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.defaultUrl(
                                state.availableSubtitles, value.preferredSubtitleLanguage,
                            )
                        } else state.currentSubtitleUrl,
                    )
                }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                serverRepository.servers,
                serverRepository.userPriority,
                serverRepository.hiddenServerIds,
            ) { list, priority, hidden ->
                val localWebViewServers = com.r3ap3redit.anisurgex.data.models.FALLBACK_SERVERS.filter {
                    it.active && it.playerType == com.r3ap3redit.anisurgex.data.models.PlayerType.WEBVIEW
                }
                val mergedList = (localWebViewServers + list)
                    .distinctBy { it.id.lowercase() }
                    .excludingUnsupportedPlatformServers()
                val expanded = mergedList.expandForSelection().filterNot { hidden.hidesServer(it.id) }
                val order = orderSelectableServerIds(
                    mergedList,
                    priority,
                    ServerRepository.DEFAULT_STREAM_SOURCE_ORDER,
                ).filterNot { hidden.hidesServer(it) }
                expanded.sortedBy { s ->
                    val idx = order.indexOf(s.id)
                    if (idx == -1) Int.MAX_VALUE else idx
                }
            }.collect { sortedList ->
                // Keep real catalog rows only — virtual Auto is prepended in visibleServers.
                _uiState.update {
                    it.copy(servers = sortedList.filterNot { s -> s.isAutoServer() })
                }
            }
        }
    }

    fun initialize(
        animeId: String,
        episodeNumber: Int,
        server: String? = null,
        lang: String? = null,
        offlinePath: String? = null,
        offlineTitle: String? = null,
        resumeFromContinueSeconds: Double? = null,
        standaloneExtensionTitle: String? = null,
        authoritativeResume: Boolean = false,
    ) {
        scopeCaptured = true
        flushLatestWatchProgress()
        progressSaveJob?.cancel()
        playbackGeneration += 1
        val exactResume = authoritativeResumePosition(resumeFromContinueSeconds, authoritativeResume)
        // Cancel any ongoing loading IMMEDIATELY before touching state
        // This prevents race conditions when switching between videos
        loadJob?.cancel()
        failoverJob?.cancel()
        serverProbeJob?.cancel()
        val initGeneration = nextStreamGeneration()

        val newAnime = animeId != currentAnimeId
        currentAnimeId = animeId
        lastKnownDurationSec = 0.0
        lastPlaybackPositionSec = 0.0
        lastSavedProgressKey = null
        lastProgressSnapshot = null
        failoverJob?.cancel()
        if (newAnime) {
            userPinnedStreamServer = null
        }
        val requestedServer = server?.lowercase()?.takeIf { it.isNotBlank() }
        // Explicit deep-link/continue server pins; otherwise default to Auto — or, when
        // Settings → Servers "start with my priority" is on, the user's top priority server
        // (resolved language-aware in pickStreamServer via fallbackServerForLang).
        // defaultServerMode is kept fresh by its flow collector + a re-read in fetchEpisodeData.
        val startInAuto = when {
            offlinePath != null -> false
            requestedServer == null -> defaultServerMode != "priority"
            requestedServer.isAutoServer() || requestedServer == AUTO_SERVER_ID -> true
            else -> false
        }
        if (!startInAuto && requestedServer != null) {
            userPinnedStreamServer = requestedServer
        } else if (startInAuto) {
            userPinnedStreamServer = null
        }

        // Update state IMMEDIATELY (synchronously) to prevent stale data from being used
        // before the coroutine starts. This fixes the bug where switching from online
        // to offline would briefly show the old online video.
        _uiState.update {
            val episodeChanged = newAnime || it.currentEpisodeNumber != episodeNumber
            it.copy(
                animeId = animeId,
                currentEpisodeNumber = episodeNumber,
                isAdultContent = if (newAnime) false else it.isAdultContent,
                isLoading = true,
                isLoadingVideo = offlinePath == null,
                loadingMessage = when {
                    offlinePath != null -> "Loading offline video..."
                    startInAuto -> "Finding available servers…"
                    else -> "Fetching streaming URL..."
                },
                episodeData = null,
                streamingData = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null,
                savedWatchPosition = exactResume ?: resumeFromContinueSeconds?.takeIf { it.isFinite() && it >= 1.0 } ?: 0.0,
                playbackGeneration = playbackGeneration,
                externalPlayerLaunchAttempted = false,
                externalPlayerActive = false,
                authoritativeResumeSeconds = exactResume,
                episodeProgress = emptyMap(),
                streamingAnilistId = null,
                targetLang = if (newAnime) null else it.targetLang,
                targetSubtitleLang = if (newAnime) null else it.targetSubtitleLang,
                targetSubtitleLangCode = if (newAnime) null else it.targetSubtitleLangCode,
                didMarkWatched = false,
                offlinePath = offlinePath,
                standaloneExtensionTitle = standaloneExtensionTitle,
                offlineTitle = offlineTitle,
                currentServer = when {
                    offlinePath != null -> "offline"
                    startInAuto -> if (newAnime) "" else it.currentServer
                    requestedServer != null -> requestedServer
                    else -> if (newAnime) "" else it.currentServer
                },
                streamEpoch = initGeneration,
                autoServerMode = if (offlinePath != null) false else startInAuto,
                introSkip = if (newAnime) null else it.introSkip,
                outroSkip = if (newAnime) null else it.outroSkip,
                thumbnails = if (newAnime) emptyMap() else it.thumbnails,
                embedUrl = null,
                // Fresh anime/episode → fresh probe slate. The set only ever grows while
                // watching; without this reset it accumulates across navigation (probe logs
                // showed 31 probed servers shrink to 1) until the picker hides servers that
                // do have streams for the new title.
                noStreamServersThisEpisode = if (episodeChanged) emptySet() else it.noStreamServersThisEpisode,
                availableStreamServersThisEpisode = if (episodeChanged) emptySet() else it.availableStreamServersThisEpisode,
                isProbingServers = false,
                serverFailoverStatus = null,
            )
        }

        cachedStreamSection = null
        if (newAnime) {
            cachedEpisodeList = null
            cachedEpisodeListKey = null
        }
        val slug = currentAnimeId
        if (cachedEpisodeList == null && offlinePath == null) {
            viewModelScope.launch {
                try {
                    val episodes = fetchAllEpisodes(slug)
                    if (episodes.isNotEmpty() && cachedEpisodeList == null) {
                        cachedEpisodeList = episodes
                        cachedEpisodeListKey = slug
                    }
                } catch (_: Exception) {
                }
            }
        }
        loadJob = viewModelScope.launch {
            if (offlinePath != null) {
                loadOfflineStream(offlinePath)
            } else {
                fetchEpisodeData(episodeNumber, server, lang)
            }
        }
    }

    private suspend fun loadOfflineStream(path: String) {
        // Guard: if state shows we're not in offline mode anymore, abort
        if (_uiState.value.offlinePath != path) {
            return
        }

        val normalizedPath = com.r3ap3redit.anisurgex.utils.MediaPaths.normalizeSeparators(path)

        // Validate the file exists and is non-empty
        val fileSize = try {
            com.r3ap3redit.anisurgex.utils.fileSize(normalizedPath)
        } catch (e: Exception) {
            println("[WatchVM] loadOfflineStream: cannot stat file $normalizedPath: ${e.message}")
            0L
        }
        println("[WatchVM] loadOfflineStream: path=$normalizedPath size=$fileSize")
        if (fileSize <= 0L) {
            println("[WatchVM] loadOfflineStream: file is empty or missing, aborting")
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoadingVideo = false,
                    loadingMessage = "Downloaded file is empty or corrupted"
                )
            }
            return
        }

        // Local subs next to the video (filesystem folder or MediaStore siblings on Android).
        val dir = normalizedPath.substringBeforeLast('/', "")
        val subs = mutableListOf<com.r3ap3redit.anisurgex.data.models.SubtitleData>()
        val seenSubtitleUrls = mutableSetOf<String>()

        fun labelFromName(name: String): String {
            val base = name.substringAfterLast('/').substringBeforeLast('.')
            return base
                .replace(Regex("""(?i)^subtitle[_\-\s]*"""), "")
                .replace('_', ' ')
                .trim()
                .ifBlank { "Default" }
        }

        fun addSidecar(path: String) {
            val normalized = com.r3ap3redit.anisurgex.utils.MediaPaths.normalizeSeparators(path)
            // For content:// URIs the path may not contain a file extension (e.g.
            // content://media/external/file/456). Resolve the display name from the
            // last segment or fall back to accepting it unconditionally when it comes
            // from a trusted source (task.sidecarPaths).
            val lastSegment = normalized.substringAfterLast("/")
            val ext = lastSegment.substringAfterLast(".", "").substringBefore("?").lowercase()
            // Accept content:// URIs that lack an extension — they were already validated
            // as subtitle files when stored in DownloadTask.sidecarPaths.
            val isContentUri = normalized.startsWith("content://")
            if (!isContentUri && ext !in setOf("ass", "vtt", "srt", "ssa")) return
            val resolvedExt = if (ext in setOf("ass", "vtt", "srt", "ssa")) ext else "vtt"
            val url = offlineSubtitleUrl(normalized)
            if (!seenSubtitleUrls.add(url)) return
            val name = lastSegment
            subs.add(
                com.r3ap3redit.anisurgex.data.models.SubtitleData(
                    languageName = labelFromName(name),
                    url = url,
                    format = resolvedExt,
                )
            )
        }

        // 1) Persisted DownloadManager sidecar list (may be content:// URIs after publish).
        // Match by path AND by animeId+episode — MediaStore content URIs rarely equal the play path.
        val animeId = _uiState.value.animeId
        val episodeNumber = _uiState.value.currentEpisodeNumber
        val matchingTasks = DownloadManager.tasks.value.filter { task ->
            val lp = task.localPath?.let { com.r3ap3redit.anisurgex.utils.MediaPaths.normalizeSeparators(it) }
            val byAnimeEp =
                animeId.isNotBlank() &&
                    task.animeId == animeId &&
                    task.episodeNumber == episodeNumber
            byAnimeEp ||
                lp == path ||
                lp == normalizedPath ||
                (lp != null && (normalizedPath.endsWith(lp.substringAfterLast('/')) ||
                    lp.endsWith(normalizedPath.substringAfterLast('/')))) ||
                task.id.contains(normalizedPath.substringAfterLast('/').substringBeforeLast('.'), ignoreCase = true)
        }
        matchingTasks.forEach { task ->
            task.sidecarPaths.forEach(::addSidecar)
            // Softsubs often remain in the app work dir (download_work/<taskId>/subtitle_*.vtt)
            // even after the video is published to MediaStore/Downloads.
            val workDir = task.workDir?.takeIf { it.isNotBlank() }
            if (workDir != null) {
                try {
                    KmpFileSystem.listDir(workDir).forEach { name ->
                        val lower = name.lowercase()
                        if (lower.endsWith(".ass") || lower.endsWith(".vtt") ||
                            lower.endsWith(".srt") || lower.endsWith(".ssa")
                        ) {
                            addSidecar("$workDir/$name")
                        }
                    }
                } catch (e: Exception) {
                    println("[WatchVM] workDir subtitle scan failed ($workDir): ${e.message}")
                }
            }
        }

        // 2) Platform sibling scan (filesystem listDir + MediaStore RELATIVE_PATH query).
        try {
            com.r3ap3redit.anisurgex.utils.listOfflineSubtitleFiles(normalizedPath)
                .forEach(::addSidecar)
        } catch (e: Exception) {
            println("[WatchVM] listOfflineSubtitleFiles failed: ${e.message}")
        }

        // 3) Classic folder scan (subtitle_*.vtt naming + any sidecar ext).
        if (dir.isNotBlank() && !dir.startsWith("content://media", ignoreCase = true)) {
            try {
                val entries = KmpFileSystem.listDir(dir)
                entries.forEach { name ->
                    val lower = name.lowercase()
                    val isSubExt = lower.endsWith(".ass") || lower.endsWith(".vtt") ||
                        lower.endsWith(".srt") || lower.endsWith(".ssa")
                    if (!isSubExt) return@forEach
                    // Accept subtitle_* names and plain English.vtt etc. next to the video.
                    addSidecar("$dir/$name")
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 4) Last resort: scan download_work for this anime/episode if tasks were cleared.
        if (subs.isEmpty() && animeId.isNotBlank()) {
            try {
                val workRootCandidates = listOfNotNull(
                    matchingTasks.firstOrNull()?.workDir?.substringBeforeLast('/'),
                )
                // Also try every unfinished/finished task's workDir parent is not enumerable
                // easily — rely on sibling/MediaStore above. Extra: re-scan all tasks for this anime.
                DownloadManager.tasks.value
                    .filter { it.animeId == animeId }
                    .forEach { task ->
                        task.sidecarPaths.forEach(::addSidecar)
                        task.workDir?.let { wd ->
                            runCatching {
                                KmpFileSystem.listDir(wd).forEach { name ->
                                    val lower = name.lowercase()
                                    if (lower.endsWith(".ass") || lower.endsWith(".vtt") ||
                                        lower.endsWith(".srt") || lower.endsWith(".ssa")
                                    ) {
                                        addSidecar("$wd/$name")
                                    }
                                }
                            }
                        }
                    }
                workRootCandidates.forEach { /* keep for future listDir of work root */ }
            } catch (e: Exception) {
                println("[WatchVM] offline subtitle last-resort scan: ${e.message}")
            }
        }

        if (subs.isEmpty()) {
            println(
                "[WatchVM] loadOfflineStream: no subtitle files found next to $normalizedPath " +
                    "(tasks=${matchingTasks.size} sidecars=${matchingTasks.flatMap { it.sidecarPaths }})",
            )
        } else {
            println(
                "[WatchVM] loadOfflineStream: found ${subs.size} subtitle(s) — " +
                    subs.joinToString { "${it.languageName} (${it.format})" },
            )
        }

        val defaultSubUrl = preferredSubtitleUrl(subs.toList())

        // Start the local file immediately. Online-caption scrape (MegaPlay) is background-only
        // and must not attach stream Referer headers to the video — that used to send
        // content:// through LocalStreamProxy, which cannot open it.
        _uiState.update {
            it.copy(
                isLoading = false,
                isLoadingVideo = false,
                loadingMessage = null,
                currentQuality = "Offline",
                availableQualities = listOf("Offline" to normalizedPath),
                availableSubtitles = subs.toList(),
                currentSubtitleUrl = defaultSubUrl,
                currentFontsDir = dir.takeUnless { folder ->
                    folder.startsWith("content://", ignoreCase = true)
                },
                streamingData = null,
                currentServer = "offline",
            )
        }

        val onlineSubs = fetchOnlineSubtitlesForOfflineEpisode(animeId, episodeNumber)
        if (_uiState.value.offlinePath != path) return
        var addedOnline = 0
        onlineSubs.forEach { remote ->
            val url = remote.url ?: return@forEach
            if (!seenSubtitleUrls.add(url)) return@forEach
            subs.add(remote)
            addedOnline++
        }
        if (addedOnline == 0) return
        _uiState.update {
            it.copy(availableSubtitles = subs.toList())
        }
    }

    private suspend fun fetchOnlineSubtitlesForOfflineEpisode(
        animeId: String,
        episodeNumber: Int,
    ): List<com.r3ap3redit.anisurgex.data.models.SubtitleData> {
        return runCatching {
            val details = infoService.getAnimeDetails(animeId, includeEpisodes = false)
            val anilistId = details?.anilistId?.takeIf { it > 0 }
                ?: _uiState.value.episodeData?.anilistId
                ?: return emptyList()
            val priority = runCatching { settingsStore.serverPriorityFlow.first() }.getOrDefault(emptyList())
            val pinned = userPinnedStreamServer
            val server = pinned?.takeIf { it.isNotBlank() && !it.isAutoServer() }
                ?: priority.firstOrNull { !it.isAutoServer() }
                ?: "anikoto-m3"
            val apiSource = server.removeSuffix("-dub").removeSuffix(":dub")
            val wantDub = _uiState.value.defaultLang ||
                com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(server)
            val response = infoService.getVideoStream(anilistId, episodeNumber, apiSource)
            val section = if (wantDub) response?.dub ?: response?.sub else response?.sub ?: response?.dub
            val headers = section?.streams?.firstOrNull()?.headers?.asHttpHeaderMap().orEmpty()
            com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.fromStreamSection(section).mapNotNull { sub ->
                val url = sub.url?.trim().orEmpty()
                if (url.isBlank()) return@mapNotNull null
                val label = (sub.title ?: sub.resolvedLang)?.trim().orEmpty().ifBlank { "Default" }
                com.r3ap3redit.anisurgex.data.models.SubtitleData(
                    languageName = label,
                    title = label,
                    url = url,
                    format = sub.format,
                    isOnline = true,
                    headers = headers.takeIf { it.isNotEmpty() },
                )
            }
        }.getOrElse { e ->
            println("[WatchVM] offline online-subs scrape failed: ${e.message}")
            emptyList()
        }
    }

    fun downloadSubtitleTrack(url: String?) {
        val track = _uiState.value.availableSubtitles.firstOrNull { it.url == url } ?: return
        val remote = track.url?.trim().orEmpty()
        if (remote.isBlank() || !remote.startsWith("http")) return
        val state = _uiState.value
        val anilistId = state.episodeData?.anilistId ?: state.streamingAnilistId ?: 0
        DownloadManager.startSubtitleOnlyDownload(
            animeId = state.animeId.ifBlank { currentAnimeId },
            anilistId = anilistId,
            episodeNumber = state.currentEpisodeNumber,
            title = state.episodeData?.title?.displayTitle(false)
                ?: state.offlineTitle
                ?: "Episode",
            coverImage = null,
            server = state.currentServer.ifBlank { userPinnedStreamServer.orEmpty() }.ifBlank { "anikoto-m3" },
            subtitleLabels = listOfNotNull(track.title ?: track.resolvedLang),
            headers = track.headers,
            subtitleTracks = listOf(remote to (track.title ?: track.resolvedLang ?: "Default")),
        )
        viewModelScope.launch {
            // Refresh local list after the job can finish (best-effort).
            kotlinx.coroutines.delay(2500)
            val path = state.offlinePath ?: return@launch
            if (_uiState.value.offlinePath == path) {
                loadOfflineStream(path)
            }
        }
    }

    fun tryDefaultExternalPlayer() {
        val state = _uiState.value
        if (!state.shouldOpenDefaultExternalPlayer()) return
        _uiState.update { it.copy(externalPlayerLaunchAttempted = true) }
        val appId = state.externalPlayerSettings?.appId.orEmpty()
        val installed = runCatching {
            com.r3ap3redit.anisurgex.player.ExternalPlayer.supportedApps()
                .any { it.id == appId && it.installed }
        }.getOrDefault(false)
        if (!installed) {
            _uiState.update { it.copy(berriesToast = "Selected external player unavailable. Using built-in player.") }
            return
        }
        playInExternalPlayer(appId, allowFallback = false)
    }

    fun resumeBuiltInPlayer() {
        com.r3ap3redit.anisurgex.player.ExternalPlayer.playbackEnded()
        _uiState.update { it.copy(externalPlayerActive = false, externalPlayerLaunchAttempted = true) }
    }

    fun playInExternalPlayer(
        preferredAppId: String? = null,
        allowFallback: Boolean = true,
        currentPositionSec: Double? = null,
    ): Boolean {
        val state = _uiState.value
        val currentUrl = state.externalPlayerUrl()
        if (state.isLoadingVideo || state.embedUrl != null || currentUrl == null) {
            _uiState.update { it.copy(berriesToast = "Wait for a playable stream before opening externally") }
            return false
        }
        val headers = state.streamingData?.sources?.find { it.url == currentUrl }?.headers
            ?: state.streamingData?.sources?.firstOrNull()?.headers
            ?: state.streamingData?.headers
        val isLocal = state.offlinePath != null ||
            currentUrl.startsWith("file://") ||
            currentUrl.startsWith("content://") ||
            (!currentUrl.startsWith("http://") && !currentUrl.startsWith("https://"))
        val playUrl = if (!isLocal && shouldProxyForExternal(currentUrl, state.currentServer, headers)) {
            com.r3ap3redit.anisurgex.player.StreamProxy.proxyUrl(currentUrl, headers)
        } else {
            currentUrl
        }
        val subs = state.availableSubtitles.mapNotNull { sub ->
            val url = sub.url ?: return@mapNotNull null
            url to sub.displayLabel
        }
        val title = buildString {
            val name = state.episodeData?.title?.displayTitle(false) ?: state.offlineTitle.orEmpty()
            if (name.isNotBlank()) append(name)
            if (state.currentEpisodeNumber > 0) {
                if (isNotEmpty()) append(" — ")
                append("Episode ${state.currentEpisodeNumber}")
            }
        }.ifBlank { "Anisurge" }
        val opened = com.r3ap3redit.anisurgex.player.ExternalPlayer.open(
            com.r3ap3redit.anisurgex.player.ExternalPlayRequest(
                url = playUrl,
                title = title,
                isLocalFile = isLocal,
                mimeType = when {
                    isLocal && playUrl.contains(".mp4", true) -> "video/mp4"
                    isLocal -> "video/x-matroska"
                    playUrl.contains(".m3u8", true) -> "application/x-mpegURL"
                    else -> "video/*"
                },
                headers = headers,
                subtitlePaths = subs,
                startPositionMs = externalPlayerPositionMs(currentPositionSec, state.savedWatchPosition),
                preferredAppId = preferredAppId,
                allowFallback = allowFallback,
            ),
        )
        if (opened) {
            _uiState.update {
                it.copy(externalPlayerActive = true, externalPlayerLaunchAttempted = true)
            }
        } else {
            _uiState.update {
                it.copy(berriesToast = "Could not open external player. Using built-in player.")
            }
        }
        return opened
    }

    private fun shouldProxyForExternal(
        url: String,
        server: String,
        headers: Map<String, String>?,
    ): Boolean {
        if (!headers.isNullOrEmpty()) return true
        return com.r3ap3redit.anisurgex.utils.HlsPngTsStrip.isAnikotoFamilyServer(server) ||
            com.r3ap3redit.anisurgex.utils.HlsPngTsStrip.isMewstreamHlsHost(url) ||
            com.r3ap3redit.anisurgex.utils.HlsPngTsStrip.isLookaroundSegmentHost(url)
    }

    private fun offlineSubtitleUrl(path: String): String {
        return when {
            path.startsWith("content://") || path.startsWith("file://") -> path
            else -> com.r3ap3redit.anisurgex.utils.MediaPaths.toFileUri(path)
        }
    }

    private suspend fun fetchEpisodeData(episodeNumber: Int, reqServer: String? = null, reqLang: String? = null) {
        val generation = streamLoadGeneration
        if (_uiState.value.offlinePath != null) {
            return
        }

        DebugCaptureManager.log("WatchVM", "fetchEpisodeData ep=$episodeNumber reqServer=$reqServer reqLang=$reqLang", "info")
        DebugCaptureManager.event("episode_fetch", "episode=$episodeNumber server=$reqServer lang=$reqLang")

        // Ensure defaultLang is loaded from DataStore before first stream pick (avoids race with flow collect).
        val storedDefaultLang = runCatching { settingsStore.defaultLangFlow.first() }.getOrDefault(_uiState.value.defaultLang)
        if (_uiState.value.defaultLang != storedDefaultLang) {
            _uiState.update { it.copy(defaultLang = storedDefaultLang) }
        }
        // Same for the start-with mode ("auto" vs "priority") — must be fresh before pickStreamServer.
        defaultServerMode = runCatching { settingsStore.getDefaultServerMode() }.getOrDefault(defaultServerMode)
        val storedIncludeHentai =
            runCatching { settingsStore.includeHentaiFlow.first() }.getOrDefault(_uiState.value.includeHentai)
        // Resolve adult flag before server pick so hentai-only mirrors apply on first stream.
        val isAdult = resolveIsAdultContent(currentAnimeId)
        // Same for donghua: CN servers must be preferred/hidden before the pick.
        val isDonghua = resolveIsDonghua(currentAnimeId)
        _uiState.update {
            it.copy(
                defaultLang = storedDefaultLang,
                includeHentai = storedIncludeHentai,
                isAdultContent = isAdult,
                isDonghuaContent = isDonghua,
            )
        }

        val (streamLang, streamServer) = pickStreamServer(reqServer, reqLang)

        _uiState.update {
            it.copy(
                isLoading = true,
                loadingMessage = "Fetching episode data...",
                targetLang = streamLang,
                currentServer = streamServer,
            )
        }
        println("[WatchVM] selected stream server=$streamServer lang=$streamLang anime=$currentAnimeId ep=$episodeNumber")

        val data = infoService.getWatchInfo(currentAnimeId, ep = episodeNumber.toString())

        if (!coroutineContext.isActive || _uiState.value.offlinePath != null) {
            return
        }

        if (data != null) {
            val slug = data.anime?.animeId?.takeIf { it.isNotBlank() } ?: currentAnimeId
            // Resolve anilistId reliably like AnimeInfoViewModel (uses /anime details endpoint which includes anilist_id)
            val resolvedAnilistId = data.anilistId?.takeIf { it > 0 }
                ?: runCatching { infoService.getAnimeDetails(slug, includeEpisodes = false)?.anilistId }.getOrNull()
                    ?.takeIf { it > 0 }
            val initialEpisodes = data.episodes
                ?.takeIf { it.isNotEmpty() }
                ?: cachedEpisodeList?.takeIf { cachedEpisodeListKey == slug && it.isNotEmpty() }
                ?: synthesizeEpisodesFromCount(data.anime?.epCount ?: data.anime?.episodes)
            val initialData = data.copy(episodes = initialEpisodes.takeIf { it.isNotEmpty() })
            _uiState.update { state ->
                val apiProgress = data.progress?.takeIf { progressMatchesEpisode(it.episodeId, episodeNumber) }
                val apiResume = apiProgress?.currentTime
                // Fully-watched rows (server snaps near-end saves to full duration) — rewatch from 0.
                val completedResume = apiResume != null && apiProgress?.duration != null &&
                        apiProgress.duration > 0 && apiResume >= apiProgress.duration - 1.0
                val mergedResume = if (completedResume) 0.0
                else resolveWatchResume(apiResume, state.savedWatchPosition, state.authoritativeResumeSeconds)
                state.copy(
                    isLoading = false,
                    loadingMessage = "Fetching streaming URL...",
                    savedWatchPosition = mergedResume,
                    streamingAnilistId = resolvedAnilistId ?: data.anilistId?.takeIf { it > 0 },
                    episodeData = initialData,
                )
            }
            if (data.folder?.uppercase() in setOf("PLANNING", "PLAN_TO_WATCH")) {
                viewModelScope.launch {
                    if (syncManager?.isAutoSyncEnabled() == true) {
                        updateWatchlistStatus("WATCHING")
                    }
                }
            }

            coroutineScope {
                val streamJob = launch {
                    if (_uiState.value.offlinePath == null && coroutineContext.isActive) {
                        loadVideoStream(
                            streamServer,
                            resolvedAnilistId ?: data.anilistId,
                            generation = generation,
                        )
                    }
                }
                val loadedEpisodesDeferred = async {
                    reuseOrNullEpisodes(data, slug) ?: fetchAllEpisodes(slug)
                }
                val progressDeferred = async {
                    fetchEpisodeProgress(currentAnimeId, data)
                }
                val aniZipMetadataDeferred = async {
                    // Prefer the reliably resolved AniList ID for AniZip episode names and artwork.
                    val alId = resolvedAnilistId ?: data.anilistId?.takeIf { it > 0 }
                    println("[WatchVM] Episode metadata: anilistId=$alId for anime=$currentAnimeId (slug=$slug)")
                    alId?.let { id ->
                        val metadata = runCatching { anizipService.getEpisodeMetadata(id) }.getOrNull()
                        println("[WatchVM] Episode metadata: got ${metadata?.size ?: 0} entries for anilist=$id")
                        metadata ?: emptyMap()
                    } ?: emptyMap()
                }

                val loadedEpisodes = loadedEpisodesDeferred.await()
                val providerEpisodes = when {
                    loadedEpisodes.isNotEmpty() -> loadedEpisodes
                    data.episodes?.isNotEmpty() == true -> data.episodes
                    else -> {
                        val total = data.anime?.epCount ?: data.anime?.episodes
                        synthesizeEpisodesFromCount(total)
                    }
                }
                val aniZipMetadata = aniZipMetadataDeferred.await()
                val mergedEpisodes = providerEpisodes.map { episode ->
                    val metadata = aniZipMetadata[episode.number.toString()] ?: return@map episode
                    episode.copy(
                        title = episode.resolvedTitleOrNull() ?: metadata.title,
                        titleRomaji = episode.titleRomaji ?: metadata.romajiTitle,
                        titleJapanese = episode.titleJapanese ?: metadata.japaneseTitle,
                        thumbnail = episode.thumbnail ?: metadata.imageUrl,
                        duration = episode.duration ?: metadata.runtimeMinutes?.times(60),
                    )
                }
                cachedEpisodeList = mergedEpisodes.takeIf { it.isNotEmpty() }
                cachedEpisodeListKey = slug
                val dataWithEpisodes = data.copy(episodes = mergedEpisodes.takeIf { it.isNotEmpty() })
                val progressMap = progressDeferred.await()
                val thumbnailMap = aniZipMetadata.mapNotNull { (number, metadata) ->
                    metadata.imageUrl?.let { number to it }
                }.toMap()

                if (coroutineContext.isActive && _uiState.value.offlinePath == null) {
                    _uiState.update { state ->
                        state.copy(
                            episodeData = dataWithEpisodes,
                            episodeProgress = progressMap,
                            thumbnails = thumbnailMap,
                        )
                    }
                }
                streamJob.join()
            }
        } else {
            _uiState.update { it.copy(isLoading = false, isLoadingVideo = false, loadingMessage = null) }
        }
    }

    private suspend fun fetchEpisodeProgress(
        requestedAnimeId: String,
        data: WatchInfoResponse,
    ): Map<Int, WatchEpisodeProgress> {
        val detailsAnimeId = data.anime?.animeId
        val detailsAnilistId = data.anime?.anilistId
        val detailsMalId = data.anime?.malId
        val serverProgress = runCatching {
            homeService.fetchAllContinueWatching()
                .filter { item ->
                    val itemAnimeId = item.animeId
                    val itemAnimeIdStr = item.effectiveAnimeId
                    val matchId = itemAnimeId == requestedAnimeId || itemAnimeIdStr == requestedAnimeId
                    val matchDetailsId = detailsAnimeId != null &&
                            (itemAnimeId == detailsAnimeId || itemAnimeIdStr == detailsAnimeId)
                    val matchAnilist = detailsAnilistId != null &&
                            item.anime.anilistId != null &&
                            detailsAnilistId == item.anime.anilistId
                    val matchMal = detailsMalId != null &&
                            item.anime.malId != null &&
                            detailsMalId == item.anime.malId

                    matchId || matchDetailsId || matchAnilist || matchMal
                }
                .associate { it.displayEpisode to WatchEpisodeProgress(it.progress, it.duration) }
        }.getOrElse {
            println("[WatchVM] fetchEpisodeProgress server error: ${it.message}")
            emptyMap()
        }

        // Merge local (offline) progress — local takes priority when newer/higher
        val localProgress = com.r3ap3redit.anisurgex.data.services.LocalProgressStore
            .getForAnime(requestedAnimeId, ownerKey = LocalProgressStore.ACCOUNT_OWNER_KEY)
            .mapValues { (_, entry) -> WatchEpisodeProgress(entry.currentTime, entry.duration) }

        if (localProgress.isEmpty()) return serverProgress
        if (serverProgress.isEmpty()) return localProgress

        val merged = serverProgress.toMutableMap()
        for ((ep, local) in localProgress) {
            val server = merged[ep]
            if (server == null || local.currentTime > server.currentTime) {
                merged[ep] = local
            }
        }
        return merged
    }

    /**
     * Resolves sub/dub and server for a fetch. Uses [reqServer]/[reqLang] when supplied (e.g. deep link /
     * continue-watching language), otherwise applies Settings default audio (defaultLang) and picks a
     * selectable server id in that language bucket (`base` = sub, `base-dub` = dub).
     */
    private fun supportsServerLang(serverId: String, lang: String): Boolean {
        if (serverId.isAutoServer()) return true
        // Prefer expanded selectable rows so "suzu" (Sub) is not accepted for dub preference.
        val selectable = serverRepository.getSelectableServerInfo(serverId)
        if (selectable != null) {
            return when (lang) {
                "dub" -> selectable.type == "dub" ||
                    (selectable.type == "sub_dub" && isDubSelectableServerId(serverId))
                "sub" -> selectable.type == "sub" ||
                    (selectable.type == "sub_dub" && !isDubSelectableServerId(serverId))
                else -> true
            }
        }
        val info = serverRepository.getServerById(serverId) ?: return false
        return when (lang) {
            "dub" -> info.supportsDub && (info.type != "sub")
            "sub" -> info.supportsSub && (info.type != "dub")
            else -> true
        }
    }

    /**
     * Probe set is **language-specific**:
     * - `anikoto-m3` means sub streams exist
     * - `anikoto-m3-dub` means dub streams exist
     *
     * Never treat base-id availability as "dub works" — that caused endless Auto failover
     * on dub (every source looked available, then batch_scrape.dub was empty → spin forever).
     */
    private fun isProbedAvailableForLang(
        serverId: String,
        lang: String,
        available: Set<String>,
    ): Boolean {
        if (available.isEmpty()) return true // probe not finished — allow try
        val id = serverId.lowercase()
        if (id in available) return true
        // Sub rows may be listed as base only; dub rows must be the explicit `-dub` id.
        if (lang == "sub" && !isDubSelectableServerId(id)) {
            val base = id.removeSuffix("-dub").removeSuffix(":dub")
            return base in available
        }
        return false
    }

    /** Adult title if AniList is_adult or genres include Hentai. */
    private suspend fun resolveIsAdultContent(animeId: String): Boolean {
        if (animeId.isBlank()) return false
        val details = runCatching {
            infoService.getAnimeDetails(animeId, includeEpisodes = false)
        }.getOrNull() ?: return false
        if (details.isAdult) return true
        return details.genres.any { it.equals("Hentai", ignoreCase = true) }
    }

    /** Donghua = Chinese origin. Genre tags are unreliable (Link Click has none) — country only. */
    private suspend fun resolveIsDonghua(animeId: String): Boolean {
        if (animeId.isBlank()) return false
        val details = runCatching {
            infoService.getAnimeDetails(animeId, includeEpisodes = false)
        }.getOrNull() ?: return false
        return details.countryOfOrigin.equals("CN", ignoreCase = true)
    }

    /** True when this selectable/source id is a hentai catalog row (id or label contains "hentai"). */
    private fun isHentaiSourceId(serverId: String): Boolean {
        val lower = serverId.lowercase()
        if (lower.contains("hentai")) return true
        val base = lower.removeSuffix("-dub").removeSuffix(":dub")
        val info = serverRepository.getServerById(base)
            ?: serverRepository.getSelectableServerInfo(serverId)
            ?: serverRepository.getServerById(serverId)
        return info?.isHentaiServer() == true
    }

    /** True when this id is a donghua source: `-CN` in the id **or** catalog label (`dw-CN` on id `donghuaworld`). */
    private fun isDonghuaSourceId(serverId: String): Boolean {
        if (serverId.isDonghuaServerId()) return true
        val base = serverId.lowercase().removeSuffix("-dub").removeSuffix(":dub")
        val info = serverRepository.getServerById(base)
            ?: serverRepository.getSelectableServerInfo(serverId)
        return info?.isDonghuaServer() == true
    }

    /**
     * Stream priority with hentai preference applied:
     * adult + includeHentai → only hentai-named servers; else exclude them.
     */
    private fun contentAwarePriority(): List<String> {
        val state = _uiState.value
        return serverRepository.getFallbackPriority()
            .filterIdsForHentaiPreference(
                includeHentai = state.includeHentai,
                isAdultContent = state.isAdultContent,
                isHentaiId = { isHentaiSourceId(it) },
            )
            // Donghua: CN-suffixed servers first for Chinese titles, hidden otherwise.
            .filterIdsForDonghua(state.isDonghuaContent, isDonghuaId = { isDonghuaSourceId(it) })
            // Home-first hoisting is an Auto-rotation policy only — never override the
            // saved priority order when playback starts on the user's top server.
            .let { if (state.autoServerMode) homeFirstServerPriority(it) else it }
    }

    private fun pickStreamServer(reqServer: String?, reqLang: String?): Pair<String, String> {
        val state = _uiState.value
        val preferenceIfUnset = if (state.defaultLang) "dub" else "sub"
        val effectiveLang = normalizeWatchLang(reqLang ?: state.targetLang, preferenceIfUnset)

        fun fallbackServerForLang(lang: String): String {
            val available = state.availableStreamServersThisEpisode
            val priority = contentAwarePriority()
            // Prefer probed-available mirrors first (Auto mode parallel probe).
            if (available.isNotEmpty()) {
                for (id in priority) {
                    if (id.isAutoServer()) continue
                    if (id in failedAutoServersThisEpisode) continue
                    if (supportsServerLang(id, lang) && isProbedAvailableForLang(id, lang, available)) {
                        return id
                    }
                }
            }
            for (id in priority) {
                if (id.isAutoServer()) continue
                if (id in failedAutoServersThisEpisode) continue
                if (supportsServerLang(id, lang)) return id
            }
            // Last resort: if priority only had base catalog ids, map dub → base-dub when catalog allows.
            if (lang == "dub") {
                for (id in priority) {
                    if (isDubSelectableServerId(id)) continue
                    val base = serverRepository.getServerById(id) ?: continue
                    if (base.supportsDub) {
                        val dubId = if (id.endsWith("-dub", ignoreCase = true)) id else "$id-dub"
                        if (supportsServerLang(dubId, "dub") || base.type == "sub_dub") return dubId
                    }
                }
            }
            return priority.firstOrNull { !it.isAutoServer() }
                ?: if (state.includeHentai && state.isAdultContent) "hanime" else BUILTIN_DEFAULT_STREAM_SOURCE_ID
        }

        if (reqServer != null) {
            val s = reqServer.lowercase()
            if (s.isAutoServer()) {
                return effectiveLang to AUTO_SERVER_ID
            }
            val lang = normalizeWatchLang(reqLang ?: state.targetLang, preferenceIfUnset)
            // Align explicit server with requested language when catalog expands sub_dub → base / base-dub.
            val aligned = when {
                lang == "dub" && !isDubSelectableServerId(s) -> {
                    val base = serverRepository.getServerById(s)
                    if (base?.supportsDub == true && base.type != "dub") "$s-dub" else s
                }
                lang == "sub" && isDubSelectableServerId(s) -> s.removeSuffix("-dub").removeSuffix(":dub")
                else -> s
            }
            return lang to aligned
        }

        // Auto mode (default): resolve to virtual Auto so loadVideoStream runs parallel probe pick.
        // Priority mode without a pin: fall through to fallbackServerForLang → top of the
        // user's saved order (never Auto), honoring the requested sub/dub language.
        if (state.autoServerMode && userPinnedStreamServer == null && defaultServerMode != "priority") {
            return effectiveLang to AUTO_SERVER_ID
        }

        userPinnedStreamServer?.takeIf { supportsServerLang(it, effectiveLang) }?.let { pinned ->
            return effectiveLang to pinned
        }

        val prior = state.currentServer.lowercase().takeIf {
            it.isNotBlank() &&
                !it.equals("offline", ignoreCase = true) &&
                !it.isAutoServer()
        }
        if (prior != null && supportsServerLang(prior, effectiveLang) && !state.autoServerMode) {
            return effectiveLang to prior
        }

        if (state.autoServerMode && defaultServerMode != "priority") {
            return effectiveLang to AUTO_SERVER_ID
        }

        return effectiveLang to fallbackServerForLang(effectiveLang)
    }

    private fun normalizeWatchLang(raw: String?, fallback: String): String {
        val v = raw?.lowercase()
        return when (v) {
            "dub", "sub" -> v
            else -> fallback
        }
    }

    /**
     * If [cachedEpisodeList] holds a non-empty list for the same anime, reuse it and
     * avoid redundant paginated `/episodes` calls when only the episode number changed.
     */
    private fun reuseOrNullEpisodes(
        newData: WatchInfoResponse,
        slug: String,
    ): List<EpisodeItem>? {
        val list = cachedEpisodeList
        if (list.isNullOrEmpty()) return null
        val newKey = newData.anime?.animeId?.takeIf { it.isNotBlank() } ?: slug
        val oldKey = cachedEpisodeListKey ?: return null
        return if (oldKey == newKey) list else null
    }

    private suspend fun fetchAllEpisodes(slug: String): List<EpisodeItem> {
        val all = mutableListOf<EpisodeItem>()
        var offset = 0
        val limit = 100
        var page = 0
        while (true) {
            val response = infoService.getEpisodes(slug, limit = limit, offset = offset) ?: break
            if (response.episodes.isEmpty()) break
            all.addAll(response.episodes)
            val total = response.total
            if (total != null && all.size >= total) break
            if (response.episodes.size < limit) break
            offset += limit
            // A server that ignores `offset` (or reports a wrong `total`) would otherwise
            // loop forever and grow this list until the heap is exhausted.
            if (++page >= MAX_EPISODE_PAGES || all.size >= MAX_EPISODES) break
        }
        return all
    }

    private fun synthesizeEpisodesFromCount(count: Int?): List<EpisodeItem> {
        val n = count?.takeIf { it > 0 } ?: return emptyList()
        return (1..n).map { EpisodeItem(number = it, id = "ep-$it") }
    }

    private suspend fun loadVideoStream(
        serverName: String,
        explicitAnilistId: Int? = null,
        generation: Int,
    ) {
        if (!coroutineContext.isActive || !isCurrentStream(generation)) return
        if (_uiState.value.offlinePath != null) {
            return
        }

        // Virtual Auto (or blank while Auto mode is on) → parallel probe then a real source.
        if (serverName.isBlank() || serverName.isAutoServer()) {
            resolveAndLoadAutoServer(explicitAnilistId = explicitAnilistId, generation = generation)
            return
        }

        DebugCaptureManager.setStreamingServer(serverName)
        DebugCaptureManager.log("WatchVM", "loadVideoStream server=$serverName anilistId=${explicitAnilistId ?: _uiState.value.episodeData?.anilistId} ep=${_uiState.value.currentEpisodeNumber}", "info")

        currentServerAttemptStartedAtMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        failoverJob?.cancel()
        lastPlaybackSurfaceChangeMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        lastSkipEpisodeLengthSec = 0.0
        val currState = _uiState.value
        var anilistId = explicitAnilistId ?: currState.episodeData?.anilistId

        val episodeNum = currState.currentEpisodeNumber

        if (parseExtensionServerId(serverName) != null) {
            loadExtensionStream(serverName, episodeNum, generation)
            return
        }

        if (anilistId == null) {
            val details = infoService.getAnimeDetails(currentAnimeId)
            anilistId = details?.anilistId
        }

        if (anilistId == null) {
            _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null) }
            return
        }

        val legacyDub = isDubSelectableServerId(serverName)
        val baseSource = when {
            serverName.endsWith("-dub", ignoreCase = true) -> serverName.dropLast(4)
            serverName.endsWith(":dub", ignoreCase = true) -> serverName.dropLast(4)
            else -> serverName
        }
        // Scrape source: flix-if reuses the same batch_scrape `source=flix` payload, but the
        // *player* path must stay separate — flix = m3u8/MPV, flix-if = iframe only.
        var apiSource = if (baseSource.equals("flix-if", ignoreCase = true)) "flix" else baseSource
        val meta = serverRepository.getServerById(serverName)
            ?: serverRepository.getServerById(baseSource)
            ?: serverRepository.getServerById(apiSource)
        val selectable = serverRepository.getSelectableServerInfo(serverName)
        val isMegaplay = apiSource.equals("megaplay", ignoreCase = true)
        val isNativeFlix = baseSource.equals("flix", ignoreCase = true)
        val isFlixIframe = baseSource.equals("flix-if", ignoreCase = true)
        // Language is driven by selectable id (`*-dub`) first, then targetLang (Dub tab).
        // Expand-to-selectable marks base rows as type="sub" — that must not force sub audio
        // when the user is on the Dub tab.
        val preferenceIfUnset = if (currState.defaultLang) "dub" else "sub"
        val wantLang = normalizeWatchLang(currState.targetLang, preferenceIfUnset)
        val isDub = legacyDub || wantLang == "dub" ||
            selectable?.type == "dub" || meta?.type == "dub"

        // ── WebView / iframe servers ─────────────────────────────────────────
        // Use the in-app player (MPV/Exo) whenever possible so captions + settings work.
        // Pure HTML embeds (Megaplay) only on phone; TV/Desktop auto-switch to a native source.
        // CRITICAL: `flix` is NEVER WebView — only `flix-if` is the iframe Flix server.
        val isUserPinned = userPinnedStreamServer.equals(serverName, ignoreCase = true) ||
            userPinnedStreamServer.equals(apiSource, ignoreCase = true)

        // Megaplay: resolve the stream natively (same MegaPlay backend as `anikoto-m3`) so it plays
        // in the in-app player with captions, settings and Chromecast. The embed stays as fallback.
        val nativeMegaplay = isMegaplay && run {
            val lang = if (isDub) "dub" else "sub"
            val probe = try {
                withTimeoutOrNull(8_000L) {
                    infoService.getVideoStream(
                        anilistId,
                        episodeNum,
                        com.r3ap3redit.anisurgex.data.services.builtin.MegaPlayStreamResolver.SOURCE_ID,
                        currState.episodeData?.malId,
                        lang,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                println("[WatchVM] megaplay native probe error: ${e.message}")
                null
            }
            val slot = if (isDub) probe?.dub else probe?.sub
            val ok = slot?.streams.orEmpty().any { isDirectPlayableMediaUrl(it.url) }
            println("[WatchVM] megaplay native=${ok} lang=$lang anilist=$anilistId ep=$episodeNum")
            ok
        }
        if (nativeMegaplay) {
            apiSource = com.r3ap3redit.anisurgex.data.services.builtin.MegaPlayStreamResolver.SOURCE_ID
        }
        if (!coroutineContext.isActive || !isCurrentStream(generation)) return

        val useWebViewPath = !isNativeFlix && !nativeMegaplay && (
            isMegaplay ||
                isFlixIframe ||
                meta?.playerType == com.r3ap3redit.anisurgex.data.models.PlayerType.WEBVIEW
            )

        if (useWebViewPath) {
            if (isMegaplay) {
                if (!coroutineContext.isActive || !isCurrentStream(generation)) return
                val lang = if (isDub) "dub" else "sub"
                val resume = currState.savedWatchPosition.coerceAtLeast(0.0).toInt()
                val iframeUrl =
                    "https://meg.anisurge.lol/mega/$anilistId/$episodeNum?category=$lang&start_at=$resume"
                _uiState.update { state ->
                    state.copy(
                        isLoadingVideo = false,
                        loadingMessage = null,
                        embedUrl = iframeUrl,
                        streamingData = com.r3ap3redit.anisurgex.data.models.StreamingData(embedUrl = iframeUrl),
                        availableQualities = emptyList(),
                        availableSubtitles = emptyList(),
                        currentSubtitleUrl = null,
                        offlinePath = null,
                        currentServer = serverName,
                    )
                }
                return
            }

            // Non-megaplay: probe batch_scrape for real media URLs first.
            var useNativePlayer = false
            try {
                val response = infoService.getVideoStream(anilistId, episodeNum, apiSource)
                if (!coroutineContext.isActive || !isCurrentStream(generation)) return
                val streamSection = if (isDub) response?.dub else response?.sub
                    ?: response?.sub ?: response?.dub
                val direct = streamSection?.streams.orEmpty().filter { stream ->
                    isDirectPlayableMediaUrl(stream.url)
                }
                if (direct.isNotEmpty()) {
                    println("[WatchVM] WEBVIEW server=$serverName → native player (${direct.size} streams)")
                    DebugCaptureManager.log("WatchVM", "webview→native server=$serverName", "info")
                    useNativePlayer = true
                    // Fall through to MPV path (same getVideoStream will run again — acceptable).
                } else {
                    var embed = streamSection?.streams?.firstOrNull()?.resolvedEmbedUrl
                        ?: streamSection?.streams?.firstOrNull()?.embedUrl
                        ?: streamSection?.streams?.firstOrNull()?.url?.takeIf {
                            it.startsWith("http", ignoreCase = true) && !isDirectPlayableMediaUrl(it)
                        }
                        ?: streamSection?.episodeId?.takeIf { it.startsWith("http", ignoreCase = true) }
                    if (embed != null) {
                        val lower = embed.lowercase()
                        if (lower.contains("flixcloud") || apiSource.contains("flix", ignoreCase = true)) {
                            embed += if (embed.contains("?")) "&a=${if (isDub) 1 else 0}" else "?a=${if (isDub) 1 else 0}"
                            embed += "&autoplay=true"
                            val r = currState.savedWatchPosition.coerceAtLeast(0.0).toInt()
                            if (r > 0) embed += "&start_at=$r"
                        }
                        _uiState.update { state ->
                            state.copy(
                                isLoadingVideo = false,
                                loadingMessage = null,
                                embedUrl = embed,
                                streamingData = com.r3ap3redit.anisurgex.data.models.StreamingData(embedUrl = embed),
                                availableQualities = emptyList(),
                                availableSubtitles = emptyList(),
                                currentSubtitleUrl = null,
                                offlinePath = null,
                                currentServer = serverName,
                            )
                        }
                        return
                    }
                    failedAutoServersThisEpisode.add(serverName.lowercase())
                    tryNextServerAfterPlaybackFailure(currState.savedWatchPosition.coerceAtLeast(0.0))
                    return
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                println("[WatchVM] webview probe error server=$serverName: ${e.message}")
            }
            if (!useNativePlayer) return
            // else: fall through to normal MPV path
        }

        // ── Normal mpv path — clear any stale embedUrl ───────────────────────
        if (!coroutineContext.isActive || !isCurrentStream(generation)) return
        _uiState.update { if (it.embedUrl != null) it.copy(embedUrl = null) else it }

        val initialServerLabel = serverRepository.getServerById(serverName)?.label ?: serverName.uppercase()
        _uiState.update { state ->
            // Don't invent a failover pill on first try — only keep one if auto-switch already started.
            val failover = state.serverFailoverStatus?.let { prev ->
                if (prev.isAutoSwitching || prev.failedServer.isNotBlank()) {
                    prev.copy(
                        nextServer = initialServerLabel,
                        isAutoSwitching = true,
                        message = if (prev.failedServer.isNotBlank()) {
                            "${prev.failedServer} failed — trying $initialServerLabel…"
                        } else {
                            "Testing $initialServerLabel…"
                        },
                    )
                } else prev
            }
            state.copy(
                isLoadingVideo = true,
                currentServer = serverName,
                // Short label only — WatchLoadingChrome renders the glass pill, not raw prose.
                loadingMessage = initialServerLabel,
                serverFailoverStatus = failover,
            )
        }

        try {
            val scrapeSource = apiSource
            val watchAnilistId = explicitAnilistId
                ?: currState.episodeData?.anilistId
                ?: currState.episodeData?.anime?.anilistId
            val watchMalId = currState.episodeData?.malId
                ?: currState.episodeData?.anime?.malId
                ?: (if (watchAnilistId != null && watchAnilistId > 0) com.r3ap3redit.anisurgex.AppComponent.malAnilistIdCache.getMalForAnilist(watchAnilistId) else null)

            if (watchAnilistId != null && watchAnilistId > 0 && serverProbeJob == null) {
                startServerProbeJob(watchAnilistId, episodeNum, serverName, generation)
            }

            val titleEnglish = currState.episodeData?.title?.english
                ?: currState.episodeData?.anime?.title?.english
            val titleRomaji = currState.episodeData?.title?.romaji
                ?: currState.episodeData?.anime?.title?.romaji
            val titleDisplay = currState.episodeData?.title?.displayTitle
                ?: currentAnimeId

            val titles = listOfNotNull(titleEnglish, titleRomaji, titleDisplay, currentAnimeId.replace('-', ' '))
                .filter { it.isNotBlank() }
                .distinct()

            val nativeSection = tryNativeProviderStream(
                apiSource = apiSource,
                anilistId = watchAnilistId,
                malId = watchMalId,
                titles = titles,
                episodeNum = episodeNum,
                isDub = isDub,
            )

            var response = if (nativeSection != null) {
                com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse(
                    sub = if (!isDub) nativeSection else null,
                    dub = if (isDub) nativeSection else null,
                )
            } else null

            if (response == null) {
                response = kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                    infoService.getVideoStream(
                        anilistId = anilistId,
                        episodeNumber = episodeNum,
                        server = scrapeSource,
                        malId = watchMalId,
                        requestedLanguage = if (isDub) "dub" else "sub",
                    )
                }
            }

            if (!coroutineContext.isActive || !isCurrentStream(generation)) return

            if (response == null) {
                println("[WatchVM] getVideoStream returned NULL or timed out (>10s) server=$serverName apiSource=$scrapeSource anilistId=$anilistId ep=$episodeNum")
                if (isCurrentStream(generation)) {
                    _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null) }
                    maybeAutoFailoverAfterStreamMiss(serverName)
                }
                return
            }

            if (apiSource.equals("flix", ignoreCase = true)) {
                val subHas = response.sub?.streams?.size ?: 0
                val dubHas = response.dub?.streams?.size ?: 0
                val subMsg = response.sub?.message
                val dubMsg = response.dub?.message
                println("[WatchVM] flix response: subStreams=$subHas dubStreams=$dubHas subMsg=$subMsg dubMsg=$dubMsg")
            }

            var subStreams = response.sub
            var dubStreams = response.dub

            // For suzu server, fetch fresh stream URLs from the embed page
            // because the batch_scrape URLs have IP-bound tokens that expire
            if (apiSource.equals("suzu", ignoreCase = true)) {
                val embedUrl = subStreams?.episodeId ?: dubStreams?.episodeId
                if (!embedUrl.isNullOrBlank() && embedUrl.startsWith("http", ignoreCase = true)) {
                    val embedStreams = infoService.fetchSuzuEmbedStreams(embedUrl)
                    if (embedStreams != null && embedStreams.isNotEmpty()) {
                        val referer = try {
                            val schemeHost =
                                embedUrl.substringBefore("://", "") + "://" + embedUrl.substringAfter("://")
                                    .substringBefore("/")
                            if (schemeHost.contains("://")) schemeHost else "https://senshi.live"
                        } catch (_: Exception) {
                            "https://senshi.live"
                        }

                        val freshStreams = embedStreams.map { embedStream ->
                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                url = embedStream.url,
                                quality = embedStream.status ?: "Auto",
                                headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(
                                    Referer = referer
                                )
                            )
                        }

                        val dubEmbedStreams = freshStreams.filter { it.quality.equals("Dub", ignoreCase = true) }
                        val subEmbedStreams = freshStreams.filter { !it.quality.equals("Dub", ignoreCase = true) }

                        if (subEmbedStreams.isNotEmpty()) {
                            subStreams =
                                (subStreams ?: com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData()).copy(
                                    streams = subEmbedStreams
                                )
                        }
                        if (dubEmbedStreams.isNotEmpty()) {
                            dubStreams =
                                (dubStreams ?: com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData()).copy(
                                    streams = dubEmbedStreams
                                )
                        }
                        println(
                            "[WatchVM] suzu embed refresh ok urlHost=${
                                embedUrl.substringAfter("://").substringBefore("/")
                            } " +
                                    "sub=${subEmbedStreams.size} dub=${dubEmbedStreams.size}"
                        )
                    } else {
                        println("[WatchVM] suzu embed refresh empty; using batch_scrape streams embed=$embedUrl")
                    }
                } else {
                    println("[WatchVM] suzu using batch_scrape streams episodeId=${embedUrl.orEmpty()}")
                }
            }

            // Keep language attached to the selection while HLS master expansion copies its data.
            val preparedStream = prepareWatchStreamSection(subStreams, dubStreams, isDub,
                infoService::fetchHlsVariantQualities)
            if (!coroutineContext.isActive || !isCurrentStream(generation)) return

            // If chosen language has no streams on this server, do not fall back to the opposite language
            // so auto-server failover can locate a server that actually provides the requested language.
            if (preparedStream == null) {
                println("[WatchVM] No streams for requested lang (isDub=$isDub) on server=$apiSource")
                val hasSub = subStreams?.streams?.isNotEmpty() == true
                val hasDub = dubStreams?.streams?.isNotEmpty() == true
                val baseId = serverName.lowercase().removeSuffix("-dub").removeSuffix(":dub")
                if (isCurrentStream(generation)) {
                    // Language-specific miss: only hide the empty lang row so the other still works.
                    val dead = buildSet {
                        if (!hasSub && !hasDub) {
                            add(baseId)
                            add("$baseId-dub")
                        } else if (isDub && !hasDub) {
                            add("$baseId-dub")
                        } else if (!isDub && !hasSub) {
                            add(baseId)
                        }
                    }
                    if (dead.isNotEmpty()) {
                        _uiState.update { s ->
                            s.copy(
                                noStreamServersThisEpisode = s.noStreamServersThisEpisode + dead,
                                // Keep accurate probe set for Auto dub picks.
                                availableStreamServersThisEpisode =
                                    s.availableStreamServersThisEpisode + buildSet {
                                        if (hasSub) add(baseId)
                                        if (hasDub) add("$baseId-dub")
                                    } - dead,
                            )
                        }
                    }
                    _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null) }
                    maybeAutoFailoverAfterStreamMiss(serverName)
                }
                return
            }

            run { // The missing-stream branch above has already returned.
                val streamSection = preparedStream.section
                val qualities = preparedStream.qualities
                val streamLang = preparedStream.language
                cachedStreamSection = streamSection
                println(
                    "[WatchVM] stream ready server=$serverName apiSource=$apiSource lang=$streamLang " +
                            "qualities=${qualities.joinToString { it.first }}"
                )
                DebugCaptureManager.log("WatchVM", "stream ready server=$serverName apiSource=$apiSource lang=$streamLang qualities=${qualities.joinToString { it.first }}", "info")
                DebugCaptureManager.event("stream_loaded", "server=$serverName lang=$streamLang qCount=${qualities.size}")
                val requestedQuality = pendingQualitySelection
                val defaultQuality = when {
                    requestedQuality != null && qualities.any { it.first == requestedQuality } -> requestedQuality
                    apiSource.equals("suzu", ignoreCase = true) &&
                            qualities.any { it.first.equals("HardSub", ignoreCase = true) } -> "HardSub"

                    apiSource.startsWith("anitaku", ignoreCase = true) &&
                            qualities.any { it.first.equals("HD-2", ignoreCase = true) } &&
                            !qualities.any { it.first.equals("HD-1", ignoreCase = true) } -> "HD-2"

                    // Anikage: MIKO first entry often fails open; prefer KOTO HD-1 when present.
                    apiSource.equals("anikage", ignoreCase = true) ->
                        qualities.firstOrNull { it.first.contains("HD-1", ignoreCase = true) }?.first
                            ?: qualities.firstOrNull { it.first.contains("KOTO", ignoreCase = true) }?.first
                            ?: qualities.firstOrNull()?.first
                            ?: "Auto"

                    // anikoto-m3 / aniko-sc: after master→ladder expand, play the concrete media
                    // playlist instead of Auto master — more reliable A/V attach in mpv.
                    // Real TVs often blank-video on 1080p software decode; prefer 720p there.
                    com.r3ap3redit.anisurgex.utils.HlsPngTsStrip.isAnikotoFamilyServer(apiSource) -> {
                        val nonAuto = qualities.filter { !it.first.equals("Auto", ignoreCase = true) }
                        fun labelHeight(label: String): Int {
                            Regex("""(\d{3,4})""").find(label)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                ?.let { return it }
                            return when {
                                label.contains("1080", ignoreCase = true) -> 1080
                                label.contains("720", ignoreCase = true) -> 720
                                label.contains("480", ignoreCase = true) -> 480
                                label.contains("360", ignoreCase = true) -> 360
                                else -> Int.MAX_VALUE
                            }
                        }
                        if (com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform) {
                            nonAuto.firstOrNull { labelHeight(it.first) in 481..720 }?.first
                                ?: nonAuto.firstOrNull { labelHeight(it.first) in 360..720 }?.first
                                ?: nonAuto.minByOrNull { labelHeight(it.first) }?.first
                                ?: qualities.firstOrNull()?.first
                                ?: "Auto"
                        } else {
                            nonAuto.firstOrNull()?.first
                                ?: qualities.firstOrNull()?.first
                                ?: "Auto"
                        }
                    }

                    else -> {
                        val nonAuto = qualities.filter { !it.first.equals("Auto", ignoreCase = true) }
                        nonAuto.firstOrNull { it.first.contains("1080", ignoreCase = true) }?.first
                            ?: nonAuto.firstOrNull { it.first.contains("720", ignoreCase = true) }?.first
                            ?: nonAuto.firstOrNull()?.first
                            ?: qualities.firstOrNull()?.first
                            ?: "Auto"
                    }
                }
                pendingQualitySelection = null

                val subtitles = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.forPlayback(
                    streamSection,
                    defaultQuality,
                )
                val selectedSubUrl = preferredSubtitleUrl(subtitles)

                // Prefer Aniskip when already loaded; else MegaPlay getSources / batch intro-outro.
                val skipIntro = currState.introSkip ?: streamSection.intro
                val skipOutro = currState.outroSkip ?: streamSection.outro
                // Headers for native flix m3u8 (and any flixcloud CDN URL). Do not treat
                // flix-if iframe selection as a reason to skip native headers when we fall
                // through to MPV with direct playlists.
                val isFlixSource = apiSource.equals("flix", ignoreCase = true) ||
                    baseSource.equals("flix", ignoreCase = true) ||
                    baseSource.equals("flix-if", ignoreCase = true)
                val flixDefaultHeaders = if (isFlixSource) {
                    mapOf(
                        "Referer" to "https://flixcloud.cc/",
                        "Origin" to "https://flixcloud.cc",
                        "User-Agent" to
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36",
                    )
                } else {
                    emptyMap()
                }
                val embedBackupUrl = streamSection.streams.firstOrNull()?.resolvedEmbedUrl
                    ?: streamSection.streams.firstOrNull()?.embedUrl
                    ?: streamSection.episodeId?.takeIf { it.startsWith("http", ignoreCase = true) }
                val finalStreamData = StreamingData(
                    sources = streamSection.streams.map {
                        val base = it.headers.asHttpHeaderMap()
                        val isFlixUrl = isFlixSource || it.url.contains("flixcloud") || it.url.contains("slopnet")
                        val headers = if (isFlixUrl) flixDefaultHeaders + base else base
                        com.r3ap3redit.anisurgex.data.models.SourceData(
                            quality = it.quality,
                            url = it.url,
                            headers = headers,
                        )
                    },
                    subtitles = subtitles,
                    fonts = streamSection.fonts.takeIf { it.isNotEmpty() },
                    intro = skipIntro,
                    outro = skipOutro,
                    embedUrl = embedBackupUrl,
                )

                if (!isCurrentStream(generation)) return

                // Do NOT clear failedAutoServersThisEpisode here — stream URL ready ≠ playback works.
                // Clearing caused infinite anikage ↔ anikage-dub thrashing when proxy/open failed.

                val currentServerLabel = serverRepository.getServerById(serverName)?.label ?: serverName.uppercase()
                _uiState.update { state ->
                    // Stream *URL* ready ≠ frames on screen. Keep a soft "opening" pill during
                    // failover instead of flashing "Connected" then switching again 8s later.
                    val prevFailover = state.serverFailoverStatus
                    val failoverStatus = when {
                        prevFailover != null &&
                            (prevFailover.isAutoSwitching || prevFailover.failedServer.isNotBlank()) ->
                            ServerFailoverStatus(
                                failedServer = prevFailover.failedServer,
                                nextServer = currentServerLabel,
                                isAutoSwitching = true,
                                message = currentServerLabel,
                            )
                        // First load without failover: no pill (spinner on player is enough)
                        else -> null
                    }
                    state.copy(
                        isLoadingVideo = false,
                        loadingMessage = null,
                        streamingData = finalStreamData,
                        availableQualities = qualities,
                        currentQuality = defaultQuality,
                        availableSubtitles = subtitles,
                        currentSubtitleUrl = selectedSubUrl,
                        subtitlesDisabled = false,
                        offlinePath = null,
                        introSkip = skipIntro ?: state.introSkip,
                        outroSkip = skipOutro ?: state.outroSkip,
                        serverFailoverStatus = failoverStatus,
                        // Keep UI + progress in sync with the mirror that actually loaded
                        // (auto failover may have moved off the user's first pick).
                        currentServer = serverName,
                        targetLang = streamLang,
                    )
                }

                qualities.firstOrNull { it.first == defaultQuality }?.second?.let { streamUrl ->
                    viewModelScope.launch { infoService.prewarmStreamUrl(streamUrl) }
                }

                // API-provided ASS fonts (when scraper ships them). Flix often has none —
                // player still bootstraps system CJK/serif so signs don't render as boxes.
                val apiFonts = finalStreamData.fonts.orEmpty()
                if (apiFonts.isNotEmpty()) {
                    val gen = generation
                    viewModelScope.launch {
                        val dir = runCatching {
                            com.r3ap3redit.anisurgex.utils.downloadFontsAndGetDir(apiFonts)
                        }.getOrNull()
                        if (gen == streamLoadGeneration && !dir.isNullOrBlank()) {
                            _uiState.update { it.copy(currentFontsDir = dir) }
                            println("[WatchVM] API fonts ready dir=$dir count=${apiFonts.size}")
                        }
                    }
                }

                // Background-probe all other servers so we know which ones have streams
                // for this episode — populates noStreamServersThisEpisode so the picker
                // hides servers the user can't actually use.
                val probeAnilistId = anilistId
                val probeEpisode = episodeNum
                val probeCurrentServer = serverName.lowercase().removeSuffix("-dub").removeSuffix(":dub")
                startServerProbeJob(probeAnilistId, probeEpisode, probeCurrentServer, generation)

                attachAniskipTimes(
                    streamGeneration = generation,
                    malId = currState.episodeData?.malId,
                    anilistId = anilistId,
                    episodeNumber = episodeNum,
                    episodeLengthSec = lastSkipEpisodeLengthSec.takeIf { it >= 60.0 },
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            println("[WatchVM] loadVideoStream cancelled for server=$serverName")
            throw e
        } catch (e: Exception) {
            println("[WatchVM] loadVideoStream error for server=$serverName: ${e.message}")
            e.printStackTrace()
            DebugCaptureManager.log("WatchVM", "loadVideoStream error for server=$serverName: ${e.message}", "error")
            DebugCaptureManager.event("stream_error", "server=$serverName msg=${e.message}")
            if (isCurrentStream(generation)) {
                _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null, offlinePath = null) }
                maybeAutoFailoverAfterStreamMiss(serverName)
            }
        }
    }

    /**
     * Auto mode entry: parallel-probe every priority source for this episode, keep only those
     * that actually return streams, then load the highest-priority available one.
     */
    private suspend fun resolveAndLoadAutoServer(
        explicitAnilistId: Int? = null,
        generation: Int,
    ) {
        if (!coroutineContext.isActive || !isCurrentStream(generation)) return
        if (_uiState.value.offlinePath != null) return
        failoverJob?.cancel()
        val state = _uiState.value
        val episodeNum = state.currentEpisodeNumber
        var anilistId = explicitAnilistId ?: state.episodeData?.anilistId
        if (anilistId == null) {
            anilistId = infoService.getAnimeDetails(currentAnimeId)?.anilistId
        }
        if (anilistId == null || anilistId <= 0) {
            println("[WatchVM] Auto: no anilistId — cannot probe")
            _uiState.update {
                it.copy(
                    isLoadingVideo = false,
                    loadingMessage = null,
                    isProbingServers = false,
                    autoServerMode = true,
                    serverFailoverStatus = ServerFailoverStatus(
                        failedServer = "Auto",
                        nextServer = "",
                        isAutoSwitching = false,
                        message = "Could not resolve anime for Auto",
                    ),
                )
            }
            return
        }

        val preferenceIfUnset = if (state.defaultLang) "dub" else "sub"
        val lang = normalizeWatchLang(state.targetLang, preferenceIfUnset)
        _uiState.update {
            it.copy(
                autoServerMode = true,
                isProbingServers = true,
                isLoadingVideo = true,
                loadingMessage = "Probing servers…",
                currentServer = "",
            )
        }
        println("[WatchVM] Auto: parallel probe anilistId=$anilistId ep=$episodeNum lang=$lang")

        val priority = contentAwarePriority()
            .map { it.lowercase() }
            .filter { it.isNotBlank() && !it.isAutoServer() }
            .distinct()
        // Probe unique scrape bases; expand to sub/dub selectable ids for availability set.
        val bases = priority
            .map { it.removeSuffix("-dub").removeSuffix(":dub") }
            .distinct()

        val available = mutableSetOf<String>()
        val noStream = mutableSetOf<String>()
        firstAvailableServerBase(bases, preferredBases = HOME_SERVER_BASES) { base ->
            if (!isCurrentStream(generation)) return@firstAvailableServerBase false
            val checkingLabel = serverRepository.getServerById(base)?.baseDisplayName
                ?: serverRepository.getServerById(base)?.label
                ?: base
            _uiState.update { it.copy(loadingMessage = "Checking $checkingLabel") }
            try {
                val resp = infoService.getVideoStream(anilistId, episodeNum, base, requestedLanguage = lang)
                val hasSub = resp?.sub?.streams?.any { it.url.isNotBlank() } == true
                val hasDub = resp?.dub?.streams?.any { it.url.isNotBlank() } == true
                if (!hasSub && !hasDub) {
                    synchronized(noStream) {
                        noStream.add(base)
                        noStream.add("$base-dub")
                    }
                    false
                } else {
                    synchronized(available) {
                        if (hasSub) available.add(base)
                        if (hasDub) available.add("$base-dub")
                    }
                    synchronized(available) {
                        priority.any { id ->
                            id !in failedAutoServersThisEpisode &&
                                id.removeSuffix("-dub").removeSuffix(":dub") == base &&
                                supportsServerLang(id, lang) &&
                                isProbedAvailableForLang(id, lang, available)
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                println("[WatchVM] Auto probe error base=$base: ${e.message}")
                synchronized(noStream) {
                    noStream.add(base)
                    noStream.add("$base-dub")
                }
                false
            }
        }

        if (!isCurrentStream(generation)) return

        _uiState.update {
            it.copy(
                isProbingServers = false,
                availableStreamServersThisEpisode = available.toSet(),
                noStreamServersThisEpisode = it.noStreamServersThisEpisode + noStream,
            )
        }
        println(
            "[WatchVM] Auto probe done available=${available.size} noStream=${noStream.size} " +
                "sample=${available.take(8)}",
        )

        val pick = priority.firstOrNull { id ->
            available.isNotEmpty() && id !in failedAutoServersThisEpisode &&
                supportsServerLang(id, lang) &&
                isProbedAvailableForLang(id, lang, available)
        } ?: priority.firstOrNull {
            available.isNotEmpty() && supportsServerLang(it, lang) &&
                isProbedAvailableForLang(it, lang, available)
        }

        if (pick == null) {
            val langLabel = if (lang == "dub") "dub" else "sub"
            _uiState.update {
                it.copy(
                    isLoadingVideo = false,
                    loadingMessage = null,
                    autoServerMode = true,
                    serverFailoverStatus = ServerFailoverStatus(
                        failedServer = "Auto",
                        nextServer = "",
                        isAutoSwitching = false,
                        message = "No $langLabel streams for this episode",
                    ),
                )
            }
            return
        }

        println("[WatchVM] Auto selected server=$pick (lang=$lang)")
        // Keep autoServerMode=true; load the real source without treating it as a user pin.
        loadVideoStream(pick, explicitAnilistId = anilistId, generation = generation)
    }

    /**
     * Parallel background probe for all servers on this episode (except current working one).
     * Fills [WatchUiState.noStreamServersThisEpisode] + [WatchUiState.availableStreamServersThisEpisode]
     * so the picker hides dead sources and Auto failover only tries live ones.
     */
    private fun startServerProbeJob(
        anilistId: Int,
        episodeNumber: Int,
        skipServer: String,
        generation: Int,
    ) {
        if (anilistId <= 0 || episodeNumber <= 0) return
        serverProbeJob?.cancel()
        serverProbeJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val allServers = contentAwarePriority()
            val alreadyKnown = _uiState.value.noStreamServersThisEpisode
            val currentBase = skipServer.lowercase().removeSuffix("-dub").removeSuffix(":dub")
            val toProbe = allServers
                .map { it.lowercase().removeSuffix("-dub").removeSuffix(":dub") }
                .filter { !it.isAutoServer() }
                .distinct()
                .filter { it != currentBase && it !in alreadyKnown }

            if (toProbe.isEmpty()) return@launch
            println("[WatchVM] Parallel background-probing ${toProbe.size} servers for anilistId=$anilistId ep=$episodeNumber")

            val semaphore = kotlinx.coroutines.sync.Semaphore(6)
            kotlinx.coroutines.coroutineScope {
                toProbe.map { server ->
                    async {
                        semaphore.withPermit {
                            if (!isActive || !isCurrentStream(generation)) return@withPermit
                            try {
                                // Dead mirrors used to hold a probe slot for the full 90 s
                                // client timeout — cap each probe at 10 s. A timeout never
                                // hides the server (only an empty scrape response does).
                                var probeTimedOut = false
                                val resp = withTimeoutOrNull(4_500L) {
                                    infoService.getVideoStream(anilistId, episodeNumber, server)
                                } ?: run {
                                    probeTimedOut = true
                                    null
                                }
                                if (probeTimedOut) {
                                    println("[WatchVM] probe timed out server=$server (not hiding)")
                                    return@withPermit
                                }
                                val hasSub = resp?.sub?.streams?.any { it.url.isNotBlank() } == true
                                val hasDub = resp?.dub?.streams?.any { it.url.isNotBlank() } == true
                                if (!isCurrentStream(generation)) return@withPermit
                                if (!hasSub && !hasDub) {
                                    _uiState.update { s ->
                                        s.copy(
                                            noStreamServersThisEpisode =
                                                s.noStreamServersThisEpisode + setOf(server, "$server-dub"),
                                        )
                                    }
                                } else {
                                    val found = buildSet {
                                        if (hasSub) add(server)
                                        if (hasDub) add("$server-dub")
                                        add(server)
                                    }
                                    _uiState.update { s ->
                                        s.copy(
                                            availableStreamServersThisEpisode =
                                                s.availableStreamServersThisEpisode + found,
                                        )
                                    }
                                }
                            } catch (_: kotlinx.coroutines.CancellationException) {
                            } catch (e: Exception) {
                                // Network/timeouts must NOT hide the server — only a successful
                                // empty scrape response means "no stream for this episode".
                                println("[WatchVM] probe error server=$server (not hiding): ${e.message}")
                            }
                        }
                    }
                }.awaitAll()
            }
            println(
                "[WatchVM] Parallel background-probe done no-stream=${_uiState.value.noStreamServersThisEpisode.size} " +
                    "available=${_uiState.value.availableStreamServersThisEpisode.size}",
            )
        }
    }

    private fun maybeAutoFailoverAfterStreamMiss(failedServer: String) {
        val pos = lastPlaybackPositionSec.coerceAtLeast(_uiState.value.savedWatchPosition)
        if (!_uiState.value.autoServerMode) {
            // Manual pin: surface the failure, do not yank the user to another mirror.
            val label = serverRepository.getServerById(failedServer)?.baseDisplayName
                ?: serverRepository.getServerById(failedServer)?.label
                ?: failedServer
            _uiState.update {
                it.copy(
                    isLoadingVideo = false,
                    loadingMessage = null,
                    serverFailoverStatus = ServerFailoverStatus(
                        failedServer = label,
                        nextServer = "",
                        isAutoSwitching = false,
                        message = "$label unavailable — pick another server",
                    ),
                )
            }
            return
        }
        failedAutoServersThisEpisode.add(failedServer.lowercase())
        if (failedServer.contains("flix", ignoreCase = true) ||
            failedServer.contains("hd2", ignoreCase = true) ||
            failedServer.contains("hd-2", ignoreCase = true)
        ) {
            viewModelScope.launch {
                runCatching {
                    infoService.invalidateFlixStreamCache(
                        anilistId = _uiState.value.episodeData?.anilistId,
                        episodeNumber = _uiState.value.currentEpisodeNumber,
                    )
                }
            }
        }
        tryNextServerAfterPlaybackFailure(pos)
    }

    private suspend fun loadExtensionStream(serverName: String, episodeNum: Int, generation: Int) {
        val state = _uiState.value
        val titles = extensionSearchTitles(state)
        val details = runCatching { infoService.getAnimeDetails(currentAnimeId) }.getOrNull()
        val synonyms = details?.synonyms.orEmpty().filter { it.isNotBlank() }
        val anilistId = state.episodeData?.anilistId ?: details?.anilistId
        val malId = state.episodeData?.malId ?: state.episodeData?.anime?.malId ?: details?.malId
        try {
            _uiState.update {
                it.copy(
                    isLoadingVideo = true,
                    currentServer = serverName,
                    loadingMessage = "Loading extension stream...",
                    pendingExtensionStreams = null,
                    streamingData = null,
                    embedUrl = null,
                )
            }
            val result = extensionManager.resolveStream(
                animeId = currentAnimeId,
                titles = titles.ifEmpty { listOf(currentAnimeId) },
                synonyms = synonyms,
                episodeNumber = episodeNum,
                serverId = serverName,
                anilistId = anilistId,
                malId = malId,
            )
            if (!coroutineContext.isActive || !isCurrentStream(generation)) return
            // Expand master HLS "auto" into 360p/720p/1080p like anikoto-m3 batch path.
            val (expandedVideos, expandedFromMaster) = expandExtensionHlsQualities(result.videos)
            val finalResult = result.copy(videos = expandedVideos)
            cachedStreamSection = null
            cachedExtensionStreamResult = finalResult
            cachedExtensionVideos = expandedVideos
            // Multi-stream picker only for distinct sources, not HLS quality ladder.
            if (expandedVideos.size > 1 && !expandedFromMaster) {
                _uiState.update {
                    it.copy(
                        isLoadingVideo = false,
                        loadingMessage = null,
                        pendingExtensionStreams = PendingExtensionStreams(
                            sourceName = finalResult.source.name,
                            videos = expandedVideos,
                        ),
                    )
                }
                return
            }
            val preferred = preferredExtensionVideo(expandedVideos)
            applyExtensionStream(finalResult, preferred, generation)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = e.message ?: e::class.simpleName ?: "unknown error"
            println("[WatchVM] extension stream error server=$serverName: $detail")
            if (isCurrentStream(generation)) {
                _uiState.update {
                    it.copy(
                        isLoadingVideo = false,
                        loadingMessage = null,
                        offlinePath = null,
                        pendingExtensionStreams = null,
                        berriesToast = "Extension error: $detail",
                    )
                }
            }
        }
    }

    fun clearExtensionMappingAndReload() {
        val serverId = _uiState.value.currentServer
        if (parseExtensionServerId(serverId) == null) return
        val animeId = currentAnimeId
        if (animeId.isBlank()) return
        loadJob?.cancel()
        streamLoadGeneration++
        cachedExtensionStreamResult = null
        cachedExtensionVideos = null
        _uiState.update {
            it.copy(
                streamingData = null,
                pendingExtensionStreams = null,
                berriesToast = null,
            )
        }
        viewModelScope.launch {
            extensionManager.clearMapping(animeId, serverId)
            fetchEpisodeData(_uiState.value.currentEpisodeNumber)
        }
    }

    private fun extensionSearchTitles(state: WatchUiState): List<String> {
        // For standalone extension use, use the provided title to ensure internal matching succeeds without catalog
        if (!state.standaloneExtensionTitle.isNullOrBlank()) {
            return listOf(state.standaloneExtensionTitle)
        }
        val title = state.episodeData?.title
        return buildList {
            title?.english?.takeIf { it.isNotBlank() }?.let(::add)
            title?.romaji?.takeIf { it.isNotBlank() }?.let(::add)
            title?.native?.takeIf { it.isNotBlank() }?.let(::add)
            title?.userPreferred?.takeIf { it.isNotBlank() }?.let(::add)
        }.distinct()
    }

    /**
     * When an extension returns a single auto/master .m3u8 (Anokoto / MegaPlay),
     * expand into per-resolution quality entries for the player quality menu.
     * @return expanded list + whether we expanded from a master playlist
     */
    private suspend fun expandExtensionHlsQualities(
        videos: List<ExtensionVideo>,
    ): Pair<List<ExtensionVideo>, Boolean> {
        if (videos.size != 1) return videos to false
        val only = videos.first()
        val quality = only.quality.ifBlank { "Auto" }
        val url = only.url
        if (!quality.equals("auto", ignoreCase = true) &&
            !quality.equals("default", ignoreCase = true)
        ) {
            return videos to false
        }
        if (!url.contains(".m3u8", ignoreCase = true)) return videos to false
        val variants = infoService.fetchHlsVariantQualities(url, only.headers)
        if (variants.isEmpty()) return videos to false
        // Keep master as "Auto" (player picks ladder), then explicit resolutions.
        val expanded = buildList {
            add(only.copy(quality = "Auto", url = url))
            variants.forEach { (label, variantUrl) ->
                val q = label.ifBlank { "?" }
                if (!q.equals("Auto", ignoreCase = true)) {
                    add(only.copy(url = variantUrl, quality = q))
                }
            }
        }
        println(
            "[WatchVM] extension expanded auto HLS → ${expanded.joinToString { it.quality }}",
        )
        return expanded to true
    }

    private fun preferredExtensionVideo(videos: List<ExtensionVideo>): ExtensionVideo? {
        if (videos.isEmpty()) return null
        // Prefer explicit Auto (master) when present; else highest ladder entry.
        videos.firstOrNull { it.quality.equals("Auto", ignoreCase = true) }?.let { return it }
        return videos.maxByOrNull { video ->
            Regex("""(\d{3,4})""").find(video.quality)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        } ?: videos.first()
    }

    private fun applyExtensionStream(
        result: ExtensionStreamResult,
        selectedVideo: ExtensionVideo?,
        generation: Int,
    ) {
        val video = selectedVideo ?: return
        if (!isCurrentStream(generation)) return
        // Include all quality variants as sources so headers/subs resolve when switching quality.
        val streamingData = result.toStreamingData(selectedVideo = null).let { full ->
            // Prefer selected video first in sources for default playback resolution.
            val ordered = buildList {
                add(
                    SourceData(
                        quality = video.quality,
                        url = video.url,
                        headers = video.headers,
                    ),
                )
                full.sources.orEmpty().forEach { src ->
                    if (!src.url.equals(video.url, ignoreCase = true)) add(src)
                }
            }
            full.copy(sources = ordered)
        }
        val qualities = result.videos.mapNotNull { item ->
            item.url.takeIf { it.isNotBlank() }?.let { (item.quality.ifBlank { "Auto" }) to it }
        }
        val subtitles = streamingData.subtitles.orEmpty()
        val defaultQuality = video.quality.ifBlank { qualities.firstOrNull()?.first ?: "Auto" }
        _uiState.update {
            it.copy(
                isLoadingVideo = false,
                loadingMessage = null,
                streamingData = streamingData,
                availableQualities = qualities,
                currentQuality = defaultQuality,
                availableSubtitles = subtitles,
                currentSubtitleUrl = preferredSubtitleUrl(subtitles),
                subtitlesDisabled = false,
                offlinePath = null,
                pendingExtensionStreams = null,
            )
        }
        video.url.takeIf { it.isNotBlank() }?.let { url ->
            viewModelScope.launch { infoService.prewarmStreamUrl(url) }
        }
        attachAniskipTimes(
            streamGeneration = generation,
            malId = _uiState.value.episodeData?.malId,
            anilistId = _uiState.value.episodeData?.anilistId,
            episodeNumber = _uiState.value.currentEpisodeNumber,
            episodeLengthSec = lastSkipEpisodeLengthSec.takeIf { it >= 60.0 },
        )
    }

    fun confirmExtensionStream(video: ExtensionVideo) {
        val result = cachedExtensionStreamResult ?: return
        applyExtensionStream(result, video, streamLoadGeneration)
    }

    fun dismissExtensionStreamPicker() {
        streamLoadGeneration++
        cachedExtensionStreamResult = null
        cachedExtensionVideos = null
        _uiState.update {
            it.copy(
                pendingExtensionStreams = null,
                isLoadingVideo = false,
                loadingMessage = null,
            )
        }
    }

    fun saveCurrentPosition(position: Double) {
        _uiState.update { it.copy(savedWatchPosition = position) }
    }

    fun setQuality(quality: String) {
        DebugCaptureManager.log("WatchVM", "setQuality=$quality", "info")
        DebugCaptureManager.event("quality_changed", quality)
        val server = _uiState.value.currentServer
        if (parseExtensionServerId(server) != null) {
            val video = cachedExtensionVideos?.firstOrNull {
                it.quality.equals(quality, ignoreCase = true)
            } ?: return
            val subtitles = video.subtitles
                .distinctBy { it.url }
                .map {
                    SubtitleData(
                        languageName = it.label,
                        language = it.language,
                        url = it.url,
                        format = it.url.substringBefore("?").substringAfterLast(".", ""),
                    )
                }
            val curr = _uiState.value
            _uiState.update {
                it.copy(
                    currentQuality = quality,
                    streamingData = StreamingData(
                        sources = listOf(
                            SourceData(
                                quality = video.quality,
                                url = video.url,
                                headers = video.headers,
                            ),
                        ),
                        subtitles = subtitles,
                        intro = curr.introSkip,
                        outro = curr.outroSkip,
                    ),
                    availableSubtitles = subtitles,
                    currentSubtitleUrl = if (!it.subtitlesDisabled) preferredSubtitleUrl(subtitles) else null,
                    showSettingsOverlay = false,
                )
            }
            return
        }
        val shouldRefreshStream = server.equals("animepahe", ignoreCase = true) ||
                server.equals("animepahe-dub", ignoreCase = true)

        if (!shouldRefreshStream) {
            val subtitles = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.forPlayback(
                cachedStreamSection,
                quality,
            )
            val defaultUrl = preferredSubtitleUrl(subtitles)
            _uiState.update {
                it.copy(
                    currentQuality = quality,
                    availableSubtitles = subtitles,
                    currentSubtitleUrl = if (!it.subtitlesDisabled) defaultUrl else null,
                    // Keep settings open for soft quality switch (no stream re-fetch).
                    showSettingsOverlay = it.showSettingsOverlay,
                )
            }
            return
        }

        loadJob?.cancel()
        val generation = nextStreamGeneration()
        pendingQualitySelection = quality
        _uiState.update {
            it.copy(
                currentQuality = quality,
                showSettingsOverlay = false,
                isLoadingVideo = true,
                loadingMessage = "Switching quality...",
                streamingData = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null,
                streamEpoch = generation,
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(server, generation = generation)
        }
    }

    /**
     * Register a user-picked external subtitle (file path or content://) for the current episode.
     * Makes it selectable in Captions and loads it immediately.
     */
    fun addExternalSubtitle(path: String, displayName: String? = null) {
        val normalized = com.r3ap3redit.anisurgex.utils.MediaPaths.normalizeSeparators(path.trim())
        if (normalized.isBlank()) return
        val label = com.r3ap3redit.anisurgex.utils.SubtitleTrackLabels.labelFromFileName(
            displayName ?: normalized,
        )
        val lastSeg = normalized.substringAfterLast('/').substringAfterLast('\\')
        val ext = lastSeg.substringAfterLast('.', "").substringBefore("?").lowercase()
        val format = when (ext) {
            "ass", "ssa" -> ext
            "srt" -> "srt"
            "vtt" -> "vtt"
            else -> "ass"
        }
        val url = offlineSubtitleUrl(normalized)
        val sub = com.r3ap3redit.anisurgex.data.models.SubtitleData(
            languageName = label,
            title = label,
            url = url,
            format = format,
            is_default = true,
        )
        DebugCaptureManager.log("WatchVM", "addExternalSubtitle label=$label url=${url.take(80)}", "info")
        _uiState.update { state ->
            val existing = state.availableSubtitles.filterNot { it.url == url }
            state.copy(
                availableSubtitles = existing + sub,
                currentSubtitleUrl = url,
                subtitlesDisabled = false,
            )
        }
    }

    private fun preferredSubtitleUrl(subtitles: List<com.r3ap3redit.anisurgex.data.models.SubtitleData>): String? =
        com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.defaultUrl(
            subtitles, _uiState.value.playerUtilities.preferredSubtitleLanguage,
        )

    fun setSubtitle(url: String?, subtitleLang: String? = null) {
        DebugCaptureManager.log("WatchVM", "setSubtitle url=${url?.take(60)} lang=$subtitleLang", "info")
        _uiState.update {
            it.copy(
                currentSubtitleUrl = url,
                subtitlesDisabled = url == null,
                targetSubtitleLang = subtitleLang ?: it.targetSubtitleLang,
                // Keep settings open so rebuffer / softsub apply doesn't feel like a force-dismiss.
                showSettingsOverlay = it.showSettingsOverlay,
            )
        }
        if (url != null) {
            val track = _uiState.value.availableSubtitles.firstOrNull { it.url == url }
            val language = track?.let(com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract::languageCode)
                ?: com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.normalizeLanguage(subtitleLang)
            rememberSubtitleLanguage(language)
        }
    }

    fun rememberSubtitleLanguage(label: String?) {
        val language = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.normalizeLanguage(label) ?: return
        val settings = _uiState.value.playerUtilities.copy(preferredSubtitleLanguage = language)
        // Update immediately so the store collector preserves the exact track just selected.
        _uiState.update { it.copy(playerUtilities = settings) }
        viewModelScope.launch { settingsStore.setPlayerUtilities(settings) }
    }

    fun setSpeed(speed: Double) {
        val clamped = ((speed * 100.0).roundToInt() / 100.0).coerceIn(0.25, 4.0)
        _uiState.update { it.copy(playbackSpeed = clamped, isBoostSpeedActive = false) }
        viewModelScope.launch { settingsStore.setDefaultPlaybackSpeed(clamped) }
    }

    fun setVideoScaleMode(mode: String) {
        val normalized = when (mode) {
            "Zoom" -> "Zoom"
            "Stretch" -> "Stretch"
            else -> "Fit"
        }
        _uiState.update { it.copy(videoScaleMode = normalized) }
        viewModelScope.launch { settingsStore.setVideoScaleMode(normalized) }
    }

    fun setSessionPlayerEnhancements(settings: PlayerEnhancementSettings) {
        hasSessionEnhancementOverride = true
        val safe = settings.sanitized()
        _uiState.update { it.copy(playerEnhancements = safe) }
        // Persist so next episode / relaunch keeps the choice (session override still wins while open)
        viewModelScope.launch {
            runCatching { settingsStore.setPlayerEnhancements(safe) }
        }
    }

    fun setSessionPlayerUtilities(settings: PlayerUtilitySettings) {
        val safe = settings.sanitized()
        _uiState.update { it.copy(playerUtilities = safe) }
        viewModelScope.launch {
            runCatching { settingsStore.setPlayerUtilities(safe) }
        }
    }

    fun setSleepTimer(minutes: Int?) {
        _uiState.update {
            it.copy(
                sleepTimerMinutes = minutes,
                sleepTimerDeadlineMs = minutes?.let { value ->
                    kotlin.time.Clock.System.now().toEpochMilliseconds() + value * 60_000L
                },
                sleepAfterEpisode = false,
            )
        }
    }

    fun setSleepAfterEpisode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                sleepTimerMinutes = null,
                sleepTimerDeadlineMs = null,
                sleepAfterEpisode = enabled,
            )
        }
    }

    fun setBoostSpeedActive(active: Boolean) {
        _uiState.update { it.copy(isBoostSpeedActive = active) }
    }

    fun setServer(server: String) {
        switchServer(server)
    }

    fun switchAudioLang(lang: String) {
        val state = _uiState.value
        val preferenceIfUnset = if (state.defaultLang) "dub" else "sub"
        val normalized = normalizeWatchLang(lang, preferenceIfUnset)
        val currentLang = normalizeWatchLang(state.targetLang, preferenceIfUnset)
        if (normalized == currentLang) return

        fun inLangBucket(serverId: String, bucket: String): Boolean = when (bucket) {
            "dub" -> com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(serverId)
            else -> !com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(serverId)
        }

        val langServers = state.servers
            .filterForHentaiPreference(state.includeHentai, state.isAdultContent)
            .filter { inLangBucket(it.id, normalized) }
        if (langServers.isEmpty()) return

        val resumePosition = lastPlaybackPositionSec.coerceAtLeast(state.savedWatchPosition)
        if (state.autoServerMode) {
            changeServerWithState(
                newServer = AUTO_SERVER_ID,
                position = resumePosition,
                targetAudioLang = normalized,
                targetSubtitleLang = state.targetSubtitleLang,
                targetSubtitleLangCode = state.targetSubtitleLangCode,
            )
            return
        }
        val keepCurrent = langServers.any { it.id.equals(state.currentServer, ignoreCase = true) }
        // Prefer the same provider in the other language (anikoto-m3 ↔ anikoto-m3-dub)
        // instead of jumping to whatever is first in priority (often a dead dub mirror).
        val currentBase = state.currentServer
            .removeSuffix("-dub")
            .removeSuffix(":dub")
            .lowercase()
        val available = state.availableStreamServersThisEpisode
        val sibling = langServers.firstOrNull { server ->
            val base = server.id.removeSuffix("-dub").removeSuffix(":dub").lowercase()
            base == currentBase
        }?.id
        val probedFirst = langServers.firstOrNull {
            isProbedAvailableForLang(it.id, normalized, available)
        }?.id
        val nextServer = when {
            keepCurrent -> state.currentServer
            sibling != null && isProbedAvailableForLang(sibling, normalized, available) -> sibling
            probedFirst != null -> probedFirst
            sibling != null -> sibling
            else -> langServers.firstOrNull()?.id ?: return
        }

        changeServerWithState(
            newServer = nextServer,
            position = resumePosition,
            targetAudioLang = normalized,
            targetSubtitleLang = state.targetSubtitleLang,
            targetSubtitleLangCode = state.targetSubtitleLangCode,
        )
    }

    fun switchServer(serverId: String) {
        val state = _uiState.value
        // Server chip encodes language (`*-dub` / `:dub`). Always align targetLang with the
        // selected id so we never scrape the opposite section (black screen / wrong audio).
        val targetAudioLang = when {
            serverId.isAutoServer() ->
                state.targetLang ?: if (state.defaultLang) "dub" else "sub"
            isDubSelectableServerId(serverId) -> "dub"
            else -> "sub"
        }
        val resumePosition = lastPlaybackPositionSec.coerceAtLeast(state.savedWatchPosition)
        changeServerWithState(
            newServer = serverId,
            position = resumePosition,
            targetAudioLang = targetAudioLang,
            targetSubtitleLang = state.currentSubtitleUrl?.let {
                state.availableSubtitles.firstOrNull { s -> s.url == it }?.title
                    ?: state.availableSubtitles.firstOrNull { s -> s.url == it }?.resolvedLang
            },
            targetSubtitleLangCode = state.currentSubtitleUrl?.let {
                state.availableSubtitles.firstOrNull { s -> s.url == it }?.language
                    ?: state.availableSubtitles.firstOrNull { s -> s.url == it }?.lang
            },
        )
    }

    fun changeServerWithState(
        newServer: String,
        position: Double,
        targetAudioLang: String?,
        targetSubtitleLang: String?,
        targetSubtitleLangCode: String? = null
    ) {
        val state = _uiState.value
        val preferenceIfUnset = if (state.defaultLang) "dub" else "sub"
        val wantAuto = newServer.isAutoServer()
        val resolvedTargetAudioLang = normalizeWatchLang(
            targetAudioLang ?: state.targetLang
            ?: if (!wantAuto && com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(newServer)) "dub" else null,
            preferenceIfUnset,
        )
        failoverJob?.cancel()
        serverProbeJob?.cancel()
        if (wantAuto) {
            // Auto: user re-enables rotation; clear pin + fail list for a fresh probe.
            userPinnedStreamServer = null
            failedAutoServersThisEpisode = linkedSetOf()
        } else {
            // Manual pick: pin this mirror and never auto-rotate away.
            userPinnedStreamServer = newServer.lowercase()
        }
        loadJob?.cancel()
        val generation = nextStreamGeneration()
        cachedStreamSection = null
        _uiState.update {
            it.copy(
                savedWatchPosition = position,
                targetLang = resolvedTargetAudioLang,
                targetSubtitleLang = targetSubtitleLang,
                targetSubtitleLangCode = targetSubtitleLangCode,
                showSettingsOverlay = false,
                isLoadingVideo = true,
                loadingMessage = if (wantAuto) "Probing servers…" else "Fetching streaming URL...",
                streamingData = null,
                embedUrl = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null,
                autoServerMode = wantAuto,
                serverFailoverStatus = null,
                currentServer = if (wantAuto) "" else newServer.lowercase(),
                streamEpoch = generation,
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(
                if (wantAuto) AUTO_SERVER_ID else newServer,
                generation = generation,
            )
        }
    }

    /**
     * Auto failover after playback fails to start or stalls.
     * Only runs when [WatchUiState.autoServerMode] is true (virtual "Auto" server).
     * Manual pins never rotate. Minimum [FAILOVER_MIN_DWELL_MS] on each mirror before switch.
     */
    fun tryNextServerAfterPlaybackFailure(position: Double, forceFailover: Boolean = false) {
        val state = _uiState.value
        if (state.offlinePath != null || state.pauseForExternalPlayer()) return

        // Manual server: never thrash — user chose this mirror.
        if (!state.autoServerMode && !forceFailover) {
            val label = state.selectedServerDisplayName
            println("[WatchVM] skip failover (manual pin) server=${state.currentServer}")
            _uiState.update {
                it.copy(
                    isLoadingVideo = false,
                    loadingMessage = null,
                    serverFailoverStatus = ServerFailoverStatus(
                        failedServer = label,
                        nextServer = "",
                        isAutoSwitching = false,
                        message = "$label failed — pick another server or Auto",
                    ),
                )
            }
            return
        }
        // Even forceFailover respects a hard manual pin unless Auto is on.
        if (!state.autoServerMode) {
            println("[WatchVM] force failover ignored — not in Auto mode")
            return
        }

        // Safety net for stall callers only: stream already loaded + real mid-play position.
        val midPlayStall =
            !forceFailover &&
                !state.isLoadingVideo &&
                state.streamingData != null &&
                state.embedUrl == null &&
                position >= HEALTHY_PLAYBACK_SECONDS
        if (midPlayStall) {
            println(
                "[WatchVM] skip auto-server failover at pos=$position " +
                    "(healthy mid-play stall — stay on ${state.currentServer})",
            )
            _uiState.update {
                it.copy(
                    isLoadingVideo = false,
                    loadingMessage = null,
                    serverFailoverStatus = null,
                )
            }
            return
        }

        // Debounce: schedule switch after min dwell so we don't rocket through the list.
        failoverJob?.cancel()
        failoverJob = viewModelScope.launch {
            val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
            val elapsed = now - currentServerAttemptStartedAtMs
            val waitMs = (FAILOVER_MIN_DWELL_MS - elapsed).coerceAtLeast(0L)
            if (waitMs > 0L) {
                val secs = ((waitMs + 999) / 1000).toInt().coerceAtLeast(1)
                val currentLabel = state.currentServer.takeIf { it.isNotBlank() }?.let {
                    serverRepository.getServerById(it)?.baseDisplayName
                        ?: serverRepository.getServerById(it)?.label
                        ?: it
                } ?: "Server"
                println("[WatchVM] Auto dwell ${waitMs}ms before switch (failed=$currentLabel)")
                _uiState.update {
                    it.copy(
                        isLoadingVideo = true,
                        loadingMessage = "Trying next in ${secs}s…",
                        serverFailoverStatus = ServerFailoverStatus(
                            failedServer = currentLabel,
                            nextServer = "…",
                            isAutoSwitching = true,
                            message = "$currentLabel failed — next in ${secs}s",
                        ),
                    )
                }
                kotlinx.coroutines.delay(waitMs)
            }
            if (!isActive) return@launch
            if (!_uiState.value.autoServerMode) return@launch
            performAutoServerFailover(position)
        }
    }

    private fun performAutoServerFailover(position: Double) {
        val state = _uiState.value
        if (!state.autoServerMode || state.offlinePath != null) return

        val episodeKey = "${state.animeId}:${state.currentEpisodeNumber}"
        if (autoServerEpisodeKey != episodeKey) {
            autoServerEpisodeKey = episodeKey
            failedAutoServersThisEpisode = linkedSetOf()
            serverProbeJob?.cancel()
            serverProbeJob = null
            _uiState.update {
                it.copy(
                    noStreamServersThisEpisode = emptySet(),
                    availableStreamServersThisEpisode = emptySet(),
                )
            }
        }

        val current = state.currentServer.lowercase().takeIf { it.isNotBlank() && !it.isAutoServer() }
        if (current != null) {
            markServerAndSourceFailed(current)
            if (current.contains("flix") || current.contains("hd2") || current.contains("hd-2")) {
                viewModelScope.launch {
                    runCatching {
                        infoService.invalidateFlixStreamCache(
                            anilistId = state.episodeData?.anilistId,
                            episodeNumber = state.currentEpisodeNumber,
                        )
                    }
                }
            }
        }

        val preferenceIfUnset = if (state.defaultLang) "dub" else "sub"
        val lang = normalizeWatchLang(state.targetLang, preferenceIfUnset)

        fun scrapeKey(serverId: String): String {
            return serverId.lowercase()
                .removeSuffix("-dub")
                .removeSuffix(":dub")
        }

        val available = state.availableStreamServersThisEpisode

        val next = contentAwarePriority()
            .asSequence()
            .map { it.lowercase() }
            .filter { it.isNotBlank() && !it.isAutoServer() }
            .filter { it !in failedAutoServersThisEpisode }
            .filter { supportsServerLang(it, lang) }
            // Give Home2 its turn even if a lower-priority background probe finished first.
            .filter {
                isProbedAvailableForLang(it, lang, available) ||
                    (it.removeSuffix("-dub").removeSuffix(":dub") in HOME_SERVER_BASES &&
                        it !in state.noStreamServersThisEpisode)
            }
            .firstOrNull()
            // If probe set is empty, still walk priority (strict lang only).
            ?: contentAwarePriority()
                .asSequence()
                .map { it.lowercase() }
                .filter { it.isNotBlank() && !it.isAutoServer() }
                .filter { it !in failedAutoServersThisEpisode }
                .filter { supportsServerLang(it, lang) }
                .firstOrNull()

        val currentLabel = current?.let {
            serverRepository.getServerById(it)?.baseDisplayName
                ?: serverRepository.getServerById(it)?.label
                ?: it
        } ?: "Server"
        val nextLabel = next?.let {
            serverRepository.getServerById(it)?.baseDisplayName
                ?: serverRepository.getServerById(it)?.label
                ?: it
        } ?: ""

        if (next == null) {
            _uiState.update {
                it.copy(
                    isLoadingVideo = false,
                    loadingMessage = null,
                    serverFailoverStatus = ServerFailoverStatus(
                        failedServer = currentLabel,
                        nextServer = "",
                        isAutoSwitching = false,
                        message = "All servers failed for this episode",
                    ),
                )
            }
            return
        }

        println("[WatchVM] auto-server try next=$next after fail current=$current tried=$failedAutoServersThisEpisode")
        // Stay in Auto mode — do not pin the next candidate.
        loadJob?.cancel()
        val generation = nextStreamGeneration()
        cachedStreamSection = null
        _uiState.update {
            it.copy(
                savedWatchPosition = position.coerceAtLeast(it.savedWatchPosition),
                showSettingsOverlay = false,
                isLoadingVideo = true,
                loadingMessage = nextLabel,
                streamingData = null,
                embedUrl = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null,
                currentServer = next,
                streamEpoch = generation,
                autoServerMode = true,
                serverFailoverStatus = ServerFailoverStatus(
                    failedServer = currentLabel,
                    nextServer = nextLabel,
                    isAutoSwitching = true,
                    message = "$currentLabel → $nextLabel",
                ),
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(next, generation = generation)
        }
    }

    /**
     * Mark this selectable id failed for Auto failover.
     * Do not auto-fail the sibling language (sub vs dub) — dub can die while sub still works.
     */
    private fun markServerAndSourceFailed(serverId: String) {
        val id = serverId.lowercase()
        failedAutoServersThisEpisode.add(id)
        // Also mark exact aliases with the same selectable id casing/suffix only.
        if (isDubSelectableServerId(id)) {
            failedAutoServersThisEpisode.add(id.removeSuffix(":dub") + "-dub")
        }
    }

    fun onPlaybackStarted(serverName: String) {
        // Real frames — cancel pending Auto switch and clear fail list for this success path.
        failoverJob?.cancel()
        failedAutoServersThisEpisode.clear()
        val clean = serverRepository.getServerById(serverName)?.baseDisplayName
            ?: serverRepository.getServerById(serverName)?.label
            ?: serverName.takeIf { it.isNotBlank() && !it.isAutoServer() }
            ?: ""
        val label = if (_uiState.value.autoServerMode && clean.isNotBlank()) {
            "Auto · $clean"
        } else {
            clean.ifBlank { if (_uiState.value.autoServerMode) "Auto" else "Server" }
        }
        _uiState.update { state ->
            val prev = state.serverFailoverStatus ?: return@update state
            val cameFromFailover = prev.failedServer.isNotBlank() ||
                prev.message.contains("failed", ignoreCase = true) ||
                prev.message.contains("switching", ignoreCase = true) ||
                prev.message.contains("trying", ignoreCase = true) ||
                prev.message.contains("Opening", ignoreCase = true) ||
                prev.message.contains("next in", ignoreCase = true)
            if (!cameFromFailover) {
                return@update state.copy(serverFailoverStatus = null)
            }
            state.copy(
                serverFailoverStatus = ServerFailoverStatus(
                    failedServer = "",
                    nextServer = label,
                    isAutoSwitching = false,
                    message = "Connected to $label",
                ),
            )
        }
    }

    fun clearServerFailoverStatus() {
        failoverJob?.cancel()
        _uiState.update { it.copy(serverFailoverStatus = null) }
    }

    /** Reset auto-server try list when episode changes successfully. */
    fun clearAutoServerFailures() {
        failedAutoServersThisEpisode.clear()
        autoServerEpisodeKey = ""
        failoverJob?.cancel()
    }

    /**
     * Get the list of available server IDs for UI display
     */
    fun getAvailableServers(): List<ServerInfo> {
        val state = _uiState.value
        return serverRepository.getAvailableServers()
            .filterForHentaiPreference(state.includeHentai, state.isAdultContent)
    }

    /**
     * Get server info by ID
     */
    fun getServerInfo(serverId: String): ServerInfo? {
        return serverRepository.getSelectableServerInfo(serverId)
            ?: serverRepository.getServerById(serverId)
    }

    fun dismissSettingsOverlay() {
        _uiState.update { it.copy(showSettingsOverlay = false) }
    }

    fun toggleSettingsOverlay(page: SettingsMenuPage? = null) {
        _uiState.update {
            it.copy(
                showSettingsOverlay = !it.showSettingsOverlay,
                initialSettingsPage = page ?: SettingsMenuPage.MAIN
            )
        }
    }

    fun toggleSidePanel(panel: String?) {
        _uiState.update { it.copy(activeSidePanel = if (it.activeSidePanel == panel) null else panel) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        lastPlaybackSurfaceChangeMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    /**
     * Source / episode currently loaded on the Cast receiver. Lives here (not in the player
     * composable) because the player UI is rebuilt on every episode change.
     */
    var castedUrl: String? = null
    var castedEpisode: Int? = null
    var castedSubtitleDelaySec: Double = 0.0

    fun setCasting(casting: Boolean) {
        if (_uiState.value.isCasting != casting) _uiState.update { it.copy(isCasting = casting) }
    }

    /**
     * Auto-next / natural EOF only — ignores mpv end-of-file from failed streams (Suzu token expiry, etc.).
     *
     * @param fromPlayerEof true when the player already confirmed natural end-of-file (onFinished).
     *   Skips seek/surface cooldowns that would otherwise block auto-next after auto-skip outro
     *   or a late fullscreen toggle.
     */
    fun tryAutoAdvanceToNextEpisode(
        positionSec: Double,
        durationSec: Double,
        peakPositionSec: Double = positionSec,
        lastUserSeekAtMs: Long = 0L,
        fromPlayerEof: Boolean = false,
    ): Boolean {
        if (!_uiState.value.autoNext || _uiState.value.pauseForExternalPlayer()) return false
        if (_uiState.value.offlinePath != null) return false
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        if (now - lastAutoEpisodeAdvanceMs < 8_000) return false
        if (fromPlayerEof) {
            // Player already classified this as natural EOF — only require a credible watch.
            val peak = maxOf(positionSec, peakPositionSec)
            if (peak < 20.0 && durationSec < 45.0) return false
        } else {
            // Mid-playback threshold path: guard against seek-to-end false positives.
            if (now - lastPlaybackSurfaceChangeMs < 12_000L) return false
            if (isWithinUserSeekAutoNextCooldown(lastUserSeekAtMs, now)) return false
            if (!watchedEnoughForAutoNext(positionSec, durationSec, peakPositionSec)) return false
        }
        val nextEp = _uiState.value.episodeData?.episodes
            ?.filter { it.number > _uiState.value.currentEpisodeNumber }
            ?.minByOrNull { it.number }
            ?: return false
        lastAutoEpisodeAdvanceMs = now
        println(
            "[WatchVM] auto-advance ep ${_uiState.value.currentEpisodeNumber} → ${nextEp.number} " +
                "(pos=$positionSec dur=$durationSec peak=$peakPositionSec eof=$fromPlayerEof)",
        )
        onEpisodeSelected(nextEp.number)
        return true
    }

    fun onEpisodeSelected(episodeNumber: Int) {
        val state = _uiState.value
        if (episodeNumber == state.currentEpisodeNumber &&
            (state.isLoading || state.isLoadingVideo)
        ) {
            return
        }

        flushLatestWatchProgress()
        playbackGeneration++
        loadJob?.cancel()
        failoverJob?.cancel()
        val episodeGeneration = nextStreamGeneration()

        if (episodeNumber != _uiState.value.currentEpisodeNumber) {
            lastKnownDurationSec = 0.0
            lastPlaybackPositionSec = 0.0
            lastSavedProgressKey = null
        }
        cachedStreamSection = null
        _uiState.update {
            it.copy(
                currentEpisodeNumber = episodeNumber,
                playbackGeneration = playbackGeneration,
                externalPlayerLaunchAttempted = it.externalPlayerAttemptedForEpisode(episodeNumber),
                externalPlayerActive = false,
                authoritativeResumeSeconds = null,
                activeSidePanel = it.activeSidePanel,
                didMarkWatched = false,
                offlinePath = null,
                isLoading = true,
                isLoadingVideo = true,
                loadingMessage = "Fetching episode $episodeNumber...",
                streamingData = null,
                embedUrl = null,
                introSkip = null,
                outroSkip = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null,
                savedWatchPosition = 0.0,
                streamEpoch = episodeGeneration,
            )
        }
        loadJob = viewModelScope.launch {
            fetchEpisodeData(episodeNumber)
        }
    }

    fun saveProgress(currentTime: Double, duration: Double, language: String = "sub", snapshot: WatchPlaybackSnapshot? = playbackSnapshot()) {
        val captured = snapshot ?: return
        if (!isCurrentPlayback(captured) || captured.standalone || !currentTime.isFinite() || !duration.isFinite()) return
        val currState = _uiState.value
        val savedLanguage = watchProgressLanguage(currState.targetLang, language, currState.defaultLang)
        val episodeId = captured.episodeId
        val animeId = captured.animeId
        val server = captured.server.orEmpty().ifBlank { "auto" }
        lastProgressSnapshot = captured
        val effectiveDuration = when {
            duration > 0 -> duration.also { lastKnownDurationSec = it }
            lastKnownDurationSec > 0 -> lastKnownDurationSec
            currentTime >= 5.0 -> (currentTime + 120.0).also { lastKnownDurationSec = it }
            else -> return
        }

        if (animeId.isBlank() || currentTime < 5.0) return

        lastPlaybackPositionSec = currentTime
        lastPlaybackLanguage = savedLanguage

        val progressKey = "$animeId|$episodeId|${currentTime.toInt()}"
        if (progressKey == lastSavedProgressKey) return
        lastSavedProgressKey = progressKey

        // Always persist locally so resume position is available for offline playback
        val localEntry = com.r3ap3redit.anisurgex.data.services.LocalProgressStore.save(
            animeId = animeId,
            episodeId = episodeId,
            currentTime = currentTime,
            duration = effectiveDuration,
            server = server,
            language = savedLanguage,
            ownerKey = captured.ownerKey,
        )

        if (currState.offlinePath != null) {
            println("[WatchVM] saveProgress local-only (offline) anime=$animeId ep=$episodeId time=${currentTime.toInt()} dur=${effectiveDuration.toInt()}")
            return
        }

        println("[WatchVM] saveProgress queued anime=$animeId ep=$episodeId time=${currentTime.toInt()} dur=${effectiveDuration.toInt()} server=$server lang=$savedLanguage")

        // Latest-wins: cancel any in-flight save — a queued POST pile-up under a slow
        // network saved stale positions and delayed the newest one by minutes.
        progressSaveJob?.cancel()
        progressSaveJob = viewModelScope.launch {
            val result = infoService.saveProgress(
                animeId = animeId,
                anilistId = captured.anilistId,
                malId = captured.malId,
                episodeId = episodeId,
                currentTime = currentTime,
                duration = effectiveDuration,
                server = server,
                language = savedLanguage,
            )
            if (!isCurrentPlayback(captured)) return@launch
            println("[WatchVM] saveProgress server done anime=$animeId ep=$episodeId time=${currentTime.toInt()} ok=${result != null}")
            // Server sync succeeded — remove from local pending (keeps it clean)
            if (result != null && localEntry != null) {
                com.r3ap3redit.anisurgex.data.services.LocalProgressStore.remove(localEntry)
            }
            val reward = result?.reward
            if (reward?.granted == true && reward.amount > 0) {
                _uiState.update {
                    it.copy(berriesToast = "+${reward.amount} Berries — episode complete")
                }
            }
            val xp = reward?.xp
            if (xp != null && xp.didLevelUp && xp.level > 0) {
                LevelUpTrigger.fire(xp.level)
            }
        }
    }

    fun dismissBerriesToast() {
        _uiState.update { it.copy(berriesToast = null) }
    }

    fun reportMegaplayNotPlaying() {
        val state = _uiState.value
        val anilistId = state.streamingAnilistId
            ?: state.episodeData?.anime?.anilistId?.takeIf { it > 0 }
            ?: state.episodeData?.anilistId?.takeIf { it > 0 }
        val episode = state.currentEpisodeNumber
        if (anilistId == null || anilistId <= 0 || episode <= 0) {
            _uiState.update { it.copy(reportSnackbar = "Missing AniList ID for report") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(reportSnackbar = "Sending MegaPlay report...") }
            val ok = infoService.reportMegaplayMissing(anilistId, episode)
            _uiState.update {
                it.copy(reportSnackbar = if (ok) "MegaPlay report sent" else "MegaPlay report failed")
            }
        }
    }

    fun openPlaybackReport() {
        _uiState.update { it.copy(playbackReportOpen = true, showSettingsOverlay = false) }
    }

    fun dismissPlaybackReport() {
        _uiState.update { it.copy(playbackReportOpen = false) }
    }

    /** [sanitizedReport] must already be scrubbed (see [PlaybackReport]) — it is sent verbatim. */
    fun submitPlaybackReport(sanitizedReport: String) {
        _uiState.update { it.copy(playbackReportOpen = false, reportSnackbar = "Sending playback report...") }
        viewModelScope.launch {
            val result = com.r3ap3redit.anisurgex.AppComponent.bffCrashReportService.sendPlaybackReport(
                reportText = sanitizedReport,
                deviceModel = com.r3ap3redit.anisurgex.platform.PlatformName,
                osVersion = "",
                appVersion = "${com.r3ap3redit.anisurgex.platform.AppVersion} (${com.r3ap3redit.anisurgex.platform.AppBuildNumber})",
            )
            _uiState.update {
                it.copy(reportSnackbar = if (result.isSuccess) "Playback report sent — thank you"
                else "Couldn't send report (${result.exceptionOrNull()?.message?.take(80) ?: "unknown error"}) — try Copy instead")
            }
        }
    }

    fun dismissReportSnackbar() {
        _uiState.update { it.copy(reportSnackbar = null) }
    }

    /** Call when leaving the player so continue-watching is updated even if playback paused. */
    fun flushWatchProgress(position: Double, duration: Double, language: String = "sub", snapshot: WatchPlaybackSnapshot? = playbackSnapshot()) {
        if (snapshot == null || !isCurrentPlayback(snapshot)) return
        lastSavedProgressKey = null
        saveProgress(position, duration, language, snapshot)
    }

    /**
     * Public now-playing heartbeat. No-ops while the settings switch is off.
     * Sends at most once every 12 seconds unless pause or episode changes.
     */
    fun pulseNowPlaying(currentTime: Double, duration: Double, paused: Boolean) {
        if (!shareNowPlaying) {
            if (nowPlayingLive) stopNowPlaying()
            return
        }
        val state = _uiState.value
        if (state.offlinePath != null || state.animeId.isBlank() || state.currentEpisodeNumber <= 0) return
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val pauseChanged = lastNowPlayingPaused != null && lastNowPlayingPaused != paused
        if (!pauseChanged && now - lastNowPlayingSentAt < 12_000) return
        lastNowPlayingSentAt = now
        lastNowPlayingPaused = paused
        nowPlayingLive = true
        val title = state.episodeData?.anime?.title?.displayTitle?.takeIf { it.isNotBlank() }
        val anilistId = state.streamingAnilistId
            ?: state.episodeData?.anilistId
            ?: state.episodeData?.anime?.anilistId
        val cover = state.episodeData?.anime?.imageUrl?.takeIf { it.isNotBlank() }
        val safeDuration = duration.takeIf { it.isFinite() && it > 0 }
        val safeTime = currentTime.takeIf { it.isFinite() && it >= 0 }
        viewModelScope.launch {
            com.r3ap3redit.anisurgex.AppComponent.nowPlayingService.heartbeat(
                watching = true,
                paused = paused,
                animeTitle = title,
                anilistId = anilistId,
                episode = state.currentEpisodeNumber,
                currentTime = safeTime,
                duration = safeDuration,
                coverImage = cover,
            )
        }
    }

    fun stopNowPlaying() {
        if (!nowPlayingLive && !shareNowPlaying) return
        nowPlayingLive = false
        lastNowPlayingPaused = null
        lastNowPlayingSentAt = 0L
        viewModelScope.launch {
            com.r3ap3redit.anisurgex.AppComponent.nowPlayingService.heartbeat(
                watching = false,
                paused = false,
                animeTitle = null,
                anilistId = null,
                episode = null,
                currentTime = null,
                duration = null,
                coverImage = null,
            )
        }
    }

    fun flushLatestWatchProgress() {
        if (lastPlaybackPositionSec < 5.0) return
        val duration = lastKnownDurationSec.takeIf { it > 0 }
            ?: (lastPlaybackPositionSec + 120.0)
        flushWatchProgress(lastPlaybackPositionSec, duration, lastPlaybackLanguage)
    }

    /**
     * Called when an episode finishes playing (watched to completion).
     * Syncs progress to MAL/AniList if connected. (Watch XP is granted
     * server-side on every progress save.)
     */
    fun markEpisodeWatched(anilistId: Int?, malId: Int?, totalEpisodes: Int?) {
        val episodeNumber = _uiState.value.currentEpisodeNumber
        if (_uiState.value.didMarkWatched) return // prevent double-sync
        _uiState.update { it.copy(didMarkWatched = true) }

        val animeTitle = _uiState.value.episodeData?.anime?.title?.displayTitle?.takeIf { it.isNotBlank() }
        val dataAl = _uiState.value.episodeData?.anilistId ?: _uiState.value.episodeData?.anime?.anilistId
        val dataMal = _uiState.value.episodeData?.malId ?: _uiState.value.episodeData?.anime?.malId
        val initialAl = anilistId?.takeIf { it > 0 } ?: dataAl?.takeIf { it > 0 }
        val initialMal = malId?.takeIf { it > 0 } ?: dataMal?.takeIf { it > 0 }

        syncManager?.let { mgr ->
            viewModelScope.launch {
                var finalAl = initialAl
                var finalMal = initialMal
                if (finalAl == null && finalMal == null) {
                    val details = infoService.getAnimeDetails(currentAnimeId, includeEpisodes = false)
                    finalAl = details?.anilistId?.takeIf { it > 0 }
                    finalMal = details?.malId?.takeIf { it > 0 }
                }
                val effectiveTotal = totalEpisodes ?: _uiState.value.episodeData?.anime?.epCount
                mgr.syncEpisodeComplete(
                    malId = finalMal,
                    anilistId = finalAl,
                    episodeNumber = episodeNumber,
                    totalEpisodes = effectiveTotal,
                    animeTitle = animeTitle
                )
            }
        }
    }

    fun syncToMAL(malId: Int, totalEpisodes: Int?) {
        val ts = trackingService ?: return
        if (_uiState.value.isSyncingMal) return
        val episode = _uiState.value.currentEpisodeNumber
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingMal = true, syncSnackbar = null) }
            try {
                val success = ts.syncMalProgress(malId, episode, totalEpisodes)
                _uiState.update { it.copy(syncSnackbar = if (success) "Synced to MAL ✓" else "MAL sync failed") }
            } catch (e: Exception) {
                _uiState.update { it.copy(syncSnackbar = "MAL sync failed") }
            } finally {
                _uiState.update { it.copy(isSyncingMal = false) }
            }
        }
    }

    fun syncToAniList(anilistId: Int, totalEpisodes: Int?) {
        val ts = trackingService ?: return
        if (_uiState.value.isSyncingAnilist) return
        val episode = _uiState.value.currentEpisodeNumber
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingAnilist = true, syncSnackbar = null) }
            try {
                val success = ts.syncAnilistProgress(anilistId, episode, totalEpisodes)
                _uiState.update { it.copy(syncSnackbar = if (success) "Synced to AniList ✓" else "AniList sync failed") }
            } catch (e: Exception) {
                _uiState.update { it.copy(syncSnackbar = "AniList sync failed") }
            } finally {
                _uiState.update { it.copy(isSyncingAnilist = false) }
            }
        }
    }

    fun dismissSyncSnackbar() {
        _uiState.update { it.copy(syncSnackbar = null) }
    }

    fun checkSyncTokens() {
        viewModelScope.launch {
            val hasMal = settingsStore.getMalAccessToken() != null
            val hasAni = settingsStore.getAnilistAccessToken() != null
            _uiState.update { it.copy(hasMalToken = hasMal, hasAnilistToken = hasAni) }
        }
    }

    fun updateWatchlistStatus(folder: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingWatchlist = true) }
            try {
                if (currentAnimeId.isEmpty()) return@launch
                val anime = _uiState.value.episodeData?.anime
                val response = watchlistService.updateStatus(
                    animeId = currentAnimeId,
                    folder = folder,
                    anilistId = anime?.anilistId ?: _uiState.value.episodeData?.anilistId,
                    malId = anime?.malId ?: _uiState.value.episodeData?.malId,
                )
                if (response != null) {
                    _uiState.update { state ->
                        state.copy(
                            episodeData = state.episodeData?.copy(
                                folder = if (folder == "Remove") null else folder
                            )
                        )
                    }
                }
            } finally {
                _uiState.update { it.copy(isUpdatingWatchlist = false) }
            }
        }
    }

    fun setAutoPlay(enabled: Boolean) {
        _uiState.update { it.copy(autoPlay = enabled) }
        viewModelScope.launch {
            settingsStore.setAutoPlay(enabled)
            syncPreferencesToServer()
        }
    }

    fun setAutoNext(enabled: Boolean) {
        _uiState.update { it.copy(autoNext = enabled) }
        viewModelScope.launch {
            settingsStore.setAutoNext(enabled)
            syncPreferencesToServer()
        }
    }

    fun setAutoSkipIntro(enabled: Boolean) {
        _uiState.update { it.copy(autoSkipIntro = enabled) }
        viewModelScope.launch {
            settingsStore.setAutoSkipIntro(enabled)
            syncPreferencesToServer()
        }
    }

    fun setAutoSkipOutro(enabled: Boolean) {
        _uiState.update { it.copy(autoSkipOutro = enabled) }
        viewModelScope.launch {
            settingsStore.setAutoSkipOutro(enabled)
            syncPreferencesToServer()
        }
    }

    fun setSubtitleSize(sizePercent: Int) {
        viewModelScope.launch {
            settingsStore.setSubtitleSize(sizePercent)
        }
    }

    /** GET /watch often returns progress.current_time = 0; keep UI-supplied resume (continue-watching) until API sends a real offset. */
    private fun mergeResumeHint(fromApi: Double?, retained: Double): Double {
        val api = fromApi ?: 0.0
        return if (api > 1.0) api else retained
    }

    private fun progressMatchesEpisode(episodeId: String?, episodeNumber: Int): Boolean {
        val normalized = episodeId
            ?.trim()
            ?.removePrefix("ep-")
            ?.removePrefix("episode-")
            ?.toDoubleOrNull()
            ?: return false
        return normalized.toInt() == episodeNumber
    }

    /** Refetch Aniskip when the player reports a real duration (improves interval matching). */
    fun refreshSkipTimesWhenDurationKnown(durationSec: Double) {
        if (durationSec < 60.0) return
        if (_uiState.value.offlinePath != null) return
        clampSkipRangesToDuration(durationSec)

        val prev = lastSkipEpisodeLengthSec
        if (prev > 0 && kotlin.math.abs(prev - durationSec) < 15.0) return
        lastSkipEpisodeLengthSec = durationSec

        val state = _uiState.value
        attachAniskipTimes(
            streamGeneration = streamLoadGeneration,
            malId = state.episodeData?.malId,
            anilistId = state.episodeData?.anilistId,
            episodeNumber = state.currentEpisodeNumber,
            episodeLengthSec = durationSec,
        )
    }

    fun clampSkipRangesToDuration(durationSec: Double) {
        if (durationSec < 1.0) return
        _uiState.update { state ->
            val intro = clampSkipToDuration(state.introSkip, durationSec) ?: state.introSkip
            val outro = clampSkipToDuration(state.outroSkip, durationSec) ?: state.outroSkip
            val stream = state.streamingData
            val streamIntro = stream?.intro
            val streamOutro = stream?.outro
            if (intro == state.introSkip && outro == state.outroSkip &&
                intro == streamIntro && outro == streamOutro
            ) {
                return@update state
            }
            state.copy(
                introSkip = intro,
                outroSkip = outro,
                streamingData = stream?.copy(intro = intro, outro = outro),
            )
        }
    }

    private suspend fun resolveWatchMalId(malId: Int?, anilistId: Int?): Int? {
        malId?.takeIf { it > 0 }?.let { return it }
        anilistId?.takeIf { it > 0 }?.let { id ->
            aniskipService.resolveMalId(null, id)?.let { return it }
        }
        val details = infoService.getAnimeDetails(currentAnimeId)
        details?.malId?.takeIf { it > 0 }?.let { return it }
        details?.anilistId?.takeIf { it > 0 }?.let { id ->
            return aniskipService.resolveMalId(null, id)
        }
        return null
    }

    private fun attachAniskipTimes(
        streamGeneration: Int,
        malId: Int?,
        anilistId: Int?,
        episodeNumber: Int,
        episodeLengthSec: Double?,
    ) {
        skipTimesJob?.cancel()
        skipTimesJob = viewModelScope.launch {
            val resolvedMal = resolveWatchMalId(malId, anilistId)
            println(
                "[WatchVM] Aniskip lookup malIn=$malId anilist=$anilistId resolvedMal=$resolvedMal ep=$episodeNumber len=${episodeLengthSec ?: 1440.0}",
            )
            val skips = aniskipService.resolveIntroOutro(
                malId = resolvedMal,
                anilistId = null,
                episodeNumber = episodeNumber,
                episodeLengthSec = episodeLengthSec ?: 1440.0,
            )
            if (streamGeneration != streamLoadGeneration) return@launch
            if (skips.intro == null && skips.outro == null) return@launch

            _uiState.update { state ->
                val intro = skips.intro ?: state.introSkip ?: state.streamingData?.intro
                val outro = skips.outro ?: state.outroSkip ?: state.streamingData?.outro
                state.copy(
                    introSkip = intro,
                    outroSkip = outro,
                    streamingData = state.streamingData?.copy(intro = intro, outro = outro),
                )
            }
            val dur = lastSkipEpisodeLengthSec
            if (dur >= 60.0) clampSkipRangesToDuration(dur)
        }
    }

    private fun syncPreferencesToServer() {
        val state = _uiState.value
        viewModelScope.launch {
            try {
                val current = settingsService.getSettings()
                val baseSettings = current ?: com.r3ap3redit.anisurgex.data.models.UserSettings()

                val updated = baseSettings.copy(
                    autoPlay = state.autoPlay,
                    autoNext = state.autoNext,
                    skipIntro = state.autoSkipIntro,
                    skipOutro = state.autoSkipOutro,
                    defaultLang = state.defaultLang,
                    syncPercentage = state.syncPercentage.toDouble()
                )
                settingsService.updateSettings(updated)
            } catch (e: Exception) {
                println("[WatchVM] syncPreferencesToServer error: ${e.message}")
            }
        }
    }

    private suspend fun tryNativeProviderStream(
        apiSource: String,
        anilistId: Int?,
        malId: Int?,
        titles: List<String>,
        episodeNum: Int,
        isDub: Boolean,
    ): com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData? {
        val audioStr = if (isDub) "dub" else "sub"
        val httpClient = com.r3ap3redit.anisurgex.AppComponent.httpClient
        val key = when (apiSource.lowercase().removeSuffix("-dub").removeSuffix(":dub")) {
            "bonk" -> "animekai"
            "ally" -> "allanime"
            "kaa" -> "kickassanime"
            "kiwi", "pewe" -> "animekai"
            "bee" -> "senshi"
            "moo" -> "animekai"
            else -> apiSource.lowercase().removeSuffix("-dub").removeSuffix(":dub")
        }
        return runCatching {
            when (key) {
                "animekai" -> {
                    val provider = com.r3ap3redit.anisurgex.data.remote.providers.AnimeKaiProvider(httpClient)
                    val res = provider.getStreamForAnime(titles, episodeNum, audioStr) ?: return@runCatching null
                    com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData(
                        streams = listOf(
                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                url = res.url,
                                quality = res.quality,
                                headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(Referer = res.referer),
                                subtitles = res.subtitles.map {
                                    com.r3ap3redit.anisurgex.data.models.StreamSubtitle(
                                        url = it.url,
                                        label = it.label,
                                    )
                                }
                            )
                        )
                    )
                }
                "allanime" -> {
                    val provider = com.r3ap3redit.anisurgex.data.remote.providers.AllAnimeProvider(httpClient)
                    val res = provider.getStreamForAnime(titles, episodeNum, audioStr) ?: return@runCatching null
                    com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData(
                        streams = listOf(
                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                url = res.url,
                                quality = res.quality,
                                headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(Referer = res.referer)
                            )
                        )
                    )
                }
                "kickassanime" -> {
                    val provider = com.r3ap3redit.anisurgex.data.remote.providers.KickAssAnimeProvider(httpClient)
                    val res = provider.getStreamForAnime(titles, episodeNum, audioStr) ?: return@runCatching null
                    com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData(
                        streams = listOf(
                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                url = res.url,
                                quality = res.quality,
                                headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(Referer = res.referer)
                            )
                        )
                    )
                }
                "anibd" -> {
                    val provider = com.r3ap3redit.anisurgex.data.remote.providers.AniBdProvider(httpClient)
                    val res = provider.getStreamForAnime(anilistId, titles, episodeNum, audioStr) ?: return@runCatching null
                    com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData(
                        streams = listOf(
                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                url = res.url,
                                quality = res.quality,
                                headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(Referer = res.referer),
                                subtitles = res.subtitles.map {
                                    com.r3ap3redit.anisurgex.data.models.StreamSubtitle(
                                        url = it.url,
                                        label = it.label,
                                    )
                                }
                            )
                        )
                    )
                }
                "senshi" -> {
                    val provider = com.r3ap3redit.anisurgex.data.remote.providers.SenshiProvider(httpClient)
                    val res = provider.getStreamForAnime(malId, episodeNum, audioStr) ?: return@runCatching null
                    com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData(
                        streams = listOf(
                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                url = res.url,
                                quality = res.quality,
                                headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(Referer = res.referer),
                                subtitles = res.subtitles.map {
                                    com.r3ap3redit.anisurgex.data.models.StreamSubtitle(
                                        url = it.url,
                                        label = it.label,
                                    )
                                }
                            )
                        )
                    )
                }
                else -> null
            }
        }.getOrNull()
    }

    companion object {
        /** Pagination guards so a misbehaving episodes endpoint cannot exhaust the heap. */
        private const val MAX_EPISODE_PAGES = 50
        private const val MAX_EPISODES = 5000

        /** True when URL looks like HLS/DASH/MP4 the native player can open. */
        fun isDirectPlayableMediaUrl(url: String?): Boolean {
            if (url.isNullOrBlank() || !url.startsWith("http", ignoreCase = true)) return false
            val u = url.lowercase().substringBefore('?')
            if (isHtmlPlayerPageUrl(url)) return false
            return u.contains(".m3u8") ||
                u.contains(".mpd") ||
                u.endsWith(".mp4") ||
                u.endsWith(".m4v") ||
                u.contains("/hls/") ||
                u.contains("playlist") ||
                u.contains("master.m3u8") ||
                u.contains("index.m3u8")
        }

        fun isHtmlPlayerPageUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            val u = url.lowercase()
            if (u.contains(".m3u8") || u.contains(".mpd") || u.endsWith(".mp4") || u.endsWith(".m4v")) return false
            return u.contains("megaplay") ||
                u.contains("meg.anisurge") ||
                u.contains("flixcloud") ||
                u.contains("/embed") ||
                u.contains("player.html") ||
                (u.contains("/e/") && !u.contains(".m3u8"))
        }
    }
}
