package com.nemanja.watchlog.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.repository.CollectionRepository
import com.nemanja.watchlog.domain.repository.FavoriteRepository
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
    val collectionsCount: Int = 0
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    watchedRepository: WatchedRepository,
    favoriteRepository: FavoriteRepository,
    collectionRepository: CollectionRepository
) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        watchedRepository.observeHistory().map { it.size },
        favoriteRepository.observeFavorites().map { it.size },
        collectionRepository.observeCollections().map { it.size }
    ) { watched, favorites, collections ->
        LibraryUiState(watchedCount = watched, favoritesCount = favorites, collectionsCount = collections)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())
}
