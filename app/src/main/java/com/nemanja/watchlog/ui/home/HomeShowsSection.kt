package com.nemanja.watchlog.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.ui.common.MoviePosterCard
import com.nemanja.watchlog.ui.common.SectionHeader
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.theme.WlDimens

/** Shows already started: each one says which episode comes next, so getting back into a series is one tap. */
@Composable
fun ContinueWatchingSection(
    items: List<TvLibraryItem>,
    onShowClick: (Int) -> Unit
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(top = WlDimens.sectionGap)) {
        SectionHeader(title = stringResource(R.string.home_continue_watching))
        LazyRow(
            modifier = Modifier.padding(top = WlDimens.titleGap),
            contentPadding = PaddingValues(horizontal = WlDimens.screenPadding)
        ) {
            items(items, key = { it.show.id }) { item ->
                val poster = remember(item.show) { item.show.asListItem() }
                val next = item.progress.next
                MoviePosterCard(
                    movie = poster,
                    onClick = { onShowClick(item.show.id) },
                    modifier = Modifier.padding(end = 12.dp),
                    subtitle = next?.let { stringResource(R.string.tv_next_episode, it.season, it.episode) }
                )
            }
        }
    }
}
