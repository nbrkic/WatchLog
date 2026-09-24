package com.nemanja.watchlog.ui.daywatches

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.DayItem
import com.nemanja.watchlog.domain.model.EpisodeRun
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * One day of watching: the date on top, how much was watched, then every movie and every show (with the episodes
 * of it that were watched) in the order they were watched. Opened from a day in the streak calendar.
 */
@Composable
fun DayWatchesScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    viewModel: DayWatchesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(uiState.date, locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(uiState.date)
    }
    val watches = uiState.watches

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = dateText, onBack = onBack)

        when {
            uiState.isLoading -> Unit

            watches.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(icon = Icons.Outlined.EventBusy, title = stringResource(R.string.day_empty))
            }

            else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item(key = "summary") { DaySummary(movies = watches.movieCount, episodes = watches.episodeCount) }
                items(
                    watches.items,
                    key = {
                        when (it) {
                            is DayItem.MovieWatch -> "movie-${it.entry.id}"
                            is DayItem.ShowWatch -> "show-${it.show.id}"
                        }
                    }
                ) { item ->
                    when (item) {
                        is DayItem.MovieWatch -> MovieWatchRow(item, onClick = { onMovieClick(item.entry.movie.id) })
                        is DayItem.ShowWatch -> ShowWatchRow(item, onClick = { onShowClick(item.show.id) })
                    }
                }
            }
        }
    }
}

/** "2 movies · 5 episodes", leaving out whichever there is none of. */
@Composable
private fun DaySummary(movies: Int, episodes: Int) {
    val parts = buildList {
        if (movies > 0) add(pluralStringResource(R.plurals.collections_movie_count, movies, movies))
        if (episodes > 0) add(pluralStringResource(R.plurals.tv_episode_count, episodes, episodes))
    }
    Text(
        text = parts.joinToString(" · "),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.wl.primary,
        modifier = Modifier.padding(start = WlDimens.screenPadding, end = WlDimens.screenPadding, bottom = 8.dp)
    )
}

@Composable
private fun MovieWatchRow(item: DayItem.MovieWatch, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    val rating = item.entry.rating
    MovieListRow(
        movie = item.entry.movie,
        onClick = onClick,
        trailingContent = if (rating != null) {
            {
                // The user's own rating uses its own blue, so it is never mistaken for TMDB's.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${formatRating(rating)}/10",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.personalRating,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        } else null
    )
}

/** A show and which of its episodes were watched that day, as runs: "S1 E1–3, S1 E5". */
@Composable
private fun ShowWatchRow(item: DayItem.ShowWatch, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoviePosterImage(
            posterPath = item.show.posterPath,
            contentDescription = item.show.name,
            size = TmdbImageSize.POSTER_SMALL,
            modifier = Modifier.width(68.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.height(102.dp).weight(1f), verticalArrangement = Arrangement.Top) {
            Text(
                text = item.show.name,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = pluralStringResource(R.plurals.tv_episode_count, item.episodes.size, item.episodes.size),
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = item.runs.map { it.label() }.joinToString(", "),
                style = MaterialTheme.typography.labelLarge,
                color = c.primary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/** "S2 E4", "S2 E4–6". */
@Composable
private fun EpisodeRun.label(): String =
    if (from == to) stringResource(R.string.tv_episode_run_single, season, from)
    else stringResource(R.string.tv_episode_run, season, from, to)
