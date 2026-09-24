package com.nemanja.watchlog.domain.model

data class WatchedEntry(
    val id: Long,
    val movie: Movie,
    val watchedAt: Long,
    val notes: String?,
    val rating: Double?,
    val review: String?,
    val session: WatchSession? = null
)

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
