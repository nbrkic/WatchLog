package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.ui.theme.wl
import java.util.Locale

/** Poster width of a list row; the height follows the 2:3 ratio (102dp). */
private val RowPosterWidth = 68.dp

/**
 * A movie in a list: poster, title, year, TMDB rating and runtime. No card around it - spacing separates
 * rows - and a slot on the right for whatever the screen needs (add, remove, edit...).
 */
@Composable
fun MovieListRow(
    movie: Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Replaces the release year, e.g. with the exact date of a film that is not out yet. */
    dateText: String? = null,
    /** Extra lines directly under the rating and runtime (e.g. why a movie was recommended); the row grows to fit. */
    detailContent: (@Composable ColumnScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val c = MaterialTheme.wl
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoviePosterImage(
            posterPath = movie.posterPath,
            contentDescription = movie.title,
            size = TmdbImageSize.POSTER_SMALL,
            modifier = Modifier.width(RowPosterWidth)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.heightIn(min = RowPosterWidth * 1.5f).weight(1f), verticalArrangement = Arrangement.Top) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val year = dateText ?: movie.releaseDate?.take(4).orEmpty()
            if (year.isNotBlank()) {
                Text(
                    text = year,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            val runtime = movie.runtime?.takeIf { it > 0 }?.let { "${it / 60}h ${it % 60}m" }
            if (movie.voteAverage > 0 || runtime != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    if (movie.voteAverage > 0) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", movie.voteAverage),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.textPrimary
                        )
                    }
                    if (movie.voteAverage > 0 && runtime != null) {
                        Text(text = "  •  ", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                    }
                    if (runtime != null) {
                        Text(text = runtime, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                    }
                }
            }
            detailContent?.invoke(this)
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}
