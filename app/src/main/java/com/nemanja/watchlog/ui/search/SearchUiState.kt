package com.nemanja.watchlog.ui.search

import com.nemanja.watchlog.domain.model.Movie

data class SearchUiState(
    val query: String = "",
    val results: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val totalPages: Int = 1
)
