package com.nemanja.watchlog.ui.details

import com.nemanja.watchlog.domain.model.MovieDetails

data class MovieDetailsUiState(
    val isLoading: Boolean = true,
    val details: MovieDetails? = null,
    val error: String? = null,
    val isInWatchlist: Boolean = false,
    val isFavorite: Boolean = false,
    val justMarkedWatched: Boolean = false
)
