package com.r3ap3redit.anisurgex.screens.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.utils.isNetworkError

data class WatchlistState(
    val selectedFolder: String = "All lists",
    val searchQuery: String = "",
    val sort: String = "last_updated",
    val selectedGenres: List<String> = emptyList(),
    val format: String = "All formats",
    val status: String = "All statuses",
    val items: List<AnimeItem> = emptyList(),
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val error: String? = null,
    val currentOffset: Int = 0,
    val total: Int = 0,
    val hasMore: Boolean = true,
    val isPaginating: Boolean = false,
    val isOffline: Boolean = false,
)

internal fun WatchlistState.browseQueryKey(): List<Any?> = listOf(
    normalizeLibraryFolder(selectedFolder), searchQuery, sort, selectedGenres.sorted(), format, status,
)

internal fun WatchlistState.withStatusChange(animeId: String, folder: String): WatchlistState {
    if (items.none { it.activeId == animeId }) return this
    val nextFolder = normalizeLibraryFolder(folder)
    val currentFolder = normalizeLibraryFolder(selectedFolder)
    if (nextFolder == "REMOVE" || (currentFolder != "ALL" && currentFolder != nextFolder)) {
        val remaining = items.filterNot { it.activeId == animeId }
        val removed = items.size - remaining.size
        return copy(items = remaining, currentOffset = (currentOffset - removed).coerceAtLeast(0), total = (total - removed).coerceAtLeast(0))
    }
    return copy(items = items.map { if (it.activeId == animeId) it.copy(folder = nextFolder) else it })
}

