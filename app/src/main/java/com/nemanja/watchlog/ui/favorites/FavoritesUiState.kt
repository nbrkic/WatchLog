package com.nemanja.watchlog.ui.favorites

import com.nemanja.watchlog.domain.model.FavoriteItem

data class FavoritesUiState(
    val items: List<FavoriteItem> = emptyList(),
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val isLoading: Boolean = true
)
