package com.nemanja.watchlog.ui.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlFilterChip
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.theme.wl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TvWatchlistUiState(
    val items: List<TvWatchlistItem> = emptyList(),
    /** Genres of the shows on the list only, so every chip leads somewhere. */
    val availableGenres: List<Pair<Int, String>> = emptyList(),
    val selectedGenreId: Int? = null,
    val sortOrder: WatchlistSortOrder = WatchlistSortOrder.DATE_ADDED,
    val isLoading: Boolean = true
)

@HiltViewModel
class TvWatchlistViewModel @Inject constructor(
    private val watchlistRepository: TvWatchlistRepository,
    private val tvRepository: TvRepository
) : ViewModel() {

    private val sortOrder = MutableStateFlow(WatchlistSortOrder.DATE_ADDED)
    private val selectedGenreId = MutableStateFlow<Int?>(null)
    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            tvRepository.getGenres().onSuccess { genres -> genreNames.value = genres.associate { it.id to it.name } }
        }
    }

    val uiState: StateFlow<TvWatchlistUiState> = combine(
        watchlistRepository.observeWatchlist(),
        sortOrder,
        selectedGenreId,
        genreNames
    ) { items, sort, genreId, names ->
        val availableGenres = items
            .flatMap { it.show.genreIds }
            .distinct()
            .mapNotNull { id -> names[id]?.let { id to it } }
            .sortedBy { it.second }
        val filtered = if (genreId != null) items.filter { genreId in it.show.genreIds } else items
        val sorted = when (sort) {
            WatchlistSortOrder.DATE_ADDED -> filtered.sortedByDescending { it.addedAt }
            WatchlistSortOrder.RELEASE_DATE -> filtered.sortedByDescending { it.show.firstAirDate.orEmpty() }
            WatchlistSortOrder.RATING -> filtered.sortedByDescending { it.show.voteAverage }
        }
        TvWatchlistUiState(
            items = sorted,
            availableGenres = availableGenres,
            selectedGenreId = genreId,
            sortOrder = sort,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TvWatchlistUiState())

    fun setSortOrder(order: WatchlistSortOrder) {
        sortOrder.value = order
    }

    fun setGenreFilter(genreId: Int?) {
        selectedGenreId.value = genreId
    }

    fun remove(showId: Int) {
        viewModelScope.launch { watchlistRepository.removeFromWatchlist(showId) }
    }
}

/** Shows saved to watch later, with the same genre filter and sorting as movies; the Shows half of the Watchlist tab. */
@Composable
fun TvWatchlistContent(
    onShowClick: (Int) -> Unit,
    onExplore: () -> Unit,
    viewModel: TvWatchlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.availableGenres.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                item {
                    WlFilterChip(
                        selected = uiState.selectedGenreId == null,
                        onClick = { viewModel.setGenreFilter(null) },
                        label = stringResource(R.string.common_all)
                    )
                }
                items(uiState.availableGenres, key = { it.first }) { (id, name) ->
                    WlFilterChip(
                        selected = uiState.selectedGenreId == id,
                        onClick = { viewModel.setGenreFilter(if (uiState.selectedGenreId == id) null else id) },
                        label = name
                    )
                }
            }
        }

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
}
