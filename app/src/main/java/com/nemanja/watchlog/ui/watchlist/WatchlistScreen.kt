package com.nemanja.watchlog.ui.watchlist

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
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.domain.model.WatchlistItem
import com.nemanja.watchlog.ui.common.MovieListRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Watchlist") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazad")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sortiraj")
                        }
                        DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Datum dodavanja") },
                                onClick = { viewModel.setSortOrder(WatchlistSortOrder.DATE_ADDED); sortMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Datum izlaska") },
                                onClick = { viewModel.setSortOrder(WatchlistSortOrder.RELEASE_DATE); sortMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Ocena") },
                                onClick = { viewModel.setSortOrder(WatchlistSortOrder.RATING); sortMenuExpanded = false }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (uiState.availableGenres.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedGenreId == null,
                            onClick = { viewModel.setGenreFilter(null) },
                            label = { Text("Sve") },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(uiState.availableGenres, key = { it.first }) { (id, name) ->
                        FilterChip(
                            selected = uiState.selectedGenreId == id,
                            onClick = { viewModel.setGenreFilter(if (uiState.selectedGenreId == id) null else id) },
                            label = { Text(name) },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Watchlist je prazan.\nDodaj filmove sa ekrana detalja filma.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(uiState.items, key = { it.movie.id }) { item ->
                            WatchlistRow(
                                item = item,
                                onClick = { onMovieClick(item.movie.id) },
                                onMarkWatched = { viewModel.markAsWatched(item) },
                                onRemove = { viewModel.remove(item.movie.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchlistRow(
    item: WatchlistItem,
    onClick: () -> Unit,
    onMarkWatched: () -> Unit,
    onRemove: () -> Unit
) {
    MovieListRow(
        movie = item.movie,
        onClick = onClick,
        trailingContent = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onMarkWatched) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Označi kao odgledano",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Ukloni",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}
