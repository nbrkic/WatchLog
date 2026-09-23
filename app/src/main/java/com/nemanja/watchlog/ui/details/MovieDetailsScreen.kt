package com.nemanja.watchlog.ui.details

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.isUnreleased
import com.nemanja.watchlog.domain.model.parseReleaseDate
import com.nemanja.watchlog.ui.common.DetailsSkeleton
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MoviePosterCard
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.common.formatMillis
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.rememberCrossfadeRequest
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.common.tmdbImageUrl
import com.nemanja.watchlog.ui.watched.WatchEntrySheet
import java.util.Locale

@Composable
fun MovieDetailsScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    viewModel: MovieDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLogSheet by remember { mutableStateOf(false) }
    var editingWatch by remember { mutableStateOf<WatchedEntry?>(null) }
    val markedWatchedMessage = stringResource(R.string.details_marked_watched)

    LaunchedEffect(uiState.justMarkedWatched) {
        if (uiState.justMarkedWatched) {
            snackbarHostState.showSnackbar(markedWatchedMessage)
            viewModel.consumeMarkedWatchedEvent()
        }
    }

    val loadedDetails = uiState.details
    if (showLogSheet && loadedDetails != null) {
        WatchEntrySheet(
            title = stringResource(
                if (uiState.watches.isEmpty()) R.string.watch_sheet_title_new else R.string.watch_sheet_title_again
            ),
            initial = WatchEntryDraft.forToday(),
            runtimeMinutes = loadedDetails.runtime,
            onSave = { draft ->
                viewModel.logWatch(draft)
                showLogSheet = false
            },
            onDismiss = { showLogSheet = false }
        )
    }
    editingWatch?.let { entry ->
        WatchEntrySheet(
            title = entry.movie.title,
            initial = WatchEntryDraft.from(entry),
            runtimeMinutes = entry.movie.runtime,
            onSave = { draft ->
                viewModel.updateWatch(entry.id, draft)
                editingWatch = null
            },
            onDelete = {
                viewModel.deleteWatch(entry.id)
                editingWatch = null
            },
            onDismiss = { editingWatch = null }
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> DetailsSkeleton()

                uiState.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ErrorState(kind = uiState.error ?: ErrorKind.UNKNOWN, onRetry = viewModel::load)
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
                        onMarkWatched = { showLogSheet = true },
                        watches = uiState.watches,
                        onEditWatch = { editingWatch = it }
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
    onMarkWatched: () -> Unit,
    watches: List<WatchedEntry>,
    onEditWatch: (WatchedEntry) -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box {
            AsyncImage(
                model = rememberCrossfadeRequest(tmdbImageUrl(details.backdropPath, TmdbImageSize.BACKDROP)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }

        val releaseDate = parseReleaseDate(details.releaseDate)
        val unreleased = isUnreleased(releaseDate)

        Row(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-48).dp)) {
            MoviePosterImage(
                posterPath = details.posterPath,
                contentDescription = details.title,
                size = TmdbImageSize.POSTER_LARGE,
                modifier = Modifier.width(120.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            // The row is pulled up 48dp over the backdrop, so 48dp puts the title exactly on the backdrop's
            // bottom edge; the extra 48dp puts it well below the image, level with the middle of the poster.
            // A film that isn't out yet has an extra release-date line under the title, so it sits 24dp higher.
            Column(modifier = Modifier.padding(top = if (unreleased) 72.dp else 96.dp)) {
                Text(details.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (details.originalTitle.isNotBlank() && details.originalTitle != details.title) {
                    Text(
                        details.originalTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val dateFormatter = rememberDateFormatter()
                // For a film that isn't out yet the exact day matters more than the year: it gets its own line.
                val year = if (unreleased) "" else details.releaseDate?.take(4).orEmpty()
                val runtimeText = details.runtime?.let { "${it / 60}h ${it % 60}min" }.orEmpty()
                Text(
                    listOf(year, runtimeText).filter { it.isNotBlank() }.joinToString("  •  "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (unreleased && releaseDate != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.details_releases_on, dateFormatter.format(releaseDate)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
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
                // Nobody has watched a film that hasn't been released yet.
                if (!unreleased) {
                    Spacer(modifier = Modifier.width(8.dp))
                    // Filled once the movie has been watched, like the watchlist button; tapping it logs another watch.
                    if (watches.isNotEmpty()) {
                        Button(onClick = onMarkWatched) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.watched_title))
                        }
                    } else {
                        OutlinedButton(onClick = onMarkWatched) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.watched_title))
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onToggleFavorite) {
                    HeartIcon(isFavorite)
                }
            }

            if (watches.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    stringResource(R.string.details_your_watches),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                watches.forEach { entry -> WatchEntryCard(entry = entry, onClick = { onEditWatch(entry) }) }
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

            if (details.directors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.details_director), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(details.directors.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodyMedium)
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

/** The heart pops when the movie becomes a favorite (not when the screen opens on one that already is). */
@Composable
private fun HeartIcon(isFavorite: Boolean) {
    val scale = remember { Animatable(1f) }
    var wasFavorite by remember { mutableStateOf(isFavorite) }
    LaunchedEffect(isFavorite) {
        if (isFavorite && !wasFavorite) {
            scale.animateTo(1.3f, tween(90))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
        wasFavorite = isFavorite
    }
    val tint by animateColorAsState(
        if (isFavorite) MaterialTheme.colorScheme.error else LocalContentColor.current,
        label = "heartTint"
    )
    Icon(
        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        contentDescription = stringResource(if (isFavorite) R.string.favorites_remove else R.string.details_add_favorite),
        tint = tint,
        modifier = Modifier.scale(scale.value)
    )
}

/** The user's own record of one watch; the star is tinted differently from the TMDB rating above on purpose. */
@Composable
private fun WatchEntryCard(entry: WatchedEntry, onClick: () -> Unit) {
    val dateFormatter = rememberDateFormatter()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dateFormatter.formatMillis(entry.watchedAt),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                entry.session?.durationMinutes?.let { minutes ->
                    Text(
                        text = "  \u2022  ${formatWatchMinutes(minutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (entry.rating != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${entry.rating}/10", style = MaterialTheme.typography.bodyMedium)
                }
            }
            entry.review?.takeIf { it.isNotBlank() }?.let { review ->
                Text(
                    text = review,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            entry.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        Icon(
            Icons.Filled.Edit,
            contentDescription = stringResource(R.string.details_edit_watch),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CastMemberItem(cast: CastMember) {
    Column(
        modifier = Modifier.width(80.dp).padding(end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = rememberCrossfadeRequest(tmdbImageUrl(cast.profilePath, TmdbImageSize.PROFILE)),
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
