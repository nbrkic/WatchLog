package com.nemanja.watchlog.ui.discover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.TvCategory
import com.nemanja.watchlog.ui.common.CarouselsSkeleton
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MovieCarouselSection
import com.nemanja.watchlog.ui.common.PagedMovieList
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.designsystem.WlSearchField
import com.nemanja.watchlog.ui.theme.WlDimens

/** The Shows side of Discover: what is new, what is coming, what is best, and search and filters like movies have. */
@Composable
fun DiscoverShowsContent(
    onShowClick: (Int) -> Unit,
    onOpenCategory: (TvCategory) -> Unit,
    viewModel: DiscoverShowsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showFilterSheet by remember { mutableStateOf(false) }

    // The lists are converted once per change, not on every recomposition.
    val results = remember(uiState.results) { uiState.results.map { it.asListItem() } }
    val filtered = remember(uiState.filteredResults) { uiState.filteredResults.map { it.asListItem() } }
    val newShows = remember(uiState.newShows) { uiState.newShows.map { it.asListItem() } }
    val upcoming = remember(uiState.upcoming) { uiState.upcoming.map { it.asListItem() } }
    val topRated = remember(uiState.topRated) { uiState.topRated.map { it.asListItem() } }

    if (showFilterSheet) {
        DiscoverFilterSheet(
            genres = uiState.genres,
            current = uiState.filters,
            forShows = true,
            onApply = { filters ->
                viewModel.applyFilters(filters)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val filterCount = uiState.filters.activeCount
        WlSearchField(
            value = uiState.query,
            onValueChange = viewModel::onQueryChanged,
            placeholder = stringResource(R.string.discover_search_shows_hint),
            modifier = Modifier.padding(horizontal = WlDimens.screenPadding),
            trailingWhenEmpty = { FilterButton(activeCount = filterCount, onClick = { showFilterSheet = true }) }
        )

        if (!uiState.isSearchActive && filterCount > 0) {
            ActiveFiltersRow(activeCount = filterCount, onClear = viewModel::clearFilters)
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        when {
            uiState.isSearchActive -> PagedMovieList(
                movies = results,
                isLoading = uiState.isLoading,
                isLoadingMore = uiState.isLoadingMore,
                hasLoaded = uiState.hasSearched,
                error = uiState.error,
                emptyText = stringResource(R.string.discover_no_results_title),
                emptyMessage = stringResource(R.string.discover_no_results_message, uiState.query),
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadNextPage,
                onMovieClick = onShowClick
            )

            uiState.isFilterActive -> PagedMovieList(
                movies = filtered,
                isLoading = uiState.isFiltering,
                isLoadingMore = uiState.isFilteringMore,
                hasLoaded = true,
                error = uiState.filterError,
                emptyText = stringResource(R.string.discover_no_filter_title),
                emptyMessage = stringResource(R.string.discover_no_filter_results),
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadNextPage,
                onMovieClick = onShowClick
            )

            uiState.isBrowseLoading && newShows.isEmpty() && upcoming.isEmpty() && topRated.isEmpty() -> CarouselsSkeleton()

            uiState.browseError != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(kind = uiState.browseError!!, onRetry = viewModel::retryBrowse)
            }

            else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    GenreChips(
                        genres = uiState.genres,
                        onGenreClick = { genre -> viewModel.applyFilters(DiscoverFilters(genreIds = setOf(genre.id))) }
                    )
                }
                item {
                    MovieCarouselSection(
                        title = stringResource(R.string.discover_new_shows),
                        movies = newShows,
                        onMovieClick = onShowClick,
                        onSeeAll = { onOpenCategory(TvCategory.NEW) },
                        showReleaseDate = true
                    )
                }
                item {
                    MovieCarouselSection(
                        title = stringResource(R.string.discover_upcoming_shows),
                        movies = upcoming,
                        onMovieClick = onShowClick,
                        onSeeAll = { onOpenCategory(TvCategory.UPCOMING) },
                        showReleaseDate = true
                    )
                }
                item {
                    MovieCarouselSection(
                        title = stringResource(R.string.discover_top_rated_shows),
                        movies = topRated,
                        onMovieClick = onShowClick,
                        onSeeAll = { onOpenCategory(TvCategory.TOP_RATED) }
                    )
                }
            }
        }
    }
}
