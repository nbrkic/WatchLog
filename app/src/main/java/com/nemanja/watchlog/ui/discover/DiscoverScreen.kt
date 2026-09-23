package com.nemanja.watchlog.ui.discover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.ui.common.MovieCarouselSection
import com.nemanja.watchlog.ui.common.MovieListRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    onMovieClick: (Int) -> Unit,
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

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_discover)) }) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChanged,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                placeholder = { Text(stringResource(R.string.discover_search_hint)) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.common_clear))
                        }
                    }
                }
            )

            if (!uiState.isSearchActive) {
                FilterBar(
                    activeCount = uiState.filters.activeCount,
                    onOpen = { showFilterSheet = true },
                    onClear = viewModel::clearFilters
                )
            }

            when {
                uiState.isSearchActive -> PagedMovieList(
                    movies = uiState.results,
                    isLoading = uiState.isLoading,
                    isLoadingMore = uiState.isLoadingMore,
                    hasLoaded = uiState.hasSearched,
                    error = uiState.error,
                    emptyText = stringResource(R.string.discover_no_results_for, uiState.query),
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
                    emptyText = stringResource(R.string.discover_no_filter_results),
                    onRetry = viewModel::retry,
                    onLoadMore = viewModel::loadNextPage,
                    onMovieClick = onMovieClick
                )

                else -> BrowseContent(
                    uiState = uiState,
                    onMovieClick = onMovieClick,
                    onGenreClick = { genre -> viewModel.applyFilters(DiscoverFilters(genreIds = setOf(genre.id))) }
                )
            }
        }
    }
}

@Composable
private fun FilterBar(activeCount: Int, onOpen: () -> Unit, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(onClick = onOpen) {
            Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (activeCount > 0) stringResource(R.string.discover_filters_count, activeCount) else stringResource(R.string.discover_filters))
        }
        if (activeCount > 0) {
            TextButton(onClick = onClear, modifier = Modifier.padding(start = 8.dp)) { Text(stringResource(R.string.common_reset)) }
        }
    }
}

@Composable
private fun PagedMovieList(
    movies: List<Movie>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasLoaded: Boolean,
    error: String?,
    emptyText: String,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onMovieClick: (Int) -> Unit
) {
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= movies.size - 4
        }
    }
    LaunchedEffect(shouldLoadMore, movies.size) {
        if (shouldLoadMore && movies.isNotEmpty()) onLoadMore()
    }

    when {
        isLoading && movies.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        error != null && movies.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = stringResource(R.string.common_error, error), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
                }
            }
        }

        hasLoaded && movies.isEmpty() && !isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        else -> {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(movies, key = { it.id }) { movie ->
                    MovieListRow(movie = movie, onClick = { onMovieClick(movie.id) })
                }
                if (isLoadingMore) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseContent(uiState: DiscoverUiState, onMovieClick: (Int) -> Unit, onGenreClick: (Genre) -> Unit) {
    if (uiState.isBrowseLoading && uiState.nowPlaying.isEmpty() && uiState.upcoming.isEmpty() && uiState.topRated.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { GenreChips(genres = uiState.genres, onGenreClick = onGenreClick) }
        item { MovieCarouselSection(stringResource(R.string.discover_now_playing), uiState.nowPlaying, onMovieClick) }
        item { MovieCarouselSection(stringResource(R.string.discover_upcoming), uiState.upcoming, onMovieClick, showReleaseDate = true) }
        item { MovieCarouselSection(stringResource(R.string.discover_top_rated), uiState.topRated, onMovieClick) }
    }
}

/** Tapping a genre jumps straight into the filtered list for it; the filter bar then offers to reset. */
@Composable
private fun GenreChips(genres: List<Genre>, onGenreClick: (Genre) -> Unit) {
    if (genres.isEmpty()) return
    Column {
        Text(
            text = stringResource(R.string.discover_browse_genres),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
            items(genres, key = { it.id }) { genre ->
                AssistChip(
                    onClick = { onGenreClick(genre) },
                    label = { Text(genre.name) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
