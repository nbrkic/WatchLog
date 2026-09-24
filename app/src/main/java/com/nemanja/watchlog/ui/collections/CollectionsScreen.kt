package com.nemanja.watchlog.ui.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.Collection
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlFab
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl

/** Your collections as small personal shelves, with the "new collection" button; lives inside the Library tab. */
@Composable
fun CollectionsContent(
    onCollectionClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CollectionNameDialog(
            title = stringResource(R.string.collections_new),
            onConfirm = { name, description ->
                viewModel.createCollection(name, description)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> MovieListSkeleton()

            uiState.collections.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.CollectionsBookmark,
                        title = stringResource(R.string.collections_empty_title),
                        message = stringResource(R.string.collections_empty_message),
                        actionLabel = stringResource(R.string.collections_new),
                        onAction = { showCreateDialog = true }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.collections, key = { it.id }) { collection ->
                        CollectionCard(collection = collection, onClick = { onCollectionClick(collection.id) })
                    }
                }
            }
        }

        // The button is hidden while the empty state offers the same action.
        if (uiState.collections.isNotEmpty()) {
            WlFab(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.collections_new),
                onClick = { showCreateDialog = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }
}

/** "3 movies", "2 shows" or "3 movies · 2 shows", whichever the collection has. */
@Composable
private fun collectionContents(collection: Collection): String {
    val movies = pluralStringResource(R.plurals.collections_movie_count, collection.movieCount, collection.movieCount)
    if (collection.showCount == 0) return movies
    val shows = pluralStringResource(R.plurals.collections_show_count, collection.showCount, collection.showCount)
    return if (collection.movieCount == 0) shows else "$movies · $shows"
}

/** A dark elevated card with a thin light-blue edge on the left. */
@Composable
private fun CollectionCard(collection: Collection, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    WlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(c.primary.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = collectionContents(collection),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (!collection.description.isNullOrBlank()) {
                        Text(
                            text = collection.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
