package com.nemanja.watchlog.ui.discover

import com.nemanja.watchlog.domain.model.Movie

data class DiscoverUiState(
    val query: String = "",
    val results: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val totalPages: Int = 1,
    val trending: List<Movie> = emptyList(),
    val popular: List<Movie> = emptyList(),
    val upcoming: List<Movie> = emptyList(),
    val isBrowseLoading: Boolean = true
) {
    val isSearchActive: Boolean get() = query.isNotBlank()
}
