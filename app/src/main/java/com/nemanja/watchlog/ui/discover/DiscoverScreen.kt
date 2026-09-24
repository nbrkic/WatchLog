package com.nemanja.watchlog.ui.discover

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.material3.Text
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.MovieCategory
import com.nemanja.watchlog.domain.model.TvCategory
import com.nemanja.watchlog.ui.common.CarouselsSkeleton
import com.nemanja.watchlog.ui.common.DiscoverKindRequests
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.common.MovieCarouselSection
import com.nemanja.watchlog.ui.common.PagedMovieList
import com.nemanja.watchlog.ui.common.SectionHeader
import com.nemanja.watchlog.ui.designsystem.WlFilterChip
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlSearchField
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import androidx.compose.material3.MaterialTheme

/** Exploring the catalog: movies or shows, switched at the top, each with its own search, filters and rows. */
@Composable
fun DiscoverScreen(
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    onOpenCategory: (MovieCategory) -> Unit,
    onOpenShowCategory: (TvCategory) -> Unit
) {
    var kind by rememberSaveable { mutableStateOf(MediaKind.MOVIES) }
    // An "Explore" button elsewhere may have asked for one side; apply it once.
    val requested by DiscoverKindRequests.pending.collectAsState()
    LaunchedEffect(requested) {
        requested?.let {
            kind = it
            DiscoverKindRequests.pending.value = null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = stringResource(R.string.nav_discover))
        MediaKindSwitch(selected = kind, onSelect = { kind = it })
        Crossfade(targetState = kind, modifier = Modifier.weight(1f), animationSpec = tween(200), label = "discoverKind") { current ->
            when (current) {
                MediaKind.MOVIES -> DiscoverMoviesContent(onMovieClick = onMovieClick, onOpenCategory = onOpenCategory)
                MediaKind.SHOWS -> DiscoverShowsContent(onShowClick = onShowClick, onOpenCategory = onOpenShowCategory)
            }
        }
    }
}

@Composable
private fun DiscoverMoviesContent(
    onMovieClick: (Int) -> Unit,
    onOpenCategory: (MovieCategory) -> Unit,
    viewModel: DiscoverViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showFilterSheet by remember { mutableStateOf(false) }

    if (showFilterSheet) {
        DiscoverFilterSheet(
            genres = uiState.genres,
            current = uiState.filters,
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
            placeholder = stringResource(R.string.discover_search_hint),
            modifier = Modifier.padding(horizontal = WlDimens.screenPadding),
            // A text search always wins over filters, so the filter button only shows while the field is empty.
            trailingWhenEmpty = { FilterButton(activeCount = filterCount, onClick = { showFilterSheet = true }) }
        )

        if (!uiState.isSearchActive && filterCount > 0) {
            ActiveFiltersRow(activeCount = filterCount, onClear = viewModel::clearFilters)
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        when {
            uiState.isSearchActive -> PagedMovieList(
                movies = uiState.results,
                isLoading = uiState.isLoading,
                isLoadingMore = uiState.isLoadingMore,
                hasLoaded = uiState.hasSearched,
                error = uiState.error,
                emptyText = stringResource(R.string.discover_no_results_title),
                emptyMessage = stringResource(R.string.discover_no_results_message, uiState.query),
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadNextPage,
                onMovieClick = onMovieClick
            )

            uiState.isFilterActive -> PagedMovieList(
                movies = uiState.filteredResults,
                isLoading = uiState.isFiltering,
                isLoadingMore = uiState.isFilteringMore,
                hasLoaded = true,
                error = uiState.filterError,
                emptyText = stringResource(R.string.discover_no_filter_title),
                emptyMessage = stringResource(R.string.discover_no_filter_results),
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadNextPage,
                onMovieClick = onMovieClick
            )

            else -> BrowseContent(
                uiState = uiState,
                onMovieClick = onMovieClick,
                onGenreClick = { genre -> viewModel.applyFilters(DiscoverFilters(genreIds = setOf(genre.id))) },
                onRetry = viewModel::retryBrowse,
                onOpenCategory = onOpenCategory
            )
        }
    }
}

/** The filter button that lives inside the search field, at its far right; a small badge shows how many filters are on. */
@Composable
internal fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    Box {
        WlIconButton(
            icon = Icons.Outlined.FilterList,
            contentDescription = stringResource(R.string.discover_filters),
            onClick = onClick,
            tint = if (activeCount > 0) c.primary else c.textSecondary
        )
        if (activeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(c.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(text = activeCount.toString(), style = MaterialTheme.typography.labelSmall, color = c.onPrimary)
            }
        }
    }
}

/** Shown under the search field only while filters are on, so they can be switched off without opening the sheet. */
@Composable
internal fun ActiveFiltersRow(activeCount: Int, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = WlDimens.screenPadding + 4.dp, end = WlDimens.screenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.discover_filters_count, activeCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.wl.primary,
            modifier = Modifier.weight(1f)
        )
        WlTextButton(onClick = onClear, color = MaterialTheme.wl.textSecondary) {
            Text(stringResource(R.string.common_reset))
        }
    }
}

@Composable
private fun BrowseContent(
    uiState: DiscoverUiState,
    onMovieClick: (Int) -> Unit,
    onGenreClick: (Genre) -> Unit,
    onRetry: () -> Unit,
    onOpenCategory: (MovieCategory) -> Unit
) {
    if (uiState.isBrowseLoading && uiState.nowPlaying.isEmpty() && uiState.upcoming.isEmpty() && uiState.topRated.isEmpty()) {
        CarouselsSkeleton()
        return
    }

    uiState.browseError?.let { kind ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ErrorState(kind = kind, onRetry = onRetry)
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { GenreChips(genres = uiState.genres, onGenreClick = onGenreClick) }
        item {
            MovieCarouselSection(
                title = stringResource(R.string.discover_now_playing),
                movies = uiState.nowPlaying,
                onMovieClick = onMovieClick,
                onSeeAll = { onOpenCategory(MovieCategory.NOW_PLAYING) }
            )
        }
        item {
            MovieCarouselSection(
                title = stringResource(R.string.discover_upcoming),
                movies = uiState.upcoming,
                onMovieClick = onMovieClick,
                onSeeAll = { onOpenCategory(MovieCategory.UPCOMING) },
                showReleaseDate = true
            )
        }
        item {
            MovieCarouselSection(
                title = stringResource(R.string.discover_top_rated),
                movies = uiState.topRated,
                onMovieClick = onMovieClick,
                onSeeAll = { onOpenCategory(MovieCategory.TOP_RATED) }
            )
        }
    }
}

/** Tapping a genre jumps straight into the filtered list for it; the filter bar then offers to reset. */
@Composable
internal fun GenreChips(genres: List<Genre>, onGenreClick: (Genre) -> Unit) {
    if (genres.isEmpty()) return
    Column(modifier = Modifier.padding(top = 8.dp)) {
        SectionHeader(title = stringResource(R.string.discover_browse_genres))
        LazyRow(
            modifier = Modifier.padding(top = WlDimens.titleGap),
            contentPadding = PaddingValues(horizontal = WlDimens.screenPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(genres, key = { it.id }) { genre ->
                WlFilterChip(selected = false, onClick = { onGenreClick(genre) }, label = genre.name)
            }
        }
    }
}
