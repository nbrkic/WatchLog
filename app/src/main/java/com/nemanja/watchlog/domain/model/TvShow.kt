package com.nemanja.watchlog.domain.model

/** Lightweight TV show shape used in lists (search results, trending, ...). */
data class TvShow(
    val id: Int,
    val name: String,
    val originalName: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val firstAirDate: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val genreIds: List<Int>,
    val popularity: Double,
    val originalLanguage: String? = null
)

/**
 * A show in the shape movie-oriented code expects (lists, the recommendation scorer): its name as the title and
 * its first air date as the release date. The id stays the show's id - a caller that mixes the two kinds in one
 * place must keep them apart itself.
 */
fun TvShow.asMovie(): Movie = Movie(
    id = id,
    title = name,
    originalTitle = originalName,
    overview = overview,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = firstAirDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genreIds,
    popularity = popularity,
    originalLanguage = originalLanguage
)

/** A regular season (specials, season 0, are left out: they are not part of "watching the show"). */
data class TvSeason(
    val number: Int,
    val name: String,
    val episodeCount: Int,
    val airDate: String?,
    val posterPath: String?
)

data class TvEpisode(
    val id: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val name: String,
    val overview: String,
    val airDate: String?,
    val runtime: Int?,
    val stillPath: String?,
    val voteAverage: Double
) {
    val ref: EpisodeRef get() = EpisodeRef(seasonNumber, episodeNumber)
}

/** An episode that has not aired yet, with the day it is due. */
data class UpcomingEpisode(val ref: EpisodeRef, val name: String, val airDate: String?)

data class TvShowDetails(
    val id: Int,
    val name: String,
    val originalName: String,
    val overview: String,
    val tagline: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val firstAirDate: String?,
    val lastAirDate: String?,
    val status: String?,
    val originalLanguage: String?,
    val genres: List<Genre>,
    val voteAverage: Double,
    val voteCount: Int,
    /** Typical length of one episode in minutes, when TMDB knows it. */
    val episodeRuntime: Int?,
    val seasons: List<TvSeason>,
    val creators: List<Person>,
    val networks: List<String>,
    val cast: List<CastMember>,
    val trailerKey: String?,
    val similarShows: List<TvShow>,
    /** The last episode that has aired, or null before the show has started. */
    val lastAired: EpisodeRef?,
    val nextEpisode: UpcomingEpisode?,
    /** The show's age rating in each country that gave it one (ISO 3166-1 code to rating); see [chooseAgeRating]. */
    val ageRatings: Map<String, String> = emptyMap()
) {
    val structure: ShowStructure
        get() = ShowStructure(
            seasonEpisodeCounts = seasons.associate { it.number to it.episodeCount },
            lastAired = lastAired
        )

    val totalEpisodes: Int get() = seasons.sumOf { it.episodeCount }
}

fun TvShowDetails.toShow(): TvShow = TvShow(
    id = id,
    name = name,
    originalName = originalName,
    overview = overview,
    posterPath = posterPath,
    backdropPath = backdropPath,
    firstAirDate = firstAirDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genres.map { it.id },
    popularity = 0.0,
    originalLanguage = originalLanguage
)

/** The public TMDB lists of shows that have their own "see all" screen. */
enum class TvCategory {
    TRENDING_DAY,
    TRENDING_WEEK,
    POPULAR,
    TOP_RATED,
    NEW,
    UPCOMING
}
