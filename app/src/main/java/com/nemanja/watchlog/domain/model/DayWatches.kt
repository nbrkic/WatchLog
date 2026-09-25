package com.nemanja.watchlog.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One watched episode with the show it belongs to; what the episodes of a single day are built from. */
data class EpisodeWatch(
    val show: TvShow,
    val episode: EpisodeRef,
    /** Epoch millis. */
    val watchedAt: Long,
    /** The show's typical episode length in minutes, when known; what a recap measures watch time with. */
    val runtime: Int? = null
)

/** A run of consecutive episodes of one season, e.g. season 2, episodes 3 to 5. */
data class EpisodeRun(val season: Int, val from: Int, val to: Int)

/** Everything watched on one day: a movie is one entry, all the episodes of one show together are one entry. */
sealed interface DayItem {
    /** Epoch millis of the first watch, which is what the day is ordered by. */
    val at: Long

    data class MovieWatch(val entry: WatchedEntry, override val at: Long) : DayItem

    data class ShowWatch(val show: TvShow, val episodes: List<EpisodeRef>, override val at: Long) : DayItem {
        val runs: List<EpisodeRun> get() = episodeRuns(episodes)
    }
}

data class DayWatches(val items: List<DayItem>) {
    val movieCount: Int get() = items.count { it is DayItem.MovieWatch }
    val episodeCount: Int get() = items.sumOf { (it as? DayItem.ShowWatch)?.episodes?.size ?: 0 }
}

/**
 * Everything that was watched on [date] (in [zone]), earliest first. A movie watched twice that day is two
 * entries; several episodes of the same show are a single entry that lists them in watching order.
 */
fun watchesOn(
    date: LocalDate,
    movies: List<WatchedEntry>,
    episodes: List<EpisodeWatch>,
    zone: ZoneId = ZoneId.systemDefault()
): DayWatches {
    fun Long.isOnDate() = Instant.ofEpochMilli(this).atZone(zone).toLocalDate() == date

    // A legacy watch has no date, so it belongs to no day.
    val movieItems = movies.mapNotNull { entry ->
        entry.watchedAt?.takeIf { it.isOnDate() }?.let { DayItem.MovieWatch(entry, it) }
    }
    val showItems = episodes
        .filter { it.watchedAt.isOnDate() }
        .groupBy { it.show.id }
        .values
        .map { group ->
            DayItem.ShowWatch(
                show = group.first().show,
                episodes = group.map { it.episode }.distinct().sorted(),
                at = group.minOf { it.watchedAt }
            )
        }
    // Ties (bulk-marked episodes share an instant) fall back to the title so the order never flickers.
    val items = (movieItems + showItems).sortedWith(
        compareBy<DayItem> { it.at }.thenBy {
            when (it) {
                is DayItem.MovieWatch -> it.entry.movie.title
                is DayItem.ShowWatch -> it.show.name
            }
        }
    )
    return DayWatches(items)
}

/** Groups episodes into runs of consecutive numbers within a season: 1,2,3,5 of season 1 is 1-3 and 5. */
fun episodeRuns(episodes: List<EpisodeRef>): List<EpisodeRun> {
    val runs = mutableListOf<EpisodeRun>()
    episodes.distinct().sorted().forEach { ref ->
        val last = runs.lastOrNull()
        if (last != null && last.season == ref.season && ref.episode == last.to + 1) {
            runs[runs.lastIndex] = last.copy(to = ref.episode)
        } else {
            runs += EpisodeRun(ref.season, ref.episode, ref.episode)
        }
    }
    return runs
}
