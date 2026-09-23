package com.nemanja.watchlog.ui.details

import com.nemanja.watchlog.domain.model.ErrorKind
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
    val justMarkedWatched: Boolean = false
)
