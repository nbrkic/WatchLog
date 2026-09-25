package com.nemanja.watchlog.ui.recap

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.data.recap.RecapPreferences
import com.nemanja.watchlog.domain.model.MonthlyRecap
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.usecase.ObserveRecapSourceUseCase
import com.nemanja.watchlog.ui.navigation.RecapRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

private const val MAX_GENRES_SHOWN = 8

data class RecapUiState(
    val month: YearMonth,
    val recap: MonthlyRecap? = null,
    /** The month before, for "more or less than last month"; null when nothing was watched then. */
    val previous: MonthlyRecap? = null,
    /** Genres of everything watched that month, movies and shows together, by name. */
    val genres: List<Pair<String, Int>> = emptyList(),
    val isCurrentMonth: Boolean = false,
    val isLoading: Boolean = true
)

private class GenreNames(val movies: Map<Int, String> = emptyMap(), val shows: Map<Int, String> = emptyMap())

@HiltViewModel
class RecapViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeSource: ObserveRecapSourceUseCase,
    preferences: RecapPreferences,
    movieRepository: MovieRepository,
    tvRepository: TvRepository
) : ViewModel() {

    private val month: YearMonth = YearMonth.parse(savedStateHandle.toRoute<RecapRoute>().month)

    private val genreNames = MutableStateFlow(GenreNames())

    init {
        // Opening a finished month is what clears its "new" dot; the month still going is only a preview.
        if (month.isBefore(YearMonth.now())) preferences.markSeen(month)
        viewModelScope.launch {
            val movies = movieRepository.getGenres().getOrNull().orEmpty().associate { it.id to it.name }
            val shows = tvRepository.getGenres().getOrNull().orEmpty().associate { it.id to it.name }
            genreNames.value = GenreNames(movies, shows)
        }
    }

    val uiState: StateFlow<RecapUiState> = combine(observeSource(), genreNames) { source, names ->
        val recap = source.recap(month)
        // A movie and a show can share a genre name (Drama), so the counts are added up by name.
        val byName = HashMap<String, Int>()
        recap.movieGenreCounts.forEach { (id, count) -> names.movies[id]?.let { byName.merge(it, count, Int::plus) } }
        recap.showGenreCounts.forEach { (id, count) -> names.shows[id]?.let { byName.merge(it, count, Int::plus) } }
        RecapUiState(
            month = month,
            recap = recap,
            previous = source.recap(month.minusMonths(1)).takeIf { !it.isEmpty },
            genres = byName.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .take(MAX_GENRES_SHOWN).map { it.key to it.value },
            isCurrentMonth = month == source.currentMonth,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecapUiState(month = month))
}
