package com.r3ap3redit.anisurgex.utils

import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okio.buffer
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.extensions.pickExtensionDownloadVideo
import com.r3ap3redit.anisurgex.extensions.resolveBridgeProxyStreamUrl
import com.r3ap3redit.anisurgex.extensions.resolvedForDownload
import com.r3ap3redit.anisurgex.platform.KmpFileSystem
import com.r3ap3redit.anisurgex.platform.isAndroidPlatform
import com.r3ap3redit.anisurgex.data.models.asHttpHeaderMap
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlin.coroutines.coroutineContext

@Serializable
data class DownloadSubtitleTrack(
    val url: String,
    val label: String,
)

@Serializable
data class DownloadTask(
    val id: String, // animeId_epNum
    val animeId: String,
    val title: String,
    val episodeNumber: Int,
    val coverImage: String? = null,
    val progress: Float = 0f,
    val status: String = "Queued", // Queued, Downloading, Finished, Failed, Paused
    val downloadSpeed: String = "",
    val eta: String = "",
    /** Bytes already persisted for the active transfer. Kept separately from the final published size. */
    val downloadedBytes: Long = 0L,
    /** Exact Content-Length for direct files, or the live rolling estimate for segmented HLS. */
    val totalBytes: Long = 0L,
    val localPath: String? = null,
    val localSizeBytes: Long = 0L,
    val sidecarPaths: List<String> = emptyList(),
    val workDir: String? = null,
    val isPaused: Boolean = false,
    val headers: Map<String, String>? = null,
    /** Persisted so Resume can restart the coroutine after pause or process death. */
    val serverId: String? = null,
    val anilistId: Int? = null,
    val selectedSubtitleLabels: List<String> = emptyList(),
    /** Prefetched softsub URLs (url+label) from the watch/info UI — avoids missing subs when re-scrape fails. */
    val selectedSubtitleTracks: List<DownloadSubtitleTrack> = emptyList(),
    val audioLang: String? = null,
    val streamUrl: String? = null,
    val preferBatchDub: Boolean = false,
    val useParallelSegments: Boolean = false,
    val fallbackAttemptedServers: List<String> = emptyList(),
    /** HLS segments already written to video_raw.ts — used to resume after pause/process death. */
    val completedVideoSegments: Int = 0,
    /** HLS segments already written to audio_raw.ts. */
    val completedAudioSegments: Int = 0,
    @kotlinx.serialization.Transient internal var job: Job? = null
)

data class BatchEpisodeDownload(
    val animeId: String,
    val anilistId: Int,
    val episodeNumber: Int,
    val title: String,
    val coverImage: String?,
)

object DownloadManager {
    val tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    private val scope = CoroutineScope(Dispatchers.Default)
    private val httpClient = AppComponent.httpClient
    private val infoService = AppComponent.infoService

    private val persistenceFile = "${getCacheDirectory()}/tasks.json"
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val saveMutex = Mutex()
    /** Reliable job handles — Transient [DownloadTask.job] is lost on copy/serialize races. */
    private val activeJobs = java.util.concurrent.ConcurrentHashMap<String, Job>()
    /** Tasks hard-cancelled; ignore late progress updates from dying jobs. */
    private val cancelledTaskIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private const val MP4_BUFFER_SIZE = 256 * 1024
    private const val DIRECT_MP4_PROBE_TIMEOUT_MS = 8_000L
    private const val STREAM_FETCH_TIMEOUT_MS = 120_000L
    private const val SEGMENT_FETCH_TIMEOUT_MS = 45_000L
    private const val SEGMENT_MAX_RETRIES = 3
    private const val DIRECT_MP4_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private const val ANDROID_HLS_PARALLELISM = 2
    private const val DESKTOP_HLS_PARALLELISM = 6

    /** CDNs known to serve many tiny segments (ibyteimg, ipstatp) can handle higher parallelism. */
    private const val HIGH_SEGMENT_PARALLELISM = 8
    private const val SEASON_BATCH_DOWNLOAD_CONCURRENCY = 3
    const val MAX_SEASON_BATCH_EPISODES = 1000

    private fun downloadLog(taskId: String, message: String) {
        println("[Download][$taskId] $message")
    }

    private fun isJobActive(taskId: String): Boolean =
        activeJobs[taskId]?.isActive == true

    private fun registerJob(taskId: String, job: Job) {
        activeJobs.put(taskId, job)?.takeIf { it.isActive && it != job }?.cancel()
        job.invokeOnCompletion { cause ->
            activeJobs.remove(taskId, job)
            if (cause != null && cause !is CancellationException) {
                downloadLog(taskId, "job completed with error: ${cause.message}")
            }
        }
        // Keep Transient field for any legacy callers that still inspect task.job
        updateTask(taskId, persist = false) { it.copy(job = job) }
    }

    private fun cancelJob(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        tasks.value.find { it.id == taskId }?.job = null
    }

    private fun isTaskCancelled(taskId: String): Boolean =
        taskId in cancelledTaskIds || tasks.value.none { it.id == taskId }

    private fun markCancelled(taskId: String) {
        cancelledTaskIds.add(taskId)
    }

    private fun clearCancelled(taskId: String) {
        cancelledTaskIds.remove(taskId)
    }

    private fun assertTaskActive(taskId: String) {
        if (isTaskCancelled(taskId)) throw CancellationException("download cancelled: $taskId")
    }

    init {
        loadTasks()

        // Update system notification when tasks change
        scope.launch {
            tasks.collect { list ->
                val active = list.filter {
                    (it.status.contains("Downloading") || it.status.contains("...") || it.status.contains("task")) &&
                            !it.isPaused
                }

                if (active.isEmpty()) {
                    com.r3ap3redit.anisurgex.platform.clearDownloadNotification()
                } else {
                    val count = active.size
                    val totalProgress = if (count > 0) active.sumOf { it.progress.toDouble() }.toFloat() / count else 0f
                    com.r3ap3redit.anisurgex.platform.updateDownloadNotification(count, totalProgress)
                }
            }
        }
    }

    private fun loadTasks() {
        scope.launch {
            try {
                if (KmpFileSystem.exists(persistenceFile)) {
                    // JSON files are always small, use standard read
                    val content: String = KmpFileSystem.source(persistenceFile).buffer().use { it.readUtf8() }
                    val loaded = json.decodeFromString<List<DownloadTask>>(content)
                    // Reset transient states — jobs never survive process death
                    val sanitized = loaded.mapNotNull { task ->
                        val normalizedStatus = when {
                            task.status.startsWith("Done") -> "Finished"
                            else -> task.status
                        }
                        if (normalizedStatus.startsWith("Failed")) {
                            scope.launch { cleanupPartialDownloadFiles(task) }
                            return@mapNotNull null
                        }
                        if (!isDownloadFinished(normalizedStatus)) {
                            val almostDone = task.progress >= 0.92f ||
                                    normalizedStatus.contains("Finaliz", ignoreCase = true) ||
                                    normalizedStatus.contains("Mux", ignoreCase = true)
                            val canResume = !task.streamUrl.isNullOrBlank() ||
                                (task.serverId != null && task.anilistId != null)
                            task.copy(
                                status = when {
                                    almostDone -> "Almost done — tap Resume"
                                    canResume -> "Paused"
                                    else -> "Paused — tap Resume to retry"
                                },
                                isPaused = true,
                                job = null,
                            )
                        } else {
                            task.copy(status = normalizedStatus, isPaused = false, job = null)
                        }
                    }
                    tasks.value = sanitized
                }
            } catch (e: Exception) {
                println("Failed to load tasks: ${e.message}")
            }
        }
    }

    private fun saveTasks() {
        scope.launch {
            saveMutex.withLock {
                try {
                    val snapshot = tasks.value
                    val content = json.encodeToString(snapshot)
                    KmpFileSystem.write(persistenceFile, content.encodeToByteArray())
                } catch (e: Exception) {
                    println("Failed to save tasks: ${e.message}")
                }
            }
        }
    }

    fun startDownload(
        animeId: String,
        anilistId: Int,
        episodeNumber: Int,
        title: String,
        coverImage: String?,
        server: String,
        subtitleLabels: List<String>,
        audioLang: String?,
        downloadFonts: Boolean,
        headers: Map<String, String>? = null,
        m3u8Url: String? = null,
        preferBatchDub: Boolean = false,
        useParallelSegments: Boolean = false,
        /** Prefetched softsub tracks as (url, label). Preferred over re-scrape when non-empty. */
        subtitleTracks: List<Pair<String, String>> = emptyList(),
    ) {
        println(
            "[DownloadManager] startDownload called: server=$server subtitleLabels=$subtitleLabels " +
                "prefetchedSubs=${subtitleTracks.size} preferBatchDub=$preferBatchDub",
        )
        val taskId = "${animeId}_$episodeNumber"
        clearCancelled(taskId)
        val existing = tasks.value.find { it.id == taskId }
        when {
            existing != null && isDownloadFinished(existing.status) -> {
                // Preserve completed files by default. Replacement can be added as an explicit flow later.
                return
            }

            existing != null && existing.status.startsWith("Failed") -> {
                scope.launch {
                    removeFailedTaskSync(existing)
                    clearCancelled(taskId)
                    enqueueDownload(
                        taskId,
                        animeId,
                        anilistId,
                        episodeNumber,
                        title,
                        coverImage,
                        server,
                        subtitleLabels,
                        audioLang,
                        downloadFonts,
                        headers,
                        m3u8Url,
                        preferBatchDub,
                        useParallelSegments,
                        subtitleTracks,
                    )
                }
                return
            }

            existing != null && isJobActive(taskId) && !existing.isPaused -> {
                // Truly in-flight — don't restart
                return
            }

            existing != null -> {
                // Paused, stuck without a live job, or soft-paused — resume with latest params.
                if (!m3u8Url.isNullOrBlank() || existing.streamUrl.isNullOrBlank()) {
                    updateTask(taskId) {
                        it.copy(
                            title = title,
                            coverImage = coverImage ?: it.coverImage,
                            serverId = server,
                            anilistId = anilistId,
                            selectedSubtitleLabels = subtitleLabels,
                            selectedSubtitleTracks = if (subtitleTracks.isNotEmpty()) {
                                subtitleTracks.map { (url, label) ->
                                    DownloadSubtitleTrack(url = url, label = label)
                                }
                            } else {
                                it.selectedSubtitleTracks
                            },
                            audioLang = audioLang ?: it.audioLang,
                            streamUrl = m3u8Url ?: it.streamUrl,
                            headers = headers ?: it.headers,
                            preferBatchDub = preferBatchDub,
                            useParallelSegments = useParallelSegments || it.useParallelSegments,
                            isPaused = true,
                        )
                    }
                }
                resumeDownload(taskId)
                return
            }
        }
        enqueueDownload(
            taskId, animeId, anilistId, episodeNumber, title, coverImage,
            server, subtitleLabels, audioLang, downloadFonts, headers, m3u8Url, preferBatchDub, useParallelSegments,
            subtitleTracks,
        )
    }

