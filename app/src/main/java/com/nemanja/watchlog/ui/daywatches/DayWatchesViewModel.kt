package com.nemanja.watchlog.ui.daywatches

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.DayWatches
import com.nemanja.watchlog.domain.model.watchesOn
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.ui.navigation.DayWatchesRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class DayWatchesUiState(
    val date: LocalDate,
    val watches: DayWatches = DayWatches(emptyList()),
    val isLoading: Boolean = true
)

/** Everything watched on the day that was tapped in the streak calendar: movies and episodes together. */
@HiltViewModel
class DayWatchesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    watchedRepository: WatchedRepository,
    tvProgressRepository: TvProgressRepository
) : ViewModel() {

    private val date: LocalDate = LocalDate.parse(savedStateHandle.toRoute<DayWatchesRoute>().date)

    // Live, so a watch edited or removed elsewhere is reflected without reopening the screen.
    val uiState: StateFlow<DayWatchesUiState> = combine(
        watchedRepository.observeHistory(),
        tvProgressRepository.observeEpisodeWatches()
    ) { movies, episodes ->
        DayWatchesUiState(date = date, watches = watchesOn(date, movies, episodes), isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DayWatchesUiState(date = date))
}
