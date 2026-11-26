package com.nemanja.watchlog.ui.details

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.FranchiseTimeline
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.formatCompactUsd
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.domain.model.isUnreleased
import com.nemanja.watchlog.domain.model.parseReleaseDate
import com.nemanja.watchlog.ui.common.DetailsSkeleton
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MoviePosterCard
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.SectionHeader
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.common.formatMillis
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.rememberAgeRatingText
import com.nemanja.watchlog.ui.common.rememberCrossfadeRequest
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.common.tmdbImageUrl
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlSnackbarHost
import com.nemanja.watchlog.ui.designsystem.WlTonalButton
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import com.nemanja.watchlog.ui.watched.WatchEntrySheet
import java.util.Locale

@Composable
fun MovieDetailsScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onPersonClick: (Int, PersonRole) -> Unit,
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
                    onPersonClick = onPersonClick,
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onMarkWatched = { showLogSheet = true },
                    watches = uiState.watches,
                    onEditWatch = { editingWatch = it },
                    franchise = uiState.franchise,
                    watchedMovieIds = uiState.watchedMovieIds
                )
            }
        }

        WlIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(R.string.common_back),
            onClick = onBack,
            tint = MaterialTheme.wl.textPrimary,
            filled = true,
            modifier = Modifier.statusBarsPadding().padding(WlDimens.screenPadding)
        )

        WlSnackbarHost(
            hostState = snackbarHostState,
            icon = Icons.Outlined.CheckCircle,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovieDetailsContent(
    details: MovieDetails,
    isInWatchlist: Boolean,
    isFavorite: Boolean,
    onMovieClick: (Int) -> Unit,
    onPersonClick: (Int, PersonRole) -> Unit,
    onToggleWatchlist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkWatched: () -> Unit,
    watches: List<WatchedEntry>,
    onEditWatch: (WatchedEntry) -> Unit,
    franchise: FranchiseTimeline?,
    watchedMovieIds: Set<Int>
) {
    val context = LocalContext.current
    val c = MaterialTheme.wl

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Hero: the backdrop with a scrim that darkens the top (for the back button) and melts into the background at the bottom.
        Box {
            AsyncImage(
                model = rememberCrossfadeRequest(tmdbImageUrl(details.backdropPath, TmdbImageSize.BACKDROP)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(c.surface2)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.4f to Color.Transparent,
                            1f to c.background
                        )
                    )
            )
        }

        val releaseDate = parseReleaseDate(details.releaseDate)
        val unreleased = isUnreleased(releaseDate)

        Row(modifier = Modifier.padding(horizontal = WlDimens.screenPadding).offset(y = (-48).dp)) {
            MoviePosterImage(
                posterPath = details.posterPath,
                contentDescription = details.title,
                size = TmdbImageSize.POSTER_LARGE,
                modifier = Modifier.width(120.dp).shadow(elevation = 6.dp, shape = WlShapes.poster, clip = false)
            )
            Spacer(modifier = Modifier.width(16.dp))
            // The row is pulled up 48dp over the backdrop, so 48dp puts the title exactly on the backdrop's
            // bottom edge; the extra 48dp puts it well below the image, level with the middle of the poster.
            // A film that isn't out yet has an extra release-date line under the title, so it sits 24dp higher.
            Column(modifier = Modifier.padding(top = if (unreleased) 72.dp else 96.dp)) {
                Text(
                    text = details.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary
                )
                if (details.originalTitle.isNotBlank() && details.originalTitle != details.title) {
                    Text(
                        text = details.originalTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                val dateFormatter = rememberDateFormatter()
                // For a film that isn't out yet the exact day matters more than the year: it gets its own line.
                val year = if (unreleased) "" else details.releaseDate?.take(4).orEmpty()
                val runtimeText = details.runtime?.let { "${it / 60}h ${it % 60}m" }.orEmpty()
                val genres = details.genres.take(2).joinToString(", ") { it.name }
                val ageRating = rememberAgeRatingText(details.ageRatings)
                val meta = listOf(year, ageRating, runtimeText, genres).filter { it.isNotBlank() }.joinToString("  •  ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (unreleased && releaseDate != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.details_releases_on, dateFormatter.format(releaseDate)),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.primary
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = WlDimens.screenPadding).offset(y = (-32).dp)) {
            if (details.tagline != null) {
                Text(
                    text = "“${details.tagline}”",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = c.textMuted
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // TMDB's rating, in the accent blue; the user's own rating further down uses a different blue on purpose.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = String.format(Locale.US, "%.1f", details.voteAverage),
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("TMDB", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Text(
                        text = pluralStringResource(R.plurals.details_votes, details.voteCount, details.voteCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }
                // What the film cost and what it made, small and to the right of the rating; a figure TMDB does not know is left out.
                Spacer(modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    details.budget?.let { FinanceStat(value = formatCompactUsd(it), caption = stringResource(R.string.details_budget)) }
                    details.revenue?.let { FinanceStat(value = formatCompactUsd(it), caption = stringResource(R.string.details_box_office)) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ActionTile(
                    selected = isInWatchlist,
                    onClick = onToggleWatchlist,
                    label = stringResource(R.string.watchlist_title),
                    description = stringResource(if (isInWatchlist) R.string.details_in_watchlist else R.string.details_add_watchlist),
                    selectedContainer = c.primaryContainer,
                    selectedContent = c.primary,
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(if (isInWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
                // Nobody has watched a film that hasn't been released yet.
                if (!unreleased) {
                    ActionTile(
                        selected = watches.isNotEmpty(),
                        onClick = onMarkWatched,
                        label = stringResource(R.string.watched_title),
                        description = stringResource(R.string.watched_title),
                        selectedContainer = c.primaryContainer,
                        selectedContent = c.primary,
                        modifier = Modifier.weight(1f)
                    ) { tint ->
                        Icon(if (watches.isNotEmpty()) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                }
                ActionTile(
                    selected = isFavorite,
                    onClick = onToggleFavorite,
                    label = stringResource(R.string.details_favorite),
                    description = stringResource(if (isFavorite) R.string.favorites_remove else R.string.details_add_favorite),
                    selectedContainer = c.offlineContainer,
                    selectedContent = c.error,
                    modifier = Modifier.weight(1f)
                ) { tint -> HeartIcon(isFavorite, tint) }
            }

            if (watches.isNotEmpty()) {
                Spacer(modifier = Modifier.height(WlDimens.sectionGap))
                Text(
                    text = stringResource(R.string.details_your_watches),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary
                )
                watches.forEach { entry -> WatchEntryCard(entry = entry, onClick = { onEditWatch(entry) }) }
            }

            if (details.trailerKey != null) {
                Spacer(modifier = Modifier.height(24.dp))
                WlTonalButton(onClick = {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/watch?v=${details.trailerKey}")
                    )
                    context.startActivity(intent)
                }) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.details_trailer))
                }
            }

            if (details.overview.isNotBlank()) {
                DetailSection(stringResource(R.string.details_overview)) {
                    Text(details.overview, style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
                }
            }

            // The other films of the franchise, when the film is part of one.
            if (franchise != null) {
                FranchiseSection(timeline = franchise, watchedMovieIds = watchedMovieIds, onMovieClick = onMovieClick)
            }

            if (details.directors.isNotEmpty()) {
                DetailSection(stringResource(R.string.details_director)) {
                    // Each name opens the films that person directed.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        details.directors.forEachIndexed { index, director ->
                            Text(
                                text = if (index < details.directors.lastIndex) "${director.name}," else director.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.primary,
                                modifier = Modifier
                                    .clip(WlShapes.control)
                                    .clickable { onPersonClick(director.id, PersonRole.DIRECTOR) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (details.cast.isNotEmpty()) {
                DetailSection(stringResource(R.string.details_cast)) {
                    LazyRow {
                        items(details.cast, key = { it.id }) { cast -> CastMemberItem(cast, onClick = { onPersonClick(cast.id, PersonRole.ACTOR) }) }
                    }
                }
            }

            if (details.productionCompanies.isNotEmpty()) {
                DetailSection(stringResource(R.string.details_production)) {
                    Text(
                        details.productionCompanies.joinToString(", "),
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.textSecondary
                    )
                }
            }

            if (details.similarMovies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(WlDimens.sectionGap))
                Text(
                    text = stringResource(R.string.details_similar),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.height(WlDimens.titleGap))
            }
        }

        if (details.similarMovies.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.offset(y = (-32).dp),
                contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding)
            ) {
                items(details.similarMovies, key = { it.id }) { movie ->
                    MoviePosterCard(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** One small figure under the rating: the amount, and a quiet caption saying what it is. */
@Composable
private fun FinanceStat(value: String, caption: String) {
    val c = MaterialTheme.wl
    Column {
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = c.textPrimary, maxLines = 1)
        Text(text = caption, style = MaterialTheme.typography.bodySmall, color = c.textMuted, maxLines = 1)
    }
}

/** A heading and its content, separated from the previous section by whitespace rather than a card. */
@Composable
internal fun DetailSection(title: String, content: @Composable () -> Unit) {
    Spacer(modifier = Modifier.height(WlDimens.sectionGap))
    Text(text = title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.wl.textPrimary)
    Spacer(modifier = Modifier.height(WlDimens.titleGap))
    content()
}

/** One of the three compact toggles under the rating: quiet when off, tinted container and content when on. */
@Composable
internal fun ActionTile(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    description: String,
    selectedContainer: Color,
    selectedContent: Color,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val c = MaterialTheme.wl
    val container by animateColorAsState(if (selected) selectedContainer else c.surface2, tween(180), label = "tileContainer")
    val content by animateColorAsState(if (selected) selectedContent else c.textSecondary, tween(180), label = "tileContent")
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description; this.selected = selected },
        shape = WlShapes.input,
        color = container,
        border = BorderStroke(1.dp, if (selected) content.copy(alpha = 0.35f) else c.border),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon(content)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The heart pops when the movie becomes a favorite (not when the screen opens on one that already is). */
@Composable
internal fun HeartIcon(isFavorite: Boolean, tint: Color) {
    val scale = remember { Animatable(1f) }
    var wasFavorite by remember { mutableStateOf(isFavorite) }
    LaunchedEffect(isFavorite) {
        if (isFavorite && !wasFavorite) {
            scale.animateTo(1.3f, tween(90))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
        wasFavorite = isFavorite
    }
    Icon(
        if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp).scale(scale.value)
    )
}

/** The user's own record of one watch, on an elevated surface; its rating has its own blue, distinct from TMDB's. */
@Composable
private fun WatchEntryCard(entry: WatchedEntry, onClick: () -> Unit) {
    val dateFormatter = rememberDateFormatter()
    val c = MaterialTheme.wl
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = WlShapes.card,
        color = c.surface2,
        border = BorderStroke(1.dp, c.border)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.watchedAt?.let { dateFormatter.formatMillis(it) } ?: stringResource(R.string.watched_legacy_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary
                    )
                    entry.session?.durationMinutes?.let { minutes ->
                        Text(
                            text = "  •  ${formatWatchMinutes(minutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                    }
                }
                if (entry.rating != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${formatRating(entry.rating)} / 10",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.personalRating
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.watch_sheet_rating),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                    }
                }
                entry.review?.takeIf { it.isNotBlank() }?.let { review ->
                    Text(
                        text = review,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                entry.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = c.textMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            Icon(
                Icons.Outlined.EditNote,
                contentDescription = stringResource(R.string.details_edit_watch),
                tint = c.textMuted,
                modifier = Modifier.padding(start = 8.dp).size(22.dp)
            )
        }
    }
}

@Composable
internal fun CastMemberItem(cast: CastMember, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    Column(
        // The inner padding keeps the last line of text clear of the rounded corners the ripple is clipped to.
        modifier = Modifier
            .width(84.dp)
            .padding(end = 4.dp)
            .clip(WlShapes.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = rememberCrossfadeRequest(tmdbImageUrl(cast.profilePath, TmdbImageSize.PROFILE)),
            contentDescription = cast.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(c.surface2)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            cast.name,
            style = MaterialTheme.typography.labelMedium,
            color = c.textPrimary,
            maxLines = 2,
            textAlign = TextAlign.Center
        )
        if (cast.character != null) {
            Text(
                cast.character,
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
