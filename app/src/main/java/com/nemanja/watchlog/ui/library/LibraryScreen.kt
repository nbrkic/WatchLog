package com.nemanja.watchlog.ui.library

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.collections.CollectionsContent
import com.nemanja.watchlog.ui.favorites.FavoritesContent
import com.nemanja.watchlog.ui.watched.WatchedContent

private data class LibraryTab(@StringRes val titleRes: Int, val count: Int)

/** Watched, Favorites and Collections as three tabs of one screen; the choice survives opening a movie and coming back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onMovieClick: (Int) -> Unit,
    onCollectionClick: (Long) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        LibraryTab(R.string.watched_title, uiState.watchedCount),
        LibraryTab(R.string.favorites_title, uiState.favoritesCount),
        LibraryTab(R.string.collections_title, uiState.collectionsCount)
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.library_title)) }) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = "${stringResource(tab.titleRes)} (${tab.count})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
            Crossfade(targetState = selectedTab, modifier = Modifier.weight(1f), label = "libraryTab") { tab ->
                when (tab) {
                    0 -> WatchedContent(onMovieClick = onMovieClick)
                    1 -> FavoritesContent(onMovieClick = onMovieClick)
                    else -> CollectionsContent(onCollectionClick = onCollectionClick)
                }
            }
        }
    }
}
