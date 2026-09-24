package com.nemanja.watchlog.ui.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.TvCategory
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import com.nemanja.watchlog.ui.navigation.TvCategoryRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TvCategoryUiState(
    val category: TvCategory,
    val shows: List<TvShow> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: ErrorKind? = null,
    val page: Int = 1,
    val totalPages: Int = 1,
    val watchlistIds: Set<Int> = emptySet()
) {
    val isTrending: Boolean get() = category == TvCategory.TRENDING_DAY || category == TvCategory.TRENDING_WEEK
}

@HiltViewModel
class TvCategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tvRepository: TvRepository,
    private val watchlistRepository: TvWatchlistRepository
) : ViewModel() {

    private val core = MutableStateFlow(
        TvCategoryUiState(category = TvCategory.valueOf(savedStateHandle.toRoute<TvCategoryRoute>().category))
    )
    private var loadJob: Job? = null

    val uiState: StateFlow<TvCategoryUiState> = combine(core, watchlistRepository.observeWatchlist()) { state, watchlist ->
        state.copy(watchlistIds = watchlist.mapTo(HashSet()) { it.show.id })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), core.value)

    init {
        load()
    }

    /** Only used by the trending screen, which offers "today" and "this week" side by side. */
    fun setCategory(category: TvCategory) {
        if (category == core.value.category) return
        core.update { TvCategoryUiState(category = category) }
        load()
    }

    fun retry() = load()

    fun loadNextPage() {
        val state = core.value
        if (state.isLoading || state.isLoadingMore || state.error != null || state.page >= state.totalPages) return
        val category = state.category
        core.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            tvRepository.getCategoryPage(category, state.page + 1).fold(
                onSuccess = { result ->
                    core.update {
                        // The user may have switched tab while this was in flight.
                        if (it.category != category) it
                        else {
                            val seen = it.shows.mapTo(HashSet()) { show -> show.id }
                            it.copy(
                                shows = it.shows + result.items.filter { show -> show.id !in seen },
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

    fun toggleWatchlist(show: TvShow) {
        viewModelScope.launch {
            if (show.id in uiState.value.watchlistIds) watchlistRepository.removeFromWatchlist(show.id)
            else watchlistRepository.addToWatchlist(show)
        }
    }

    private fun load() {
        loadJob?.cancel()
        val category = core.value.category
        loadJob = viewModelScope.launch {
            core.update { it.copy(shows = emptyList(), isLoading = true, isLoadingMore = false, error = null, page = 1, totalPages = 1) }
            tvRepository.getCategoryPage(category, 1).fold(
                onSuccess = { result ->
                    core.update {
                        it.copy(shows = result.items.distinctBy { show -> show.id }, page = result.page, totalPages = result.totalPages, isLoading = false)
                    }
                },
                onFailure = { error -> core.update { it.copy(isLoading = false, error = error.errorKind()) } }
            )
        }
    }
}
