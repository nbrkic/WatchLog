package com.nemanja.watchlog.data.local

import com.nemanja.watchlog.data.local.entity.TvShowEntity
import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.ShowStructure
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.decodeSeasonCounts
import com.nemanja.watchlog.domain.model.encodeSeasonCounts

/** A show from a list: no season structure, so it never overwrites one that is already cached. */
fun TvShow.toEntity(cachedAt: Long = System.currentTimeMillis()): TvShowEntity = TvShowEntity(
    tmdbId = id,
    name = name,
    posterPath = posterPath,
    backdropPath = backdropPath,
    firstAirDate = firstAirDate,
    voteAverage = voteAverage,
    genreIds = genreIds,
    cachedAt = cachedAt,
    originalLanguage = originalLanguage
)

/** A show from its details: carries the season structure and runtime that progress is computed from. */
fun TvShowDetails.toEntity(cachedAt: Long = System.currentTimeMillis()): TvShowEntity = TvShowEntity(
    tmdbId = id,
    name = name,
    posterPath = posterPath,
    backdropPath = backdropPath,
    firstAirDate = firstAirDate,
    voteAverage = voteAverage,
    genreIds = genres.map { it.id },
    cachedAt = cachedAt,
    originalLanguage = originalLanguage,
    episodeRuntime = episodeRuntime,
    seasonCounts = encodeSeasonCounts(structure.seasonEpisodeCounts),
    lastAiredSeason = lastAired?.season,
    lastAiredEpisode = lastAired?.episode
)

/** Reconstructs a TvShow from the lightweight cache; overview, vote count and popularity are not kept. */
fun TvShowEntity.toDomain(): TvShow = TvShow(
    id = tmdbId,
    name = name,
    originalName = name,
    overview = "",
    posterPath = posterPath,
    backdropPath = backdropPath,
    firstAirDate = firstAirDate,
    voteAverage = voteAverage,
    voteCount = 0,
    genreIds = genreIds,
    popularity = 0.0,
    originalLanguage = originalLanguage
)

fun TvShowEntity.structure(): ShowStructure? = seasonCounts?.let { raw ->
    val season = lastAiredSeason
    val episode = lastAiredEpisode
    ShowStructure(
        seasonEpisodeCounts = decodeSeasonCounts(raw),
        lastAired = if (season != null && episode != null) EpisodeRef(season, episode) else null
    )
}
