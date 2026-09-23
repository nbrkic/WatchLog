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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.ui.common.HorizontalBarChart
import com.nemanja.watchlog.ui.common.SimpleBarChart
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
                title = { Text("Statistika") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazad")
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
                        text = "Kad odgledaš par filmova, ovde ćeš videti statistiku.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                    item { GeneralStats(uiState) }
                    item { ChartSection("Ocene") { SimpleBarChart(uiState.ratingDistribution) } }
                    item { ChartSection("Žanrovi") { HorizontalBarChart(uiState.genreDistribution) } }
                    item { ChartSection("Po deceniji") { SimpleBarChart(uiState.decadeDistribution) } }
                    item { ChartSection("Aktivnost (12 meseci)") { SimpleBarChart(uiState.monthlyActivity, barAreaHeight = 100.dp) } }
                }
            }
        }
    }
}

@Composable
private fun GeneralStats(uiState: StatisticsUiState) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            StatTile("Odgledano", uiState.totalWatched.toString(), Modifier.weight(1f))
            StatTile("Vreme gledanja", formatWatchTime(uiState.totalWatchTimeMinutes), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            StatTile(
                "Prosečna ocena",
                uiState.averageRating?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                Modifier.weight(1f)
            )
            StatTile("Omiljeni žanr", uiState.favoriteGenre ?: "—", Modifier.weight(1f))
        }
        if (uiState.highestRated != null) {
            Text(
                text = "Najbolje ocenjen: ${uiState.highestRated.movie.title} (${uiState.highestRated.rating}/10)",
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
        Text(value, style = MaterialTheme.typography.titleLarge)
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

private fun formatWatchTime(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "—"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}min" else "${minutes}min"
}
