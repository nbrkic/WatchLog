package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: WatchlistEntryEntity)

    @Query("DELETE FROM watchlist_entries WHERE movieId = :movieId")
    suspend fun deleteByMovieId(movieId: Int)

    @Transaction
    @Query("SELECT * FROM watchlist_entries ORDER BY addedAt DESC")
    fun observeAllWithMovies(): Flow<List<WatchlistEntryWithMovie>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist_entries WHERE movieId = :movieId)")
    fun observeIsInWatchlist(movieId: Int): Flow<Boolean>
}

data class WatchlistEntryWithMovie(
    @Embedded val entry: WatchlistEntryEntity,
    @Relation(parentColumn = "movieId", entityColumn = "tmdbId") val movie: MovieEntity
)
