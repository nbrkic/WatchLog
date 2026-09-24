package com.nemanja.watchlog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val CONTINUE_WATCHING_LIMIT = 10

data class HomeShowsUiState(
    /** Started, not finished shows, the one watched most recently first. */
    val continueWatching: List<TvLibraryItem> = emptyList(),
    val trending: List<TvShow> = emptyList()
)

/** The shows rows of Home, kept apart from the movie state: they load and fail on their own. */
@HiltViewModel
class HomeShowsViewModel @Inject constructor(
    progressRepository: TvProgressRepository,
    private val tvRepository: TvRepository
) : ViewModel() {

    private val trending = MutableStateFlow<List<TvShow>>(emptyList())

    val uiState: StateFlow<HomeShowsUiState> = combine(progressRepository.observeLibrary(), trending) { library, trendingShows ->
        HomeShowsUiState(
            continueWatching = library.filter { !it.progress.isCompleted }.take(CONTINUE_WATCHING_LIMIT),
            trending = trendingShows
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeShowsUiState())

    init {
        loadTrending()
    }

    fun loadTrending() {
        viewModelScope.launch {
            // A failure just leaves the row out; Home never depends on it.
            tvRepository.getTrendingShows(TrendingTimeWindow.DAY).onSuccess { trending.value = it.items.distinctBy { show -> show.id } }
        }
    }
}
