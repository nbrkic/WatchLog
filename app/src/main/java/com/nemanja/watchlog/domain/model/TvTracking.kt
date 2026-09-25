package com.nemanja.watchlog.domain.model

data class TvWatchlistItem(
    val show: TvShow,
    val addedAt: Long
)

data class TvFavoriteItem(
    val show: TvShow,
    val addedAt: Long
)

/** The watched episodes of one show: those with a date, and the legacy ones (watched a while ago, date unknown). */
data class EpisodeWatches(
    val dated: Map<EpisodeRef, Long> = emptyMap(),
    val legacy: Set<EpisodeRef> = emptySet()
) {
    val all: Set<EpisodeRef> get() = dated.keys + legacy
}

/** The user's own verdict on a show; both parts are optional. */
data class TvShowNote(
    val rating: Double?,
    val review: String?
)

/** A show the user has started watching, with how far along they are. */
data class TvLibraryItem(
    val show: TvShow,
    /** Null until the show's details were opened once; progress can only be counted, not measured, without it. */
    val structure: ShowStructure?,
    val watched: Set<EpisodeRef>,
    /** When an episode of this show was last marked, epoch millis. */
    val lastWatchedAt: Long,
    val note: TvShowNote?,
    /** Typical episode length in minutes, when known; what watch time is measured with. */
    val episodeRuntime: Int? = null
) {
    val progress: ShowProgress = computeProgress(structure, watched)
}
