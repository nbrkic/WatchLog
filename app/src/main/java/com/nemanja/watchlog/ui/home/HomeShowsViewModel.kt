package com.nemanja.watchlog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.recommendation.RecommendationsResult
import com.nemanja.watchlog.domain.repository.TvFavoriteRepository
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import com.nemanja.watchlog.domain.usecase.GetShowRecommendationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val CONTINUE_WATCHING_LIMIT = 10
private const val RECOMMENDATION_PREVIEW_SIZE = 10

data class HomeShowsUiState(
    /** Started, not finished shows, the one watched most recently first. */
    val continueWatching: List<TvLibraryItem> = emptyList(),
    /** In movie shape (see asMovie), as the scorer returns them; the id is the show's id. */
    val recommended: List<Movie> = emptyList(),
    val trending: List<TvShow> = emptyList()
)

/** The shows rows of Home, kept apart from the movie state: they load and fail on their own. */
@OptIn(FlowPreview::class)
@HiltViewModel
class HomeShowsViewModel @Inject constructor(
    progressRepository: TvProgressRepository,
    favoriteRepository: TvFavoriteRepository,
    watchlistRepository: TvWatchlistRepository,
    getRecommendations: GetShowRecommendationsUseCase,
    private val tvRepository: TvRepository
) : ViewModel() {

    private val trending = MutableStateFlow<List<TvShow>>(emptyList())
    private val recommended = MutableStateFlow<List<Movie>>(emptyList())

    val uiState: StateFlow<HomeShowsUiState> = combine(
        progressRepository.observeLibrary(),
        recommended,
        trending
    ) { library, recommendedShows, trendingShows ->
        HomeShowsUiState(
            continueWatching = library.filter { !it.progress.isCompleted }.take(CONTINUE_WATCHING_LIMIT),
            recommended = recommendedShows,
            trending = trendingShows
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeShowsUiState())

    init {
        loadTrending()
        // The use case is cached and cheap when nothing changed; collectLatest drops a stale in-flight computation.
        viewModelScope.launch {
            combine(
                progressRepository.observeLibrary(),
                favoriteRepository.observeFavorites(),
                watchlistRepository.observeWatchlist()
            ) { _, _, _ -> }
                .debounce(500)
                .collectLatest {
                    val ready = getRecommendations().getOrNull() as? RecommendationsResult.Ready
                    recommended.value = ready?.items.orEmpty().take(RECOMMENDATION_PREVIEW_SIZE).map { it.movie }
                }
        }
    }

    fun loadTrending() {
        viewModelScope.launch {
            // A failure just leaves the row out; Home never depends on it.
            tvRepository.getTrendingShows(TrendingTimeWindow.DAY).onSuccess { trending.value = it.items.distinctBy { show -> show.id } }
        }
    }
}
