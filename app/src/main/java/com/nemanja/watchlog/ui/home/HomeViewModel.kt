package com.nemanja.watchlog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.NewestFirst
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.removeRepeatsAcross
import com.nemanja.watchlog.domain.recommendation.RecommendationsResult
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import com.nemanja.watchlog.domain.usecase.CreditsBackfill
import com.nemanja.watchlog.domain.usecase.GetRecommendationsUseCase
import com.nemanja.watchlog.domain.usecase.ObserveStreakUseCase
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

private const val RECOMMENDATION_PREVIEW_SIZE = 10

private data class BrowseState(
    val trending: List<Movie> = emptyList(),
    val popular: List<Movie> = emptyList(),
    val isLoading: Boolean = true,
    val error: ErrorKind? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val watchlistRepository: WatchlistRepository,
    private val peopleRepository: PeopleRepository,
    private val movieRepository: MovieRepository,
    getRecommendations: GetRecommendationsUseCase,
    creditsBackfill: CreditsBackfill,
    observeStreak: ObserveStreakUseCase
) : ViewModel() {

    private val browseState = MutableStateFlow(BrowseState())
    private val recommendations = MutableStateFlow<List<Movie>>(emptyList())

    init {
        // Directors/actors of movies saved before they were tracked; feeds recommendations, favorites and statistics.
        creditsBackfill.start()

        loadBrowse()

        // The use case is cached and cheap when nothing changed, so re-asking on every history/watchlist
        // change is fine; collectLatest drops a stale in-flight computation when the data moves again.
        viewModelScope.launch {
            combine(
                watchedRepository.observeHistory(),
                watchlistRepository.observeWatchlist(),
                peopleRepository.observeAll()
            ) { _, _, _ -> }
                .debounce(500)
                .collectLatest {
                    val ready = getRecommendations().getOrNull() as? RecommendationsResult.Ready
                    recommendations.value = ready?.items.orEmpty().take(RECOMMENDATION_PREVIEW_SIZE).map { it.movie }
                }
        }
    }

    private fun loadBrowse() {
        viewModelScope.launch {
            val trending = movieRepository.getTrendingMovies(TrendingTimeWindow.DAY)
            val popular = movieRepository.getPopularMovies()
            // What is trending is usually popular too; a new user should not see the same row twice.
            val (trendingOnly, popularOthers) = removeRepeatsAcross(
                listOf(trending.getOrNull()?.items.orEmpty(), popular.getOrNull()?.items.orEmpty())
            )
            val error = if (trending.isFailure && popular.isFailure) trending.exceptionOrNull()?.errorKind() else null
            browseState.value = BrowseState(trendingOnly, popularOthers, isLoading = false, error = error)
        }
    }

    fun reloadBrowse() {
        browseState.value = browseState.value.copy(isLoading = true, error = null)
        loadBrowse()
    }

    val uiState: StateFlow<HomeUiState> = combine(
        watchedRepository.observeHistory(),
        watchlistRepository.observeWatchlist(),
        browseState,
        recommendations,
        observeStreak()
    ) { history, watchlist, browse, recommended, streak ->
        val ratings = history.mapNotNull { it.rating }
        HomeUiState(
            // A rewatched movie has several entries; the carousel shows each movie once (its latest watch).
            recentlyWatched = history.sortedWith(NewestFirst).distinctBy { it.movie.id }.take(10),
            watchlistPreview = watchlist.take(10),
            recommendations = recommended,
            trending = browse.trending,
            popular = browse.popular,
            totalWatched = history.size,
            averageRating = if (ratings.isNotEmpty()) ratings.average() else null,
            streakDays = streak.current,
            streakLevel = streak.level,
            browseError = browse.error,
            isLoading = browse.isLoading
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
