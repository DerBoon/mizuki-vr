package com.r3ap3redit.anisurgex.screens.info

import com.r3ap3redit.anisurgex.utils.formatFloat
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import okio.buffer
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.platform.KmpFileSystem
import com.r3ap3redit.anisurgex.utils.getDownloadsDirectory
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.r3ap3redit.anisurgex.data.models.AnimeDetails
import com.r3ap3redit.anisurgex.data.models.AnimeThemeItem
import com.r3ap3redit.anisurgex.data.models.FranchiseEntry
import com.r3ap3redit.anisurgex.player.VideoPlayerSurface
import com.r3ap3redit.anisurgex.player.rememberVideoPlayerState
import com.r3ap3redit.anisurgex.theme.AppColors
import com.r3ap3redit.anisurgex.i18n.resolveDisplayTitle
import com.r3ap3redit.anisurgex.ui.AudioLangPickerDialog
import com.r3ap3redit.anisurgex.ui.WatchlistBottomSheet
import com.r3ap3redit.anisurgex.data.models.EpisodeItem
import com.r3ap3redit.anisurgex.data.models.PlayerType
import com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform
import com.r3ap3redit.anisurgex.ui.TvTheme
import com.r3ap3redit.anisurgex.ui.tryRequestFocus
import com.r3ap3redit.anisurgex.ui.tvFocusableClick
import androidx.compose.ui.input.key.Key

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeInfoScreen(
    animeId: String,
    viewModel: AnimeInfoViewModel,
    onBack: () -> Unit,
    onWatchEpisode: (String, String, Int) -> Unit,
    onDownloadsClick: () -> Unit = {},
    isPremiumUser: Boolean = false,
    onGenreClick: (String) -> Unit = {},
    onAnimeClick: (String) -> Unit = {},
    onExit: () -> Unit = {}
) {
    LaunchedEffect(animeId) {
        viewModel.loadAnimeInfo(animeId)
    }

    val state by viewModel.uiState.collectAsState()
    val pendingExtensionMatch by AppComponent.extensionManager.pendingMatch.collectAsState()
    // Settings → Preferences default audio (true = Dub). Do not hardcode "sub" on play.
    val preferDub by AppComponent.settingsStore.defaultLangFlow.collectAsState(initial = false)
    val preferredWatchLang = if (preferDub) "dub" else "sub"

    var showLangPicker by remember { mutableStateOf(false) }
    var pendingWatchSlug by remember { mutableStateOf("") }
    var pendingWatchEpisode by remember { mutableStateOf(1) }

    fun requestWatch(slug: String, episode: Int) {
        pendingWatchSlug = slug
        pendingWatchEpisode = episode
        showLangPicker = true
    }

    pendingExtensionMatch?.let { pending ->
        AlertDialog(
            onDismissRequest = {
                AppComponent.extensionManager.choosePendingMatch(pending.requestId, null)
            },
            title = { Text("Choose the correct anime") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${pending.sourceName} returned multiple matches for ${pending.animeTitle}.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    pending.candidates.forEach { (media, confidence) ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                AppComponent.extensionManager.choosePendingMatch(pending.requestId, media)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                media.thumbnailUrl?.let {
                                    AsyncImage(
                                        model = it,
                                        contentDescription = null,
                                        modifier = Modifier.size(46.dp, 64.dp).clip(RoundedCornerShape(4.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(media.title, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${(confidence * 100).toInt()}% match",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    AppComponent.extensionManager.choosePendingMatch(pending.requestId, null)
                }) { Text("Cancel") }
            },
        )
    }
    val preferRomajiAnimeTitles by com.r3ap3redit.anisurgex.AppComponent.settingsStore.preferRomajiAnimeTitlesFlow.collectAsState(
        initial = false
    )
    val showFullAnimeTitles by com.r3ap3redit.anisurgex.AppComponent.settingsStore.showFullAnimeTitlesFlow.collectAsState(
        initial = false
    )
    var showEpisodes by remember { mutableStateOf(true) }
    var selectedEpisodeForDownload by remember { mutableStateOf<com.r3ap3redit.anisurgex.data.models.EpisodeItem?>(null) }
    var batchPickerEpisodes by remember { mutableStateOf<List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>>(emptyList()) }
    var batchPreflightMessage by remember { mutableStateOf<String?>(null) }
    var batchPreflightError by remember { mutableStateOf<String?>(null) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    val batchScope = rememberCoroutineScope()

    // Auto-load episodes since it's the default tab
    LaunchedEffect(state.details) {
        if (state.details != null && state.episodes.isEmpty() && !state.isLoadingEpisodes) {
            viewModel.loadEpisodes()
        }
    }

    if (selectedEpisodeForDownload != null && state.details != null) {
        val ep = selectedEpisodeForDownload!!
        val anilistId = state.details!!.anilistId ?: 0
        DownloadEpisodeDialog(
            animeId = state.details!!.id,
            episodeId = ep.id,
            episodeNumber = ep.number,
            anilistId = anilistId,
            estimatedDurationSeconds = estimateDownloadDurationSeconds(ep, state.details!!.duration),
            episodeDisplayTitle = state.details!!.title.displayTitle(preferRomajiAnimeTitles),
            coverImage = state.details!!.image.takeIf { it.isNotBlank() }
                ?: state.details!!.poster.takeIf { it.isNotBlank() }
                ?: state.details!!.cover.takeIf { it.isNotBlank() },
            infoService = com.r3ap3redit.anisurgex.AppComponent.infoService,
            serverRepository = com.r3ap3redit.anisurgex.AppComponent.serverRepository,
            onDismiss = { selectedEpisodeForDownload = null },
            onStartDownload = { server, subtitleLabels, audioLang, downloadFonts, headers, m3u8Url, preferBatchDub, subtitleTracks ->
                val title = state.details!!.title.displayTitle(preferRomajiAnimeTitles)
                com.r3ap3redit.anisurgex.utils.DownloadManager.startDownload(
                    animeId = state.details!!.id,
                    anilistId = anilistId,
                    episodeNumber = ep.number,
                    title = title,
                    coverImage = state.details!!.bestCoverImage(),
                    server = server,
                    subtitleLabels = subtitleLabels,
                    audioLang = audioLang,
                    downloadFonts = downloadFonts,
                    headers = headers,
                    m3u8Url = m3u8Url,
                    preferBatchDub = preferBatchDub,
                    useParallelSegments = isPremiumUser,
                    subtitleTracks = subtitleTracks,
                )
            }
        )
    }

    if (batchPickerEpisodes.isNotEmpty()) {
        SeasonBatchPickerDialog(
            episodes = batchPickerEpisodes,
            onDismiss = { batchPickerEpisodes = emptyList() },
            onConfirm = { episodes, chosenServer, preferDub ->
                batchPickerEpisodes = emptyList()
                val details = state.details ?: return@SeasonBatchPickerDialog
                val anilistId = details.anilistId ?: 0
                val title = details.title.displayTitle(preferRomajiAnimeTitles)
                val cover = details.bestCoverImage()
                batchScope.launch {
                    val batch = episodes
                        .sortedBy { it.number }
                        .take(com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES)
                    val audioLabel = if (preferDub) "Dub" else "Sub"
                    val server = preflightBatchDownloadServer(
                        animeId = details.animeId,
                        titles = listOf(
                            details.title.english,
                            details.title.romaji,
                            details.title.native,
                            details.title.userPreferred,
                        ),
                        synonyms = details.synonyms,
                        anilistId = anilistId,
                        episodes = batch,
                        preferredServer = chosenServer,
                        preferDub = preferDub,
                        onStatus = { batchPreflightMessage = it },
                        onFailure = { failedServer, failedEpisodes ->
                            batchPreflightMessage =
                                "$failedServer ($audioLabel) failed for ${failedEpisodes.size} episode${if (failedEpisodes.size == 1) "" else "s"}: ${
                                    failedEpisodes.take(8).joinToString(", ") { "Ep ${it.number}" }
                                }. Trying a backup server..."
                        },
                    )
                    if (server == null) {
                        batchPreflightError =
                            "Batch check failed for $audioLabel on $chosenServer and backups. Some selected episodes did not return a usable stream. Try the other audio, fewer episodes, or single download for the failing ones."
                        batchPreflightMessage = null
                        return@launch
                    }
                    com.r3ap3redit.anisurgex.utils.DownloadManager.startSeasonBatchDownload(
                        episodes = batch.map { ep ->
                            com.r3ap3redit.anisurgex.utils.BatchEpisodeDownload(
                                animeId = details.id,
                                anilistId = anilistId,
                                episodeNumber = ep.number,
                                title = title,
                                coverImage = cover,
                            )
                        },
                        server = server,
                        subtitleLabels = if (preferDub) emptyList() else listOf("English"),
                        audioLang = if (preferDub) "dub" else "sub",
                        downloadFonts = true,
                        headers = null,
                        preferBatchDub = preferDub,
                    )
                    batchPreflightMessage = null
                    onDownloadsClick()
                }
            },
        )
    }

    if (batchPreflightMessage != null || batchPreflightError != null) {
        AlertDialog(
            onDismissRequest = { if (batchPreflightError != null) batchPreflightError = null },
            containerColor = AppColors.surface,
            title = {
                Text(
                    if (batchPreflightError == null) "Checking episodes" else "Batch check failed",
                    color = AppColors.text,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (batchPreflightError == null) {
                        CircularProgressIndicator(
                            color = AppColors.text,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(
                        batchPreflightError ?: batchPreflightMessage.orEmpty(),
                        color = AppColors.textMuted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            },
            confirmButton = {
                if (batchPreflightError != null) {
                    Button(
                        onClick = { batchPreflightError = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.accent,
                            contentColor = AppColors.onAccent
                        ),
                    ) {
                        Text("OK")
                    }
                }
            },
        )
    }

    fun openBatchPicker(episodes: List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>) {
        val sorted = episodes.sortedBy { it.number }
        if (sorted.isEmpty()) return
        batchPickerEpisodes = sorted
    }

    if (showLangPicker) {
        AudioLangPickerDialog(
            episodeLabel = pendingWatchEpisode.toString(),
            onSelectSub = {
                showLangPicker = false
                onWatchEpisode(pendingWatchSlug, "sub", pendingWatchEpisode)
            },
            onSelectDub = {
                showLangPicker = false
                onWatchEpisode(pendingWatchSlug, "dub", pendingWatchEpisode)
            },
            onDismiss = { showLangPicker = false },
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(AppColors.background)) {
        com.r3ap3redit.anisurgex.platform.DraggableWindowArea(
            modifier = Modifier.fillMaxWidth().height(84.dp).align(Alignment.TopStart)
        ) { }

        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.accent, strokeWidth = 3.dp)
            }
        } else if (state.error != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.error ?: "Unknown error", color = AppColors.text)
            }
        } else if (state.details != null) {
            val anime = state.details!!
            val shareAnime = {
                com.r3ap3redit.anisurgex.platform.shareText(
                    text = buildAnimeShareText(anime, animeId, preferRomajiAnimeTitles),
                    title = anime.title.displayTitle(preferRomajiAnimeTitles),
                )
                Unit
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val isDesktop = maxWidth >= 1024.dp
                if (isAndroidTvPlatform) {
                    // TV: Sub/Dub chosen on the info page — no modal dialog.
                    var tvLang by remember(anime.activeSlug) { mutableStateOf(preferredWatchLang) }
                    LaunchedEffect(preferredWatchLang) {
                        // Keep in sync when user changes Settings default lang.
                        tvLang = preferredWatchLang
                    }
                    TvLayout(
                        anime = anime,
                        state = state,
                        selectedLang = tvLang,
                        onLangSelected = { tvLang = it },
                        onBack = onBack,
                        onWatchlistUpdate = { viewModel.updateWatchlist(it) },
                        onWatchNow = {
                            val ep = anime.watchProgress?.episode ?: 1
                            onWatchEpisode(anime.activeSlug, tvLang, ep)
                        },
                        onWatchEpisode = { epNum ->
                            onWatchEpisode(anime.activeSlug, tvLang, epNum)
                        },
                        onPosterClick = { previewImageUrl = it },
                        showFullAnimeTitles = showFullAnimeTitles,
                    )
                } else if (isDesktop) {
                    DesktopLayout(
                        anime = anime,
                        state = state,
                        onWatchlistUpdate = { viewModel.updateWatchlist(it) },
                        onWatchNow = { requestWatch(anime.activeSlug, 1) },
                        onWatchEpisode = { epNum -> requestWatch(anime.activeSlug, epNum) },
                        onGenreClick = onGenreClick,
                        onDownloadEpisode = { selectedEpisodeForDownload = it },
                        onDownloadSeason = { episodes -> openBatchPicker(episodes) },
                        isPremiumUser = isPremiumUser,
                        onShareAnime = shareAnime,
                        onDownloadsClick = onDownloadsClick,
                        onAnimeClick = onAnimeClick,
                        onExit = onExit,
                        onBack = onBack,
                        onPosterClick = { previewImageUrl = it },
                        showFullAnimeTitles = showFullAnimeTitles,
                        onExpandThemes = { viewModel.expandThemes() },
                    )
                } else {
                    MobileLayout(
                        anime = anime,
                        state = state,
                        showEpisodes = showEpisodes,
                        onToggleEpisodes = {
                            showEpisodes = it
                            if (it && state.episodes.isEmpty()) {
                                viewModel.loadEpisodes()
                            }
                        },
                        onBack = onBack,
                        onWatchlistUpdate = { viewModel.updateWatchlist(it) },
                        onWatchNow = { requestWatch(anime.activeSlug, 1) },
                        onWatchEpisode = { epNum -> requestWatch(anime.activeSlug, epNum) },
                        onGenreClick = onGenreClick,
                        onDownloadEpisode = { selectedEpisodeForDownload = it },
                        onDownloadSeason = { episodes -> openBatchPicker(episodes) },
                        isPremiumUser = isPremiumUser,
                        onShareAnime = shareAnime,
                        onDownloadsClick = onDownloadsClick,
                        onAnimeClick = onAnimeClick,
                        onPosterClick = { previewImageUrl = it },
                        showFullAnimeTitles = showFullAnimeTitles,
                        onExpandThemes = { viewModel.expandThemes() },
                        onExtensionChipClick = { viewModel.clearAndRetryExtensionMapping() },
                    )
                }

                // Fullscreen image preview overlay
                previewImageUrl?.let { url ->
                    FullScreenImagePreview(
                        imageUrl = url,
                        animeTitle = anime.resolveDisplayTitle(),
                        onDismiss = { previewImageUrl = null },
                    )
                }
            }
        }
    }
}

private fun stripHtmlTags(htmlContent: String): String {
    return htmlContent.replace(Regex("<.*?>"), "").replace("&quot;", "\"").replace("&amp;", "&").replace("&#039;", "'")
        .replace("<br>", "\n").replace("<br/>", "\n")
}

private fun buildAnimeShareText(
    anime: AnimeDetails,
    routeAnimeId: String,
    preferRomajiAnimeTitles: Boolean,
): String {
    val id = anime.animeId.ifBlank { routeAnimeId }
    val title = anime.title.displayTitle(preferRomajiAnimeTitles).ifBlank { "this anime" }
    return "$title\nWatch this on Anisurge:\nhttps://www.anisurge.lol/anime/$id"
}

private fun AnimeDetails.bestCoverImage(): String =
    image.takeIf { it.isNotBlank() }
        ?: poster.takeIf { it.isNotBlank() }
        ?: cover

private data class RelatedSeasonItem(
    val animeId: String,
    val title: String,
    val coverUrl: String?,
    val relationType: String?,
    val format: String?,
    val seasonYear: Int?,
    val isCurrent: Boolean,
)

private fun FranchiseEntry.toRelatedSeasonItem(): RelatedSeasonItem = RelatedSeasonItem(
    animeId = animeId,
    title = title,
    coverUrl = coverUrl,
    relationType = relationType,
    format = format,
    seasonYear = startDate?.year?.takeIf { it > 0 },
    isCurrent = isCurrent,
)

private fun AnimeDetails.relatedSeasonItems(): List<RelatedSeasonItem> {
    val currentId = animeId.ifBlank { id }
    return relations.orEmpty()
        .mapNotNull { relation -> relation.toRelatedSeasonItem(currentId) }
        .distinctBy { it.animeId }
        .sortedWith(
            compareBy<RelatedSeasonItem> { it.seasonYear ?: Int.MAX_VALUE }
                .thenBy { relationOrderRank(it.relationType, it.isCurrent) }
                .thenBy { it.title.lowercase() }
        )
}

private fun relationOrderRank(relationType: String?, isCurrent: Boolean): Int {
    if (isCurrent) return 10
    return when (relationType?.uppercase()) {
        "PREQUEL" -> 0
        "PARENT", "SOURCE" -> 1
        "SEQUEL" -> 20
        else -> 15
    }
}

private fun JsonObject.toRelatedSeasonItem(currentAnimeId: String): RelatedSeasonItem? {
    val node = this["node"] as? JsonObject ?: this
    val animeId = node.stringValue("anime_id")
        ?: node.stringValue("id")
        ?: this.stringValue("anime_id")
        ?: this.stringValue("id")
        ?: return null
    val titleObj = node["title"] as? JsonObject
    val title = titleObj?.stringValue("english")
        ?: titleObj?.stringValue("romaji")
        ?: titleObj?.stringValue("user_preferred")
        ?: titleObj?.stringValue("native")
        ?: node.stringValue("title")
        ?: animeId
    val coverObj = node["cover_image"] as? JsonObject
    val coverUrl = coverObj?.stringValue("extra_large")
        ?: coverObj?.stringValue("large")
        ?: coverObj?.stringValue("medium")
    val relationType = this.stringValue("relation_type")
        ?: this.stringValue("relationType")
        ?: this.stringValue("type")
        ?: node.stringValue("relation_type")
        ?: node.stringValue("relationType")
    return RelatedSeasonItem(
        animeId = animeId,
        title = title,
        coverUrl = coverUrl,
        relationType = relationType?.replace('_', ' ')?.lowercase()?.replaceFirstChar { it.uppercase() },
        format = node.stringValue("format"),
        seasonYear = node.intValue("season_year") ?: this.intValue("season_year"),
        isCurrent = animeId == currentAnimeId,
    )
}

private fun JsonObject.stringValue(key: String): String? =
    (this[key] as? JsonPrimitive)
        ?.contentOrNull
        ?.takeIf { it.isNotBlank() && it != "null" }

private fun JsonObject.intValue(key: String): Int? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimeStatPillsRow(
    anime: AnimeDetails,
    modifier: Modifier = Modifier,
) {
    val ratingValue = ((anime.score ?: anime.malScore ?: 0)) / 20.0
    val scoreText = if (ratingValue > 0.0) formatFloat(ratingValue * 2.0, 1) else null
    val seasonStr = anime.season?.lowercase()?.replaceFirstChar { it.uppercase() }
    val seasonLabel = if (seasonStr != null && anime.seasonYear != null) "$seasonStr ${anime.seasonYear}" else anime.year?.takeIf { it > 0 }?.toString()
    val formatLabel = anime.format.takeIf { it.isNotBlank() }
    val durationLabel = anime.duration?.takeIf { it > 0 }?.let { "${it}m" }
    val statusLabel = anime.status.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (scoreText != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFFD700).copy(alpha = 0.12f))
                    .border(1.dp, Color(0xFFFFD700).copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        scoreText,
                        color = Color(0xFFFFD700),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (seasonLabel != null) {
            GlassStatPill(icon = Icons.Default.CalendarToday, text = seasonLabel)
        }

        if (formatLabel != null) {
            GlassStatPill(text = formatLabel)
        }

        if (durationLabel != null) {
            GlassStatPill(icon = Icons.Default.Schedule, text = durationLabel)
        }

        if (statusLabel != null) {
            val isReleasing = statusLabel.contains("Releasing", ignoreCase = true) || statusLabel.contains("Ongoing", ignoreCase = true)
            val dotColor = if (isReleasing) Color(0xFF4CAF50) else Color(0xFF2196F3)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        statusLabel,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    text: String,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FranchiseOrderSection(
    state: AnimeInfoUiState,
    onAnimeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = state.franchiseOrder.map { it.toRelatedSeasonItem() }
    if (items.isEmpty() && !state.isLoadingFranchise) return

    Column(modifier) {
        Text(
            text = "Franchise Order",
            color = AppColors.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        )
        Spacer(Modifier.height(12.dp))
        if (state.isLoadingFranchise && items.size <= 1) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.accent,
                trackColor = AppColors.surface,
            )
            return@Column
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items) { item ->
                RelatedSeasonCard(
                    item = item,
                    onClick = { if (!item.isCurrent) onAnimeClick(item.animeId) },
                )
            }
        }
    }
}

@Composable
private fun AnimeThemesSection(
    state: AnimeInfoUiState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableStateOf<AnimeThemeItem?>(null) }
    var downloadStatus by remember { mutableStateOf<String?>(null) }
    val grouped = state.themes.groupBy { it.type.uppercase() }

    LaunchedEffect(downloadStatus) {
        if (downloadStatus != null) {
            kotlinx.coroutines.delay(3000)
            downloadStatus = null
        }
    }

    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    isExpanded = !isExpanded
                    if (isExpanded) onExpand()
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Openings & Endings",
                color = AppColors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = AppColors.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }

        AnimatedVisibility(visible = isExpanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Spacer(Modifier.height(12.dp))
                if (state.isLoadingThemes) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = AppColors.accent,
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 3.dp,
                        )
                    }
                } else if (grouped.isNotEmpty()) {
                    listOf("OP", "ED", "IN").forEach { type ->
                        val themes = grouped[type].orEmpty()
                        if (themes.isEmpty()) return@forEach
                        Text(
                            text = themes.first().displayType + "s",
                            color = AppColors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(themes, key = { it.id }) { theme ->
                                ThemeCard(
                                    theme = theme,
                                    onClick = { selectedTheme = theme },
                                    onDownload = {
                                        downloadThemeFile(theme.playableUrl, theme.songTitle) { downloadStatus = it }
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
                downloadStatus?.let { status ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = status,
                        color = if (status.startsWith("Downloaded")) Color(0xFF4CAF50) else AppColors.textMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    selectedTheme?.let { theme ->
        ThemePreviewDialog(
            theme = theme,
            onDismiss = { selectedTheme = null },
            onDownload = { downloadThemeFile(theme.playableUrl, theme.songTitle) { downloadStatus = it } },
        )
    }
}

private fun downloadThemeFile(url: String?, title: String, onStatus: (String) -> Unit) {
    if (url == null) { onStatus("No URL"); return }
    AppComponent.appScope.launch {
        try {
            onStatus("Downloading...")
            com.r3ap3redit.anisurgex.utils.notifyThemeDownloadProgress(0)
            var httpOk = false
            AppComponent.httpClient.prepareGet(url) {
                timeout { requestTimeoutMillis = Long.MAX_VALUE }
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    onStatus("Download failed (HTTP ${response.status.value})")
                    return@execute
                }
                httpOk = true
                val contentLength = response.headers["Content-Length"]?.toLongOrNull() ?: -1L
                val channel = response.bodyAsChannel()
                val safeName = title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
                val ext = url.substringAfterLast('.', "mp4").take(10)
                val fileName = "$safeName.$ext"
                val downloadsDir = getDownloadsDirectory()
                KmpFileSystem.createDirectories(downloadsDir, mustCreate = false)
                val outputPath = "$downloadsDir/$fileName"
                val sink = KmpFileSystem.sink(outputPath).buffer()
                val buf = ByteArray(64 * 1024)
                var total = 0L
                var lastPct = -1
                try {
                    while (true) {
                        val read = channel.readAvailable(buf)
                        if (read == -1) break
                        sink.write(buf, offset = 0, byteCount = read)
                        total += read
                        if (contentLength > 0L) {
                            val pct = ((total * 100) / contentLength).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                onStatus("Downloading... $pct%")
                                com.r3ap3redit.anisurgex.utils.notifyThemeDownloadProgress(pct)
                            }
                        }
                    }
                } finally {
                    sink.close()
                }
                onStatus("Downloaded ✓")
                com.r3ap3redit.anisurgex.utils.openDirectory(outputPath)
                com.r3ap3redit.anisurgex.utils.notifyThemeDownloadComplete(title, outputPath)
            }
            if (!httpOk) return@launch
        } catch (e: Exception) {
            onStatus("Download error: ${e.message ?: "Unknown"}")
            com.r3ap3redit.anisurgex.utils.notifyThemeDownloadComplete(title, "")
        }
    }
}

@Composable
private fun ThemeCard(theme: AnimeThemeItem, onClick: () -> Unit, onDownload: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .width(220.dp)
            .clip(shape)
            .background(AppColors.surface)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AppColors.accent.copy(alpha = 0.15f))
                    .padding(4.dp)
            ) {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = AppColors.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${theme.displayType} ${theme.sequence ?: ""}".trim(),
                color = AppColors.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDownload,
                modifier = Modifier.size(26.dp),
            ) {
                Icon(
                    Icons.Default.Download,
                    contentDescription = "Download",
                    tint = AppColors.accent,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = theme.songTitle,
            color = AppColors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (theme.artists.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = theme.artists.joinToString(),
                color = AppColors.textMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (theme.spoiler || theme.nsfw) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = listOfNotNull(
                    "Spoiler".takeIf { theme.spoiler },
                    "Sensitive".takeIf { theme.nsfw },
                ).joinToString(" • "),
                color = Color(0xFFFFC857),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ThemePreviewDialog(theme: AnimeThemeItem, onDismiss: () -> Unit, onDownload: () -> Unit) {
    val url = theme.playableUrl ?: return
    val playerState = rememberVideoPlayerState(
        url = url,
        mediaKey = theme.id,
        showControls = true,
        enableSubs = false,
        autoPlay = true,
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.background)
                .border(1.dp, AppColors.border, RoundedCornerShape(8.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
            ) {
                VideoPlayerSurface(state = playerState, modifier = Modifier.fillMaxSize())
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onDownload) {
                        Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
            Column(Modifier.padding(16.dp)) {
                Text(theme.songTitle, color = AppColors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (theme.artists.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(theme.artists.joinToString(), color = AppColors.textMuted, fontSize = 13.sp)
                }
                val warning = listOfNotNull(
                    "May contain spoilers".takeIf { theme.spoiler },
                    "Sensitive content".takeIf { theme.nsfw },
                    theme.resolution?.let { "${it}p" },
                ).joinToString(" • ")
                if (warning.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(warning, color = Color(0xFFFFC857), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun RelatedSeasonCard(
    item: RelatedSeasonItem,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .width(238.dp)
            .height(112.dp)
            .clip(shape)
            .background(AppColors.surface)
            .border(
                width = if (item.isCurrent) 1.5.dp else 1.dp,
                color = if (item.isCurrent) AppColors.accent else AppColors.border,
                shape = shape,
            )
            .then(if (item.isCurrent) Modifier else Modifier.clickable(onClick = onClick)),
    ) {
        AsyncImage(
            model = item.coverUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.05f),
                        0.45f to Color.Black.copy(alpha = 0.18f),
                        1.0f to Color.Black.copy(alpha = 0.82f),
                    )
                )
        )

        val meta = listOfNotNull(item.relationType, item.seasonYear?.toString(), item.format)
            .distinct()
            .joinToString(" • ")

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .blur(0.5.dp)
                .background(Color.Black.copy(alpha = 0.05f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = meta,
                    color = Color.White.copy(alpha = 0.74f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (item.isCurrent) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.92f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Current",
                    color = Color.Black,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * Recommended batch-download servers in priority order: Anikage, Anitaku, AniDB, Miruro.
 * The user's pick is always tried first; these are the fallbacks if it fails.
 */
private val BATCH_RECOMMENDED_SERVERS = listOf("anikage", "anitaku-1", "anitaku", "anidb", "miruro")

private suspend fun preflightBatchDownloadServer(
    animeId: String,
    titles: List<String>,
    synonyms: List<String> = emptyList(),
    anilistId: Int,
    episodes: List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>,
    preferredServer: String,
    preferDub: Boolean,
    onStatus: (String) -> Unit,
    onFailure: (server: String, failedEpisodes: List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>) -> Unit,
): String? {
    // User's choice first, then the recommended fallbacks in order, de-duplicated.
    val candidates = (
        if (com.r3ap3redit.anisurgex.extensions.parseExtensionServerId(preferredServer) != null) {
            listOf(preferredServer)
        } else {
            listOf(preferredServer) + BATCH_RECOMMENDED_SERVERS
        }
    )
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
    val audioLabel = if (preferDub) "Dub" else "Sub"
    for (server in candidates) {
        onStatus("Checking ${episodes.size} episode${if (episodes.size == 1) "" else "s"} ($audioLabel) on $server...")
        val failed = coroutineScope {
            episodes.map { episode ->
                async {
                    val usable = runCatching {
                        if (com.r3ap3redit.anisurgex.extensions.parseExtensionServerId(server) != null) {
                            com.r3ap3redit.anisurgex.AppComponent.extensionManager.resolveStreamForEpisode(
                                animeId = animeId,
                                titles = titles.filter { it.isNotBlank() },
                                synonyms = synonyms.filter { it.isNotBlank() },
                                episodeNumber = episode.number,
                                serverId = server,
                            ).videos.isNotEmpty()
                        } else {
                            val response = com.r3ap3redit.anisurgex.AppComponent.infoService
                                .getVideoStream(anilistId, episode.number, server)
                            val subOk = response?.sub?.streams?.any { !it.url.isNullOrBlank() } == true
                            val dubOk = response?.dub?.streams?.any { !it.url.isNullOrBlank() } == true
                            if (preferDub) dubOk || subOk else subOk || dubOk
                        }
                    }.getOrDefault(false)
                    if (usable) null else episode
                }
            }.awaitAll().filterNotNull()
        }
        if (failed.isEmpty()) {
            onStatus("$server ($audioLabel) is ready. Queueing batch...")
            return server
        }
        onFailure(server, failed)
    }
    return null
}

@Composable
private fun TvLayout(
    anime: AnimeDetails,
    state: AnimeInfoUiState,
    selectedLang: String,
    onLangSelected: (String) -> Unit,
    onBack: () -> Unit,
    onWatchlistUpdate: (String) -> Unit,
    onWatchNow: () -> Unit,
    onWatchEpisode: (Int) -> Unit,
    onPosterClick: (String) -> Unit = {},
    showFullAnimeTitles: Boolean = false,
) {
    val episodesState = rememberLazyListState()
    val backFocus = remember { FocusRequester() }
    val watchlistFocus = remember { FocusRequester() }
    val subFocus = remember { FocusRequester() }
    val dubFocus = remember { FocusRequester() }
    val watchFocus = remember { FocusRequester() }
    val listFocus = remember { FocusRequester() }
    var showSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        runCatching { watchFocus.requestFocus() }
    }

    val coverImage = anime.bestCoverImage()
    val bannerUrl = anime.banner?.takeIf {
        it.isNotBlank() && it != "null" && it.startsWith("http")
    } ?: coverImage
    val isDub = selectedLang.equals("dub", ignoreCase = true)
    val continueEp = anime.watchProgress?.episode
    val watchLabel = if (continueEp != null) "Continue EP $continueEp" else "Watch Now"
    val langLabel = if (isDub) "Dub" else "Sub"

    val seasonStr = anime.season?.lowercase()?.replaceFirstChar { it.uppercase() }
    val seasonLabel = if (seasonStr != null && anime.seasonYear != null) {
        "$seasonStr ${anime.seasonYear}"
    } else null
    val metaLine = buildList {
        seasonLabel?.let { add(it) }
        anime.format.takeIf { it.isNotBlank() }?.let { add(it) }
        anime.status.takeIf { it.isNotBlank() }?.let { add(it) }
        anime.duration?.takeIf { it > 0 }?.let { add("${it}m") }
        val epCount = state.episodes.size.takeIf { it > 0 }
            ?: anime.epCount.takeIf { it > 0 }
        epCount?.let { add("$it eps") }
    }.joinToString(" · ")
    val genresLine = anime.genres.take(4).joinToString(" · ")
    val desc = stripHtmlTags(anime.description).trim()

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
        // Ambient glass backdrop
        AsyncImage(
            model = bannerUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(50.dp).alpha(0.28f),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFF0A0A0F).copy(alpha = 0.96f),
                        0.52f to Color(0xFF0A0A0F).copy(alpha = 0.88f),
                        1f to Color(0xFF0A0A0F).copy(alpha = 0.75f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp, vertical = 22.dp),
        ) {
            // ── Top Bar ───────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvGlassChip(
                    label = "Details",
                    leading = {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    focusRequester = backFocus,
                    focusProps = {
                        down = watchFocus
                        right = watchlistFocus
                    },
                    onClick = onBack,
                )
                TvGlassChip(
                    label = if (state.inWatchlist) "In Watchlist" else "Add to Watchlist",
                    leading = {
                        Icon(
                            if (state.inWatchlist) Icons.Default.Check else Icons.Default.Add,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    focusRequester = watchlistFocus,
                    focusProps = {
                        left = backFocus
                        down = subFocus
                    },
                    onClick = { showSheet = true },
                )
            }

            Spacer(Modifier.height(16.dp))

            // ── Main Body Split ───────────────────────────────────────────
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                // Left: Hero & Details
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            val posterShape = RoundedCornerShape(18.dp)
                            AsyncImage(
                                model = coverImage,
                                contentDescription = "Cover",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(150.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(posterShape)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.22f), posterShape)
                                    .clickable { onPosterClick(coverImage) },
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = anime.resolveDisplayTitle(),
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    lineHeight = 38.sp,
                                    maxLines = if (showFullAnimeTitles) 3 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                // Metadata Pills — singleLine = true prevents vertical text wrapping
                                if (metaLine.isNotBlank()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        metaLine.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }.forEach { tag ->
                                            val displayTag = if (tag.endsWith("eps", ignoreCase = true)) tag.replace("eps", "Episodes", ignoreCase = true) else tag
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White.copy(alpha = 0.12f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    displayTag,
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Genres
                                if (genresLine.isNotBlank()) {
                                    Text(
                                        genresLine,
                                        color = AppColors.accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                // Synopsis Glass Box
                                if (desc.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                    ) {
                                        Text(
                                            desc,
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                watchedProgressSummary(anime)?.let { summary ->
                                    Text(
                                        summary,
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Primary Watch CTA on left — Sub/Dub live in the episode panel header
                    // so ↑ from episodes lands on Sub (same visual column as the list).
                    TvHeroPlayButton(
                        label = "$watchLabel · $langLabel",
                        focusRequester = watchFocus,
                        focusProps = {
                            up = backFocus
                            right = listFocus
                            down = listFocus
                            left = FocusRequester.Cancel
                        },
                        onClick = {
                            if (continueEp != null) onWatchEpisode(continueEp)
                            else onWatchNow()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    )
                }

                // Right: Episodes + Sub/Dub controls (10-foot: audio next to list)
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF14141E))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(16.dp),
                ) {
                    // Header: title + Sub/Dub segments (remote ↑ from EP list lands here)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Episodes",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            TvAudioSegment(
                                label = "Sub",
                                selected = !isDub,
                                focusRequester = subFocus,
                                focusProps = {
                                    up = watchlistFocus
                                    left = watchFocus
                                    right = dubFocus
                                    down = listFocus
                                },
                                onClick = { onLangSelected("sub") },
                                modifier = Modifier.width(72.dp).fillMaxHeight(),
                            )
                            TvAudioSegment(
                                label = "Dub",
                                selected = isDub,
                                focusRequester = dubFocus,
                                focusProps = {
                                    up = watchlistFocus
                                    left = subFocus
                                    right = FocusRequester.Cancel
                                    down = listFocus
                                },
                                onClick = { onLangSelected("dub") },
                                modifier = Modifier.width(72.dp).fillMaxHeight(),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when {
                        state.isLoadingEpisodes -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                            }
                        }
                        state.episodes.isEmpty() -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No episodes available", color = Color.White.copy(alpha = 0.6f))
                            }
                        }
                        else -> {
                            val sorted = remember(state.episodes) { state.episodes.sortedBy { it.number } }
                            val episodeRanges = remember(sorted) {
                                if (sorted.size <= 30) emptyList()
                                else {
                                    sorted.chunked(50).map { chunk ->
                                        val start = chunk.first().number
                                        val end = chunk.last().number
                                        (start..end) to if (start == end) "EP $start" else "$start–$end"
                                    }
                                }
                            }
                            var selectedRangeIndex by remember(sorted.size, continueEp) {
                                mutableStateOf(
                                    if (episodeRanges.isEmpty()) 0
                                    else {
                                        val targetEp = continueEp ?: 1
                                        val idx = episodeRanges.indexOfFirst { (range, _) -> targetEp in range }
                                        if (idx >= 0) idx else 0
                                    }
                                )
                            }
                            val visibleEpisodes = remember(sorted, selectedRangeIndex, episodeRanges) {
                                if (episodeRanges.isEmpty() || selectedRangeIndex !in episodeRanges.indices) sorted
                                else {
                                    val (range, _) = episodeRanges[selectedRangeIndex]
                                    sorted.filter { it.number in range }
                                }
                            }

                            val epCount = visibleEpisodes.size
                            val epFocuses = remember(epCount, selectedRangeIndex) {
                                List(epCount.coerceAtLeast(1)) { FocusRequester() }
                            }
                            val rangeFocuses = remember(episodeRanges.size) {
                                List(episodeRanges.size.coerceAtLeast(1)) { FocusRequester() }
                            }
                            fun epRequester(index: Int): FocusRequester =
                                if (index == 0) listFocus else epFocuses[index.coerceIn(0, epFocuses.lastIndex)]

                            // Target above first EP: range chips if present, else Sub segment
                            val firstEpUpTarget: FocusRequester =
                                if (episodeRanges.isNotEmpty()) {
                                    rangeFocuses[selectedRangeIndex.coerceIn(0, rangeFocuses.lastIndex)]
                                } else {
                                    subFocus
                                }

                            if (episodeRanges.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                ) {
                                    items(episodeRanges.size) { rIdx ->
                                        val (_, label) = episodeRanges[rIdx]
                                        val isSelectedRange = rIdx == selectedRangeIndex
                                        val rShape = RoundedCornerShape(10.dp)
                                        var isRFocused by remember { mutableStateOf(false) }

                                        Box(
                                            modifier = Modifier
                                                .clip(rShape)
                                                .background(
                                                    if (isSelectedRange) AppColors.accent
                                                    else if (isRFocused) Color.White
                                                    else Color.White.copy(alpha = 0.12f),
                                                    rShape,
                                                )
                                                .border(
                                                    width = if (isSelectedRange || isRFocused) 1.5.dp else 1.dp,
                                                    color = if (isSelectedRange || isRFocused) AppColors.accent else Color.White.copy(alpha = 0.14f),
                                                    shape = rShape,
                                                )
                                                .onFocusChanged { isRFocused = it.isFocused }
                                                .tvFocusableClick(
                                                    shape = rShape,
                                                    focusRequester = rangeFocuses[rIdx],
                                                    focusProps = {
                                                        left = if (rIdx == 0) watchFocus else rangeFocuses[(rIdx - 1).coerceAtLeast(0)]
                                                        if (rIdx < rangeFocuses.lastIndex) right = rangeFocuses[rIdx + 1]
                                                        down = listFocus
                                                        // ↑ from range chips → Sub (audio branch)
                                                        up = subFocus
                                                    },
                                                    scaleOnFocus = 1.05f,
                                                    onClick = { selectedRangeIndex = rIdx },
                                                )
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isRFocused && !isSelectedRange) Color.Black else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }

                            LazyColumn(
                                state = episodesState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(visibleEpisodes.size) { index ->
                                    val ep = visibleEpisodes[index]
                                    val title = ep.title ?: ep.titles?.filterNotNull()?.firstOrNull()
                                    val watchedEp = anime.watchProgress?.episode
                                    val progressSecs = anime.watchProgress?.currentTime
                                    val isCurrent = watchedEp != null && ep.number == watchedEp
                                    val epShape = RoundedCornerShape(14.dp)
                                    // Taller rows when few episodes — easier remote targeting
                                    val minH = if (visibleEpisodes.size <= 8) 64.dp else 54.dp
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = minH)
                                            .clip(epShape)
                                            .background(
                                                if (isCurrent) Color.White.copy(alpha = 0.16f)
                                                else Color.White.copy(alpha = 0.08f),
                                            )
                                            .tvFocusableClick(
                                                shape = epShape,
                                                focusRequester = epRequester(index),
                                                focusProps = {
                                                    left = watchFocus
                                                    right = FocusRequester.Cancel
                                                    up = when {
                                                        index > 0 -> epRequester(index - 1)
                                                        else -> firstEpUpTarget // Sub or range → Sub
                                                    }
                                                    down = if (index < visibleEpisodes.lastIndex) {
                                                        epRequester(index + 1)
                                                    } else {
                                                        FocusRequester.Cancel
                                                    }
                                                },
                                                onDpad = { key ->
                                                    // Force ↑ to Sub when focus search fails across panels
                                                    if (key == Key.DirectionUp && index == 0) {
                                                        firstEpUpTarget.tryRequestFocus()
                                                    } else if (key == Key.DirectionLeft) {
                                                        watchFocus.tryRequestFocus()
                                                    } else {
                                                        false
                                                    }
                                                },
                                                scaleOnFocus = 1.02f,
                                                onClick = { onWatchEpisode(ep.number) },
                                            )
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    "EP ${ep.number}",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 16.sp,
                                                )
                                                when {
                                                    watchedEp != null && ep.number < watchedEp ->
                                                        ProgressBadge("WATCHED")
                                                    isCurrent -> ProgressBadge(
                                                        if ((progressSecs ?: 0.0) > 0.0) "IN PROGRESS" else "LAST",
                                                    )
                                                }
                                            }
                                            if (!title.isNullOrBlank()) {
                                                Text(
                                                    title,
                                                    color = Color.White.copy(alpha = 0.78f),
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSheet) {
            WatchlistBottomSheet(
                currentFolder = state.folder,
                onSelect = { option ->
                    showSheet = false
                    onWatchlistUpdate(option)
                },
                onDismiss = { showSheet = false },
            )
        }
    }
}

@Composable
private fun TvGlassChip(
    label: String,
    leading: @Composable (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .height(42.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = focusProps,
                scaleOnFocus = 1.04f,
                onClick = onClick,
            )
            .clip(shape)
            .background(if (isFocused) AppColors.accent else Color.White.copy(alpha = 0.12f), shape)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) AppColors.accent else Color.White.copy(alpha = 0.14f),
                shape = shape,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        leading?.invoke()
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun TvHeroPlayButton(
    label: String,
    focusRequester: FocusRequester,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    val bgColor = if (isFocused) AppColors.accent else Color(0xFFFFFFFF)
    val contentColor = if (isFocused) Color.White else Color(0xFF000000)

    Box(
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = focusProps,
                scaleOnFocus = 1.04f,
                onClick = onClick,
            )
            .clip(shape)
            .background(bgColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = contentColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TvAudioSegment(
    label: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    focusProps: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)

    val bgColor = when {
        isFocused -> AppColors.accent
        selected -> Color.White.copy(alpha = 0.25f)
        else -> Color.Transparent
    }

    val textColor = when {
        isFocused || selected -> Color.White
        else -> Color.White.copy(alpha = 0.88f)
    }

    Box(
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .tvFocusableClick(
                shape = shape,
                focusRequester = focusRequester,
                focusProps = focusProps,
                scaleOnFocus = 1.04f,
                onClick = onClick,
            )
            .clip(shape)
            .background(bgColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun MobileLayout(
    anime: AnimeDetails,
    state: AnimeInfoUiState,
    showEpisodes: Boolean,
    onToggleEpisodes: (Boolean) -> Unit,
    onBack: () -> Unit,
    onWatchlistUpdate: (String) -> Unit,
    onWatchNow: () -> Unit,
    onWatchEpisode: (Int) -> Unit,
    onGenreClick: (String) -> Unit,
    onDownloadEpisode: (com.r3ap3redit.anisurgex.data.models.EpisodeItem) -> Unit,
    onDownloadSeason: (List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>) -> Unit,
    isPremiumUser: Boolean,
    onShareAnime: () -> Unit,
    onDownloadsClick: () -> Unit,
    onAnimeClick: (String) -> Unit,
    onPosterClick: (String) -> Unit = {},
    showFullAnimeTitles: Boolean = false,
    onExpandThemes: () -> Unit = {},
    onExtensionChipClick: () -> Unit = {},
) {
    val scrollState = rememberScrollState()

    Box(Modifier.fillMaxSize().background(AppColors.background)) {
        Box(Modifier.fillMaxSize().verticalScroll(scrollState)) {
            // Header Background (Image + Gradient) — stays under but is not in the flow
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                // Blur Background — use cover as fallback with stronger blur
                val bannerUrl = anime.banner?.takeIf {
                    it.isNotBlank() && it != "null" && !it.contains("placeholder") && it.startsWith("http")
                }
                val bgImage = bannerUrl ?: anime.bestCoverImage()
                val hasBanner = bannerUrl != null
                AsyncImage(
                    model = bgImage,
                    contentDescription = "Background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .blur(if (hasBanner) 16.dp else 48.dp)
                        .alpha(if (hasBanner) 0.6f else 0.75f)
                )
                // Background Gradient
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.0f),
                                0.4f to Color.Black.copy(alpha = 0.4f),
                                1.0f to Color.Black
                            )
                        )
                )
            }

            // Foreground content (starts partially overlapping the header)
            Column(Modifier.fillMaxWidth()) {
                // Top Bar for Mobile positioned over the image
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .statusBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AppColors.text)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onShareAnime) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                        }
                        IconButton(onClick = onDownloadsClick) {
                            Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                        }
                        WatchlistDropdownIcon(
                            state = state,
                            onUpdate = onWatchlistUpdate
                        )
                    }
                }

                Spacer(Modifier.height(50.dp)) // Added space so the details start at ~100dp from top (150dp overlap)

                Column {

                    // Top details block
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
                        // Poster
                        val coverImage = anime.bestCoverImage()
                        AsyncImage(
                            model = coverImage,
                            contentDescription = "Cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(135.dp)
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                .clickable { onPosterClick(coverImage) }
                        )
                        Spacer(Modifier.width(16.dp))
                        // Right Details
                        Column(Modifier.weight(1f)) {
                            // Title
                            var titleExpanded by remember { mutableStateOf(false) }
                            val showExpandedTitle = showFullAnimeTitles || titleExpanded
                            Text(
                                text = anime.resolveDisplayTitle(),
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp,
                                maxLines = if (showExpandedTitle) Int.MAX_VALUE else 2,
                                overflow = if (showExpandedTitle) TextOverflow.Clip else TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { titleExpanded = !titleExpanded }
                            )
                            Spacer(Modifier.height(10.dp))
                            
                            // Stats Pills (Rating, Season, Format, Duration, Status)
                            AnimeStatPillsRow(anime = anime)

                            Spacer(Modifier.height(14.dp))

                            // Play / Continue button
                            val watchText = if (anime.watchProgress?.episode != null) {
                                "Continue · Ep ${anime.watchProgress.episode}"
                            } else {
                                "Watch Now"
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(AppColors.accent, Color(0xFFFF5252))
                                        )
                                    )
                                    .clickable {
                                        if (anime.watchProgress?.episode != null) {
                                            onWatchEpisode(anime.watchProgress.episode)
                                        } else {
                                            onWatchNow()
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = AppColors.onAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        watchText,
                                        color = AppColors.onAccent,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            watchedProgressSummary(anime)?.let { summary ->
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = summary,
                                    color = AppColors.textMuted,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Storyline
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppColors.surface)
                            .border(1.dp, AppColors.border, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        var isExpanded by remember { mutableStateOf(false) }

                        Text("Storyline", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stripHtmlTags(anime.description),
                            color = AppColors.textMuted,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            maxLines = if (isExpanded) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { isExpanded = !isExpanded }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isExpanded) "Show less" else "Read more",
                            color = AppColors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { isExpanded = !isExpanded }
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    FranchiseOrderSection(
                        state = state,
                        onAnimeClick = onAnimeClick,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    Spacer(Modifier.height(18.dp))
                    AnimeThemesSection(state = state, onExpand = onExpandThemes, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(18.dp))

                    // Custom Tabs
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Text(
                            "Episodes",
                            color = if (showEpisodes) AppColors.text else AppColors.textMuted,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.clickable { onToggleEpisodes(true) }
                        )
                        Text(
                            "Details",
                            color = if (!showEpisodes) AppColors.text else AppColors.textMuted,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.clickable { onToggleEpisodes(false) }
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    if (showEpisodes) {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            EpisodeListSection(
                                state = state,
                                onWatchEpisode = onWatchEpisode,
                                onDownloadEpisode = onDownloadEpisode,
                                onDownloadSeason = onDownloadSeason,
                                isPremiumUser = isPremiumUser,
                                watchedEpisode = anime.watchProgress?.episode,
                                currentProgressSeconds = anime.watchProgress?.currentTime,
                                onExtensionChipClick = onExtensionChipClick,
                            )
                        }
                    } else {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            if (!anime.genres.isNullOrEmpty()) {
                                Text("Genres", color = AppColors.text, fontSize = 16.sp)
                                Spacer(Modifier.height(8.dp))
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    anime.genres.forEach { genre ->
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AppColors.surface)
                                                .clickable { onGenreClick(genre) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(genre, color = AppColors.text, fontSize = 13.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(24.dp))
                            }

                            if (!anime.studios.isNullOrEmpty()) {
                                Text("Studios", color = AppColors.text, fontSize = 16.sp)
                                Spacer(Modifier.height(8.dp))
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    anime.studios.forEach { studioObj ->
                                        val studioName = studioObj["name"]?.toString()?.trim('"') ?: ""
                                        if (studioName.isNotBlank()) {
                                            Box(
                                                Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AppColors.surface)
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    studioName,
                                                    color = AppColors.text,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(24.dp))
                            }

                            if (!anime.tags.isNullOrEmpty()) {
                                Text("Tags", color = AppColors.text, fontSize = 16.sp)
                                Spacer(Modifier.height(8.dp))
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    anime.tags.forEach { tagObj ->
                                        val tagName = tagObj["name"]?.toString()?.trim('"') ?: ""
                                        if (tagName.isNotBlank()) {
                                            Box(
                                                Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AppColors.surface)
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(tagName, color = AppColors.textMuted, fontSize = 13.sp)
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
private fun DesktopLayout(
    anime: AnimeDetails,
    state: AnimeInfoUiState,
    onWatchlistUpdate: (String) -> Unit,
    onWatchNow: () -> Unit,
    onWatchEpisode: (Int) -> Unit,
    onGenreClick: (String) -> Unit,
    onDownloadEpisode: (com.r3ap3redit.anisurgex.data.models.EpisodeItem) -> Unit,
    onDownloadSeason: (List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>) -> Unit,
    isPremiumUser: Boolean,
    onShareAnime: () -> Unit,
    onDownloadsClick: () -> Unit,
    onAnimeClick: (String) -> Unit,
    onExit: () -> Unit,
    onBack: () -> Unit,
    onPosterClick: (String) -> Unit = {},
    showFullAnimeTitles: Boolean = false,
    onExpandThemes: () -> Unit = {},
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val baseWidth = 1400.dp
        val scaleFactor = (maxWidth / baseWidth).coerceAtLeast(1f)
        val currentDensity = androidx.compose.ui.platform.LocalDensity.current
        val scaledDensity =
            androidx.compose.ui.unit.Density(currentDensity.density * scaleFactor, currentDensity.fontScale)

        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides scaledDensity) {
            val scrollState = rememberScrollState()

            Column(Modifier.fillMaxSize().background(AppColors.background).verticalScroll(scrollState)) {
                // Hero — Apple TV style (shorter, softer materials)
                Box(Modifier.fillMaxWidth().height(420.dp)) {
                    val bannerUrl = anime.banner?.takeIf {
                        it.isNotBlank() && it != "null" && !it.contains("placeholder") && it.startsWith("http")
                    }
                    val bgImage = bannerUrl ?: anime.bestCoverImage()
                    val hasBanner = bannerUrl != null

                    AsyncImage(
                        model = bgImage,
                        contentDescription = "Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(if (hasBanner) 20.dp else 40.dp)
                            .alpha(if (hasBanner) 0.55f else 0.65f),
                        alignment = Alignment.TopCenter
                    )

                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                0.0f to Color.Black.copy(alpha = 0.92f),
                                0.35f to Color.Black.copy(alpha = 0.55f),
                                0.7f to Color.Black.copy(alpha = 0.2f),
                                1.0f to Color.Transparent
                            )
                        )
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.25f),
                                0.35f to Color.Transparent,
                                0.72f to Color.Black.copy(alpha = 0.55f),
                                1.0f to AppColors.background
                            )
                        )
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.1f), CircleShape)
                                .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .align(Alignment.TopStart)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        com.r3ap3redit.anisurgex.platform.WindowManagementButtons(
                            onClose = onExit,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }

                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 1200.dp)
                                .fillMaxWidth()
                                .padding(start = 40.dp, bottom = 36.dp, end = 40.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 32.dp)
                            ) {
                                var titleExpanded by remember { mutableStateOf(false) }
                                val showExpandedTitle = showFullAnimeTitles || titleExpanded
                                Text(
                                    text = anime.resolveDisplayTitle(),
                                    color = Color.White,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.5).sp,
                                    lineHeight = 42.sp,
                                    maxLines = if (showExpandedTitle) Int.MAX_VALUE else 2,
                                    overflow = if (showExpandedTitle) TextOverflow.Clip else TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { titleExpanded = !titleExpanded }
                                )

                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = stripHtmlTags(anime.description),
                                    color = Color.White.copy(alpha = 0.58f),
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.height(14.dp))

                                // Modern Stat Pills (Rating, Season, Format, Duration, Status)
                                AnimeStatPillsRow(anime = anime)

                                Spacer(Modifier.height(20.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(AppColors.accent, Color(0xFFFF5252))
                                                )
                                            )
                                            .clickable {
                                                if (anime.watchProgress != null && anime.watchProgress.episode != null) {
                                                    onWatchEpisode(anime.watchProgress.episode)
                                                } else {
                                                    onWatchNow()
                                                }
                                            }
                                            .padding(horizontal = 24.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = AppColors.onAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            val watchText =
                                                if (anime.watchProgress != null && anime.watchProgress.episode != null) {
                                                    "Continue · Ep ${anime.watchProgress.episode}"
                                                } else {
                                                    "Watch Now"
                                                }
                                            Text(
                                                watchText,
                                                color = AppColors.onAccent,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Box {
                                        var showSheet by remember { mutableStateOf(false) }
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (state.inWatchlist) AppColors.accent
                                                    else Color.White.copy(alpha = 0.12f)
                                                )
                                                .border(
                                                    0.5.dp,
                                                    Color.White.copy(alpha = 0.12f),
                                                    RoundedCornerShape(12.dp),
                                                )
                                                .clickable { showSheet = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (state.isUpdatingWatchlist) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    color = if (state.inWatchlist) AppColors.onAccent else Color.White,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    if (state.inWatchlist) Icons.Default.Check else Icons.Default.Add,
                                                    contentDescription = "Watchlist",
                                                    tint = if (state.inWatchlist) AppColors.onAccent else Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        if (showSheet) {
                                            WatchlistBottomSheet(
                                                currentFolder = state.folder,
                                                onSelect = { option ->
                                                    showSheet = false
                                                    onWatchlistUpdate(option)
                                                },
                                                onDismiss = { showSheet = false }
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                            .clickable(onClick = onShareAnime),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = "Share",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                watchedProgressSummary(anime)?.let { summary ->
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = summary,
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                    )
                                }
                            }

                            val coverImage = anime.bestCoverImage()
                            AsyncImage(
                                model = coverImage,
                                contentDescription = "Cover Image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(168.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                    .clickable { onPosterClick(coverImage) }
                            )
                        }
                    }
                }

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier
                            .widthIn(max = 1200.dp)
                            .fillMaxWidth()
                            .padding(start = 40.dp, bottom = 48.dp, end = 40.dp)
                    ) {
                        FranchiseOrderSection(
                            state = state,
                            onAnimeClick = onAnimeClick,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(Modifier.height(20.dp))
                        AnimeThemesSection(state = state, onExpand = onExpandThemes, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(24.dp))

                        val episodesPerPage = 100
                        val totalEpisodes = state.episodes.size
                        var currentPageStart by remember(totalEpisodes > 0) {
                            mutableStateOf(
                                if (totalEpisodes > 0) maxOf(
                                    1,
                                    ((totalEpisodes - 1) / episodesPerPage) * episodesPerPage + 1
                                ) else 1
                            )
                        }

                        if (state.isLoadingEpisodes) {
                            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.accent)
                            }
                        } else if (totalEpisodes == 0) {
                            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                Text("No episodes available.", color = AppColors.textMuted, fontSize = 16.sp)
                            }
                        } else {
                            var isAscending by remember { mutableStateOf(false) }
                            var searchQuery by remember { mutableStateOf("") }
                            val pageGroups = (1..totalEpisodes step episodesPerPage).toList()
                            val displayGroups = if (isAscending) pageGroups else pageGroups.reversed()

                            Text(
                                text = "Episodes",
                                color = AppColors.text,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Search bar
                                androidx.compose.foundation.text.BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        color = Color.White,
                                        fontSize = 14.sp
                                    ),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(AppColors.text),
                                    modifier = Modifier
                                        .width(200.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    decorationBox = { innerTextField ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Search,
                                                contentDescription = "Search",
                                                tint = AppColors.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (searchQuery.isEmpty()) {
                                                    Text(
                                                        "Search episodes",
                                                        color = AppColors.textMuted,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                                innerTextField()
                                            }
                                            if (searchQuery.isNotEmpty()) {
                                                Icon(
                                                    Icons.Default.Clear,
                                                    contentDescription = "Clear",
                                                    tint = AppColors.textMuted,
                                                    modifier = Modifier.size(14.dp).clickable { searchQuery = "" }
                                                )
                                            }
                                        }
                                    }
                                )

                                    // Episode Chunks Dropdown
                                    Box(modifier = Modifier.wrapContentSize(Alignment.TopStart)) {
                                        var chunkExpanded by remember { mutableStateOf(false) }
                                        val end = (currentPageStart + episodesPerPage - 1).coerceAtMost(totalEpisodes)
                                        val currentText =
                                            if (pageGroups.size > 1) "Eps $currentPageStart-$end" else "Season 1"

                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                                .clickable { chunkExpanded = true }
                                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = currentText,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Icon(
                                                    imageVector = if (chunkExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Expand",
                                                    tint = AppColors.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        if (chunkExpanded) {
                                            androidx.compose.ui.window.Popup(
                                                alignment = Alignment.TopStart,
                                                onDismissRequest = { chunkExpanded = false },
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .padding(top = 48.dp) // Offset below the button
                                                        .width(200.dp)
                                                        .heightIn(max = 300.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(AppColors.surface)
                                                        .border(
                                                            1.dp,
                                                            Color.White.copy(alpha = 0.05f),
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                        .verticalScroll(rememberScrollState())
                                                        .padding(vertical = 8.dp)
                                                ) {
                                                    displayGroups.forEachIndexed { index, start ->
                                                        val itemEnd =
                                                            (start + episodesPerPage - 1).coerceAtMost(totalEpisodes)
                                                        val isSelected = start == currentPageStart
                                                        val text =
                                                            if (pageGroups.size > 1) "Eps $start-$itemEnd" else "Season 1"

                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable {
                                                                    currentPageStart = start
                                                                    chunkExpanded = false
                                                                }
                                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(text, color = AppColors.text, fontSize = 14.sp)
                                                                if (isSelected) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        null,
                                                                        tint = Color.White,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        if (index < displayGroups.size - 1) {
                                                            Box(
                                                                Modifier.fillMaxWidth().height(1.dp)
                                                                    .background(AppColors.border)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                Spacer(Modifier.weight(1f))

                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isPremiumUser) Color.White
                                            else Color.White.copy(alpha = 0.08f)
                                        )
                                        .border(
                                            0.5.dp,
                                            Color.White.copy(alpha = if (isPremiumUser) 0f else 0.08f),
                                            RoundedCornerShape(10.dp),
                                        )
                                        .clickable(enabled = isPremiumUser && state.episodes.isNotEmpty()) {
                                            onDownloadSeason(state.episodes)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            if (isPremiumUser) Icons.Default.Download else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (isPremiumUser) Color.Black else AppColors.textMuted,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            if (isPremiumUser) "Batch (${state.episodes.size})" else "Premium Batch",
                                            color = if (isPremiumUser) Color.Black else AppColors.textMuted,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                // Sort Button Dropdown
                                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                                    var expanded by remember { mutableStateOf(false) }

                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                            .clickable { expanded = true }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isAscending) "Oldest" else "Newest",
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Icon(
                                                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Expand",
                                                tint = AppColors.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    if (expanded) {
                                        androidx.compose.ui.window.Popup(
                                            alignment = Alignment.TopEnd,
                                            onDismissRequest = { expanded = false },
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .padding(top = 48.dp) // Offset below the button
                                                    .width(180.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(AppColors.surface)
                                                    .border(
                                                        1.dp,
                                                        Color.White.copy(alpha = 0.05f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .padding(vertical = 8.dp)
                                            ) {
                                                // Oldest Option
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            isAscending = true
                                                            expanded = false
                                                        }
                                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("Oldest First", color = AppColors.text, fontSize = 14.sp)
                                                        if (isAscending) {
                                                            Icon(
                                                                Icons.Default.Check,
                                                                null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                // Divider
                                                Box(
                                                    Modifier.fillMaxWidth().height(1.dp)
                                                        .background(AppColors.border)
                                                )

                                                // Newest Option
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            isAscending = false
                                                            expanded = false
                                                        }
                                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("Newest First", color = AppColors.text, fontSize = 14.sp)
                                                        if (!isAscending) {
                                                            Icon(
                                                                Icons.Default.Check,
                                                                null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Episode List
                            val filteredEpisodes = state.episodes.filter {
                                if (searchQuery.isNotBlank()) {
                                    val numMatch = it.number.toString().contains(searchQuery)
                                    val titleMatch = (it.title ?: it.titles?.filterNotNull()?.firstOrNull())?.contains(
                                        searchQuery,
                                        ignoreCase = true
                                    ) == true
                                    numMatch || titleMatch
                                } else {
                                    it.number in currentPageStart until (currentPageStart + episodesPerPage)
                                }
                            }.let { list ->
                                if (isAscending) list.sortedBy { it.number } else list.sortedByDescending { it.number }
                            }

                            val listState = rememberLazyListState()
                            val coroutineScope = rememberCoroutineScope()

                            androidx.compose.runtime.LaunchedEffect(currentPageStart, isAscending, searchQuery) {
                                if (filteredEpisodes.isNotEmpty()) {
                                    listState.animateScrollToItem(0)
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                LazyRow(
                                    state = listState,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pointerInput(Unit) {
                                            detectHorizontalDragGestures { change, dragAmount ->
                                                change.consume()
                                                coroutineScope.launch {
                                                    listState.scrollBy(-dragAmount)
                                                }
                                            }
                                        }
                                ) {
                                    items(filteredEpisodes, key = { it.number }) { episode ->
                                        DesktopEpisodeCard(
                                            episode = episode,
                                            thumbnail = anime.bestCoverImage(),
                                            watchedEpisode = anime.watchProgress?.episode,
                                            currentProgressSeconds = anime.watchProgress?.currentTime,
                                            episodeProgress = state.episodeProgress[episode.number],
                                            modifier = Modifier.animateItem(),
                                            onClick = { onWatchEpisode(episode.number) },
                                            onDownloadClick = { onDownloadEpisode(episode) }
                                        )
                                    }
                                }

                                // Navigation Arrows
                                if (listState.canScrollBackward) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(
                                                    maxOf(
                                                        0,
                                                        listState.firstVisibleItemIndex - 3
                                                    )
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .offset(x = (-24).dp)
                                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.ChevronLeft, "Previous", tint = Color.White)
                                    }
                                }

                                if (listState.canScrollForward) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(
                                                    minOf(
                                                        filteredEpisodes.size - 1,
                                                        listState.firstVisibleItemIndex + 3
                                                    )
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .offset(x = (-24).dp)
                                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.ChevronRight, "Next", tint = Color.White)
                                    }
                                }
                            }
                        } // Close Box (Navigation + LazyRow)
                    } // Close Column
                } // Close Outer Box for episodes
            } // Close Main Scroll Column
        } // Close CompositionLocalProvider
    } // Close BoxWithConstraints
}

@Composable
private fun DesktopEpisodeCard(
    episode: EpisodeItem,
    thumbnail: String?,
    watchedEpisode: Int? = null,
    currentProgressSeconds: Double? = null,
    episodeProgress: EpisodeProgress? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit = {},
) {
    val shape = RoundedCornerShape(14.dp)
    val progress = episodeProgress
    val hasDetailedProgress = progress != null && progress.duration > 0
    val progressPercent = if (hasDetailedProgress) {
        (progress.currentTime / progress.duration).coerceIn(0.0, 1.0)
    } else if (watchedEpisode != null && episode.number == watchedEpisode && (currentProgressSeconds ?: 0.0) > 0.0) {
        0.5 // Estimated mid-point progress for active continue episode
    } else if (watchedEpisode != null && episode.number < watchedEpisode) {
        1.0
    } else 0.0

    Box(
        modifier = modifier
            .width(260.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(AppColors.surface)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .tvFocusableClick(shape = shape, onClick = onClick)
    ) {
        AsyncImage(
            model = thumbnail,
            contentDescription = "Episode ${episode.number}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.15f),
                    0.45f to Color.Transparent,
                    0.7f to Color.Black.copy(alpha = 0.6f),
                    1.0f to Color.Black.copy(alpha = 0.92f)
                )
            )
        )

        // Center Play Icon Overlay
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        // Top right download icon
        IconButton(
            onClick = onDownloadClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(30.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
        ) {
            Icon(
                Icons.Default.Download,
                contentDescription = "Download",
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(15.dp)
            )
        }

        // Top left episode number pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                "EP ${episode.number}",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val statusLabel = when {
                progressPercent >= 0.9 -> "WATCHED"
                progressPercent > 0.0 -> "IN PROGRESS"
                watchedEpisode != null && episode.number < watchedEpisode -> "WATCHED"
                watchedEpisode != null && episode.number == watchedEpisode ->
                    if ((currentProgressSeconds ?: 0.0) > 0.0) "IN PROGRESS" else "LAST WATCHED"
                episode.filler == true -> "FILLER"
                episode.recap == true -> "RECAP"
                else -> null
            }

            if (statusLabel != null) {
                ProgressBadge(statusLabel)
                Spacer(Modifier.height(4.dp))
            }

            val title = episode.title ?: episode.titles?.filterNotNull()?.firstOrNull() ?: "Episode ${episode.number}"
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!episode.ago.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(episode.ago, color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp)
            }
        }

        // Bottom progress bar indicator
        if (progressPercent > 0.0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressPercent.toFloat())
                        .height(3.dp)
                        .background(Color(0xFFE50914))
                )
            }
        }
    }
}

@Composable
private fun WatchlistDropdownIcon(
    state: AnimeInfoUiState,
    onUpdate: (String) -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }

    IconButton(onClick = { showSheet = true }) {
        if (state.isUpdatingWatchlist) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Icon(
                if (state.inWatchlist) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Watchlist",
                tint = Color.White
            )
        }
    }

    if (showSheet) {
        WatchlistBottomSheet(
            currentFolder = state.folder,
            onSelect = { option ->
                showSheet = false
                onUpdate(option)
            },
            onDismiss = { showSheet = false }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeasonBatchPickerDialog(
    episodes: List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>,
    onDismiss: () -> Unit,
    onConfirm: (episodes: List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>, server: String, preferDub: Boolean) -> Unit,
) {
    val serverRepository = remember { com.r3ap3redit.anisurgex.AppComponent.serverRepository }
    val catalogServers by serverRepository.servers.collectAsState()
    // Recommended batch servers (Anikage, Anitaku, AniDB, Miruro) shown first, then the rest of the catalog.
    val batchServers = remember(catalogServers) {
        val available = catalogServers
            .filterNot { it.id.equals("animepahe", ignoreCase = true) }
            .filterNot { it.playerType == PlayerType.WEBVIEW }
        val byId = available.associateBy { it.id.lowercase() }
        val recommended = BATCH_RECOMMENDED_SERVERS.mapNotNull { id ->
            byId[id.lowercase()] ?: when (id.lowercase()) {
                // Surface requested servers even if the live catalog hasn't loaded them yet.
                "anidb" -> com.r3ap3redit.anisurgex.data.models.ServerInfo(id = "anidb", label = "AniDB", type = "sub_dub")
                "miruro" -> com.r3ap3redit.anisurgex.data.models.ServerInfo(id = "miruro", label = "Miruro", type = "sub_dub")
                "anikage" -> com.r3ap3redit.anisurgex.data.models.ServerInfo(id = "anikage", label = "Anikage", type = "sub")
                "anitaku-1" -> com.r3ap3redit.anisurgex.data.models.ServerInfo(
                    id = "anitaku-1",
                    label = "Anitaku 1",
                    type = "sub"
                )

                "anitaku" -> com.r3ap3redit.anisurgex.data.models.ServerInfo(id = "anitaku", label = "Anitaku", type = "sub")
                else -> null
            }
        }
        val recommendedIds = recommended.map { it.id.lowercase() }.toSet()
        val rest = available.filterNot { it.id.lowercase() in recommendedIds }
        (recommended + rest).distinctBy { it.id.lowercase() }
    }

    var selectedServer by remember(batchServers) {
        mutableStateOf(batchServers.firstOrNull()?.id ?: "anikage")
    }
    val selectedServerInfo = remember(selectedServer, batchServers) {
        batchServers.firstOrNull { it.id.equals(selectedServer, ignoreCase = true) }
    }
    var preferDub by remember { mutableStateOf(false) }
    // Sub-only servers can't honour a Dub batch — reset to Sub when one is picked.
    LaunchedEffect(selectedServerInfo) {
        if (selectedServerInfo?.supportsDub == false) preferDub = false
    }

    val sortedEpisodes = remember(episodes) {
        episodes
            .filter { it.number > 0 }
            .sortedBy { it.number }
    }
    var selectedNumbers by remember(sortedEpisodes) {
        mutableStateOf(sortedEpisodes.take(12).map { it.number }.toSet())
    }
    var rangeStart by remember(sortedEpisodes) {
        mutableStateOf(
            sortedEpisodes.firstOrNull()?.number?.toString().orEmpty()
        )
    }
    var rangeEnd by remember(sortedEpisodes) {
        mutableStateOf(
            sortedEpisodes.getOrNull(11)?.number?.toString() ?: sortedEpisodes.lastOrNull()?.number?.toString()
                .orEmpty()
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    val filteredEpisodes = remember(sortedEpisodes, searchQuery) {
        if (searchQuery.isBlank()) {
            sortedEpisodes
        } else {
            val query = searchQuery.trim().lowercase()
            sortedEpisodes.filter {
                it.number.toString().contains(query) ||
                        it.title?.lowercase()?.contains(query) == true
            }
        }
    }
    val selectedEpisodes = remember(sortedEpisodes, selectedNumbers) {
        sortedEpisodes.filter { it.number in selectedNumbers }
    }

    fun selectFirst(count: Int) {
        selectedNumbers = sortedEpisodes.take(count).map { it.number }.toSet()
    }

    val focusManager = LocalFocusManager.current
    AlertDialog(
        onDismissRequest = { focusManager.safeClearFocus(force = true); onDismiss() },
        containerColor = AppColors.surface,
        title = {
            Text("Batch download", color = AppColors.text, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Text(
                        "Choose up to ${com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES} episodes. You can use a quick range or pick episodes manually.",
                        color = AppColors.textMuted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val quickActions = listOf(
                                "12 eps" to 12,
                                "24 eps" to 24,
                            )
                            quickActions.forEach { (label, count) ->
                                AssistChip(
                                    onClick = { selectFirst(count) },
                                    label = { Text(label) },
                                    enabled = sortedEpisodes.isNotEmpty(),
                                )
                            }
                            AssistChip(
                                onClick = {
                                    selectedNumbers =
                                        sortedEpisodes.take(com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES)
                                            .map { it.number }.toSet()
                                },
                                label = { Text("Select All") },
                                enabled = sortedEpisodes.isNotEmpty(),
                            )
                            AssistChip(
                                onClick = {
                                    selectedNumbers = emptySet()
                                },
                                label = { Text("Clear All") },
                                enabled = selectedNumbers.isNotEmpty(),
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Search episode number or title...",
                                    color = AppColors.textMuted,
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = AppColors.text,
                                unfocusedTextColor = AppColors.text,
                                focusedBorderColor = AppColors.border,
                                unfocusedBorderColor = AppColors.border,
                                focusedLabelColor = AppColors.text,
                                unfocusedLabelColor = AppColors.textMuted,
                            ),
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.heightIn(max = 320.dp).fillMaxWidth()) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(filteredEpisodes, key = { it.number }) { episode ->
                                    val checked = episode.number in selectedNumbers
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (checked) AppColors.surfaceVariant else AppColors.surface)
                                            .clickable {
                                                selectedNumbers = if (checked) {
                                                    selectedNumbers - episode.number
                                                } else if (selectedNumbers.size < com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES) {
                                                    selectedNumbers + episode.number
                                                } else {
                                                    selectedNumbers
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { next ->
                                                selectedNumbers = if (next) {
                                                    if (selectedNumbers.size < com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES) selectedNumbers + episode.number else selectedNumbers
                                                } else {
                                                    selectedNumbers - episode.number
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = AppColors.accent,
                                                uncheckedColor = AppColors.textMuted,
                                                checkmarkColor = AppColors.onAccent,
                                            ),
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "Episode ${episode.number}",
                                                color = AppColors.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            episode.title?.takeIf { it.isNotBlank() }?.let {
                                                Text(
                                                    it,
                                                    color = AppColors.textMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = rangeStart,
                                onValueChange = { rangeStart = it.filter(Char::isDigit).take(4) },
                                label = { Text("From") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = AppColors.text,
                                    unfocusedTextColor = AppColors.text,
                                    focusedBorderColor = AppColors.border,
                                    unfocusedBorderColor = AppColors.border,
                                    focusedLabelColor = AppColors.text,
                                    unfocusedLabelColor = AppColors.textMuted,
                                ),
                            )
                            OutlinedTextField(
                                value = rangeEnd,
                                onValueChange = { rangeEnd = it.filter(Char::isDigit).take(4) },
                                label = { Text("To") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = AppColors.text,
                                    unfocusedTextColor = AppColors.text,
                                    focusedBorderColor = AppColors.border,
                                    unfocusedBorderColor = AppColors.border,
                                    focusedLabelColor = AppColors.text,
                                    unfocusedLabelColor = AppColors.textMuted,
                                ),
                            )
                            Button(
                                onClick = {
                                    val start = rangeStart.toIntOrNull()
                                    val end = rangeEnd.toIntOrNull()
                                    if (start != null && end != null) {
                                        val low = minOf(start, end)
                                        val high = maxOf(start, end)
                                        selectedNumbers = sortedEpisodes
                                            .filter { it.number in low..high }
                                            .take(com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES)
                                            .map { it.number }
                                            .toSet()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.accent,
                                    contentColor = AppColors.onAccent
                                ),
                            ) {
                                Text("Use")
                            }
                        }

                        Text(
                            "Selected ${selectedEpisodes.size} episode${if (selectedEpisodes.size == 1) "" else "s"}",
                            color = AppColors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // ── Audio (Sub / Dub) ─────────────────────────────────────────
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Audio", color = AppColors.textMuted, fontSize = 13.sp)
                        val dubSupported = selectedServerInfo?.supportsDub != false
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(false to "Sub", true to "Dub").forEach { (dub, label) ->
                                val enabled = !dub || dubSupported
                                val isSelected = preferDub == dub
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSelected -> AppColors.accent
                                                else -> AppColors.surface
                                            }
                                        )
                                        .then(if (enabled) Modifier.clickable { preferDub = dub } else Modifier)
                                        .alpha(if (enabled) 1f else 0.35f)
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) AppColors.onAccent else AppColors.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        if (selectedServerInfo?.supportsDub == false) {
                            Text(
                                "${selectedServerInfo.displayName} is Sub-only.",
                                color = AppColors.textDim,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }

                // ── Server (recommended first) ────────────────────────────────
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Server", color = AppColors.textMuted, fontSize = 13.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(batchServers, key = { it.id }) { server ->
                                val isSelected = server.id.equals(selectedServer, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AppColors.accent else AppColors.surface)
                                        .clickable { selectedServer = server.id }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = server.displayName,
                                        color = if (isSelected) AppColors.onAccent else AppColors.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Text(
                            "If the selected server fails, we try Anikage, Anitaku, AniDB, then Miruro automatically.",
                            color = AppColors.textDim,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedEpisodes.isNotEmpty(),
                onClick = { onConfirm(selectedEpisodes, selectedServer, preferDub) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = AppColors.onAccent
                ),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = { focusManager.safeClearFocus(force = true); onDismiss() }) {
                Text("Cancel", color = AppColors.textMuted)
            }
        },
    )
}

@Composable
private fun ExtensionMappingChip(
    status: ExtensionMappingStatus,
    mappedTitle: String?,
    onClick: () -> Unit,
) {
    if (status == ExtensionMappingStatus.Idle) return
    val label = when (status) {
        ExtensionMappingStatus.Searching -> "Extension: Searching…"
        ExtensionMappingStatus.Mapped -> "Extension: Found — ${mappedTitle.orEmpty()}"
        ExtensionMappingStatus.Failed -> "Extension: No match found — tap to retry"
        ExtensionMappingStatus.NeedsPick -> "Extension: Pick correct title"
        ExtensionMappingStatus.Idle -> return
    }
    Spacer(Modifier.height(10.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.surface)
            .border(1.dp, AppColors.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = AppColors.textMuted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeListSection(
    state: AnimeInfoUiState,
    onWatchEpisode: (Int) -> Unit,
    onDownloadEpisode: (com.r3ap3redit.anisurgex.data.models.EpisodeItem) -> Unit,
    onDownloadSeason: (List<com.r3ap3redit.anisurgex.data.models.EpisodeItem>) -> Unit,
    isPremiumUser: Boolean,
    watchedEpisode: Int? = null,
    currentProgressSeconds: Double? = null,
    onExtensionChipClick: () -> Unit = {},
) {
    if (state.isLoadingEpisodes) {
        Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.accent, strokeWidth = 2.dp)
        }
        return
    }

    if (state.episodes.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            Text("No episodes found", color = AppColors.textMuted)
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var currentPageStart by remember { mutableStateOf(1) }
    val episodesPerPage = 100
    val totalEpisodes = state.episodes.size
    val pageGroups = (1..totalEpisodes step episodesPerPage).toList()

    Column(Modifier.fillMaxWidth()) {
        ExtensionMappingChip(
            status = state.extensionMappingStatus,
            mappedTitle = state.extensionMappedTitle,
            onClick = onExtensionChipClick,
        )
        // Season header + Group selector
        var showGroupSheet by remember { mutableStateOf(false) }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.surface)
                .clickable { showGroupSheet = true }
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val end = (currentPageStart + episodesPerPage - 1).coerceAtMost(totalEpisodes)
                    Text(
                        "Episodes $currentPageStart - $end",
                        color = AppColors.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$totalEpisodes episodes / Released ${state.details?.subbed ?: totalEpisodes}",
                        color = AppColors.textMuted,
                        fontSize = 13.sp
                    )
                }
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand",
                    tint = AppColors.text
                )
            }
        }

        val focusManager = LocalFocusManager.current
        if (showGroupSheet) {
            ModalBottomSheet(
                onDismissRequest = { focusManager.safeClearFocus(force = true); showGroupSheet = false },
                containerColor = AppColors.surface,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                dragHandle = {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(AppColors.textMuted.copy(alpha = 0.3f))
                        )
                    }
                }
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 32.dp)
                ) {
                    Text(
                        "Select Episode Range",
                        color = AppColors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    pageGroups.forEach { start ->
                        val end = (start + episodesPerPage - 1).coerceAtMost(totalEpisodes)
                        val isSelected = start == currentPageStart
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) AppColors.surfaceVariant else Color.Transparent)
                                .clickable {
                                    currentPageStart = start
                                    showGroupSheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Episodes $start - $end",
                                color = AppColors.text,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, null, tint = AppColors.text, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(
                onClick = {
                    if (isPremiumUser && state.episodes.isNotEmpty()) {
                        onDownloadSeason(state.episodes)
                    }
                },
                enabled = state.episodes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPremiumUser) AppColors.accent else AppColors.surface.copy(alpha = 0.7f),
                    disabledContainerColor = AppColors.surface.copy(alpha = 0.5f),
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Icon(
                    if (isPremiumUser) Icons.Default.Download else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isPremiumUser) AppColors.onAccent else AppColors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isPremiumUser) "Download Batch (${state.episodes.size})" else "Premium Batch",
                    color = if (isPremiumUser) AppColors.onAccent else AppColors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            placeholder = { Text("Search episode...", color = AppColors.textMuted, fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Search,
                    null,
                    tint = AppColors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            Icons.Default.Clear,
                            null,
                            tint = AppColors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppColors.border,
                unfocusedBorderColor = AppColors.border,
                focusedContainerColor = AppColors.surface,
                unfocusedContainerColor = AppColors.surface,
                focusedTextColor = AppColors.text,
                unfocusedTextColor = AppColors.text,
                cursorColor = AppColors.text
            ),
            shape = RoundedCornerShape(10.dp),
            singleLine = true
        )

        Spacer(Modifier.height(16.dp))

        // Filtered episode cards
        val filtered = state.episodes.filter {
            val num = it.number
            val inRange = num >= currentPageStart && num < currentPageStart + episodesPerPage
            if (searchQuery.isEmpty()) return@filter inRange
            val matchNum = num.toString().contains(searchQuery)
            val titleMatches = (it.title ?: it.titles?.filterNotNull()?.firstOrNull())?.contains(
                searchQuery,
                ignoreCase = true
            ) == true
            inRange && (matchNum || titleMatches)
        }.sortedBy { it.number }

        // List of episodes - use Lazy to avoid composing all page items and reduce memory pressure / OOM
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
        ) {
            items(filtered, key = { it.number }) { episode ->
                EpisodeItemRow(
                    episode = episode,
                    thumbnail = state.details?.image ?: state.details?.poster ?: state.details?.cover,
                    watchedEpisode = watchedEpisode,
                    currentProgressSeconds = currentProgressSeconds,
                    episodeProgress = state.episodeProgress[episode.number],
                    onClick = { onWatchEpisode(episode.number) },
                    onDownloadClick = { onDownloadEpisode(episode) }
                )
            }
        }
    }
}

@Composable
private fun EpisodeItemRow(
    episode: EpisodeItem,
    thumbnail: String?,
    watchedEpisode: Int? = null,
    currentProgressSeconds: Double? = null,
    episodeProgress: EpisodeProgress? = null,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit = {},
) {
    val progressFraction = if (episodeProgress != null && episodeProgress.duration > 0) {
        (episodeProgress.currentTime / episodeProgress.duration).coerceIn(0.0, 1.0)
    } else 0.0

    // Modernized card style for episode item
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.surface)
            .border(1.dp, AppColors.border, RoundedCornerShape(12.dp))
            .tvFocusableClick(shape = RoundedCornerShape(12.dp), onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail — 16:9 aspect ratio with modern overlay
            Box(
                Modifier
                    .weight(0.42f)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.surface)
            ) {
                if (thumbnail != null) {
                    AsyncImage(
                        model = thumbnail,
                        contentDescription = "Episode ${episode.number}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Gradient overlay
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                        )
                    )
                )

                Icon(
                    Icons.Default.PlayCircle,
                    contentDescription = "Play",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(32.dp).align(Alignment.Center)
                )

                Text(
                    text = episode.number.toString().padStart(2, '0'),
                    color = AppColors.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Info and Download
            Row(
                modifier = Modifier.weight(0.58f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val title =
                        episode.title ?: episode.titles?.filterNotNull()?.firstOrNull() ?: "Episode ${episode.number}"
                    Text(
                        text = title,
                        color = AppColors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "EP ${episode.number}",
                            color = AppColors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        when {
                            episodeProgress != null && progressFraction >= 0.9 -> {
                                ProgressBadge("WATCHED")
                            }

                            episodeProgress != null && progressFraction > 0.0 -> {
                                ProgressBadge("IN PROGRESS")
                            }

                            watchedEpisode != null && episode.number < watchedEpisode -> {
                                ProgressBadge("WATCHED")
                            }

                            watchedEpisode != null && episode.number == watchedEpisode -> {
                                ProgressBadge(
                                    if ((currentProgressSeconds ?: 0.0) > 0.0) "IN PROGRESS" else "LAST WATCHED"
                                )
                            }
                        }
                        if (episode.filler == true) {
                            Text(
                                text = "FILLER",
                                color = Color(0xFFFF9800),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (episode.recap == true) {
                            Text(
                                text = "RECAP",
                                color = Color(0xFF2196F3),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (episode.ago != null) {
                            Text(
                                text = "• ${episode.ago}",
                                color = Color.White.copy(alpha = 0.3f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Modernized Download button
                IconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(32.dp)
                        .background(AppColors.surface, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = "Download",
                        tint = AppColors.text,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Red progress bar at the bottom showing how much was watched
        if (episodeProgress != null && progressFraction > 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(AppColors.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.toFloat())
                        .height(3.dp)
                        .background(Color(0xFFE50914))
                )
            }
        }
    }
}

@Composable
private fun ProgressBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(AppColors.surface)
            .border(1.dp, AppColors.border, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = AppColors.text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun watchedProgressSummary(anime: AnimeDetails): String? {
    val progress = anime.watchProgress ?: return null
    val episode = progress.episode ?: return null
    if (episode <= 0) return null
    val currentTime = progress.currentTime
    val fullyWatchedUntil = (episode - 1).coerceAtLeast(0)
    val fullyWatchedPart = if (fullyWatchedUntil > 0) "Watched EP 1-$fullyWatchedUntil" else null
    val currentPart = if ((currentTime ?: 0.0) > 0.0) {
        "Now at EP $episode • ${formatProgressTime(currentTime ?: 0.0)}"
    } else {
        "Last opened EP $episode"
    }
    return listOfNotNull(fullyWatchedPart, currentPart).joinToString("\n").ifBlank { null }
}

private fun formatProgressTime(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    } else {
        "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }
}

/** Mix of minutes vs seconds across API fields — keep download size estimate in the right ballpark. */
private fun estimateDownloadDurationSeconds(ep: EpisodeItem?, animeFallbackMinutes: Int?): Long {
    fun coerceToSeconds(raw: Int): Long {
        val v = raw.toLong().coerceAtLeast(1)
        return if (v > 500) v else v * 60L
    }
    ep?.duration?.takeIf { it > 0 }?.let { return coerceToSeconds(it) }
    animeFallbackMinutes?.takeIf { it > 0 }?.let { return coerceToSeconds(it) }
    return 24L * 60L
}

@Composable
private fun FullScreenImagePreview(
    imageUrl: String,
    animeTitle: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = "Full screen poster",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Top close button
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

        // Bottom save button
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(enabled = !isSaving) {
                    scope.launch {
                        isSaving = true
                        saveMessage = null
                        try {
                            val response = com.r3ap3redit.anisurgex.AppComponent.httpClient.get(imageUrl)
                            val bytes = response.body<ByteArray>()
                            val safeName = animeTitle.take(50)
                                .replace(Regex("[^a-zA-Z0-9 ]"), "")
                                .trim()
                                .ifBlank { "anime" }
                            val fileName =
                                "$safeName - ${kotlinx.datetime.Clock.System.now().toEpochMilliseconds()}.jpg"
                            val dir = com.r3ap3redit.anisurgex.utils.getDownloadsDirectory()
                            val imagesDir = "$dir/Images"
                            com.r3ap3redit.anisurgex.platform.KmpFileSystem.createDirectories(imagesDir)
                            com.r3ap3redit.anisurgex.platform.KmpFileSystem.write(
                                "$imagesDir/$fileName",
                                bytes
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
                text = if (saveMessage != null) saveMessage!! else "Save Image",
                color = Color.White,
                fontSize = 14.sp,
            )
        }
    }
}
