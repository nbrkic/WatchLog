package com.nemanja.watchlog.ui.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchlistItem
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

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val watchlistRepository: WatchlistRepository,
    private val watchedRepository: WatchedRepository,
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val sortOrder = MutableStateFlow(WatchlistSortOrder.DATE_ADDED)
    private val selectedGenreId = MutableStateFlow<Int?>(null)
    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            movieRepository.getGenres().onSuccess { genres ->
                genreNames.value = genres.associate { it.id to it.name }
            }
        }
    }

    val uiState: StateFlow<WatchlistUiState> = combine(
        watchlistRepository.observeWatchlist(),
        sortOrder,
        selectedGenreId,
        genreNames
    ) { items, sort, genreId, names ->
        buildUiState(items, sort, genreId, names)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WatchlistUiState())

    private fun buildUiState(
        items: List<WatchlistItem>,
        sort: WatchlistSortOrder,
        genreId: Int?,
        names: Map<Int, String>
    ): WatchlistUiState {
        val availableGenres = items
            .flatMap { it.movie.genreIds }
            .distinct()
            .mapNotNull { id -> names[id]?.let { id to it } }
            .sortedBy { it.second }

        val filtered = if (genreId != null) items.filter { genreId in it.movie.genreIds } else items
        val sorted = when (sort) {
            WatchlistSortOrder.DATE_ADDED -> filtered.sortedByDescending { it.addedAt }
            WatchlistSortOrder.RELEASE_DATE -> filtered.sortedByDescending { it.movie.releaseDate.orEmpty() }
            WatchlistSortOrder.RATING -> filtered.sortedByDescending { it.movie.voteAverage }
        }

        return WatchlistUiState(
            items = sorted,
            availableGenres = availableGenres,
            selectedGenreId = genreId,
            sortOrder = sort,
            isLoading = false
        )
    }

    fun setSortOrder(order: WatchlistSortOrder) {
        sortOrder.value = order
    }

    fun setGenreFilter(genreId: Int?) {
        selectedGenreId.value = genreId
    }

    fun remove(movieId: Int) {
        viewModelScope.launch { watchlistRepository.removeFromWatchlist(movieId) }
    }

    /** Logs the watch and takes the movie off the watchlist in one transaction. */
    fun logWatch(item: WatchlistItem, draft: WatchEntryDraft) {
        viewModelScope.launch { watchedRepository.addWatchEntry(item.movie, draft) }
    }
}
