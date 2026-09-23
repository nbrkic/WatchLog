package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.local.dao.FavoriteDao
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.toDomain
import com.nemanja.watchlog.data.local.toEntity
import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class FavoriteRepositoryImpl @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val movieDao: MovieDao
) : FavoriteRepository {

    override fun observeFavorites(): Flow<List<FavoriteItem>> =
        favoriteDao.observeAllWithMovies().map { entries ->
            entries.map { FavoriteItem(movie = it.movie.toDomain(), addedAt = it.entry.addedAt) }
        }

    override fun observeIsFavorite(movieId: Int): Flow<Boolean> =
        favoriteDao.observeIsFavorite(movieId)

    override suspend fun addFavorite(movie: Movie) {
        movieDao.upsert(movie.toEntity())
        favoriteDao.insert(FavoriteEntity(movieId = movie.id, addedAt = System.currentTimeMillis()))
    }

    override suspend fun removeFavorite(movieId: Int) {
        favoriteDao.deleteByMovieId(movieId)
    }
}
