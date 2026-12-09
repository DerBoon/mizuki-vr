package com.r3ap3redit.anisurgex.screens.info

import com.r3ap3redit.anisurgex.utils.formatFloat
import com.r3ap3redit.anisurgex.theme.MizukiUi
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.platform.LocalUriHandler
import com.r3ap3redit.anisurgex.ui.safeClearFocus
import com.r3ap3redit.anisurgex.ui.ChristmasTree
import com.r3ap3redit.anisurgex.ui.SnowfallOverlay
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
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
import com.r3ap3redit.anisurgex.data.models.resolvedTitle
import com.r3ap3redit.anisurgex.theme.MizukiPlayerTypography
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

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
    val rememberAudioLang by AppComponent.settingsStore.rememberAudioLangFlow.collectAsState(initial = false)
    val preferredWatchLang = if (preferDub) "dub" else "sub"
    val scope = rememberCoroutineScope()

    var showLangPicker by remember { mutableStateOf(false) }
    var pendingWatchSlug by remember { mutableStateOf("") }
    var pendingWatchEpisode by remember { mutableStateOf(1) }

    fun requestWatch(slug: String, episode: Int) {
        pendingWatchSlug = slug
        pendingWatchEpisode = episode
        // Saved preference: stream immediately with default Sub/Dub (no prompt).
        if (rememberAudioLang) {
            onWatchEpisode(slug, preferredWatchLang, episode)
        } else {
            showLangPicker = true
        }
    }

    fun applyWatchLang(lang: String, savePreference: Boolean) {
        showLangPicker = false
        val slug = pendingWatchSlug
        val episode = pendingWatchEpisode
        if (savePreference) {
            scope.launch {
                AppComponent.settingsStore.setDefaultLang(lang == "dub")
                AppComponent.settingsStore.setRememberAudioLang(true)
            }
        }
        onWatchEpisode(slug, lang, episode)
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
                        synonyms = details.synonyms.orEmpty(),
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
            containerColor = Color(0xF20E1018),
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
                            color = MizukiInfoTokens.Amber,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(
                        batchPreflightError ?: batchPreflightMessage.orEmpty(),
                        color = MizukiInfoTokens.Secondary,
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
                            containerColor = AppColors.text,
                            contentColor = Color.Black,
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
            onSelectSub = { save -> applyWatchLang("sub", save) },
            onSelectDub = { save -> applyWatchLang("dub", save) },
            onDismiss = { showLangPicker = false },
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(MizukiUi.Black)) {
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MizukiInfoTokens.Amber, strokeWidth = 3.dp)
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
                            val target = resolveContinueTarget(anime, state.episodeProgress, state.episodes)
                            onWatchEpisode(anime.activeSlug, tvLang, target.episodeNumber)
                        },
                        onWatchEpisode = { epNum ->
                            onWatchEpisode(anime.activeSlug, tvLang, epNum)
                        },
                        onPosterClick = { previewImageUrl = it },
                        showFullAnimeTitles = showFullAnimeTitles,
                    )
                } else {
                    MizukiAnimeInfoLayout(
                        anime = anime,
                        state = state,
                        isDesktop = isDesktop,
                        onBack = onBack,
                        onWatchlistUpdate = { viewModel.updateWatchlist(it) },
                        onWatchNow = {
                            val target = resolveContinueTarget(anime, state.episodeProgress, state.episodes)
                            requestWatch(anime.activeSlug, target.episodeNumber)
                        },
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
    return "$title\nWatch this on Mizuki:\nhttps://mizuki.to/anime/$id"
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
    val epCount = anime.episodesTotal.takeIf { it > 0 }
        ?: anime.lastEpisode?.takeIf { it > 0 }
        ?: anime.episodes?.size?.takeIf { it > 0 }
    val epCountLabel = epCount?.let { "$it Episodes" }
    val durationLabel = anime.duration?.takeIf { it > 0 }?.let { "${it}m/ep" }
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
                    .background(MizukiInfoTokens.Amber.copy(alpha = 0.12f))
                    .border(1.dp, MizukiInfoTokens.Amber.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = MizukiInfoTokens.Amber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        scoreText,
                        color = MizukiInfoTokens.AmberLight,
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

        if (epCountLabel != null) {
            GlassStatPill(icon = Icons.Default.VideoLibrary, text = epCountLabel)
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
                    .background(AppColors.text.copy(alpha = 0.08f))
                    .border(1.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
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
                        color = AppColors.text.copy(alpha = 0.9f),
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
            .background(AppColors.text.copy(alpha = 0.08f))
            .border(1.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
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
                    tint = AppColors.text.copy(alpha = 0.7f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text,
                color = AppColors.text.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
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
                color = MizukiInfoTokens.Amber,
                trackColor = AppColors.text.copy(alpha = 0.10f),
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
private fun MizukiMusicTabSection(
    state: AnimeInfoUiState,
    isDesktop: Boolean,
    onExpandThemes: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf("OP") }
    var selectedTheme by remember { mutableStateOf<AnimeThemeItem?>(null) }
    LaunchedEffect(state.details?.animeId, state.themesAnilistId) {
        selectedTheme = null
    }
    var downloadStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(downloadStatus) {
        if (downloadStatus != null) {
            kotlinx.coroutines.delay(3000)
            downloadStatus = null
        }
    }

    val filteredThemes = remember(state.themes, selectedCategory) {
        if (selectedCategory.isBlank()) state.themes
        else state.themes.filter { it.type.equals(selectedCategory, ignoreCase = true) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Openings & Endings", color = AppColors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${filteredThemes.size} sound tracks available",
                    color = MizukiInfoTokens.Secondary,
                    fontSize = 12.5.sp,
                )
            }
            if (filteredThemes.isNotEmpty()) {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(MizukiInfoTokens.Amber.copy(alpha = 0.16f))
                        .border(1.dp, MizukiInfoTokens.Amber.copy(alpha = 0.40f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        "${filteredThemes.size} tracks",
                        color = MizukiInfoTokens.AmberLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Category Switcher
        Row(
            modifier = if (isDesktop) Modifier.widthIn(max = 360.dp) else Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp))
                    .background(AppColors.text.copy(alpha = 0.055f))
                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                    .padding(4.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("OP" to "Openings", "ED" to "Endings").forEach { (type, label) ->
                        val active = selectedCategory == type
                        val count = state.themes.count { it.type.equals(type, ignoreCase = true) }
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(999.dp))
                                .background(if (active) AppColors.text.copy(alpha = 0.16f) else Color.Transparent)
                                .border(if (active) 1.dp else 0.dp, if (active) AppColors.text.copy(alpha = 0.30f) else Color.Transparent, RoundedCornerShape(999.dp))
                                .clickable { selectedCategory = type },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (count > 0) "$label ($count)" else label,
                                color = if (active) AppColors.text else MizukiInfoTokens.Secondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoadingThemes) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MizukiInfoTokens.Amber)
            }
        } else if (filteredThemes.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MizukiInfoTokens.Card)
                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(16.dp))
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("No themes available in this category", color = MizukiInfoTokens.Secondary, fontSize = 13.sp)
            }
        } else {
            val musicColumns = if (isDesktop) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredThemes.chunked(musicColumns).forEach { rowThemes ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowThemes.forEach { theme ->
                            Row(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                    .background(MizukiInfoTokens.Card)
                                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(16.dp))
                                    .clickable { selectedTheme = theme }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape)
                                        .background(MizukiInfoTokens.Amber.copy(alpha = 0.16f))
                                        .border(1.dp, MizukiInfoTokens.Amber.copy(alpha = 0.40f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.PlayArrow, "Play", tint = MizukiInfoTokens.AmberLight, modifier = Modifier.size(19.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${theme.displayType} ${theme.sequence ?: ""}".trim(),
                                        color = MizukiInfoTokens.AmberLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        theme.songTitle,
                                        color = AppColors.text,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (theme.artists.isNotEmpty()) {
                                        Text(
                                            theme.artists.joinToString(),
                                            color = MizukiInfoTokens.Secondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { downloadThemeFile(theme.playableUrl, theme.songTitle) { downloadStatus = it } },
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(AppColors.text.copy(alpha = 0.08f))
                                        .border(1.dp, AppColors.text.copy(alpha = 0.12f), CircleShape),
                                ) {
                                    Icon(Icons.Default.Download, "Download", tint = AppColors.text, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (rowThemes.size < musicColumns) {
                            repeat(musicColumns - rowThemes.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        downloadStatus?.let { status ->
            Text(
                text = status,
                color = if (status.startsWith("Downloaded")) MizukiInfoTokens.AmberLight else MizukiInfoTokens.Secondary,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
            )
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
private fun ThemePreviewDialog(theme: AnimeThemeItem, onDismiss: () -> Unit, onDownload: () -> Unit) {
    val url = theme.playableUrl ?: return
    val playerState = rememberVideoPlayerState(
        url = url,
        mediaKey = theme.id,
        showControls = true,
        enableSubs = false,
        autoPlay = true,
        loop = true,
        prefetchStart = true,
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xF20E1018))
                .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(18.dp)),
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
                Text(theme.songTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (theme.artists.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(theme.artists.joinToString(), color = MizukiInfoTokens.Secondary, fontSize = 13.sp)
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
            .background(MizukiInfoTokens.Card)
            .border(
                width = if (item.isCurrent) 1.5.dp else 1.dp,
                color = if (item.isCurrent) MizukiInfoTokens.Amber else MizukiInfoTokens.Border,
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
 * Recommended batch-download servers in priority order: home2, home, then Anikage/Anitaku/AniDB/Miruro.
 * The user's pick is always tried first; these are the fallbacks if it fails.
 */
private val BATCH_RECOMMENDED_SERVERS = listOf("anikoto-m3", "flix", "anikage", "anitaku-1", "anitaku", "anidb", "miruro")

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
    val sampleEpisodes = if (episodes.size <= 3) {
        episodes
    } else {
        listOfNotNull(
            episodes.firstOrNull(),
            episodes.getOrNull(episodes.size / 2),
            episodes.lastOrNull(),
        ).distinctBy { it.number }
    }

    for (server in candidates) {
        onStatus("Checking $server ($audioLabel)...")
        val isWorking = coroutineScope {
            val results = sampleEpisodes.map { episode ->
                async {
                    runCatching {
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
                }
            }.awaitAll()
            results.any { it }
        }

        if (isWorking) {
            onStatus("$server ($audioLabel) is ready. Queueing batch...")
            return server
        }
        onFailure(server, sampleEpisodes)
    }
    // If none of the samples matched, still fallback to preferredServer since DownloadManager will attempt multi-server fallback per episode.
    return candidates.firstOrNull()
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

    Box(modifier = Modifier.fillMaxSize().background(MizukiUi.Black)) {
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
        // Seasonal dressing: snow over the whole TV backdrop
        SnowfallOverlay(Modifier.fillMaxSize(), flakeCount = 60)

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

private enum class MizukiInfoTab(val label: String) {
    Overview("Overview"),
    Episodes("Episodes"),
    Download("Download"),
    Details("Details"),
    Music("More"),
}

private object MizukiInfoTokens {
    val Oled: Color get() = AppColors.background
    val Amber = Color(0xFFF59E0B)
    val AmberLight = Color(0xFFFBBF24)
    val Primary: Color get() = AppColors.text
    val Secondary: Color get() = AppColors.textMuted
    val Muted: Color get() = AppColors.textDim
    val Border: Color get() = AppColors.text.copy(alpha = 0.14f)
    val Card: Color get() = AppColors.surface.copy(alpha = 0.72f)
}

private fun Modifier.mizukiInfoGlass(
    hazeState: HazeState,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(18.dp),
    active: Boolean = false,
): Modifier = clip(shape)
    .hazeEffect(
        state = hazeState,
        style = HazeStyle(
            tints = listOf(
                HazeTint(
                    if (active) MizukiInfoTokens.Amber.copy(alpha = 0.16f)
                    else MizukiInfoTokens.Card,
                ),
                HazeTint(AppColors.text.copy(alpha = if (active) 0.09f else 0.045f)),
            ),
            blurRadius = 28.dp,
            noiseFactor = 0.025f,
        ),
    )
    .background(
        Brush.verticalGradient(
            listOf(
                AppColors.text.copy(alpha = if (active) 0.12f else 0.08f),
                if (active) MizukiInfoTokens.Amber.copy(alpha = 0.10f)
                else AppColors.surface.copy(alpha = 0.72f),
            ),
        ),
    )
    .border(
        1.dp,
        if (active) MizukiInfoTokens.Amber.copy(alpha = 0.55f) else MizukiInfoTokens.Border,
        shape,
    )

private fun Modifier.overlapUp(amount: androidx.compose.ui.unit.Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val overlap = amount.roundToPx().coerceIn(0, placeable.height)
    layout(placeable.width, (placeable.height - overlap).coerceAtLeast(0)) {
        placeable.placeRelative(0, -overlap)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MizukiAnimeInfoLayout(
    anime: AnimeDetails,
    state: AnimeInfoUiState,
    isDesktop: Boolean,
    onBack: () -> Unit,
    onWatchlistUpdate: (String) -> Unit,
    onWatchNow: () -> Unit,
    onWatchEpisode: (Int) -> Unit,
    onGenreClick: (String) -> Unit,
    onDownloadEpisode: (EpisodeItem) -> Unit,
    onDownloadSeason: (List<EpisodeItem>) -> Unit,
    isPremiumUser: Boolean,
    onShareAnime: () -> Unit,
    onDownloadsClick: () -> Unit,
    onAnimeClick: (String) -> Unit,
    onPosterClick: (String) -> Unit,
    showFullAnimeTitles: Boolean,
    onExpandThemes: () -> Unit,
    onExtensionChipClick: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(MizukiInfoTab.Overview) }
    var episodeSearch by remember { mutableStateOf("") }
    var rangeStart by remember { mutableStateOf(1) }
    var showRangeSheet by remember { mutableStateOf(false) }
    val hazeState = remember { HazeState() }
    val uriHandler = LocalUriHandler.current
    val contentWidth = if (isDesktop) 1240.dp else 680.dp
    val sidePadding = if (isDesktop) 32.dp else 16.dp
    val heroHeight = if (isDesktop) 430.dp else 290.dp
    val posterWidth = if (isDesktop) 176.dp else 110.dp
    val posterHeight = if (isDesktop) 250.dp else 160.dp
    val episodesPerRange = 100
    val totalEpisodes = state.episodes.size.coerceAtLeast(anime.episodesTotal)
    val episodeRanges = remember(totalEpisodes) {
        if (totalEpisodes > 0) (1..totalEpisodes step episodesPerRange).toList() else listOf(1)
    }
    LaunchedEffect(state.episodes, anime.watchProgress?.episode) {
        if (state.episodes.isNotEmpty() && rangeStart == 1 && state.episodes.none { it.number in 1..episodesPerRange }) {
            val relevantEpisode = anime.watchProgress?.episode
                ?.takeIf { watched -> state.episodes.any { it.number == watched } }
                ?: state.episodes.minOf { it.number }
            rangeStart = ((relevantEpisode - 1) / episodesPerRange) * episodesPerRange + 1
        }
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab == MizukiInfoTab.Music || selectedTab == MizukiInfoTab.Overview) {
            onExpandThemes()
        }
    }
    val visibleEpisodes = remember(state.episodes, episodeSearch, rangeStart) {
        state.episodes.asSequence()
            .filter { ep -> ep.number in rangeStart until (rangeStart + episodesPerRange) }
            .filter { ep ->
                episodeSearch.isBlank() || ep.number.toString().contains(episodeSearch.trim()) ||
                    ep.resolvedTitle().contains(episodeSearch.trim(), ignoreCase = true)
            }
            .sortedBy { it.number }
            .toList()
    }

    if (showRangeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRangeSheet = false },
            containerColor = AppColors.surface.copy(alpha = 0.97f),
            scrimColor = Color.Black.copy(alpha = 0.62f),
            dragHandle = { BottomSheetDefaults.DragHandle(color = MizukiInfoTokens.Muted) },
        ) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 680.dp).align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Jump to episodes", color = AppColors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("$totalEpisodes episodes", color = MizukiInfoTokens.Secondary, fontSize = 13.sp)
                    }
                    IconButton(onClick = { showRangeSheet = false }) {
                        Icon(Icons.Default.Close, "Close", tint = AppColors.text)
                    }
                }
                OutlinedTextField(
                    value = episodeSearch,
                    onValueChange = { value ->
                        episodeSearch = value.filter(Char::isDigit)
                        value.toIntOrNull()?.takeIf { it in 1..totalEpisodes }?.let { ep ->
                            rangeStart = ((ep - 1) / episodesPerRange) * episodesPerRange + 1
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter episode number (1–$totalEpisodes)") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = AppColors.text,
                        unfocusedTextColor = AppColors.text,
                        focusedBorderColor = AppColors.text.copy(alpha = 0.30f),
                        unfocusedBorderColor = MizukiInfoTokens.Border,
                        focusedContainerColor = AppColors.text.copy(alpha = 0.06f),
                        unfocusedContainerColor = AppColors.text.copy(alpha = 0.06f),
                    ),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = if (isDesktop) 4 else 3,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    episodeRanges.forEach { start ->
                        val end = (start + 99).coerceAtMost(totalEpisodes)
                        val selected = start == rangeStart
                        Row(
                            Modifier.weight(1f).heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) AppColors.text else AppColors.text.copy(alpha = 0.06f))
                                .border(1.dp, if (selected) AppColors.text else MizukiInfoTokens.Border, RoundedCornerShape(14.dp))
                                .clickable { rangeStart = start },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selected) Icon(Icons.Default.Check, "Selected", tint = AppColors.background, modifier = Modifier.size(16.dp))
                            if (selected) Spacer(Modifier.width(5.dp))
                            Text(
                                "$start–$end",
                                color = if (selected) AppColors.background else AppColors.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Button(
                    onClick = { showRangeSheet = false },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.text, contentColor = AppColors.background),
                ) { Text("Apply range", fontWeight = FontWeight.Bold) }
            }
        }
    }

    MaterialTheme(typography = MizukiPlayerTypography()) {
        Box(Modifier.fillMaxSize().background(MizukiUi.Black).hazeSource(hazeState)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Box(Modifier.fillMaxWidth().height(heroHeight)) {
                        AsyncImage(
                            model = anime.bannerUrl ?: anime.bestCoverImage(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.18f),
                                    0.55f to MizukiInfoTokens.Oled.copy(alpha = 0.48f),
                                    1f to MizukiInfoTokens.Oled,
                                ),
                            ),
                        )
                        Row(
                            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = sidePadding, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MizukiInfoCircleButton(hazeState, Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
                            Text(
                                anime.resolveDisplayTitle().uppercase(),
                                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MizukiInfoCircleButton(hazeState, Icons.Default.Share, "Share", onShareAnime)
                                MizukiInfoCircleButton(hazeState, Icons.Default.Download, "Downloads", onDownloadsClick)
                                Box(Modifier.size(44.dp).mizukiInfoGlass(hazeState, CircleShape)) {
                                    WatchlistDropdownIcon(
                                        state = state,
                                        onUpdate = onWatchlistUpdate,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                        // Seasonal dressing: snow over the hero banner + tree in the corner
                        SnowfallOverlay(Modifier.fillMaxSize(), flakeCount = 40)
                        Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(84.dp)) {
                            ChristmasTree(Modifier.fillMaxSize())
                        }
                    }
                }

                item {
                    Column(
                        Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding)
                            .overlapUp(if (isDesktop) 120.dp else 72.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(if (isDesktop) 24.dp else 16.dp)) {
                            AsyncImage(
                                model = anime.bestCoverImage(),
                                contentDescription = "${anime.resolveDisplayTitle()} poster",
                                modifier = Modifier.size(posterWidth, posterHeight).clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                                    .clickable { onPosterClick(anime.bestCoverImage()) },
                                contentScale = ContentScale.Crop,
                            )
                            Column(Modifier.weight(1f).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    anime.resolveDisplayTitle(),
                                    color = AppColors.text,
                                    fontSize = if (isDesktop) 34.sp else 22.sp,
                                    lineHeight = if (isDesktop) 40.sp else 27.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = if (showFullAnimeTitles) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                AnimeStatPillsRow(anime)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isDesktop) Arrangement.Start else Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MizukiInfoWatchButton(
                                anime = anime,
                                state = state,
                                modifier = if (isDesktop) Modifier.widthIn(min = 240.dp, max = 320.dp) else Modifier.weight(1f),
                                onWatchNow = onWatchNow,
                                onWatchEpisode = onWatchEpisode,
                            )
                            anime.trailer?.let { trailer ->
                                trailer.id.takeIf { it.isNotBlank() }?.let { trailerId ->
                                    Spacer(Modifier.width(12.dp))
                                    MizukiInfoSecondaryButton(
                                        "Trailer",
                                        Icons.Default.PlayCircle,
                                        modifier = if (isDesktop) Modifier.widthIn(min = 140.dp, max = 180.dp) else Modifier.weight(0.55f),
                                    ) { uriHandler.openUri(resolveTrailerUrl(trailer.site, trailerId)) }
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isDesktop) Alignment.Center else Alignment.CenterStart,
                        ) {
                            MizukiInfoDock(
                                hazeState = hazeState,
                                selected = selectedTab,
                                modifier = if (isDesktop) Modifier.widthIn(max = 560.dp).fillMaxWidth() else Modifier.fillMaxWidth(),
                                onSelected = { selectedTab = it },
                            )
                        }
                    }
                }

                when (selectedTab) {
                    MizukiInfoTab.Overview -> {
                        item {
                            MizukiInfoSectionContainer(contentWidth, sidePadding) {
                                Text("Storyline", color = AppColors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    stripHtmlTags(anime.description).ifBlank { "No synopsis is available yet." },
                                    color = MizukiInfoTokens.Secondary,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = { selectedTab = MizukiInfoTab.Details }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Read more", color = MizukiInfoTokens.AmberLight)
                                }
                            }
                        }
                        if (anime.genres.isNotEmpty()) {
                            item {
                                Column(Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding)) {
                                    Text("Genres", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        anime.genres.forEach { genre ->
                                            Text(
                                                genre,
                                                color = AppColors.text,
                                                fontSize = 12.sp,
                                                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(AppColors.text.copy(alpha = 0.08f))
                                                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                                                    .clickable { onGenreClick(genre) }.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                }
                            }
                        }
                        item {
                            Column(Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding)) {
                                FranchiseOrderSection(state, onAnimeClick)
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                        if (state.themes.isNotEmpty()) {
                            item {
                                Column(Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Openings & Endings", color = AppColors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                        TextButton(onClick = { selectedTab = MizukiInfoTab.Music }, contentPadding = PaddingValues(0.dp)) {
                                            Text("View all", color = MizukiInfoTokens.AmberLight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    val previewThemes = state.themes.take(2)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        previewThemes.forEach { theme ->
                                            Box(
                                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                                    .background(MizukiInfoTokens.Card)
                                                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(16.dp))
                                                    .clickable { selectedTab = MizukiInfoTab.Music }
                                                    .padding(12.dp),
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Box(
                                                        Modifier.size(38.dp).clip(CircleShape)
                                                            .background(AppColors.text.copy(alpha = 0.08f)),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Default.MusicNote, null, tint = AppColors.text, modifier = Modifier.size(18.dp))
                                                    }
                                                    Column(Modifier.weight(1f)) {
                                                        Text(theme.displayType, color = MizukiInfoTokens.Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                                        Text(theme.songTitle, color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        if (theme.artists.isNotEmpty()) {
                                                            Text(theme.artists.joinToString(), color = MizukiInfoTokens.Secondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(32.dp))
                                }
                            }
                        }
                    }
                    MizukiInfoTab.Episodes -> {
                        item {
                            Column(
                                Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ExtensionMappingChip(state.extensionMappingStatus, state.extensionMappedTitle, onExtensionChipClick)
                                Text("Episodes", color = AppColors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                if (isDesktop) {
                                    Row(
                                        Modifier.fillMaxWidth().height(50.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            Modifier.width(260.dp).fillMaxHeight().mizukiInfoGlass(hazeState, RoundedCornerShape(16.dp))
                                                .clickable { showRangeSheet = true }.padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column {
                                                Text(
                                                    "Episodes $rangeStart – ${(rangeStart + 99).coerceAtMost(totalEpisodes)}",
                                                    color = AppColors.text,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text("$totalEpisodes total · Released ${state.episodes.size}", color = MizukiInfoTokens.Secondary, fontSize = 10.5.sp)
                                            }
                                            Icon(Icons.Default.KeyboardArrowDown, "Select episode range", tint = AppColors.text, modifier = Modifier.size(19.dp))
                                        }
                                        OutlinedTextField(
                                            value = episodeSearch,
                                            onValueChange = { episodeSearch = it },
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            placeholder = { Text("Search episode number or title", fontSize = 13.5.sp) },
                                            leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = mizukiInfoTextFieldColors(),
                                        )
                                        OutlinedButton(
                                            onClick = { onDownloadSeason(visibleEpisodes) },
                                            enabled = state.episodes.isNotEmpty(),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, MizukiInfoTokens.Border),
                                            colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.text.copy(alpha = 0.08f)),
                                            modifier = Modifier.fillMaxHeight(),
                                            contentPadding = PaddingValues(horizontal = 18.dp),
                                        ) {
                                            Icon(Icons.Default.Download, null, Modifier.size(17.dp), tint = AppColors.text)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Batch download", color = AppColors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                } else {
                                    Row(
                                        Modifier.fillMaxWidth().mizukiInfoGlass(hazeState, RoundedCornerShape(16.dp))
                                            .clickable { showRangeSheet = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "Episodes $rangeStart – ${(rangeStart + 99).coerceAtMost(totalEpisodes)}",
                                                color = AppColors.text,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text("$totalEpisodes episodes · Released ${state.episodes.size}", color = MizukiInfoTokens.Secondary, fontSize = 11.sp)
                                        }
                                        Icon(Icons.Default.KeyboardArrowDown, "Select episode range", tint = AppColors.text)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        OutlinedButton(
                                            onClick = { onDownloadSeason(visibleEpisodes) },
                                            enabled = state.episodes.isNotEmpty(),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, MizukiInfoTokens.Border),
                                        ) {
                                            Icon(Icons.Default.Download, null, Modifier.size(17.dp), tint = AppColors.text)
                                            Spacer(Modifier.width(7.dp))
                                            Text("Batch download", color = AppColors.text)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = episodeSearch,
                                        onValueChange = { episodeSearch = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("Search episode number or title") },
                                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = mizukiInfoTextFieldColors(),
                                    )
                                }
                                if (state.isLoadingEpisodes) {
                                    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = MizukiInfoTokens.Amber)
                                    }
                                } else if (visibleEpisodes.isEmpty()) {
                                    Text("No episodes found", color = MizukiInfoTokens.Secondary, modifier = Modifier.padding(vertical = 40.dp))
                                }
                            }
                        }
                        val episodeColumns = if (isDesktop) 3 else 1
                        items(visibleEpisodes.chunked(episodeColumns)) { rowEpisodes ->
                            Row(
                                Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowEpisodes.forEach { episode ->
                                    MizukiInfoEpisodeRow(
                                        episode = episode,
                                        fallbackThumbnail = anime.bestCoverImage(),
                                        progress = state.episodeProgress[episode.number],
                                        modifier = Modifier.weight(1f),
                                        onPlay = { onWatchEpisode(episode.number) },
                                        onDownload = { onDownloadEpisode(episode) },
                                    )
                                }
                                if (rowEpisodes.size < episodeColumns) {
                                    repeat(episodeColumns - rowEpisodes.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(32.dp)) }
                    }
                    MizukiInfoTab.Details -> item {
                        Column(Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding)) {
                            MizukiInfoDetails(anime, hazeState, isDesktop, onGenreClick)
                            Spacer(Modifier.height(32.dp))
                        }
                    }
                    MizukiInfoTab.Music -> item {
                        Column(Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding)) {
                            MizukiMusicTabSection(state, isDesktop, onExpandThemes)
                            Spacer(Modifier.height(32.dp))
                        }
                    }
                    MizukiInfoTab.Download -> {
                        item {
                            Column(
                                Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("Download episodes", color = AppColors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Choose any episode below, or configure several episodes together.",
                                    color = MizukiInfoTokens.Secondary,
                                    fontSize = 13.sp,
                                )
                                if (isDesktop) {
                                    Row(
                                        Modifier.fillMaxWidth().height(50.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedTextField(
                                            value = episodeSearch,
                                            onValueChange = { episodeSearch = it },
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            placeholder = { Text("Search episode number or title", fontSize = 13.5.sp) },
                                            leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = mizukiInfoTextFieldColors(),
                                        )
                                        Button(
                                            onClick = { onDownloadSeason(state.episodes) },
                                            enabled = state.episodes.isNotEmpty(),
                                            modifier = Modifier.fillMaxHeight(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.text, contentColor = AppColors.background),
                                            contentPadding = PaddingValues(horizontal = 20.dp),
                                        ) {
                                            Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Batch download", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { onDownloadSeason(state.episodes) },
                                        enabled = state.episodes.isNotEmpty(),
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.text, contentColor = AppColors.background),
                                    ) {
                                        Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Batch download", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedTextField(
                                        value = episodeSearch,
                                        onValueChange = { episodeSearch = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("Search episode number or title") },
                                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = mizukiInfoTextFieldColors(),
                                    )
                                }
                            }
                        }
                        val dlColumns = if (isDesktop) 3 else 1
                        val dlFiltered = state.episodes.asSequence().filter { ep ->
                            episodeSearch.isBlank() || ep.number.toString().contains(episodeSearch.trim()) ||
                                ep.resolvedTitle().contains(episodeSearch.trim(), ignoreCase = true)
                        }.sortedBy { it.number }.toList()
                        items(dlFiltered.chunked(dlColumns)) { rowEpisodes ->
                            Row(
                                Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowEpisodes.forEach { episode ->
                                    MizukiInfoEpisodeRow(
                                        episode = episode,
                                        fallbackThumbnail = anime.bestCoverImage(),
                                        progress = state.episodeProgress[episode.number],
                                        modifier = Modifier.weight(1f),
                                        onPlay = { onDownloadEpisode(episode) },
                                        onDownload = { onDownloadEpisode(episode) },
                                    )
                                }
                                if (rowEpisodes.size < dlColumns) {
                                    repeat(dlColumns - rowEpisodes.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(32.dp)) }
                    }
                }
            }
        }
    }
}

private fun resolveTrailerUrl(site: String?, id: String): String = when {
    site.equals("youtube", ignoreCase = true) -> "https://www.youtube.com/watch?v=$id"
    id.startsWith("http") -> id
    else -> "https://www.youtube.com/watch?v=$id"
}

@Composable
private fun MizukiInfoCircleButton(
    hazeState: HazeState,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).mizukiInfoGlass(hazeState, CircleShape),
    ) { Icon(icon, description, tint = AppColors.text, modifier = Modifier.size(20.dp)) }
}

private data class ResolvedContinueTarget(
    val episodeNumber: Int,
    val isResume: Boolean,
    val progressSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val progressFraction: Float = 0f,
    val mainTitle: String,
    val subBadge: String,
)

private fun resolveContinueTarget(
    anime: AnimeDetails,
    progressMap: Map<Int, EpisodeProgress>,
    episodes: List<EpisodeItem>,
): ResolvedContinueTarget {
    if (progressMap.isNotEmpty()) {
        val inProgressEntry = progressMap.entries
            .filter { (_, prog) -> prog.currentTime > 5.0 }
            .maxByOrNull { it.key }

        if (inProgressEntry != null) {
            val (epNum, prog) = inProgressEntry
            val fraction = if (prog.duration > 0) (prog.currentTime / prog.duration).toFloat().coerceIn(0f, 1f) else 0f
            if (fraction >= 0.90f) {
                val nextEpNum = epNum + 1
                val hasNext = episodes.any { it.number == nextEpNum } || nextEpNum <= (anime.episodesTotal.takeIf { it > 0 } ?: Int.MAX_VALUE)
                if (hasNext) {
                    return ResolvedContinueTarget(
                        episodeNumber = nextEpNum,
                        isResume = false,
                        mainTitle = "Continue Episode $nextEpNum",
                        subBadge = "Up Next • Ep $epNum Finished",
                    )
                }
            }
            val curMin = (prog.currentTime / 60).toInt()
            val curSec = (prog.currentTime % 60).toInt()
            val durMin = (prog.duration / 60).toInt()
            val durSec = (prog.duration % 60).toInt()
            val timeStr = if (durMin > 0) "$curMin:${curSec.toString().padStart(2, '0')} / $durMin:${durSec.toString().padStart(2, '0')}"
                          else "$curMin:${curSec.toString().padStart(2, '0')}"
            val percentInt = (fraction * 100).toInt()
            return ResolvedContinueTarget(
                episodeNumber = epNum,
                isResume = true,
                progressSeconds = prog.currentTime,
                durationSeconds = prog.duration,
                progressFraction = fraction,
                mainTitle = "Continue Episode $epNum",
                subBadge = "Resume from $timeStr ($percentInt%)",
            )
        }
    }

    val fallbackEp = anime.watchProgress?.episode
    if (fallbackEp != null && fallbackEp > 0) {
        return ResolvedContinueTarget(
            episodeNumber = fallbackEp,
            isResume = true,
            mainTitle = "Continue Episode $fallbackEp",
            subBadge = "Resume last watched",
        )
    }

    return ResolvedContinueTarget(
        episodeNumber = 1,
        isResume = false,
        mainTitle = "Watch Episode 1",
        subBadge = "Start watching",
    )
}

@Composable
private fun MizukiInfoWatchButton(
    anime: AnimeDetails,
    state: AnimeInfoUiState,
    modifier: Modifier,
    onWatchNow: () -> Unit,
    onWatchEpisode: (Int) -> Unit,
) {
    val target = remember(anime, state.episodeProgress, state.episodes) {
        resolveContinueTarget(anime, state.episodeProgress, state.episodes)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val buttonScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.95f
            isHovered -> 1.025f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "watchBtnScale",
    )
    val playIconScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else if (isHovered) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioHighBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "playIconScale",
    )

    Button(
        onClick = { onWatchEpisode(target.episodeNumber) },
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 54.dp)
            .graphicsLayer {
                scaleX = buttonScale
                scaleY = buttonScale
            },
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.accent,
            contentColor = AppColors.onAccent,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = playIconScale
                        scaleY = playIconScale
                    }
                    .clip(CircleShape)
                    .background(AppColors.onAccent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = AppColors.accent,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = target.mainTitle,
                    color = AppColors.onAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = target.subBadge,
                    color = AppColors.onAccent.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (target.isResume && target.progressFraction > 0f) {
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { target.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = AppColors.onAccent,
                        trackColor = AppColors.onAccent.copy(alpha = 0.25f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MizukiInfoSecondaryButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val btnScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.93f
            isHovered -> 1.04f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "secondaryBtnScale",
    )

    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = btnScale
                scaleY = btnScale
            },
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MizukiInfoTokens.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.text),
    ) {
        Icon(icon, null, Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MizukiInfoDock(
    hazeState: HazeState,
    selected: MizukiInfoTab,
    modifier: Modifier = Modifier,
    onSelected: (MizukiInfoTab) -> Unit,
) {
    Row(
        modifier.mizukiInfoGlass(hazeState, RoundedCornerShape(20.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            MizukiInfoTab.Overview,
            MizukiInfoTab.Episodes,
            MizukiInfoTab.Details,
            MizukiInfoTab.Music,
        ).forEach { tab ->
            val active = tab == selected
            val icon = when (tab) {
                MizukiInfoTab.Overview -> Icons.Default.Dashboard
                MizukiInfoTab.Episodes -> Icons.Default.VideoLibrary
                MizukiInfoTab.Details -> Icons.Default.Info
                MizukiInfoTab.Music -> Icons.Default.MusicNote
                MizukiInfoTab.Download -> Icons.Default.Download
            }

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val isHovered by interactionSource.collectIsHoveredAsState()
            val tabScale by animateFloatAsState(
                targetValue = when {
                    isPressed -> 0.90f
                    active -> 1.04f
                    isHovered -> 1.02f
                    else -> 1.0f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "infoDockTabScale",
            )

            Column(
                Modifier.weight(1f).height(60.dp)
                    .graphicsLayer {
                        scaleX = tabScale
                        scaleY = tabScale
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) AppColors.accent.copy(alpha = 0.18f) else Color.Transparent)
                    .border(
                        if (active) 1.dp else 0.dp,
                        if (active) AppColors.accent.copy(alpha = 0.55f) else Color.Transparent,
                        RoundedCornerShape(16.dp),
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                    ) { onSelected(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(icon, tab.label, tint = if (active) AppColors.accent else MizukiInfoTokens.Secondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(3.dp))
                Text(tab.label, color = if (active) AppColors.accent else MizukiInfoTokens.Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MizukiInfoSectionContainer(
    contentWidth: androidx.compose.ui.unit.Dp,
    sidePadding: androidx.compose.ui.unit.Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().widthIn(max = contentWidth).padding(horizontal = sidePadding, vertical = 8.dp),
        content = content,
    )
}

@Composable
private fun MizukiInfoEpisodeRow(
    episode: EpisodeItem,
    fallbackThumbnail: String,
    progress: EpisodeProgress?,
    modifier: Modifier,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    val progressValue = if (progress != null && progress.duration > 0 && progress.currentTime >= 10.0) {
        (progress.currentTime / progress.duration).toFloat().coerceIn(0f, 1f)
    } else 0f
    Row(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MizukiInfoTokens.Card)
            .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(112.dp, 68.dp).clip(RoundedCornerShape(12.dp))
                .border(1.dp, AppColors.text.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
        ) {
            AsyncImage(
                model = episode.thumbnail?.takeIf { it.isNotBlank() } ?: fallbackThumbnail,
                contentDescription = "Episode ${episode.number}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Text(
                episode.number.toString().padStart(2, '0'),
                color = AppColors.text,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
                    .border(1.dp, AppColors.text.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
            )
        }
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Episode ${episode.number}", color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    episode.resolvedTitle(),
                    color = MizukiInfoTokens.Secondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progressValue >= 0.90f) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = MizukiInfoTokens.Amber, modifier = Modifier.size(13.dp))
                    Text("Watched", color = MizukiInfoTokens.AmberLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            } else if (progressValue > 0f) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("In progress", color = MizukiInfoTokens.AmberLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        val pct = (progressValue * 100).toInt()
                        Text("$pct%", color = MizukiInfoTokens.Secondary, fontSize = 10.5.sp)
                    }
                    LinearProgressIndicator(
                        progress = { progressValue },
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp)),
                        color = MizukiInfoTokens.Amber,
                        trackColor = AppColors.text.copy(alpha = 0.12f),
                    )
                }
            } else {
                val durationText = episode.duration?.takeIf { it > 0 }?.let { seconds ->
                    val minutes = if (seconds > 500) seconds / 60 else seconds
                    "${minutes}m"
                } ?: episode.aired?.take(10)
                if (durationText != null) {
                    Text(
                        durationText,
                        color = MizukiInfoTokens.Muted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight(),
        ) {
            Box(
                Modifier.size(44.dp).clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape)
                        .background(AppColors.text.copy(alpha = 0.10f))
                        .border(1.dp, AppColors.text.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.PlayArrow, "Play episode ${episode.number}", tint = AppColors.text, modifier = Modifier.size(17.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.size(44.dp).clickable(onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Download, "Download episode ${episode.number}", tint = MizukiInfoTokens.Secondary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun MizukiInfoDetails(
    anime: AnimeDetails,
    hazeState: HazeState,
    isDesktop: Boolean,
    onGenreClick: (String) -> Unit,
) {
    val season = listOfNotNull(
        anime.season?.lowercase()?.replaceFirstChar(Char::uppercase),
        anime.seasonYear?.toString(),
    ).joinToString(" ").ifBlank { "Unknown" }
    val studioNames = anime.studios.orEmpty().mapNotNull { it.stringValue("name") }
    val fullDescription = stripHtmlTags(anime.description).ifBlank { "No synopsis is available yet." }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Details", color = AppColors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Complete anime metadata & production details", color = MizukiInfoTokens.Secondary, fontSize = 12.5.sp)
        }

        // Score / Source / Favorites Row
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            anime.averageScore?.takeIf { it > 0 }?.let { score ->
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(MizukiInfoTokens.Amber.copy(alpha = 0.16f))
                        .border(1.dp, MizukiInfoTokens.Amber.copy(alpha = 0.40f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Default.Star, null, tint = MizukiInfoTokens.AmberLight, modifier = Modifier.size(15.dp))
                    Text("${score / 10.0}", color = MizukiInfoTokens.AmberLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Score", color = MizukiInfoTokens.Secondary, fontSize = 11.sp)
                }
            }
            anime.favourites?.takeIf { it > 0 }?.let { favs ->
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(AppColors.text.copy(alpha = 0.08f))
                        .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Default.Favorite, null, tint = Color.Red.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                    Text("$favs", color = AppColors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Favorites", color = MizukiInfoTokens.Muted, fontSize = 11.sp)
                }
            }
            anime.source?.takeIf { it.isNotBlank() }?.let { src ->
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(AppColors.text.copy(alpha = 0.06f))
                        .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Source: ${src.replace('_', ' ')}",
                        color = MizukiInfoTokens.Secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }

        val epCount = anime.episodesTotal.takeIf { it > 0 }
            ?: anime.lastEpisode?.takeIf { it > 0 }
            ?: anime.episodes?.size?.takeIf { it > 0 }
        val metadataCards = buildList {
            add(Triple(Icons.Default.Tv, "Type", anime.format.ifBlank { anime.type ?: "Unknown" }))
            add(Triple(Icons.Default.VideoLibrary, "Episodes", epCount?.toString() ?: "Ongoing"))
            add(Triple(Icons.Default.Schedule, "Duration", anime.duration?.let { "${it}m/ep" } ?: "Unknown"))
            add(Triple(Icons.Default.RadioButtonChecked, "Status", anime.status.ifBlank { "Unknown" }.replace('_', ' ')))
            add(Triple(Icons.Default.CalendarToday, "Season", season))
            if (studioNames.isNotEmpty()) {
                add(Triple(Icons.Default.Business, "Studio", studioNames.first()))
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = if (isDesktop) 6 else 2,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            metadataCards.forEach { (icon, label, value) ->
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .mizukiInfoGlass(hazeState, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(icon, null, tint = MizukiInfoTokens.Secondary, modifier = Modifier.size(20.dp))
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(label, color = MizukiInfoTokens.Muted, fontSize = 10.5.sp, maxLines = 1)
                        Text(
                            value,
                            color = AppColors.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (isDesktop) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(
                        Modifier.fillMaxWidth().mizukiInfoGlass(hazeState).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Synopsis", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            fullDescription,
                            color = MizukiInfoTokens.Secondary,
                            fontSize = 13.5.sp,
                            lineHeight = 22.sp,
                        )
                    }
                    if (anime.genres.isNotEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().mizukiInfoGlass(hazeState).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Genres", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                anime.genres.forEach { genre ->
                                    Text(
                                        genre,
                                        color = AppColors.text,
                                        fontSize = 12.sp,
                                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(AppColors.text.copy(alpha = 0.08f))
                                            .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                                            .clickable { onGenreClick(genre) }.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MizukiInfoKeyValueCard(
                        hazeState,
                        "Names",
                        listOfNotNull(
                            "English" to anime.title.english,
                            "Romaji" to anime.title.romaji,
                            "Native" to anime.title.native,
                            if (!anime.synonyms.isNullOrEmpty()) "Synonyms" to anime.synonyms.orEmpty().joinToString() else null,
                        ).filter { it.second.isNotBlank() },
                    )
                    if (studioNames.isNotEmpty()) MizukiInfoKeyValueCard(hazeState, "Studios", listOf("Animation" to studioNames.joinToString()))
                    anime.startDate?.takeIf { it.year > 0 }?.let { date ->
                        MizukiInfoKeyValueCard(
                            hazeState,
                            "Airing",
                            listOfNotNull(
                                "Start Date" to listOf(date.year, date.month, date.day).joinToString("-"),
                                anime.endDate?.takeIf { it.year > 0 }?.let { end -> "End Date" to listOf(end.year, end.month, end.day).joinToString("-") },
                                anime.countryOfOrigin?.let { "Country" to it },
                            ),
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxWidth().mizukiInfoGlass(hazeState).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Synopsis", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    fullDescription,
                    color = MizukiInfoTokens.Secondary,
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                )
            }
            if (anime.genres.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth().mizukiInfoGlass(hazeState).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Genres", color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        anime.genres.forEach { genre ->
                            Text(
                                genre,
                                color = AppColors.text,
                                fontSize = 12.sp,
                                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(AppColors.text.copy(alpha = 0.08f))
                                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                                    .clickable { onGenreClick(genre) }.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
            MizukiInfoKeyValueCard(
                hazeState,
                "Names",
                listOfNotNull(
                    "English" to anime.title.english,
                    "Romaji" to anime.title.romaji,
                    "Native" to anime.title.native,
                    if (!anime.synonyms.isNullOrEmpty()) "Synonyms" to anime.synonyms.orEmpty().joinToString() else null,
                ).filter { it.second.isNotBlank() },
            )
            if (studioNames.isNotEmpty()) MizukiInfoKeyValueCard(hazeState, "Studios", listOf("Animation" to studioNames.joinToString()))
            anime.startDate?.takeIf { it.year > 0 }?.let { date ->
                MizukiInfoKeyValueCard(
                    hazeState,
                    "Airing",
                    listOfNotNull(
                        "Start Date" to listOf(date.year, date.month, date.day).joinToString("-"),
                        anime.endDate?.takeIf { it.year > 0 }?.let { end -> "End Date" to listOf(end.year, end.month, end.day).joinToString("-") },
                        anime.countryOfOrigin?.let { "Country" to it },
                    ),
                )
            }
        }
    }
}

@Composable
private fun MizukiInfoKeyValueCard(hazeState: HazeState, title: String, rows: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth().mizukiInfoGlass(hazeState).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = AppColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        rows.forEach { (key, value) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(key, color = MizukiInfoTokens.Muted, fontSize = 12.sp, modifier = Modifier.width(72.dp))
                Text(value, color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun mizukiInfoTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AppColors.text,
    unfocusedTextColor = AppColors.text,
    focusedBorderColor = AppColors.text.copy(alpha = 0.30f),
    unfocusedBorderColor = MizukiInfoTokens.Border,
    focusedContainerColor = AppColors.text.copy(alpha = 0.06f),
    unfocusedContainerColor = AppColors.text.copy(alpha = 0.06f),
    focusedLeadingIconColor = MizukiInfoTokens.Secondary,
    unfocusedLeadingIconColor = MizukiInfoTokens.Secondary,
    focusedPlaceholderColor = MizukiInfoTokens.Muted,
    unfocusedPlaceholderColor = MizukiInfoTokens.Muted,
    cursorColor = MizukiInfoTokens.Amber,
)

@Composable
private fun WatchlistDropdownIcon(
    state: AnimeInfoUiState,
    onUpdate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }

    IconButton(onClick = { showSheet = true }, modifier = modifier) {
        if (state.isUpdatingWatchlist) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = AppColors.text, strokeWidth = 2.dp)
        } else {
            Icon(
                if (state.inWatchlist) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Watchlist",
                tint = AppColors.text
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
    // Recommended batch servers (home2, home, Anikage, Anitaku, AniDB, Miruro) shown first, then the rest of the catalog.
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
    var showRangePicker by remember { mutableStateOf(false) }
    val minEp = sortedEpisodes.firstOrNull()?.number ?: 1
    val maxEp = sortedEpisodes.lastOrNull()?.number ?: 1
    var rangeFromText by remember(minEp) { mutableStateOf(minEp.toString()) }
    var rangeToText by remember(minEp, maxEp) { mutableStateOf((minEp + 23).coerceAtMost(maxEp).toString()) }

    fun selectRange(from: Int, to: Int) {
        val start = minOf(from, to)
        val end = maxOf(from, to)
        val rangeSet = sortedEpisodes
            .filter { it.number in start..end }
            .take(com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES)
            .map { it.number }
            .toSet()
        selectedNumbers = rangeSet
    }

    val episodeChunks = remember(sortedEpisodes) {
        if (sortedEpisodes.size <= 24) emptyList()
        else {
            val chunks = mutableListOf<Pair<Int, Int>>()
            val chunkSize = if (sortedEpisodes.size > 150) 50 else 25
            var currentStart = sortedEpisodes.firstOrNull()?.number ?: 1
            val lastEp = sortedEpisodes.lastOrNull()?.number ?: 1
            while (currentStart <= lastEp) {
                val currentEnd = (currentStart + chunkSize - 1).coerceAtMost(lastEp)
                chunks.add(currentStart to currentEnd)
                currentStart = currentEnd + 1
            }
            chunks
        }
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(
        onDismissRequest = { focusManager.safeClearFocus(force = true); onDismiss() },
        sheetState = sheetState,
        modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
        containerColor = Color(0xF20E1018),
        scrimColor = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = AppColors.text.copy(alpha = 0.28f)) },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Batch download", color = AppColors.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Choose up to ${com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES} episodes",
                        color = MizukiInfoTokens.Secondary,
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close", tint = AppColors.text) }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "First 12" to 12,
                    "First 24" to 24,
                    if (selectedNumbers.size == sortedEpisodes.size) "Deselect" to 0 else "All" to -1,
                ).forEach { (label, count) ->
                    val active = when (count) {
                        12 -> selectedNumbers.size == 12 && !showRangePicker
                        24 -> selectedNumbers.size == 24 && !showRangePicker
                        0 -> false
                        else -> selectedNumbers.size == sortedEpisodes.size && !showRangePicker
                    }
                    Box(
                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(999.dp))
                            .background(if (active) MizukiInfoTokens.Amber.copy(alpha = 0.16f) else AppColors.text.copy(alpha = 0.055f))
                            .border(1.dp, if (active) MizukiInfoTokens.Amber.copy(alpha = 0.55f) else MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                            .clickable {
                                showRangePicker = false
                                when (count) {
                                    0 -> selectedNumbers = emptySet()
                                    -1 -> selectedNumbers = sortedEpisodes
                                        .take(com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES)
                                        .map { it.number }.toSet()
                                    else -> selectFirst(count)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = if (active) MizukiInfoTokens.AmberLight else AppColors.text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    Modifier.weight(1.15f).height(38.dp).clip(RoundedCornerShape(999.dp))
                        .background(if (showRangePicker) MizukiInfoTokens.Amber.copy(alpha = 0.22f) else AppColors.text.copy(alpha = 0.055f))
                        .border(1.dp, if (showRangePicker) MizukiInfoTokens.Amber else MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
                        .clickable { showRangePicker = !showRangePicker },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Tune, "Range", tint = if (showRangePicker) MizukiInfoTokens.AmberLight else AppColors.text, modifier = Modifier.size(14.dp))
                        Text("Range...", color = if (showRangePicker) MizukiInfoTokens.AmberLight else AppColors.text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            AnimatedVisibility(
                visible = showRangePicker,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141724))
                        .border(1.dp, MizukiInfoTokens.Amber.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Select Episode Range (1 to $maxEp)", color = MizukiInfoTokens.AmberLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("From", color = MizukiInfoTokens.Secondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = rangeFromText,
                            onValueChange = { rangeFromText = it.filter(Char::isDigit) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = mizukiInfoTextFieldColors(),
                        )
                        Text("To", color = MizukiInfoTokens.Secondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = rangeToText,
                            onValueChange = { rangeToText = it.filter(Char::isDigit) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = mizukiInfoTextFieldColors(),
                        )
                        Button(
                            onClick = {
                                val from = rangeFromText.toIntOrNull() ?: minEp
                                val to = rangeToText.toIntOrNull() ?: maxEp
                                selectRange(from, to)
                            },
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MizukiInfoTokens.Amber, contentColor = Color.Black),
                        ) {
                            Text("Select", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }

                    if (episodeChunks.isNotEmpty()) {
                        Text("Quick Range Blocks:", color = MizukiInfoTokens.Secondary, fontSize = 11.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(episodeChunks) { (start, end) ->
                                val isChunkSelected = sortedEpisodes.filter { it.number in start..end }.all { it.number in selectedNumbers }
                                Box(
                                    Modifier.height(30.dp).clip(RoundedCornerShape(8.dp))
                                        .background(if (isChunkSelected) MizukiInfoTokens.Amber.copy(alpha = 0.25f) else AppColors.text.copy(alpha = 0.06f))
                                        .border(1.dp, if (isChunkSelected) MizukiInfoTokens.Amber else MizukiInfoTokens.Border, RoundedCornerShape(8.dp))
                                        .clickable {
                                            rangeFromText = start.toString()
                                            rangeToText = end.toString()
                                            selectRange(start, end)
                                        }.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "Ep $start–$end",
                                        color = if (isChunkSelected) MizukiInfoTokens.AmberLight else AppColors.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search episode number or title") },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = MizukiInfoTokens.Secondary) },
                trailingIcon = {
                    if (selectedEpisodes.isNotEmpty()) {
                        Text(
                            "${selectedEpisodes.size} picked",
                            color = MizukiInfoTokens.AmberLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = mizukiInfoTextFieldColors(),
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 280.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF10121A))
                    .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(16.dp)),
            ) {
                items(filteredEpisodes, key = { it.number }) { episode ->
                    val checked = episode.number in selectedNumbers
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (checked) MizukiInfoTokens.Amber.copy(alpha = 0.08f) else Color(0xFF10121A))
                            .clickable {
                                selectedNumbers = if (checked) selectedNumbers - episode.number
                                else if (selectedNumbers.size < com.r3ap3redit.anisurgex.utils.DownloadManager.MAX_SEASON_BATCH_EPISODES) selectedNumbers + episode.number
                                else selectedNumbers
                            }.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape)
                                .background(if (checked) MizukiInfoTokens.Amber else AppColors.text.copy(alpha = 0.06f))
                                .border(1.5.dp, if (checked) MizukiInfoTokens.AmberLight else AppColors.text.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (checked) Icon(Icons.Default.Check, "Selected", tint = Color.Black, modifier = Modifier.size(14.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Episode ${episode.number}", color = AppColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(episode.resolvedTitle(), color = MizukiInfoTokens.Secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color = AppColors.text.copy(alpha = 0.06f))
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val dubSupported = selectedServerInfo?.supportsDub != false
                listOf(false to "Sub", true to "Dub").forEach { (dub, label) ->
                    val active = preferDub == dub
                    Box(
                        Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (active) MizukiInfoTokens.Amber.copy(alpha = 0.16f) else AppColors.text.copy(alpha = 0.055f))
                            .border(1.dp, if (active) MizukiInfoTokens.Amber.copy(alpha = 0.55f) else MizukiInfoTokens.Border, RoundedCornerShape(14.dp))
                            .then(if (!dub || dubSupported) Modifier.clickable { preferDub = dub } else Modifier)
                            .alpha(if (!dub || dubSupported) 1f else 0.35f),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, color = if (active) MizukiInfoTokens.AmberLight else AppColors.text, fontWeight = FontWeight.Bold) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Select Preferred Server", color = MizukiInfoTokens.Secondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    Text("⚡ Auto-Fallback On", color = MizukiInfoTokens.AmberLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(batchServers, key = { it.id }) { server ->
                        val active = server.id.equals(selectedServer, ignoreCase = true)
                        Box(
                            Modifier.height(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (active) MizukiInfoTokens.Amber.copy(alpha = 0.16f) else AppColors.text.copy(alpha = 0.055f))
                                .border(1.dp, if (active) MizukiInfoTokens.Amber.copy(alpha = 0.55f) else MizukiInfoTokens.Border, RoundedCornerShape(12.dp))
                                .clickable { selectedServer = server.id }.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                server.displayName,
                                color = if (active) MizukiInfoTokens.AmberLight else AppColors.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { focusManager.safeClearFocus(force = true); onDismiss() }) {
                    Text("Cancel", color = AppColors.text, fontWeight = FontWeight.Bold)
                }
                Button(
                    enabled = selectedEpisodes.isNotEmpty(),
                    onClick = { onConfirm(selectedEpisodes, selectedServer, preferDub) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.text,
                        contentColor = AppColors.background,
                        disabledContainerColor = AppColors.text.copy(alpha = 0.2f),
                        disabledContentColor = AppColors.text.copy(alpha = 0.4f),
                    ),
                ) {
                    Text(
                        if (selectedEpisodes.isEmpty()) "Select episodes" else "Download ${selectedEpisodes.size} episodes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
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
    Box(
        modifier = Modifier
            .wrapContentWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(AppColors.text.copy(alpha = 0.055f))
            .border(1.dp, MizukiInfoTokens.Border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.size(6.dp).clip(CircleShape)
                    .background(if (status == ExtensionMappingStatus.Mapped) MizukiInfoTokens.Amber else MizukiInfoTokens.Secondary),
            )
            Text(label, color = MizukiInfoTokens.Secondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
                                "$safeName - ${kotlin.time.Clock.System.now().toEpochMilliseconds()}.jpg"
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
