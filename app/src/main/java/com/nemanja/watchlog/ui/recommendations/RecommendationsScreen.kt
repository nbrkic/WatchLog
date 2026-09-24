package com.nemanja.watchlog.ui.recommendations

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.wl

@Composable
fun RecommendationsScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: RecommendationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = stringResource(R.string.home_recommended),
            onBack = onBack,
            actions = {
                WlIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.common_refresh),
                    onClick = { viewModel.load(forceRefresh = true) },
                    tint = MaterialTheme.wl.textSecondary
                )
            }
        )

        when (val state = uiState) {
            RecommendationsUiState.Loading -> MovieListSkeleton()

            RecommendationsUiState.NoData -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.recs_no_data_title),
                    message = stringResource(R.string.recs_no_data)
                )
            }

            is RecommendationsUiState.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(kind = state.kind, onRetry = { viewModel.load(forceRefresh = true) })
            }

            is RecommendationsUiState.Content ->
                if (state.items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WlEmptyState(icon = Icons.Outlined.SearchOff, title = stringResource(R.string.recs_empty))
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(state.items, key = { it.movie.id }) { recommendation ->
                            RecommendationRow(recommendation, onClick = { onMovieClick(recommendation.movie.id) })
                        }
                    }
                }
        }
    }
}

@Composable
private fun RecommendationRow(recommendation: Recommendation, onClick: () -> Unit) {
    Column {
        MovieListRow(movie = recommendation.movie, onClick = onClick)
        val reason = recommendation.reasonLine()
        if (reason.isNotEmpty()) {
            // Aligned under the title column: 16dp row padding + 68dp poster + 14dp gap.
            Row(modifier = Modifier.padding(start = 98.dp, end = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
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
}
