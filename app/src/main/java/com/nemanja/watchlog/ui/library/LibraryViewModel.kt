package com.nemanja.watchlog.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.repository.CollectionRepository
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.TvFavoriteRepository
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class LibraryUiState(
    val watchedCount: Int = 0,
    val favoritesCount: Int = 0,
    val collectionsCount: Int = 0,
    val showsWatchedCount: Int = 0,
    val showsFavoritesCount: Int = 0
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    watchedRepository: WatchedRepository,
    favoriteRepository: FavoriteRepository,
    collectionRepository: CollectionRepository,
    tvProgressRepository: TvProgressRepository,
    tvFavoriteRepository: TvFavoriteRepository
) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        watchedRepository.observeHistory().map { it.size },
        favoriteRepository.observeFavorites().map { it.size },
        collectionRepository.observeCollections().map { it.size },
        tvProgressRepository.observeLibrary().map { it.size },
        tvFavoriteRepository.observeFavorites().map { it.size }
    ) { watched, favorites, collections, showsWatched, showsFavorites ->
        LibraryUiState(
            watchedCount = watched,
            favoritesCount = favorites,
            collectionsCount = collections,
            showsWatchedCount = showsWatched,
            showsFavoritesCount = showsFavorites
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())
}
