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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.collections.CollectionsContent
import com.nemanja.watchlog.ui.designsystem.WlTabRow
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.favorites.FavoritesContent
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.watched.WatchedContent

/** Watched, Favorites and Collections as three tabs of one screen; the choice survives opening a movie and coming back. */
@Composable
fun LibraryScreen(
    onMovieClick: (Int) -> Unit,
    onCollectionClick: (Long) -> Unit,
    onExplore: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(
        "${stringResource(R.string.watched_title)} (${uiState.watchedCount})",
        "${stringResource(R.string.favorites_title)} (${uiState.favoritesCount})",
        "${stringResource(R.string.collections_title)} (${uiState.collectionsCount})"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = stringResource(R.string.library_title))
        WlTabRow(
            labels = labels,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(horizontal = WlDimens.screenPadding)
        )
        Crossfade(targetState = selectedTab, modifier = Modifier.weight(1f), animationSpec = tween(200), label = "libraryTab") { tab ->
            when (tab) {
                0 -> WatchedContent(onMovieClick = onMovieClick, onExplore = onExplore)
                1 -> FavoritesContent(onMovieClick = onMovieClick, onExplore = onExplore)
                else -> CollectionsContent(onCollectionClick = onCollectionClick)
            }
        }
    }
}
