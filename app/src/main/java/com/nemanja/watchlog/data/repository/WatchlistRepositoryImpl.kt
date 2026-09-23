package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.dao.WatchEntryDao
import com.nemanja.watchlog.data.local.dao.WatchlistDao
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity
import com.nemanja.watchlog.data.local.toDomain
import com.nemanja.watchlog.data.local.toEntity
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchlistItem
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WatchlistRepositoryImpl @Inject constructor(
    private val database: WatchLogDatabase,
    private val watchlistDao: WatchlistDao,
    private val movieDao: MovieDao,
    private val watchEntryDao: WatchEntryDao
) : WatchlistRepository {

    override fun observeWatchlist(): Flow<List<WatchlistItem>> =
        watchlistDao.observeAllWithMovies().map { entries ->
            entries.map { WatchlistItem(movie = it.movie.toDomain(), addedAt = it.entry.addedAt) }
        }

    override fun observeIsInWatchlist(movieId: Int): Flow<Boolean> =
        watchlistDao.observeIsInWatchlist(movieId)

    override suspend fun addToWatchlist(movie: Movie) {
        movieDao.upsert(movie.toEntity())
        watchlistDao.insert(WatchlistEntryEntity(movieId = movie.id, addedAt = System.currentTimeMillis()))
    }

    override suspend fun removeFromWatchlist(movieId: Int) {
        watchlistDao.deleteByMovieId(movieId)
    }

    override suspend fun markAsWatched(movie: Movie) {
        database.withTransaction {
            movieDao.upsert(movie.toEntity())
            val now = System.currentTimeMillis()
            watchEntryDao.insert(WatchEntryEntity(movieId = movie.id, watchedAt = now, createdAt = now))
            watchlistDao.deleteByMovieId(movie.id)
        }
    }
}
