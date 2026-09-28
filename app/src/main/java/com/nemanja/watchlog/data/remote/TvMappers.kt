package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.TvEpisodeDto
import com.nemanja.watchlog.data.remote.dto.TvSeasonDto
import com.nemanja.watchlog.data.remote.dto.TvShowDetailsDto
import com.nemanja.watchlog.data.remote.dto.TvShowDto
import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.Person
import com.nemanja.watchlog.domain.model.TvEpisode
import com.nemanja.watchlog.domain.model.TvSeason
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.UpcomingEpisode

fun TvShowDto.toDomain(): TvShow = TvShow(
    id = id,
    name = name,
    originalName = originalName ?: name,
    overview = overview.orEmpty(),
    posterPath = posterPath,
    backdropPath = backdropPath,
    firstAirDate = firstAirDate?.takeIf { it.isNotBlank() },
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genreIds,
    popularity = popularity,
    originalLanguage = originalLanguage
)

fun TvEpisodeDto.toDomain(): TvEpisode = TvEpisode(
    id = id,
    seasonNumber = seasonNumber,
    episodeNumber = episodeNumber,
    name = name,
    overview = overview.orEmpty(),
    airDate = airDate?.takeIf { it.isNotBlank() },
    runtime = runtime?.takeIf { it > 0 },
    stillPath = stillPath,
    voteAverage = voteAverage
)

private fun TvSeasonDto.toDomain(): TvSeason = TvSeason(
    number = seasonNumber,
    name = name,
    episodeCount = episodeCount,
    airDate = airDate?.takeIf { it.isNotBlank() },
    posterPath = posterPath
)

private val FINISHED_STATUSES = setOf("Ended", "Canceled")

fun TvShowDetailsDto.toDomain(): TvShowDetails {
    // Specials (season 0) are extras, not part of following the show; an empty season is a placeholder.
    val regularSeasons = seasons.filter { it.seasonNumber >= 1 && it.episodeCount > 0 }.map { it.toDomain() }

    var lastAired = lastEpisodeToAir?.takeIf { it.seasonNumber >= 1 }?.let { EpisodeRef(it.seasonNumber, it.episodeNumber) }
    // A finished show whose last aired episode is a special still has every regular episode behind it.
    if (lastAired == null && status in FINISHED_STATUSES) {
        regularSeasons.maxByOrNull { it.number }?.let { lastAired = EpisodeRef(it.number, it.episodeCount) }
    }

    val cast = aggregateCredits?.cast
        ?.sortedBy { it.order }
        ?.distinctBy { it.id }
        ?.take(15)
        ?.map { CastMember(id = it.id, name = it.name, character = it.roles.firstOrNull()?.character?.takeIf { c -> c.isNotBlank() }, profilePath = it.profilePath) }
        .orEmpty()

    val trailerKey = videos?.results
        ?.firstOrNull { it.site == "YouTube" && it.type == "Trailer" && it.official }
        ?.key
        ?: videos?.results?.firstOrNull { it.site == "YouTube" && it.type == "Trailer" }?.key

    return TvShowDetails(
        id = id,
        name = name,
        originalName = originalName ?: name,
        overview = overview.orEmpty(),
        tagline = tagline?.takeIf { it.isNotBlank() },
        posterPath = posterPath,
        backdropPath = backdropPath,
        firstAirDate = firstAirDate?.takeIf { it.isNotBlank() },
        lastAirDate = lastAirDate?.takeIf { it.isNotBlank() },
        status = status,
        originalLanguage = originalLanguage,
        genres = genres.map { it.toDomain() },
        voteAverage = voteAverage,
        voteCount = voteCount,
        episodeRuntime = episodeRunTime.firstOrNull { it > 0 } ?: lastEpisodeToAir?.runtime?.takeIf { it > 0 },
        seasons = regularSeasons,
        creators = createdBy.map { Person(id = it.id, name = it.name) },
        networks = networks.map { it.name },
        cast = cast,
        trailerKey = trailerKey,
        similarShows = similar?.results.orEmpty().distinctBy { it.id }.map { it.toDomain() },
        lastAired = lastAired,
        nextEpisode = nextEpisodeToAir?.takeIf { it.seasonNumber >= 1 }?.let {
            UpcomingEpisode(ref = EpisodeRef(it.seasonNumber, it.episodeNumber), name = it.name, airDate = it.airDate?.takeIf { d -> d.isNotBlank() })
        },
        ageRatings = contentRatings.toAgeRatings()
    )
}
