package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.parseReleaseDate

@Composable
fun MovieCarouselSection(
    title: String,
    movies: List<Movie>,
    onMovieClick: (Int) -> Unit,
    onSeeAll: (() -> Unit)? = null,
    /** Shows each film's exact release date under its title; meant for rows of films that aren't out yet. */
    showReleaseDate: Boolean = false
) {
    // LazyRow keys must be unique; callers can legitimately pass repeats (e.g. TMDB overlap, rewatches).
    val uniqueMovies = remember(movies) { movies.distinctBy { it.id } }
    val dateFormatter = rememberDateFormatter()
    if (uniqueMovies.isEmpty()) return
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = if (onSeeAll != null) 8.dp else 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (onSeeAll != null) {
                TextButton(onClick = onSeeAll) { Text(stringResource(R.string.common_see_all)) }
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(uniqueMovies, key = { it.id }) { movie ->
                MoviePosterCard(
                    movie = movie,
                    onClick = { onMovieClick(movie.id) },
                    modifier = Modifier.padding(end = 12.dp),
                    subtitle = if (showReleaseDate) parseReleaseDate(movie.releaseDate)?.let { dateFormatter.format(it) } else null
                )
            }
        }
    }
}
