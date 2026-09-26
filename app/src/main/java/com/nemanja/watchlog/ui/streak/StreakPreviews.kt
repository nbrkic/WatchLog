package com.nemanja.watchlog.ui.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.StreakLevel
import com.nemanja.watchlog.domain.model.StreakState
import com.nemanja.watchlog.domain.model.computeStreak
import com.nemanja.watchlog.ui.theme.WatchLogTheme
import com.nemanja.watchlog.ui.theme.wl
import java.time.LocalDate

private val PreviewToday: LocalDate = LocalDate.of(2026, 9, 24)

/** A streak of [days] days ending today (or yesterday), as the app would compute it from the watch history. */
private fun previewStreak(days: Int, watchedToday: Boolean = true): StreakState {
    val last = if (watchedToday) PreviewToday else PreviewToday.minusDays(1)
    return computeStreak((0 until days).map { last.minusDays(it.toLong()) }.toSet(), PreviewToday)
}

@Composable
private fun PreviewSurface(content: @Composable () -> Unit) {
    WatchLogTheme {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.wl.background)) { content() }
    }
}

@Preview(name = "Flames - all levels, big", widthDp = 400, heightDp = 200)
@Composable
private fun StreakFlamesPreview() = PreviewSurface {
    Row(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(null.flameIcon(), contentDescription = null, tint = null.flameColor(), modifier = Modifier.size(48.dp))
        StreakLevel.entries.forEach { level ->
            Icon(level.flameIcon(), contentDescription = null, tint = level.flameColor(), modifier = Modifier.size(48.dp))
        }
    }
}

@Preview(name = "Badges - all levels", widthDp = 400, heightDp = 120, showBackground = true)
@Composable
private fun StreakBadgesPreview() = PreviewSurface {
    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StreakBadge(days = 0, level = null, onClick = {})
        StreakLevel.entries.forEach { StreakBadge(days = it.minDays, level = it, onClick = {}) }
    }
}

/** 31 days is past the top level, so every rung of the ladder is unlocked. */
@Preview(name = "All unlocked (31 days)", widthDp = 400, heightDp = 1500)
@Composable
private fun AllUnlockedPreview() = PreviewSurface { StreakContent(previewStreak(31), onBack = {}, onOpenDay = {}) }

@Preview(name = "1 - Spark (1 day)", widthDp = 400, heightDp = 1500)
@Composable
private fun SparkPreview() = PreviewSurface { StreakContent(previewStreak(1), onBack = {}, onOpenDay = {}) }

@Preview(name = "2 - Flame (3 days)", widthDp = 400, heightDp = 1500)
@Composable
private fun FlamePreview() = PreviewSurface { StreakContent(previewStreak(3), onBack = {}, onOpenDay = {}) }

@Preview(name = "3 - Blaze (7 days)", widthDp = 400, heightDp = 1500)
@Composable
private fun BlazePreview() = PreviewSurface { StreakContent(previewStreak(7), onBack = {}, onOpenDay = {}) }

@Preview(name = "4 - Inferno (14 days)", widthDp = 400, heightDp = 1500)
@Composable
private fun InfernoPreview() = PreviewSurface { StreakContent(previewStreak(14), onBack = {}, onOpenDay = {}) }

@Preview(name = "No streak", widthDp = 400, heightDp = 1500)
@Composable
private fun NoStreakPreview() = PreviewSurface { StreakContent(previewStreak(0), onBack = {}, onOpenDay = {}) }
