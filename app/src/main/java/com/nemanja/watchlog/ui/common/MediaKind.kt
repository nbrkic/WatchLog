package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.asMovie
import com.nemanja.watchlog.ui.designsystem.WlSegmented
import com.nemanja.watchlog.ui.theme.WlDimens
import kotlinx.coroutines.flow.MutableStateFlow

/** Which of the two catalogs a screen is showing; Discover, Watchlist and Library each have a switch for it. */
enum class MediaKind { MOVIES, SHOWS }

/**
 * Lets a button on another screen ("Explore shows" on an empty list) ask Discover to open on one side of its
 * switch. Discover applies the request and clears it, so it never fires twice.
 */
object DiscoverKindRequests {
    val pending = MutableStateFlow<MediaKind?>(null)
}

@Composable
fun MediaKindSwitch(
    selected: MediaKind,
    onSelect: (MediaKind) -> Unit,
    modifier: Modifier = Modifier
) {
    WlSegmented(
        options = listOf(
            MediaKind.MOVIES to stringResource(R.string.media_movies),
            MediaKind.SHOWS to stringResource(R.string.media_shows)
        ),
        selected = selected,
        onSelect = onSelect,
        modifier = modifier.padding(horizontal = WlDimens.screenPadding, vertical = 4.dp)
    )
}

/**
 * Lists of shows reuse the movie list widgets (rows, posters, carousels, paging). This gives a show the shape
 * they draw: its name as the title, its first air date as the release date. The id stays the show's id, so the
 * screen that owns the list must route the click to a show, not a movie.
 */
fun TvShow.asListItem(): Movie = asMovie()
