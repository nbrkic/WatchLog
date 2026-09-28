package com.nemanja.watchlog.ui.person

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.FilmographySort
import com.nemanja.watchlog.domain.model.PersonDetails
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.ageOn
import com.nemanja.watchlog.domain.model.inOrder
import com.nemanja.watchlog.domain.model.parseReleaseDate
import com.nemanja.watchlog.ui.common.ErrorState
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.common.MovieListRow
import com.nemanja.watchlog.ui.common.MovieListSkeleton
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.common.rememberCrossfadeRequest
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.common.tmdbImageUrl
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlInfoChip
import com.nemanja.watchlog.ui.designsystem.WlSegmented
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import java.time.LocalDate

/** An actor: who they are, and every movie and show they acted in. Reached by tapping a name in the cast of a title. */
@Composable
fun PersonScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    viewModel: PersonViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val loaded = uiState as? PersonUiState.Loaded

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = loaded?.person?.name.orEmpty(), onBack = onBack)
        when (val state = uiState) {
            PersonUiState.Loading -> MovieListSkeleton()

            is PersonUiState.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(kind = state.kind, onRetry = viewModel::load)
            }

            is PersonUiState.Loaded -> PersonContent(state.person, viewModel.role, onMovieClick, onShowClick)
        }
    }
}

@Composable
private fun PersonContent(person: PersonDetails, role: PersonRole, onMovieClick: (Int) -> Unit, onShowClick: (Int) -> Unit) {
    // A director's page is the films they directed; an actor's is everything they acted in.
    val directing = role == PersonRole.DIRECTOR
    val movieCredits = if (directing) person.directedMovies else person.movieCredits
    val showCredits = if (directing) emptyList() else person.showCredits
    val hasMovies = movieCredits.isNotEmpty()
    val hasShows = showCredits.isNotEmpty()
    // Opens on the side that has something: movies, unless the person has only shows.
    var kind by rememberSaveable { mutableStateOf(if (hasMovies || !hasShows) MediaKind.MOVIES else MediaKind.SHOWS) }
    var sort by rememberSaveable { mutableStateOf(FilmographySort.NEWEST) }
    val movies = remember(person, role, sort) { movieCredits.inOrder(sort) }
    val shows = remember(person, role, sort) { showCredits.inOrder(sort) }
    val showingMovies = kind == MediaKind.MOVIES

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "header") { PersonHeader(person, role) }

        if (!hasMovies && !hasShows) {
            item(key = "empty") {
                Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.PersonOff,
                        title = stringResource(if (directing) R.string.person_no_directed else R.string.person_no_credits)
                    )
                }
            }
            return@LazyColumn
        }

        // Nothing to switch between when the person has only movies or only shows.
        if (hasMovies && hasShows) {
            item(key = "kind") { MediaKindSwitch(selected = kind, onSelect = { kind = it }) }
        }
        item(key = "sort") {
            val count = if (showingMovies) movies.size else shows.size
            Column(modifier = Modifier.padding(horizontal = WlDimens.screenPadding).padding(top = 8.dp, bottom = 4.dp)) {
                Text(
                    text = if (showingMovies) {
                        pluralStringResource(R.plurals.collections_movie_count, count, count)
                    } else {
                        pluralStringResource(R.plurals.collections_show_count, count, count)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.wl.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                WlSegmented(
                    options = listOf(
                        FilmographySort.NEWEST to stringResource(R.string.person_sort_newest),
                        FilmographySort.BEST_KNOWN to stringResource(R.string.person_sort_best_known)
                    ),
                    selected = sort,
                    onSelect = { sort = it }
                )
            }
        }

        if (showingMovies) {
            items(movies, key = { "movie-${it.movie.id}" }) { credit ->
                MovieListRow(
                    movie = credit.movie,
                    onClick = { onMovieClick(credit.movie.id) },
                    detailContent = credit.character?.let { role -> { RoleLine(role) } }
                )
            }
        } else {
            items(shows, key = { "show-${it.show.id}" }) { credit ->
                MovieListRow(
                    movie = credit.show.asListItem(),
                    onClick = { onShowClick(credit.show.id) },
                    detailContent = credit.character?.let { role -> { RoleLine(role) } }
                )
            }
        }
    }
}

/** The part the actor plays in a title, under its rating: "as Cobb". */
@Composable
private fun ColumnScope.RoleLine(role: String) {
    Text(
        text = stringResource(R.string.person_role, role),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.wl.textSecondary,
        maxLines = 2,
        modifier = Modifier.padding(top = 6.dp)
    )
}

/** The photo, and what is known about when and where they were born. */
@Composable
private fun PersonHeader(person: PersonDetails, role: PersonRole) {
    val c = MaterialTheme.wl
    val dateFormatter = rememberDateFormatter()
    val birthday = parseReleaseDate(person.birthday)
    val deathday = parseReleaseDate(person.deathday)
    val age = ageOn(birthday, LocalDate.now()).takeIf { deathday == null }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = WlDimens.screenPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = rememberCrossfadeRequest(tmdbImageUrl(person.profilePath, TmdbImageSize.PROFILE_LARGE)),
            contentDescription = person.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(96.dp).clip(CircleShape).background(c.surface2)
        )
        Column(modifier = Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            WlInfoChip(stringResource(if (role == PersonRole.DIRECTOR) R.string.person_role_directing else R.string.person_role_acting))
            if (birthday != null) {
                val born = dateFormatter.format(birthday)
                Text(
                    text = if (age != null) stringResource(R.string.person_born_age, born, age) else stringResource(R.string.person_born, born),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary
                )
            }
            if (deathday != null) {
                Text(
                    text = stringResource(R.string.person_died, dateFormatter.format(deathday)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary
                )
            }
            person.placeOfBirth?.let { place ->
                Text(
                    text = stringResource(R.string.person_birthplace, place),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted
                )
            }
        }
    }
}
