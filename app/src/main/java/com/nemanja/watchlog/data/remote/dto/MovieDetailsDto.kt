package com.nemanja.watchlog.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Fetched with append_to_response=credits,videos,similar,release_dates so one network call
 * covers everything the Movie Details screen needs.
 */
@Serializable
data class MovieDetailsDto(
    val id: Int,
    val title: String,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    val overview: String? = null,
    val tagline: String? = null,
    val status: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val runtime: Int? = null,
    val genres: List<GenreDto> = emptyList(),
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    /** US dollars; TMDB writes 0 when the figure is not known. */
    val budget: Long = 0,
    val revenue: Long = 0,
    @SerialName("production_companies") val productionCompanies: List<ProductionCompanyDto> = emptyList(),
    val credits: CreditsDto? = null,
    val videos: VideosResponseDto? = null,
    val similar: PagedResponseDto<MovieDto>? = null,
    /** The franchise this film is part of, when TMDB groups it into one. */
    @SerialName("belongs_to_collection") val belongsToCollection: CollectionRefDto? = null,
    /** Age ratings per country, inside each country's release dates. */
    @SerialName("release_dates") val releaseDates: ReleaseDatesResponseDto? = null
)

@Serializable
data class ProductionCompanyDto(
    val id: Int,
    val name: String,
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("origin_country") val originCountry: String? = null
)
