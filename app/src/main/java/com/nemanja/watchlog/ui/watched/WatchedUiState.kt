package com.nemanja.watchlog.ui.watched

import com.nemanja.watchlog.domain.model.WatchedEntry

enum class WatchedSortOrder {
    NEWEST,
    OLDEST
}

data class WatchedUiState(
    val items: List<WatchedEntry> = emptyList(),
    val rewatchCounts: Map<Int, Int> = emptyMap(),
    val searchQuery: String = "",
    val sortOrder: WatchedSortOrder = WatchedSortOrder.NEWEST,
    val availableGenres: List<Pair<Int, String>> = emptyList(),
    val selectedGenreId: Int? = null,
    val availableYears: List<String> = emptyList(),
    val selectedYear: String? = null,
    val minRating: Int? = null,
    val isLoading: Boolean = true
)
