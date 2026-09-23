package com.nemanja.watchlog.ui.details

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.ui.common.MoviePosterCard
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.common.tmdbImageUrl
import java.util.Locale

@Composable
fun MovieDetailsScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: MovieDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val markedWatchedMessage = stringResource(R.string.details_marked_watched)

    LaunchedEffect(uiState.justMarkedWatched) {
        if (uiState.justMarkedWatched) {
            snackbarHostState.showSnackbar(markedWatchedMessage)
            viewModel.consumeMarkedWatchedEvent()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.common_error, uiState.error.orEmpty()),
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(onClick = viewModel::load) { Text(stringResource(R.string.common_retry)) }
                        }
                    }
                }

                uiState.details != null -> {
                    MovieDetailsContent(
                        details = uiState.details!!,
                        isInWatchlist = uiState.isInWatchlist,
                        isFavorite = uiState.isFavorite,
                        onMovieClick = onMovieClick,
                        onToggleWatchlist = viewModel::toggleWatchlist,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onMarkWatched = viewModel::markAsWatched
                    )
                }
            }

            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(8.dp)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f), shape = CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun MovieDetailsContent(
    details: MovieDetails,
    isInWatchlist: Boolean,
    isFavorite: Boolean,
    onMovieClick: (Int) -> Unit,
    onToggleWatchlist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkWatched: () -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box {
            AsyncImage(
                model = tmdbImageUrl(details.backdropPath, TmdbImageSize.BACKDROP),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }

        Row(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-48).dp)) {
            MoviePosterImage(
                posterPath = details.posterPath,
                contentDescription = details.title,
                size = TmdbImageSize.POSTER_LARGE,
                modifier = Modifier.width(120.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.padding(top = 48.dp)) {
                Text(details.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (details.originalTitle.isNotBlank() && details.originalTitle != details.title) {
                    Text(
                        details.originalTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val year = details.releaseDate?.take(4).orEmpty()
                val runtimeText = details.runtime?.let { "${it / 60}h ${it % 60}min" }.orEmpty()
                Text(
                    listOf(year, runtimeText).filter { it.isNotBlank() }.joinToString("  •  "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-32).dp)) {
            if (details.tagline != null) {
                Text(
                    "“${details.tagline}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "TMDB ${String.format(Locale.US, "%.1f", details.voteAverage)}/10",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = pluralStringResource(R.plurals.details_votes, details.voteCount, details.voteCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isInWatchlist) {
                    Button(onClick = onToggleWatchlist) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.details_in_watchlist))
                    }
                } else {
                    OutlinedButton(onClick = onToggleWatchlist) {
                        Icon(Icons.Filled.BookmarkBorder, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.details_add_watchlist))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = onMarkWatched) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.watched_title))
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(if (isFavorite) R.string.favorites_remove else R.string.details_add_favorite),
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else LocalContentColor.current
                    )
                }
            }

            if (details.genres.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow {
                    items(details.genres, key = { it.id }) { genre ->
                        AssistChip(
                            onClick = {},
                            label = { Text(genre.name) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }

            if (details.trailerKey != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/watch?v=${details.trailerKey}")
                    )
                    context.startActivity(intent)
                }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.details_trailer))
                }
            }

            if (details.overview.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.details_overview), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(details.overview, style = MaterialTheme.typography.bodyMedium)
            }

            if (details.director != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.details_director), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(details.director, style = MaterialTheme.typography.bodyMedium)
            }

            if (details.cast.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.details_cast), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow {
                    items(details.cast, key = { it.id }) { cast -> CastMemberItem(cast) }
                }
            }

            if (details.productionCompanies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.details_production), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(details.productionCompanies.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
            }

            if (details.similarMovies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(stringResource(R.string.details_similar), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (details.similarMovies.isNotEmpty()) {
            LazyRow(modifier = Modifier.padding(start = 16.dp, bottom = 24.dp)) {
                items(details.similarMovies, key = { it.id }) { movie ->
                    MoviePosterCard(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CastMemberItem(cast: CastMember) {
    Column(
        modifier = Modifier.width(80.dp).padding(end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = tmdbImageUrl(cast.profilePath, TmdbImageSize.PROFILE),
            contentDescription = cast.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            cast.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            textAlign = TextAlign.Center
        )
        if (cast.character != null) {
            Text(
                cast.character,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
