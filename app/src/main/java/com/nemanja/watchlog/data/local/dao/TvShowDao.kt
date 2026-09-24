package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.TvShowEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TvShowDao {
    /**
     * The season structure and typical runtime only come with a show's details; list endpoints do not have them.
     * A plain REPLACE would erase them the next time the show is cached from a list, so they are kept unless the
     * new row brings them (the three structure columns always move together). genreIds is passed as a CSV
     * string for the same reason as in [MovieDao.upsert]: a List<Int> parameter would be expanded by Room.
     */
    @Query("""
        INSERT INTO tv_shows (tmdbId, name, posterPath, backdropPath, firstAirDate, voteAverage, genreIds, cachedAt, originalLanguage, episodeRuntime, seasonCounts, lastAiredSeason, lastAiredEpisode)
        VALUES (:tmdbId, :name, :posterPath, :backdropPath, :firstAirDate, :voteAverage, :genreIdsCsv, :cachedAt, :originalLanguage, :episodeRuntime, :seasonCounts, :lastAiredSeason, :lastAiredEpisode)
        ON CONFLICT(tmdbId) DO UPDATE SET
            name = excluded.name,
            posterPath = excluded.posterPath,
            backdropPath = excluded.backdropPath,
            firstAirDate = excluded.firstAirDate,
            voteAverage = excluded.voteAverage,
            genreIds = excluded.genreIds,
            cachedAt = excluded.cachedAt,
            originalLanguage = COALESCE(excluded.originalLanguage, tv_shows.originalLanguage),
            episodeRuntime = COALESCE(excluded.episodeRuntime, tv_shows.episodeRuntime),
            lastAiredSeason = CASE WHEN excluded.seasonCounts IS NOT NULL THEN excluded.lastAiredSeason ELSE tv_shows.lastAiredSeason END,
            lastAiredEpisode = CASE WHEN excluded.seasonCounts IS NOT NULL THEN excluded.lastAiredEpisode ELSE tv_shows.lastAiredEpisode END,
            seasonCounts = COALESCE(excluded.seasonCounts, tv_shows.seasonCounts)
    """)
    suspend fun upsert(
        tmdbId: Int,
        name: String,
        posterPath: String?,
        backdropPath: String?,
        firstAirDate: String?,
        voteAverage: Double,
        genreIdsCsv: String,
        cachedAt: Long,
        originalLanguage: String?,
        episodeRuntime: Int?,
        seasonCounts: String?,
        lastAiredSeason: Int?,
        lastAiredEpisode: Int?
    )

    suspend fun upsert(show: TvShowEntity) = upsert(
        tmdbId = show.tmdbId,
        name = show.name,
        posterPath = show.posterPath,
        backdropPath = show.backdropPath,
        firstAirDate = show.firstAirDate,
        voteAverage = show.voteAverage,
        genreIdsCsv = show.genreIds.joinToString(","),
        cachedAt = show.cachedAt,
        originalLanguage = show.originalLanguage,
        episodeRuntime = show.episodeRuntime,
        seasonCounts = show.seasonCounts,
        lastAiredSeason = show.lastAiredSeason,
        lastAiredEpisode = show.lastAiredEpisode
    )

    @Query("SELECT EXISTS(SELECT 1 FROM tv_shows WHERE tmdbId = :showId)")
    suspend fun exists(showId: Int): Boolean

    /** Every show with at least one watched episode. */
    @Query("SELECT * FROM tv_shows WHERE tmdbId IN (SELECT DISTINCT showId FROM tv_episode_watches)")
    fun observeStartedShows(): Flow<List<TvShowEntity>>
}
