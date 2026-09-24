package com.nemanja.watchlog.ui.category

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.MaterialTheme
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
import com.nemanja.watchlog.ui.designsystem.WlDropdownMenu
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlMenuItem
import com.nemanja.watchlog.ui.designsystem.WlTabRow
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

@StringRes
private fun MovieCategory.titleRes(): Int = when (this) {
    MovieCategory.TRENDING_DAY, MovieCategory.TRENDING_WEEK -> R.string.cat_trending
    MovieCategory.POPULAR -> R.string.home_popular
    MovieCategory.TOP_RATED -> R.string.discover_top_rated
    MovieCategory.NOW_PLAYING -> R.string.discover_now_playing
    MovieCategory.UPCOMING -> R.string.discover_upcoming
}

/** The full list behind a "see all" button, with a quick watchlist toggle on every row. */
@Composable
fun MovieCategoryScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: MovieCategoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val isUpcoming = uiState.category == MovieCategory.UPCOMING

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = stringResource(uiState.category.titleRes()),
            onBack = onBack,
            actions = {
                if (isUpcoming) {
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
                                text = stringResource(R.string.cat_sort_soonest),
                                selected = uiState.upcomingSort == UpcomingSort.SOONEST,
                                onClick = { viewModel.setUpcomingSort(UpcomingSort.SOONEST); sortMenuExpanded = false }
                            )
                            WlMenuItem(
                                text = stringResource(R.string.cat_sort_anticipated),
                                selected = uiState.upcomingSort == UpcomingSort.MOST_ANTICIPATED,
                                onClick = { viewModel.setUpcomingSort(UpcomingSort.MOST_ANTICIPATED); sortMenuExpanded = false }
                            )
                        }
                    }
                }
            }
        )

        if (uiState.isTrending) {
            WlTabRow(
                labels = listOf(stringResource(R.string.cat_today), stringResource(R.string.cat_this_week)),
                selectedIndex = if (uiState.category == MovieCategory.TRENDING_DAY) 0 else 1,
                onSelect = { index ->
                    viewModel.setCategory(if (index == 0) MovieCategory.TRENDING_DAY else MovieCategory.TRENDING_WEEK)
                },
                modifier = Modifier.padding(horizontal = WlDimens.screenPadding)
            )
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
                WlIconButton(
                    icon = if (inWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (inWatchlist) R.string.cat_remove_watchlist else R.string.details_add_watchlist
                    ),
                    onClick = { viewModel.toggleWatchlist(movie) },
                    tint = if (inWatchlist) MaterialTheme.wl.primary else MaterialTheme.wl.textSecondary,
                    filled = true
                )
            }
        )
    }
}
