package com.nemanja.watchlog.ui.watchlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchlistItem
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.watched.WatchEntrySheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    onMovieClick: (Int) -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var loggingItem by remember { mutableStateOf<WatchlistItem?>(null) }

    loggingItem?.let { item ->
        WatchEntrySheet(
            title = stringResource(R.string.watch_sheet_title_new),
            initial = WatchEntryDraft.forToday(),
            runtimeMinutes = item.movie.runtime,
            onSave = { draft ->
                viewModel.logWatch(item, draft)
                loggingItem = null
            },
            onDismiss = { loggingItem = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.watchlist_title)) },
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.common_sort))
                        }
                        DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.watchlist_sort_date_added)) },
                                onClick = { viewModel.setSortOrder(WatchlistSortOrder.DATE_ADDED); sortMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.discover_sort_release_date)) },
                                onClick = { viewModel.setSortOrder(WatchlistSortOrder.RELEASE_DATE); sortMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_rating)) },
                                onClick = { viewModel.setSortOrder(WatchlistSortOrder.RATING); sortMenuExpanded = false }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (uiState.availableGenres.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedGenreId == null,
                            onClick = { viewModel.setGenreFilter(null) },
                            label = { Text(stringResource(R.string.common_all)) },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(uiState.availableGenres, key = { it.first }) { (id, name) ->
                        FilterChip(
                            selected = uiState.selectedGenreId == id,
                            onClick = { viewModel.setGenreFilter(if (uiState.selectedGenreId == id) null else id) },
                            label = { Text(name) },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.watchlist_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(uiState.items, key = { it.movie.id }) { item ->
                            WatchlistRow(
                                item = item,
                                onClick = { onMovieClick(item.movie.id) },
                                onMarkWatched = { loggingItem = item },
                                onRemove = { viewModel.remove(item.movie.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchlistRow(
    item: WatchlistItem,
    onClick: () -> Unit,
    onMarkWatched: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    MovieListRow(
        movie = item.movie,
        onClick = onClick,
        modifier = modifier,
        trailingContent = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onMarkWatched) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.watchlist_mark_watched),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.common_remove),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}
