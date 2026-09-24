package com.nemanja.watchlog.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.removeRepeatsAcross
import com.nemanja.watchlog.domain.repository.TvRepository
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

data class DiscoverShowsUiState(
    val query: String = "",
    val results: List<TvShow> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasSearched: Boolean = false,
    val error: ErrorKind? = null,
    val page: Int = 1,
    val totalPages: Int = 1,
    val newShows: List<TvShow> = emptyList(),
    val upcoming: List<TvShow> = emptyList(),
    val topRated: List<TvShow> = emptyList(),
    val isBrowseLoading: Boolean = true,
    /** Set only when every browse row failed to load; a partial failure just shows fewer rows. */
    val browseError: ErrorKind? = null,
    val genres: List<Genre> = emptyList(),
    val filters: DiscoverFilters = DiscoverFilters(),
    val filteredResults: List<TvShow> = emptyList(),
    val isFiltering: Boolean = false,
    val isFilteringMore: Boolean = false,
    val filterError: ErrorKind? = null,
    val filterPage: Int = 1,
    val filterTotalPages: Int = 1
) {
    val isSearchActive: Boolean get() = query.isNotBlank()

    /** A text query always wins - TMDB's search endpoint can't be combined with discover filters. */
    val isFilterActive: Boolean get() = !isSearchActive && filters.isActive
}

/** The Shows half of the Discover tab: the same search / filters / browse rows as movies, for series. */
@OptIn(FlowPreview::class)
@HiltViewModel
class DiscoverShowsViewModel @Inject constructor(
    private val tvRepository: TvRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoverShowsUiState())
    val uiState: StateFlow<DiscoverShowsUiState> = _uiState.asStateFlow()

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
                        _uiState.update { it.copy(results = emptyList(), hasSearched = false, error = null, isLoading = false) }
                    } else {
                        search(query, page = 1)
                    }
                }
        }
    }

    private fun loadBrowseSections() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBrowseLoading = true, browseError = null) }
            // Trending and popular shows are on Home; Discover is for what else is out there.
            val results = coroutineScope {
                listOf(
                    async { tvRepository.getNewShows() },
                    async { tvRepository.getUpcomingShows() },
                    async { tvRepository.getTopRatedShows() }
                ).map { it.await() }
            }
            val (newShows, upcoming, topRated) = removeRepeatsAcross(results.map { it.getOrNull()?.items.orEmpty() }) { it.id }
            val browseError = if (results.all { it.isFailure }) results.first().exceptionOrNull()?.errorKind() else null
            _uiState.update {
                it.copy(newShows = newShows, upcoming = upcoming, topRated = topRated, isBrowseLoading = false, browseError = browseError)
            }
        }
    }

    fun retryBrowse() {
        loadBrowseSections()
        loadGenres()
    }

    private fun loadGenres() {
        viewModelScope.launch {
            tvRepository.getGenres().onSuccess { genres ->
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
            tvRepository.searchShows(query, page).fold(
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
                    _uiState.update { it.copy(isLoading = false, isLoadingMore = false, hasSearched = true, error = error.errorKind()) }
                }
            )
        }
    }

    private fun discover(page: Int, append: Boolean = false) {
        filterJob?.cancel()
        val filters = _uiState.value.filters
        filterJob = viewModelScope.launch {
            _uiState.update { if (append) it.copy(isFilteringMore = true) else it.copy(isFiltering = true, filterError = null) }
            tvRepository.discoverShows(filters, page).fold(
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
                    _uiState.update { it.copy(isFiltering = false, isFilteringMore = false, filterError = error.errorKind()) }
                }
            )
        }
    }

    /** TMDB can repeat a show across pages; LazyColumn keys must be unique, so drop already-seen ids. */
    private fun mergePage(existing: List<TvShow>, incoming: List<TvShow>, append: Boolean) =
        if (append) {
            val seen = existing.mapTo(mutableSetOf()) { it.id }
            existing + incoming.filter { it.id !in seen }
        } else {
            incoming
        }
}
