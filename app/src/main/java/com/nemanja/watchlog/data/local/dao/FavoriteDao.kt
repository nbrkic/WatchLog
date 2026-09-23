package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE movieId = :movieId")
    suspend fun deleteByMovieId(movieId: Int)

    @Transaction
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAllWithMovies(): Flow<List<FavoriteEntryWithMovie>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE movieId = :movieId)")
    fun observeIsFavorite(movieId: Int): Flow<Boolean>
}

data class FavoriteEntryWithMovie(
    @Embedded val entry: FavoriteEntity,
    @Relation(parentColumn = "movieId", entityColumn = "tmdbId") val movie: MovieEntity
)
