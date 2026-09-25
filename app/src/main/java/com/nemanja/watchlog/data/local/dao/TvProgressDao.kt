package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.TvEpisodeWatchEntity
import com.nemanja.watchlog.data.local.entity.TvShowNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TvProgressDao {
    /** Marking an episode that is already marked keeps its original date. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(watches: List<TvEpisodeWatchEntity>)

    /** Replaces the row, for changing the date an already watched episode was watched on. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(watch: TvEpisodeWatchEntity)

    @Query("DELETE FROM tv_episode_watches WHERE showId = :showId AND seasonNumber = :season AND episodeNumber = :episode")
    suspend fun delete(showId: Int, season: Int, episode: Int)

    @Query("SELECT * FROM tv_episode_watches WHERE showId = :showId")
    fun observeForShow(showId: Int): Flow<List<TvEpisodeWatchEntity>>

    @Query("SELECT * FROM tv_episode_watches")
    fun observeAll(): Flow<List<TvEpisodeWatchEntity>>

    /** Only episodes with a date: a legacy watch has none, and must not count toward a streak. */
    @Query("SELECT watchedAt FROM tv_episode_watches WHERE isLegacy = 0")
    fun observeWatchTimes(): Flow<List<Long>>
}

@Dao
interface TvShowNoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: TvShowNoteEntity)

    @Query("DELETE FROM tv_show_notes WHERE showId = :showId")
    suspend fun delete(showId: Int)

    @Query("SELECT * FROM tv_show_notes WHERE showId = :showId")
    fun observe(showId: Int): Flow<TvShowNoteEntity?>

    @Query("SELECT * FROM tv_show_notes")
    fun observeAll(): Flow<List<TvShowNoteEntity>>
}
