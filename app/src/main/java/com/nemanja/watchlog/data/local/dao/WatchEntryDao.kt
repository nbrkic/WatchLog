package com.nemanja.watchlog.data.local.dao

import androidx.room.Delete
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchEntryDao {
    @Insert
    suspend fun insert(entry: WatchEntryEntity): Long

    @Delete
    suspend fun delete(entry: WatchEntryEntity)

    @Query("SELECT * FROM watch_entries ORDER BY watchedAt DESC")
    fun observeAll(): Flow<List<WatchEntryEntity>>

    @Query("SELECT * FROM watch_entries WHERE movieId = :movieId ORDER BY watchedAt DESC")
    fun observeForMovie(movieId: Int): Flow<List<WatchEntryEntity>>

    @Query("SELECT COUNT(*) FROM watch_entries WHERE movieId = :movieId")
    suspend fun countForMovie(movieId: Int): Int

    @Query("SELECT * FROM watch_entries WHERE id = :id")
    suspend fun getById(id: Long): WatchEntryEntity?
}
