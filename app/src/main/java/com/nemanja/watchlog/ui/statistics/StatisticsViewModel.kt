package com.nemanja.watchlog.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.repository.MovieRepository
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
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val watchedRepository: WatchedRepository,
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
        genreNames
    ) { history, names ->
        buildUiState(history, names)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatisticsUiState())

    private fun buildUiState(history: List<WatchedEntry>, names: Map<Int, String>): StatisticsUiState {
        if (history.isEmpty()) return StatisticsUiState(isLoading = false)

        val ratings = history.mapNotNull { it.rating }
        val averageRating = if (ratings.isNotEmpty()) ratings.average() else null

        val genreCounts = history.flatMap { it.movie.genreIds }.groupingBy { it }.eachCount()
        val favoriteGenreId = genreCounts.maxByOrNull { it.value }?.key
        val genreDistribution = genreCounts.entries
            .mapNotNull { (id, count) -> names[id]?.let { it to count } }
            .sortedByDescending { it.second }
            .take(8)

        val highestRated = history.filter { it.rating != null }.maxByOrNull { it.rating!! }

        val totalWatchTimeMinutes = history.sumOf { it.movie.runtime ?: 0 }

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

        return StatisticsUiState(
            totalWatched = history.size,
            totalWatchTimeMinutes = totalWatchTimeMinutes,
            averageRating = averageRating,
            favoriteGenre = favoriteGenreId?.let { names[it] },
            highestRated = highestRated,
            ratingDistribution = ratingDistribution,
            genreDistribution = genreDistribution,
            decadeDistribution = decadeDistribution,
            monthlyActivity = monthlyActivity,
            isLoading = false
        )
    }

    private fun lastTwelveMonthsActivity(history: List<WatchedEntry>): List<Pair<String, Int>> {
        val zone = ZoneId.systemDefault()
        val countsByMonth = history
            .map { YearMonth.from(Instant.ofEpochMilli(it.watchedAt).atZone(zone)) }
            .groupingBy { it }
            .eachCount()

        val now = YearMonth.now()
        return (11 downTo 0).map { offset ->
            val month = now.minusMonths(offset.toLong())
            val label = month.month.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("sr"))
            label to (countsByMonth[month] ?: 0)
        }
    }
}
