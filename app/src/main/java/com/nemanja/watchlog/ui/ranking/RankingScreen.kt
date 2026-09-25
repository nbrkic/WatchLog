package com.nemanja.watchlog.ui.ranking

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.RankedType
import com.nemanja.watchlog.domain.model.RankingDetail
import com.nemanja.watchlog.domain.model.RankingEntry
import com.nemanja.watchlog.domain.model.RankingKind
import com.nemanja.watchlog.domain.model.allowedKinds
import com.nemanja.watchlog.domain.model.moved
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlDialog
import com.nemanja.watchlog.ui.designsystem.WlDropdownMenu
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlFab
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlInfoChip
import com.nemanja.watchlog.ui.designsystem.WlMenuItem
import com.nemanja.watchlog.ui.designsystem.WlProgressBar
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** How many empty places are drawn under the filled ones; a top 250 would otherwise be a very long list of nothing. */
private const val MAX_VISIBLE_EMPTY_PLACES = 10

@Composable
fun RankingScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    viewModel: RankingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    var showEditSheet by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val detail = uiState.detail
    val ranking = detail?.ranking

    // The last place was just filled: nothing more can be added, so the sheet has done its job.
    LaunchedEffect(ranking?.isFull) {
        if (ranking?.isFull == true) showAddSheet = false
    }

    if (showEditSheet && detail != null) {
        RankingFormSheet(
            title = stringResource(R.string.rankings_edit),
            initialName = detail.ranking.name,
            initialDescription = detail.ranking.description.orEmpty(),
            initialSize = detail.ranking.size,
            initialKind = detail.ranking.kind,
            entryCount = detail.entries.size,
            allowedKinds = allowedKinds(detail.entries),
            onConfirm = { name, description, size, kind ->
                viewModel.update(name, description, size, kind)
                showEditSheet = false
            },
            onDismiss = { showEditSheet = false }
        )
    }

    if (showAddSheet && ranking != null) {
        AddToRankingSheet(
            state = uiState,
            kind = ranking.kind,
            onQueryChange = viewModel::onSearchQueryChanged,
            onTypeChange = viewModel::onSearchTypeChanged,
            onRetry = viewModel::retrySearch,
            onAdd = viewModel::add,
            onDismiss = {
                showAddSheet = false
                viewModel.clearSearch()
            }
        )
    }

    if (showDeleteDialog) {
        WlDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = stringResource(R.string.ranking_delete_title),
            confirmButton = {
                WlButton(onClick = { showDeleteDialog = false; viewModel.delete(onBack) }) {
                    Text(stringResource(R.string.ranking_delete_confirm))
                }
            },
            dismissButton = {
                WlTextButton(onClick = { showDeleteDialog = false }, color = MaterialTheme.wl.textSecondary) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        ) {
            Text(
                text = stringResource(R.string.ranking_delete_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.wl.textSecondary
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            WlTopBar(
                title = ranking?.name.orEmpty(),
                onBack = onBack,
                actions = {
                    if (ranking != null) {
                        Box {
                            WlIconButton(
                                icon = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.common_options),
                                onClick = { menuExpanded = true },
                                tint = MaterialTheme.wl.textPrimary,
                                filled = true
                            )
                            WlDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                WlMenuItem(
                                    text = stringResource(R.string.common_edit),
                                    leadingIcon = Icons.Outlined.Edit,
                                    onClick = { menuExpanded = false; showEditSheet = true }
                                )
                                WlMenuItem(
                                    text = stringResource(R.string.rankings_delete),
                                    leadingIcon = Icons.Outlined.Delete,
                                    destructive = true,
                                    onClick = { menuExpanded = false; showDeleteDialog = true }
                                )
                            }
                        }
                    }
                }
            )

            when {
                uiState.isLoading -> MovieListSkeleton()

                detail == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.EmojiEvents,
                        title = stringResource(R.string.ranking_missing)
                    )
                }

                else -> RankingList(
                    detail = detail,
                    onEntryClick = { entry ->
                        when (entry.item.type) {
                            RankedType.MOVIE -> onMovieClick(entry.item.id)
                            RankedType.SHOW -> onShowClick(entry.item.id)
                        }
                    },
                    onAdd = { showAddSheet = true },
                    onRemove = viewModel::remove,
                    onReorder = viewModel::reorder
                )
            }
        }

        if (ranking != null && !ranking.isFull) {
            WlFab(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.ranking_add),
                onClick = { showAddSheet = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }
}

/**
 * The numbered list. A copy of the order is kept while a row is dragged (the ranks renumber live) and stored once
 * the finger lifts; rows are matched by entry id, never by index, because the header sits above them.
 */
