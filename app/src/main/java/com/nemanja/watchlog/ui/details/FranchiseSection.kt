package com.nemanja.watchlog.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.FranchiseEntry
import com.nemanja.watchlog.domain.model.FranchiseTimeline
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

private val CardWidth = 110.dp

/**
 * The films of the franchise the open film belongs to, in release order, with the open one marked and the ones the
 * user has already watched ticked. The row opens scrolled so the open film is in view, with one earlier film before it.
 */
@Composable
internal fun FranchiseSection(
    timeline: FranchiseTimeline,
    watchedMovieIds: Set<Int>,
    onMovieClick: (Int) -> Unit
) {
    val watched = timeline.watchedCount(watchedMovieIds)
    val currentIndex = timeline.entries.indexOfFirst { it.isCurrent }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0))
    DetailSection(stringResource(R.string.details_franchise)) {
        Text(
            text = stringResource(R.string.details_franchise_summary, timeline.name, watched, timeline.entries.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.wl.textSecondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        LazyRow(state = listState) {
            items(timeline.entries, key = { it.movie.id }) { entry ->
                FranchiseCard(
                    entry = entry,
                    watched = entry.movie.id in watchedMovieIds,
                    onClick = { onMovieClick(entry.movie.id) }
                )
            }
        }
    }
}

@Composable
private fun FranchiseCard(entry: FranchiseEntry, watched: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    val movie = entry.movie
    Column(
        modifier = Modifier
            .padding(end = 12.dp)
            .width(CardWidth)
            // The open film is where the user already is, so it does not open itself again.
            .clickable(enabled = !entry.isCurrent, onClick = onClick)
    ) {
        // Every poster sits inside the same 3dp margin; only the open film's margin is filled with a ring.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (entry.isCurrent) Modifier.border(2.dp, c.primary, WlShapes.poster) else Modifier)
                .padding(3.dp)
        ) {
            MoviePosterImage(
                posterPath = movie.posterPath,
                contentDescription = movie.title,
                size = TmdbImageSize.POSTER_MEDIUM,
                modifier = Modifier.fillMaxWidth()
            )
            if (watched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(c.background.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.watched_title),
                        tint = c.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Text(
            text = movie.title,
            style = MaterialTheme.typography.labelLarge,
            color = if (entry.isCurrent) c.primary else c.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = movie.releaseDate?.take(4)?.takeIf { it.length == 4 } ?: stringResource(R.string.details_franchise_no_date),
            style = MaterialTheme.typography.bodySmall,
            color = c.textMuted
        )
        if (entry.isCurrent) {
            Text(
                text = stringResource(R.string.details_franchise_current),
                style = MaterialTheme.typography.labelSmall,
                color = c.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
