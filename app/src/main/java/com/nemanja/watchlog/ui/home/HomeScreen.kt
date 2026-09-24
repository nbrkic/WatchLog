package com.nemanja.watchlog.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import java.util.Locale

@Composable
fun HomeScreen(
    onMovieClick: (Int) -> Unit,
    onOpenRecommendations: () -> Unit,
    onOpenCategory: (MovieCategory) -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isLoading) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomeHeader(onOpenProfile)
            CarouselsSkeleton()
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { HomeHeader(onOpenProfile) }

        if (!uiState.isNewUser) {
            item {
                StatsSummary(
                    totalWatched = uiState.totalWatched,
                    averageRating = uiState.averageRating,
                    modifier = Modifier.padding(horizontal = WlDimens.screenPadding, vertical = 8.dp)
                )
            }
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

        // With no history there is nothing personal to show, so a failed load would leave the screen empty.
        uiState.browseError?.let { kind ->
            if (uiState.isNewUser) {
                item {
                    ErrorState(kind = kind, modifier = Modifier.fillParentMaxWidth().padding(vertical = 48.dp), onRetry = viewModel::reloadBrowse)
                }
            }
        }

        // Home is about you; the wider catalog (in theaters, coming soon, top rated, genres) lives in Discover.
        item {
            MovieCarouselSection(
                title = stringResource(R.string.home_trending),
                movies = uiState.trending,
                onMovieClick = onMovieClick,
                onSeeAll = { onOpenCategory(MovieCategory.TRENDING_DAY) }
            )
        }
        // Someone with no history yet has nothing personal above, so give them a second row to start from.
        if (uiState.isNewUser) {
            item {
                MovieCarouselSection(
                    title = stringResource(R.string.home_popular),
                    movies = uiState.popular,
                    onMovieClick = onMovieClick,
                    onSeeAll = { onOpenCategory(MovieCategory.POPULAR) }
                )
            }
        }
    }
}

/** A quiet greeting instead of the app name, with the profile a tap away. */
@Composable
private fun HomeHeader(onOpenProfile: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.wl.textSecondary
            )
            Text(
                text = stringResource(R.string.home_prompt),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.wl.textPrimary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        WlIconButton(
            icon = Icons.Outlined.PersonOutline,
            contentDescription = stringResource(R.string.profile_title),
            onClick = onOpenProfile,
            tint = MaterialTheme.wl.textPrimary,
            filled = true
        )
    }
}

/** Two figures with room to breathe: how many movies, and how you rated them on average. */
@Composable
private fun StatsSummary(totalWatched: Int, averageRating: Double?, modifier: Modifier = Modifier) {
    WlCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = totalWatched.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.wl.textPrimary
                )
                Text(
                    text = pluralStringResource(R.plurals.home_movies_watched, totalWatched),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.wl.textMuted
                )
            }
            if (averageRating != null) {
                VerticalDivider(color = MaterialTheme.wl.border, modifier = Modifier.height(44.dp))
                Column(modifier = Modifier.weight(1f).padding(start = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = String.format(Locale.US, "%.1f", averageRating),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.wl.textPrimary
                        )
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = MaterialTheme.wl.primary,
                            modifier = Modifier.padding(start = 6.dp).size(22.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_average_rating),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.wl.textMuted
                    )
                }
            }
        }
    }
}