@Composable
private fun RankingList(
    detail: RankingDetail,
    onEntryClick: (RankingEntry) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit
) {
    val ranking = detail.ranking
    var order by remember(detail.entries) { mutableStateOf(detail.entries) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = order.indexOfFirst { it.id == from.key }
        val toIndex = order.indexOfFirst { it.id == to.key }
        if (fromIndex >= 0 && toIndex >= 0) order = order.moved(fromIndex, toIndex)
    }
    val emptyPlaces = ranking.size - order.size
    val showMixedTypes = ranking.kind == RankingKind.MIXED

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item(key = "header") { RankingHeader(detail) }

        items(order, key = { it.id }) { entry ->
            ReorderableItem(reorderState, key = entry.id) { isDragging ->
                val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp, label = "rankRowLift")
                Surface(
                    shadowElevation = elevation,
                    shape = WlShapes.card,
                    color = if (isDragging) MaterialTheme.wl.surface2 else MaterialTheme.colorScheme.background
                ) {
                    RankRow(
                        rank = order.indexOfFirst { it.id == entry.id } + 1,
                        entry = entry,
                        showType = showMixedTypes,
                        onClick = { onEntryClick(entry) },
                        onRemove = { onRemove(entry.id) },
                        dragHandle = {
                            Box(
                                modifier = Modifier
                                    .size(WlDimens.touchTarget)
                                    .draggableHandle(onDragStopped = {
                                        val ids = order.map { it.id }
                                        if (ids != detail.entries.map { it.id }) onReorder(ids)
                                    }),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.DragHandle,
                                    contentDescription = stringResource(R.string.ranking_drag),
                                    tint = MaterialTheme.wl.textMuted
                                )
                            }
                        }
                    )
                }
            }
        }

        items(
            count = minOf(emptyPlaces, MAX_VISIBLE_EMPTY_PLACES).coerceAtLeast(0),
            key = { "empty-$it" }
        ) { index ->
            EmptyPlace(rank = order.size + index + 1, onClick = onAdd)
        }

        if (emptyPlaces > MAX_VISIBLE_EMPTY_PLACES) {
            item(key = "more-places") {
                val more = emptyPlaces - MAX_VISIBLE_EMPTY_PLACES
                Text(
                    text = pluralStringResource(R.plurals.ranking_more_places, more, more),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.wl.textMuted,
                    modifier = Modifier.padding(horizontal = WlDimens.screenPadding, vertical = 12.dp)
                )
            }
        }
    }
}

/** Description, how full the ranking is, and (when there is something to move) how to move it. */
@Composable
private fun RankingHeader(detail: RankingDetail) {
    val c = MaterialTheme.wl
    val ranking = detail.ranking
    Column(modifier = Modifier.padding(horizontal = WlDimens.screenPadding).padding(bottom = 12.dp)) {
        if (!ranking.description.isNullOrBlank()) {
            Text(
                text = ranking.description,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ranking_progress, ranking.entryCount, ranking.size),
                style = MaterialTheme.typography.labelLarge,
                color = c.primary,
                modifier = Modifier.weight(1f)
            )
            WlInfoChip(label = ranking.kind.label())
        }
        Spacer(modifier = Modifier.size(8.dp))
        WlProgressBar(fraction = ranking.entryCount.toFloat() / ranking.size)
        if (detail.entries.size >= 2) {
            Text(
                text = stringResource(R.string.ranking_reorder_hint),
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/** One ranked title: its number, poster, name, and the handle and button on the right. */
@Composable
private fun RankRow(
    rank: Int,
    entry: RankingEntry,
    showType: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    dragHandle: @Composable () -> Unit
) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RankNumber(rank)
        MoviePosterImage(
            posterPath = entry.item.posterPath,
            contentDescription = entry.item.title,
            size = TmdbImageSize.POSTER_SMALL,
            modifier = Modifier.width(52.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.item.title,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = itemMeta(entry.item, showType)
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        dragHandle()
        WlIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.ranking_remove),
            onClick = onRemove,
            tint = c.textMuted
        )
    }
}

/** The big number at the left; the podium (1-3) is light blue. */
@Composable
private fun RankNumber(rank: Int) {
    Text(
        text = rank.toString(),
        style = MaterialTheme.typography.titleLarge,
        color = if (rank <= 3) MaterialTheme.wl.primary else MaterialTheme.wl.textMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(44.dp)
    )
}

/** A place nobody holds yet; tapping it opens the add sheet. */
@Composable
private fun EmptyPlace(rank: Int, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RankNumber(rank)
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 78.dp)
                .background(c.surface1, WlShapes.poster)
                .border(1.dp, c.border, WlShapes.poster),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.ranking_slot_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textMuted
        )
    }
}
