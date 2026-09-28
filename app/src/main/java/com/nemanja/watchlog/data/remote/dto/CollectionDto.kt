package com.nemanja.watchlog.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The franchise a movie belongs to, as movie details name it (`belongs_to_collection`); null when it belongs to none. */
@Serializable
data class CollectionRefDto(
    val id: Int,
    val name: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null
)

/** `collection/{id}`: a franchise and every film in it. */
@Serializable
data class CollectionDetailsDto(
    val id: Int,
    val name: String = "",
    val overview: String? = null,
    val parts: List<MovieDto> = emptyList()
)
