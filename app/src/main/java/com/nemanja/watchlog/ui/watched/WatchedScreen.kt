package com.nemanja.watchlog.ui.watched

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.ui.common.MovieListRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchedScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: WatchedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var genreMenuExpanded by remember { mutableStateOf(false) }
    var yearMenuExpanded by remember { mutableStateOf(false) }
    var ratingMenuExpanded by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WatchedEntry?>(null) }

    editingEntry?.let { entry ->
        WatchEntrySheet(
            title = entry.movie.title,
            initial = WatchEntryDraft.from(entry),
            runtimeMinutes = entry.movie.runtime,
            onDismiss = { editingEntry = null },
            onSave = { draft ->
                viewModel.updateEntry(entry.id, draft)
                editingEntry = null
            },
            onDelete = {
                viewModel.deleteEntry(entry.id)
                editingEntry = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.watched_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.common_sort))
                        }
                        DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.watched_newest)) },
                                onClick = { viewModel.setSortOrder(WatchedSortOrder.NEWEST); sortMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.watched_oldest)) },
                                onClick = { viewModel.setSortOrder(WatchedSortOrder.OLDEST); sortMenuExpanded = false }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onQueryChanged,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text(stringResource(R.string.watched_search_hint)) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.common_clear))
                        }
                    }
                }
            )

            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    TextButton(onClick = { genreMenuExpanded = true }) {
                        Text(uiState.availableGenres.firstOrNull { it.first == uiState.selectedGenreId }?.second ?: stringResource(R.string.discover_genre))
                    }
                    DropdownMenu(expanded = genreMenuExpanded, onDismissRequest = { genreMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_all)) }, onClick = { viewModel.setGenreFilter(null); genreMenuExpanded = false })
                        uiState.availableGenres.forEach { (id, name) ->
                            DropdownMenuItem(text = { Text(name) }, onClick = { viewModel.setGenreFilter(id); genreMenuExpanded = false })
                        }
                    }
                }
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    TextButton(onClick = { yearMenuExpanded = true }) {
                        Text(uiState.selectedYear ?: stringResource(R.string.watched_filter_year))
                    }
                    DropdownMenu(expanded = yearMenuExpanded, onDismissRequest = { yearMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_all)) }, onClick = { viewModel.setYearFilter(null); yearMenuExpanded = false })
                        uiState.availableYears.forEach { year ->
                            DropdownMenuItem(text = { Text(year) }, onClick = { viewModel.setYearFilter(year); yearMenuExpanded = false })
                        }
                    }
                }
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    TextButton(onClick = { ratingMenuExpanded = true }) {
                        Text(uiState.minRating?.let { "$it+" } ?: stringResource(R.string.common_rating))
                    }
                    DropdownMenu(expanded = ratingMenuExpanded, onDismissRequest = { ratingMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_all)) }, onClick = { viewModel.setMinRatingFilter(null); ratingMenuExpanded = false })
                        listOf(9, 7, 5, 3).forEach { threshold ->
                            DropdownMenuItem(
                                text = { Text("$threshold+") },
                                onClick = { viewModel.setMinRatingFilter(threshold); ratingMenuExpanded = false }
                            )
                        }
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
                            text = stringResource(R.string.watched_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(uiState.items, key = { it.id }) { entry ->
                            WatchedRow(
                                entry = entry,
                                rewatchCount = uiState.rewatchCounts[entry.movie.id] ?: 1,
                                onClick = { onMovieClick(entry.movie.id) },
                                onEdit = { editingEntry = entry },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchedRow(
    entry: WatchedEntry,
    rewatchCount: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    MovieListRow(
        movie = entry.movie,
        onClick = onClick,
        modifier = modifier,
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Instant.ofEpochMilli(entry.watchedAt).atZone(ZoneId.systemDefault()).format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rewatchCount > 1) {
                    Text(
                        text = stringResource(R.string.watched_times, rewatchCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entry.rating != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        Text("${entry.rating}/10", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.watched_edit_entry))
                }
            }
        }
    )
}
