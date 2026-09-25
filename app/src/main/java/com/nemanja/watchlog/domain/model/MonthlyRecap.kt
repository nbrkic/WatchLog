package com.nemanja.watchlog.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** A movie as it was watched in one month: how many times, and what the user thought of it. */
data class RecapMovie(
    val movie: Movie,
    /** Watches that month, rewatches included. */
    val watches: Int,
    /** The rating of the latest rated watch that month. */
    val rating: Double?,
    val minutes: Int
)

/** A show as it was watched in one month: which episodes, in watching order. */
data class RecapShow(
    val show: TvShow,
    val episodes: List<EpisodeRef>,
    val minutes: Int,
    /** The user's rating of the show as a whole (not of the month), when there is one. */
    val rating: Double?
)

data class BusiestDay(val date: LocalDate, val items: Int)

/**
 * Everything the user watched in one calendar month: what, how much, how long, and when. Built by [buildRecap]
 * from the watch history alone, so a recap never needs to be stored and stays right when a watch is edited.
 */
data class MonthlyRecap(
    val month: YearMonth,
    /** Distinct movies, in the order they were first watched that month. */
    val movies: List<RecapMovie>,
    /** Distinct shows, the one with the most episodes first. */
    val shows: List<RecapShow>,
    /** Movie watches, rewatches included. */
    val movieWatches: Int,
    val episodeCount: Int,
    val movieMinutes: Int,
    val episodeMinutes: Int,
    /** Titles that added no watch time because their length is unknown; the total is at least this much. */
    val titlesWithoutRuntime: Int,
    val activeDays: Int,
    /** The longest run of consecutive days with something watched, inside the month. */
    val longestRun: Int,
    val busiestDay: BusiestDay?,
    /** Movie watches plus episodes on each weekday, Monday first. */
    val weekdayCounts: List<Int>,
    val averageMovieRating: Double?,
    /** Genre id -> distinct movies with it; movie and show genre ids are separate lists, so they are kept apart. */
    val movieGenreCounts: Map<Int, Int>,
    val showGenreCounts: Map<Int, Int>
) {
    val totalMinutes: Int get() = movieMinutes + episodeMinutes
    val daysInMonth: Int get() = month.lengthOfMonth()
    val isEmpty: Boolean get() = movies.isEmpty() && shows.isEmpty()

    /** The show that took the most episodes (the list is ordered that way already). */
    val mostWatchedShow: RecapShow? get() = shows.firstOrNull()

    /** The movie the user rated highest that month; among equal ratings the one watched later. */
    val topRatedMovie: RecapMovie?
        get() = movies.filter { it.rating != null }.asReversed().maxWithOrNull(compareBy<RecapMovie> { it.rating })
}

private fun Long.toDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

/** A movie watch that has a date; a legacy watch is not in any month, so it never becomes one of these. */
private class DatedWatch(val entry: WatchedEntry, val at: Long)

private fun List<WatchedEntry>.dated(): List<DatedWatch> = mapNotNull { e -> e.watchedAt?.let { DatedWatch(e, it) } }

/**
 * The recap of [month] (in [zone]). Watch time is a movie's logged session when it has one, otherwise its
 * runtime, plus each episode's length; anything with no known length adds nothing (see
 * [MonthlyRecap.titlesWithoutRuntime]). [showRatings] maps a show id to the user's rating of it.
 */
