package com.nemanja.watchlog.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.removeRepeatsAcross
import com.nemanja.watchlog.domain.repository.MovieRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    private var filterJob: Job? = null

    init {
        loadBrowseSections()
        loadGenres()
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
            _uiState.update { it.copy(isBrowseLoading = true, browseError = null) }
            // Home already covers "trending" and "popular"; Discover is for exploring what else is out there.
            val results = coroutineScope {
                listOf(
                    async { movieRepository.getNowPlayingMovies() },
                    async { movieRepository.getUpcomingMovies() },
                    async { movieRepository.getTopRatedMovies() }
                ).map { it.await() }
            }
            // "Now playing" and "upcoming" overlap on TMDB; each film appears once, in the first row that has it.
            val (nowPlaying, upcoming, topRated) = removeRepeatsAcross(results.map { it.getOrNull()?.items.orEmpty() })
            val browseError = if (results.all { it.isFailure }) results.first().exceptionOrNull()?.errorKind() else null
            _uiState.update {
                it.copy(
                    nowPlaying = nowPlaying,
                    upcoming = upcoming,
                    topRated = topRated,
                    isBrowseLoading = false,
                    browseError = browseError
                )
            }
        }
    }

    fun retryBrowse() {
        loadBrowseSections()
        loadGenres()
    }

    private fun loadGenres() {
        viewModelScope.launch {
            movieRepository.getGenres().onSuccess { genres ->
                _uiState.update { it.copy(genres = genres.sortedBy { genre -> genre.name }) }
            }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
        queryFlow.value = query
    }

    fun applyFilters(filters: DiscoverFilters) {
        _uiState.update {
            it.copy(filters = filters, filteredResults = emptyList(), filterError = null, isFiltering = filters.isActive)
        }
        if (filters.isActive) discover(page = 1) else filterJob?.cancel()
    }

    fun clearFilters() = applyFilters(DiscoverFilters())

    fun loadNextPage() {
        val state = _uiState.value
        when {
            state.isSearchActive -> {
                if (state.isLoadingMore || state.isLoading || state.page >= state.totalPages) return
                search(state.query, page = state.page + 1, append = true)
            }

            state.isFilterActive -> {
                if (state.isFilteringMore || state.isFiltering || state.filterPage >= state.filterTotalPages) return
                discover(page = state.filterPage + 1, append = true)
            }
        }
    }

    fun retry() {
        val state = _uiState.value
        when {
            state.isSearchActive -> search(state.query, page = 1)
            state.isFilterActive -> discover(page = 1)
        }
    }

    private fun search(query: String, page: Int, append: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { if (append) it.copy(isLoadingMore = true) else it.copy(isLoading = true, error = null) }
            movieRepository.searchMovies(query, page).fold(
                onSuccess = { result ->
                    _uiState.update {
                        it.copy(
                            results = mergePage(it.results, result.items, append),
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
                        it.copy(isLoading = false, isLoadingMore = false, hasSearched = true, error = error.errorKind())
                    }
                }
            )
        }
    }

    private fun discover(page: Int, append: Boolean = false) {
        filterJob?.cancel()
        val filters = _uiState.value.filters
        filterJob = viewModelScope.launch {
            _uiState.update {
                if (append) it.copy(isFilteringMore = true) else it.copy(isFiltering = true, filterError = null)
            }
            movieRepository.discoverMovies(filters, page).fold(
                onSuccess = { result ->
                    _uiState.update {
                        it.copy(
                            filteredResults = mergePage(it.filteredResults, result.items, append),
                            filterPage = result.page,
                            filterTotalPages = result.totalPages,
                            isFiltering = false,
                            isFilteringMore = false,
                            filterError = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isFiltering = false, isFilteringMore = false, filterError = error.errorKind())
                    }
                }
            )
        }
    }

    /** TMDB can repeat a movie across pages; LazyColumn keys must be unique, so drop already-seen ids. */
    private fun mergePage(existing: List<Movie>, incoming: List<Movie>, append: Boolean) =
        if (append) {
            val seen = existing.mapTo(mutableSetOf()) { it.id }
            existing + incoming.filter { it.id !in seen }
        } else {
            incoming
        }
}
