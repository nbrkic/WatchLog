package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.MovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {
    /**
     * Runtime is only known when a movie has been opened on the Details screen (TMDB's list
     * endpoints don't include it). A plain REPLACE upsert would null it back out the next time
     * this movie is cached from a list-only context (e.g. added to a collection via search) —
     * COALESCE keeps whichever value is already known.
     *
     * genreIds is pre-joined to a CSV string by the caller: Room treats a raw @Query parameter
     * of type List<Int> as an IN(...)-style vararg and expands it into one bind placeholder per
     * element (ignoring the genreIds TypeConverter entirely), which desyncs the placeholder count
     * from the column list and crashes with "N values for 9 columns". A plain String parameter
     * avoids that expansion.
     */
    @Query("""
        INSERT INTO movies (tmdbId, title, posterPath, backdropPath, releaseDate, voteAverage, genreIds, cachedAt, runtime, originalLanguage)
        VALUES (:tmdbId, :title, :posterPath, :backdropPath, :releaseDate, :voteAverage, :genreIdsCsv, :cachedAt, :runtime, :originalLanguage)
        ON CONFLICT(tmdbId) DO UPDATE SET
            title = excluded.title,
            posterPath = excluded.posterPath,
            backdropPath = excluded.backdropPath,
            releaseDate = excluded.releaseDate,
            voteAverage = excluded.voteAverage,
            genreIds = excluded.genreIds,
            cachedAt = excluded.cachedAt,
            runtime = COALESCE(excluded.runtime, movies.runtime),
            originalLanguage = COALESCE(excluded.originalLanguage, movies.originalLanguage)
    """)
    suspend fun upsert(
        tmdbId: Int,
        title: String,
        posterPath: String?,
        backdropPath: String?,
        releaseDate: String?,
        voteAverage: Double,
        genreIdsCsv: String,
        cachedAt: Long,
        runtime: Int?,
        originalLanguage: String?
    )

    suspend fun upsert(movie: MovieEntity) = upsert(
        tmdbId = movie.tmdbId,
        title = movie.title,
        posterPath = movie.posterPath,
        backdropPath = movie.backdropPath,
        releaseDate = movie.releaseDate,
        voteAverage = movie.voteAverage,
        genreIdsCsv = movie.genreIds.joinToString(","),
        cachedAt = movie.cachedAt,
        runtime = movie.runtime,
        originalLanguage = movie.originalLanguage
    )

    @Query("SELECT * FROM movies WHERE tmdbId = :movieId")
    fun observeById(movieId: Int): Flow<MovieEntity?>

    @Query("SELECT * FROM movies WHERE tmdbId = :movieId")
    suspend fun getById(movieId: Int): MovieEntity?
}
