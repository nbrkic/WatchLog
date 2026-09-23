package com.nemanja.watchlog.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.data.remote.NetworkStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ConnectivityViewModel @Inject constructor(networkStatus: NetworkStatus) : ViewModel() {
    val isOnline: StateFlow<Boolean> = networkStatus.observeOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkStatus.isOnline())
}
