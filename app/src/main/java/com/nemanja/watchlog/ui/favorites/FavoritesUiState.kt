package com.nemanja.watchlog.ui.favorites

import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.PersonCount

data class FavoritesUiState(
    val items: List<FavoriteItem> = emptyList(),
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val topDirectors: List<PersonCount> = emptyList(),
    val topActors: List<PersonCount> = emptyList(),
    val isLoading: Boolean = true
)
