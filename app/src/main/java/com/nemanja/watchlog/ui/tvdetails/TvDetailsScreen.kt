package com.nemanja.watchlog.ui.tvdetails

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.ShowProgress
import com.nemanja.watchlog.domain.model.ShowStructure
import com.nemanja.watchlog.domain.model.TvEpisode
import com.nemanja.watchlog.domain.model.TvSeason
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.TvShowNote
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.domain.model.isUnreleased
import com.nemanja.watchlog.domain.model.parseReleaseDate
import com.nemanja.watchlog.domain.model.ratingFromSlider
import com.nemanja.watchlog.ui.common.DetailsSkeleton
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MoviePosterCard
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.common.formatMillis
import com.nemanja.watchlog.ui.common.rememberAgeRatingText
import com.nemanja.watchlog.ui.common.rememberCrossfadeRequest
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.common.tmdbImageUrl
import com.nemanja.watchlog.ui.designsystem.WlBottomSheet
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlFieldLabel
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlInfoChip
import com.nemanja.watchlog.ui.designsystem.WlProgressBar
import com.nemanja.watchlog.ui.designsystem.WlSlider
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTextField
import com.nemanja.watchlog.ui.designsystem.WlTonalButton
import com.nemanja.watchlog.ui.details.ActionTile
import com.nemanja.watchlog.ui.details.CastMemberItem
import com.nemanja.watchlog.ui.details.DetailSection
import com.nemanja.watchlog.ui.details.HeartIcon
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import com.nemanja.watchlog.ui.watched.WatchDatePickerDialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** A bulk marking waiting for the answer to "today or a legacy watch?". */
private sealed interface PendingMark {
    data class Season(val number: Int) : PendingMark
    data class UpTo(val episode: EpisodeRef) : PendingMark
}

@StringRes
private fun TvShowDetails.statusRes(): Int? = when (status) {
    "Returning Series" -> R.string.tv_status_returning
    "Ended" -> R.string.tv_status_ended
    "Canceled" -> R.string.tv_status_canceled
    "In Production" -> R.string.tv_status_in_production
    "Planned" -> R.string.tv_status_planned
    "Pilot" -> R.string.tv_status_pilot
    else -> null
}

