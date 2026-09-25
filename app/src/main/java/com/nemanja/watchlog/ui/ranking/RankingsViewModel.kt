package com.nemanja.watchlog.ui.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.Ranking
import com.nemanja.watchlog.domain.model.RankingKind
import com.nemanja.watchlog.domain.repository.RankingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RankingsUiState(
    val rankings: List<Ranking> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class RankingsViewModel @Inject constructor(
    private val repository: RankingRepository
) : ViewModel() {

    val uiState: StateFlow<RankingsUiState> = repository.observeRankings()
        .map { RankingsUiState(rankings = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RankingsUiState())

    /** Makes the ranking and hands back its id, so the screen can open it. */
    fun create(name: String, description: String?, size: Int, kind: RankingKind, onCreated: (Long) -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch { onCreated(repository.createRanking(name, description, size, kind)) }
    }
}
