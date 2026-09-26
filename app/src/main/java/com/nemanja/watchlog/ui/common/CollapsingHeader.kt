package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

@Stable
private class HeaderScroll {
    /** Full height of the header, as last measured. */
    var height = 0f

    /** 0 while the header is fully shown, down to -height once it has slid away. */
    var offset by mutableFloatStateOf(0f)
}

/**
 * A [header] (a search field, filters) above a scrolling [content] list. Scrolling the list down slides the header
 * out of the way so the list gets its room; the first scroll back up brings it straight back, wherever in the
 * list you are. The header follows the finger, it does not wait for the top of the list.
 *
 * The list must use [listState]. While [pinned] is true (loading, or nothing to scroll) the header stays put, and it
 * also returns on its own if the list becomes short enough to no longer scroll, so it can never be stuck hidden.
 */
@Composable
fun CollapsingHeaderLayout(
    listState: LazyListState,
    pinned: Boolean,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val scroll = remember { HeaderScroll() }
    val connection = remember(scroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val next = (scroll.offset + available.y).coerceIn(-scroll.height, 0f)
                val consumed = next - scroll.offset
                scroll.offset = next
                return Offset(0f, consumed)
            }
        }
    }

    LaunchedEffect(pinned, listState) {
        if (pinned) scroll.offset = 0f
        snapshotFlow { !listState.canScrollBackward && !listState.canScrollForward }
            .collect { fitsOnScreen -> if (fitsOnScreen) scroll.offset = 0f }
    }

    Layout(
        content = {
            Box { header() }
            Box { content() }
        },
        modifier = modifier.nestedScroll(connection).clipToBounds()
    ) { measurables, constraints ->
        val headerPlaceable = measurables[0].measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        scroll.height = headerPlaceable.height.toFloat()
        val offset = if (pinned) 0 else scroll.offset.coerceIn(-scroll.height, 0f).roundToInt()
        val shown = headerPlaceable.height + offset
        val contentHeight = (constraints.maxHeight - shown).coerceAtLeast(0)
        val contentPlaceable = measurables[1].measure(constraints.copy(minHeight = contentHeight, maxHeight = contentHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            headerPlaceable.placeRelative(0, offset)
            contentPlaceable.placeRelative(0, shown)
        }
    }
}
