package com.nemanja.watchlog.ui.watched

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.NewestFirst
import com.nemanja.watchlog.domain.model.OldestFirst
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class WatchedFilters(
    val query: String = "",
    val sortOrder: WatchedSortOrder = WatchedSortOrder.NEWEST,
    val genreId: Int? = null,
    val year: String? = null,
    val minRating: Int? = null
)

@HiltViewModel
class WatchedViewModel @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val filters = MutableStateFlow(WatchedFilters())
    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            movieRepository.getGenres().onSuccess { genres ->
                genreNames.value = genres.associate { it.id to it.name }
            }
        }
    }

    val uiState: StateFlow<WatchedUiState> = combine(
        watchedRepository.observeHistory(),
        filters,
        genreNames
    ) { history, f, names ->
        buildUiState(history, f, names)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WatchedUiState())

    private fun buildUiState(history: List<WatchedEntry>, f: WatchedFilters, names: Map<Int, String>): WatchedUiState {
        val rewatchCounts = history.groupingBy { it.movie.id }.eachCount()

        val availableGenres = history
            .flatMap { it.movie.genreIds }
            .distinct()
            .mapNotNull { id -> names[id]?.let { id to it } }
            .sortedBy { it.second }

        val availableYears = history
            .mapNotNull { it.movie.releaseDate?.take(4)?.takeIf { y -> y.length == 4 } }
            .distinct()
            .sortedDescending()

        var filtered = history
        if (f.query.isNotBlank()) {
            filtered = filtered.filter { it.movie.title.contains(f.query, ignoreCase = true) }
        }
        if (f.genreId != null) {
            filtered = filtered.filter { f.genreId in it.movie.genreIds }
        }
        if (f.year != null) {
            filtered = filtered.filter { it.movie.releaseDate?.take(4) == f.year }
        }
        if (f.minRating != null) {
            filtered = filtered.filter { (it.rating ?: -1.0) >= f.minRating }
        }

        val sorted = when (f.sortOrder) {
            WatchedSortOrder.NEWEST -> filtered.sortedWith(NewestFirst)
            WatchedSortOrder.OLDEST -> filtered.sortedWith(OldestFirst)
        }

        return WatchedUiState(
            items = sorted,
            rewatchCounts = rewatchCounts,
            searchQuery = f.query,
            sortOrder = f.sortOrder,
            availableGenres = availableGenres,
            selectedGenreId = f.genreId,
            availableYears = availableYears,
            selectedYear = f.year,
            minRating = f.minRating,
            isLoading = false
        )
    }

    fun onQueryChanged(query: String) {
        filters.value = filters.value.copy(query = query)
    }

    fun setSortOrder(order: WatchedSortOrder) {
        filters.value = filters.value.copy(sortOrder = order)
    }

    fun setGenreFilter(genreId: Int?) {
        filters.value = filters.value.copy(genreId = genreId)
    }

    fun setYearFilter(year: String?) {
        filters.value = filters.value.copy(year = year)
    }

    fun setMinRatingFilter(minRating: Int?) {
        filters.value = filters.value.copy(minRating = minRating)
    }

    fun updateEntry(watchEntryId: Long, draft: WatchEntryDraft) {
        viewModelScope.launch { watchedRepository.updateWatchEntry(watchEntryId, draft) }
    }

    fun deleteEntry(watchEntryId: Long) {
        viewModelScope.launch { watchedRepository.deleteWatchEntry(watchEntryId) }
    }
}
