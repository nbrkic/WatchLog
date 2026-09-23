package com.nemanja.watchlog.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.toMovie
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import com.nemanja.watchlog.ui.navigation.MovieDetailsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val movieRepository: MovieRepository,
    private val watchlistRepository: WatchlistRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {

    private val movieId: Int = savedStateHandle.toRoute<MovieDetailsRoute>().movieId

    private val _uiState = MutableStateFlow(MovieDetailsUiState())

    val uiState: StateFlow<MovieDetailsUiState> = combine(
        _uiState,
        watchlistRepository.observeIsInWatchlist(movieId),
        favoriteRepository.observeIsFavorite(movieId)
    ) { state, inWatchlist, isFavorite ->
        state.copy(isInWatchlist = inWatchlist, isFavorite = isFavorite)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MovieDetailsUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            movieRepository.getMovieDetails(movieId).fold(
                onSuccess = { details -> _uiState.update { it.copy(isLoading = false, details = details) } },
                onFailure = { error -> _uiState.update { it.copy(isLoading = false, error = error.message) } }
            )
        }
    }

    fun toggleWatchlist() {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            if (uiState.value.isInWatchlist) {
                watchlistRepository.removeFromWatchlist(movieId)
            } else {
                watchlistRepository.addToWatchlist(details.toMovie())
            }
        }
    }

    fun toggleFavorite() {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            if (uiState.value.isFavorite) {
                favoriteRepository.removeFavorite(movieId)
            } else {
                favoriteRepository.addFavorite(details.toMovie())
            }
        }
    }

    fun markAsWatched() {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            watchlistRepository.markAsWatched(details.toMovie())
            _uiState.update { it.copy(justMarkedWatched = true) }
        }
    }

    fun consumeMarkedWatchedEvent() {
        _uiState.update { it.copy(justMarkedWatched = false) }
    }
}
