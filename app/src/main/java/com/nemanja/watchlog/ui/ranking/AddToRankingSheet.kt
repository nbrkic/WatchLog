package com.nemanja.watchlog.ui.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.AddBlock
import com.nemanja.watchlog.domain.model.RankableItem
import com.nemanja.watchlog.domain.model.RankedType
import com.nemanja.watchlog.domain.model.RankingKind
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.designsystem.WlBottomSheet
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlSearchField
import com.nemanja.watchlog.ui.designsystem.WlSegmented
import com.nemanja.watchlog.ui.theme.wl

/**
 * Puts titles into a ranking. Empty, it offers the user's own favorites and best rated; typing searches TMDB. The
 * sheet stays open after an add so a whole top ten can be filled in one go.
 */
@Composable
fun AddToRankingSheet(
    state: RankingUiState,
    kind: RankingKind,
    onQueryChange: (String) -> Unit,
    onTypeChange: (RankedType) -> Unit,
    onRetry: () -> Unit,
    onAdd: (RankableItem) -> Unit,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.wl
    val ranked = state.detail?.entries.orEmpty().mapTo(HashSet()) { it.item.type to it.item.id }
    val searchingShows = state.searchType == RankedType.SHOW

    WlBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.ranking_add),
            style = MaterialTheme.typography.titleLarge,
            color = c.textPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        WlSearchField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = stringResource(if (searchingShows) R.string.collections_search_shows_hint else R.string.collections_search_hint)
        )
        // Movies or shows only matters when the ranking takes both; a movies-only ranking searches movies.
        if (kind == RankingKind.MIXED) {
            WlSegmented(
                options = listOf(
                    RankedType.MOVIE to stringResource(R.string.media_movies),
                    RankedType.SHOW to stringResource(R.string.media_shows)
                ),
                selected = state.searchType,
                onSelect = onTypeChange,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        state.addBlock?.let { block ->
            Text(
                text = stringResource(block.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = c.error,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        when {
            !state.isSearchActive -> Suggestions(state.suggestions, onAdd)

            state.isSearching && state.results.isEmpty() -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center
            ) { CircularProgressIndicator(color = c.primary, modifier = Modifier.size(28.dp)) }

            state.searchError != null && state.results.isEmpty() -> ErrorState(kind = state.searchError, onRetry = onRetry)

            state.results.isEmpty() -> WlEmptyState(
                icon = Icons.Outlined.SearchOff,
                title = stringResource(R.string.common_no_results)
            )

            else -> Column {
                state.results.forEach { item ->
                    PickRow(item = item, alreadyIn = (item.type to item.id) in ranked, onAdd = onAdd)
                }
            }
        }
    }
}

@Composable
private fun Suggestions(items: List<RankableItem>, onAdd: (RankableItem) -> Unit) {
    val c = MaterialTheme.wl
    Text(
        text = stringResource(R.string.ranking_suggestions),
        style = MaterialTheme.typography.titleSmall,
        color = c.textSecondary,
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
    )
    if (items.isEmpty()) {
        Text(
            text = stringResource(R.string.ranking_suggestions_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textMuted,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    } else {
        Column {
            items.forEach { item -> PickRow(item = item, alreadyIn = false, onAdd = onAdd) }
        }
    }
}

/** A title to pick: poster, name, year, and a "+" (or a check when it is already in the ranking). */
@Composable
private fun PickRow(item: RankableItem, alreadyIn: Boolean, onAdd: (RankableItem) -> Unit) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !alreadyIn) { onAdd(item) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoviePosterImage(
            posterPath = item.posterPath,
            contentDescription = item.title,
            size = TmdbImageSize.POSTER_SMALL,
            modifier = Modifier.width(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = itemMeta(item, showType = true),
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted
            )
        }
        if (alreadyIn) {
            WlIconButton(
                icon = Icons.Outlined.CheckCircle,
                contentDescription = stringResource(R.string.collections_already_added),
                onClick = {},
                tint = c.primary,
                enabled = false
            )
        } else {
            WlIconButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.ranking_add_item, item.title),
                onClick = { onAdd(item) },
                tint = c.primary,
                filled = true
            )
        }
    }
}

/** "2010 · Movie": the year when known and, where the two kinds mix, what it is. */
@Composable
fun itemMeta(item: RankableItem, showType: Boolean): String {
    val type = if (showType) {
        stringResource(if (item.type == RankedType.MOVIE) R.string.ranking_type_movie else R.string.ranking_type_show)
    } else null
    return listOfNotNull(item.year, type).joinToString(" · ")
}

fun AddBlock.messageRes(): Int = when (this) {
    AddBlock.FULL -> R.string.ranking_block_full
    AddBlock.DUPLICATE -> R.string.ranking_block_duplicate
    AddBlock.WRONG_KIND -> R.string.ranking_block_wrong_kind
}
