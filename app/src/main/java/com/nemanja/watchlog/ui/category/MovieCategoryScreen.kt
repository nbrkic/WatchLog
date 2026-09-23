package com.nemanja.watchlog.ui.category

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.MovieCategory
import com.nemanja.watchlog.domain.model.UpcomingSort
import com.nemanja.watchlog.ui.common.PagedMovieList

@StringRes
private fun MovieCategory.titleRes(): Int = when (this) {
    MovieCategory.TRENDING_DAY, MovieCategory.TRENDING_WEEK -> R.string.cat_trending
    MovieCategory.POPULAR -> R.string.home_popular
    MovieCategory.TOP_RATED -> R.string.discover_top_rated
    MovieCategory.NOW_PLAYING -> R.string.discover_now_playing
    MovieCategory.UPCOMING -> R.string.discover_upcoming
}

/** The full list behind a "see all" button, with a quick watchlist toggle on every row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieCategoryScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: MovieCategoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val isUpcoming = uiState.category == MovieCategory.UPCOMING

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(uiState.category.titleRes())) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    if (isUpcoming) {
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.common_sort))
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.cat_sort_soonest)) },
                                    onClick = { viewModel.setUpcomingSort(UpcomingSort.SOONEST); sortMenuExpanded = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.cat_sort_anticipated)) },
                                    onClick = { viewModel.setUpcomingSort(UpcomingSort.MOST_ANTICIPATED); sortMenuExpanded = false }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (uiState.isTrending) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    FilterChip(
                        selected = uiState.category == MovieCategory.TRENDING_DAY,
                        onClick = { viewModel.setCategory(MovieCategory.TRENDING_DAY) },
                        label = { Text(stringResource(R.string.cat_today)) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    FilterChip(
                        selected = uiState.category == MovieCategory.TRENDING_WEEK,
                        onClick = { viewModel.setCategory(MovieCategory.TRENDING_WEEK) },
                        label = { Text(stringResource(R.string.cat_this_week)) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            PagedMovieList(
                movies = uiState.movies,
                isLoading = uiState.isLoading,
                isLoadingMore = uiState.isLoadingMore,
                hasLoaded = !uiState.isLoading && uiState.error == null,
                error = uiState.error,
                emptyText = stringResource(R.string.cat_empty),
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadNextPage,
                onMovieClick = onMovieClick,
                showFullDate = isUpcoming,
                trailingContent = { movie ->
                    val inWatchlist = movie.id in uiState.watchlistIds
                    IconButton(onClick = { viewModel.toggleWatchlist(movie) }) {
                        Icon(
                            imageVector = if (inWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = stringResource(
                                if (inWatchlist) R.string.cat_remove_watchlist else R.string.details_add_watchlist
                            ),
                            tint = if (inWatchlist) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                }
            )
        }
    }
}
