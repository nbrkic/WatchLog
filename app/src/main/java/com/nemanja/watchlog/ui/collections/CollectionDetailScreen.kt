package com.nemanja.watchlog.ui.collections

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MovieListRow

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(collection?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_options))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_edit)) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = { menuExpanded = false; showRenameDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.collections_delete)) },
                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                onClick = { menuExpanded = false; viewModel.delete(onBack) }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!collection?.description.isNullOrBlank()) {
                Text(
                    text = collection.description.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                )
            }

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text(stringResource(R.string.collections_search_hint)) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.common_clear))
                        }
                    }
                }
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
}

@Composable
private fun CollectionMoviesContent(
    isLoading: Boolean,
    movies: List<Movie>,
    onMovieClick: (Int) -> Unit,
    onRemoveMovie: (Int) -> Unit
) {
    when {
        isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        movies.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.collections_movies_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        }

        else -> {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(movies, key = { it.id }) { movie ->
                    MovieListRow(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        modifier = Modifier.animateItem(),
                        trailingContent = {
                            IconButton(onClick = { onRemoveMovie(movie.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.collections_remove_movie))
                            }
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
        isSearching && results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        error != null && results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(kind = error, onRetry = onRetry)
            }
        }

        results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.common_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        else -> {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(results, key = { it.id }) { movie ->
                    val alreadyAdded = movie.id in addedMovieIds
                    MovieListRow(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        modifier = Modifier.animateItem(),
                        trailingContent = {
                            if (alreadyAdded) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = stringResource(R.string.collections_already_added),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButton(onClick = { onAddMovie(movie) }) {
                                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.collections_add_movie))
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
