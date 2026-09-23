package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity

@Dao
interface WatchSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: WatchSessionEntity)

    @Query("SELECT * FROM watch_sessions WHERE watchEntryId = :watchEntryId")
    suspend fun getForWatchEntry(watchEntryId: Long): WatchSessionEntity?

    @Query("SELECT * FROM watch_sessions")
    suspend fun getAll(): List<WatchSessionEntity>

    @Query("DELETE FROM watch_sessions WHERE watchEntryId = :watchEntryId")
    suspend fun deleteForWatchEntry(watchEntryId: Long)
}
