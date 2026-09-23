package com.nemanja.watchlog.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.MovieCategory
import com.nemanja.watchlog.ui.common.CarouselsSkeleton
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MovieCarouselSection
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onMovieClick: (Int) -> Unit,
    onOpenRecommendations: () -> Unit,
    onOpenCategory: (MovieCategory) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
    ) { padding ->
        if (uiState.isLoading) {
            CarouselsSkeleton(Modifier.padding(padding))
            return@Scaffold
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!uiState.isNewUser) {
                item { StatsPreviewCard(totalWatched = uiState.totalWatched, averageRating = uiState.averageRating) }
                item {
                    MovieCarouselSection(
                        title = stringResource(R.string.home_recently_watched),
                        movies = uiState.recentlyWatched.map { it.movie },
                        onMovieClick = onMovieClick
                    )
                }
                item {
                    MovieCarouselSection(
                        title = stringResource(R.string.home_your_watchlist),
                        movies = uiState.watchlistPreview.map { it.movie },
                        onMovieClick = onMovieClick
                    )
                }
                item {
                    MovieCarouselSection(
                        title = stringResource(R.string.home_recommended),
                        movies = uiState.recommendations,
                        onMovieClick = onMovieClick,
                        onSeeAll = onOpenRecommendations
                    )
                }
            }
            // Home is about you; the wider catalog (in theaters, coming soon, top rated, genres) lives in Discover.
            // With no history there is nothing personal to show, so a failed load would leave the screen empty.
            uiState.browseError?.let { kind ->
                if (uiState.isNewUser) {
                    item {
                        ErrorState(
                            kind = kind,
                            modifier = Modifier.fillParentMaxWidth().padding(vertical = 48.dp),
                            onRetry = viewModel::reloadBrowse
                        )
                    }
                }
            }
            item { MovieCarouselSection(
                    stringResource(R.string.home_trending),
                    uiState.trending,
                    onMovieClick,
                    onSeeAll = { onOpenCategory(MovieCategory.TRENDING_DAY) }
                ) }
            // Someone with no history yet has nothing personal above, so give them a second row to start from.
            if (uiState.isNewUser) {
                item { MovieCarouselSection(
                        stringResource(R.string.home_popular),
                        uiState.popular,
                        onMovieClick,
                        onSeeAll = { onOpenCategory(MovieCategory.POPULAR) }
                    ) }
            }
        }
    }
}

@Composable
private fun StatsPreviewCard(totalWatched: Int, averageRating: Double?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column {
            Text(
                text = totalWatched.toString(),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = pluralStringResource(R.plurals.home_movies_watched, totalWatched),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (averageRating != null) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.1f", averageRating),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.home_average_rating),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
