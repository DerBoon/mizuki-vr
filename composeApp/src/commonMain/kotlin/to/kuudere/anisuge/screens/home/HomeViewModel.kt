package com.r3ap3redit.anisurgex.screens.home

import kotlinx.datetime.number
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.*
import com.r3ap3redit.anisurgex.data.services.*
import com.r3ap3redit.anisurgex.utils.latestPerAnime
import com.r3ap3redit.anisurgex.utils.sortedByRecent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class HomeUiState(
    val isLoading: Boolean = true,
    val isLoggingOut: Boolean = false,
    val isOffline: Boolean = false,
    val userProfile: UserProfile? = null,
    val latestAired: List<AnimeItem> = emptyList(),
    val newOnSite: List<AnimeItem> = emptyList(),
    val upcoming: List<AnimeItem> = emptyList(),
    val trendingWeek: List<AnimeItem> = emptyList(),
    val newSeasons: List<AnimeItem> = emptyList(),
    val recommended: List<AnimeItem> = emptyList(),
    val hiddenGems: List<AnimeItem> = emptyList(),
    val continueWatching: List<ContinueWatchingItem> = emptyList(),
    val continueWatchingAll: List<ContinueWatchingItem> = emptyList(),
    val layout: LayoutConfig = LayoutConfig.DEFAULT,
    val isUpdatingWatchlist: Boolean = false,
    val error: String? = null,
)

