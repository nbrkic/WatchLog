package com.nemanja.watchlog.ui.statistics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.common.HorizontalBarChart
import com.nemanja.watchlog.ui.common.SimpleBarChart
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                }
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            uiState.totalWatched == 0 -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.stats_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                    item { GeneralStats(uiState) }
                    item { ChartSection(stringResource(R.string.stats_ratings)) { SimpleBarChart(uiState.ratingDistribution) } }
                    item { ChartSection(stringResource(R.string.stats_genres)) { HorizontalBarChart(uiState.genreDistribution) } }
                    if (uiState.directorDistribution.isNotEmpty()) {
                        item { ChartSection(stringResource(R.string.stats_directors)) { HorizontalBarChart(uiState.directorDistribution) } }
                    }
                    if (uiState.actorDistribution.isNotEmpty()) {
                        item { ChartSection(stringResource(R.string.stats_actors)) { HorizontalBarChart(uiState.actorDistribution) } }
                    }
                    item { ChartSection(stringResource(R.string.stats_by_decade)) { SimpleBarChart(uiState.decadeDistribution) } }
                    item { ChartSection(stringResource(R.string.stats_activity)) { MonthlyActivityChart(uiState.monthlyActivity) } }
                }
            }
        }
    }
}

@Composable
private fun GeneralStats(uiState: StatisticsUiState) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            StatTile(stringResource(R.string.watched_title), uiState.totalWatched.toString(), Modifier.weight(1f))
            StatTile(stringResource(R.string.stats_watch_time), formatWatchTime(uiState.totalWatchTimeMinutes), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            StatTile(
                stringResource(R.string.profile_average_rating),
                uiState.averageRating?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                Modifier.weight(1f)
            )
            StatTile(stringResource(R.string.profile_favorite_genre), uiState.favoriteGenre ?: "—", Modifier.weight(1f))
        }
        if (uiState.topDirector != null || uiState.topActor != null) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                StatTile(
                    stringResource(R.string.stats_top_director),
                    uiState.topDirector?.let { "${it.person.name} (${it.movieCount})" } ?: "\u2014",
                    Modifier.weight(1f)
                )
                StatTile(
                    stringResource(R.string.stats_top_actor),
                    uiState.topActor?.let { "${it.person.name} (${it.movieCount})" } ?: "\u2014",
                    Modifier.weight(1f)
                )
            }
        }
        if (uiState.highestRated != null) {
            Text(
                text = stringResource(
                    R.string.stats_top_rated,
                    uiState.highestRated.movie.title,
                    uiState.highestRated.rating ?: 0
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChartSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        content()
    }
}

@Composable
private fun MonthlyActivityChart(activity: List<Pair<YearMonth, Int>>) {
    val locale = LocalConfiguration.current.locales[0]
    val labeled = remember(activity, locale) {
        activity.map { (month, count) -> month.month.getDisplayName(TextStyle.SHORT, locale) to count }
    }
    SimpleBarChart(labeled, barAreaHeight = 100.dp)
}

private fun formatWatchTime(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "—"
    return formatWatchMinutes(totalMinutes)
}
