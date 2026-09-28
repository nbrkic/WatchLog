package com.nemanja.watchlog.ui.details

import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.FranchiseTimeline
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.WatchedEntry

data class MovieDetailsUiState(
    val isLoading: Boolean = true,
    val details: MovieDetails? = null,
    val error: ErrorKind? = null,
    val isInWatchlist: Boolean = false,
    val isFavorite: Boolean = false,
    /** Every time the user has watched this movie, newest first. */
    val watches: List<WatchedEntry> = emptyList(),
    val justMarkedWatched: Boolean = false,
    /** The film's franchise in release order; null when it has none, has no other films, or could not be loaded. */
    val franchise: FranchiseTimeline? = null,
    /** Every movie the user has watched, so the franchise row can tick the ones already seen. */
    val watchedMovieIds: Set<Int> = emptySet()
)
