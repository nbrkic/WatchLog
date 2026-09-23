package com.nemanja.watchlog.ui.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.domain.recommendation.RecommendationsResult
import com.nemanja.watchlog.domain.usecase.GetRecommendationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface RecommendationsUiState {
    data object Loading : RecommendationsUiState
    data object NoData : RecommendationsUiState
    data class Content(val items: List<Recommendation>) : RecommendationsUiState
    data class Failed(val kind: ErrorKind) : RecommendationsUiState
}

@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val getRecommendations: GetRecommendationsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecommendationsUiState>(RecommendationsUiState.Loading)
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = RecommendationsUiState.Loading
            _uiState.value = getRecommendations(forceRefresh).fold(
                onSuccess = { result ->
                    when (result) {
                        RecommendationsResult.NotEnoughData -> RecommendationsUiState.NoData
                        is RecommendationsResult.Ready -> RecommendationsUiState.Content(result.items)
                    }
                },
                onFailure = { RecommendationsUiState.Failed(it.errorKind()) }
            )
        }
    }
}