@Composable
fun TvDetailsScreen(
    onBack: () -> Unit,
    onShowClick: (Int) -> Unit,
    onPersonClick: (Int) -> Unit,
    viewModel: TvDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showNoteSheet by remember { mutableStateOf(false) }
    // A season or a catch-up that is about to be marked: today, or as a legacy watch (asked first).
    var pendingMark by remember { mutableStateOf<PendingMark?>(null) }
    // Which seasons are open; kept across rotation, and their episodes are re-fetched when the screen comes back.
    var expandedSeasons by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    LaunchedEffect(expandedSeasons) { expandedSeasons.forEach { viewModel.loadSeason(it) } }

    val details = uiState.details
    if (showNoteSheet && details != null) {
        TvNoteSheet(
            title = details.name,
            initial = uiState.note,
            onSave = { rating, review ->
                viewModel.saveNote(rating, review)
                showNoteSheet = false
            },
            onDismiss = { showNoteSheet = false }
        )
    }

    pendingMark?.let { mark ->
        BulkWatchSheet(
            title = stringResource(if (mark is PendingMark.Season) R.string.tv_season_mark_watched else R.string.tv_mark_up_to),
            onToday = {
                when (mark) {
                    is PendingMark.Season -> viewModel.toggleSeason(mark.number)
                    is PendingMark.UpTo -> viewModel.markUpTo(mark.episode)
                }
                pendingMark = null
            },
            onLegacy = {
                when (mark) {
                    is PendingMark.Season -> viewModel.toggleSeason(mark.number, legacy = true)
                    is PendingMark.UpTo -> viewModel.markUpTo(mark.episode, legacy = true)
                }
                pendingMark = null
            },
            onDismiss = { pendingMark = null }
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

            details != null -> {
                TvDetailsContent(
                    details = details,
                    uiState = uiState,
                    expandedSeasons = expandedSeasons,
                    onToggleSeasonExpanded = { season ->
                        expandedSeasons = if (season in expandedSeasons) expandedSeasons - season else expandedSeasons + season
                    },
                    onShowClick = onShowClick,
                    onPersonClick = onPersonClick,
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onEditNote = { showNoteSheet = true },
                    onMarkNext = viewModel::markNext,
                    onMarkSeason = { season -> pendingMark = PendingMark.Season(season) },
                    onUnmarkSeason = { season -> viewModel.toggleSeason(season) },
                    onToggleEpisode = viewModel::toggleEpisode,
                    onMarkUpTo = { episode -> pendingMark = PendingMark.UpTo(episode) },
                    onSetEpisodeDate = viewModel::setEpisodeDate,
                    onRetrySeason = { season -> viewModel.loadSeason(season, force = true) }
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
    }
}

@Composable
private fun TvDetailsContent(
    details: TvShowDetails,
    uiState: TvDetailsUiState,
    expandedSeasons: List<Int>,
    onToggleSeasonExpanded: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    onPersonClick: (Int) -> Unit,
    onToggleWatchlist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditNote: () -> Unit,
    onMarkNext: () -> Unit,
    onMarkSeason: (Int) -> Unit,
    onUnmarkSeason: (Int) -> Unit,
    onToggleEpisode: (EpisodeRef) -> Unit,
    onMarkUpTo: (EpisodeRef) -> Unit,
    onSetEpisodeDate: (EpisodeRef, LocalDate) -> Unit,
    onRetrySeason: (Int) -> Unit
) {
    val context = LocalContext.current
    val c = MaterialTheme.wl
    val note = uiState.note
    val progress = uiState.progress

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

        val premiere = parseReleaseDate(details.firstAirDate)
        val unreleased = isUnreleased(premiere)

        Row(modifier = Modifier.padding(horizontal = WlDimens.screenPadding).offset(y = (-48).dp)) {
            MoviePosterImage(
                posterPath = details.posterPath,
                contentDescription = details.name,
                size = TmdbImageSize.POSTER_LARGE,
                modifier = Modifier.width(120.dp).shadow(elevation = 6.dp, shape = WlShapes.poster, clip = false)
            )
            Spacer(modifier = Modifier.width(16.dp))
            // Same offsets as the movie screen: a show that has not premiered has an extra date line, so it sits higher.
            Column(modifier = Modifier.padding(top = if (unreleased) 72.dp else 96.dp)) {
                Text(text = details.name, style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                if (details.originalName.isNotBlank() && details.originalName != details.name) {
                    Text(
                        text = details.originalName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                val dateFormatter = rememberDateFormatter()
                val seasonsText = if (details.seasons.isNotEmpty()) {
                    pluralStringResource(R.plurals.tv_season_count, details.seasons.size, details.seasons.size)
                } else ""
                val genres = details.genres.take(2).joinToString(", ") { it.name }
                val ageRating = rememberAgeRatingText(details.ageRatings)
                val meta = listOf(if (unreleased) "" else airYears(details), ageRating, seasonsText, genres)
                    .filter { it.isNotBlank() }.joinToString("  •  ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (unreleased && premiere != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tv_premieres_on, dateFormatter.format(premiere)),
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = String.format(Locale.US, "%.1f", details.voteAverage),
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("TMDB", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Text(
                        text = pluralStringResource(R.plurals.details_votes, details.voteCount, details.voteCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }
                details.statusRes()?.let { WlInfoChip(stringResource(it)) }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ActionTile(
                    selected = uiState.isInWatchlist,
                    onClick = onToggleWatchlist,
                    label = stringResource(R.string.watchlist_title),
                    description = stringResource(if (uiState.isInWatchlist) R.string.details_in_watchlist else R.string.details_add_watchlist),
                    selectedContainer = c.primaryContainer,
                    selectedContent = c.primary,
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(
                        if (uiState.isInWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                ActionTile(
                    selected = note?.rating != null || note?.review != null,
                    onClick = onEditNote,
                    label = note?.rating?.let { "${formatRating(it)}/10" } ?: stringResource(R.string.tv_rate),
                    description = stringResource(R.string.tv_edit_rating),
                    selectedContainer = c.primaryContainer,
                    selectedContent = c.personalRating,
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Icon(
                        if (note?.rating != null) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                ActionTile(
                    selected = uiState.isFavorite,
                    onClick = onToggleFavorite,
                    label = stringResource(R.string.details_favorite),
                    description = stringResource(if (uiState.isFavorite) R.string.favorites_remove else R.string.details_add_favorite),
                    selectedContainer = c.offlineContainer,
                    selectedContent = c.error,
                    modifier = Modifier.weight(1f)
                ) { tint -> HeartIcon(uiState.isFavorite, tint) }
            }

            if (progress != null && !unreleased) {
                Spacer(modifier = Modifier.height(WlDimens.sectionGap))
                ProgressCard(details = details, progress = progress, onMarkNext = onMarkNext)
            }

            if (note != null && (note.rating != null || note.review != null)) {
                Spacer(modifier = Modifier.height(WlDimens.sectionGap))
                NoteCard(note = note, onClick = onEditNote)
            }

            if (details.trailerKey != null) {
                Spacer(modifier = Modifier.height(24.dp))
                WlTonalButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${details.trailerKey}")))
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

            if (details.seasons.isNotEmpty()) {
                DetailSection(stringResource(R.string.tv_seasons)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        details.seasons.forEach { season ->
                            SeasonCard(
                                season = season,
                                structure = details.structure,
                                watched = uiState.watched,
                                watchedAt = uiState.watchedAt,
                                episodes = uiState.seasons[season.number],
                                expanded = season.number in expandedSeasons,
                                onToggleExpanded = { onToggleSeasonExpanded(season.number) },
                                onMarkSeason = { onMarkSeason(season.number) },
                                onUnmarkSeason = { onUnmarkSeason(season.number) },
                                onToggleEpisode = onToggleEpisode,
                                onMarkUpTo = onMarkUpTo,
                                onSetEpisodeDate = onSetEpisodeDate,
                                onRetry = { onRetrySeason(season.number) }
                            )
                        }
                    }
                }
            }

            if (details.creators.isNotEmpty()) {
                DetailSection(stringResource(R.string.tv_created_by)) {
                    Text(details.creators.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
                }
            }

            if (details.cast.isNotEmpty()) {
                DetailSection(stringResource(R.string.details_cast)) {
                    LazyRow { items(details.cast, key = { it.id }) { cast -> CastMemberItem(cast, onClick = { onPersonClick(cast.id) }) } }
                }
            }

            if (details.networks.isNotEmpty()) {
                DetailSection(stringResource(R.string.tv_network)) {
                    Text(details.networks.joinToString(", "), style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
                }
            }

            if (details.similarShows.isNotEmpty()) {
                Spacer(modifier = Modifier.height(WlDimens.sectionGap))
                Text(
                    text = stringResource(R.string.tv_similar),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.height(WlDimens.titleGap))
            }
        }

        if (details.similarShows.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.offset(y = (-32).dp),
                contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding)
            ) {
                items(details.similarShows, key = { it.id }) { show ->
                    MoviePosterCard(
                        movie = show.asListItem(),
                        onClick = { onShowClick(show.id) },
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** "2008–2013" for a finished show, "2008–" while it is still going, "2008" when it ran within one year. */
private fun airYears(details: TvShowDetails): String {
    val start = details.firstAirDate?.take(4)?.takeIf { it.length == 4 } ?: return ""
    val finished = details.status == "Ended" || details.status == "Canceled"
    val end = details.lastAirDate?.take(4)?.takeIf { it.length == 4 }
    return when {
        finished && end != null && end != start -> "$start–$end"
        finished -> start
        else -> "$start–"
    }
}

/** Where you are in the show: how much is watched, and the one tap that moves you to the next episode. */
@Composable
private fun ProgressCard(details: TvShowDetails, progress: ShowProgress, onMarkNext: () -> Unit) {
    val c = MaterialTheme.wl
    val dateFormatter = rememberDateFormatter()
    WlCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.tv_progress_title),
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary
            )
            if (progress.aired == 0) {
                Text(
                    text = stringResource(R.string.tv_not_aired_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                return@Column
            }
            Text(
                text = pluralStringResource(R.plurals.tv_episodes_watched, progress.aired, progress.watched, progress.aired),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
            )
            WlProgressBar(progress.fraction)

            val next = progress.next
            if (next != null) {
                WlTonalButton(onClick = onMarkNext, modifier = Modifier.padding(top = 14.dp)) {
                    Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.tv_mark_next, next.season, next.episode))
                }
            } else {
                Text(
                    text = stringResource(R.string.tv_caught_up),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.success,
                    modifier = Modifier.padding(top = 12.dp)
                )
                val upcoming = details.nextEpisode
                val airDate = parseReleaseDate(upcoming?.airDate)
                if (upcoming != null && airDate != null) {
                    Text(
                        text = stringResource(R.string.tv_next_airs, upcoming.ref.season, upcoming.ref.episode, dateFormatter.format(airDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/** The user's own rating and review of the show, tappable to edit; its rating has its own blue, distinct from TMDB's. */
@Composable
private fun NoteCard(note: TvShowNote, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    WlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, shape = WlShapes.card, color = c.surface2) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tv_your_note),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.textPrimary
                )
                note.rating?.let { rating ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${formatRating(rating)} / 10", style = MaterialTheme.typography.labelLarge, color = c.personalRating)
                    }
                }
                note.review?.takeIf { it.isNotBlank() }?.let { review ->
                    Text(
                        text = review,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            Icon(
                Icons.Outlined.EditNote,
                contentDescription = stringResource(R.string.tv_edit_rating),
                tint = c.textMuted,
                modifier = Modifier.padding(start = 8.dp).size(22.dp)
            )
        }
    }
}

/** One season: its progress at a glance, a button to mark or clear all of it, and its episodes when opened. */
@Composable
private fun SeasonCard(
    season: TvSeason,
    structure: ShowStructure,
    /** Every watched episode of the show, dated or legacy. */
    watched: Set<EpisodeRef>,
    /** The dated ones and when; a watched episode that is not here is a legacy watch. */
    watchedAt: Map<EpisodeRef, Long>,
    episodes: SeasonEpisodes?,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onMarkSeason: () -> Unit,
    onUnmarkSeason: () -> Unit,
    onToggleEpisode: (EpisodeRef) -> Unit,
    onMarkUpTo: (EpisodeRef) -> Unit,
    onSetEpisodeDate: (EpisodeRef, LocalDate) -> Unit,
    onRetry: () -> Unit
) {
    val c = MaterialTheme.wl
    val dateFormatter = rememberDateFormatter()
    val aired = remember(structure, season.number) { structure.airedIn(season.number) }
    val watchedCount = aired.count { it in watched }
    val allWatched = aired.isNotEmpty() && watchedCount == aired.size

    WlCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text(
                        text = season.name.ifBlank { stringResource(R.string.tv_season_fallback, season.number) },
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary
                    )
                    val airDate = parseReleaseDate(season.airDate)
                    val subtitle = when {
                        aired.isNotEmpty() ->
                            pluralStringResource(R.plurals.tv_season_progress, season.episodeCount, watchedCount, season.episodeCount)
                        airDate != null -> stringResource(R.string.tv_season_airs, dateFormatter.format(airDate))
                        else -> pluralStringResource(R.plurals.tv_episode_count, season.episodeCount, season.episodeCount)
                    }
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = c.textMuted, modifier = Modifier.padding(top = 2.dp))
                }
                if (aired.isNotEmpty()) {
                    WlIconButton(
                        icon = if (allWatched) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline,
                        contentDescription = stringResource(if (allWatched) R.string.tv_season_mark_unwatched else R.string.tv_season_mark_watched),
                        // Marking asks how (today or legacy); clearing a finished season is immediate.
                        onClick = if (allWatched) onUnmarkSeason else onMarkSeason,
                        tint = if (allWatched) c.primary else c.textMuted
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = c.textMuted,
                    modifier = Modifier.padding(horizontal = 8.dp).size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    when {
                        episodes == null || episodes.isLoading -> Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }

                        episodes.error != null -> ErrorState(kind = episodes.error, onRetry = onRetry)

                        else -> episodes.episodes.forEach { episode ->
                            EpisodeRow(
                                episode = episode,
                                aired = episode.ref in aired,
                                watched = episode.ref in watched,
                                watchedAt = watchedAt[episode.ref],
                                onToggle = { onToggleEpisode(episode.ref) },
                                onMarkUpTo = { onMarkUpTo(episode.ref) },
                                onSetDate = { date -> onSetEpisodeDate(episode.ref, date) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: TvEpisode,
    aired: Boolean,
    watched: Boolean,
    /** When it was watched; null for an unwatched episode and for a legacy watch. */
    watchedAt: Long?,
    onToggle: () -> Unit,
    onMarkUpTo: () -> Unit,
    onSetDate: (LocalDate) -> Unit
) {
    val c = MaterialTheme.wl
    val dateFormatter = rememberDateFormatter()
    var open by rememberSaveable(episode.id) { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf(false) }
    val airDate = parseReleaseDate(episode.airDate)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = episode.episodeNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (aired) c.textSecondary else c.textDisabled,
                modifier = Modifier.width(28.dp).padding(top = 12.dp)
            )
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = episode.name.ifBlank { stringResource(R.string.tv_episode_fallback, episode.episodeNumber) },
                    style = MaterialTheme.typography.titleSmall,
                    color = when {
                        !aired -> c.textMuted
                        watched -> c.textSecondary
                        else -> c.textPrimary
                    },
                    maxLines = if (open) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )
                val runtime = episode.runtime?.let { "${it}m" }
                val meta = listOfNotNull(
                    if (aired) airDate?.let { dateFormatter.format(it) } else stringResource(R.string.tv_episode_not_aired),
                    runtime
                ).joinToString("  •  ")
                if (meta.isNotBlank()) {
                    Text(text = meta, style = MaterialTheme.typography.bodySmall, color = c.textMuted, modifier = Modifier.padding(top = 2.dp))
                }
            }
            if (aired) {
                WlIconButton(
                    icon = if (watched) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline,
                    contentDescription = stringResource(if (watched) R.string.tv_episode_mark_unwatched else R.string.tv_episode_mark_watched),
                    onClick = onToggle,
                    tint = if (watched) c.primary else c.textMuted
                )
            } else {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = stringResource(R.string.tv_episode_not_aired),
                    tint = c.textDisabled,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp).size(22.dp)
                )
            }
        }
        if (pickingDate) {
            WatchDatePickerDialog(
                initial = watchedAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() } ?: LocalDate.now(),
                onConfirm = { date ->
                    onSetDate(date)
                    pickingDate = false
                },
                onDismiss = { pickingDate = false }
            )
        }
        AnimatedVisibility(visible = open) {
            Column(modifier = Modifier.padding(start = 44.dp, end = 16.dp, bottom = 8.dp)) {
                if (episode.overview.isNotBlank()) {
                    Text(text = episode.overview, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
                if (aired) {
                    // Watching it on another day than today: this marks the episode with that date, or moves its date.
                    WlTextButton(onClick = { pickingDate = true }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                watchedAt != null -> stringResource(R.string.tv_watched_on, dateFormatter.formatMillis(watchedAt))
                                watched -> stringResource(R.string.tv_legacy_set_date)
                                else -> stringResource(R.string.tv_set_watch_date)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    WlTextButton(onClick = onMarkUpTo) {
                        Text(stringResource(R.string.tv_mark_up_to), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** A rating from 0.5 to 10 and a review for the show as a whole; saving with neither removes the note. */
@Composable
private fun TvNoteSheet(
    title: String,
    initial: TvShowNote?,
    onSave: (Double?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var rating by remember { mutableStateOf(initial?.rating) }
    var review by remember { mutableStateOf(initial?.review.orEmpty()) }
    val c = MaterialTheme.wl

    WlBottomSheet(
        onDismissRequest = onDismiss,
        actions = {
            Spacer(modifier = Modifier.weight(1f))
            WlTextButton(onClick = onDismiss, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) }
            WlButton(onClick = { onSave(rating, review) }, modifier = Modifier.padding(start = 8.dp)) {
                Text(stringResource(R.string.common_save))
            }
        }
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )

        WlFieldLabel(text = stringResource(R.string.watch_sheet_rating), modifier = Modifier.padding(top = 20.dp))
        val value = rating ?: 0.0
        Text(
            text = if (value > 0) "${formatRating(value)} / 10" else stringResource(R.string.watched_no_rating),
            style = MaterialTheme.typography.headlineSmall,
            color = if (value > 0) c.personalRating else c.textMuted
        )
        WlSlider(
            value = value.toFloat(),
            onValueChange = { rating = ratingFromSlider(it) },
            valueRange = 0f..10f,
            steps = 19
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            Text("10", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        }

        WlFieldLabel(text = stringResource(R.string.watched_review_label), modifier = Modifier.padding(top = 20.dp))
        WlTextField(
            value = review,
            onValueChange = { review = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
    }
}
