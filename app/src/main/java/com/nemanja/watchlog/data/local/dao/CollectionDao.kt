package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {
    @Insert
    suspend fun insert(collection: CollectionEntity): Long

    @Update
    suspend fun update(collection: CollectionEntity)

    @Delete
    suspend fun delete(collection: CollectionEntity)

    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMovie(entry: CollectionMovieEntity)

    @Query("DELETE FROM collection_movies WHERE collectionId = :collectionId AND movieId = :movieId")
    suspend fun removeMovie(collectionId: Long, movieId: Int)

    @Query("SELECT * FROM collection_movies WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    fun observeMoviesForCollection(collectionId: Long): Flow<List<CollectionMovieEntity>>

    @Query("SELECT COUNT(*) FROM collection_movies WHERE collectionId = :collectionId")
    fun observeMovieCount(collectionId: Long): Flow<Int>
}
