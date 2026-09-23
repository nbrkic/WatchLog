package com.nemanja.watchlog.ui.statistics

import com.nemanja.watchlog.domain.model.PersonCount
import com.nemanja.watchlog.domain.model.WatchedEntry
import java.time.YearMonth

data class StatisticsUiState(
    val totalWatched: Int = 0,
    val totalWatchTimeMinutes: Int = 0,
    val averageRating: Double? = null,
    val favoriteGenre: String? = null,
    val highestRated: WatchedEntry? = null,
    /** Only set when it really is lower than the best one, so a single rating doesn't appear twice. */
    val lowestRated: WatchedEntry? = null,
    val topDirector: PersonCount? = null,
    val topActor: PersonCount? = null,
    val ratingDistribution: List<Pair<String, Int>> = emptyList(),
    val genreDistribution: List<Pair<String, Int>> = emptyList(),
    val decadeDistribution: List<Pair<String, Int>> = emptyList(),
    val directorDistribution: List<Pair<String, Int>> = emptyList(),
    val actorDistribution: List<Pair<String, Int>> = emptyList(),
    val monthlyActivity: List<Pair<YearMonth, Int>> = emptyList(),
    /** Average rating per month over the last 12 months; months without a rating are absent. */
    val ratingTrend: List<Pair<YearMonth, Double>> = emptyList(),
    val yearlyActivity: List<Pair<String, Int>> = emptyList(),
    val isLoading: Boolean = true
)
