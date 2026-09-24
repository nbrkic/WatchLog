package com.nemanja.watchlog.ui.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.recommendation.RecommendationsResult
import com.nemanja.watchlog.domain.usecase.GetShowRecommendationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The Shows side of the Recommendations screen; the state type is the same as for movies. */
@HiltViewModel
class ShowRecommendationsViewModel @Inject constructor(
    private val getRecommendations: GetShowRecommendationsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecommendationsUiState>(RecommendationsUiState.Loading)
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    private var started = false

    /**
     * The screen holds both sides at once, but the network calls of the Shows side should only happen once
     * someone looks at it: called when the Shows switch is first selected.
     */
    fun start() {
        if (started) return
        started = true
        load()
    }

    fun load(forceRefresh: Boolean = false) {
        started = true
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
