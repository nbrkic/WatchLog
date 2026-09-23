package com.nemanja.watchlog.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.repository.MovieRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    private val queryFlow = MutableStateFlow("")

    init {
        loadBrowseSections()
        viewModelScope.launch {
            queryFlow
                .debounce(400)
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.isBlank()) {
                        _uiState.update {
                            it.copy(results = emptyList(), hasSearched = false, error = null, isLoading = false)
                        }
                    } else {
                        search(query, page = 1)
                    }
                }
        }
    }

    private fun loadBrowseSections() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBrowseLoading = true) }
            val trending = movieRepository.getTrendingMovies(TrendingTimeWindow.DAY)
                .getOrNull()?.items.orEmpty()
            val popular = movieRepository.getPopularMovies().getOrNull()?.items.orEmpty()
            val upcoming = movieRepository.getUpcomingMovies().getOrNull()?.items.orEmpty()
            _uiState.update {
                it.copy(trending = trending, popular = popular, upcoming = upcoming, isBrowseLoading = false)
            }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
        queryFlow.value = query
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLoading || state.page >= state.totalPages || state.query.isBlank()) return
        search(state.query, page = state.page + 1, append = true)
    }

    fun retry() {
        val query = _uiState.value.query
        if (query.isNotBlank()) search(query, page = 1)
    }

    private fun search(query: String, page: Int, append: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { if (append) it.copy(isLoadingMore = true) else it.copy(isLoading = true, error = null) }
            movieRepository.searchMovies(query, page).fold(
                onSuccess = { result ->
                    _uiState.update {
                        val newResults = if (append) {
                            val existingIds = it.results.mapTo(mutableSetOf()) { movie -> movie.id }
                            it.results + result.items.filter { movie -> movie.id !in existingIds }
                        } else {
                            result.items
                        }
                        it.copy(
                            results = newResults,
                            page = result.page,
                            totalPages = result.totalPages,
                            isLoading = false,
                            isLoadingMore = false,
                            hasSearched = true,
                            error = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isLoading = false, isLoadingMore = false, hasSearched = true, error = error.message)
                    }
                }
            )
        }
    }
}
