package com.nemanja.watchlog.ui.watched

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.ui.common.CollapsingHeaderLayout
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.formatMillis
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.designsystem.WlDropdownButton
import com.nemanja.watchlog.ui.designsystem.WlDropdownMenu
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlMenuItem
import com.nemanja.watchlog.ui.designsystem.WlSearchField
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

/** The watch history, without its own top bar: it lives inside the Library tab. */
@Composable
fun WatchedContent(
    onMovieClick: (Int) -> Unit,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WatchedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var genreMenuExpanded by remember { mutableStateOf(false) }
    var yearMenuExpanded by remember { mutableStateOf(false) }
    var ratingMenuExpanded by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WatchedEntry?>(null) }
    val listState = rememberLazyListState()

    editingEntry?.let { entry ->
        WatchEntrySheet(
            title = entry.movie.title,
            initial = WatchEntryDraft.from(entry),
            runtimeMinutes = entry.movie.runtime,
            onDismiss = { editingEntry = null },
            onSave = { draft ->
                viewModel.updateEntry(entry.id, draft)
                editingEntry = null
            },
            onDelete = {
                viewModel.deleteEntry(entry.id)
                editingEntry = null
            }
        )
    }

    // The search field and filters slide away while the list is scrolled down and return on the first scroll up.
    CollapsingHeaderLayout(
        listState = listState,
        pinned = uiState.isLoading || uiState.items.isEmpty(),
        modifier = modifier.fillMaxSize(),
        header = {
            Column {
                WlSearchField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onQueryChanged,
                    placeholder = stringResource(R.string.watched_search_hint),
                    modifier = Modifier.padding(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = WlDimens.screenPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val genreLabel = uiState.availableGenres.firstOrNull { it.first == uiState.selectedGenreId }?.second
                    Box {
                        WlDropdownButton(
                            label = genreLabel ?: stringResource(R.string.discover_genre),
                            active = genreLabel != null,
                            onClick = { genreMenuExpanded = true }
                        )
                        WlDropdownMenu(expanded = genreMenuExpanded, onDismissRequest = { genreMenuExpanded = false }) {
                            WlMenuItem(
                                text = stringResource(R.string.common_all),
                                selected = uiState.selectedGenreId == null,
                                onClick = { viewModel.setGenreFilter(null); genreMenuExpanded = false }
                            )
                            uiState.availableGenres.forEach { (id, name) ->
                                WlMenuItem(
                                    text = name,
                                    selected = uiState.selectedGenreId == id,
                                    onClick = { viewModel.setGenreFilter(id); genreMenuExpanded = false }
                                )
                            }
                        }
                    }
                    Box {
                        WlDropdownButton(
                            label = uiState.selectedYear ?: stringResource(R.string.watched_filter_year),
                            active = uiState.selectedYear != null,
                            onClick = { yearMenuExpanded = true }
                        )
                        WlDropdownMenu(expanded = yearMenuExpanded, onDismissRequest = { yearMenuExpanded = false }) {
                            WlMenuItem(
                                text = stringResource(R.string.common_all),
                                selected = uiState.selectedYear == null,
                                onClick = { viewModel.setYearFilter(null); yearMenuExpanded = false }
                            )
                            uiState.availableYears.forEach { year ->
                                WlMenuItem(
                                    text = year,
                                    selected = uiState.selectedYear == year,
                                    onClick = { viewModel.setYearFilter(year); yearMenuExpanded = false }
                                )
                            }
                        }
                    }
                    Box {
                        WlDropdownButton(
                            label = uiState.minRating?.let { "$it+" } ?: stringResource(R.string.common_rating),
                            active = uiState.minRating != null,
                            onClick = { ratingMenuExpanded = true }
                        )
                        WlDropdownMenu(expanded = ratingMenuExpanded, onDismissRequest = { ratingMenuExpanded = false }) {
                            WlMenuItem(
                                text = stringResource(R.string.common_all),
                                selected = uiState.minRating == null,
                                onClick = { viewModel.setMinRatingFilter(null); ratingMenuExpanded = false }
                            )
                            listOf(9, 7, 5, 3).forEach { threshold ->
                                WlMenuItem(
                                    text = "$threshold+",
                                    selected = uiState.minRating == threshold,
                                    onClick = { viewModel.setMinRatingFilter(threshold); ratingMenuExpanded = false }
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f))
                    Box {
                        WlIconButton(
                            icon = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = stringResource(R.string.common_sort),
                            onClick = { sortMenuExpanded = true },
                            tint = MaterialTheme.wl.textSecondary
                        )
                        WlDropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                            WlMenuItem(
                                text = stringResource(R.string.watched_newest),
                                selected = uiState.sortOrder == WatchedSortOrder.NEWEST,
                                onClick = { viewModel.setSortOrder(WatchedSortOrder.NEWEST); sortMenuExpanded = false }
                            )
                            WlMenuItem(
                                text = stringResource(R.string.watched_oldest),
                                selected = uiState.sortOrder == WatchedSortOrder.OLDEST,
                                onClick = { viewModel.setSortOrder(WatchedSortOrder.OLDEST); sortMenuExpanded = false }
                            )
                        }
                    }
                }
            }
        },
        content = {
            when {
                uiState.isLoading -> MovieListSkeleton()

                uiState.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WlEmptyState(
                            icon = Icons.Outlined.Movie,
                            title = stringResource(R.string.watched_empty_title),
                            message = stringResource(R.string.watched_empty_message),
                            actionLabel = stringResource(R.string.common_explore),
                            onAction = onExplore
                        )
                    }
                }

                else -> {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(uiState.items, key = { it.id }) { entry ->
                            WatchedRow(
                                entry = entry,
                                rewatchCount = uiState.rewatchCounts[entry.movie.id] ?: 1,
                                onClick = { onMovieClick(entry.movie.id) },
                                onEdit = { editingEntry = entry },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun WatchedRow(
    entry: WatchedEntry,
    rewatchCount: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = rememberDateFormatter()
    val c = MaterialTheme.wl
    MovieListRow(
        movie = entry.movie,
        onClick = onClick,
        modifier = modifier,
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = entry.watchedAt?.let { dateFormatter.formatMillis(it) } ?: stringResource(R.string.watched_legacy_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted
                )
                if (rewatchCount > 1) {
                    Text(
                        text = stringResource(R.string.watched_times, rewatchCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }
                if (entry.rating != null) {
                    // The user's own rating uses its own blue, so it is never mistaken for TMDB's.
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = c.personalRating,
                            modifier = Modifier.size(14.dp).padding(end = 0.dp)
                        )
                        Text(
                            text = "${formatRating(entry.rating)}/10",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.personalRating,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                WlIconButton(
                    icon = Icons.Outlined.EditNote,
                    contentDescription = stringResource(R.string.watched_edit_entry),
                    onClick = onEdit,
                    tint = c.textSecondary
                )
            }
        }
    )
}
