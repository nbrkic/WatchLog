package com.nemanja.watchlog.ui.discover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.ui.common.MovieCarouselSection
import com.nemanja.watchlog.ui.common.MovieListRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    onMovieClick: (Int) -> Unit,
    viewModel: DiscoverViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= uiState.results.size - 4
        }
    }
    LaunchedEffect(shouldLoadMore, uiState.results.size) {
        if (shouldLoadMore && uiState.results.isNotEmpty()) viewModel.loadNextPage()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Otkrij") }) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChanged,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text("Naziv filma...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Obriši")
                        }
                    }
                }
            )

            if (uiState.isSearchActive) {
                SearchResultsList(uiState = uiState, listState = listState, onMovieClick = onMovieClick, viewModel = viewModel)
            } else {
                BrowseContent(uiState = uiState, onMovieClick = onMovieClick)
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    uiState: DiscoverUiState,
    listState: LazyListState,
    onMovieClick: (Int) -> Unit,
    viewModel: DiscoverViewModel
) {
    when {
        uiState.isLoading && uiState.results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        uiState.error != null && uiState.results.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Greška: ${uiState.error}",
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = viewModel::retry) { Text("Pokušaj ponovo") }
                }
            }
        }

        uiState.hasSearched && uiState.results.isEmpty() && !uiState.isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Nema rezultata za \"${uiState.query}\"",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        else -> {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(uiState.results, key = { it.id }) { movie ->
                    MovieListRow(movie = movie, onClick = { onMovieClick(movie.id) })
                }
                if (uiState.isLoadingMore) {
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
private fun BrowseContent(uiState: DiscoverUiState, onMovieClick: (Int) -> Unit) {
    if (uiState.isBrowseLoading && uiState.trending.isEmpty() && uiState.popular.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { MovieCarouselSection("Trendovi danas", uiState.trending, onMovieClick) }
        item { MovieCarouselSection("Popularno", uiState.popular, onMovieClick) }
        item { MovieCarouselSection("Uskoro u bioskopima", uiState.upcoming, onMovieClick) }
    }
}
