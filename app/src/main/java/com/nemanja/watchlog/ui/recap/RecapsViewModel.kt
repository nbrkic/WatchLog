package com.nemanja.watchlog.ui.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.data.recap.RecapPreferences
import com.nemanja.watchlog.domain.usecase.ObserveRecapSourceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

/** One month in the list of recaps, with just enough of it to decide whether to open it. */
data class RecapListItem(
    val month: YearMonth,
    val movieWatches: Int,
    val episodeCount: Int,
    val totalMinutes: Int,
    /** The month that is still going: its recap is a preview until the month ends. */
    val isCurrent: Boolean,
    /** A finished month that has not been opened yet. */
    val isNew: Boolean
)

data class RecapsUiState(
    val items: List<RecapListItem> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val isLoading: Boolean = true
)

@HiltViewModel
class RecapsViewModel @Inject constructor(
    observeSource: ObserveRecapSourceUseCase,
    private val preferences: RecapPreferences
) : ViewModel() {

    val uiState: StateFlow<RecapsUiState> = combine(
        observeSource(),
        preferences.lastSeen,
        preferences.notificationsEnabled
    ) { source, lastSeen, notifications ->
        RecapsUiState(
            items = source.months().map { month ->
                val recap = source.recap(month)
                val isCurrent = month == source.currentMonth
                RecapListItem(
                    month = month,
                    movieWatches = recap.movieWatches,
                    episodeCount = recap.episodeCount,
                    totalMinutes = recap.totalMinutes,
                    isCurrent = isCurrent,
                    isNew = !isCurrent && (lastSeen == null || month.isAfter(lastSeen))
                )
            },
            notificationsEnabled = notifications,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecapsUiState())
}
