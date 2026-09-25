package com.nemanja.watchlog.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlInfoChip
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

/** Favorite movies with what they say about your taste; lives inside the Library tab. */
@Composable
fun FavoritesContent(
    onMovieClick: (Int) -> Unit,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> MovieListSkeleton()

            uiState.items.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = stringResource(R.string.favorites_empty_title),
                        message = stringResource(R.string.favorites_empty_message),
                        actionLabel = stringResource(R.string.common_explore),
                        onAction = onExplore
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    item {
                        InsightRow(
                            title = stringResource(R.string.favorites_top_genres),
                            labels = uiState.topGenres.map { (name, count) -> "$name ($count)" }
                        )
                        InsightRow(
                            title = stringResource(R.string.favorites_directors),
                            labels = uiState.topDirectors.map { "${it.person.name} (${it.movieCount})" }
                        )
                        InsightRow(
                            title = stringResource(R.string.favorites_actors),
                            labels = uiState.topActors.map { "${it.person.name} (${it.movieCount})" }
                        )
                        // Air between the last row of chips and the first movie.
                        if (uiState.topGenres.isNotEmpty() || uiState.topDirectors.isNotEmpty() || uiState.topActors.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                    items(uiState.items, key = { it.movie.id }) { item ->
                        MovieListRow(
                            movie = item.movie,
                            onClick = { onMovieClick(item.movie.id) },
                            modifier = Modifier.animateItem(),
                            trailingContent = {
                                WlIconButton(
                                    icon = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.favorites_remove),
                                    onClick = { viewModel.remove(item.movie.id) },
                                    tint = MaterialTheme.wl.textMuted,
                                    filled = true
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

/** A titled row of read-only chips, shown only when there is something to show. */
@Composable
private fun InsightRow(title: String, labels: List<String>) {
    if (labels.isEmpty()) return
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.wl.textSecondary,
        modifier = Modifier.padding(start = WlDimens.screenPadding, top = 16.dp, bottom = 8.dp)
    )
    // No item keys: two different people can share a name.
    LazyRow(
        contentPadding = PaddingValues(horizontal = WlDimens.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(labels) { label -> WlInfoChip(label) }
    }
}
