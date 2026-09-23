package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.MoviePersonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PeopleDao {
    @Query("SELECT * FROM movie_people")
    fun observeAll(): Flow<List<MoviePersonEntity>>

    @Query("SELECT * FROM movie_people")
    suspend fun getAll(): List<MoviePersonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<MoviePersonEntity>)

    @Query("DELETE FROM movie_people WHERE movieId = :movieId")
    suspend fun deleteForMovie(movieId: Int)

    /** Only kept movies have a row in `movies`, and a person row needs its movie row (foreign key). */
    @Query("SELECT COUNT(*) FROM movies WHERE tmdbId = :movieId")
    suspend fun movieRowCount(movieId: Int): Int

    @Query("SELECT tmdbId FROM movies WHERE tmdbId NOT IN (SELECT DISTINCT movieId FROM movie_people) ORDER BY cachedAt DESC")
    suspend fun movieIdsWithoutPeople(): List<Int>
}
