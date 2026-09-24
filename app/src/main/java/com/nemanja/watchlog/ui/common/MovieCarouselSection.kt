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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.parseReleaseDate
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

/** A section title with an optional "See all" on the right; used above every carousel. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = WlDimens.screenPadding, end = if (onSeeAll != null) 8.dp else WlDimens.screenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.wl.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAll != null) {
            WlTextButton(onClick = onSeeAll) {
                Text(stringResource(R.string.common_see_all), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun MovieCarouselSection(
    title: String,
    movies: List<Movie>,
    onMovieClick: (Int) -> Unit,
    onSeeAll: (() -> Unit)? = null,
    /** Shows each film's exact release date under its title; meant for rows of films that aren't out yet. */
    showReleaseDate: Boolean = false,
    /** Space above the section; the screen decides how far it sits from what is above. */
    topSpacing: Dp = WlDimens.sectionGap
) {
    // LazyRow keys must be unique; callers can legitimately pass repeats (e.g. TMDB overlap, rewatches).
    val uniqueMovies = remember(movies) { movies.distinctBy { it.id } }
    val dateFormatter = rememberDateFormatter()
    if (uniqueMovies.isEmpty()) return
    Column(modifier = Modifier.padding(top = topSpacing)) {
        SectionHeader(title = title, onSeeAll = onSeeAll)
        LazyRow(
            modifier = Modifier.padding(top = if (onSeeAll != null) 4.dp else WlDimens.titleGap),
            contentPadding = PaddingValues(horizontal = WlDimens.screenPadding)
        ) {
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
