package com.nemanja.watchlog.ui.recommendations

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.wl

/**
 * What to watch next, for movies or for shows: the same taste model for both, switched at the top. It opens on
 * [initialKind] (the "See all" of the row you came from).
 */
@Composable
fun RecommendationsScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    initialKind: MediaKind = MediaKind.MOVIES,
    viewModel: RecommendationsViewModel = hiltViewModel(),
    showsViewModel: ShowRecommendationsViewModel = hiltViewModel()
) {
    var kind by rememberSaveable { mutableStateOf(initialKind) }
    val movieState by viewModel.uiState.collectAsState()
    val showState by showsViewModel.uiState.collectAsState()
    LaunchedEffect(kind) { if (kind == MediaKind.SHOWS) showsViewModel.start() }

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = stringResource(R.string.home_recommended),
            onBack = onBack,
            actions = {
                WlIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.common_refresh),
                    onClick = {
                        if (kind == MediaKind.MOVIES) viewModel.load(forceRefresh = true) else showsViewModel.load(forceRefresh = true)
                    },
                    tint = MaterialTheme.wl.textSecondary
                )
            }
        )
        MediaKindSwitch(selected = kind, onSelect = { kind = it })

        Crossfade(targetState = kind, modifier = Modifier.weight(1f), animationSpec = tween(200), label = "recsKind") { current ->
            when (current) {
                MediaKind.MOVIES -> RecommendationsBody(
                    state = movieState,
                    forShows = false,
                    onRetry = { viewModel.load(forceRefresh = true) },
                    onItemClick = onMovieClick
                )

                MediaKind.SHOWS -> RecommendationsBody(
                    state = showState,
                    forShows = true,
                    onRetry = { showsViewModel.load(forceRefresh = true) },
                    onItemClick = onShowClick
                )
            }
        }
    }
}

@Composable
private fun RecommendationsBody(
    state: RecommendationsUiState,
    forShows: Boolean,
    onRetry: () -> Unit,
    onItemClick: (Int) -> Unit
) {
    when (state) {
        RecommendationsUiState.Loading -> MovieListSkeleton()

        RecommendationsUiState.NoData -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            WlEmptyState(
                icon = Icons.Outlined.AutoAwesome,
                title = stringResource(R.string.recs_no_data_title),
                message = stringResource(if (forShows) R.string.recs_no_data_shows else R.string.recs_no_data)
            )
        }

        is RecommendationsUiState.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ErrorState(kind = state.kind, onRetry = onRetry)
        }

        is RecommendationsUiState.Content ->
            if (state.items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WlEmptyState(icon = Icons.Outlined.SearchOff, title = stringResource(R.string.recs_empty))
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(state.items, key = { it.movie.id }) { recommendation ->
                        RecommendationRow(recommendation, forShows = forShows, onClick = { onItemClick(recommendation.movie.id) })
                    }
                }
            }
    }
}

/** For shows, [Recommendation.movie] is the show in movie shape (see asMovie); its id is the show's id. */
@Composable
private fun RecommendationRow(recommendation: Recommendation, forShows: Boolean, onClick: () -> Unit) {
    val reason = recommendation.reasonLine(forShows)
    MovieListRow(
        movie = recommendation.movie,
        onClick = onClick,
        // Right under the TMDB rating, inside the title column, not below the whole poster.
        detailContent = if (reason.isEmpty()) null else {
            {
                Row(modifier = Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.wl.primary.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 2.dp).size(14.dp)
                    )
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.wl.textSecondary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    )
}
