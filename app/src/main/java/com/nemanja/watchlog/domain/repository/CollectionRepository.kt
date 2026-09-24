package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.Collection
import com.nemanja.watchlog.domain.model.CollectionWithMovies
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.TvShow
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    fun observeCollections(): Flow<List<Collection>>
    fun observeCollection(collectionId: Long): Flow<CollectionWithMovies?>

    suspend fun createCollection(name: String, description: String?): Long
    suspend fun renameCollection(collectionId: Long, name: String, description: String?)
    suspend fun deleteCollection(collectionId: Long)

    suspend fun addMovieToCollection(collectionId: Long, movie: Movie)
    suspend fun removeMovieFromCollection(collectionId: Long, movieId: Int)

    suspend fun addShowToCollection(collectionId: Long, show: TvShow)
    suspend fun removeShowFromCollection(collectionId: Long, showId: Int)
}
