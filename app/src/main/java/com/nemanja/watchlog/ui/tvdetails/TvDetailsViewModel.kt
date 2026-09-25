package com.nemanja.watchlog.ui.tvdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.toShow
import com.nemanja.watchlog.domain.repository.TvFavoriteRepository
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import com.nemanja.watchlog.ui.navigation.TvDetailsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TvDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tvRepository: TvRepository,
    private val watchlistRepository: TvWatchlistRepository,
    private val favoriteRepository: TvFavoriteRepository,
    private val progressRepository: TvProgressRepository
) : ViewModel() {

    private val showId: Int = savedStateHandle.toRoute<TvDetailsRoute>().showId

    private val _uiState = MutableStateFlow(TvDetailsUiState())

    val uiState: StateFlow<TvDetailsUiState> = combine(
        _uiState,
        watchlistRepository.observeIsInWatchlist(showId),
        favoriteRepository.observeIsFavorite(showId),
        progressRepository.observeWatchedEpisodes(showId),
        progressRepository.observeNote(showId)
    ) { state, inWatchlist, isFavorite, watches, note ->
        state.copy(
            isInWatchlist = inWatchlist,
            isFavorite = isFavorite,
            watchedAt = watches.dated,
            legacyWatched = watches.legacy,
            note = note
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TvDetailsUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            tvRepository.getShowDetails(showId).fold(
                onSuccess = { details ->
                    _uiState.update { it.copy(isLoading = false, details = details) }
                    // No-op unless the user keeps this show; brings a kept show's season structure up to date.
                    progressRepository.refreshCache(details)
                },
                onFailure = { error -> _uiState.update { it.copy(isLoading = false, error = error.errorKind()) } }
            )
        }
    }

    /** Fetches a season's episodes the first time it is opened; asking again for a loaded or loading one is a no-op. */
    fun loadSeason(seasonNumber: Int, force: Boolean = false) {
        val current = _uiState.value.seasons[seasonNumber]
        if (!force && current != null && (current.isLoading || current.error == null)) return
        _uiState.update { it.copy(seasons = it.seasons + (seasonNumber to SeasonEpisodes(isLoading = true))) }
        viewModelScope.launch {
            tvRepository.getSeason(showId, seasonNumber).fold(
                onSuccess = { episodes ->
                    _uiState.update { it.copy(seasons = it.seasons + (seasonNumber to SeasonEpisodes(episodes = episodes))) }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(seasons = it.seasons + (seasonNumber to SeasonEpisodes(error = error.errorKind()))) }
                }
            )
        }
    }

    fun toggleWatchlist() {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            if (uiState.value.isInWatchlist) watchlistRepository.removeFromWatchlist(showId)
            else watchlistRepository.addToWatchlist(details.toShow())
        }
    }

    fun toggleFavorite() {
        val details = _uiState.value.details ?: return
        viewModelScope.launch {
            if (uiState.value.isFavorite) favoriteRepository.removeFavorite(showId)
            else favoriteRepository.addFavorite(details.toShow())
        }
    }

    /** Only episodes that have aired can be watched; anything else is ignored. */
    fun toggleEpisode(episode: EpisodeRef) {
        val state = uiState.value
        val details = state.details ?: return
        if (episode !in details.structure.airedEpisodes) return
        viewModelScope.launch {
            progressRepository.setEpisodesWatched(details, listOf(episode), watched = episode !in state.watched)
        }
    }

    /** Marks an aired episode as watched on [date], or moves the date of one that already is. */
    fun setEpisodeDate(episode: EpisodeRef, date: LocalDate) {
        val state = uiState.value
        val details = state.details ?: return
        if (episode !in details.structure.airedEpisodes) return
        // Keeps the original time of day when the date did not change, and picks "now" or noon otherwise.
        val watchedAt = WatchEntryDraft(watchedOn = date).watchedAt(original = state.watchedAt[episode])
        viewModelScope.launch { progressRepository.setEpisodeWatchedAt(details, episode, watchedAt) }
    }

    /**
     * Marks every aired episode of the season, or - when they all are already - clears the season. With [legacy]
     * the episodes are marked as watched a while ago, with no date.
     */
    fun toggleSeason(seasonNumber: Int, legacy: Boolean = false) {
        val state = uiState.value
        val details = state.details ?: return
        val aired = details.structure.airedIn(seasonNumber)
        if (aired.isEmpty()) return
        val allWatched = aired.all { it in state.watched }
        viewModelScope.launch { progressRepository.setEpisodesWatched(details, aired, watched = !allWatched, legacy = legacy) }
    }

    /** Catching up: everything that has aired up to and including [episode], across seasons. */
    fun markUpTo(episode: EpisodeRef, legacy: Boolean = false) {
        val state = uiState.value
        val details = state.details ?: return
        val toMark = details.structure.airedEpisodes.filter { it <= episode && it !in state.watched }
        viewModelScope.launch { progressRepository.setEpisodesWatched(details, toMark, watched = true, legacy = legacy) }
    }

    fun markNext() {
        val next = uiState.value.progress?.next ?: return
        toggleEpisode(next)
    }

    fun saveNote(rating: Double?, review: String?) {
        val details = _uiState.value.details ?: return
        viewModelScope.launch { progressRepository.saveNote(details, rating, review) }
    }
}
