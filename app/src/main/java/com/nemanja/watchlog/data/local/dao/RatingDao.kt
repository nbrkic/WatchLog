package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.RatingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RatingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rating: RatingEntity)

    @Query("SELECT * FROM ratings WHERE watchEntryId = :watchEntryId")
    fun observeForWatchEntry(watchEntryId: Long): Flow<RatingEntity?>

    @Query("SELECT * FROM ratings")
    fun observeAll(): Flow<List<RatingEntity>>

    @Query("DELETE FROM ratings WHERE watchEntryId = :watchEntryId")
    suspend fun deleteForWatchEntry(watchEntryId: Long)
}
