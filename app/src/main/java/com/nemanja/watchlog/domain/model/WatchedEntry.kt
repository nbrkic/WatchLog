package com.nemanja.watchlog.domain.model

data class WatchedEntry(
    val id: Long,
    val movie: Movie,
    /**
     * When it was watched, epoch millis; null for a **legacy watch**: something watched a while ago, with no date
     * known. It is in the watched list like any other, but it has no place in time, so it never counts toward the
     * streak, a day, a month's recap or a per-month statistic.
     */
    val watchedAt: Long?,
    val notes: String?,
    val rating: Double?,
    val review: String?,
    val session: WatchSession? = null,
    /** When the entry was added to the app, epoch millis; what orders legacy watches among themselves. */
    val recordedAt: Long = 0L
) {
    val isLegacy: Boolean get() = watchedAt == null
}

/** Optional start/end of one sitting, as epoch millis; either end can be unknown. */
data class WatchSession(val startAt: Long?, val endAt: Long?) {
    /** Only known when both ends are and they are in order; anything else can't be trusted as a duration. */
    val durationMinutes: Int?
        get() = if (startAt != null && endAt != null && endAt > startAt) ((endAt - startAt) / 60_000).toInt() else null
}

/**
 * What this watch adds to "total watch time": the logged session when it is complete (it reflects
 * what the user actually sat through), otherwise the movie's runtime, otherwise nothing.
 */
val WatchedEntry.watchMinutes: Int
    get() = session?.durationMinutes ?: movie.runtime ?: 0

/** Newest first; a legacy watch (no date) goes after everything dated, the most recently added of them first. */
val NewestFirst: Comparator<WatchedEntry> =
    compareByDescending<WatchedEntry> { it.watchedAt ?: Long.MIN_VALUE }.thenByDescending { it.recordedAt }

/** Oldest first; a legacy watch (no date) comes before everything dated, the earliest added of them first. */
val OldestFirst: Comparator<WatchedEntry> =
    compareBy<WatchedEntry> { it.watchedAt ?: Long.MIN_VALUE }.thenBy { it.recordedAt }
