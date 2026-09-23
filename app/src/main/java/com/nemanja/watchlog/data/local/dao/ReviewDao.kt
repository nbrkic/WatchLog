package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: ReviewEntity)

    @Query("SELECT * FROM reviews WHERE watchEntryId = :watchEntryId")
    fun observeForWatchEntry(watchEntryId: Long): Flow<ReviewEntity?>

    @Query("DELETE FROM reviews WHERE watchEntryId = :watchEntryId")
    suspend fun deleteForWatchEntry(watchEntryId: Long)
}
