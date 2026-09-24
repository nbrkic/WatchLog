package com.nemanja.watchlog.ui.collections

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SearchOff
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
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.designsystem.WlDropdownMenu
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlMenuItem
import com.nemanja.watchlog.ui.designsystem.WlSearchField
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

@Composable
fun CollectionDetailScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: CollectionDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val collection = uiState.collection
    val addedMovieIds = remember(uiState.movies) { uiState.movies.mapTo(mutableSetOf()) { it.id } }

    if (showRenameDialog && collection != null) {
        CollectionNameDialog(
            title = stringResource(R.string.collections_edit),
            initialName = collection.name,
            initialDescription = collection.description.orEmpty(),
            onConfirm = { name, description ->
                viewModel.rename(name, description)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = collection?.name ?: "",
            onBack = onBack,
            actions = {
                Box {
                    WlIconButton(
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.common_options),
                        onClick = { menuExpanded = true },
                        tint = MaterialTheme.wl.textPrimary,
                        filled = true
                    )
                    WlDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        WlMenuItem(
                            text = stringResource(R.string.common_edit),
                            leadingIcon = Icons.Outlined.Edit,
                            onClick = { menuExpanded = false; showRenameDialog = true }
                        )
                        WlMenuItem(
                            text = stringResource(R.string.collections_delete),
                            leadingIcon = Icons.Outlined.Delete,
                            destructive = true,
                            onClick = { menuExpanded = false; viewModel.delete(onBack) }
                        )
                    }
                }
            }
        )

        if (!collection?.description.isNullOrBlank()) {
            Text(
                text = collection.description.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.wl.textSecondary,
                modifier = Modifier.padding(horizontal = WlDimens.screenPadding).padding(bottom = 12.dp)
            )
        }

        WlSearchField(
            value = uiState.searchQuery,
            onValueChange = viewModel::onSearchQueryChanged,
            placeholder = stringResource(R.string.collections_search_hint),
            modifier = Modifier.padding(start = WlDimens.screenPadding, end = WlDimens.screenPadding, bottom = 8.dp)
        )

        if (uiState.isSearchActive) {
            SearchResultsContent(
                isSearching = uiState.isSearching,
                error = uiState.searchError,
                onRetry = viewModel::retrySearch,
                results = uiState.searchResults,
                addedMovieIds = addedMovieIds,
                onMovieClick = onMovieClick,
                onAddMovie = viewModel::addMovie
            )
        } else {
            CollectionMoviesContent(
                isLoading = uiState.isLoading,
                movies = uiState.movies,
                onMovieClick = onMovieClick,
                onRemoveMovie = viewModel::removeMovie
            )
        }
    }
}

@Composable
private fun CollectionMoviesContent(
    isLoading: Boolean,
    movies: List<Movie>,
    onMovieClick: (Int) -> Unit,
    onRemoveMovie: (Int) -> Unit
) {
    when {
        isLoading -> MovieListSkeleton()

        movies.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(
                    icon = Icons.Outlined.Movie,
                    title = stringResource(R.string.collections_movies_empty_title),
                    message = stringResource(R.string.collections_movies_empty_message)
                )
            }
        }

        else -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(movies, key = { it.id }) { movie ->
                    MovieListRow(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        modifier = Modifier.animateItem(),
                        trailingContent = {
                            WlIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.collections_remove_movie),
                                onClick = { onRemoveMovie(movie.id) },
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

@Composable
private fun SearchResultsContent(
    isSearching: Boolean,
    error: ErrorKind?,
    onRetry: () -> Unit,
    results: List<Movie>,
    addedMovieIds: Set<Int>,
    onMovieClick: (Int) -> Unit,
    onAddMovie: (Movie) -> Unit
) {
    when {
        isSearching && results.isEmpty() -> MovieListSkeleton()

        error != null && results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(kind = error, onRetry = onRetry)
            }
        }

        results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(icon = Icons.Outlined.SearchOff, title = stringResource(R.string.common_no_results))
            }
        }

        else -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(results, key = { it.id }) { movie ->
                    val alreadyAdded = movie.id in addedMovieIds
                    MovieListRow(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        modifier = Modifier.animateItem(),
                        trailingContent = {
                            if (alreadyAdded) {
                                WlIconButton(
                                    icon = Icons.Outlined.CheckCircle,
                                    contentDescription = stringResource(R.string.collections_already_added),
                                    onClick = {},
                                    tint = MaterialTheme.wl.primary,
                                    enabled = false
                                )
                            } else {
                                WlIconButton(
                                    icon = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.collections_add_movie),
                                    onClick = { onAddMovie(movie) },
                                    tint = MaterialTheme.wl.primary,
                                    filled = true
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
