package com.r3ap3redit.anisurgex.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.services.SearchFiltersMapper
import com.r3ap3redit.anisurgex.data.services.SearchService
import com.r3ap3redit.anisurgex.data.services.SettingsStore
import com.r3ap3redit.anisurgex.utils.isNetworkError

data class SearchUiState(
    val results: List<AnimeItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val currentOffset: Int = 0,
    val total: Int = 0,
    val hasMore: Boolean = true,
    val keyword: String = "",
    val selectedGenres: List<String> = emptyList(),
    val selectedSeason: String? = null,
    val selectedYear: String? = null,
    val selectedType: String? = null,
    val selectedStatus: String? = null,
    val selectedSort: String? = "Popularity",
    val selectedCountry: String? = null,
    val isOffline: Boolean = false,
    /** Mirrors Preferences → Include Hentai (search `include_adult=true`). */
    val includeHentai: Boolean = false,
)

internal fun SearchUiState.browseQueryKey(): List<Any?> = listOf(
    keyword, selectedGenres.sorted(), selectedSeason, selectedYear, selectedType,
    selectedStatus, selectedSort, selectedCountry, includeHentai,
)

class SearchViewModel(
    private val searchService: SearchService,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    /** Debounce for keyword typing only. */
    private var debounceJob: Job? = null
    /** In-flight network search (fresh or load-more). */
    private var requestJob: Job? = null

    init {
        viewModelScope.launch {
            settingsStore.includeHentaiFlow.collect { enabled ->
                val prev = _uiState.value.includeHentai
                if (prev == enabled && _uiState.value.results.isNotEmpty()) return@collect
                _uiState.value = _uiState.value.copy(includeHentai = enabled)
                // Preference flipped (or first emission) → re-run search with/without adult.
                if (prev != enabled || _uiState.value.results.isEmpty()) {
                    search()
                }
            }
        }
    }

    fun applyPreset(
        keyword: String = "",
        selectedGenres: List<String> = emptyList(),
        selectedSeason: String? = null,
        selectedYear: String? = null,
        selectedType: String? = null,
        selectedStatus: String? = null,
        selectedSort: String? = "Popularity",
        selectedCountry: String? = null,
    ) {
        debounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            keyword = keyword,
            selectedGenres = selectedGenres,
            selectedSeason = selectedSeason,
            selectedYear = selectedYear,
            selectedType = selectedType,
            selectedStatus = selectedStatus,
            selectedSort = selectedSort,
            selectedCountry = selectedCountry,
        )
        search()
    }

    fun onKeywordChange(keyword: String) {
        _uiState.value = _uiState.value.copy(keyword = keyword)
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(500)
            search()
        }
    }

    fun onGenreToggle(genre: String) {
        val current = _uiState.value.selectedGenres
        val next = if (current.contains(genre)) current - genre else current + genre
        _uiState.value = _uiState.value.copy(selectedGenres = next)
        search()
    }

    fun clearGenres() {
        _uiState.value = _uiState.value.copy(selectedGenres = emptyList())
        search()
    }

    fun onSeasonChange(season: String?) {
        _uiState.value = _uiState.value.copy(selectedSeason = season)
        search()
    }

    fun onYearChange(year: String?) {
        _uiState.value = _uiState.value.copy(selectedYear = year)
        search()
    }

    fun onTypeChange(type: String?) {
        _uiState.value = _uiState.value.copy(selectedType = type)
        search()
    }

    fun onStatusChange(status: String?) {
        _uiState.value = _uiState.value.copy(selectedStatus = status)
        search()
    }

    fun onSortChange(sort: String?) {
        _uiState.value = _uiState.value.copy(selectedSort = sort)
        search()
    }

    fun onCountryChange(country: String?) {
        _uiState.value = _uiState.value.copy(selectedCountry = country)
        search()
    }

    fun clearFilters() {
        _uiState.value = _uiState.value.copy(
            selectedGenres = emptyList(),
            selectedSeason = null,
            selectedYear = null,
            selectedType = null,
            selectedStatus = null,
            selectedSort = "Popularity",
            selectedCountry = null,
        )
        search()
    }

    fun search(loadMore: Boolean = false) {
        if (loadMore) {
            val state = _uiState.value
            // Block while a fresh search is in flight (default hasMore=true would otherwise
            // re-fetch offset 0 and append a duplicate first page).
            if (state.isLoading || state.isLoadingMore || !state.hasMore || state.results.isEmpty()) {
                return
            }
            val offset = state.currentOffset
            // Claim the load-more slot synchronously so concurrent scroll events cannot race.
            _uiState.value = state.copy(isLoadingMore = true)
            requestJob = viewModelScope.launch {
                performSearch(loadMore = true, offset = offset)
            }
        } else {
            debounceJob?.cancel()
            requestJob?.cancel()
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isLoadingMore = false,
                results = emptyList(),
                currentOffset = 0,
                total = 0,
                hasMore = true,
            )
            requestJob = viewModelScope.launch {
                performSearch(loadMore = false, offset = 0)
            }
        }
    }

    private suspend fun performSearch(loadMore: Boolean, offset: Int) {
        // Snapshot filters at request start so a late response never uses newer UI state.
        val currentState = _uiState.value
        val pageLimit = 20
        val keyword = currentState.keyword
        val genres = currentState.selectedGenres.toList()
        val type = currentState.selectedType
        val status = currentState.selectedStatus
        val season = currentState.selectedSeason
        val year = currentState.selectedYear
        val sort = currentState.selectedSort
        val country = currentState.selectedCountry

        try {
            val response = searchService.search(
                q = keyword.ifBlank { null },
                limit = pageLimit,
                offset = offset,
                format = SearchFiltersMapper.formatForApi(type),
                status = status?.takeIf { it.isNotBlank() },
                genre = SearchFiltersMapper.genresForApi(genres),
                season = SearchFiltersMapper.seasonForApi(season),
                year = SearchFiltersMapper.yearForApi(year),
                sort = SearchFiltersMapper.sortForApi(sort),
                country = SearchFiltersMapper.countryForApi(country),
                includeAdult = currentState.includeHentai,
            )

            if (response != null) {
                val newItems = response.results
                val merged = if (loadMore) {
                    val existing = _uiState.value.results
                    val seen = existing.mapTo(HashSet()) { it.animeId.ifBlank { it.activeSlug } }
                    existing + newItems.filter { item ->
                        val id = item.animeId.ifBlank { item.activeSlug }
                        id.isNotBlank() && seen.add(id)
                    }
                } else {
                    // Defensive: API can occasionally return duplicate rows in one page.
                    val seen = HashSet<String>()
                    newItems.filter { item ->
                        val id = item.animeId.ifBlank { item.activeSlug }
                        id.isNotBlank() && seen.add(id)
                    }
                }
                val rawCount = response.rawResultCount.takeIf { it >= 0 } ?: newItems.size
                val nextOffset = offset + rawCount
                val total = response.total
                val hasMore = rawCount >= pageLimit && nextOffset < total
                _uiState.value = _uiState.value.copy(
                    results = merged,
                    isLoading = false,
                    isLoadingMore = false,
                    isOffline = false,
                    total = total,
                    hasMore = hasMore,
                    currentOffset = nextOffset,
                )
                if (merged.isEmpty() && hasMore) {
                    _uiState.value = _uiState.value.copy(isLoading = true)
                    performSearch(loadMore = false, offset = nextOffset)
                }
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    isOffline = false,
                    hasMore = false,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isLoadingMore = false,
                isOffline = e.isNetworkError(),
            )
        }
    }
}
