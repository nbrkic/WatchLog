package com.nemanja.watchlog.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.FranchiseRef
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.timeline
import com.nemanja.watchlog.domain.model.toMovie
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import com.nemanja.watchlog.ui.navigation.MovieDetailsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val movieRepository: MovieRepository,
    private val watchlistRepository: WatchlistRepository,
    private val favoriteRepository: FavoriteRepository,
    private val watchedRepository: WatchedRepository,
    private val peopleRepository: PeopleRepository
) : ViewModel() {

    private val movieId: Int = savedStateHandle.toRoute<MovieDetailsRoute>().movieId

    private val _uiState = MutableStateFlow(MovieDetailsUiState())

    val uiState: StateFlow<MovieDetailsUiState> = combine(
        _uiState,
        watchlistRepository.observeIsInWatchlist(movieId),
        favoriteRepository.observeIsFavorite(movieId),
        watchedRepository.observeEntriesForMovie(movieId),
        watchedRepository.observeHistory().map { history -> history.mapTo(HashSet()) { it.movie.id } }
    ) { state, inWatchlist, isFavorite, watches, watchedIds ->
        state.copy(isInWatchlist = inWatchlist, isFavorite = isFavorite, watches = watches, watchedMovieIds = watchedIds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MovieDetailsUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            movieRepository.getMovieDetails(movieId).fold(
                onSuccess = { details ->
                    _uiState.update { it.copy(isLoading = false, details = details) }
                    // No-op unless the user has kept this movie; refreshes credits that are missing or stale.
                    cacheCredits(details)
                    loadFranchise(details.franchise)
                },
                onFailure = { error -> _uiState.update { it.copy(isLoading = false, error = error.errorKind()) } }
            )
        }
    }

    /**
     * The rest of the film's franchise. It comes after the details are already on screen, and if it cannot be
     * fetched the section is simply left out: the film's own page never depends on it.
     */
    private fun loadFranchise(ref: FranchiseRef?) {
        if (ref == null) {
            _uiState.update { it.copy(franchise = null) }
            return
        }
        viewModelScope.launch {
            movieRepository.getFranchise(ref.id).onSuccess { franchise ->
                _uiState.update { it.copy(franchise = franchise.timeline(movieId)) }
            }
        }
    }

    fun toggleWatchlist() {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            if (uiState.value.isInWatchlist) {
                watchlistRepository.removeFromWatchlist(movieId)
            } else {
                watchlistRepository.addToWatchlist(details.toMovie())
                cacheCredits(details)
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
                cacheCredits(details)
            }
        }
    }

    /** Logs a watch (or rewatch); the movie also leaves the watchlist, if it was on it. */
    fun logWatch(draft: WatchEntryDraft) {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            watchedRepository.addWatchEntry(details.toMovie(), draft)
            cacheCredits(details)
            _uiState.update { it.copy(justMarkedWatched = true) }
        }
    }

    fun updateWatch(watchEntryId: Long, draft: WatchEntryDraft) {
        viewModelScope.launch { watchedRepository.updateWatchEntry(watchEntryId, draft) }
    }

    fun deleteWatch(watchEntryId: Long) {
        viewModelScope.launch { watchedRepository.deleteWatchEntry(watchEntryId) }
    }

    /** Directors and top-billed actors feed favorites, statistics and recommendations; only kept movies are stored. */
    private suspend fun cacheCredits(details: MovieDetails) {
        peopleRepository.saveCredits(details.id, details.directors, details.cast)
    }

    fun consumeMarkedWatchedEvent() {
        _uiState.update { it.copy(justMarkedWatched = false) }
    }
}
