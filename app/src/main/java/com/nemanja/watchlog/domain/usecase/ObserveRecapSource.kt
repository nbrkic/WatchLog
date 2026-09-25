package com.nemanja.watchlog.domain.usecase

import com.nemanja.watchlog.domain.model.EpisodeWatch
import com.nemanja.watchlog.domain.model.MonthlyRecap
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.availableRecapMonths
import com.nemanja.watchlog.domain.model.buildRecap
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** Everything a recap is made of - the movie watches and the episode watches - plus what day it is now. */
data class RecapSource(
    val movies: List<WatchedEntry>,
    val episodes: List<EpisodeWatch>,
    /** Show id -> the user's rating of that show. */
    val showRatings: Map<Int, Double>,
    val today: LocalDate
) {
    val currentMonth: YearMonth get() = YearMonth.from(today)

    /** The months that have a recap, newest first; the current one is included while it is still going. */
    fun months(zone: ZoneId = ZoneId.systemDefault()): List<YearMonth> =
        availableRecapMonths(movies, episodes, currentMonth, zone)

    fun recap(month: YearMonth, zone: ZoneId = ZoneId.systemDefault()): MonthlyRecap =
        buildRecap(month, movies, episodes, showRatings, zone)
}

/** The recaps are derived from the watch history, so logging, editing or deleting a watch updates them by itself. */
class ObserveRecapSourceUseCase @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val tvProgressRepository: TvProgressRepository
) {
    operator fun invoke(zone: ZoneId = ZoneId.systemDefault()): Flow<RecapSource> =
        combine(
            watchedRepository.observeHistory(),
            tvProgressRepository.observeEpisodeWatches(),
            tvProgressRepository.observeLibrary(),
            todayFlow(zone)
        ) { movies, episodes, library, today ->
            RecapSource(
                movies = movies,
                episodes = episodes,
                showRatings = library.mapNotNull { item -> item.note?.rating?.let { item.show.id to it } }.toMap(),
                today = today
            )
        }

    /** One look at the data as it is now; what the background check uses. */
    suspend fun current(zone: ZoneId = ZoneId.systemDefault()): RecapSource = invoke(zone).first()
}
