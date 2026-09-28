package com.nemanja.watchlog.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `person/{id}` fetched with append_to_response=movie_credits,tv_credits: who they are and everything they acted in. */
@Serializable
data class PersonDetailsDto(
    val id: Int,
    val name: String,
    @SerialName("profile_path") val profilePath: String? = null,
    val birthday: String? = null,
    val deathday: String? = null,
    @SerialName("place_of_birth") val placeOfBirth: String? = null,
    @SerialName("movie_credits") val movieCredits: PersonMovieCreditsDto? = null,
    @SerialName("tv_credits") val tvCredits: PersonTvCreditsDto? = null
)

/** `cast` is what they acted in; `crew` is everything else they did (directing, writing, producing...), told apart by `job`. */
@Serializable
data class PersonMovieCreditsDto(
    val cast: List<PersonMovieCreditDto> = emptyList(),
    val crew: List<PersonMovieCreditDto> = emptyList()
)

@Serializable
data class PersonMovieCreditDto(
    val id: Int,
    val title: String,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    /** The part played; set on `cast` entries. */
    val character: String? = null,
    /** "Director", "Producer", ...; set on `crew` entries. */
    val job: String? = null
)

@Serializable
data class PersonTvCreditsDto(val cast: List<PersonTvCreditDto> = emptyList())

@Serializable
data class PersonTvCreditDto(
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
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    val character: String? = null
)
