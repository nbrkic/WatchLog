package com.nemanja.watchlog.ui.watched

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.ui.common.CollapsingHeaderLayout
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlFilterChip
import com.nemanja.watchlog.ui.designsystem.WlProgressBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class TvWatchedFilter { ALL, IN_PROGRESS, COMPLETED }

data class TvWatchedUiState(
    val items: List<TvLibraryItem> = emptyList(),
    val filter: TvWatchedFilter = TvWatchedFilter.ALL,
    /** Shows started, before the filter: tells "nothing yet" apart from "nothing matches". */
    val totalCount: Int = 0,
    val isLoading: Boolean = true
)

@HiltViewModel
class TvWatchedViewModel @Inject constructor(
    progressRepository: TvProgressRepository
) : ViewModel() {

    private val filter = MutableStateFlow(TvWatchedFilter.ALL)

    val uiState: StateFlow<TvWatchedUiState> = combine(progressRepository.observeLibrary(), filter) { library, selected ->
        TvWatchedUiState(
            items = when (selected) {
                TvWatchedFilter.ALL -> library
                TvWatchedFilter.IN_PROGRESS -> library.filter { !it.progress.isCompleted }
                TvWatchedFilter.COMPLETED -> library.filter { it.progress.isCompleted }
            },
            filter = selected,
            totalCount = library.size,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TvWatchedUiState())

    fun setFilter(value: TvWatchedFilter) {
        filter.value = value
    }
}

/** Shows the user has started, with how far along they are; the Shows half of Library's Watched tab. */
@Composable
fun TvWatchedContent(
    onShowClick: (Int) -> Unit,
    onExplore: () -> Unit,
    viewModel: TvWatchedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> MovieListSkeleton()

            uiState.totalCount == 0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(
                    icon = Icons.Outlined.Tv,
                    title = stringResource(R.string.tv_watched_empty_title),
                    message = stringResource(R.string.tv_watched_empty_message),
                    actionLabel = stringResource(R.string.tv_explore),
                    onAction = onExplore
                )
            }

            // The filter chips slide away while the list is scrolled down and return on the first scroll up.
            else -> CollapsingHeaderLayout(
                listState = listState,
                pinned = uiState.items.isEmpty(),
                modifier = Modifier.fillMaxSize(),
                header = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = WlDimens.screenPadding, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WlFilterChip(
                            selected = uiState.filter == TvWatchedFilter.ALL,
                            onClick = { viewModel.setFilter(TvWatchedFilter.ALL) },
                            label = stringResource(R.string.common_all)
                        )
                        WlFilterChip(
                            selected = uiState.filter == TvWatchedFilter.IN_PROGRESS,
                            onClick = { viewModel.setFilter(TvWatchedFilter.IN_PROGRESS) },
                            label = stringResource(R.string.tv_filter_in_progress)
                        )
                        WlFilterChip(
                            selected = uiState.filter == TvWatchedFilter.COMPLETED,
                            onClick = { viewModel.setFilter(TvWatchedFilter.COMPLETED) },
                            label = stringResource(R.string.tv_completed)
                        )
                    }
                },
                content = {
                    if (uiState.items.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            WlEmptyState(icon = Icons.Outlined.Tv, title = stringResource(R.string.tv_watched_filter_empty))
                        }
                    } else {
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(uiState.items, key = { it.show.id }) { item ->
                                TvProgressRow(item = item, onClick = { onShowClick(item.show.id) }, modifier = Modifier.animateItem())
                            }
                        }
                    }
                }
            )
        }
    }
}

/** A started show: poster, name, where you are (next episode or completed), a progress bar and your own rating. */
@Composable
private fun TvProgressRow(item: TvLibraryItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.wl
    val progress = item.progress
    val next = progress.next
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoviePosterImage(
            posterPath = item.show.posterPath,
            contentDescription = item.show.name,
            size = TmdbImageSize.POSTER_SMALL,
            modifier = Modifier.width(68.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.height(102.dp).weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = item.show.name,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                if (progress.isCompleted) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.tv_completed), style = MaterialTheme.typography.labelLarge, color = c.success)
                } else if (next != null) {
                    Text(
                        text = stringResource(R.string.tv_next_episode, next.season, next.episode),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.primary
                    )
                }
                item.note?.rating?.let { rating ->
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${formatRating(rating)}/10",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.personalRating,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
            if (progress.aired > 0) {
                WlProgressBar(progress.fraction, modifier = Modifier.padding(top = 10.dp))
                Text(
                    text = pluralStringResource(R.plurals.tv_episodes_watched, progress.aired, progress.watched, progress.aired),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            } else {
                Text(
                    text = pluralStringResource(R.plurals.tv_watched_count, progress.watched, progress.watched),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
