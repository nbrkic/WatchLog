package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: WatchlistEntryEntity)

    @Query("DELETE FROM watchlist_entries WHERE movieId = :movieId")
    suspend fun deleteByMovieId(movieId: Int)

    @Query("SELECT * FROM watchlist_entries ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WatchlistEntryEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist_entries WHERE movieId = :movieId)")
    fun observeIsInWatchlist(movieId: Int): Flow<Boolean>
}
