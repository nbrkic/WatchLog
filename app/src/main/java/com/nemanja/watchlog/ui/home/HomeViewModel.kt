package com.nemanja.watchlog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class BrowseState(
    val trending: List<Movie> = emptyList(),
    val popular: List<Movie> = emptyList(),
    val upcoming: List<Movie> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val watchlistRepository: WatchlistRepository,
    movieRepository: MovieRepository
) : ViewModel() {

    private val browseState = MutableStateFlow(BrowseState())

    init {
        viewModelScope.launch {
            val trending = movieRepository.getTrendingMovies(TrendingTimeWindow.DAY).getOrNull()?.items.orEmpty()
            val popular = movieRepository.getPopularMovies().getOrNull()?.items.orEmpty()
            val upcoming = movieRepository.getUpcomingMovies().getOrNull()?.items.orEmpty()
            browseState.value = BrowseState(trending, popular, upcoming, isLoading = false)
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        watchedRepository.observeHistory(),
        watchlistRepository.observeWatchlist(),
        browseState
    ) { history, watchlist, browse ->
        val ratings = history.mapNotNull { it.rating }
        HomeUiState(
            recentlyWatched = history.sortedByDescending { it.watchedAt }.take(10),
            watchlistPreview = watchlist.take(10),
            trending = browse.trending,
            popular = browse.popular,
            upcoming = browse.upcoming,
            totalWatched = history.size,
            averageRating = if (ratings.isNotEmpty()) ratings.average() else null,
            isLoading = browse.isLoading
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
