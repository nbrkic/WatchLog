package com.nemanja.watchlog.ui.watchlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.TvWatchlistItem
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.theme.wl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TvWatchlistUiState(
    val items: List<TvWatchlistItem> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class TvWatchlistViewModel @Inject constructor(
    private val watchlistRepository: TvWatchlistRepository
) : ViewModel() {

    val uiState: StateFlow<TvWatchlistUiState> = watchlistRepository.observeWatchlist()
        .map { TvWatchlistUiState(items = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TvWatchlistUiState())

    fun remove(showId: Int) {
        viewModelScope.launch { watchlistRepository.removeFromWatchlist(showId) }
    }
}

/** Shows saved to watch later, newest first; the Shows half of the Watchlist tab. */
@Composable
fun TvWatchlistContent(
    onShowClick: (Int) -> Unit,
    onExplore: () -> Unit,
    viewModel: TvWatchlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> MovieListSkeleton()

        uiState.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            WlEmptyState(
                icon = Icons.Outlined.BookmarkBorder,
                title = stringResource(R.string.tv_watchlist_empty_title),
                message = stringResource(R.string.tv_watchlist_empty_message),
                actionLabel = stringResource(R.string.tv_explore),
                onAction = onExplore
            )
        }

        else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(uiState.items, key = { it.show.id }) { item ->
                MovieListRow(
                    movie = item.show.asListItem(),
                    onClick = { onShowClick(item.show.id) },
                    modifier = Modifier.animateItem(),
                    trailingContent = {
                        WlIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.common_remove),
                            onClick = { viewModel.remove(item.show.id) },
                            tint = MaterialTheme.wl.textMuted,
                            filled = true
                        )
                    }
                )
            }
        }
    }
}
