package com.nemanja.watchlog.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Shape returned by TMDB's TV list endpoints (search, trending, discover, ...). */
@Serializable
data class TvShowDto(
    val id: Int,
    val name: String,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList()
)

/**
 * Fetched with append_to_response=aggregate_credits,videos,similar,content_ratings so one call covers the details screen.
 * Aggregate credits (not plain credits) because a show's plain cast is only its latest season's.
 */
@Serializable
data class TvShowDetailsDto(
    val id: Int,
    val name: String,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    val overview: String? = null,
    val tagline: String? = null,
    val status: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    val genres: List<GenreDto> = emptyList(),
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val seasons: List<TvSeasonDto> = emptyList(),
    @SerialName("created_by") val createdBy: List<TvCreatorDto> = emptyList(),
    val networks: List<TvNetworkDto> = emptyList(),
    @SerialName("aggregate_credits") val aggregateCredits: AggregateCreditsDto? = null,
    val videos: VideosResponseDto? = null,
    val similar: PagedResponseDto<TvShowDto>? = null,
    @SerialName("last_episode_to_air") val lastEpisodeToAir: TvEpisodeDto? = null,
    @SerialName("next_episode_to_air") val nextEpisodeToAir: TvEpisodeDto? = null,
    /** One age rating per country. */
    @SerialName("content_ratings") val contentRatings: ContentRatingsResponseDto? = null
)

@Serializable
data class TvSeasonDto(
    @SerialName("season_number") val seasonNumber: Int,
    val name: String = "",
    @SerialName("episode_count") val episodeCount: Int = 0,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null
)

@Serializable
data class TvEpisodeDto(
    val id: Int = 0,
    val name: String = "",
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_number") val episodeNumber: Int,
    @SerialName("season_number") val seasonNumber: Int,
    val runtime: Int? = null,
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0
)

@Serializable
data class TvSeasonDetailsDto(
    @SerialName("season_number") val seasonNumber: Int,
    val episodes: List<TvEpisodeDto> = emptyList()
)

@Serializable
data class TvCreatorDto(val id: Int, val name: String)

@Serializable
data class TvNetworkDto(val id: Int, val name: String)

@Serializable
data class AggregateCreditsDto(val cast: List<AggregateCastDto> = emptyList())

@Serializable
data class AggregateCastDto(
    val id: Int,
    val name: String,
    @SerialName("profile_path") val profilePath: String? = null,
    val roles: List<AggregateRoleDto> = emptyList(),
    val order: Int = 0
)

@Serializable
data class AggregateRoleDto(val character: String? = null)
