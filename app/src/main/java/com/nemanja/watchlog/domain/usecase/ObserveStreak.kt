package com.nemanja.watchlog.domain.usecase

import com.nemanja.watchlog.domain.model.StreakState
import com.nemanja.watchlog.domain.model.computeStreak
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

/** Emits today's date now and again just after every midnight, so a streak updates without a new watch. */
fun todayFlow(zone: ZoneId = ZoneId.systemDefault()): Flow<LocalDate> = flow {
    while (true) {
        val now = ZonedDateTime.now(zone)
        emit(now.toLocalDate())
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
        delay(Duration.between(now, nextMidnight).toMillis() + 1_000)
    }
}

/**
 * The streak is derived from the watch history - movies and episodes alike - so logging, editing or deleting a
 * watch updates it by itself.
 */
class ObserveStreakUseCase @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val tvProgressRepository: TvProgressRepository
) {
    operator fun invoke(zone: ZoneId = ZoneId.systemDefault()): Flow<StreakState> =
        combine(
            watchedRepository.observeHistory().map { history -> history.mapNotNull { it.watchedAt } },
            tvProgressRepository.observeWatchTimes(),
            todayFlow(zone)
        ) { movieTimes, episodeTimes, today ->
            val days = (movieTimes.asSequence() + episodeTimes.asSequence())
                .mapTo(HashSet()) { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            computeStreak(days, today)
        }.distinctUntilChanged()
}
