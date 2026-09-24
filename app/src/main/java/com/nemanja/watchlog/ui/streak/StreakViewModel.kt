package com.nemanja.watchlog.ui.streak

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.StreakState
import com.nemanja.watchlog.domain.usecase.ObserveStreakUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StreakViewModel @Inject constructor(
    observeStreak: ObserveStreakUseCase
) : ViewModel() {
    /** Null only for the instant before the first value arrives. */
    val state: StateFlow<StreakState?> = observeStreak()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}