fun buildRecap(
    month: YearMonth,
    movies: List<WatchedEntry>,
    episodes: List<EpisodeWatch>,
    showRatings: Map<Int, Double> = emptyMap(),
    zone: ZoneId = ZoneId.systemDefault()
): MonthlyRecap {
    val monthMovies = movies.dated().filter { YearMonth.from(it.at.toDate(zone)) == month }
    val monthEpisodes = episodes.filter { YearMonth.from(it.watchedAt.toDate(zone)) == month }

    val recapMovies = monthMovies
        .groupBy { it.entry.movie.id }
        .values
        .sortedBy { group -> group.minOf { it.at } }
        .map { group ->
            val latest = group.maxBy { it.at }
            RecapMovie(
                movie = latest.entry.movie,
                watches = group.size,
                rating = group.filter { it.entry.rating != null }.maxByOrNull { it.at }?.entry?.rating,
                minutes = group.sumOf { it.entry.watchMinutes }
            )
        }

    val recapShows = monthEpisodes
        .groupBy { it.show.id }
        .values
        .map { group ->
            val distinct = group.distinctBy { it.episode }.sortedBy { it.episode }
            RecapShow(
                show = group.first().show,
                episodes = distinct.map { it.episode },
                minutes = distinct.sumOf { it.runtime ?: 0 },
                rating = showRatings[group.first().show.id]
            )
        }
        .sortedWith(compareByDescending<RecapShow> { it.episodes.size }.thenByDescending { it.minutes }.thenBy { it.show.name })

    val watchDates = monthMovies.map { it.at.toDate(zone) } + monthEpisodes.map { it.watchedAt.toDate(zone) }
    val perDay = watchDates.groupingBy { it }.eachCount()
    val activeDates = perDay.keys.sorted()

    var longest = 0
    var run = 0
    var previous: LocalDate? = null
    activeDates.forEach { date ->
        val before = previous
        run = if (before != null && date == before.plusDays(1)) run + 1 else 1
        if (run > longest) longest = run
        previous = date
    }

    val busiest = perDay.entries
        .sortedWith(compareByDescending<Map.Entry<LocalDate, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()
        ?.let { BusiestDay(it.key, it.value) }

    val weekdays = IntArray(7)
    watchDates.forEach { weekdays[it.dayOfWeek.value - DayOfWeek.MONDAY.value]++ }

    val ratings = monthMovies.mapNotNull { it.entry.rating }

    return MonthlyRecap(
        month = month,
        movies = recapMovies,
        shows = recapShows,
        movieWatches = monthMovies.size,
        episodeCount = monthEpisodes.map { it.show.id to it.episode }.distinct().size,
        movieMinutes = recapMovies.sumOf { it.minutes },
        episodeMinutes = recapShows.sumOf { it.minutes },
        titlesWithoutRuntime = recapMovies.count { it.minutes == 0 } + recapShows.count { it.minutes == 0 },
        activeDays = activeDates.size,
        longestRun = longest,
        busiestDay = busiest,
        weekdayCounts = weekdays.toList(),
        averageMovieRating = ratings.takeIf { it.isNotEmpty() }?.average(),
        movieGenreCounts = recapMovies.flatMap { it.movie.genreIds }.groupingBy { it }.eachCount(),
        showGenreCounts = recapShows.flatMap { it.show.genreIds }.groupingBy { it }.eachCount()
    )
}

/**
 * The months that have a recap, newest first: every month up to and including [currentMonth] in which anything
 * was watched. The current month is included so it can be looked at while it is still going.
 */
fun availableRecapMonths(
    movies: List<WatchedEntry>,
    episodes: List<EpisodeWatch>,
    currentMonth: YearMonth,
    zone: ZoneId = ZoneId.systemDefault()
): List<YearMonth> =
    (movies.dated().map { YearMonth.from(it.at.toDate(zone)) } + episodes.map { YearMonth.from(it.watchedAt.toDate(zone)) })
        .filter { !it.isAfter(currentMonth) }
        .distinct()
        .sortedDescending()

/** Only a recap that just became final is worth a notification; later than this a late one would be stale news. */
const val RECAP_NOTIFICATION_WINDOW_DAYS = 7

/**
 * The month to send a "your recap is ready" notification about today, or null. That is last month, when it has
 * something in it, it was not announced yet ([lastNotified]) and it is still the first days of the new month -
 * a phone that was off on the 1st catches up a few days later, but not weeks later.
 */
fun recapToNotify(
    today: LocalDate,
    monthsWithData: List<YearMonth>,
    lastNotified: YearMonth?,
    windowDays: Int = RECAP_NOTIFICATION_WINDOW_DAYS
): YearMonth? {
    if (today.dayOfMonth > windowDays) return null
    val lastMonth = YearMonth.from(today).minusMonths(1)
    if (lastMonth !in monthsWithData) return null
    if (lastNotified != null && !lastNotified.isBefore(lastMonth)) return null
    return lastMonth
}

/** Whether there is a finished month the user has not opened yet, which is what the "new" dot means. */
fun hasNewRecap(monthsWithData: List<YearMonth>, currentMonth: YearMonth, lastSeen: YearMonth?): Boolean =
    monthsWithData.any { it.isBefore(currentMonth) && (lastSeen == null || it.isAfter(lastSeen)) }
