package com.nemanja.watchlog.domain.model

import java.time.LocalDate
import java.time.Period

/** A movie an actor appears in, with the part they play there ("Cobb"). */
data class MovieCredit(val movie: Movie, val character: String?)

/** A show an actor appears in, with the part they play there. */
data class ShowCredit(val show: TvShow, val character: String?)

/** Who an actor is and everything they acted in; what the actor page shows. */
data class PersonDetails(
    val id: Int,
    val name: String,
    val profilePath: String?,
    val birthday: String?,
    val deathday: String?,
    val placeOfBirth: String?,
    val movieCredits: List<MovieCredit>,
    val showCredits: List<ShowCredit>,
    /** The films they directed (with no part to show), for when the page is opened from a film's director. */
    val directedMovies: List<MovieCredit> = emptyList()
)

enum class FilmographySort { NEWEST, BEST_KNOWN }

/** TMDB genre ids of talk shows and news programmes: an actor "in" one of those was a guest, not cast. */
private val GUEST_APPEARANCE_GENRES = setOf(10767, 10763)

/** "Self", "Self - Guest", "Self (archive footage)": the person playing themselves, as on an awards night. */
private val PLAYING_THEMSELVES = Regex("""^self\b""", RegexOption.IGNORE_CASE)

private fun ShowCredit.isGuestAppearance(): Boolean =
    show.genreIds.any { it in GUEST_APPEARANCE_GENRES } || character?.trim()?.let(PLAYING_THEMSELVES::containsMatchIn) == true

private fun joinRoles(roles: List<String?>): String? =
    roles.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.distinct().joinToString(" / ").ifEmpty { null }

/** TMDB lists an actor once per role, so a film with two roles arrives twice; it becomes one row with both roles. */
fun mergeMovieCredits(credits: List<MovieCredit>): List<MovieCredit> =
    credits.groupBy { it.movie.id }.values.map { same -> MovieCredit(same.first().movie, joinRoles(same.map { it.character })) }

/** As [mergeMovieCredits], and without the talk shows, news and award nights where the actor only appeared as themselves. */
fun mergeShowCredits(credits: List<ShowCredit>): List<ShowCredit> =
    credits
        .filterNot { it.isGuestAppearance() }
        .groupBy { it.show.id }.values
        .map { same -> ShowCredit(same.first().show, joinRoles(same.map { it.character })) }

/**
 * NEWEST puts what has no date yet (announced, in production) first, then the latest release downwards. BEST_KNOWN is
 * by number of votes, which is what makes a film well known. Ties keep a fixed order.
 */
private fun <T> List<T>.inOrder(
    sort: FilmographySort,
    date: (T) -> LocalDate?,
    votes: (T) -> Int,
    id: (T) -> Int
): List<T> = when (sort) {
    FilmographySort.NEWEST -> sortedWith(
        compareByDescending<T> { date(it)?.toEpochDay() ?: Long.MAX_VALUE }.thenByDescending { votes(it) }.thenBy { id(it) }
    )

    FilmographySort.BEST_KNOWN -> sortedWith(compareByDescending<T> { votes(it) }.thenBy { id(it) })
}

fun List<MovieCredit>.inOrder(sort: FilmographySort): List<MovieCredit> =
    inOrder(sort, { parseReleaseDate(it.movie.releaseDate) }, { it.movie.voteCount }, { it.movie.id })

@JvmName("showCreditsInOrder")
fun List<ShowCredit>.inOrder(sort: FilmographySort): List<ShowCredit> =
    inOrder(sort, { parseReleaseDate(it.show.firstAirDate) }, { it.show.voteCount }, { it.show.id })

/** The age of someone born on [birthday], on [today]; null when the birthday is unknown or lies in the future. */
fun ageOn(birthday: LocalDate?, today: LocalDate): Int? =
    birthday?.takeUnless { it.isAfter(today) }?.let { Period.between(it, today).years }
