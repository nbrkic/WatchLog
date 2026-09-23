package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.Movie
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    fun observeFavorites(): Flow<List<FavoriteItem>>
    fun observeIsFavorite(movieId: Int): Flow<Boolean>
    suspend fun addFavorite(movie: Movie)
    suspend fun removeFavorite(movieId: Int)
}
