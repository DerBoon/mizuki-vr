package com.r3ap3redit.anisurgex.screens.info

import com.r3ap3redit.anisurgex.utils.formatFloat
import com.r3ap3redit.anisurgex.utils.rememberDownloadDirectoryPicker
import com.r3ap3redit.anisurgex.utils.urlHost
import com.r3ap3redit.anisurgex.utils.urlSchemeHost
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.PlayerType
import com.r3ap3redit.anisurgex.data.models.BatchScrapeResponse
import com.r3ap3redit.anisurgex.data.models.expandForSelection
import com.r3ap3redit.anisurgex.data.models.excludingHidden
import com.r3ap3redit.anisurgex.data.models.hidesServer
import com.r3ap3redit.anisurgex.data.models.orderSelectableServerIds
import com.r3ap3redit.anisurgex.data.repository.ServerRepository
import com.r3ap3redit.anisurgex.data.services.InfoService
import com.r3ap3redit.anisurgex.data.services.StorageService
import com.r3ap3redit.anisurgex.data.models.asHttpHeaderMap
import com.r3ap3redit.anisurgex.extensions.preferredDownloadQualityIndex as extensionPreferredDownloadQualityIndex
import com.r3ap3redit.anisurgex.extensions.resolvedForDownload
import io.ktor.client.statement.bodyAsText
import io.ktor.client.request.get
import io.ktor.client.request.header
import com.r3ap3redit.anisurgex.i18n.LocalAppStrings
import com.r3ap3redit.anisurgex.platform.PlatformName
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.utils.DownloadManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadEpisodeDialog(
    animeId: String,
    episodeId: String,
    episodeNumber: Int,
    anilistId: Int,
    estimatedDurationSeconds: Long,
    episodeDisplayTitle: String,
    coverImage: String?,
    infoService: InfoService,
    serverRepository: ServerRepository,
    isSeasonBatch: Boolean = false,
    batchEpisodeCount: Int = 1,
    onDismiss: () -> Unit,
    onStartDownload: (
        server: String,
        subtitleLabels: List<String>,
        audioLang: String?,
        downloadFonts: Boolean,
        headers: Map<String, String>?,
        m3u8Url: String?,
        preferBatchDub: Boolean,
        subtitleTracks: List<Pair<String, String>>,
    ) -> Unit
) {
    val strings = LocalAppStrings.current

    // ---- Step 0: Sub or Dub ----
    var selectedSubDub by remember { mutableStateOf<String?>("sub") }

    // ---- Step 1: Server ----
    var selectedServer by remember { mutableStateOf("") }

    // ---- Step 2: Quality ----
    var selectedQualityIndex by remember { mutableIntStateOf(0) }

    // ---- Step 3: Subtitle languages (multi-select) ----
    var selectedSubtitleLabels by remember { mutableStateOf<Set<String>>(emptySet()) }

    /** HLS audio track code after playlist parse (e.g. jpn); unrelated to batch_scrape sub/dub. */
    var selectedAudioLang by remember { mutableStateOf<String?>(null) }

    val serverListState = rememberLazyListState()
    val subListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var availableSubtitles by remember { mutableStateOf<List<String>>(emptyList()) }
    var batchStreamSection by remember {
        mutableStateOf<com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData?>(null)
    }
    var availableAudioTracks by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var availableQualities by remember { mutableStateOf<List<Triple<String, String, Map<String, String>>>>(emptyList()) } // Triple(label, url, headers)
    val selectedM3u8 by remember(availableQualities, selectedQualityIndex) {
        derivedStateOf { availableQualities.getOrElse(selectedQualityIndex) { availableQualities.firstOrNull() }?.second }
    }
    val selectedQualityHeaders by remember(availableQualities, selectedQualityIndex) {
        derivedStateOf { availableQualities.getOrElse(selectedQualityIndex) { availableQualities.firstOrNull() }?.third }
    }
    var isLoadingSubs by remember { mutableStateOf(false) }
    var estimatedSizeBytes by remember { mutableStateOf(0L) }
    var currentHeaders by remember { mutableStateOf<Map<String, String>?>(null) }
    var shouldRequestNotificationPermission by remember { mutableStateOf(false) }
    var shouldRequestStoragePermission by remember { mutableStateOf(false) }
    var pendingDownloadParams by remember { mutableStateOf<Pair<String, Map<String, String>?>?>(null) }
    var freeStorageBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        freeStorageBytes = runCatching { StorageService().getStorageInfo().freeSpace }.getOrDefault(0L)
    }


    val settingsStore = com.r3ap3redit.anisurgex.AppComponent.settingsStore

    fun selectedSubtitleTracksForDownload(): List<Pair<String, String>> {
        val all = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.fromStreamSection(batchStreamSection)
        val labels = selectedSubtitleLabels
        return all.mapNotNull { sub ->
            val url = sub.url?.trim().orEmpty()
            if (url.isBlank()) return@mapNotNull null
            val label = (sub.title ?: sub.resolvedLang)?.trim().orEmpty().ifBlank { "Default" }
            if (labels.isNotEmpty() && labels.none { it.equals(label, ignoreCase = true) }) {
                return@mapNotNull null
            }
            url to label
        }
    }

    val launchDirectoryPicker = rememberDownloadDirectoryPicker { path ->
        if (path == null) {
            pendingDownloadParams = null
            return@rememberDownloadDirectoryPicker
        }
        com.r3ap3redit.anisurgex.platform.persistFolderPermission(path)
        scope.launch {
            settingsStore.setDownloadPath(path)
            // After picker, continue with any pending download
            pendingDownloadParams?.let { _ ->
                if (!com.r3ap3redit.anisurgex.utils.hasStoragePermission()) {
                    shouldRequestStoragePermission = true
                } else if (!com.r3ap3redit.anisurgex.utils.hasNotificationPermission()) {
                    shouldRequestNotificationPermission = true
                } else {
                    onStartDownload(
                        selectedServer,
                        selectedSubtitleLabels.toList(),
                        selectedAudioLang,
                        true,
                        selectedQualityHeaders,
                        if (isSeasonBatch) null else selectedM3u8,
                        selectedSubDub == "dub",
                        selectedSubtitleTracksForDownload(),
                    )
                    pendingDownloadParams = null
                }
            }
        }
    }

    val downloadPath by settingsStore.downloadPathFlow.collectAsState("")
    val fixedAndroidDownloadPath = PlatformName == "Android"
    val isPathValid = remember(downloadPath) {
        if (fixedAndroidDownloadPath || downloadPath.isBlank()) true
        else com.r3ap3redit.anisurgex.platform.isFolderWritable(downloadPath)
    }

    val downloadTasks by com.r3ap3redit.anisurgex.utils.DownloadManager.tasks.collectAsState()
    val currentTask = downloadTasks.find { it.animeId == animeId && it.episodeNumber == episodeNumber }

    val mp4QualityOptions = remember(availableQualities) {
        availableQualities
            .filter { isDirectProgressiveMp4Url(it.second) }
            .sortedByDescending { (label, _, _) ->
                Regex("(\\d{3,4})").find(label)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            }
    }

    val selectedServerUsesMainDownloadButton = selectedServer.equals("anikage", ignoreCase = true)

    /** AllAnime-style catalogs are MP4-only; mixed providers (e.g. Anikage) keep the shared download button. */
    val showDirectMp4Picker = remember(selectedServerUsesMainDownloadButton, availableQualities, mp4QualityOptions) {
        if (selectedServerUsesMainDownloadButton) return@remember false
        mp4QualityOptions.isNotEmpty() &&
                availableQualities.all { isDirectProgressiveMp4Url(it.second) }
    }
    val selectedQualityIsDash = remember(availableQualities, selectedQualityIndex) {
        availableQualities.getOrNull(selectedQualityIndex)?.second?.let { isDashManifestUrl(it) } == true
    }

    val catalogServers = serverRepository.servers.collectAsState()
    val hiddenServerIds = serverRepository.hiddenServerIds.collectAsState()
    val serverPriority = serverRepository.userPriority.collectAsState()
    val allSelectableServers = remember(catalogServers.value, hiddenServerIds.value, serverPriority.value) {
        val catalog = catalogServers.value
        val orderedIds = orderSelectableServerIds(
            catalog = catalog,
            savedPriority = serverPriority.value,
            defaultBaseOrder = ServerRepository.DEFAULT_STREAM_SOURCE_ORDER,
        )
        catalog
            .expandForSelection()
            .sortedBy { server -> orderedIds.indexOf(server.id).let { if (it < 0) Int.MAX_VALUE else it } }
            .excludingHidden(hiddenServerIds.value)
            .filterNot { it.id.equals("animepahe", ignoreCase = true) }
            .filterNot { it.playerType == PlayerType.WEBVIEW }
    }

    // Filter servers by the chosen sub/dub type
    val selectableServers = remember(allSelectableServers, selectedSubDub) {
        val choice = selectedSubDub ?: return@remember allSelectableServers
        allSelectableServers.filter { server ->
            when (choice) {
                "sub" -> server.type == "sub" || server.type == "sub_dub"
                "dub" -> server.type == "dub" || server.type == "sub_dub"
                else -> true
            }
        }
    }

    // When sub/dub changes: reset API data and auto-pick first matching server (atomic to avoid race)
    LaunchedEffect(selectedSubDub) {
        if (selectedSubDub != null) {
            availableQualities = emptyList()
            availableSubtitles = emptyList()
            availableAudioTracks = emptyList()
            estimatedSizeBytes = 0L
            selectedQualityIndex = 0
            selectedSubtitleLabels = emptySet()
            selectedAudioLang = null
            selectedServer = if (selectableServers.isNotEmpty()) {
                if (isSeasonBatch) {
                    selectableServers.firstOrNull { it.id.equals("anitaku-1", ignoreCase = true) }?.id
                        ?: selectableServers.firstOrNull { it.id.equals("anitaku", ignoreCase = true) }?.id
                        ?: selectableServers.firstOrNull { it.id.equals("anikage", ignoreCase = true) }?.id
                        ?: selectableServers.first().id
                } else {
                    selectableServers.first().id
                }
            } else {
                ""
            }
        }
    }

    // Fallback: if servers loaded late (after sub/dub was picked), auto-pick first server
    LaunchedEffect(selectableServers, selectedSubDub) {
        if (selectedSubDub != null && selectedServer.isBlank() && selectableServers.isNotEmpty()) {
            selectedServer = if (isSeasonBatch) {
                selectableServers.firstOrNull { it.id.equals("anitaku-1", ignoreCase = true) }?.id
                    ?: selectableServers.firstOrNull { it.id.equals("anitaku", ignoreCase = true) }?.id
                    ?: selectableServers.firstOrNull { it.id.equals("anikage", ignoreCase = true) }?.id
                    ?: selectableServers.first().id
            } else {
                selectableServers.first().id
            }
            println("[DownloadDialog] fallback: picked server=$selectedServer after servers loaded")
        }
    }

    // Fetch stream data when both sub/dub AND server are selected
    LaunchedEffect(selectedServer, selectedSubDub) {
        val server = selectedServer
        val choice = selectedSubDub
        if (server.isBlank() || choice == null) return@LaunchedEffect

        isLoadingSubs = true
        estimatedSizeBytes = 0L
        availableQualities = emptyList()
        selectedQualityIndex = 0
        try {
            if (com.r3ap3redit.anisurgex.extensions.parseExtensionServerId(server) != null) {
                val details = infoService.getAnimeDetails(animeId)
                val titles = buildList {
                    details?.title?.english?.takeIf { it.isNotBlank() }?.let(::add)
                    details?.title?.romaji?.takeIf { it.isNotBlank() }?.let(::add)
                    details?.title?.native?.takeIf { it.isNotBlank() }?.let(::add)
                    details?.synonyms.orEmpty().filter { it.isNotBlank() }.let(::addAll)
                }
                val result = com.r3ap3redit.anisurgex.AppComponent.extensionManager.resolveStreamForEpisode(
                    animeId = animeId,
                    titles = titles.ifEmpty { listOf(animeId) },
                    synonyms = details?.synonyms.orEmpty().filter { it.isNotBlank() },
                    episodeNumber = episodeNumber,
                    serverId = server,
                )
                val qualities = result.videos.map { video ->
                    val resolved = video.resolvedForDownload()
                    Triple(resolved.quality, resolved.url, resolved.headers)
                }
                availableQualities = qualities
                selectedQualityIndex = extensionPreferredDownloadQualityIndex(qualities)
                availableSubtitles = result.videos.flatMap { it.subtitles }
                    .map { it.label }
                    .distinct()
                selectedSubtitleLabels = availableSubtitles.toSet()
                estimatedSizeBytes = 0L
                return@LaunchedEffect
            }
            val legacyDub = server.endsWith("-dub", ignoreCase = true)
            val apiSource = if (legacyDub) server.dropLast(4) else server
            val meta = serverRepository.getServerById(server)
                ?: serverRepository.getServerById(apiSource)
            // Determine dub section usage from the sub/dub choice AND server metadata
            val useDubSection = when {
                choice == "dub" -> true
                choice == "sub" -> false
                legacyDub -> true
                meta?.type == "dub" -> true
                meta?.type == "sub" -> false
                else -> false
            }
            val response = infoService.getVideoStream(anilistId, episodeNumber, apiSource)
            var streamSection = if (useDubSection) response?.dub else response?.sub
            batchStreamSection = streamSection

            // 2. Extract available qualities from streams
            val streams = streamSection?.streams ?: emptyList()
            var qualities = emptyList<Triple<String, String, Map<String, String>>>()

            // Modern Suzu returns direct ninstream HLS with required senshi.live
            // headers from batch_scrape. Keep those streams unless the API gives
            // no playable choices, then try the old embed refresh fallback.
            if (apiSource.equals("suzu", ignoreCase = true) && streams.isEmpty()) {
                val embedUrl = streamSection?.episodeId
                if (!embedUrl.isNullOrBlank() && embedUrl.startsWith("http", ignoreCase = true)) {
                    val embedStreams = infoService.fetchSuzuEmbedStreams(embedUrl)
                    if (embedStreams != null && embedStreams.isNotEmpty()) {
                        val referer = try {
                            val schemeHost = urlSchemeHost(embedUrl)
                            "${schemeHost}"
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
                        val targetStreams = if (useDubSection) {
                            freshStreams.filter { it.quality.equals("Dub", ignoreCase = true) }
                        } else {
                            freshStreams.filter { !it.quality.equals("Dub", ignoreCase = true) }
                        }
                        if (targetStreams.isNotEmpty()) {
                            qualities = targetStreams.map { stream ->
                                Triple(stream.quality ?: "Auto", stream.url, stream.headers.asHttpHeaderMap())
                            }
                        }
                    }
                }
            }

            if (qualities.isEmpty()) {
                qualities = streams.map { stream ->
                    Triple(stream.quality ?: "Auto", stream.url, stream.headers.asHttpHeaderMap())
                }
            }

            // If the API only returned "auto" and the URL is a master .m3u8, fetch the
            // variant playlist to expose per-resolution choices (360p/720p/1080p etc.).
            // This covers aniko-sc/anikoto-m3 (mewstream backend) and any other aggregator
            // that passes through a multi-rendition HLS without per-quality stream entries.
            if (qualities.size == 1 && qualities.first().first.equals("auto", ignoreCase = true) &&
                qualities.first().second.endsWith(".m3u8", ignoreCase = true)
            ) {
                val variants = infoService.fetchHlsVariantQualities(
                    qualities.first().second,
                    qualities.first().third
                )
                if (variants.isNotEmpty()) {
                    // Inherit the same headers from the master playlist request
                    val masterHeaders = qualities.first().third
                    qualities = variants.map { (label, url) ->
                        Triple(label, url, masterHeaders)
                    }
                    println("[DownloadDialog] expanded auto quality → variants: ${qualities.joinToString { it.first }}")
                }
            }
            availableQualities = qualities
            selectedQualityIndex = preferredDownloadQualityIndex(qualities)
            val subLabels = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.fromStreamSection(streamSection)
                .mapNotNull { it.title ?: it.resolvedLang }
                .filter { isLikelyLanguageLabel(it) }
                .distinct()
            availableSubtitles = subLabels
            if (selectedSubtitleLabels.isEmpty() || selectedSubtitleLabels.none { it in availableSubtitles }) {
                selectedSubtitleLabels = when {
                    "English" in availableSubtitles -> setOf("English")
                    subLabels.isNotEmpty() -> setOf(subLabels.first())
                    else -> emptySet()
                }
            }
            println("[DownloadDialog] subDub=$choice server=$server qualities=${qualities.size} streams=${streams.size} subs=${subLabels.size}")
        } catch (e: Exception) {
            println("[DownloadDialog] Failed to fetch for $server: ${e.message}")
            e.printStackTrace()
        } finally {
            isLoadingSubs = false
        }
    }

    LaunchedEffect(batchStreamSection, availableQualities, selectedQualityIndex) {
        val section = batchStreamSection ?: return@LaunchedEffect
        val subLabels = com.r3ap3redit.anisurgex.utils.BatchSubtitleExtract.fromStreamSection(section)
            .mapNotNull { it.title ?: it.resolvedLang }
            .filter { isLikelyLanguageLabel(it) }
            .distinct()
        availableSubtitles = subLabels
        if (selectedSubtitleLabels.isEmpty() || selectedSubtitleLabels.none { it in availableSubtitles }) {
            selectedSubtitleLabels = when {
                "English" in availableSubtitles -> setOf("English")
                subLabels.isNotEmpty() -> setOf(subLabels.first())
                else -> emptySet()
            }
        }
        println("[DownloadDialog] server=$selectedServer subs=${subLabels.size}")
    }

    LaunchedEffect(availableQualities, selectedQualityIndex, estimatedDurationSeconds, showDirectMp4Picker) {
        if (availableQualities.isEmpty()) {
            estimatedSizeBytes = 0L
            availableAudioTracks = emptyList()
            currentHeaders = null
            return@LaunchedEffect
        }
        if (showDirectMp4Picker) {
            estimatedSizeBytes = 0L
            availableAudioTracks = emptyList()
            return@LaunchedEffect
        }
        val idxForEstimate = selectedQualityIndex.coerceIn(0, availableQualities.lastIndex)
        if (isDashManifestUrl(availableQualities[idxForEstimate].second)) {
            estimatedSizeBytes = 0L
            availableAudioTracks = emptyList()
            return@LaunchedEffect
        }
        val idx = selectedQualityIndex.coerceIn(0, availableQualities.lastIndex)
        if (idx != selectedQualityIndex) {
            selectedQualityIndex = idx
        }
        val selectedStream = availableQualities[idx]
        val m3u8Url = selectedStream.second
        val streamHeaders = selectedStream.third
        currentHeaders = streamHeaders
        try {
            val fetchedMaster = com.r3ap3redit.anisurgex.AppComponent.httpClient.get(m3u8Url) {
                streamHeaders.forEach { (k, v) -> header(k, v) }
            }.bodyAsText()
            val masterContent = com.r3ap3redit.anisurgex.utils.HlsPngTsStrip.flixMaskedPlaylistToPlain(fetchedMaster)
                ?: fetchedMaster
            val tracks = mutableListOf<Pair<String, String>>()
            var maxBandwidth = 0L

            masterContent.lines().forEach { line ->
                if (line.startsWith("#EXT-X-MEDIA:TYPE=AUDIO")) {
                    val lang = Regex("LANGUAGE=\"([^\"]+)\"").find(line)?.groupValues?.get(1) ?: "unknown"
                    val name = Regex("NAME=\"([^\"]+)\"").find(line)?.groupValues?.get(1) ?: lang
                    tracks.add(lang to name)
                }
                if (line.startsWith("#EXT-X-STREAM-INF:")) {
                    val bwMatch = Regex("BANDWIDTH=(\\d+)").find(line)
                    val bw = bwMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                    if (bw > maxBandwidth) maxBandwidth = bw
                }
            }

            val adjustedBps = if (maxBandwidth > 0 && maxBandwidth < 100000) maxBandwidth * 1000 else maxBandwidth
            estimatedSizeBytes = if (adjustedBps > 0) {
                (adjustedBps / 8) * estimatedDurationSeconds
            } else 0L

            availableAudioTracks = tracks.distinctBy { it.first }

            if (availableAudioTracks.isNotEmpty()) {
                if (selectedAudioLang == null || availableAudioTracks.none { it.first == selectedAudioLang }) {
                    val preferredLanguages = if (selectedSubDub == "dub") setOf("eng", "en") else setOf("jpn", "ja")
                    selectedAudioLang = availableAudioTracks.find { it.first in preferredLanguages }?.first
                        ?: availableAudioTracks.first().first
                }
            }
        } catch (_: Exception) {
            estimatedSizeBytes = 0L
            availableAudioTracks = emptyList()
        }
    }

    LaunchedEffect(currentTask) {
        if (currentTask != null && !currentTask.isPaused &&
            currentTask.status != "Finished" && !currentTask.status.startsWith("Failed") &&
            !com.r3ap3redit.anisurgex.utils.hasNotificationPermission()
        ) {
            shouldRequestNotificationPermission = true
        }
    }

    if (shouldRequestStoragePermission) {
        com.r3ap3redit.anisurgex.utils.RequestStoragePermission { storageGranted ->
            shouldRequestStoragePermission = false
            println("[DownloadDialog] storage permission result: granted=$storageGranted")
            if (storageGranted) {
                // Storage granted, now request notification permission
                shouldRequestNotificationPermission = true
            } else {
                // Storage not granted, can't download
                println("[DownloadDialog] storage permission denied")
            }
        }
    }

    if (shouldRequestNotificationPermission) {
        com.r3ap3redit.anisurgex.utils.RequestNotificationPermission { granted ->
            shouldRequestNotificationPermission = false
            println("[DownloadDialog] notification permission result: granted=$granted")
            // Proceed with download regardless of notification permission
            pendingDownloadParams?.let { (server, headers) ->
                onStartDownload(
                    server,
                    selectedSubtitleLabels.toList(),
                    selectedAudioLang,
                    true,
                    headers,
                    selectedM3u8,
                    selectedSubDub == "dub",
                    selectedSubtitleTracksForDownload(),
                )
                pendingDownloadParams = null
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectedDownloadHeaders = currentHeaders ?: selectedQualityHeaders
    val canDownload = selectedSubDub != null &&
            selectedServer.isNotBlank() &&
            !isLoadingSubs &&
            isPathValid &&
            (isSeasonBatch || !selectedM3u8.isNullOrBlank()) &&
            !selectedQualityIsDash

    fun startDownloadFlow() {
        println("[DownloadDialog] start subDub=$selectedSubDub server=$selectedServer canDownload=$canDownload")
        val task = currentTask
        if (task != null && task.status.startsWith("Failed")) {
            // Clear failed entry so a fresh job can start (AGENTS: no stalled resume UX)
            com.r3ap3redit.anisurgex.utils.DownloadManager.removeTask(task.id)
        } else if (task != null) {
            if (!com.r3ap3redit.anisurgex.utils.hasNotificationPermission()) {
                shouldRequestNotificationPermission = true
            } else {
                onDismiss()
            }
            return
        }
        val needsSaf = !fixedAndroidDownloadPath &&
            com.r3ap3redit.anisurgex.utils.downloadPathRequiresSafPicker(downloadPath)
        if (needsSaf) {
            pendingDownloadParams = selectedServer to selectedDownloadHeaders
            launchDirectoryPicker()
            return
        }
        if (!com.r3ap3redit.anisurgex.utils.hasStoragePermission()) {
            pendingDownloadParams = selectedServer to selectedDownloadHeaders
            shouldRequestStoragePermission = true
            return
        }
        if (!com.r3ap3redit.anisurgex.utils.hasNotificationPermission()) {
            pendingDownloadParams = selectedServer to selectedDownloadHeaders
            shouldRequestNotificationPermission = true
            return
        }
        onStartDownload(
            selectedServer,
            selectedSubtitleLabels.toList(),
            selectedAudioLang,
            true,
            selectedDownloadHeaders,
            if (isSeasonBatch) null else selectedM3u8,
            selectedSubDub == "dub",
            selectedSubtitleTracksForDownload(),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
        containerColor = AppColors.surface.copy(alpha = 0.95f),
        scrimColor = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AppColors.text.copy(alpha = 0.18f)),
            )
        },
    ) {
        val scrollState = rememberScrollState()
        val hasStreamData =
            selectedSubDub != null && selectedServer.isNotBlank() && !isLoadingSubs && availableQualities.isNotEmpty()
        val isFinished = currentTask?.status == "Finished" ||
            (currentTask != null && com.r3ap3redit.anisurgex.utils.DownloadManager.isDownloadFinished(currentTask.status))
        val isFailed = currentTask?.status?.startsWith("Failed") == true
        val isActive = currentTask != null && !isFinished && !isFailed

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(15.dp))
                        .background(AppColors.text.copy(alpha = 0.08f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.14f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("↓", color = AppColors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isSeasonBatch) "Download ${batchEpisodeCount.coerceAtLeast(1)} episodes"
                        else strings.downloadEpisode(episodeNumber),
                        color = AppColors.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    )
                    Text(
                        episodeDisplayTitle,
                        color = AppColors.text.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(AppColors.text.copy(alpha = 0.07f)),
                ) { Icon(Icons.Default.Close, "Close", tint = AppColors.text) }
            }

            Text(
                if (isSeasonBatch) "$batchEpisodeCount episodes · ${selectedSubDub?.uppercase() ?: "SUB"}"
                else "Episode $episodeNumber · ${selectedSubDub?.uppercase() ?: "SUB"} · ${estimatedDurationSeconds / 60} min",
                color = AppColors.text.copy(alpha = 0.55f),
                fontSize = 13.sp,
            )

            // Audio type
            DlSectionLabel("Audio")
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf("sub" to "Sub", "dub" to "Dub").forEach { (key, label) ->
                    val selected = selectedSubDub == key
                    DlChoiceChip(
                        label = label,
                        selected = selected,
                        modifier = Modifier.weight(1f),
                        tall = true,
                        onClick = { selectedSubDub = key },
                    )
                }
            }

            // Server
            AnimatedVisibility(visible = selectedSubDub != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DlSectionLabel(strings.selectServer)
                    if (selectableServers.isEmpty()) {
                        Text(
                            "No servers for ${selectedSubDub?.uppercase()}",
                            color = AppColors.text.copy(alpha = 0.4f),
                            fontSize = 13.sp,
                        )
                    } else {
                        androidx.compose.foundation.lazy.LazyRow(
                            state = serverListState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .draggable(
                                    orientation = Orientation.Horizontal,
                                    state = rememberDraggableState { delta ->
                                        scope.launch { serverListState.scrollBy(-delta) }
                                    },
                                ),
                        ) {
                            items(selectableServers.size) { index ->
                                val server = selectableServers[index]
                                DlChoiceChip(
                                    label = server.displayName,
                                    selected = server.id == selectedServer,
                                    onClick = { selectedServer = server.id },
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedSubDub != null && selectedServer.isNotBlank() && isLoadingSubs,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.text.copy(alpha = 0.04f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        Modifier.size(18.dp),
                        color = AppColors.text.copy(alpha = 0.8f),
                        strokeWidth = 2.dp,
                    )
                    Text("Fetching streams…", color = AppColors.text.copy(alpha = 0.55f), fontSize = 13.sp)
                }
            }

            // Quality
            AnimatedVisibility(visible = hasStreamData) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showDirectMp4Picker && !isSeasonBatch) {
                        DirectMp4QualityPicker(
                            httpClient = com.r3ap3redit.anisurgex.AppComponent.httpClient,
                            options = mp4QualityOptions,
                            onDownloadRequested = { url, hdrs, qual ->
                                com.r3ap3redit.anisurgex.utils.DownloadManager.startMp4Download(
                                    animeId = animeId,
                                    episodeNumber = episodeNumber,
                                    title = episodeDisplayTitle,
                                    coverImage = coverImage,
                                    mp4Url = url,
                                    headers = hdrs,
                                    qualityLabel = qual,
                                )
                            },
                        )
                    } else {
                        DlSectionLabel("Quality")
                        if (availableQualities.size > 1) {
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(availableQualities.size) { index ->
                                    val (label, _, _) = availableQualities[index]
                                    DlChoiceChip(
                                        label = label,
                                        supportingText = estimatedQualitySizeLabel(label, estimatedDurationSeconds),
                                        selected = index == selectedQualityIndex,
                                        onClick = {
                                            selectedQualityIndex = index
                                            currentHeaders = availableQualities[index].third
                                        },
                                    )
                                }
                            }
                        } else if (availableQualities.size == 1) {
                            Text(
                                availableQualities.first().first,
                                color = AppColors.text.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        if (selectedQualityIsDash) {
                            Text(
                                "DASH can’t be downloaded — pick HLS or MP4.",
                                color = Color(0xFFFFB74D),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            // Audio tracks (HLS multi-audio)
            AnimatedVisibility(visible = hasStreamData && availableAudioTracks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DlSectionLabel(strings.audioTrack)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableAudioTracks.forEach { (code, name) ->
                            DlChoiceChip(
                                label = name,
                                selected = selectedAudioLang == code,
                                onClick = { selectedAudioLang = code },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Subtitles
            AnimatedVisibility(visible = hasStreamData) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DlSectionLabel(strings.subtitleLanguage)
                        if (availableSubtitles.size > 1) {
                            Text(
                                if (selectedSubtitleLabels.size == availableSubtitles.size) "Clear" else "All",
                                color = Color(0xFFF59E0B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    selectedSubtitleLabels =
                                        if (selectedSubtitleLabels.size == availableSubtitles.size) {
                                            emptySet()
                                        } else {
                                            availableSubtitles.toSet()
                                        }
                                },
                            )
                        }
                    }
                    if (availableSubtitles.isEmpty()) {
                        Text(
                            strings.noSubtitlesAvailable,
                            color = AppColors.text.copy(alpha = 0.4f),
                            fontSize = 13.sp,
                        )
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppColors.text.copy(alpha = 0.04f))
                                .border(1.dp, AppColors.text.copy(alpha = 0.06f), RoundedCornerShape(14.dp)),
                        ) {
                            availableSubtitles.forEachIndexed { i, sub ->
                                val checked = sub in selectedSubtitleLabels
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSubtitleLabels = if (checked) {
                                                selectedSubtitleLabels - sub
                                            } else {
                                                selectedSubtitleLabels + sub
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (checked) AppColors.text else Color.Transparent,
                                            )
                                            .border(
                                                1.dp,
                                                if (checked) AppColors.text else AppColors.text.copy(alpha = 0.22f),
                                                RoundedCornerShape(6.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (checked) {
                                            Icon(
                                                Icons.Default.Check,
                                                null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        sub,
                                        color = AppColors.text,
                                        fontSize = 14.sp,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (i < availableSubtitles.lastIndex) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(start = 48.dp)
                                            .height(1.dp)
                                            .background(AppColors.text.copy(alpha = 0.06f)),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Location
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DlSectionLabel(strings.downloadLocation)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.text.copy(alpha = 0.04f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            fixedAndroidDownloadPath -> "Downloads / Mizuki"
                            isPathValid -> com.r3ap3redit.anisurgex.platform.formatDisplayPath(downloadPath)
                            else -> strings.locationUnavailable
                        },
                        color = AppColors.text.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!fixedAndroidDownloadPath) {
                        Text(
                            strings.change,
                            color = Color.Black,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.text)
                                .clickable { launchDirectoryPicker() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(AppColors.text.copy(alpha = 0.05f))
                    .border(1.dp, AppColors.text.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("▰", color = AppColors.text.copy(alpha = 0.7f), fontSize = 22.sp)
                Column(Modifier.weight(1f)) {
                    Text(
                        if (estimatedSizeBytes > 0L) "${formatFileSize(estimatedSizeBytes)} · Available offline" else "Size calculated after quality selection",
                        color = AppColors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (freeStorageBytes > 0L) {
                        Text("${formatFileSize(freeStorageBytes)} free device storage", color = AppColors.text.copy(alpha = 0.48f), fontSize = 12.sp)
                    }
                }
            }

            // Live progress
            if (currentTask != null && !isFinished) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isFailed) Color(0xFFFF6B6B).copy(alpha = 0.1f)
                            else AppColors.text.copy(alpha = 0.05f),
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        when {
                            isFailed -> currentTask.status
                            currentTask.downloadSpeed.isNotEmpty() ->
                                "${currentTask.status.substringBefore(":")} · ${currentTask.downloadSpeed}" +
                                    if (currentTask.eta.isNotEmpty()) " · ${currentTask.eta}" else ""
                            else -> currentTask.status
                        },
                        color = if (isFailed) Color(0xFFFF8A80) else AppColors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (!isFailed) {
                        LinearProgressIndicator(
                            progress = { currentTask.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = AppColors.text,
                            trackColor = AppColors.text.copy(alpha = 0.12f),
                        )
                    }
                }
            }

            // Primary actions
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isFinished) {
                    Button(
                        onClick = {
                            currentTask.let {
                                com.r3ap3redit.anisurgex.utils.DownloadManager.deleteTaskFiles(it.id)
                            }
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.text.copy(alpha = 0.08f),
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Delete", color = Color(0xFFFF8A80), fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.text),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(strings.downloaded, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                } else if (!showDirectMp4Picker || isSeasonBatch) {
                    val canDownloadSubtitles = selectedSubDub != null &&
                        selectedServer.isNotBlank() && !isLoadingSubs &&
                        selectedSubtitleLabels.isNotEmpty() && !isSeasonBatch
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { startDownloadFlow() },
                            enabled = canDownload || isActive,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.text,
                                disabledContainerColor = AppColors.text.copy(alpha = 0.22f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            when {
                                isLoadingSubs -> {
                                    CircularProgressIndicator(
                                        Modifier.size(18.dp),
                                        color = Color.Black,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(strings.preparing, color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                isActive -> Text(
                                    strings.keepDownloadingInBackground,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                )
                                isFailed -> Text("Retry download", color = Color.Black, fontWeight = FontWeight.Bold)
                                else -> {
                                    val sizeText =
                                        if (estimatedSizeBytes > 0) " · ${formatFileSize(estimatedSizeBytes)}" else ""
                                    Text(
                                        if (isSeasonBatch) "Start batch$sizeText"
                                        else "Download episode$sizeText",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    )
                                }
                            }
                        }
                        if (canDownloadSubtitles || selectedSubtitleLabels.isNotEmpty()) {
                            Button(
                                onClick = {
                                    DownloadManager.startSubtitleOnlyDownload(
                                        animeId = animeId,
                                        anilistId = anilistId,
                                        episodeNumber = episodeNumber,
                                        title = episodeDisplayTitle,
                                        coverImage = coverImage,
                                        server = selectedServer,
                                        subtitleLabels = selectedSubtitleLabels.toList(),
                                        headers = selectedDownloadHeaders,
                                        m3u8Url = selectedM3u8,
                                        preferBatchDub = selectedSubDub == "dub",
                                        subtitleTracks = selectedSubtitleTracksForDownload(),
                                    )
                                },
                                enabled = canDownloadSubtitles,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.text.copy(alpha = 0.10f),
                                    disabledContainerColor = AppColors.text.copy(alpha = 0.06f),
                                ),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(
                                    "Download subtitles only",
                                    color = AppColors.text,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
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
private fun DlSectionLabel(text: String) {
    Text(
        text = text,
        color = AppColors.text.copy(alpha = 0.45f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
    )
}

@Composable
private fun DlChoiceChip(
    label: String,
    supportingText: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tall: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (tall) 12.dp else 10.dp))
            .background(if (selected) Color(0xFFF59E0B).copy(alpha = 0.16f) else AppColors.text.copy(alpha = 0.06f))
            .border(
                1.dp,
                if (selected) Color(0xFFF59E0B).copy(alpha = 0.55f) else AppColors.text.copy(alpha = 0.08f),
                RoundedCornerShape(if (tall) 12.dp else 10.dp),
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (tall) 12.dp else 14.dp,
                vertical = if (tall) 14.dp else 10.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                color = if (selected) Color(0xFFFBBF24) else AppColors.text.copy(alpha = 0.88f),
                fontSize = if (tall) 15.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            supportingText?.let {
                Text(it, color = if (selected) AppColors.text.copy(alpha = 0.72f) else AppColors.text.copy(alpha = 0.46f), fontSize = 10.sp)
            }
        }
    }
}

private fun estimatedQualitySizeLabel(label: String, durationSeconds: Long): String {
    val height = Regex("(\\d{3,4})").find(label)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 720
    val baseMb = when {
        height >= 1080 -> 780
        height >= 720 -> 410
        else -> 220
    }
    val scaledMb = (baseMb * (durationSeconds.coerceAtLeast(60L) / (24.0 * 60.0))).toInt().coerceAtLeast(1)
    return "$scaledMb MB"
}

fun isDashManifestUrl(url: String): Boolean {
    val path = url.substringAfter('?', "").lowercase()
    return path.endsWith(".mpd")
}

fun preferredDownloadQualityIndex(qualities: List<Triple<String, String, Map<String, String>>>): Int {
    val downloadable = qualities.map { it.first.lowercase() }
    return listOf("8k", "4k", "2160p", "1440p", "1080p", "720p", "480p").firstNotNullOfOrNull { pref ->
        downloadable.indexOfFirst { it.contains(pref) }.takeIf { it >= 0 }
    } ?: run {
        val withReferer = qualities.indexOfFirst { (_, _, headers) ->
            headers["Referer"]?.isNotBlank() == true
        }.takeIf { it >= 0 }
        withReferer ?: run {
            val pool = qualities.indexOfFirst { (_, url) -> !isDirectProgressiveMp4Url(url) }
            if (pool >= 0 && pool < qualities.size - 1) pool else 0
        }
    }
}

fun isDirectProgressiveMp4Url(url: String): Boolean {
    val lower = url.lowercase()
    if (lower.contains(".m3u8") || lower.contains(".mpd")) return false
    val path = url.substringBefore('?').substringBefore('#').lowercase()
    if (path.contains(".m3u8") || path.contains(".mpd")) return false
    val host = urlHost(url).orEmpty()
    if (host.endsWith("ibyteimg.com") || host.endsWith("byteimg.com")) return false
    if (host.endsWith("swiftstream.top")) return false
    return path.endsWith(".mp4") ||
            host.contains("fast4speed", ignoreCase = true) ||
            host.endsWith("animeheaven.me")
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var size = bytes.toDouble()
    var unitIndex = 0
    while (size >= 1024 && unitIndex < units.lastIndex) {
        size /= 1024
        unitIndex++
    }
    return "${formatFloat(size, 1)} ${units[unitIndex]}"
}

private fun isLikelyLanguageLabel(label: String): Boolean {
    val cleaned = label.trim().lowercase()
    if (cleaned.isEmpty()) return false
    if (cleaned.contains("://")) return false
    // Known non-language values that appear in sub_N query params
    if (cleaned in setOf("home", "default", "auto", "none", "na")) return false
    return true
}
