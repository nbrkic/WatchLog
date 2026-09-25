package com.nemanja.watchlog.ui.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.Ranking
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlFab
import com.nemanja.watchlog.ui.designsystem.WlProgressBar
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

/** All the user's rankings. [startWithForm] opens the "new ranking" sheet straight away (the "+" on the profile). */
@Composable
fun RankingsScreen(
    onBack: () -> Unit,
    onOpenRanking: (Long) -> Unit,
    startWithForm: Boolean = false,
    viewModel: RankingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showForm by rememberSaveable { mutableStateOf(startWithForm) }

    if (showForm) {
        RankingFormSheet(
            title = stringResource(R.string.rankings_new),
            onConfirm = { name, description, size, kind ->
                showForm = false
                viewModel.create(name, description, size, kind, onCreated = onOpenRanking)
            },
            onDismiss = { showForm = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            WlTopBar(title = stringResource(R.string.rankings_title), onBack = onBack)

            when {
                uiState.isLoading -> MovieListSkeleton()

                uiState.rankings.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.EmojiEvents,
                        title = stringResource(R.string.rankings_empty_title),
                        message = stringResource(R.string.rankings_empty_message),
                        actionLabel = stringResource(R.string.rankings_new),
                        onAction = { showForm = true }
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.rankings, key = { it.id }) { ranking ->
                        RankingCard(ranking = ranking, onClick = { onOpenRanking(ranking.id) })
                    }
                }
            }
        }

        // The button is hidden while the empty state offers the same action.
        if (uiState.rankings.isNotEmpty()) {
            WlFab(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.rankings_new),
                onClick = { showForm = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }
}

/** The number one's poster, the name, what kind of list it is and how far it is filled. */
@Composable
private fun RankingCard(ranking: Ranking, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    WlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MoviePosterImage(
                posterPath = ranking.coverPath,
                contentDescription = null,
                size = TmdbImageSize.POSTER_SMALL,
                modifier = Modifier.width(56.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ranking.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ranking.kind.label(),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.primary,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (!ranking.description.isNullOrBlank()) {
                    Text(
                        text = ranking.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.size(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WlProgressBar(fraction = ranking.entryCount.toFloat() / ranking.size, modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(R.string.ranking_progress, ranking.entryCount, ranking.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textMuted,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = c.textMuted,
                modifier = Modifier.padding(start = 8.dp).size(22.dp)
            )
        }
    }
}