    /**
     * Fetch selected captions only and place them next to an existing download,
     * or under the anime/episode folder if no video is present yet.
     */
    fun startSubtitleOnlyDownload(
        animeId: String,
        anilistId: Int,
        episodeNumber: Int,
        title: String,
        coverImage: String?,
        server: String,
        subtitleLabels: List<String>,
        headers: Map<String, String>? = null,
        m3u8Url: String? = null,
        preferBatchDub: Boolean = false,
        subtitleTracks: List<Pair<String, String>> = emptyList(),
    ) {
        val taskId = "${animeId}_${episodeNumber}_subs"
        clearCancelled(taskId)
        val existing = tasks.value.find { it.id == taskId }
        if (existing != null && isJobActive(taskId) && !existing.isPaused) return
        if (existing != null && existing.status.startsWith("Failed")) {
            scope.launch { removeFailedTaskSync(existing) }
        }
        val task = DownloadTask(
            id = taskId,
            animeId = animeId,
            title = title,
            episodeNumber = episodeNumber,
            coverImage = coverImage,
            progress = 0f,
            status = "Downloading subtitles...",
            serverId = server,
            anilistId = anilistId,
            selectedSubtitleLabels = subtitleLabels,
            selectedSubtitleTracks = subtitleTracks.map { (url, label) ->
                DownloadSubtitleTrack(url = url, label = label)
            },
            headers = headers,
            streamUrl = m3u8Url,
            preferBatchDub = preferBatchDub,
        )
        tasks.update { list ->
            if (list.any { it.id == taskId }) list.map { if (it.id == taskId) task else it } else list + task
        }
        saveTasks()
        val job = scope.launch {
            executeSubtitleOnlyDownload(
                taskId = taskId,
                animeId = animeId,
                anilistId = anilistId,
                episodeNumber = episodeNumber,
                title = title,
                server = server,
                subtitleLabels = subtitleLabels,
                preferBatchDub = preferBatchDub,
                headers = headers,
                m3u8Url = m3u8Url,
                subtitleTracks = subtitleTracks,
            )
        }
        updateTask(taskId) { it.copy(job = job) }
    }

