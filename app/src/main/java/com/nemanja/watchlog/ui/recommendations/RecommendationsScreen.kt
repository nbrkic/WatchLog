package com.nemanja.watchlog.ui.recommendations

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.ui.common.MovieListRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationsScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: RecommendationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Preporučeno za tebe") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazad")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.load(forceRefresh = true) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Osveži")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (val state = uiState) {
                RecommendationsUiState.Loading -> CircularProgressIndicator()

                RecommendationsUiState.NoData -> CenteredMessage(
                    "Još nemamo dovoljno podataka o tvom ukusu.\nOceni ili dodaj u omiljene bar 3 filma pa se vrati."
                )

                is RecommendationsUiState.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CenteredMessage("Preporuke trenutno nisu dostupne.\nProveri internet vezu.", MaterialTheme.colorScheme.error)
                    TextButton(onClick = { viewModel.load(forceRefresh = true) }) { Text("Pokušaj ponovo") }
                }

                is RecommendationsUiState.Content ->
                    if (state.items.isEmpty()) {
                        CenteredMessage("Trenutno nemamo novih preporuka za tebe.")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(state.items, key = { it.movie.id }) { recommendation ->
                                RecommendationRow(recommendation, onClick = { onMovieClick(recommendation.movie.id) })
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun RecommendationRow(recommendation: Recommendation, onClick: () -> Unit) {
    Column {
        MovieListRow(movie = recommendation.movie, onClick = onClick)
        val reason = recommendation.reasonLine()
        if (reason.isNotEmpty()) {
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Aligns under the title column: 16dp row padding + 64dp poster + 12dp gap.
                modifier = Modifier.padding(start = 92.dp, end = 16.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun CenteredMessage(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 32.dp)
    )
}
