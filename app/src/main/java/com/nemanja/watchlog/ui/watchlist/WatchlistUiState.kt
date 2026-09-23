package com.nemanja.watchlog.ui.watchlist

import com.nemanja.watchlog.domain.model.WatchlistItem

enum class WatchlistSortOrder {
    DATE_ADDED,
    RELEASE_DATE,
    RATING
}

data class WatchlistUiState(
    val items: List<WatchlistItem> = emptyList(),
    val availableGenres: List<Pair<Int, String>> = emptyList(),
    val selectedGenreId: Int? = null,
    val sortOrder: WatchlistSortOrder = WatchlistSortOrder.DATE_ADDED,
    val isLoading: Boolean = true
)