    private suspend fun executeSubtitleOnlyDownload(
        taskId: String,
        animeId: String,
        anilistId: Int,
        episodeNumber: Int,
        title: String,
        server: String,
        subtitleLabels: List<String>,
        preferBatchDub: Boolean,
        headers: Map<String, String>?,
        m3u8Url: String?,
        subtitleTracks: List<Pair<String, String>>,
    ) {
        try {
            updateTask(taskId) { it.copy(status = "Fetching captions...", progress = 0.1f) }
            val epDir = prepareTaskWorkDir(taskId, existingWorkDir = null, resetPublishedPaths = true)
            val tracks = subtitleTracks.toMutableList()
            if (tracks.isEmpty() && anilistId > 0) {
                val legacyDub = server.endsWith("-dub", ignoreCase = true)
                val apiSource = if (legacyDub) server.dropLast(4) else server
                val response = runCatching {
                    AppComponent.infoService.getVideoStream(anilistId, episodeNumber, apiSource)
                }.getOrNull()
                val section = if (preferBatchDub || legacyDub) response?.dub else response?.sub
                BatchSubtitleExtract.fromStreamSection(section).forEach { sub ->
                    val url = sub.url?.trim().orEmpty()
                    if (url.isBlank()) return@forEach
                    val label = (sub.title ?: sub.resolvedLang)?.trim().orEmpty().ifBlank { "Default" }
                    if (subtitleLabels.isNotEmpty() &&
                        subtitleLabels.none { it.equals(label, ignoreCase = true) }
                    ) {
                        return@forEach
                    }
                    tracks.add(url to label)
                }
            }
            val requestHeaders = (headers ?: emptyMap()).toMutableMap()
            val playlistUrl = m3u8Url.orEmpty()
            val playlistText = if (playlistUrl.startsWith("http")) {
                runCatching {
                    httpClient.get(playlistUrl) {
                        requestHeaders.forEach { (k, v) -> header(k, v) }
                    }.bodyAsText()
                }.getOrDefault("")
            } else {
                ""
            }
            val collected = mutableListOf<Pair<String, String>>()
            collectDownloadedSubtitles(
                epDir = epDir,
                apiSubtitleTracks = tracks,
                masterPlaylistUrl = playlistUrl.ifBlank { "https://mizuki.to/" },
                masterPlaylist = playlistText,
                headers = requestHeaders,
                out = collected,
            )
            if (collected.isEmpty()) {
                abortDownload(taskId, "no subtitles downloaded")
                return
            }
            val downloadRoot = AppComponent.settingsStore.downloadPathFlow.first()
            val videoTask = tasks.value.find {
                it.id == "${animeId}_$episodeNumber" && !it.localPath.isNullOrBlank()
            }
            val videoPath = videoTask?.localPath
            val videoBase = videoPath?.let { MediaPaths.fileName(it).substringBeforeLast('.') }
                ?: MediaPaths.sanitizeDownloadFileName(
                    "${title.replace("[^A-Za-z0-9 ]".toRegex(), "").trim()}_Ep_$episodeNumber",
                    fallback = "Episode_$episodeNumber",
                )
            val published = collected.mapNotNull { (path, label) ->
                val ext = MediaPaths.fileName(path).substringAfterLast('.', "vtt")
                val name = sidecarFileName(videoBase, label, ext)
                if (!videoPath.isNullOrBlank()) {
                    publishSidecarNextToVideo(
                        tempPath = path,
                        videoPublishedPath = videoPath,
                        fileName = name,
                        mimeType = subtitleMimeType(name),
                        animeId = animeId,
                        episodeNumber = episodeNumber,
                        downloadRoot = downloadRoot,
                    )
                } else {
                    publishCompletedDownloadFile(
                        tempPath = path,
                        fileName = name,
                        mimeType = subtitleMimeType(name),
                        animeId = animeId,
                        episodeNumber = episodeNumber,
                        downloadRoot = downloadRoot,
                    )
                }
            }
            if (published.isEmpty()) {
                abortDownload(taskId, "failed to save subtitle files")
                return
            }
            val mergedSidecars = ((videoTask?.sidecarPaths ?: emptyList()) + published).distinct()
            if (videoTask != null) {
                updateTask(videoTask.id) { it.copy(sidecarPaths = mergedSidecars) }
            }
            updateTask(taskId) {
                it.copy(
                    status = "Finished",
                    progress = 1f,
                    localPath = published.first(),
                    sidecarPaths = published,
                    job = null,
                    downloadSpeed = "",
                    eta = "",
                )
            }
            downloadLog(taskId, "subtitle-only saved ${published.size} file(s)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            abortDownload(taskId, e.message ?: "subtitle download failed")
        }
    }

    fun startSeasonBatchDownload(
        episodes: List<BatchEpisodeDownload>,
        server: String,
        subtitleLabels: List<String>,
        audioLang: String?,
        downloadFonts: Boolean,
        headers: Map<String, String>? = null,
        preferBatchDub: Boolean = false,
    ) {
        val batch = episodes
            .distinctBy { "${it.animeId}_${it.episodeNumber}" }
            .take(MAX_SEASON_BATCH_EPISODES)
        if (batch.isEmpty()) return
        scope.launch {
            val queued = batch.mapNotNull { episode ->
                val taskId = "${episode.animeId}_${episode.episodeNumber}"
                val existing = tasks.value.find { it.id == taskId }
                when {
                    existing != null && isDownloadFinished(existing.status) -> null
                    existing != null && !existing.status.startsWith("Failed") -> existing
                    else -> DownloadTask(
                        id = taskId,
                        animeId = episode.animeId,
                        title = episode.title,
                        episodeNumber = episode.episodeNumber,
                        coverImage = episode.coverImage,
                        progress = 0f,
                        status = "Queued",
                        serverId = server,
                        anilistId = episode.anilistId,
                        selectedSubtitleLabels = subtitleLabels,
                        audioLang = audioLang,
                        headers = headers,
                        preferBatchDub = preferBatchDub,
                        useParallelSegments = true,
                    )
                }
            }
            val newQueued = queued.filter { queuedTask -> tasks.value.none { it.id == queuedTask.id } }
            if (newQueued.isNotEmpty()) {
                tasks.update { current -> current + newQueued }
                saveTasks()
            }

            batch.chunked(SEASON_BATCH_DOWNLOAD_CONCURRENCY).forEach { window ->
                coroutineScope {
                    window.map { episode ->
                        async {
                            runSeasonBatchEpisode(
                                episode = episode,
                                server = server,
                                downloadFonts = downloadFonts,
                            )
                        }
                    }.awaitAll()
                }
            }
        }
    }

    private suspend fun runSeasonBatchEpisode(
        episode: BatchEpisodeDownload,
        server: String,
        downloadFonts: Boolean,
    ) {
        val taskId = "${episode.animeId}_${episode.episodeNumber}"
        val existing = tasks.value.find { it.id == taskId }
        if (existing != null && isDownloadFinished(existing.status)) return
        if (existing != null && !existing.status.startsWith("Failed") && !existing.isPaused && existing.status != "Queued") {
            waitForTaskToSettle(taskId)
            return
        }
        val task = tasks.value.find { it.id == taskId } ?: return
        updateTask(taskId) { it.copy(isPaused = false, status = "Fetching stream...", progress = 0f) }
        executeDownload(
            task.copy(isPaused = false, status = "Fetching stream..."),
            episode.anilistId,
            task.serverId ?: server,
            task.selectedSubtitleLabels,
            task.audioLang,
            downloadFonts,
            preResolvedM3u8 = null,
            preferBatchDub = task.preferBatchDub,
        )
        waitForTaskToSettle(taskId)
    }

    private fun enqueueDownload(
        taskId: String,
        animeId: String,
        anilistId: Int,
        episodeNumber: Int,
        title: String,
        coverImage: String?,
        server: String,
        subtitleLabels: List<String>,
        audioLang: String?,
        downloadFonts: Boolean,
        headers: Map<String, String>?,
        m3u8Url: String?,
        preferBatchDub: Boolean,
        useParallelSegments: Boolean,
        subtitleTracks: List<Pair<String, String>> = emptyList(),
    ) {
        val newTask = DownloadTask(
            id = taskId,
            animeId = animeId,
            title = title,
            episodeNumber = episodeNumber,
            coverImage = coverImage,
            progress = 0f,
            status = "Fetching stream...",
            headers = headers,
            serverId = server,
            anilistId = anilistId,
            selectedSubtitleLabels = subtitleLabels,
            selectedSubtitleTracks = subtitleTracks.map { (url, label) ->
                DownloadSubtitleTrack(url = url, label = label)
            },
            audioLang = audioLang,
            streamUrl = m3u8Url,
            preferBatchDub = preferBatchDub,
            useParallelSegments = useParallelSegments,
        )
        tasks.update { it + newTask }
        saveTasks()
        executeDownload(newTask, anilistId, server, subtitleLabels, audioLang, downloadFonts, m3u8Url, preferBatchDub)
    }

    fun startMp4Download(
        animeId: String,
        episodeNumber: Int,
        title: String,
        coverImage: String?,
        mp4Url: String,
        headers: Map<String, String>,
        qualityLabel: String,
    ) {
        val taskId = "${animeId}_$episodeNumber"
        clearCancelled(taskId)
        val existing = tasks.value.find { it.id == taskId }
        when {
            existing != null && isDownloadFinished(existing.status) -> {
                // Preserve completed files by default. Replacement can be added as an explicit flow later.
                return
            }

            existing != null && existing.status.startsWith("Failed") -> {
                scope.launch {
                    removeFailedTaskSync(existing)
                    clearCancelled(taskId)
                    enqueueMp4Download(taskId, animeId, episodeNumber, title, coverImage, mp4Url, headers)
                }
                return
            }

            existing != null && isJobActive(taskId) && !existing.isPaused -> {
                return
            }

            existing != null -> {
                updateTask(taskId) {
                    it.copy(
                        title = title,
                        coverImage = coverImage ?: it.coverImage,
                        streamUrl = mp4Url,
                        headers = headers,
                        isPaused = true,
                    )
                }
                resumeDownload(taskId)
                return
            }
        }
        enqueueMp4Download(taskId, animeId, episodeNumber, title, coverImage, mp4Url, headers)
    }

    private fun enqueueMp4Download(
        taskId: String,
        animeId: String,
        episodeNumber: Int,
        title: String,
        coverImage: String?,
        mp4Url: String,
        headers: Map<String, String>,
    ) {
        val newTask = DownloadTask(
            id = taskId,
            animeId = animeId,
            title = title,
            episodeNumber = episodeNumber,
            coverImage = coverImage,
            progress = 0f,
            status = "Queued (MP4)...",
            headers = headers,
            streamUrl = mp4Url,
        )
        tasks.update { it + newTask }
        saveTasks()
        executeMp4Download(newTask, mp4Url, "")
    }

    private fun executeMp4Download(task: DownloadTask, mp4Url: String, qualityLabel: String) {
        val taskId = task.id
        clearCancelled(taskId)
        val hdrs = directMp4Headers(task.headers ?: emptyMap())
        val job = scope.launch {
            try {
                assertTaskActive(taskId)
                val workDir = prepareTaskWorkDir(taskId, task.workDir, resetPublishedPaths = true)
                val outputPath = "$workDir/${buildCompletedFileName(task.title, task.episodeNumber, "mp4")}"
                updateTask(taskId) {
                    it.copy(
                        status = "Checking direct MP4...",
                        headers = hdrs,
                        streamUrl = mp4Url,
                        isPaused = false,
                    )
                }
                downloadLog(taskId, "direct MP4 probe host=${urlHost(mp4Url)} headers=${hdrs.keys.joinToString(",")}")
                val probe = probeDirectMp4(mp4Url, hdrs)
                if (!probe.isDirectMp4) {
                    abortDownload(taskId, "not a direct MP4 stream")
                    return@launch
                }
                val downloaded = downloadDirectMp4(taskId, mp4Url, hdrs, outputPath, probe.contentLength)
                if (!downloaded) return@launch
                assertTaskActive(taskId)
                completeDownloadedFile(
                    taskId = taskId,
                    videoPath = outputPath,
                    videoMimeType = "video/mp4",
                    sidecarPaths = emptyList(),
                )
            } catch (e: TimeoutCancellationException) {
                if (!isTaskCancelled(taskId)) {
                    abortDownload(taskId, "timed out")
                }
            } catch (e: CancellationException) {
                downloadLog(taskId, "mp4 cancelled")
                throw e
            } catch (e: Exception) {
                if (!isTaskCancelled(taskId)) {
                    abortDownload(taskId, e.message ?: "unknown error")
                }
            }
        }
        registerJob(taskId, job)
    }

    private fun executeDownload(
        task: DownloadTask,
        anilistId: Int,
        server: String,
        subtitleLabels: List<String>,
        audioLang: String?,
        downloadFonts: Boolean,
        preResolvedM3u8: String? = null,
        preferBatchDub: Boolean = false,
    ) {
        val taskId = task.id
        clearCancelled(taskId)
        val taskHeaders = task.headers
        val resumeVideoSegments = task.completedVideoSegments.coerceAtLeast(0)
        val resumeAudioSegments = task.completedAudioSegments.coerceAtLeast(0)
        val job = scope.launch {
            try {
                assertTaskActive(taskId)
                updateTask(taskId) {
                    it.copy(
                        isPaused = false,
                        status = if (!preResolvedM3u8.isNullOrBlank()) "Resuming..." else "Fetching stream...",
                    )
                }

                val m3u8Url: String
                val currentHeaders: MutableMap<String, String>
                // Prefer UI-prefetched softsubs (anikoto-m3/aniko-sc VTT on lostproject, etc.)
                // so downloads still get captions when re-scrape fails or labels mismatch.
                var apiSubtitleTracks: List<Pair<String, String>> =
                    task.selectedSubtitleTracks.map { it.url to it.label }

                fun mergeSubtitleTracks(extra: List<Pair<String, String>>) {
                    if (extra.isEmpty()) return
                    val seen = apiSubtitleTracks.map { it.first.trim() }.filter { it.isNotBlank() }.toMutableSet()
                    val merged = apiSubtitleTracks.toMutableList()
                    extra.forEach { (url, label) ->
                        val key = url.trim()
                        if (key.isBlank() || key in seen) return@forEach
                        seen.add(key)
                        merged.add(url to label)
                    }
                    apiSubtitleTracks = merged
                }

                if (!preResolvedM3u8.isNullOrBlank()) {
                    val extensionServer = com.r3ap3redit.anisurgex.extensions.parseExtensionServerId(server) != null
                    if (extensionServer) {
                        val resolved = resolveExtensionDownloadStream(
                            task = task,
                            server = server,
                            preResolvedUrl = preResolvedM3u8,
                            taskHeaders = taskHeaders,
                        )
                        m3u8Url = resolved.url
                        currentHeaders = resolved.headers
                        mergeSubtitleTracks(resolved.subtitleTracks)
                    } else {
                        val unwrapped = com.r3ap3redit.anisurgex.extensions.resolveBridgeProxyStreamUrl(
                            preResolvedM3u8,
                            taskHeaders ?: emptyMap(),
                        )
                        m3u8Url = unwrapped.url
                        currentHeaders = unwrapped.headers.toMutableMap()
                        try {
                            val legacyDub = server.endsWith("-dub", ignoreCase = true)
                            val apiServer = if (legacyDub) server.dropLast(4) else server
                            val meta = AppComponent.serverRepository.getServerById(server)
                                ?: AppComponent.serverRepository.getServerById(apiServer)
                            val useDub = when {
                                legacyDub -> true
                                meta?.type == "dub" -> true
                                meta?.type == "sub" -> false
                                else -> preferBatchDub
                            }
                            val response = withTimeoutOrNull(STREAM_FETCH_TIMEOUT_MS) {
                                infoService.getVideoStream(anilistId, task.episodeNumber, apiServer)
                            }
                            val streamData = if (useDub) response?.dub else response?.sub
                            // Ensure Referer/UA from batch_scrape are present for lostproject VTT + mewstream HLS.
                            streamData?.streams?.firstOrNull()?.headers?.asHttpHeaderMap()?.forEach { (k, v) ->
                                currentHeaders.putIfAbsent(k, v)
                            }
                            mergeSubtitleTracks(
                                BatchSubtitleExtract.trackUrls(
                                    streamData,
                                    m3u8Url = m3u8Url,
                                ),
                            )
                        } catch (e: Exception) {
                            downloadLog(taskId, "subtitle re-scrape failed (using prefetched=${apiSubtitleTracks.size}): ${e.message}")
                        }
                    }
                } else {
                    if (com.r3ap3redit.anisurgex.extensions.parseExtensionServerId(server) != null) {
                        val resolved = withTimeout(STREAM_FETCH_TIMEOUT_MS) {
                            resolveExtensionDownloadStream(
                                task = task,
                                server = server,
                                preResolvedUrl = null,
                                taskHeaders = taskHeaders,
                            )
                        }
                        m3u8Url = resolved.url
                        currentHeaders = resolved.headers
                        mergeSubtitleTracks(resolved.subtitleTracks)
                    } else {
                        val serverCandidates = listOf(server, "anikoto-m3", "flix", "anikage", "anitaku-1", "anitaku", "anidb", "miruro")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinctBy { it.lowercase() }

                        var resolvedStreamInfo: com.r3ap3redit.anisurgex.data.models.StreamInfo? = null
                        var resolvedStreamData: com.r3ap3redit.anisurgex.data.models.BatchScrapeStreamData? = null
                        var resolvedServerId = server

                        for (candidate in serverCandidates) {
                            try {
                                val legacyDub = candidate.endsWith("-dub", ignoreCase = true)
                                val apiServer = if (legacyDub) candidate.dropLast(4) else candidate
                                val meta = AppComponent.serverRepository.getServerById(candidate)
                                    ?: AppComponent.serverRepository.getServerById(apiServer)
                                val useDub = when {
                                    legacyDub -> true
                                    meta?.type == "dub" -> true
                                    meta?.type == "sub" -> false
                                    else -> preferBatchDub
                                }

                                val response = withTimeoutOrNull(STREAM_FETCH_TIMEOUT_MS) {
                                    infoService.getVideoStream(anilistId, task.episodeNumber, apiServer)
                                } ?: continue

                                val streamData = if (useDub) response.dub else response.sub
                                var streamInfo = streamData?.streams?.firstOrNull { !it.url.isNullOrBlank() }

                                if (apiServer.equals("suzu", ignoreCase = true) && streamInfo == null) {
                                    val embedUrl = streamData?.episodeId
                                    if (!embedUrl.isNullOrBlank() && embedUrl.startsWith("http", ignoreCase = true)) {
                                        val embedStreams = infoService.fetchSuzuEmbedStreams(embedUrl)
                                        if (embedStreams != null && embedStreams.isNotEmpty()) {
                                            val referer = try {
                                                val schemeHost = embedUrl.substringBefore("://", "") + "://" + embedUrl.substringAfter("://").substringBefore("/")
                                                if (schemeHost.contains("://")) schemeHost else "https://senshi.live"
                                            } catch (_: Exception) {
                                                "https://senshi.live"
                                            }
                                            val freshStreams = embedStreams.map { embedStream ->
                                                com.r3ap3redit.anisurgex.data.models.StreamInfo(
                                                    url = embedStream.url,
                                                    quality = embedStream.status ?: "Auto",
                                                    headers = com.r3ap3redit.anisurgex.data.models.StreamHeaders(Referer = referer)
                                                )
                                            }
                                            val targetStreams = if (useDub) {
                                                freshStreams.filter { it.quality.equals("Dub", ignoreCase = true) }
                                            } else {
                                                freshStreams.filter { !it.quality.equals("Dub", ignoreCase = true) }
                                            }
                                            if (targetStreams.isNotEmpty()) {
                                                streamInfo = targetStreams.firstOrNull()
                                            }
                                        }
                                    }
                                }

                                if (streamInfo != null && !streamInfo.url.isNullOrBlank()) {
                                    resolvedStreamInfo = streamInfo
                                    resolvedStreamData = streamData
                                    resolvedServerId = candidate
                                    if (!candidate.equals(server, ignoreCase = true)) {
                                        downloadLog(taskId, "Primary server $server failed/empty, fell back to $candidate")
                                    }
                                    break
                                }
                            } catch (e: Exception) {
                                downloadLog(taskId, "Stream resolution error for $candidate: ${e.message}")
                            }
                        }

                        val streamInfo = resolvedStreamInfo
                        if (streamInfo == null || streamInfo.url.isNullOrBlank()) {
                            abortDownload(taskId, "no stream from $server or backups")
                            return@launch
                        }

                        m3u8Url = streamInfo.url
                        currentHeaders = (taskHeaders ?: emptyMap()).toMutableMap()
                        streamInfo.headers?.Referer?.let { currentHeaders["Referer"] = it }
                        streamInfo.headers?.userAgent?.let { currentHeaders["User-Agent"] = it }
                        streamInfo.headers?.Origin?.let { currentHeaders["Origin"] = it }
                        mergeSubtitleTracks(BatchSubtitleExtract.trackUrls(resolvedStreamData, m3u8Url = m3u8Url))
                    }
                }

                // Flix's watch flow supplies these headers, but downloads can also start from
                // prefetched streams (or a saved download task) where that header map is empty.
                // The Flix CDN returns 403 for playlists, AES keys, and segments without its
                // site Referer. Detect by both server id and URL because the UI label is “home”.
                val isFlixDownload = server.contains("flix", ignoreCase = true) ||
                    m3u8Url.contains("flixcloud", ignoreCase = true) ||
                    m3u8Url.contains("rundowncdn", ignoreCase = true) ||
                    m3u8Url.contains("slopnet", ignoreCase = true)
                if (isFlixDownload) {
                    currentHeaders["Referer"] = "https://flixcloud.cc/"
                    currentHeaders["Origin"] = "https://flixcloud.cc"
                    currentHeaders.putIfAbsent(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36",
                    )
                }

                assertTaskActive(taskId)
                waitWhilePaused(taskId)

                updateTask(taskId) {
                    it.copy(
                        streamUrl = m3u8Url,
                        serverId = server,
                        anilistId = anilistId,
                        selectedSubtitleLabels = subtitleLabels,
                        audioLang = audioLang,
                        preferBatchDub = preferBatchDub,
                        headers = currentHeaders,
                    )
                }
                downloadLog(
                    taskId,
                    "stream server=$server urlHost=${urlHost(m3u8Url)} parallel=${task.useParallelSegments} headers=${
                        currentHeaders.keys.joinToString(
                            ","
                        )
                    }",
                )

                // All partial files stay in app-owned work storage until the final publish succeeds.
                val workDir = prepareTaskWorkDir(taskId, task.workDir, resetPublishedPaths = true)
                val epDir = workDir

                if (m3u8Url.contains(".mpd", ignoreCase = true)) {
                    abortDownload(
                        taskId,
                        "DASH (.mpd) downloads are not supported yet. Try another quality or server (HLS .m3u8 / progressive MP4).",
                    )
                    return@launch
                }

                // Some providers return a direct video file (MP4) instead of an HLS playlist.
                val probe = probeDirectMp4(m3u8Url, currentHeaders)
                if (probe.isDirectMp4) {
                    val outputPath = "$workDir/${buildCompletedFileName(task.title, task.episodeNumber, "mp4")}"
                    val downloaded = downloadDirectMp4(taskId, m3u8Url, currentHeaders, outputPath, probe.contentLength)
                    if (!downloaded) return@launch
                    assertTaskActive(taskId)
                    completeDownloadedFile(
                        taskId = taskId,
                        videoPath = outputPath,
                        videoMimeType = "video/mp4",
                        sidecarPaths = emptyList(),
                    )
                    return@launch
                }

                // 2. Parse master playlist (video + optional embedded subtitle tracks)
                updateTask(taskId) { it.copy(status = "Parsing playlist...") }
                val legacyForRemuxGuess = server.endsWith("-dub", ignoreCase = true)
                val apiServerForRemux = if (legacyForRemuxGuess) server.dropLast(4) else server

                // flixcloud may serve the master XOR-masked (embed-flow tokens); decode to plain m3u8.
                val fetchedMaster = httpClient.get(m3u8Url) {
                    currentHeaders.forEach { (k, v) -> header(k, v) }
                }.bodyAsText()
                val decodedMaster = HlsPngTsStrip.flixMaskedPlaylistToPlain(fetchedMaster) ?: fetchedMaster
                val selectedMaster = HlsPngTsStrip.selectHlsMasterVariant(decodedMaster, m3u8Url)
                val masterPlaylistUrl = selectedMaster?.second ?: m3u8Url.substringBefore('#')
                val masterPlaylist = selectedMaster?.first ?: decodedMaster

                val subsToDownload = mutableListOf<Pair<String, String>>()
                updateTask(taskId) { it.copy(status = "Downloading subtitles...") }
                val labelSet = subtitleLabels.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
                val filteredSubtitleTracks = if (labelSet.isNotEmpty()) {
                    val matched = apiSubtitleTracks.filter { (_, label) ->
                        label.trim().lowercase() in labelSet
                    }
                    // If labels were requested but none matched (e.g. "English" vs "eng"), keep all tracks
                    // so softsubs still download for mewstream-family servers.
                    if (matched.isNotEmpty()) matched else apiSubtitleTracks
                } else {
                    apiSubtitleTracks
                }
                downloadLog(
                    taskId,
                    "subtitle sources: apiTracks=${apiSubtitleTracks.size} filtered=${filteredSubtitleTracks.size} subtitleLabels=${subtitleLabels} headers=${currentHeaders.keys.joinToString(",")}",
                )
                collectDownloadedSubtitles(
                    epDir = epDir,
                    apiSubtitleTracks = filteredSubtitleTracks,
                    masterPlaylistUrl = masterPlaylistUrl,
                    masterPlaylist = masterPlaylist,
                    headers = currentHeaders,
                    out = subsToDownload,
                )
                downloadLog(taskId, "subtitle download done: downloaded ${subsToDownload.size} subtitle files")

                // 3. Download Video & Audio

                val audioPlaylistUrl = parseAudioPlaylistUrl(
                    masterPlaylistUrl, masterPlaylist,
                    audioLang ?: if (preferBatchDub || legacyForRemuxGuess) "eng" else "jpn",
                )
                val videoPlaylistUrl = getFinalPlaylistUrl(masterPlaylistUrl, masterPlaylist)

                val videoPlaylistText = httpClient.get(videoPlaylistUrl) {
                    currentHeaders.forEach { (k, v) -> header(k, v) }
                }.bodyAsText()
                // A masked (base64 XOR) variant playlist would hide its #EXT-X-KEY/MAP tags; decode first.
                val videoPlaylistPlain = HlsPngTsStrip.flixMaskedPlaylistToPlain(videoPlaylistText) ?: videoPlaylistText

                require(videoPlaylistPlain.trimStart().startsWith("#EXTM3U")) { "Invalid video playlist" }
                val audioPlaylistPlain = audioPlaylistUrl?.let { url ->
                    val response = httpClient.get(url) {
                        currentHeaders.forEach { (k, v) -> header(k, v) }
                    }
                    check(response.status.isSuccess()) { "Audio playlist HTTP ${response.status.value}" }
                    val body = response.bodyAsText()
                    (HlsPngTsStrip.flixMaskedPlaylistToPlain(body) ?: body).also {
                        require(it.trimStart().startsWith("#EXTM3U")) { "Invalid audio playlist" }
                    }
                }
                val isEncrypted = videoPlaylistPlain.contains("#EXT-X-KEY") || masterPlaylist.contains("#EXT-X-KEY") ||
                    audioPlaylistPlain?.contains("#EXT-X-KEY") == true
                val fmp4LikePlaylist = videoPlaylistPlain.contains("#EXT-X-MAP", ignoreCase = true) ||
                        videoPlaylistPlain.lines().any { line ->
                            val l = line.trim()
                            l.isNotEmpty() && !l.startsWith("#") &&
                                    (l.endsWith(".m4s", ignoreCase = true) ||
                                            l.endsWith(".mp4", ignoreCase = true))
                        }

                /** fMP4/Suzu HLS: desktop muxes from playlist URLs; Android always segments + Media3 export (no native FFmpeg). */
                val useHlsUrlRemux = !isAndroidPlatform && !isEncrypted && (
                        fmp4LikePlaylist || apiServerForRemux.equals("suzu", ignoreCase = true)
                        )

                val parsedVideoSegments = parseSegments(videoPlaylistUrl, videoPlaylistPlain)
                val videoSegments = if (isEncrypted || useHlsUrlRemux) emptyList<String>()
                else parsedVideoSegments

                val audioSegments = if (audioPlaylistUrl != null && audioPlaylistPlain != null) {
                    parseSegments(audioPlaylistUrl, audioPlaylistPlain).also {
                        require(it.isNotEmpty()) { "Audio playlist has no segments" }
                    }
                } else emptyList()

                if (videoSegments.isEmpty() && !isEncrypted && !useHlsUrlRemux) {
                    abortDownload(taskId, "no video segments")
                    return@launch
                }
                downloadLog(
                    taskId,
                    "playlist encrypted=$isEncrypted fmp4=$fmp4LikePlaylist urlRemux=$useHlsUrlRemux videoSegments=${videoSegments.size} audioSegments=${audioSegments.size}",
                )

                val rawVideoPath = "$epDir/video_raw.ts"
                val rawAudioPath = "$epDir/audio_raw.ts"
                val finalOutputPath = buildDownloadOutputPath(epDir, task.title, task.episodeNumber)

                var totalBytesDownloaded = listOf(rawVideoPath, rawAudioPath)
                    .sumOf { path -> if (KmpFileSystem.exists(path)) fileSize(path) else 0L }
                var lastMeasureTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
                var bytesSinceLastMeasure = 0L

                // Download Video — skip concat when FFmpeg will demux HLS from URLs (encrypted, fMP4/Suzu, …)
                if (!isEncrypted && !useHlsUrlRemux) {
                    // Auto-enable parallel for servers known to have many tiny segments
                    // (anitaku via ibyteimg / aniko-sc via ipstatp / nekostream).
                    // Check if segments are on a CDN that can handle high parallelism.
                    val useParallel = task.useParallelSegments ||
                            videoSegments.size > 50 ||
                            videoSegments.any { HlsPngTsStrip.isDisguisedTsCdnHost(it) } ||
                            apiServerForRemux.equals("anitaku", ignoreCase = true)
                    if (useParallel != task.useParallelSegments) {
                        downloadLog(taskId, "auto-parallel: segments=${videoSegments.size} force=true")
                    }
                    val videoStart = resumeVideoSegments.coerceIn(0, videoSegments.size)
                    if (videoStart > 0) {
                        downloadLog(taskId, "resuming video from segment $videoStart/${videoSegments.size}")
                    }
                    downloadHlsSegmentsToFile(
                        taskId = taskId,
                        segments = videoSegments,
                        headers = currentHeaders,
                        outputPath = rawVideoPath,
                        statusPrefix = "Downloading Video",
                        progressOffset = 0,
                        totalSegments = videoSegments.size + audioSegments.size,
                        parallel = useParallel,
                        startIndex = videoStart,
                        onCompletedCount = { count ->
                            updateTask(taskId, persist = count % 5 == 0 || count >= videoSegments.size) {
                                it.copy(completedVideoSegments = count)
                            }
                        },
                    ) { index, bytes, speed ->
                        totalBytesDownloaded += bytes
                        bytesSinceLastMeasure += bytes
                        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                        val diff = now - lastMeasureTime
                        if (diff >= 1000) {
                            val measuredSpeed =
                                if (speed > 0.0) speed else bytesSinceLastMeasure.toDouble() / (diff / 1000.0)
                            val completed = index + 1
                            val remainingBytes = (videoSegments.size + audioSegments.size - completed) *
                                    (totalBytesDownloaded.toDouble() / completed.coerceAtLeast(1))
                            updateTask(taskId, persist = false) {
                                it.copy(
                                    downloadSpeed = formatSpeed(measuredSpeed),
                                    eta = formatEta(if (measuredSpeed > 0) (remainingBytes / measuredSpeed).toInt() else 0),
                                    downloadedBytes = totalBytesDownloaded,
                                    totalBytes = (totalBytesDownloaded + remainingBytes.toLong()).coerceAtLeast(totalBytesDownloaded),
                                )
                            }
                            lastMeasureTime = now
                            bytesSinceLastMeasure = 0
                        }
                    }
                } else if (isEncrypted || useHlsUrlRemux) {
                    updateTask(taskId) { it.copy(status = "Downloading Stream (HLS)...", progress = 0.5f) }
                }

                // Download Audio if separate (Skip if encrypted or URL remux — FFmpeg pulls alternate audio playlists)
                if (audioSegments.isNotEmpty() && !isEncrypted && !useHlsUrlRemux) {
                    val audioStart = resumeAudioSegments.coerceIn(0, audioSegments.size)
                    downloadHlsSegmentsToFile(
                        taskId = taskId,
                        segments = audioSegments,
                        headers = currentHeaders,
                        outputPath = rawAudioPath,
                        statusPrefix = "Downloading Audio",
                        progressOffset = videoSegments.size,
                        totalSegments = videoSegments.size + audioSegments.size,
                        parallel = task.useParallelSegments,
                        startIndex = audioStart,
                        onCompletedCount = { count ->
                            updateTask(taskId, persist = count % 5 == 0 || count >= audioSegments.size) {
                                it.copy(completedAudioSegments = count)
                            }
                        },
                    ) { index, bytes, speed ->
                        totalBytesDownloaded += bytes
                        val completed = videoSegments.size + index + 1
                        val allSegments = (videoSegments.size + audioSegments.size).coerceAtLeast(1)
                        val estimatedTotal = if (completed > 0) {
                            (totalBytesDownloaded.toDouble() * allSegments / completed).toLong()
                        } else {
                            totalBytesDownloaded
                        }
                        updateTask(taskId, persist = false) {
                            it.copy(
                                downloadedBytes = totalBytesDownloaded,
                                totalBytes = estimatedTotal.coerceAtLeast(totalBytesDownloaded),
                                downloadSpeed = if (speed > 0.0) formatSpeed(speed) else it.downloadSpeed,
                            )
                        }
                    }
                }

                // 4. Muxing. On Android, encrypted/remote HLS is downloaded by FFmpeg during
                // this step, so do not present it as nearly finished before bytes are pulled.
                val remoteHlsExport = isAndroidPlatform && (isEncrypted || useHlsUrlRemux)
                val muxStatus = when {
                    remoteHlsExport -> "Downloading stream: 0%"
                    isAndroidPlatform -> "Finalizing download..."
                    else -> "Muxing into MKV..."
                }
                val muxProgress = if (remoteHlsExport) 0f else 0.99f
                updateTask(taskId) { it.copy(status = muxStatus, progress = muxProgress, downloadSpeed = "", eta = "") }

                val muxVideoSource = when {
                    isEncrypted || useHlsUrlRemux -> videoPlaylistUrl
                    else -> rawVideoPath
                }
                val muxAudioSource =
                    if (isEncrypted || useHlsUrlRemux) {
                        audioPlaylistUrl?.takeIf { audioSegments.isNotEmpty() }
                    } else if (audioSegments.isNotEmpty()) {
                        rawAudioPath
                    } else null
                val remoteHlsVideoSegmentCount = parsedVideoSegments.size.takeIf { remoteHlsExport }
                val remoteHlsAudioSegmentCount = audioSegments.size.takeIf { remoteHlsExport }
                val remoteHlsSegmentCount = (remoteHlsVideoSegmentCount ?: 0) + (remoteHlsAudioSegmentCount ?: 0)

                val preferLocalTsRemux = HlsPngTsStrip.prefersLocalSegmentMux(
                    masterUrl = m3u8Url,
                    segmentUrls = videoSegments,
                    apiServer = apiServerForRemux,
                )
                downloadLog(
                    taskId,
                    "finalising android=$isAndroidPlatform apiServer=$apiServerForRemux preferLocalTsRemux=$preferLocalTsRemux videoSource=${
                        if (muxVideoSource.startsWith(
                                "http"
                            )
                        ) "remote:${urlHost(muxVideoSource)}" else "local"
                    } audio=${muxAudioSource != null} subtitles=${subsToDownload.size}",
                )

                val muxSuccess = muxToMkv(
                    videoPath = muxVideoSource,
                    audioPath = muxAudioSource,
                    subtitles = subsToDownload,
                    fonts = emptyList(),
                    metadataPath = null,
                    outputPath = finalOutputPath,
                    inputHeaders = currentHeaders,
                    masterPlaylistUrl = m3u8Url,
                    preferLocalTsRemux = preferLocalTsRemux,
                    remoteHlsVideoSegmentCount = remoteHlsVideoSegmentCount,
                    remoteHlsAudioSegmentCount = remoteHlsAudioSegmentCount,
                    onRemoteHlsSegmentProgress = if (remoteHlsExport && remoteHlsSegmentCount > 0) { completedSegments, totalSegments ->
                        val complete = completedSegments >= totalSegments
                        val progress = if (complete) 0.99f else {
                            (completedSegments.toFloat() / totalSegments.coerceAtLeast(1)) * 0.98f
                        }
                        val percent = (progress * 100).toInt().coerceIn(0, 98)
                        updateTask(taskId, persist = false) {
                            it.copy(
                                status = if (complete) "Finalizing download..." else "Downloading stream: $percent%",
                                progress = progress,
                            )
                        }
                    } else null,
                )

                assertTaskActive(taskId)
                if (muxSuccess) {
                    val outputSize = fileSize(finalOutputPath)
                    downloadLog(taskId, "finalising ok output=$finalOutputPath size=$outputSize")
                    completeDownloadedFile(
                        taskId = taskId,
                        videoPath = finalOutputPath,
                        videoMimeType = "video/x-matroska",
                        sidecarPaths = subsToDownload.map { it.first },
                    )
                } else {
                    downloadLog(taskId, "finalising FAILED output=$finalOutputPath")
                    abortDownload(taskId, "finalizing failed")
                }
            } catch (e: TimeoutCancellationException) {
                if (!isTaskCancelled(taskId)) {
                    abortDownload(taskId, "timed out while downloading")
                }
            } catch (e: CancellationException) {
                // Soft-pause keeps the job alive; hard cancel / pauseAll removes or marks paused first.
                downloadLog(taskId, "cancelled (removed=${isTaskCancelled(taskId)})")
                if (!isTaskCancelled(taskId)) {
                    val current = tasks.value.find { it.id == taskId }
                    if (current != null && !isDownloadFinished(current.status)) {
                        updateTask(taskId) {
                            it.copy(isPaused = true, status = "Paused", job = null)
                        }
                    }
                }
                throw e
            } catch (e: Exception) {
                if (isTaskCancelled(taskId)) return@launch
                val message = e.message ?: "Unknown error"
                val reason = if (message.contains("EPERM") || message.contains("Permission denied")) {
                    "permission denied — try using the Downloads folder"
                } else {
                    message
                }
                abortDownload(taskId, reason)
            }
        }
        registerJob(taskId, job)
    }

    private fun prepareTaskWorkDir(
        taskId: String,
        existingWorkDir: String?,
        resetPublishedPaths: Boolean = true,
    ): String {
        val workDir = existingWorkDir?.takeIf { it.isNotBlank() } ?: getDownloadWorkDirectory(taskId)
        KmpFileSystem.createDirectories(workDir)
        updateTask(taskId) {
            it.copy(
                workDir = workDir,
                localPath = if (resetPublishedPaths) null else it.localPath,
                localSizeBytes = if (resetPublishedPaths) 0L else it.localSizeBytes,
                sidecarPaths = if (resetPublishedPaths) emptyList() else it.sidecarPaths,
            )
        }
        return workDir
    }

    private suspend fun completeDownloadedFile(
        taskId: String,
        videoPath: String,
        videoMimeType: String,
        sidecarPaths: List<String>,
    ) {
        val task = tasks.value.find { it.id == taskId } ?: return
        val sizeBytes = fileSize(videoPath)
        // Reject empty or trivially small files — muxing produced garbage
        if (sizeBytes <= 1024L) {
            downloadLog(taskId, "final file too small ($sizeBytes bytes) — mux produced garbage, aborting")
            abortDownload(taskId, "muxed output is empty")
            return
        }
        val downloadRoot = AppComponent.settingsStore.downloadPathFlow.first()
        // Must use MediaPaths.fileName — Windows work paths use `\`, and substringAfterLast('/')
        // would keep the full absolute path as the "name", so publish never lands under the user folder.
        val ext = MediaPaths.fileName(videoPath).substringAfterLast('.', "mkv")
        val videoFileName = MediaPaths.sanitizeDownloadFileName(
            MediaPaths.fileName(videoPath).ifBlank {
                buildCompletedFileName(task.title, task.episodeNumber, ext)
            },
            fallback = buildCompletedFileName(task.title, task.episodeNumber, ext),
        )
        downloadLog(
            taskId,
            "publishing video name=$videoFileName size=$sizeBytes root=${downloadRoot.ifBlank { "(default)" }}",
        )
        val publishedVideo = publishCompletedDownloadFile(
            tempPath = videoPath,
            fileName = videoFileName,
            mimeType = videoMimeType,
            animeId = task.animeId,
            episodeNumber = task.episodeNumber,
            downloadRoot = downloadRoot,
        )
        if (publishedVideo == null) {
            abortDownload(taskId, "failed to publish final file to download folder")
            return
        }

        // Per-sidecar: keep published URI when possible, otherwise retain the work-dir path.
        // Do NOT drop unpublishable sidecars when a sibling publish succeeds (old ifEmpty bug).
        val videoBaseName = MediaPaths.fileName(publishedVideo).substringBeforeLast('.')
            .ifBlank { MediaPaths.fileName(videoPath).substringBeforeLast('.') }
        val publishedSidecars = sidecarPaths.mapNotNull { sidecar ->
            val originalName = MediaPaths.fileName(sidecar)
            val ext = originalName.substringAfterLast('.', "vtt").ifBlank { "vtt" }
            val labelHint = originalName
                .substringBeforeLast('.')
                .replace(Regex("""(?i)^subtitle[_\-\s]*"""), "")
                .ifBlank { "und" }
            val name = MediaPaths.sanitizeDownloadFileName(
                sidecarFileName(videoBaseName, labelHint, ext),
                fallback = "$videoBaseName.$ext",
            )
            val published = publishSidecarNextToVideo(
                tempPath = sidecar,
                videoPublishedPath = publishedVideo,
                fileName = name,
                mimeType = subtitleMimeType(name),
                animeId = task.animeId,
                episodeNumber = task.episodeNumber,
                downloadRoot = downloadRoot,
            )
            when {
                published != null -> published
                fileSize(sidecar) > 0L -> {
                    downloadLog(taskId, "subtitle publish failed for $name — keeping work path for offline load")
                    sidecar
                }
                else -> {
                    downloadLog(taskId, "subtitle missing after download: $name")
                    null
                }
            }
        }

        // Only wipe work dir after video is published; keep if we still depend on work paths
        // (unpublishable softsubs live under download_work until next successful publish).
        val workDirStillNeeded = publishedSidecars.any { p ->
            task.workDir?.let { wd -> p.startsWith(wd) } == true ||
                (!p.startsWith("content://") && p.contains("download_work"))
        }
        if (!workDirStillNeeded) {
            task.workDir?.let { deleteDownloadWorkDirectory(it) }
        }

        updateTask(taskId) {
            it.copy(
                status = "Finished",
                progress = 1f,
                localPath = publishedVideo,
                localSizeBytes = sizeBytes,
                downloadedBytes = sizeBytes,
                totalBytes = sizeBytes,
                sidecarPaths = publishedSidecars,
                isPaused = false,
                downloadSpeed = "",
                eta = "",
                job = null,
                workDir = if (workDirStillNeeded) it.workDir else null,
                completedVideoSegments = 0,
                completedAudioSegments = 0,
            )
        }
        downloadLog(
            taskId,
            "complete video=$publishedVideo sidecars=${publishedSidecars.size}/${sidecarPaths.size}",
        )
    }

    private fun buildCompletedFileName(title: String, episodeNumber: Int, extension: String): String {
        val safeTitle = title.replace("[^A-Za-z0-9 ]".toRegex(), "").trim().ifBlank { "Episode" }
        val ext = extension.trimStart('.').ifBlank { "mkv" }
        return "${safeTitle}_Ep_$episodeNumber.$ext"
    }

    private fun sidecarFileName(videoBase: String, label: String, ext: String): String {
        val lang = label.replace("[^A-Za-z0-9]+".toRegex(), "_").trim('_').ifBlank { "und" }
        val base = videoBase.ifBlank { "episode" }
        val cleanExt = ext.trimStart('.').ifBlank { "vtt" }
        return "$base.$lang.$cleanExt"
    }

    private fun subtitleMimeType(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "vtt" -> "text/vtt"
            "srt" -> "application/x-subrip"
            "ass", "ssa" -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    private data class DirectMp4Probe(
        val isDirectMp4: Boolean,
        val contentLength: Long,
    )

    private fun urlPathEndsWithMp4(url: String): Boolean {
        val normalized = url.substringBefore('#').substringBefore('?').lowercase()
        return normalized.endsWith(".mp4")
    }

    private fun directMp4Headers(headers: Map<String, String>): Map<String, String> {
        if (headers.keys.any { it.equals("User-Agent", ignoreCase = true) }) return headers
        return headers + ("User-Agent" to DIRECT_MP4_USER_AGENT)
    }

    private suspend fun probeDirectMp4(url: String, headers: Map<String, String>): DirectMp4Probe {
        val byPath = urlPathEndsWithMp4(url)
        return try {
            withTimeoutOrNull(DIRECT_MP4_PROBE_TIMEOUT_MS) {
                val response = httpClient.head(url) {
                    headers.forEach { (k, v) -> header(k, v) }
                }
                val contentType = response.headers["Content-Type"]
                    ?.substringBefore(';')
                    ?.trim()
                    ?.lowercase()
                    .orEmpty()
                val byContentType =
                    contentType == "video/mp4" || contentType == "application/octet-stream"
                val contentLength = response.headers["Content-Length"]?.toLongOrNull()?.takeIf { it > 0L } ?: -1L
                DirectMp4Probe(isDirectMp4 = byPath || byContentType, contentLength = contentLength)
            } ?: DirectMp4Probe(isDirectMp4 = byPath, contentLength = -1L)
        } catch (_: Exception) {
            DirectMp4Probe(isDirectMp4 = byPath, contentLength = -1L)
        }
    }

    private suspend fun downloadDirectMp4(
        taskId: String,
        url: String,
        headers: Map<String, String>,
        outputPath: String,
        contentLengthFromHead: Long,
    ): Boolean {
        assertTaskActive(taskId)
        val existingBytes = if (KmpFileSystem.exists(outputPath)) fileSize(outputPath) else 0L
        val canResume = existingBytes > 1024L
        updateTask(taskId) {
            it.copy(
                status = if (canResume) "Resuming direct MP4..." else "Preparing direct MP4...",
                progress = if (canResume && contentLengthFromHead > 0L) {
                    (existingBytes.toFloat() / contentLengthFromHead.toFloat()).coerceIn(0f, 0.99f)
                } else {
                    it.progress
                },
            )
        }
        return try {
            var httpOk = false
            downloadLog(
                taskId,
                "direct MP4 GET start host=${urlHost(url)} resumeFrom=$existingBytes",
            )
            val requestHeaders = headers.toMutableMap()
            if (canResume) {
                requestHeaders["Range"] = "bytes=$existingBytes-"
            }
            httpClient.prepareGet(url) {
                timeout {
                    requestTimeoutMillis = Long.MAX_VALUE
                    socketTimeoutMillis = 120_000
                }
                requestHeaders.forEach { (k, v) -> header(k, v) }
            }.execute { response ->
                downloadLog(taskId, "direct MP4 GET status=${response.status.value}")
                val status = response.status.value
                // 200 = full body (server ignored Range), 206 = partial.
                if (status != 200 && status != 206) {
                    if (!isTaskCancelled(taskId)) {
                        abortDownload(taskId, "HTTP $status")
                    }
                    return@execute
                }
                httpOk = true
                val append = status == 206 && canResume
                val expectedLength = when {
                    contentLengthFromHead > 0L -> contentLengthFromHead
                    status == 206 -> {
                        val range = response.headers["Content-Range"]
                        range?.substringAfter('/')?.toLongOrNull()?.takeIf { it > 0L } ?: -1L
                    }
                    else -> response.headers["Content-Length"]?.toLongOrNull()?.takeIf { it > 0L } ?: -1L
                }
                val startBytes = if (append) existingBytes else 0L
                updateTask(taskId, persist = false) {
                    it.copy(
                        downloadedBytes = startBytes,
                        totalBytes = expectedLength.takeIf { length -> length > 0L } ?: it.totalBytes,
                    )
                }

                val sink = KmpFileSystem.sink(outputPath, append = append).buffer()
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(MP4_BUFFER_SIZE)
                var bytesDownloaded = startBytes
                var lastPercent = -1
                var lastUiUpdateAt = 0L

                try {
                    while (true) {
                        waitWhilePaused(taskId)

                        val read = channel.readAvailable(buffer)
                        if (read == -1) break
                        if (read == 0) {
                            delay(8)
                            continue
                        }

                        sink.write(buffer, offset = 0, byteCount = read)
                        bytesDownloaded += read

                        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                        if (expectedLength > 0L) {
                            val percent = ((bytesDownloaded * 100) / expectedLength).toInt().coerceIn(0, 100)
                            if (percent != lastPercent && (now - lastUiUpdateAt) >= 200L) {
                                updateTask(taskId, persist = false) {
                                    it.copy(
                                        progress = (percent / 100f).coerceAtMost(0.99f),
                                        status = "Downloading... $percent%",
                                        downloadedBytes = bytesDownloaded,
                                        totalBytes = expectedLength,
                                    )
                                }
                                lastPercent = percent
                                lastUiUpdateAt = now
                            }
                        } else if ((now - lastUiUpdateAt) >= 500L) {
                            updateTask(taskId, persist = false) {
                                it.copy(status = "Downloading...", downloadedBytes = bytesDownloaded)
                            }
                            lastUiUpdateAt = now
                        }
                    }
                } finally {
                    try {
                        sink.flush()
                    } catch (_: Exception) {
                    }
                    sink.close()
                }
            }

            if (!httpOk) return false
            assertTaskActive(taskId)

            updateTask(taskId) {
                it.copy(
                    progress = 0.99f,
                    status = "Finalizing download...",
                    downloadedBytes = fileSize(outputPath).coerceAtLeast(it.downloadedBytes),
                )
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTaskCancelled(taskId)) {
                abortDownload(taskId, e.message ?: "unknown error")
            }
            false
        }
    }

    private fun parseAudioPlaylistUrl(baseUrl: String, content: String, targetLang: String): String? {
        val lines = content.lines()
        val mediaLine = lines.find {
            it.startsWith("#EXT-X-MEDIA:TYPE=AUDIO") && (it.contains("LANGUAGE=\"$targetLang\"") || it.contains(
                "LANGUAGE=\"$targetLang-",
                true
            ))
        }
            ?: lines.find { it.startsWith("#EXT-X-MEDIA:TYPE=AUDIO") && it.contains("DEFAULT=YES") }

        if (mediaLine != null) {
            val uriMatch = Regex("URI=\"([^\"]+)\"").find(mediaLine)
            val uri = uriMatch?.groupValues?.get(1)
            if (uri != null) {
                return HlsPngTsStrip.resolvePlaylistUrl(baseUrl, uri)
            }
        }
        return null
    }

    private fun getFinalPlaylistUrl(baseUrl: String, content: String): String {
        if (content.contains("#EXT-X-STREAM-INF")) {
            val lines = content.lines()
            val variantLine = lines.firstOrNull { it.isNotBlank() && !it.startsWith("#") }
            if (variantLine != null) {
                return HlsPngTsStrip.resolvePlaylistUrl(baseUrl, variantLine)
            }
        }
        return baseUrl
    }

    private suspend fun fetchHlsSegmentBytes(
        segmentUrl: String,
        headers: Map<String, String>,
    ): ByteArray {
        val requestHeaders = headers.toMutableMap()
        if (!requestHeaders.containsKey("Origin")) {
            requestHeaders["Referer"]?.let { requestHeaders["Origin"] = it }
        }
        var lastError: Exception? = null
        repeat(SEGMENT_MAX_RETRIES) { attempt ->
            try {
                val raw = withTimeout(SEGMENT_FETCH_TIMEOUT_MS) {
                    httpClient.get(segmentUrl) {
                        timeout {
                            requestTimeoutMillis = SEGMENT_FETCH_TIMEOUT_MS
                            socketTimeoutMillis = SEGMENT_FETCH_TIMEOUT_MS
                        }
                        requestHeaders.forEach { (k, v) -> header(k, v) }
                    }.readRawBytes()
                }
                if (raw.isEmpty()) {
                    throw IllegalStateException("empty segment body")
                }
                return HlsPngTsStrip.stripSegmentPayloadIfNeeded(segmentUrl, raw)
            } catch (e: TimeoutCancellationException) {
                // Segment timeout is retriable — do not treat as job cancellation.
                lastError = e
                if (attempt < SEGMENT_MAX_RETRIES - 1) {
                    delay(400L * (attempt + 1))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < SEGMENT_MAX_RETRIES - 1) {
                    delay(400L * (attempt + 1))
                }
            }
        }
        throw lastError ?: IllegalStateException("segment fetch failed")
    }

    private suspend fun waitWhilePaused(taskId: String) {
        while (true) {
            assertTaskActive(taskId)
            coroutineContext.ensureActive()
            val paused = tasks.value.find { it.id == taskId }?.isPaused == true
            if (!paused) return
            delay(250)
        }
    }

    private suspend fun downloadHlsSegmentsToFile(
        taskId: String,
        segments: List<String>,
        headers: Map<String, String>,
        outputPath: String,
        statusPrefix: String,
        progressOffset: Int,
        totalSegments: Int,
        parallel: Boolean,
        startIndex: Int = 0,
        onCompletedCount: (completedCount: Int) -> Unit = {},
        onSegmentWritten: (index: Int, bytes: Long, speed: Double) -> Unit = { _, _, _ -> },
    ) {
        if (segments.isEmpty()) return
        // Use higher concurrency for CDNs with 80+ tiny 5-15s segments (anitaku ibyteimg, aniko-sc ipstatp).
        // These CDNs serve static files behind Cloudflare, so many parallel connections are fine.
        val highSegmentCount = segments.size > 80 || segments.any { HlsPngTsStrip.isDisguisedTsCdnHost(it) }
        val concurrency = when {
            !parallel -> 1
            highSegmentCount -> HIGH_SEGMENT_PARALLELISM
            isAndroidPlatform -> ANDROID_HLS_PARALLELISM
            else -> DESKTOP_HLS_PARALLELISM
        }
        if (concurrency > 1 && segments.size > 50) {
            println("[Download][$taskId] using concurrency=$concurrency for ${segments.size} segments")
        }

        val safeStart = startIndex.coerceIn(0, segments.size)
        val partialExists = safeStart > 0 &&
            KmpFileSystem.exists(outputPath) &&
            fileSize(outputPath) > 0L
        val effectiveStart = if (partialExists) safeStart else 0
        if (safeStart > 0 && !partialExists) {
            downloadLog(taskId, "partial missing for $outputPath — restarting segments from 0")
        }
        if (effectiveStart >= segments.size) {
            val progress = (progressOffset + segments.size).toFloat() / totalSegments.coerceAtLeast(1)
            updateTask(taskId, persist = false) {
                it.copy(status = "$statusPrefix: 100%", progress = progress.coerceAtMost(0.99f))
            }
            onCompletedCount(segments.size)
            return
        }

        val sink = KmpFileSystem.sink(outputPath, append = effectiveStart > 0).buffer()
        var lastMeasureTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
        var bytesSinceLastMeasure = 0L
        try {
            // Seed progress UI for resumes so the bar doesn't jump back to 0%.
            if (effectiveStart > 0) {
                val seeded = (progressOffset + effectiveStart).toFloat() / totalSegments.coerceAtLeast(1)
                updateTask(taskId, persist = false) {
                    it.copy(
                        status = "$statusPrefix: ${(seeded * 100).toInt()}%",
                        progress = seeded.coerceAtMost(0.99f),
                    )
                }
            }

            var index = effectiveStart
            while (index < segments.size) {
                waitWhilePaused(taskId)

                // Fetch up to [concurrency] segments as children of this coroutine so cancel
                // propagates (previously scope.async orphans kept running after pause/cancel).
                val window = segments.drop(index).take(concurrency)
                val fetched = coroutineScope {
                    window.mapIndexed { windowIndex, segmentUrl ->
                        async {
                            waitWhilePaused(taskId)
                            val segmentIndex = index + windowIndex
                            segmentIndex to fetchHlsSegmentBytes(segmentUrl, headers)
                        }
                    }.awaitAll()
                }.sortedBy { it.first }

                for ((segmentIndex, bytes) in fetched) {
                    waitWhilePaused(taskId)
                    sink.write(bytes)
                    // Flush periodically so a crash mid-batch keeps resumeable bytes on disk.
                    if ((segmentIndex + 1) % 8 == 0 || segmentIndex + 1 >= segments.size) {
                        sink.flush()
                    }
                    bytesSinceLastMeasure += bytes.size

                    val completed = progressOffset + segmentIndex + 1
                    val progress = completed.toFloat() / totalSegments.coerceAtLeast(1)
                    val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    val diff = now - lastMeasureTime
                    val speed = if (diff >= 1000) {
                        (bytesSinceLastMeasure.toDouble() / (diff / 1000.0)).also {
                            lastMeasureTime = now
                            bytesSinceLastMeasure = 0
                        }
                    } else {
                        0.0
                    }
                    updateTask(taskId, persist = false) {
                        it.copy(
                            status = "$statusPrefix: ${(progress * 100).toInt()}%",
                            progress = progress.coerceAtMost(0.99f),
                        )
                    }
                    onCompletedCount(segmentIndex + 1)
                    onSegmentWritten(segmentIndex, bytes.size.toLong(), speed)
                }
                index += window.size
            }
        } finally {
            try {
                sink.flush()
            } catch (_: Exception) {
            }
            sink.close()
        }
    }

    private fun parseSegments(playlistUrl: String, content: String): List<String> {
        val segments = mutableListOf<String>()
        content.lines().forEach { line ->
            if (line.startsWith("#EXT-X-MAP", ignoreCase = true)) {
                val uri = Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.getOrNull(1)
                if (uri != null) {
                    segments.add(HlsPngTsStrip.resolvePlaylistUrl(playlistUrl, uri))
                }
            }
        }
        content.lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .forEach { line ->
                segments.add(HlsPngTsStrip.resolvePlaylistUrl(playlistUrl, line))
            }
        return segments
    }

    private fun parseSubtitlePlaylistUrls(baseUrl: String, content: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        content.lines().forEach { line ->
            if (!line.startsWith("#EXT-X-MEDIA:TYPE=SUBTITLES", ignoreCase = true)) return@forEach
            val uri = Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.getOrNull(1) ?: return@forEach
            val name = Regex("NAME=\"([^\"]+)\"").find(line)?.groupValues?.get(1) ?: "Subtitles"
            results.add(HlsPngTsStrip.resolvePlaylistUrl(baseUrl, uri) to name)
        }
        return results
    }

    private data class ExtensionDownloadStream(
        val url: String,
        val headers: MutableMap<String, String>,
        val subtitleTracks: List<Pair<String, String>>,
    )

    private suspend fun resolveExtensionDownloadStream(
        task: DownloadTask,
        server: String,
        preResolvedUrl: String?,
        taskHeaders: Map<String, String>?,
    ): ExtensionDownloadStream {
        val details = runCatching { infoService.getAnimeDetails(task.animeId) }.getOrNull()
        val titles = buildList {
            details?.title?.english?.takeIf { it.isNotBlank() }?.let(::add)
            details?.title?.romaji?.takeIf { it.isNotBlank() }?.let(::add)
            details?.title?.native?.takeIf { it.isNotBlank() }?.let(::add)
            details?.synonyms.orEmpty().filter { it.isNotBlank() }.let(::addAll)
            if (isEmpty()) add(task.title)
        }
        val synonyms = details?.synonyms.orEmpty().filter { it.isNotBlank() }
        val extensionResult = AppComponent.extensionManager.resolveStreamForEpisode(
            animeId = task.animeId,
            titles = titles.ifEmpty { listOf(task.animeId) },
            synonyms = synonyms,
            episodeNumber = task.episodeNumber,
            serverId = server,
        )
        val resolvedVideos = extensionResult.videos.map { it.resolvedForDownload() }
        val selected = when {
            !preResolvedUrl.isNullOrBlank() -> {
                val unwrapped = resolveBridgeProxyStreamUrl(preResolvedUrl, taskHeaders ?: emptyMap())
                resolvedVideos.firstOrNull { video ->
                    video.url == unwrapped.url || video.url == preResolvedUrl
                } ?: pickExtensionDownloadVideo(resolvedVideos)
            }

            else -> pickExtensionDownloadVideo(resolvedVideos)
        } ?: throw IllegalStateException("Extension returned no downloadable stream")

        val mergedHeaders = selected.headers.toMutableMap()
        taskHeaders?.forEach { (key, value) -> mergedHeaders.putIfAbsent(key, value) }
        // Pair order is (url, label) — matches BatchSubtitleExtract.trackUrls / collectDownloadedSubtitles.
        val subtitleTracks = extensionResult.videos
            .flatMap { it.subtitles }
            .mapNotNull { sub ->
                val url = sub.url.trim()
                if (url.isBlank()) null else url to (sub.label.ifBlank { "Default" })
            }
            .distinctBy { it.first }

        return ExtensionDownloadStream(
            url = selected.url,
            headers = mergedHeaders,
            subtitleTracks = subtitleTracks,
        )
    }

    private suspend fun collectDownloadedSubtitles(
        epDir: String,
        apiSubtitleTracks: List<Pair<String, String>>,
        masterPlaylistUrl: String,
        masterPlaylist: String,
        headers: Map<String, String>,
        out: MutableList<Pair<String, String>>,
    ) {
        val seen = mutableSetOf<String>()
        suspend fun addFromUrl(url: String, label: String) {
            val normalized = url.trim()
            if (normalized.isBlank() || normalized in seen) return
            seen.add(normalized)
            val saved = downloadSubtitleAsset(epDir, normalized, label, headers) ?: return
            out.add(saved)
        }

        var resolvedCount = 0
        apiSubtitleTracks.forEach { (url, label) ->
            val resolved = HlsPngTsStrip.resolvePlaylistUrl(masterPlaylistUrl, url)
            if (resolved.startsWith("http://") || resolved.startsWith("https://")) {
                addFromUrl(resolved, label)
                resolvedCount++
            } else {
                println("[Download] subtitle URL could not be resolved: url=$url resolved=$resolved label=$label")
            }
        }
        parseSubtitlePlaylistUrls(masterPlaylistUrl, masterPlaylist).forEach { (url, name) ->
            addFromUrl(url, name)
            resolvedCount++
        }
        if (resolvedCount == 0) {
            println("[Download] no subtitle URLs to download — apiTracks=${apiSubtitleTracks.size}")
        }
    }

    private suspend fun waitForTaskToSettle(taskId: String) {
        while (true) {
            val task = tasks.value.find { it.id == taskId }
            if (task == null || isDownloadFinished(task.status) || task.isPaused) return
            kotlinx.coroutines.delay(1000)
        }
    }

    private suspend fun downloadSubtitleAsset(
        epDir: String,
        url: String,
        label: String,
        headers: Map<String, String>,
    ): Pair<String, String>? {
        // URL must have a scheme for Ktor / java.net.URL to work.
        val effectiveUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else {
            println("[Download] subtitle URL is relative — cannot fetch: $url ($label)")
            return null
        }
        val requestHeaders = headers.toMutableMap()
        // lostproject / mewstream softsubs require the stream Referer (e.g. megaplay.buzz).
        // Do not invent Origin from Referer — some CF edges 403 when Origin is wrong.
        if (requestHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            requestHeaders["User-Agent"] =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        }
        return try {
            val rawBytes = httpClient.get(effectiveUrl) {
                requestHeaders.forEach { (k, v) -> header(k, v) }
            }.readRawBytes()
            if (rawBytes.isEmpty()) {
                println("[Download] subtitle empty body ($label)")
                return null
            }
            val head = rawBytes.decodeToString(0, minOf(rawBytes.size, 64))
            // Reject HTML error pages (403 challenge, etc.) that would pollute the sidecar.
            if (head.trimStart().startsWith("<!", ignoreCase = true) ||
                head.contains("<html", ignoreCase = true)
            ) {
                println("[Download] subtitle got HTML error page ($label) — check Referer/headers")
                return null
            }
            if (head.contains("#EXTM3U", ignoreCase = true)) {
                val bodyText = rawBytes.decodeToString()
                val segments = parseSegments(url, bodyText)
                if (segments.isEmpty()) return null
                val merged = buildString {
                    segments.forEach { segmentUrl ->
                        val part = httpClient.get(segmentUrl) {
                            requestHeaders.forEach { (k, v) -> header(k, v) }
                        }.bodyAsText()
                        append(part.trim())
                        append('\n')
                    }
                }
                val safeLabel = label.replace("[^A-Za-z0-9_]".toRegex(), "_").ifBlank { "Default" }
                val subFile = "$epDir/subtitle_$safeLabel.vtt"
                KmpFileSystem.write(subFile, merged.encodeToByteArray())
                println("[Download] subtitle saved: $subFile label=$label format=vtt (merged segments)")
                subFile to label
            } else {
                val ext = when {
                    url.contains(".vtt", ignoreCase = true) || head.startsWith("WEBVTT") -> "vtt"
                    url.contains(".srt", ignoreCase = true) -> "srt"
                    else -> "ass"
                }
                val safeLabel = label.replace("[^A-Za-z0-9_]".toRegex(), "_").ifBlank { "Default" }
                val subFile = "$epDir/subtitle_$safeLabel.$ext"
                KmpFileSystem.write(subFile, rawBytes)
                println("[Download] subtitle saved: $subFile label=$label format=$ext size=${rawBytes.size}")
                subFile to label
            }
        } catch (e: Exception) {
            println("[Download] subtitle fetch FAILED ($label): ${e.message}")
            null
        }
    }

    private fun formatSpeed(bytesPerSec: Double): String {
        return when {
            bytesPerSec >= 1024 * 1024 -> "${formatFloat(bytesPerSec / (1024 * 1024), 1)} MB/s"
            bytesPerSec >= 1024 -> "${formatFloat(bytesPerSec / 1024, 1)} KB/s"
            else -> "${formatFloat(bytesPerSec, 0)} B/s"
        }
    }

    private fun formatEta(seconds: Int): String {
        return when {
            seconds >= 3600 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m left"
            seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s left"
            else -> "${seconds}s left"
        }
    }

    fun pauseDownload(id: String) {
        val task = tasks.value.find { it.id == id } ?: return
        if (isDownloadFinished(task.status) || task.status.startsWith("Failed")) return
        // Soft-pause: keep the job alive so segment loops wait and resume without re-fetching.
        // Hard-cancel here was the main reason resume "did nothing" or restarted from 0%.
        if (isJobActive(id)) {
            updateTask(id) { it.copy(isPaused = true, status = "Paused") }
            downloadLog(id, "soft-paused (job still alive)")
            return
        }
        // No live job (process death / stuck Fetching stream) — mark paused for resume.
        updateTask(id) { it.copy(isPaused = true, status = "Paused", job = null) }
        downloadLog(id, "marked paused (no active job)")
    }

    /**
     * Pause every in-flight download (e.g. Android 15+ dataSync FGS timeout).
     * Cancels live jobs but leaves tasks + partial segment files resumable.
     */
    fun pauseAllActiveDownloads(statusMessage: String = "Paused — open app to resume") {
        val activeIds = tasks.value
            .filter { task ->
                !task.isPaused &&
                    !isDownloadFinished(task.status) &&
                    !task.status.startsWith("Failed")
            }
            .map { it.id }
        if (activeIds.isEmpty()) return
        activeIds.forEach { id ->
            cancelJob(id)
            updateTask(id) {
                it.copy(isPaused = true, status = statusMessage, job = null)
            }
        }
    }

    fun resumeDownload(id: String) {
        clearCancelled(id)
        val task = tasks.value.find { it.id == id } ?: return
        if (isDownloadFinished(task.status)) return
        if (task.status.startsWith("Failed")) return

        // Soft-paused job still running — just flip the flag so wait loops continue.
        if (isJobActive(id)) {
            updateTask(id) {
                it.copy(
                    isPaused = false,
                    status = if (it.progress > 0f) {
                        "Downloading... ${(it.progress * 100).toInt()}%"
                    } else {
                        "Resuming..."
                    },
                )
            }
            downloadLog(id, "soft-resume (existing job)")
            return
        }

        val streamUrl = task.streamUrl
        val server = task.serverId
        val anilist = task.anilistId

        updateTask(id) { it.copy(isPaused = false, status = "Resuming...") }
        val resumed = tasks.value.find { it.id == id } ?: task.copy(isPaused = false, status = "Resuming...")

        // Direct MP4 path
        if (!streamUrl.isNullOrBlank()) {
            val mp4Only = streamUrl.contains(".mp4", ignoreCase = true) ||
                streamUrl.contains("fast4speed", ignoreCase = true)
            if (mp4Only &&
                !streamUrl.contains(".m3u8", ignoreCase = true) &&
                !streamUrl.contains(".mpd", ignoreCase = true)
            ) {
                executeMp4Download(resumed, streamUrl, "")
                return
            }
        }

        // HLS / stream path — prefer saved URL, otherwise re-scrape with server+anilist.
        if (!server.isNullOrBlank() && anilist != null) {
            executeDownload(
                resumed,
                anilist,
                server,
                task.selectedSubtitleLabels,
                task.audioLang,
                downloadFonts = true,
                preResolvedM3u8 = streamUrl?.takeIf { it.isNotBlank() },
                preferBatchDub = task.preferBatchDub,
            )
            return
        }

        // Missing enough metadata to resume automatically.
        updateTask(id) {
            it.copy(
                isPaused = true,
                status = "Paused — open episode and download again",
            )
        }
        downloadLog(id, "resume failed: missing streamUrl/serverId/anilistId")
    }

    fun cancelDownload(id: String) {
        removeTask(id)
    }

    fun removeTask(id: String) {
        markCancelled(id)
        cancelJob(id)
        val task = tasks.value.find { it.id == id }
        tasks.update { it.filterNot { t -> t.id == id } }
        saveTasks()
        scope.launch {
            try {
                if (task != null && !isDownloadFinished(task.status)) {
                    cleanupPartialDownloadFiles(task)
                }
                // Always wipe work dir by id so orphan partials cannot block the next download.
                runCatching { deleteDownloadWorkDirectory(getDownloadWorkDirectory(id)) }
            } finally {
                // Keep cancelled flag briefly so dying coroutines cannot re-insert state,
                // then allow a fresh startDownload for the same episode.
                delay(1500)
                clearCancelled(id)
            }
        }
        downloadLog(id, "removed from queue")
    }

    fun deleteTaskFiles(id: String) {
        scope.launch { deleteTaskFilesSync(id) }
    }

    suspend fun deleteTaskFilesSync(id: String): Boolean {
        markCancelled(id)
        cancelJob(id)
        val task = tasks.value.find { it.id == id }
        tasks.update { it.filterNot { t -> t.id == id } }
        saveTasks()
        val deleted = try {
            if (task != null) {
                cleanupPartialDownloadFiles(task)
                val targets = listOfNotNull(task.localPath) + task.sidecarPaths
                targets.fold(true) { ok, path -> deleteDownloadedFile(path) && ok }
            } else {
                true
            }.also {
                runCatching { deleteDownloadWorkDirectory(getDownloadWorkDirectory(id)) }
            }
        } finally {
            clearCancelled(id)
        }
        return deleted
    }

    fun isDownloadFinished(status: String): Boolean =
        status == "Finished" || status.startsWith("Finished (") || status.startsWith("Done")

    fun countFinishedDownloads(tasks: List<DownloadTask> = this.tasks.value): Int =
        tasks.count { isDownloadFinished(it.status) }

    /** Drop failed task from UI/storage and delete partial files so the next download starts clean. */
    private fun abortDownload(taskId: String, reason: String) {
        if (isTaskCancelled(taskId)) return
        val task = tasks.value.find { it.id == taskId } ?: return
        scope.launch {
            val label = "${task.title} · Ep ${task.episodeNumber}"
            removeFailedTaskSync(task)
            println("[Download] removed failed task $taskId: $reason")
            // Surface failures that used to look like "download finished" then vanished.
            runCatching {
                com.r3ap3redit.anisurgex.platform.postLocalChatNotification(
                    title = "Download failed",
                    body = "$label — $reason. Removed so you can retry.",
                    messageId = null,
                )
            }
        }
    }

    private suspend fun removeFailedTaskSync(task: DownloadTask) {
        markCancelled(task.id)
        cancelJob(task.id)
        cleanupPartialDownloadFiles(task)
        runCatching { deleteDownloadWorkDirectory(getDownloadWorkDirectory(task.id)) }
        tasks.update { list -> list.filterNot { it.id == task.id } }
        saveTasks()
        clearCancelled(task.id)
    }

    private suspend fun cleanupPartialDownloadFiles(task: DownloadTask) {
        try {
            task.workDir?.takeIf { it.isNotBlank() }?.let { deleteDownloadWorkDirectory(it) }
            // Also wipe the canonical work path in case workDir was never persisted.
            val canonical = getDownloadWorkDirectory(task.id)
            if (canonical != task.workDir) {
                deleteDownloadWorkDirectory(canonical)
            }
        } catch (e: Exception) {
            println("[Download] cleanup partial files: ${e.message}")
        }
    }

    private fun updateTask(
        id: String,
        persist: Boolean = true,
        update: (DownloadTask) -> DownloadTask,
    ) {
        // Ignore progress from jobs that were hard-cancelled / removed.
        if (id in cancelledTaskIds) return
        var changed = false
        tasks.update { list ->
            var found = false
            val next = list.map { task ->
                if (task.id == id) {
                    found = true
                    changed = true
                    update(task)
                } else {
                    task
                }
            }
            if (!found) list else next
        }
        if (changed && persist) saveTasks()
    }
}
