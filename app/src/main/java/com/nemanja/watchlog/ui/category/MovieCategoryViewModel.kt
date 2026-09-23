package com.nemanja.watchlog.ui.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieCategory
import com.nemanja.watchlog.domain.model.UpcomingSort
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.removeRepeatsAcross
import com.nemanja.watchlog.domain.model.sortUpcoming
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import com.nemanja.watchlog.ui.navigation.CategoryRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * "Upcoming" is a bounded window of the most anticipated films (a few pages, sorted here), not an endless
 * list: sorting by date across pages of a popularity-ordered query only makes sense once they are all in.
 */
private const val UPCOMING_PAGES = 5

data class CategoryUiState(
    val category: MovieCategory,
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: ErrorKind? = null,
    val page: Int = 1,
    val totalPages: Int = 1,
    val upcomingSort: UpcomingSort = UpcomingSort.SOONEST,
    val watchlistIds: Set<Int> = emptySet()
) {
    val isTrending: Boolean get() = category == MovieCategory.TRENDING_DAY || category == MovieCategory.TRENDING_WEEK
}

@HiltViewModel
class MovieCategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val movieRepository: MovieRepository,
    private val watchlistRepository: WatchlistRepository
) : ViewModel() {

    private val core = MutableStateFlow(
        CategoryUiState(category = MovieCategory.valueOf(savedStateHandle.toRoute<CategoryRoute>().category))
    )
    private var loadJob: Job? = null

    val uiState: StateFlow<CategoryUiState> = combine(core, watchlistRepository.observeWatchlist()) { state, watchlist ->
        state.copy(
            movies = if (state.category == MovieCategory.UPCOMING) sortUpcoming(state.movies, state.upcomingSort) else state.movies,
            watchlistIds = watchlist.mapTo(HashSet()) { it.movie.id }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), core.value)

    init {
        load()
    }

    /** Only used by the trending screen, which offers "today" and "this week" side by side. */
    fun setCategory(category: MovieCategory) {
        if (category == core.value.category) return
        core.update { CategoryUiState(category = category, upcomingSort = it.upcomingSort) }
        load()
    }

    fun setUpcomingSort(sort: UpcomingSort) {
        core.update { it.copy(upcomingSort = sort) }
    }

    fun retry() = load()

    fun loadNextPage() {
        val state = core.value
        if (state.category == MovieCategory.UPCOMING || state.isLoading || state.isLoadingMore || state.error != null) return
        if (state.page >= state.totalPages) return
        val category = state.category
        core.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            movieRepository.getCategoryPage(category, state.page + 1).fold(
                onSuccess = { result ->
                    core.update {
                        // The user may have switched tab while this was in flight.
                        if (it.category != category) it
                        else {
                            val seen = it.movies.mapTo(HashSet()) { movie -> movie.id }
                            it.copy(
                                movies = it.movies + result.items.filter { movie -> movie.id !in seen },
                                page = result.page,
                                totalPages = result.totalPages,
                                isLoadingMore = false
                            )
                        }
                    }
                },
                onFailure = { core.update { it.copy(isLoadingMore = false) } }
            )
        }
    }

    fun toggleWatchlist(movie: Movie) {
        viewModelScope.launch {
            if (movie.id in uiState.value.watchlistIds) watchlistRepository.removeFromWatchlist(movie.id)
            else watchlistRepository.addToWatchlist(movie)
        }
    }

    private fun load() {
        loadJob?.cancel()
        val category = core.value.category
        loadJob = viewModelScope.launch {
            core.update { it.copy(movies = emptyList(), isLoading = true, isLoadingMore = false, error = null, page = 1, totalPages = 1) }
            if (category == MovieCategory.UPCOMING) loadUpcoming() else loadFirstPage(category)
        }
    }

    private suspend fun loadFirstPage(category: MovieCategory) {
        movieRepository.getCategoryPage(category, 1).fold(
            onSuccess = { result ->
                core.update {
                    it.copy(movies = result.items.distinctBy { movie -> movie.id }, page = result.page, totalPages = result.totalPages, isLoading = false)
                }
            },
            onFailure = { error -> core.update { it.copy(isLoading = false, error = error.errorKind()) } }
        )
    }

    private suspend fun loadUpcoming() {
        val pages = coroutineScope {
            (1..UPCOMING_PAGES).map { page -> async { movieRepository.getUpcomingMovies(page) } }.map { it.await() }
        }
        val movies = removeRepeatsAcross(pages.map { it.getOrNull()?.items.orEmpty() }).flatten()
        // A single failed page just means a shorter list; only a total failure is an error.
        val error = if (pages.all { it.isFailure }) pages.first().exceptionOrNull()?.errorKind() else null
        core.update { it.copy(movies = movies, isLoading = false, error = error, page = 1, totalPages = 1) }
    }
}
