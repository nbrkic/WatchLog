package com.nemanja.watchlog.domain.model

/** A place in a show: season and episode number. Ordered the way the show is watched. */
data class EpisodeRef(val season: Int, val episode: Int) : Comparable<EpisodeRef> {
    override fun compareTo(other: EpisodeRef): Int =
        if (season != other.season) season.compareTo(other.season) else episode.compareTo(other.episode)
}

/**
 * What progress needs to know about a show without holding its episodes: how many each season has, and how far
 * the show has aired. Nothing is watchable beyond [lastAired].
 */
data class ShowStructure(
    /** Regular seasons (1 and up) and how many episodes each one has. */
    val seasonEpisodeCounts: Map<Int, Int>,
    val lastAired: EpisodeRef?
) {
    /** Every episode that has aired, in watching order. */
    val airedEpisodes: List<EpisodeRef>
        get() {
            val last = lastAired ?: return emptyList()
            return seasonEpisodeCounts.toSortedMap().flatMap { (season, count) ->
                (1..count).map { EpisodeRef(season, it) }
            }.filter { it <= last }
        }

    /** The aired episodes of one season. */
    fun airedIn(season: Int): List<EpisodeRef> = airedEpisodes.filter { it.season == season }
}

/** Where someone is in a show. [aired] is 0 while the structure is unknown or nothing has aired yet. */
data class ShowProgress(
    val watched: Int,
    val aired: Int,
    /** The first aired episode not watched yet, in watching order; null when caught up or unknown. */
    val next: EpisodeRef?
) {
    val isStarted: Boolean get() = watched > 0

    /** Watched everything that has aired so far (a show still airing can be "completed" until the next episode). */
    val isCompleted: Boolean get() = aired > 0 && watched >= aired

    val fraction: Float get() = if (aired > 0) (watched.toFloat() / aired).coerceIn(0f, 1f) else 0f
}

/** Only aired episodes count: a ref outside the structure (a special, an episode TMDB dropped) is ignored. */
fun computeProgress(structure: ShowStructure?, watched: Set<EpisodeRef>): ShowProgress {
    if (structure == null) return ShowProgress(watched = watched.size, aired = 0, next = null)
    val aired = structure.airedEpisodes
    val watchedAired = aired.count { it in watched }
    return ShowProgress(watched = watchedAired, aired = aired.size, next = aired.firstOrNull { it !in watched })
}

/** "1:7,2:13" - the form in which the season structure is kept in the local cache. */
fun encodeSeasonCounts(counts: Map<Int, Int>): String =
    counts.toSortedMap().entries.joinToString(",") { "${it.key}:${it.value}" }

fun decodeSeasonCounts(raw: String?): Map<Int, Int> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split(",").mapNotNull { part ->
        val (season, count) = part.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
        val s = season.toIntOrNull() ?: return@mapNotNull null
        val c = count.toIntOrNull() ?: return@mapNotNull null
        s to c
    }.toMap()
}