class WatchlistViewModel(
    private val watchlistService: com.r3ap3redit.anisurgex.data.services.WatchlistService = AppComponent.watchlistService,
    private val librarySyncService: com.r3ap3redit.anisurgex.data.services.LibrarySyncService = AppComponent.librarySyncService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WatchlistState())
    val uiState: StateFlow<WatchlistState> = _uiState.asStateFlow()

    private var searchJob: kotlinx.coroutines.Job? = null
    private var requestJob: kotlinx.coroutines.Job? = null
    private fun current() = true

    init {
        viewModelScope.launch {
            watchlistService.statusChanges.collect { change ->
                applyStatusChange(change.animeId, change.folder)
            }
        }
        fetchWatchlist()
    }

    private fun applyStatusChange(animeId: String, folder: String) {
        _uiState.update { it.withStatusChange(animeId, folder) }
    }

    fun refresh() {
        if (!current()) return
        requestJob?.cancel()
        _uiState.update { it.copy(items = emptyList(), currentOffset = 0, total = 0) }
        requestJob = viewModelScope.launch {
            librarySyncService.syncWithReanime()
            loadWatchlistPage(append = false)
        }
    }

    fun onFolderChange(folder: String) {
        if (normalizeLibraryFolder(_uiState.value.selectedFolder) == normalizeLibraryFolder(folder)) return
        _uiState.update { it.copy(selectedFolder = folder, items = emptyList(), currentOffset = 0, total = 0) }
        fetchWatchlist()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(500)
            _uiState.update { it.copy(items = emptyList(), currentOffset = 0, total = 0) }
            loadWatchlistPage(append = false)
        }
    }

    fun onGenreToggle(genre: String) {
        _uiState.update { state ->
            val newList = if (state.selectedGenres.contains(genre)) state.selectedGenres - genre else state.selectedGenres + genre
            state.copy(selectedGenres = newList, items = emptyList(), currentOffset = 0, total = 0)
        }
        fetchWatchlist()
    }

    fun clearGenres() {
        _uiState.update { it.copy(selectedGenres = emptyList(), items = emptyList(), currentOffset = 0, total = 0) }
        fetchWatchlist()
    }

    fun updateFilters(newSort: String? = null, newFormat: String? = null, newStatus: String? = null) {
        _uiState.update {
            it.copy(sort = newSort ?: it.sort, format = newFormat ?: it.format, status = newStatus ?: it.status, items = emptyList(), currentOffset = 0, total = 0)
        }
        fetchWatchlist()
    }

    fun resetAllFilters() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(selectedFolder = "All lists", searchQuery = "", sort = "last_updated", selectedGenres = emptyList(), format = "All formats", status = "All statuses", items = emptyList(), currentOffset = 0, total = 0)
        }
        fetchWatchlist()
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isPaginating || !state.hasMore) return
        fetchWatchlist(append = true)
    }

    private fun fetchWatchlist(append: Boolean = false) {
        if (!current()) return
        requestJob?.cancel()
        requestJob = viewModelScope.launch { loadWatchlistPage(append) }
    }

    private suspend fun loadWatchlistPage(append: Boolean) {
            if (!current()) return
            val offset = if (append) _uiState.value.currentOffset else 0
            if (!append) {
                _uiState.update { it.copy(isLoading = true, error = null) }
            } else {
                _uiState.update { it.copy(isPaginating = true, error = null) }
            }
            try {
                val state = _uiState.value
                val folderParam = if (state.selectedFolder == "All" || state.selectedFolder == "All lists") null else state.selectedFolder
                val formatParam = if (state.format == "All formats") null else state.format
                val statusParam = if (state.status == "All statuses") null else state.status
                val needsClientFiltering = state.searchQuery.isNotBlank() ||
                    state.selectedGenres.isNotEmpty() ||
                    formatParam != null ||
                    statusParam != null

                val response = watchlistService.getWatchlist(
                    limit = if (needsClientFiltering) 100 else 20,
                    offset = offset,
                    folder = folderParam,
                    sort = state.sort,
                )
                if (!current()) return
                if (response != null) {
                    val allEntries = response.entries.toMutableList()
                    if (needsClientFiltering) {
                        var nextOffset = allEntries.size
                        while (nextOffset < response.total) {
                            val nextPage = watchlistService.getWatchlist(
                                limit = 100,
                                offset = nextOffset,
                                folder = folderParam,
                                sort = state.sort,
                            ) ?: break
                            if (!current()) return
                            if (nextPage.entries.isEmpty()) break
                            allEntries += nextPage.entries
                            nextOffset += nextPage.entries.size
                        }
                    }
                    val query = state.searchQuery.trim()
                    val entries = allEntries.filter { entry ->
                        val anime = entry.anime
                        val matchesQuery = query.isBlank() || listOf(
                            anime.title.english,
                            anime.title.romaji,
                            anime.title.native,
                            anime.title.userPreferred,
                            entry.effectiveAnimeId,
                        ).any { it.contains(query, ignoreCase = true) }
                        val matchesGenres = state.selectedGenres.isEmpty() ||
                            state.selectedGenres.all { selected ->
                                anime.genres.any { it.equals(selected, ignoreCase = true) }
                            }
                        val matchesFormat = formatParam == null ||
                            anime.format.equals(formatParam, ignoreCase = true)
                        val matchesStatus = statusParam == null ||
                            anime.status.equals(statusParam, ignoreCase = true)
                        matchesQuery && matchesGenres && matchesFormat && matchesStatus
                    }
                    val mapped = entries.map { e ->
                        val id = e.effectiveAnimeId
                        val base = e.anime.let { anime ->
                            if (anime.animeId.isBlank() && id.isNotBlank()) anime.copy(animeId = id) else anime
                        }
                        base.copy(folder = e.displayFolder)
                    }
                    _uiState.update { it.copy(
                        items = (if (append) it.items + mapped else mapped).filter { anime -> anime.activeId.isNotBlank() }.distinctBy { anime -> anime.activeId },
                        isLoading = false,
                        isPaginating = false,
                        isOffline = false,
                        currentOffset = offset + entries.size,
                        total = if (needsClientFiltering) entries.size else response.total,
                        hasMore = !needsClientFiltering && (response.hasMore || response.entries.size >= 20)
                    ) }
                } else {
                    _uiState.update { it.copy(isLoading = false, isPaginating = false, isOffline = false, error = "Failed to load watchlist") }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!current()) return
                _uiState.update { it.copy(isLoading = false, isPaginating = false, isOffline = e.isNetworkError(), error = if (e.isNetworkError()) null else e.message) }
            }
    }

    fun updateAnimeStatus(animeId: String, newFolder: String) {
        if (!current()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true) }
            val anime = _uiState.value.items.firstOrNull { it.activeId == animeId || it.id == animeId }
            val response = watchlistService.updateStatus(
                animeId = animeId,
                folder = newFolder,
                anilistId = anime?.anilistId,
                malId = anime?.malId,
            )
            if (!current()) return@launch
            if (response != null && response.success != false) applyStatusChange(animeId, newFolder)
            _uiState.update { it.copy(isUpdating = false) }
        }
    }

    fun clear() {
        searchJob?.cancel()
        requestJob?.cancel()
        _uiState.update { WatchlistState() }
    }
}
