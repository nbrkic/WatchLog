package com.nemanja.watchlog.ui.favorites

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.common.MovieListRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.favorites_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.favorites_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            ChipSection(
                                title = stringResource(R.string.favorites_top_genres),
                                labels = uiState.topGenres.map { (name, count) -> "$name ($count)" }
                            )
                            ChipSection(
                                title = stringResource(R.string.favorites_directors),
                                labels = uiState.topDirectors.map { "${it.person.name} (${it.movieCount})" }
                            )
                            ChipSection(
                                title = stringResource(R.string.favorites_actors),
                                labels = uiState.topActors.map { "${it.person.name} (${it.movieCount})" }
                            )
                        }
                        items(uiState.items, key = { it.movie.id }) { item ->
                            MovieListRow(
                                movie = item.movie,
                                onClick = { onMovieClick(item.movie.id) },
                                modifier = Modifier.animateItem(),
                                trailingContent = {
                                    IconButton(onClick = { viewModel.remove(item.movie.id) }) {
                                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.favorites_remove))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A titled row of read-only chips, shown only when there is something to show. */
@Composable
private fun ChipSection(title: String, labels: List<String>) {
    if (labels.isEmpty()) return
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
    )
    // No item keys: two different people can share a name.
    LazyRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        items(labels) { label ->
            AssistChip(onClick = {}, label = { Text(label) }, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}
