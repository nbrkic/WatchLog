package com.nemanja.watchlog.ui.home

import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.StreakLevel
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.WatchlistItem

data class HomeUiState(
    val recentlyWatched: List<WatchedEntry> = emptyList(),
    val watchlistPreview: List<WatchlistItem> = emptyList(),
    val recommendations: List<Movie> = emptyList(),
    val trending: List<Movie> = emptyList(),
    val popular: List<Movie> = emptyList(),
    val totalWatched: Int = 0,
    /** Set when the public TMDB rows could not be loaded at all. */
    val browseError: ErrorKind? = null,
    val averageRating: Double? = null,
    /** Consecutive days with a watched movie, and the level that earns. */
    val streakDays: Int = 0,
    val streakLevel: StreakLevel? = null,
    val isLoading: Boolean = true
) {
    val isNewUser: Boolean get() = totalWatched == 0
}
