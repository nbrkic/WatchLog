package com.nemanja.watchlog.ui.library

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.collections.CollectionsContent
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.designsystem.WlTabRow
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.favorites.FavoritesContent
import com.nemanja.watchlog.ui.favorites.TvFavoritesContent
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.watched.TvWatchedContent
import com.nemanja.watchlog.ui.watched.WatchedContent

/**
 * Watched, Favorites and Collections as tabs of one screen, for movies or for shows. Collections hold movies
 * only, so the Shows side has just two tabs. The choices survive opening a title and coming back.
 */
@Composable
fun LibraryScreen(
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    onCollectionClick: (Long) -> Unit,
    onExplore: () -> Unit,
    onExploreShows: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var kind by rememberSaveable { mutableStateOf(MediaKind.MOVIES) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val labels = when (kind) {
        MediaKind.MOVIES -> listOf(
            "${stringResource(R.string.watched_title)} (${uiState.watchedCount})",
            "${stringResource(R.string.favorites_title)} (${uiState.favoritesCount})",
            "${stringResource(R.string.collections_title)} (${uiState.collectionsCount})"
        )

        MediaKind.SHOWS -> listOf(
            "${stringResource(R.string.watched_title)} (${uiState.showsWatchedCount})",
            "${stringResource(R.string.favorites_title)} (${uiState.showsFavoritesCount})"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = stringResource(R.string.library_title))
        MediaKindSwitch(
            selected = kind,
            onSelect = {
                kind = it
                // The Shows side has no third tab to stay on.
                if (it == MediaKind.SHOWS) selectedTab = selectedTab.coerceAtMost(1)
            }
        )
        WlTabRow(
            labels = labels,
            selectedIndex = selectedTab.coerceAtMost(labels.lastIndex),
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(horizontal = WlDimens.screenPadding)
        )
        Crossfade(targetState = kind to selectedTab, modifier = Modifier.weight(1f), animationSpec = tween(200), label = "libraryTab") { (current, tab) ->
            when (current) {
                MediaKind.MOVIES -> when (tab) {
                    0 -> WatchedContent(onMovieClick = onMovieClick, onExplore = onExplore)
                    1 -> FavoritesContent(onMovieClick = onMovieClick, onExplore = onExplore)
                    else -> CollectionsContent(onCollectionClick = onCollectionClick)
                }

                MediaKind.SHOWS -> when (tab) {
                    0 -> TvWatchedContent(onShowClick = onShowClick, onExplore = onExploreShows)
                    else -> TvFavoritesContent(onShowClick = onShowClick, onExplore = onExploreShows)
                }
            }
        }
    }
}
