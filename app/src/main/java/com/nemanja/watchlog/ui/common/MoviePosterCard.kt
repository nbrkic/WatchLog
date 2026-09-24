package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

/** Compact vertical poster card used in horizontal rows (similar movies, carousels). */
@Composable
fun MoviePosterCard(movie: Movie, onClick: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier = modifier.width(124.dp).clickable(onClick = onClick)) {
        MoviePosterImage(
            posterPath = movie.posterPath,
            contentDescription = movie.title,
            size = TmdbImageSize.POSTER_MEDIUM,
            modifier = Modifier.shadow(elevation = 2.dp, shape = WlShapes.poster, clip = false)
        )
        Text(
            text = movie.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.wl.textPrimary,
            // Always reserve two lines: a row is as tall as its tallest visible card, so without this the
            // content below a carousel jumps up and down while scrolling past one-line and two-line titles.
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.wl.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
