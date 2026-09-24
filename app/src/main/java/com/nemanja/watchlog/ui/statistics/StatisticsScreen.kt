package com.nemanja.watchlog.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.ui.common.HorizontalBarChart
import com.nemanja.watchlog.ui.common.RatingLineChart
import com.nemanja.watchlog.ui.common.SimpleBarChart
import com.nemanja.watchlog.ui.common.SkeletonBox
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** The full statistics page. Lives inside the Profile tab, which supplies the top bar. */
@Composable
fun StatisticsContent(
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> {
            Column(
                modifier = modifier.fillMaxSize().padding(WlDimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(3) { SkeletonBox(Modifier.fillMaxWidth().height(84.dp), WlShapes.card) }
            }
        }

        uiState.totalWatched == 0 -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(
                    icon = Icons.Outlined.BarChart,
                    title = stringResource(R.string.stats_empty_title),
                    message = stringResource(R.string.stats_empty)
                )
            }
        }

        else -> {
            val c = MaterialTheme.wl
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { SummaryGrid(uiState) }
                item { ChartSection(stringResource(R.string.stats_ratings)) { SimpleBarChart(uiState.ratingDistribution, barColor = c.primary) } }
                if (uiState.ratingTrend.size >= 2) {
                    item { ChartSection(stringResource(R.string.stats_rating_trend)) { RatingTrendChart(uiState.ratingTrend) } }
                }
                item { ChartSection(stringResource(R.string.stats_genres)) { HorizontalBarChart(uiState.genreDistribution, barColor = c.primary) } }
                if (uiState.directorDistribution.isNotEmpty()) {
                    item { ChartSection(stringResource(R.string.stats_directors)) { HorizontalBarChart(uiState.directorDistribution, barColor = c.secondary) } }
                }
                if (uiState.actorDistribution.isNotEmpty()) {
                    item { ChartSection(stringResource(R.string.stats_actors)) { HorizontalBarChart(uiState.actorDistribution, barColor = c.secondary) } }
                }
                item { ChartSection(stringResource(R.string.stats_by_decade)) { SimpleBarChart(uiState.decadeDistribution, barColor = c.secondary) } }
                if (uiState.yearlyActivity.size >= 2) {
                    item { ChartSection(stringResource(R.string.stats_per_year)) { SimpleBarChart(uiState.yearlyActivity, barColor = c.secondary) } }
                }
                item { ChartSection(stringResource(R.string.stats_activity)) { MonthlyActivityChart(uiState.monthlyActivity) } }
            }
        }
    }
}

/** The headline figures as compact tiles: two per row, and the long names (director, actor) on their own. */
@Composable
private fun SummaryGrid(uiState: StatisticsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(stringResource(R.string.watched_title), uiState.totalWatched.toString(), Modifier.weight(1f))
            StatTile(stringResource(R.string.stats_watch_time), formatWatchTime(uiState.totalWatchTimeMinutes), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = stringResource(R.string.profile_average_rating),
                value = uiState.averageRating?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                modifier = Modifier.weight(1f),
                showStar = uiState.averageRating != null
            )
            StatTile(stringResource(R.string.profile_favorite_genre), uiState.favoriteGenre ?: "—", Modifier.weight(1f))
        }
        // Names are long, so each gets a full-width tile of its own.
        uiState.topDirector?.let { director ->
            StatTile(
                stringResource(R.string.stats_top_director),
                "${director.person.name} (${director.movieCount})",
                Modifier.fillMaxWidth()
            )
        }
        uiState.topActor?.let { actor ->
            StatTile(
                stringResource(R.string.stats_top_actor),
                "${actor.person.name} (${actor.movieCount})",
                Modifier.fillMaxWidth()
            )
        }
        if (uiState.highestRated != null || uiState.lowestRated != null) {
            WlCard(modifier = Modifier.fillMaxWidth(), shape = WlShapes.card) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.highestRated?.let { best ->
                        RatedLine(stringResource(R.string.stats_highest_label), best.movie.title, best.rating ?: 0.0)
                    }
                    uiState.lowestRated?.let { worst ->
                        RatedLine(stringResource(R.string.stats_lowest_label), worst.movie.title, worst.rating ?: 0.0)
                    }
                }
            }
        }
    }
}

@Composable
internal fun RatedLine(label: String, title: String, rating: Double) {
    val c = MaterialTheme.wl
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(14.dp))
        Text(
            text = " ${formatRating(rating)}/10",
            style = MaterialTheme.typography.labelLarge,
            color = c.personalRating
        )
    }
}

@Composable
internal fun StatTile(label: String, value: String, modifier: Modifier = Modifier, showStar: Boolean = false) {
    val c = MaterialTheme.wl
    WlCard(modifier = modifier, shape = WlShapes.card) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showStar) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.padding(start = 6.dp).size(18.dp)
                    )
                }
            }
        }
    }
}

/** Each chart sits in its own quiet surface: a title and the chart, nothing else. */
@Composable
internal fun ChartSection(title: String, content: @Composable () -> Unit) {
    WlCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.wl.textPrimary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            content()
        }
    }
}

@Composable
private fun RatingTrendChart(trend: List<Pair<YearMonth, Double>>) {
    val locale = LocalConfiguration.current.locales[0]
    val labeled = remember(trend, locale) {
        // Month and two-digit year, because the first and last point can be in different years.
        trend.map { (month, average) -> "${month.month.getDisplayName(TextStyle.SHORT, locale)} ${month.year % 100}" to average }
    }
    RatingLineChart(labeled)
}

@Composable
internal fun MonthlyActivityChart(activity: List<Pair<YearMonth, Int>>) {
    val locale = LocalConfiguration.current.locales[0]
    val labeled = remember(activity, locale) {
        activity.map { (month, count) -> month.month.getDisplayName(TextStyle.SHORT, locale) to count }
    }
    SimpleBarChart(labeled, barAreaHeight = 100.dp, barColor = MaterialTheme.wl.primary)
}

internal fun formatWatchTime(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "—"
    return formatWatchMinutes(totalMinutes)
}

