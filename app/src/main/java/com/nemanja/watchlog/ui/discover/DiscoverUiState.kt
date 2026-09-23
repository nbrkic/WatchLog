package com.nemanja.watchlog.ui.discover

import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Genre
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
    val nowPlaying: List<Movie> = emptyList(),
    val upcoming: List<Movie> = emptyList(),
    val topRated: List<Movie> = emptyList(),
    val isBrowseLoading: Boolean = true,
    val genres: List<Genre> = emptyList(),
    val filters: DiscoverFilters = DiscoverFilters(),
    val filteredResults: List<Movie> = emptyList(),
    val isFiltering: Boolean = false,
    val isFilteringMore: Boolean = false,
    val filterError: String? = null,
    val filterPage: Int = 1,
    val filterTotalPages: Int = 1
) {
    val isSearchActive: Boolean get() = query.isNotBlank()

    /** A text query always wins — TMDB's search endpoint can't be combined with discover filters. */
    val isFilterActive: Boolean get() = !isSearchActive && filters.isActive
}
