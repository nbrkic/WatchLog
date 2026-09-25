package com.nemanja.watchlog.ui.tvdetails

import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.ShowProgress
import com.nemanja.watchlog.domain.model.TvEpisode
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.TvShowNote
import com.nemanja.watchlog.domain.model.computeProgress

/** The episodes of one season, fetched the first time the season is opened. */
data class SeasonEpisodes(
    val episodes: List<TvEpisode> = emptyList(),
    val isLoading: Boolean = false,
    val error: ErrorKind? = null
)

data class TvDetailsUiState(
    val isLoading: Boolean = true,
    val details: TvShowDetails? = null,
    val error: ErrorKind? = null,
    val isInWatchlist: Boolean = false,
    val isFavorite: Boolean = false,
    /** Watched episodes and the moment each was watched, epoch millis. */
    val watchedAt: Map<EpisodeRef, Long> = emptyMap(),
    /** Watched a while ago, date unknown: watched all the same, but with no date to show. */
    val legacyWatched: Set<EpisodeRef> = emptySet(),
    val note: TvShowNote? = null,
    /** Season number -> its episodes; a season that was never opened has no entry. */
    val seasons: Map<Int, SeasonEpisodes> = emptyMap()
) {
    val watched: Set<EpisodeRef> get() = watchedAt.keys + legacyWatched

    val progress: ShowProgress? get() = details?.let { computeProgress(it.structure, watched) }
}
