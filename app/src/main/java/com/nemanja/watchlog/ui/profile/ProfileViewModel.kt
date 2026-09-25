package com.nemanja.watchlog.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.data.recap.RecapPreferences
import com.nemanja.watchlog.domain.model.hasNewRecap
import com.nemanja.watchlog.domain.usecase.ObserveRecapSourceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeSource: ObserveRecapSourceUseCase,
    preferences: RecapPreferences
) : ViewModel() {

    /** A finished month whose recap has not been opened yet: puts a dot on the Recaps button. */
    val hasNewRecap: StateFlow<Boolean> = combine(observeSource(), preferences.lastSeen) { source, lastSeen ->
        hasNewRecap(source.months(), source.currentMonth, lastSeen)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
}