class HomeViewModel(
    private val homeService: HomeService,
    private val authService: AuthService,
    private val watchlistService: WatchlistService,
    private val sessionStore: SessionStore,
    private val librarySyncService: LibrarySyncService,
    private val settingsStore: SettingsStore,
    private val searchService: SearchService,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var refreshJob: Job? = null
    private val personalMutex = Mutex()
    private var raw = HomeUiState()
    private val _uiState = MutableStateFlow(raw)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            settingsStore.homeLayoutFlow.collect { layout -> update { it.copy(layout = layout) } }
        }
        scope.launch { settingsStore.healHomeLayoutIfNeeded(settingsStore.homeLayoutFlow.first()) }
        scope.launch {
            authService.authState.collect { result ->
                update { it.copy(userProfile = (result as? SessionCheckResult.Valid)?.user) }
            }
        }
        refresh()
    }

    fun dispose() { scope.cancel() }
    fun visibleRowsForMobile(state: HomeUiState = _uiState.value): List<RowId> =
        state.layout.rows.filter { it.visible }.map { it.id }
    fun visibleRowsForTv(state: HomeUiState = _uiState.value): List<RowId> =
        state.layout.rows.filter { it.visible && it.id in RowId.TV_SUPPORTED }.map { it.id }

    private fun update(transform: (HomeUiState) -> HomeUiState) {
        raw = transform(raw)
        publish()
    }

    private fun publish() {
        _uiState.value = raw
    }

    fun refresh(force: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            update { it.copy(isLoading = it.latestAired.isEmpty(), error = null) }
            supervisorScope {
                launch {
                    try {
                        val data = homeService.fetchHomeData(forceRefresh = force)
                        update { it.copy(isLoading = false, isOffline = false, latestAired = data?.latestAired.orEmpty(),
                            newOnSite = data?.newOnSite.orEmpty(), upcoming = data?.upcoming.orEmpty(), trendingWeek = data?.trending.orEmpty()) }
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (error: Exception) { update { it.copy(isLoading = false, isOffline = true, error = error.message) } }
                }
                launch { loadDiscoveryRows() }
                launch { loadPersonalized(force) }
            }
        }
    }

    private suspend fun loadDiscoveryRows() = supervisorScope {
        launch {
            val items = request { homeService.fetchTopAnime(period = "week", limit = 20)?.data }.orEmpty()
            update { it.copy(trendingWeek = items.ifEmpty { it.trendingWeek }) }
        }
        launch {
            val (season, year) = currentSeasonAndYear()
            val items = request { searchService.search(season = season, year = year, sort = "popularity_desc", limit = 24)?.results }.orEmpty()
            update { it.copy(newSeasons = items) }
        }
        launch {
            val items = request { searchService.search(sort = "score_desc", status = "Finished", limit = 40)?.results }.orEmpty()
                .filter { (it.popularity ?: Int.MAX_VALUE) < HIDDEN_GEM_MAX_POPULARITY }.take(20)
            update { it.copy(hiddenGems = items) }
        }
    }

    private suspend fun loadPersonalized(force: Boolean = false) = personalMutex.withLock {
        if (force) request { librarySyncService.syncWithReanime(force = true) }
        loadContinueWatching()
        syncOfflineProgressToServer()
        publish()
    }

    fun refreshContinueWatching() { scope.launch { loadContinueWatching() } }
    fun refreshAllContinueWatching() { scope.launch {
        request { homeService.fetchAllContinueWatching() }?.let { applyContinueWatching(it) }
    } }
    private suspend fun loadContinueWatching() {
        request { homeService.fetchHomeContinueWatching() }?.let { applyContinueWatching(it) }
    }
    private fun applyContinueWatching(items: List<ContinueWatchingItem>) {
        val sorted = items.sortedByRecent()
        update { it.copy(continueWatchingAll = sorted, continueWatching = sorted.latestPerAnime()) }
    }
    fun syncLibraryAndRefreshContinue() { scope.launch { loadPersonalized(force = true) } }

    suspend fun syncOfflineProgressToServer() {
        val pending = LocalProgressStore.allPending(LocalProgressStore.ACCOUNT_OWNER_KEY)
        // Entries are unique per anime/episode, so a small bounded batch can
        // reconcile faster without racing writes to the same progress row.
        for (batch in pending.chunked(3)) {
            coroutineScope {
                batch.map { entry ->
                    async {
                        val saved = request { AppComponent.infoService.saveProgress(
                            animeId = entry.animeId, anilistId = null, malId = null, episodeId = entry.episodeId,
                            currentTime = entry.currentTime, duration = entry.duration, server = entry.server,
                            language = entry.language,
                        ) }
                        if (saved != null) LocalProgressStore.remove(entry)
                    }
                }.awaitAll()
            }
        }
    }
    fun removeContinueItem(item: ContinueWatchingItem) {
        val id = item.effectiveAnimeId.ifBlank { item.animeId }
        val episode = item.episodeId.ifBlank { "ep-${item.displayEpisode}" }
        scope.launch {
            if (homeService.deleteContinueWatching(id, episode)) loadContinueWatching()
        }
    }
    fun updateWatchlist(animeId: String, folder: String, anilistId: Int? = null, malId: Int? = null) {
        scope.launch {
            update { it.copy(isUpdatingWatchlist = true) }
            try { watchlistService.updateStatus(animeId = animeId, folder = folder, anilistId = anilistId, malId = malId) }
            finally { update { it.copy(isUpdatingWatchlist = false) } }
            loadPersonalized()
        }
    }
    fun logout(onComplete: () -> Unit) { scope.launch {
        update { it.copy(isLoggingOut = true) }
        try { authService.logout() } finally { onComplete() }
    } }
    private suspend fun <T> request(block: suspend () -> T): T? = try { block() }
    catch (cancelled: CancellationException) { throw cancelled }
    catch (_: Exception) { null }
    private fun currentSeasonAndYear(): Pair<String, Int> {
        val now = Clock.System.now().toLocalDateTime(TimeZone.UTC)
        val season = when (now.month.number) { 12, 1, 2 -> "WINTER"; 3, 4, 5 -> "SPRING"; 6, 7, 8 -> "SUMMER"; else -> "FALL" }
        return season to if (now.month.number == 12) now.year + 1 else now.year
    }
    companion object { private const val HIDDEN_GEM_MAX_POPULARITY = 50_000 }
}
