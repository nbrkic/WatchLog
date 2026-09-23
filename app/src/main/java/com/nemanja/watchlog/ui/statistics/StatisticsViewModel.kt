package com.nemanja.watchlog.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.MoviePerson
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.highestRated
import com.nemanja.watchlog.domain.model.lowestRated
import com.nemanja.watchlog.domain.model.monthlyAverageRatings
import com.nemanja.watchlog.domain.model.topPeople
import com.nemanja.watchlog.domain.model.watchMinutes
import com.nemanja.watchlog.domain.model.watchesPerYear
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

private const val TOP_PEOPLE = 5

/** More bars than this would make the year labels collide on a phone. */
private const val MAX_YEARS_SHOWN = 10

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val watchedRepository: WatchedRepository,
    peopleRepository: PeopleRepository,
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            movieRepository.getGenres().onSuccess { genres ->
                genreNames.value = genres.associate { it.id to it.name }
            }
        }
    }

    val uiState: StateFlow<StatisticsUiState> = combine(
        watchedRepository.observeHistory(),
        genreNames,
        peopleRepository.observeAll()
    ) { history, names, people ->
        buildUiState(history, names, people)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatisticsUiState())

    private fun buildUiState(
        history: List<WatchedEntry>,
        names: Map<Int, String>,
        people: Map<Int, List<MoviePerson>>
    ): StatisticsUiState {
        if (history.isEmpty()) return StatisticsUiState(isLoading = false)

        val ratings = history.mapNotNull { it.rating }
        val averageRating = if (ratings.isNotEmpty()) ratings.average() else null

        val genreCounts = history.flatMap { it.movie.genreIds }.groupingBy { it }.eachCount()
        val favoriteGenreId = genreCounts.maxByOrNull { it.value }?.key
        val genreDistribution = genreCounts.entries
            .mapNotNull { (id, count) -> names[id]?.let { it to count } }
            .sortedByDescending { it.second }
            .take(8)

        val best = highestRated(history)
        val worst = lowestRated(history)?.takeIf { (it.rating ?: 0) < (best?.rating ?: 0) }

        val totalWatchTimeMinutes = history.sumOf { it.watchMinutes }

        val ratingDistribution = (1..10).map { r -> r.toString() to history.count { it.rating == r } }

        val decadeDistribution = history
            .mapNotNull { it.movie.releaseDate?.take(4)?.toIntOrNull() }
            .map { year -> (year / 10) * 10 }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedBy { it.key }
            .map { (decade, count) -> "${decade}s" to count }

        val monthlyActivity = lastTwelveMonthsActivity(history)
        val ratingTrend = monthlyAverageRatings(history, monthlyActivity.map { it.first })
        val yearlyActivity = watchesPerYear(history).takeLast(MAX_YEARS_SHOWN).map { (year, count) -> year.toString() to count }

        // Distinct movies, so a rewatch doesn't make its director count twice; "most watched" needs a repeat.
        val watchedMovieIds = history.mapTo(HashSet()) { it.movie.id }
        val directors = topPeople(watchedMovieIds, people, PersonRole.DIRECTOR, limit = TOP_PEOPLE, minMovies = 2)
        val actors = topPeople(watchedMovieIds, people, PersonRole.ACTOR, limit = TOP_PEOPLE, minMovies = 2)

        return StatisticsUiState(
            totalWatched = history.size,
            totalWatchTimeMinutes = totalWatchTimeMinutes,
            averageRating = averageRating,
            favoriteGenre = favoriteGenreId?.let { names[it] },
            highestRated = best,
            lowestRated = worst,
            ratingTrend = ratingTrend,
            yearlyActivity = yearlyActivity,
            ratingDistribution = ratingDistribution,
            genreDistribution = genreDistribution,
            decadeDistribution = decadeDistribution,
            topDirector = directors.firstOrNull(),
            topActor = actors.firstOrNull(),
            directorDistribution = directors.map { it.person.name to it.movieCount },
            actorDistribution = actors.map { it.person.name to it.movieCount },
            monthlyActivity = monthlyActivity,
            isLoading = false
        )
    }

    private fun lastTwelveMonthsActivity(history: List<WatchedEntry>): List<Pair<YearMonth, Int>> {
        val zone = ZoneId.systemDefault()
        val countsByMonth = history
            .map { YearMonth.from(Instant.ofEpochMilli(it.watchedAt).atZone(zone)) }
            .groupingBy { it }
            .eachCount()

        val now = YearMonth.now()
        return (11 downTo 0).map { offset ->
            val month = now.minusMonths(offset.toLong())
            month to (countsByMonth[month] ?: 0)
        }
    }
}
