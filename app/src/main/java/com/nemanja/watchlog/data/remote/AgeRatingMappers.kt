package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.ContentRatingsResponseDto
import com.nemanja.watchlog.data.remote.dto.ReleaseDatesResponseDto

/** Cinema first, then the other kinds of release: a film's rating is the one it was shown in cinemas with. */
private val RELEASE_TYPE_PRIORITY = listOf(3, 2, 1, 4, 5, 6)

/** One age rating per country (ISO 3166-1 code to rating) for a movie; countries that never rated it are left out. */
fun ReleaseDatesResponseDto?.toAgeRatings(): Map<String, String> =
    this?.results.orEmpty().mapNotNull { country ->
        val rated = country.releaseDates.filter { !it.certification.isNullOrBlank() }
        val best = RELEASE_TYPE_PRIORITY.firstNotNullOfOrNull { type -> rated.firstOrNull { it.type == type } } ?: rated.firstOrNull()
        best?.certification?.trim()?.let { country.country to it }
    }.toMap()

/** One age rating per country for a show; countries that never rated it are left out. */
fun ContentRatingsResponseDto?.toAgeRatings(): Map<String, String> =
    this?.results.orEmpty().mapNotNull { entry ->
        entry.rating?.trim()?.takeIf { it.isNotEmpty() }?.let { entry.country to it }
    }.toMap()
