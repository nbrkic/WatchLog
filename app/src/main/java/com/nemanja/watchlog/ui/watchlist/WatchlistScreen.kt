package com.nemanja.watchlog.ui.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchlistItem
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import androidx.compose.material3.Text
import com.nemanja.watchlog.ui.designsystem.WlDropdownMenu
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlFilterChip
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlMenuItem
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.wl
import com.nemanja.watchlog.ui.watched.WatchEntrySheet

@Composable
fun WatchlistScreen(
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    onExplore: () -> Unit,
    onExploreShows: () -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel(),
    tvViewModel: TvWatchlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tvState by tvViewModel.uiState.collectAsState()
    var kind by rememberSaveable { mutableStateOf(MediaKind.MOVIES) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    // Each side keeps its own sort order; the one menu in the top bar drives whichever is showing.
    val currentSort = if (kind == MediaKind.MOVIES) uiState.sortOrder else tvState.sortOrder
    val setSort: (WatchlistSortOrder) -> Unit = { order ->
        if (kind == MediaKind.MOVIES) viewModel.setSortOrder(order) else tvViewModel.setSortOrder(order)
        sortMenuExpanded = false
    }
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

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = stringResource(R.string.watchlist_title),
            actions = {
                Box {
                    WlIconButton(
                        icon = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = stringResource(R.string.common_sort),
                        onClick = { sortMenuExpanded = true },
                        tint = MaterialTheme.wl.textPrimary,
                        filled = true
                    )
                    WlDropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        WlMenuItem(
                            text = stringResource(R.string.watchlist_sort_date_added),
                            selected = currentSort == WatchlistSortOrder.DATE_ADDED,
                            onClick = { setSort(WatchlistSortOrder.DATE_ADDED) }
                        )
                        WlMenuItem(
                            text = stringResource(R.string.discover_sort_release_date),
                            selected = currentSort == WatchlistSortOrder.RELEASE_DATE,
                            onClick = { setSort(WatchlistSortOrder.RELEASE_DATE) }
                        )
                        WlMenuItem(
                            text = stringResource(R.string.common_rating),
                            selected = currentSort == WatchlistSortOrder.RATING,
                            onClick = { setSort(WatchlistSortOrder.RATING) }
                        )
                    }
                }
            }
        )
        MediaKindSwitch(selected = kind, onSelect = { kind = it })

        if (kind == MediaKind.SHOWS) {
            TvWatchlistContent(onShowClick = onShowClick, onExplore = onExploreShows, viewModel = tvViewModel)
            return@Column
        }

        if (uiState.availableGenres.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                item {
                    WlFilterChip(
                        selected = uiState.selectedGenreId == null,
                        onClick = { viewModel.setGenreFilter(null) },
                        label = stringResource(R.string.common_all)
                    )
                }
                items(uiState.availableGenres, key = { it.first }) { (id, name) ->
                    WlFilterChip(
                        selected = uiState.selectedGenreId == id,
                        onClick = { viewModel.setGenreFilter(if (uiState.selectedGenreId == id) null else id) },
                        label = name
                    )
                }
            }
        }

        when {
            uiState.isLoading -> MovieListSkeleton()

            uiState.items.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = stringResource(R.string.watchlist_empty_title),
                        message = stringResource(R.string.watchlist_empty_message),
                        actionLabel = stringResource(R.string.common_explore),
                        onAction = onExplore
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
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
            // Compact actions instead of big buttons: mark as watched (accent) and remove (muted).
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WlIconButton(
                    icon = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.watchlist_mark_watched),
                    onClick = onMarkWatched,
                    tint = MaterialTheme.wl.primary,
                    filled = true
                )
                WlIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.common_remove),
                    onClick = onRemove,
                    tint = MaterialTheme.wl.textMuted,
                    filled = true
                )
            }
        }
    )
}
