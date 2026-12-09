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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse
import com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData
import com.r3ap3redit.anisurgex.data.models.asHttpHeaderMap
import com.r3ap3redit.anisurgex.data.services.DebugCaptureManager
import com.r3ap3redit.anisurgex.data.models.EpisodeItem
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.StreamingData
import com.r3ap3redit.anisurgex.data.models.WatchInfoResponse
import com.r3ap3redit.anisurgex.data.models.expandForSelection
import com.r3ap3redit.anisurgex.data.models.excludingUnsupportedPlatformServers
import com.r3ap3redit.anisurgex.data.models.hidesServer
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
import com.r3ap3redit.anisurgex.data.services.HomeService
import com.r3ap3redit.anisurgex.data.services.SyncManager
import com.r3ap3redit.anisurgex.data.services.TrackingService
import com.r3ap3redit.anisurgex.data.services.WatchlistService
import com.r3ap3redit.anisurgex.data.services.LevelService
import com.r3ap3redit.anisurgex.screens.settings.LevelUpTrigger
import okio.Path.Companion.toPath
import com.r3ap3redit.anisurgex.platform.KmpFileSystem
import com.r3ap3redit.anisurgex.utils.DownloadManager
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
    val servers: List<ServerInfo> = emptyList(),
    /** Server IDs that returned no streams for this specific episode (catalog miss — not playback failure). */
    val noStreamServersThisEpisode: Set<String> = emptySet(),
    val pendingExtensionStreams: PendingExtensionStreams? = null,
    val standaloneExtensionTitle: String? = null,
    /** Non-null when the current server is a WebView/iframe server. Contains the embed page URL. */
    val embedUrl: String? = null,
    val serverFailoverStatus: ServerFailoverStatus? = null,
) {
    /**
     * Servers list filtered by what actually has streams for this episode.
     * Catalog-miss servers (both sub+dub returned empty) are hidden — except we always keep
     * the currently active server visible so the user can still see & switch away from it.
     */
    val visibleServers: List<ServerInfo>
        get() {
            if (noStreamServersThisEpisode.isEmpty()) return servers
            val currentBase = currentServer.lowercase().removeSuffix("-dub").removeSuffix(":dub")
            return servers.filter { s ->
                val base = s.id.lowercase().removeSuffix("-dub").removeSuffix(":dub")
                base !in noStreamServersThisEpisode || base == currentBase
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
    private val levelService: LevelService? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WatchUiState())
    val uiState = _uiState.asStateFlow()

    private var currentAnimeId: String = ""
    private var loadJob: kotlinx.coroutines.Job? = null

    /** Bumps when a new stream fetch starts; stale loads must not publish UI state. */
    private var streamLoadGeneration = 0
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

    /** Server explicitly chosen in player settings (not the Settings → priority list default). */
    private var userPinnedStreamServer: String? = null
    /** Servers already tried for this episode when TV auto-failover is running. */
    private var failedAutoServersThisEpisode: MutableSet<String> = linkedSetOf()
    private var autoServerEpisodeKey: String = ""
    /** Background job that probes all servers to find catalog-miss ones for this episode. */
    private var serverProbeJob: kotlinx.coroutines.Job? = null
    private var hasSessionEnhancementOverride = false
    private var hasSessionUtilityOverride = false

    init {
        viewModelScope.launch { settingsStore.autoPlayFlow.collect { v -> _uiState.update { it.copy(autoPlay = v) } } }
        viewModelScope.launch { settingsStore.autoNextFlow.collect { v -> _uiState.update { it.copy(autoNext = v) } } }
        viewModelScope.launch { settingsStore.autoSkipIntroFlow.collect { v -> _uiState.update { it.copy(autoSkipIntro = v) } } }
        viewModelScope.launch { settingsStore.autoSkipOutroFlow.collect { v -> _uiState.update { it.copy(autoSkipOutro = v) } } }
        viewModelScope.launch { settingsStore.defaultLangFlow.collect { v -> _uiState.update { it.copy(defaultLang = v) } } }
        viewModelScope.launch { settingsStore.syncPercentageFlow.collect { v -> _uiState.update { it.copy(syncPercentage = v) } } }
        viewModelScope.launch { settingsStore.subtitleSizeFlow.collect { v -> _uiState.update { it.copy(subtitleSize = v) } } }
        viewModelScope.launch { settingsStore.videoScaleModeFlow.collect { v -> _uiState.update { it.copy(videoScaleMode = v) } } }
        viewModelScope.launch {
            settingsStore.playerEnhancementsFlow.collect { value ->
                if (!hasSessionEnhancementOverride) {
                    _uiState.update { it.copy(playerEnhancements = value) }
                }
            }
        }
        viewModelScope.launch {
            settingsStore.playerUtilitiesFlow.collect { value ->
                if (!hasSessionUtilityOverride) {
                    _uiState.update { it.copy(playerUtilities = value) }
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
                _uiState.update { it.copy(servers = sortedList) }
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
    ) {
        // Cancel any ongoing loading IMMEDIATELY before touching state
        // This prevents race conditions when switching between videos
        loadJob?.cancel()
        streamLoadGeneration++

        val newAnime = animeId != currentAnimeId
        currentAnimeId = animeId
        lastKnownDurationSec = 0.0
        lastPlaybackPositionSec = 0.0
        lastSavedProgressKey = null
        if (newAnime) {
            userPinnedStreamServer = null
        }
        server?.takeIf { it.isNotBlank() }?.let { userPinnedStreamServer = it.lowercase() }

        // Update state IMMEDIATELY (synchronously) to prevent stale data from being used
        // before the coroutine starts. This fixes the bug where switching from online
        // to offline would briefly show the old online video.
        _uiState.update {
            it.copy(
                animeId = animeId,
                currentEpisodeNumber = episodeNumber,
                isLoading = true,
                isLoadingVideo = offlinePath == null,
                loadingMessage = when {
                    offlinePath != null -> "Loading offline video..."
                    else -> "Fetching streaming URL..."
                },
                episodeData = null,
                streamingData = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null,
                savedWatchPosition = resumeFromContinueSeconds?.takeIf { it >= 1.0 } ?: 0.0,
                streamingAnilistId = null,
                targetLang = if (newAnime) null else it.targetLang,
                targetSubtitleLang = if (newAnime) null else it.targetSubtitleLang,
                targetSubtitleLangCode = if (newAnime) null else it.targetSubtitleLangCode,
                didMarkWatched = false,
                offlinePath = offlinePath,
                standaloneExtensionTitle = standaloneExtensionTitle,
                offlineTitle = offlineTitle,
                currentServer = server?.lowercase().orEmpty().ifBlank { if (newAnime) "" else it.currentServer },
                introSkip = if (newAnime) null else it.introSkip,
                outroSkip = if (newAnime) null else it.outroSkip,
                thumbnails = if (newAnime) emptyMap() else it.thumbnails,
                embedUrl = null,
                // Fresh anime/episode → fresh probe slate. The set only ever grows while
                // watching; without this reset it accumulates across navigation (probe logs
                // showed 31 probed servers shrink to 1) until the picker hides servers that
                // do have streams for the new title.
                noStreamServersThisEpisode = if (newAnime || it.currentEpisodeNumber != episodeNumber) {
                    emptySet()
                } else {
                    it.noStreamServersThisEpisode
                },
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
        matchingTasks.forEach { task -> task.sidecarPaths.forEach(::addSidecar) }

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

        val defaultSub =
            subs.find { it.url?.contains("subtitle.ass") == true || it.url?.contains("subtitle.vtt") == true }
                ?: subs.firstOrNull()

        _uiState.update {
            it.copy(
                isLoading = false,
                isLoadingVideo = false,
                currentQuality = "Offline",
                availableQualities = listOf("Offline" to normalizedPath),
                availableSubtitles = subs,
                currentSubtitleUrl = defaultSub?.url,
                currentFontsDir = dir,
                streamingData = null,
                currentServer = "offline"
            )
        }
    }

    private fun offlineSubtitleUrl(path: String): String {
        return when {
            path.startsWith("content://") || path.startsWith("file://") -> path
            else -> com.r3ap3redit.anisurgex.utils.MediaPaths.toFileUri(path)
        }
    }

    private suspend fun fetchEpisodeData(episodeNumber: Int, reqServer: String? = null, reqLang: String? = null) {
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
                val apiResume = data.progress
                    ?.takeIf { progressMatchesEpisode(it.episodeId, episodeNumber) }
                    ?.currentTime
                val mergedResume = mergeResumeHint(apiResume, state.savedWatchPosition)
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
                        loadVideoStream(streamServer, resolvedAnilistId ?: data.anilistId)
                    }
                }
                val loadedEpisodesDeferred = async {
                    reuseOrNullEpisodes(data, slug) ?: fetchAllEpisodes(slug)
                }
                val progressDeferred = async {
                    fetchEpisodeProgress(currentAnimeId, data)
                }
                val thumbnailsDeferred = async {
                    // Prefer the reliably resolved anilistId (from details API like info page) for AniZip episode thumbs
                    val alId = resolvedAnilistId ?: data.anilistId?.takeIf { it > 0 }
                    println("[WatchVM] Thumbnails: anilistId=$alId for anime=$currentAnimeId (slug=$slug)")
                    alId?.let { id ->
                        val thumbs = runCatching { anizipService.getEpisodeThumbnails(id) }.getOrNull()
                        println("[WatchVM] Thumbnails: got ${thumbs?.size ?: 0} entries for anilist=$id")
                        thumbs ?: emptyMap()
                    } ?: emptyMap()
                }

                val loadedEpisodes = loadedEpisodesDeferred.await()
                val mergedEpisodes = when {
                    loadedEpisodes.isNotEmpty() -> loadedEpisodes
                    data.episodes?.isNotEmpty() == true -> data.episodes
                    else -> {
                        val total = data.anime?.epCount ?: data.anime?.episodes
                        synthesizeEpisodesFromCount(total)
                    }
                }
                cachedEpisodeList = mergedEpisodes.takeIf { it.isNotEmpty() }
                cachedEpisodeListKey = slug
                val dataWithEpisodes = data.copy(episodes = mergedEpisodes.takeIf { it.isNotEmpty() })
                val progressMap = progressDeferred.await()
                val thumbnailMap = thumbnailsDeferred.await()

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
            .getForAnime(requestedAnimeId)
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
    private fun pickStreamServer(reqServer: String?, reqLang: String?): Pair<String, String> {
        val state = _uiState.value
        val preferenceIfUnset = if (state.defaultLang) "dub" else "sub"
        val effectiveLang = normalizeWatchLang(reqLang ?: state.targetLang, preferenceIfUnset)

        fun supportsServerLang(serverId: String, lang: String): Boolean {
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

        fun fallbackServerForLang(lang: String): String {
            val priority = serverRepository.getFallbackPriority()
            for (id in priority) {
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
            return priority.firstOrNull() ?: "suzu"
        }

        if (reqServer != null) {
            val s = reqServer.lowercase()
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

        userPinnedStreamServer?.takeIf { supportsServerLang(it, effectiveLang) }?.let { pinned ->
            return effectiveLang to pinned
        }

        val prior = state.currentServer.lowercase().takeIf {
            it.isNotBlank() && !it.equals("offline", ignoreCase = true)
        }
        if (prior != null && supportsServerLang(prior, effectiveLang)) {
            return effectiveLang to prior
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
        while (true) {
            val page = infoService.getEpisodes(slug, limit = limit, offset = offset) ?: break
            if (page.episodes.isEmpty()) break
            all.addAll(page.episodes)
            val total = page.total
            if (total != null && all.size >= total) break
            if (page.episodes.size < limit) break
            offset += limit
        }
        return all
    }

    private fun synthesizeEpisodesFromCount(count: Int?): List<EpisodeItem> {
        val n = count?.takeIf { it > 0 } ?: return emptyList()
        return (1..n).map { EpisodeItem(number = it, id = "ep-$it") }
    }

    private suspend fun loadVideoStream(serverName: String, explicitAnilistId: Int? = null) {
        if (_uiState.value.offlinePath != null) {
            return
        }

        DebugCaptureManager.setStreamingServer(serverName)
        DebugCaptureManager.log("WatchVM", "loadVideoStream server=$serverName anilistId=${explicitAnilistId ?: _uiState.value.episodeData?.anilistId} ep=${_uiState.value.currentEpisodeNumber}", "info")

        val generation = ++streamLoadGeneration
        lastPlaybackSurfaceChangeMs = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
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
        val apiSource = if (baseSource.equals("flix-if", ignoreCase = true)) "flix" else baseSource
        val meta = serverRepository.getServerById(serverName)
            ?: serverRepository.getServerById(baseSource)
            ?: serverRepository.getServerById(apiSource)
        val selectable = serverRepository.getSelectableServerInfo(serverName)
        val isMegaplay = apiSource.equals("megaplay", ignoreCase = true)
        // Prefer expanded selectable type (sub vs dub rows), then targetLang / Settings defaultLang.
        val isDub = legacyDub || when (selectable?.type ?: meta?.type) {
            "sub" -> false
            "dub" -> true
            else -> {
                val lang = currState.targetLang
                    ?: if (currState.defaultLang) "dub" else "sub"
                lang.equals("dub", ignoreCase = true)
            }
        }

        // ── WebView / iframe servers ─────────────────────────────────────────
        // Use the in-app player (MPV/Exo) whenever possible so captions + settings work.
        // Pure HTML embeds (Megaplay) only on phone; TV/Desktop auto-switch to a native source.
        val isUserPinned = userPinnedStreamServer.equals(serverName, ignoreCase = true) ||
            userPinnedStreamServer.equals(apiSource, ignoreCase = true)

        if (isMegaplay || meta?.playerType == com.r3ap3redit.anisurgex.data.models.PlayerType.WEBVIEW) {
            if (isMegaplay) {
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
                if (!coroutineContext.isActive || generation != streamLoadGeneration) return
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
                    )
                }
            }

            if (!coroutineContext.isActive || generation != streamLoadGeneration) return

            if (response == null) {
                println("[WatchVM] getVideoStream returned NULL or timed out (>10s) server=$serverName apiSource=$scrapeSource anilistId=$anilistId ep=$episodeNum")
                if (generation == streamLoadGeneration) {
                    _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null) }
                    maybeAutoFailoverAfterStreamMiss(serverName)
                }
                return
            }

            if (apiSource.equals("flix", ignoreCase = true)) {
                val subHas = response?.sub?.streams?.size ?: 0
                val dubHas = response?.dub?.streams?.size ?: 0
                val subMsg = response?.sub?.message
                val dubMsg = response?.dub?.message
                println("[WatchVM] flix response: subStreams=$subHas dubStreams=$dubHas subMsg=$subMsg dubMsg=$dubMsg")
            }

            var subStreams = response?.sub
            var dubStreams = response?.dub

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

            // Pick the right section based on sub/dub
            var streamSection = if (isDub) dubStreams else subStreams

            // If chosen language has no streams on this server, do not fall back to the opposite language
            // so auto-server failover can locate a server that actually provides the requested language.
            if (streamSection == null || streamSection.streams.isEmpty()) {
                println("[WatchVM] No streams for requested lang (isDub=$isDub) on server=$apiSource")
                // Also check if there are NO streams at all (both sub+dub empty = catalog miss for this episode)
                val bothEmpty = (subStreams == null || subStreams.streams.isEmpty()) &&
                    (dubStreams == null || dubStreams.streams.isEmpty())
                if (bothEmpty && generation == streamLoadGeneration) {
                    val baseId = serverName.lowercase().removeSuffix("-dub").removeSuffix(":dub")
                    _uiState.update { s ->
                        s.copy(noStreamServersThisEpisode = s.noStreamServersThisEpisode + setOf(baseId, "$baseId-dub"))
                    }
                }
                if (generation == streamLoadGeneration) {
                    _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null) }
                    maybeAutoFailoverAfterStreamMiss(serverName)
                }
                return
            }

            if (streamSection != null && streamSection.streams.isNotEmpty()) {
                // Deduplicate qualities: if same quality name appears, append language tag
                val rawQualities = streamSection.streams.mapNotNull { stream ->
                    val quality = stream.quality ?: "Auto"
                    val url = stream.url.ifBlank { null }
                    if (url != null) quality to url else null
                }

                // If the API only returned "auto" and the URL is a master .m3u8, fetch the
                // variant playlist to expose per-resolution choices (360p/720p/1080p etc.).
                // This covers aniko-sc/anikoto-m3 (mewstream backend) and any other aggregator
                // that passes through a multi-rendition HLS without per-quality stream entries.
                var qualities = rawQualities
                if (qualities.size == 1 && qualities.first().first.equals("auto", ignoreCase = true) &&
                    qualities.first().second.endsWith(".m3u8", ignoreCase = true)
                ) {
                    val masterUrl = qualities.first().second
                    val masterHeaders = streamSection.streams.first().headers?.asHttpHeaderMap()
                    val variants = infoService.fetchHlsVariantQualities(masterUrl, masterHeaders)
                    if (variants.isNotEmpty()) {
                        val masterStream = streamSection.streams.first()
                        // Keep Auto (master) + explicit ladder entries.
                        qualities = listOf("Auto" to masterUrl) + variants.filter {
                            !it.first.equals("Auto", ignoreCase = true)
                        }
                        // Also expand streamingData.sources so the player can resolve headers
                        // for each variant URL (needed by WatchScreen: streamHeaders lookup).
                        streamSection = com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData(
                            providerId = streamSection.providerId,
                            episodeId = streamSection.episodeId,
                            error = streamSection.error,
                            message = streamSection.message,
                            intro = streamSection.intro,
                            outro = streamSection.outro,
                            streams = buildList {
                                add(
                                    masterStream.copy(
                                        url = masterUrl,
                                        quality = "Auto",
                                    ),
                                )
                                variants.forEach { (label, url) ->
                                    if (!label.equals("Auto", ignoreCase = true)) {
                                        add(
                                            com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                                url = url,
                                                quality = label,
                                                headers = masterStream.headers,
                                                subtitles = masterStream.subtitles,
                                            ),
                                        )
                                    }
                                }
                            },
                        )
                        println(
                            "[WatchVM] expanded auto quality → variants: ${
                                qualities.joinToString { it.first }
                            }"
                        )
                    }
                }

                cachedStreamSection = streamSection
                val streamLang = if (streamSection === dubStreams) "dub" else "sub"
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
                val selectedSubUrl = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.defaultUrl(subtitles)

                // Prefer Aniskip when already loaded; else MegaPlay getSources / batch intro-outro.
                val skipIntro = currState.introSkip ?: streamSection.intro
                val skipOutro = currState.outroSkip ?: streamSection.outro
                val isFlixSource = apiSource.equals("flix", ignoreCase = true) ||
                    apiSource.startsWith("flix", ignoreCase = true)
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
                    intro = skipIntro,
                    outro = skipOutro,
                    embedUrl = embedBackupUrl,
                )

                if (generation != streamLoadGeneration) return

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
                    )
                }

                qualities.firstOrNull { it.first == defaultQuality }?.second?.let { streamUrl ->
                    viewModelScope.launch { infoService.prewarmStreamUrl(streamUrl) }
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
            } else {
                val subErr =
                    subStreams?.let { s -> if (s.error == true || !s.message.isNullOrBlank()) "sub(error=${s.error},msg=${s.message})" else null }
                val dubErr =
                    dubStreams?.let { s -> if (s.error == true || !s.message.isNullOrBlank()) "dub(error=${s.error},msg=${s.message})" else null }
                val errInfo = listOfNotNull(subErr, dubErr).joinToString(" ")
                val extra = if (errInfo.isNotBlank()) " $errInfo" else ""
                val subStreamCount = subStreams?.streams?.size ?: 0
                val dubStreamCount = dubStreams?.streams?.size ?: 0
                println("[WatchVM] NO STREAMS FOUND! subStreams=$subStreamCount dubStreams=$dubStreamCount server=$serverName apiSource=$apiSource anilistId=$anilistId ep=$episodeNum$extra")
                println("[WatchVM] RAW response: sub=${response?.sub} dub=${response?.dub}")
                DebugCaptureManager.log("WatchVM", "NO STREAMS server=$serverName apiSource=$apiSource anilistId=$anilistId ep=$episodeNum$extra", "warn")
                DebugCaptureManager.event("stream_empty", "server=$serverName apiSource=$apiSource anilistId=$anilistId ep=$episodeNum")
                if (generation == streamLoadGeneration) {
                    _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null, offlinePath = null) }
                    maybeAutoFailoverAfterStreamMiss(serverName)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            println("[WatchVM] loadVideoStream cancelled for server=$serverName")
            throw e
        } catch (e: Exception) {
            println("[WatchVM] loadVideoStream error for server=$serverName: ${e.message}")
            e.printStackTrace()
            DebugCaptureManager.log("WatchVM", "loadVideoStream error for server=$serverName: ${e.message}", "error")
            DebugCaptureManager.event("stream_error", "server=$serverName msg=${e.message}")
            if (generation == streamLoadGeneration) {
                _uiState.update { it.copy(isLoadingVideo = false, loadingMessage = null, offlinePath = null) }
                maybeAutoFailoverAfterStreamMiss(serverName)
            }
        }
    }

    /**
     * Parallel background probe for all servers on this episode (except current working one).
     * Adds servers with zero streams to [WatchUiState.noStreamServersThisEpisode] in parallel
     * so they disappear from the server picker almost instantly.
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
            val allServers = serverRepository.getFallbackPriority()
            val alreadyKnown = _uiState.value.noStreamServersThisEpisode
            val currentBase = skipServer.lowercase().removeSuffix("-dub").removeSuffix(":dub")
            val toProbe = allServers
                .map { it.lowercase().removeSuffix("-dub").removeSuffix(":dub") }
                .distinct()
                .filter { it != currentBase && it !in alreadyKnown }

            if (toProbe.isEmpty()) return@launch
            println("[WatchVM] Parallel background-probing ${toProbe.size} servers for anilistId=$anilistId ep=$episodeNumber")

            val semaphore = kotlinx.coroutines.sync.Semaphore(6)
            kotlinx.coroutines.coroutineScope {
                toProbe.map { server ->
                    async {
                        semaphore.withPermit {
                            if (!isActive || generation != streamLoadGeneration) return@withPermit
                            try {
                                val resp = infoService.getVideoStream(anilistId, episodeNumber, server)
                                val hasSub = resp?.sub?.streams?.isNotEmpty() == true
                                val hasDub = resp?.dub?.streams?.isNotEmpty() == true
                                if (!hasSub && !hasDub && generation == streamLoadGeneration) {
                                    _uiState.update { s ->
                                        s.copy(noStreamServersThisEpisode = s.noStreamServersThisEpisode + setOf(server, "$server-dub"))
                                    }
                                }
                            } catch (_: kotlinx.coroutines.CancellationException) {
                            } catch (e: Exception) {
                                println("[WatchVM] probe error server=$server: ${e.message}")
                                if (generation == streamLoadGeneration) {
                                    _uiState.update { s ->
                                        s.copy(noStreamServersThisEpisode = s.noStreamServersThisEpisode + setOf(server, "$server-dub"))
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
            println("[WatchVM] Parallel background-probe done, no-stream servers: ${_uiState.value.noStreamServersThisEpisode.size}")
        }
    }

    private fun maybeAutoFailoverAfterStreamMiss(failedServer: String) {
        val pos = lastPlaybackPositionSec.coerceAtLeast(_uiState.value.savedWatchPosition)
        failedAutoServersThisEpisode.add(failedServer.lowercase())
        if (failedServer.contains("flix", ignoreCase = true)) {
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
        val synonyms = details?.synonyms?.filter { it.isNotBlank() }.orEmpty()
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
            if (!coroutineContext.isActive || generation != streamLoadGeneration) return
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
            if (generation == streamLoadGeneration) {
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
        if (generation != streamLoadGeneration) return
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
                currentSubtitleUrl = subtitles.firstOrNull()?.url,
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
                    currentSubtitleUrl = if (!it.subtitlesDisabled) subtitles.firstOrNull()?.url else null,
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
            val defaultUrl = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.defaultUrl(subtitles)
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
        streamLoadGeneration++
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
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(server)
        }
    }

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
    }

    fun setSpeed(speed: Double) {
        _uiState.update { it.copy(playbackSpeed = speed, isBoostSpeedActive = false) }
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
        hasSessionUtilityOverride = true
        _uiState.update { it.copy(playerUtilities = settings.sanitized()) }
    }

    fun setSleepTimer(minutes: Int?) {
        _uiState.update {
            it.copy(
                sleepTimerMinutes = minutes,
                sleepTimerDeadlineMs = minutes?.let { value ->
                    kotlinx.datetime.Clock.System.now().toEpochMilliseconds() + value * 60_000L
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
        userPinnedStreamServer = server.lowercase()
        loadJob?.cancel()
        streamLoadGeneration++
        cachedStreamSection = null
        _uiState.update {
            it.copy(
                currentServer = server,
                showSettingsOverlay = false,
                isLoadingVideo = true,
                loadingMessage = "Fetching streaming URL...",
                streamingData = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(server)
        }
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

        val langServers = state.servers.filter { inLangBucket(it.id, normalized) }
        if (langServers.isEmpty()) return

        val resumePosition = lastPlaybackPositionSec.coerceAtLeast(state.savedWatchPosition)
        val keepCurrent = langServers.any { it.id.equals(state.currentServer, ignoreCase = true) }
        val nextServer = if (keepCurrent) {
            state.currentServer
        } else {
            langServers.firstOrNull()?.id ?: return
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
        val targetAudioLang = state.targetLang
            ?: if (com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(serverId)) "dub" else if (state.defaultLang) "dub" else "sub"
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
        val resolvedTargetAudioLang = normalizeWatchLang(
            targetAudioLang ?: state.targetLang
            ?: if (com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId(newServer)) "dub" else null,
            preferenceIfUnset,
        )
        userPinnedStreamServer = newServer.lowercase()
        loadJob?.cancel()
        streamLoadGeneration++
        cachedStreamSection = null
        _uiState.update {
            it.copy(
                savedWatchPosition = position,
                targetLang = resolvedTargetAudioLang,
                targetSubtitleLang = targetSubtitleLang,
                targetSubtitleLangCode = targetSubtitleLangCode,
                showSettingsOverlay = false,
                isLoadingVideo = true,
                loadingMessage = "Fetching streaming URL...",
                streamingData = null,
                embedUrl = null,
                availableQualities = emptyList(),
                availableSubtitles = emptyList(),
                currentSubtitleUrl = null,
                subtitlesDisabled = false,
                currentFontsDir = null
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(newServer)
        }
    }

    /**
     * Auto failover after playback fails to start or stalls.
     * Advances to the next **server/source** (not quality labels — Anikage lists duplicate
     * "VidPlay-1 auto (KOTO)" entries that only thrash the UI).
     *
     * Mid-episode rebuffer (seek / low network) must NOT thrash mirrors — WatchScreen's
     * watchdog blocks those paths. Load failures (no stream URL) always continue here.
     */
    fun tryNextServerAfterPlaybackFailure(position: Double, forceFailover: Boolean = false) {
        val state = _uiState.value
        if (state.offlinePath != null) return

        // Safety net for stall callers only: stream already loaded + real mid-play position.
        // Load failures set isLoadingVideo=true / clear streamingData before calling us — allow those.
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
                    // Keep playing current mirror; do not show thrashing failover pill.
                    serverFailoverStatus = null,
                )
            }
            return
        }

        val episodeKey = "${state.animeId}:${state.currentEpisodeNumber}"
        if (autoServerEpisodeKey != episodeKey) {
            autoServerEpisodeKey = episodeKey
            failedAutoServersThisEpisode = linkedSetOf()
            serverProbeJob?.cancel()
            serverProbeJob = null
            _uiState.update { it.copy(noStreamServersThisEpisode = emptySet()) }
        }

        val current = state.currentServer.lowercase().takeIf { it.isNotBlank() }
        if (current != null) {
            // Mark this selectable id and every sibling for the same scrape source
            // (anikage + anikage-dub) so we never thrash between sub/dub of a dead source.
            markServerAndSourceFailed(current)
            if (current.contains("flix")) {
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

        fun supportsServerLang(serverId: String, wantLang: String): Boolean {
            val info = serverRepository.getServerById(serverId) ?: return false
            return when (wantLang) {
                "dub" -> info.supportsDub
                "sub" -> info.supportsSub
                else -> true
            }
        }

        fun scrapeKey(serverId: String): String {
            val base = serverId.lowercase()
                .removeSuffix("-dub")
                .removeSuffix(":dub")
            return serverRepository.getServerById(serverId)?.let { s ->
                // Prefer API source if model has it; else base id
                s.id.lowercase().removeSuffix("-dub").removeSuffix(":dub")
            } ?: base
        }

        val failedSources = failedAutoServersThisEpisode.map { scrapeKey(it) }.toSet()

        val next = serverRepository.getFallbackPriority()
            .asSequence()
            .map { it.lowercase() }
            .filter { it.isNotBlank() && it !in failedAutoServersThisEpisode }
            .filter { scrapeKey(it) !in failedSources }
            .filter { supportsServerLang(it, lang) }
            .firstOrNull()

        val currentLabel = current?.let { serverRepository.getServerById(it)?.label ?: it.uppercase() } ?: "Server"
        val nextLabel = next?.let { serverRepository.getServerById(it)?.label ?: it.uppercase() } ?: ""

        if (next == null) {
            _uiState.update {
                it.copy(
                    serverFailoverStatus = ServerFailoverStatus(
                        failedServer = currentLabel,
                        nextServer = "",
                        isAutoSwitching = false,
                        message = "All servers failed for this episode",
                    )
                )
            }
            return
        }

        println("[WatchVM] auto-server try next=$next after fail current=$current tried=$failedAutoServersThisEpisode")
        userPinnedStreamServer = null
        loadJob?.cancel()
        streamLoadGeneration++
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
                serverFailoverStatus = ServerFailoverStatus(
                    failedServer = currentLabel,
                    nextServer = nextLabel,
                    isAutoSwitching = true,
                    message = "$currentLabel → $nextLabel",
                ),
            )
        }
        loadJob = viewModelScope.launch {
            loadVideoStream(next)
        }
    }

    /** Mark selectable id and all dub/sub siblings so failover advances to a new source. */
    private fun markServerAndSourceFailed(serverId: String) {
        val id = serverId.lowercase()
        failedAutoServersThisEpisode.add(id)
        val base = id.removeSuffix("-dub").removeSuffix(":dub")
        failedAutoServersThisEpisode.add(base)
        failedAutoServersThisEpisode.add("$base-dub")
        // Any priority entries that share this scrape base
        serverRepository.getFallbackPriority().forEach { candidate ->
            val c = candidate.lowercase()
            val cBase = c.removeSuffix("-dub").removeSuffix(":dub")
            if (cBase == base) failedAutoServersThisEpisode.add(c)
        }
    }

    fun onPlaybackStarted(serverName: String) {
        // Real frames — clear fail list. Flash Connected only after a real failover, not first try.
        failedAutoServersThisEpisode.clear()
        val label = serverRepository.getServerById(serverName)?.label
            ?: serverName.takeIf { it.isNotBlank() }?.uppercase()
            ?: ""
        _uiState.update { state ->
            val prev = state.serverFailoverStatus ?: return@update state
            val cameFromFailover = prev.failedServer.isNotBlank() ||
                prev.message.contains("failed", ignoreCase = true) ||
                prev.message.contains("switching", ignoreCase = true) ||
                prev.message.contains("trying", ignoreCase = true) ||
                prev.message.contains("Opening", ignoreCase = true)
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
        _uiState.update { it.copy(serverFailoverStatus = null) }
    }

    /** Reset auto-server try list when episode changes successfully. */
    fun clearAutoServerFailures() {
        failedAutoServersThisEpisode.clear()
        autoServerEpisodeKey = ""
    }

    /**
     * Get the list of available server IDs for UI display
     */
    fun getAvailableServers(): List<ServerInfo> {
        return serverRepository.getAvailableServers()
    }

    /**
     * Get server info by ID
     */
    fun getServerInfo(serverId: String): ServerInfo? {
        return serverRepository.getSelectableServerInfo(serverId)
            ?: serverRepository.getServerById(serverId)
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
        lastPlaybackSurfaceChangeMs = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    /**
     * Auto-next / natural EOF only — ignores mpv end-of-file from failed streams (Suzu token expiry, etc.).
     */
    fun tryAutoAdvanceToNextEpisode(
        positionSec: Double,
        durationSec: Double,
        peakPositionSec: Double = positionSec,
        lastUserSeekAtMs: Long = 0L,
    ): Boolean {
        if (!_uiState.value.autoNext) return false
        if (_uiState.value.offlinePath != null) return false
        val now = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
        if (now - lastPlaybackSurfaceChangeMs < 12_000L) return false
        if (isWithinUserSeekCooldown(lastUserSeekAtMs, now)) return false
        if (!watchedEnoughForAutoNext(positionSec, durationSec, peakPositionSec)) return false
        if (now - lastAutoEpisodeAdvanceMs < 8_000) return false
        val nextEp = _uiState.value.episodeData?.episodes
            ?.filter { it.number > _uiState.value.currentEpisodeNumber }
            ?.minByOrNull { it.number }
            ?: return false
        lastAutoEpisodeAdvanceMs = now
        println("[WatchVM] auto-advance ep ${_uiState.value.currentEpisodeNumber} → ${nextEp.number} (pos=$positionSec dur=$durationSec)")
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

        loadJob?.cancel()
        streamLoadGeneration++

        if (episodeNumber != _uiState.value.currentEpisodeNumber) {
            lastKnownDurationSec = 0.0
            lastPlaybackPositionSec = 0.0
            lastSavedProgressKey = null
        }
        cachedStreamSection = null
        _uiState.update {
            it.copy(
                currentEpisodeNumber = episodeNumber,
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
            )
        }
        loadJob = viewModelScope.launch {
            fetchEpisodeData(episodeNumber)
        }
    }

    fun saveProgress(currentTime: Double, duration: Double, language: String = "sub") {
        val currState = _uiState.value
        // Standalone extension use has no main app history (only internal extension caches)
        if (!currState.standaloneExtensionTitle.isNullOrBlank()) return

        val episodeId = "ep-${currState.currentEpisodeNumber}"
        val animeId = currState.episodeData?.anime?.animeId?.takeIf { it.isNotBlank() }
            ?: currentAnimeId
        val server = currState.currentServer.ifBlank { userPinnedStreamServer.orEmpty() }.ifBlank { "suzu" }
        val effectiveDuration = when {
            duration > 0 -> duration.also { lastKnownDurationSec = it }
            lastKnownDurationSec > 0 -> lastKnownDurationSec
            currentTime >= 5.0 -> (currentTime + 120.0).also { lastKnownDurationSec = it }
            else -> return
        }

        if (animeId.isBlank() || currentTime < 5.0) return

        lastPlaybackPositionSec = currentTime
        lastPlaybackLanguage = language

        val progressKey = "$animeId|$episodeId|${currentTime.toInt()}"
        if (progressKey == lastSavedProgressKey) return
        lastSavedProgressKey = progressKey

        // Always persist locally so resume position is available for offline playback
        com.r3ap3redit.anisurgex.data.services.LocalProgressStore.save(
            animeId = animeId,
            episodeId = episodeId,
            currentTime = currentTime,
            duration = effectiveDuration,
            server = server,
            language = language,
        )

        if (currState.offlinePath != null) {
            println("[WatchVM] saveProgress local-only (offline) anime=$animeId ep=$episodeId time=${currentTime.toInt()} dur=${effectiveDuration.toInt()}")
            return
        }

        println("[WatchVM] saveProgress queued anime=$animeId ep=$episodeId time=${currentTime.toInt()} dur=${effectiveDuration.toInt()} server=$server lang=$language")

        viewModelScope.launch {
            val result = infoService.saveProgress(
                animeId = animeId,
                anilistId = currState.episodeData?.anime?.anilistId ?: currState.episodeData?.anilistId,
                malId = currState.episodeData?.anime?.malId ?: currState.episodeData?.malId,
                episodeId = episodeId,
                currentTime = currentTime,
                duration = effectiveDuration,
                server = server,
                language = language,
            )
            println("[WatchVM] saveProgress server done anime=$animeId ep=$episodeId time=${currentTime.toInt()} ok=${result != null}")
            // Server sync succeeded — remove from local pending (keeps it clean)
            if (result != null) {
                com.r3ap3redit.anisurgex.data.services.LocalProgressStore.remove(animeId, episodeId)
            }
            val reward = result?.reward
            if (reward?.granted == true && reward.amount > 0) {
                _uiState.update {
                    it.copy(berriesToast = "+${reward.amount} Berries — episode complete")
                }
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

    fun dismissReportSnackbar() {
        _uiState.update { it.copy(reportSnackbar = null) }
    }

    /** Call when leaving the player so continue-watching is updated even if playback paused. */
    fun flushWatchProgress(position: Double, duration: Double, language: String = "sub") {
        lastSavedProgressKey = null
        saveProgress(position, duration, language)
    }

    fun flushLatestWatchProgress() {
        if (lastPlaybackPositionSec < 5.0) return
        val duration = lastKnownDurationSec.takeIf { it > 0 }
            ?: (lastPlaybackPositionSec + 120.0)
        flushWatchProgress(lastPlaybackPositionSec, duration, lastPlaybackLanguage)
    }

    /**
     * Called when an episode finishes playing (watched to completion).
     * Syncs progress to MAL/AniList if connected, and grants watch XP.
     */
    fun markEpisodeWatched(anilistId: Int?, malId: Int?, totalEpisodes: Int?) {
        val episodeNumber = _uiState.value.currentEpisodeNumber
        if (_uiState.value.didMarkWatched) return // prevent double-sync
        _uiState.update { it.copy(didMarkWatched = true) }

        val episodeId = "ep-$episodeNumber"
        val animeId = currentAnimeId
        val effectiveDuration = lastKnownDurationSec.takeIf { it > 0 }
            ?: (lastPlaybackPositionSec + 120.0)

        // Grant watch XP and trigger level-up overlay if the user leveled up
        levelService?.let { lvl ->
            viewModelScope.launch {
                lvl.grantWatchXp(episodeId, animeId, effectiveDuration).fold(
                    onSuccess = { resp ->
                        if (resp.didLevelUp && resp.level > 0) {
                            LevelUpTrigger.fire(resp.level)
                        }
                    },
                    onFailure = { /* XP grant failure is non-critical; don't disturb playback */ },
                )
            }
        }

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
