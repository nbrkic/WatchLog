package com.nemanja.watchlog.ui.category

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.TvCategory
import com.nemanja.watchlog.ui.common.PagedMovieList
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlTabRow
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

@StringRes
private fun TvCategory.titleRes(): Int = when (this) {
    TvCategory.TRENDING_DAY, TvCategory.TRENDING_WEEK -> R.string.cat_trending_shows
    TvCategory.POPULAR -> R.string.home_popular_shows
    TvCategory.TOP_RATED -> R.string.discover_top_rated_shows
    TvCategory.NEW -> R.string.discover_new_shows
    TvCategory.UPCOMING -> R.string.discover_upcoming_shows
}

/** The full list behind a shows "see all" button, with a quick watchlist toggle on every row. */
@Composable
fun TvCategoryScreen(
    onBack: () -> Unit,
    onShowClick: (Int) -> Unit,
    viewModel: TvCategoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDated = uiState.category == TvCategory.UPCOMING || uiState.category == TvCategory.NEW
    val items = remember(uiState.shows) { uiState.shows.map { it.asListItem() } }

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = stringResource(uiState.category.titleRes()), onBack = onBack)

        if (uiState.isTrending) {
            WlTabRow(
                labels = listOf(stringResource(R.string.cat_today), stringResource(R.string.cat_this_week)),
                selectedIndex = if (uiState.category == TvCategory.TRENDING_DAY) 0 else 1,
                onSelect = { index ->
                    viewModel.setCategory(if (index == 0) TvCategory.TRENDING_DAY else TvCategory.TRENDING_WEEK)
                },
                modifier = Modifier.padding(horizontal = WlDimens.screenPadding)
            )
        }

        PagedMovieList(
            movies = items,
            isLoading = uiState.isLoading,
            isLoadingMore = uiState.isLoadingMore,
            hasLoaded = !uiState.isLoading && uiState.error == null,
            error = uiState.error,
            emptyText = stringResource(R.string.cat_empty),
            onRetry = viewModel::retry,
            onLoadMore = viewModel::loadNextPage,
            onMovieClick = onShowClick,
            showFullDate = isDated,
            trailingContent = { item ->
                val inWatchlist = item.id in uiState.watchlistIds
                WlIconButton(
                    icon = if (inWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(if (inWatchlist) R.string.cat_remove_watchlist else R.string.details_add_watchlist),
                    onClick = { uiState.shows.firstOrNull { it.id == item.id }?.let(viewModel::toggleWatchlist) },
                    tint = if (inWatchlist) MaterialTheme.wl.primary else MaterialTheme.wl.textSecondary,
                    filled = true
                )
            }
        )
    }
}
