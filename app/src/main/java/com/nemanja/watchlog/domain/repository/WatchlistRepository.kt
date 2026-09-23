package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchlistItem
import kotlinx.coroutines.flow.Flow

interface WatchlistRepository {
    fun observeWatchlist(): Flow<List<WatchlistItem>>
    fun observeIsInWatchlist(movieId: Int): Flow<Boolean>
    suspend fun addToWatchlist(movie: Movie)
    suspend fun removeFromWatchlist(movieId: Int)
}
