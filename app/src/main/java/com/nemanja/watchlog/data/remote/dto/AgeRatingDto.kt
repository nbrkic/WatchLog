package com.nemanja.watchlog.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A movie's `release_dates`: per country, each kind of release (theatrical, digital, ...) with its age rating. */
@Serializable
data class ReleaseDatesResponseDto(val results: List<CountryReleaseDatesDto> = emptyList())

@Serializable
data class CountryReleaseDatesDto(
    @SerialName("iso_3166_1") val country: String,
    @SerialName("release_dates") val releaseDates: List<ReleaseDateDto> = emptyList()
)

@Serializable
data class ReleaseDateDto(
    /** "PG-13", "12A", ...; empty when the release was not rated. */
    val certification: String? = null,
    /** 1 premiere, 2 limited theatrical, 3 theatrical, 4 digital, 5 physical, 6 TV. */
    val type: Int = 0
)

/** A show's `content_ratings`: one age rating per country. */
@Serializable
data class ContentRatingsResponseDto(val results: List<ContentRatingDto> = emptyList())

@Serializable
data class ContentRatingDto(
    @SerialName("iso_3166_1") val country: String,
    val rating: String? = null
)
