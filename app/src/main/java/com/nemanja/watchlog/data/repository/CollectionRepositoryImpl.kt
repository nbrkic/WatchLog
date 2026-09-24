package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.local.dao.CollectionDao
import com.nemanja.watchlog.data.local.dao.CollectionWithCount
import com.nemanja.watchlog.data.local.dao.CollectionWithMoviesEntity
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.dao.TvShowDao
import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.CollectionShowEntity
import com.nemanja.watchlog.data.local.toDomain
import com.nemanja.watchlog.data.local.toEntity
import com.nemanja.watchlog.domain.model.Collection
import com.nemanja.watchlog.domain.model.CollectionWithMovies
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CollectionRepositoryImpl @Inject constructor(
    private val collectionDao: CollectionDao,
    private val movieDao: MovieDao,
    private val showDao: TvShowDao
) : CollectionRepository {

    override fun observeCollections(): Flow<List<Collection>> =
        collectionDao.observeAllWithCount().map { list -> list.map { it.toDomain() } }

    override fun observeCollection(collectionId: Long): Flow<CollectionWithMovies?> =
        collectionDao.observeCollectionWithMovies(collectionId).map { it?.toDomain() }

    override suspend fun createCollection(name: String, description: String?): Long =
        collectionDao.insert(
            CollectionEntity(name = name, description = description, createdAt = System.currentTimeMillis())
        )

    override suspend fun renameCollection(collectionId: Long, name: String, description: String?) {
        collectionDao.rename(collectionId, name, description)
    }

    override suspend fun deleteCollection(collectionId: Long) {
        collectionDao.deleteById(collectionId)
    }

    override suspend fun addMovieToCollection(collectionId: Long, movie: Movie) {
        movieDao.upsert(movie.toEntity())
        collectionDao.addMovie(
            CollectionMovieEntity(collectionId = collectionId, movieId = movie.id, addedAt = System.currentTimeMillis())
        )
    }

    override suspend fun removeMovieFromCollection(collectionId: Long, movieId: Int) {
        collectionDao.removeMovie(collectionId, movieId)
    }

    override suspend fun addShowToCollection(collectionId: Long, show: TvShow) {
        showDao.upsert(show.toEntity())
        collectionDao.addShow(
            CollectionShowEntity(collectionId = collectionId, showId = show.id, addedAt = System.currentTimeMillis())
        )
    }

    override suspend fun removeShowFromCollection(collectionId: Long, showId: Int) {
        collectionDao.removeShow(collectionId, showId)
    }
}

private fun CollectionWithCount.toDomain(): Collection = Collection(
    id = collection.id,
    name = collection.name,
    description = collection.description,
    createdAt = collection.createdAt,
    movieCount = movieCount,
    showCount = showCount
)

private fun CollectionWithMoviesEntity.toDomain(): CollectionWithMovies = CollectionWithMovies(
    collection = Collection(
        id = collection.id,
        name = collection.name,
        description = collection.description,
        createdAt = collection.createdAt,
        movieCount = movies.size,
        showCount = shows.size
    ),
    movies = movies.map { it.toDomain() },
    shows = shows.map { it.toDomain() }
)
