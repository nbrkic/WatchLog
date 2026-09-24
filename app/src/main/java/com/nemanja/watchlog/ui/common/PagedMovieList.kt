package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.parseReleaseDate
import com.nemanja.watchlog.ui.designsystem.WlEmptyState

/**
 * A list of movies that asks for the next page when the user gets near the end, with loading, error and
 * empty states. Owns its scroll state and the load-more trigger, so screens only supply data.
 */
@Composable
fun PagedMovieList(
    movies: List<Movie>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasLoaded: Boolean,
    error: ErrorKind?,
    emptyText: String,
    emptyMessage: String? = null,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onMovieClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Show the exact release date instead of just the year (for films that are not out yet). */
    showFullDate: Boolean = false,
    trailingContent: (@Composable (Movie) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val dateFormatter = rememberDateFormatter()
    // Keyed on the size: without it the lambda would keep the list size from the first composition.
    val shouldLoadMore by remember(movies.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= movies.size - 4
        }
    }
    LaunchedEffect(shouldLoadMore, movies.size) {
        if (shouldLoadMore && movies.isNotEmpty()) onLoadMore()
    }

    when {
        isLoading && movies.isEmpty() -> MovieListSkeleton(modifier)

        error != null && movies.isEmpty() -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(kind = error, onRetry = onRetry)
            }
        }

        hasLoaded && movies.isEmpty() && !isLoading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(icon = Icons.Outlined.SearchOff, title = emptyText, message = emptyMessage)
            }
        }

        else -> {
            LazyColumn(state = listState, modifier = modifier.fillMaxSize()) {
                items(movies, key = { it.id }) { movie ->
                    MovieListRow(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        dateText = if (showFullDate) parseReleaseDate(movie.releaseDate)?.let { dateFormatter.format(it) } else null,
                        trailingContent = trailingContent?.let { content -> { content(movie) } }
                    )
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
