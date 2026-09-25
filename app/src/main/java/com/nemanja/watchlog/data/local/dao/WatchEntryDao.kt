package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchEntryDao {
    @Insert
    suspend fun insert(entry: WatchEntryEntity): Long

    @Delete
    suspend fun delete(entry: WatchEntryEntity)

    @Query("DELETE FROM watch_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    @Query("SELECT * FROM watch_entries ORDER BY watchedAt DESC")
    fun observeAllWithDetails(): Flow<List<WatchEntryWithDetails>>

    @Query("SELECT * FROM watch_entries WHERE movieId = :movieId ORDER BY watchedAt DESC")
    fun observeForMovie(movieId: Int): Flow<List<WatchEntryEntity>>

    @Transaction
    @Query("SELECT * FROM watch_entries WHERE movieId = :movieId ORDER BY watchedAt DESC")
    fun observeWithDetailsForMovie(movieId: Int): Flow<List<WatchEntryWithDetails>>

    @Query("UPDATE watch_entries SET watchedAt = :watchedAt, notes = :notes, isLegacy = :isLegacy WHERE id = :id")
    suspend fun updateWhenAndNotes(id: Long, watchedAt: Long, notes: String?, isLegacy: Boolean)

    @Query("SELECT COUNT(*) FROM watch_entries WHERE movieId = :movieId")
    suspend fun countForMovie(movieId: Int): Int

    @Query("SELECT * FROM watch_entries WHERE id = :id")
    suspend fun getById(id: Long): WatchEntryEntity?
}

data class WatchEntryWithDetails(
    @Embedded val entry: WatchEntryEntity,
    @Relation(parentColumn = "movieId", entityColumn = "tmdbId") val movie: MovieEntity,
    @Relation(parentColumn = "id", entityColumn = "watchEntryId") val rating: RatingEntity?,
    @Relation(parentColumn = "id", entityColumn = "watchEntryId") val review: ReviewEntity?,
    @Relation(parentColumn = "id", entityColumn = "watchEntryId") val session: WatchSessionEntity?
)
