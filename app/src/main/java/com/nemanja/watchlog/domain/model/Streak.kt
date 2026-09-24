package com.nemanja.watchlog.domain.model

import java.time.LocalDate

/**
 * The five streak levels, earned by watching at least one movie on that many days in a row.
 * The numbers are the whole ladder: they decide the level names' order and every requirement shown to the user.
 */
enum class StreakLevel(val number: Int, val minDays: Int) {
    SPARK(1, 1),
    FLAME(2, 3),
    BLAZE(3, 7),
    INFERNO(4, 14),
    LEGEND(5, 30)
}

/** The highest level a streak of [days] has reached, or null when there is no streak. */
fun levelFor(days: Int): StreakLevel? = StreakLevel.entries.lastOrNull { days >= it.minDays }

/** The level after the one a streak of [days] is on (the first one, when there is no streak); null at the top. */
fun nextLevelFor(days: Int): StreakLevel? = StreakLevel.entries.firstOrNull { it.minDays > days }

data class StreakState(
    /** Consecutive days with a watch, counting back from today - or from yesterday while today is still open. */
    val current: Int,
    /** The longest run of consecutive days ever. */
    val best: Int,
    val watchedToday: Boolean,
    /** Every day (up to today) on which at least one movie was watched. */
    val watchedDays: Set<LocalDate>,
    val today: LocalDate
) {
    val level: StreakLevel? get() = levelFor(current)
    val bestLevel: StreakLevel? get() = levelFor(best)
    val nextLevel: StreakLevel? get() = nextLevelFor(current)
}

/**
 * Works out the streak from the days something was watched. Watching several movies on one day counts once.
 * A streak survives until the day is over: with nothing watched yet today it still counts back from
 * yesterday, and only drops to zero once a whole day has been missed.
 */
fun computeStreak(days: Set<LocalDate>, today: LocalDate): StreakState {
    val past = days.filterTo(HashSet()) { !it.isAfter(today) }
    val watchedToday = today in past

    var current = 0
    var day = if (watchedToday) today else today.minusDays(1)
    while (day in past) {
        current++
        day = day.minusDays(1)
    }

    var best = 0
    var run = 0
    var previous: LocalDate? = null
    for (d in past.sorted()) {
        run = if (previous != null && d == previous.plusDays(1)) run + 1 else 1
        if (run > best) best = run
        previous = d
    }

    return StreakState(current = current, best = best, watchedToday = watchedToday, watchedDays = past, today = today)
}
