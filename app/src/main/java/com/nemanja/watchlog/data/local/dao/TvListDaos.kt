package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.nemanja.watchlog.data.local.entity.TvFavoriteEntity
import com.nemanja.watchlog.data.local.entity.TvShowEntity
import com.nemanja.watchlog.data.local.entity.TvWatchlistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TvWatchlistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: TvWatchlistEntity)

    @Query("DELETE FROM tv_watchlist WHERE showId = :showId")
    suspend fun deleteByShowId(showId: Int)

    @Transaction
    @Query("SELECT * FROM tv_watchlist ORDER BY addedAt DESC")
    fun observeAllWithShows(): Flow<List<TvWatchlistEntryWithShow>>

    @Query("SELECT EXISTS(SELECT 1 FROM tv_watchlist WHERE showId = :showId)")
    fun observeIsInWatchlist(showId: Int): Flow<Boolean>
}

data class TvWatchlistEntryWithShow(
    @Embedded val entry: TvWatchlistEntity,
    @Relation(parentColumn = "showId", entityColumn = "tmdbId") val show: TvShowEntity
)

@Dao
interface TvFavoriteDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: TvFavoriteEntity)

    @Query("DELETE FROM tv_favorites WHERE showId = :showId")
    suspend fun deleteByShowId(showId: Int)

    @Transaction
    @Query("SELECT * FROM tv_favorites ORDER BY addedAt DESC")
    fun observeAllWithShows(): Flow<List<TvFavoriteEntryWithShow>>

    @Query("SELECT EXISTS(SELECT 1 FROM tv_favorites WHERE showId = :showId)")
    fun observeIsFavorite(showId: Int): Flow<Boolean>
}

data class TvFavoriteEntryWithShow(
    @Embedded val entry: TvFavoriteEntity,
    @Relation(parentColumn = "showId", entityColumn = "tmdbId") val show: TvShowEntity
)
