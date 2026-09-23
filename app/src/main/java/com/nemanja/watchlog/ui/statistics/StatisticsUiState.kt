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
    val topDirector: PersonCount? = null,
    val topActor: PersonCount? = null,
    val ratingDistribution: List<Pair<String, Int>> = emptyList(),
    val genreDistribution: List<Pair<String, Int>> = emptyList(),
    val decadeDistribution: List<Pair<String, Int>> = emptyList(),
    val directorDistribution: List<Pair<String, Int>> = emptyList(),
    val actorDistribution: List<Pair<String, Int>> = emptyList(),
    val monthlyActivity: List<Pair<YearMonth, Int>> = emptyList(),
    val isLoading: Boolean = true
)
