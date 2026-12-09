package com.r3ap3redit.anisurgex.screens.newonapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.services.NewOnAppService
import com.r3ap3redit.anisurgex.utils.isNetworkError

data class NewOnAppUiState(
    val results: List<AnimeItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextCursor: String? = null,
    val hasMore: Boolean = true,
    val isOffline: Boolean = false,
    val error: String? = null,
)

class NewOnAppViewModel(private val newOnAppService: NewOnAppService) : ViewModel() {
    private val _uiState = MutableStateFlow(NewOnAppUiState())
    val uiState: StateFlow<NewOnAppUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            results = emptyList(),
            nextCursor = null,
            hasMore = true,
            isOffline = false,
            error = null,
        )
        loadPage(null)
    }

    fun loadMore() = viewModelScope.launch {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore) return@launch
        _uiState.value = state.copy(isLoadingMore = true, error = null)
        loadPage(state.nextCursor)
    }

    private suspend fun loadPage(cursor: String?) {
        try {
            val response = withTimeout(15_000) { newOnAppService.getNewOnSite(cursor = cursor) }
            if (response != null) {
                val newItems = response.episodes
                val currentState = _uiState.value
                _uiState.value = currentState.copy(
                    results = if (cursor == null) newItems else currentState.results + newItems,
                    isLoading = false,
                    isLoadingMore = false,
                    isOffline = false,
                    error = null,
                    hasMore = response.nextCursor != null,
                    nextCursor = response.nextCursor
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    isOffline = false,
                    error = "Failed to load new anime.",
                )
            }
        } catch (e: Exception) {
            val offline = e.isNetworkError()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isLoadingMore = false,
                isOffline = offline,
                error = if (offline) null else (e.message ?: "An error occurred"),
            )
        }
    }
}
