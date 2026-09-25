package com.nemanja.watchlog.ui.recap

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.MonthlyRecap
import com.nemanja.watchlog.domain.model.RecapMovie
import com.nemanja.watchlog.domain.model.RecapShow
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.ui.common.HorizontalBarChart
import com.nemanja.watchlog.ui.common.MovieCarouselSection
import com.nemanja.watchlog.ui.common.MoviePosterCard
import com.nemanja.watchlog.ui.common.MoviePosterImage
import com.nemanja.watchlog.ui.common.SectionHeader
import com.nemanja.watchlog.ui.common.SimpleBarChart
import com.nemanja.watchlog.ui.common.TmdbImageSize
import com.nemanja.watchlog.ui.common.asListItem
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.monthAndYear
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlInfoChip
import com.nemanja.watchlog.ui.designsystem.WlProgressBar
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.statistics.ChartSection
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import java.time.DayOfWeek
import java.time.format.TextStyle

/** One month of watching in full: how much and how long, what, when, and what stood out. */
@Composable
fun RecapScreen(
    onBack: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    viewModel: RecapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    val recap = uiState.recap

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = uiState.month.monthAndYear(locale), onBack = onBack)

        when {
            uiState.isLoading || recap == null -> Unit

            recap.isEmpty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WlEmptyState(icon = Icons.Outlined.CalendarMonth, title = stringResource(R.string.recap_month_empty))
            }

            else -> Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val padded = Modifier.padding(horizontal = WlDimens.screenPadding)

                if (uiState.isCurrentMonth) {
                    Row(modifier = padded, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WlInfoChip(stringResource(R.string.recap_so_far))
                        Text(
                            text = stringResource(R.string.recap_so_far_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.wl.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HeroCard(recap = recap, previous = uiState.previous, modifier = padded)
                TimeSplitCard(recap = recap, modifier = padded)
                DaysCard(recap = recap, modifier = padded)
                HighlightsCard(recap = recap, onMovieClick = onMovieClick, onShowClick = onShowClick, modifier = padded)

                if (uiState.genres.isNotEmpty()) {
                    Box(modifier = padded) {
                        ChartSection(stringResource(R.string.stats_genres)) {
                            HorizontalBarChart(uiState.genres, barColor = MaterialTheme.wl.primary)
                        }
                    }
                }
                Box(modifier = padded) {
                    ChartSection(stringResource(R.string.recap_weekdays)) { WeekdayChart(recap.weekdayCounts) }
                }

                MovieCarouselSection(
                    title = stringResource(R.string.recap_movies_watched),
                    movies = recap.movies.map { it.movie },
                    onMovieClick = onMovieClick,
                    topSpacing = 8.dp
                )
                ShowsCarousel(shows = recap.shows, onShowClick = onShowClick)

                if (recap.titlesWithoutRuntime > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.recap_runtime_note, recap.titlesWithoutRuntime, recap.titlesWithoutRuntime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.wl.textMuted,
                        modifier = padded.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/** The headline: total watch time, how it compares with the month before, and the three counts. */
@Composable
private fun HeroCard(recap: MonthlyRecap, previous: MonthlyRecap?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.wl
    WlCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text(stringResource(R.string.stats_watch_time), style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            Text(
                text = if (recap.totalMinutes > 0) formatWatchMinutes(recap.totalMinutes) else "—",
                style = MaterialTheme.typography.displayMedium,
                color = c.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (previous != null && previous.totalMinutes > 0 && recap.totalMinutes > 0) {
                val delta = recap.totalMinutes - previous.totalMinutes
                Text(
                    text = when {
                        delta > 0 -> stringResource(R.string.recap_vs_more, formatWatchMinutes(delta))
                        delta < 0 -> stringResource(R.string.recap_vs_less, formatWatchMinutes(-delta))
                        else -> stringResource(R.string.recap_vs_same)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (delta > 0) c.success else c.textSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
                CountBlock(recap.movies.size, stringResource(R.string.media_movies), Modifier.weight(1f))
                VerticalDivider(color = c.border, modifier = Modifier.height(40.dp))
                CountBlock(recap.episodeCount, stringResource(R.string.recap_episodes), Modifier.weight(1f))
                VerticalDivider(color = c.border, modifier = Modifier.height(40.dp))
                CountBlock(recap.shows.size, stringResource(R.string.media_shows), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CountBlock(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.wl.textPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.wl.textMuted)
    }
}

/** How the time divides between movies and episodes; left out when it is only one of them. */
@Composable
private fun TimeSplitCard(recap: MonthlyRecap, modifier: Modifier = Modifier) {
    if (recap.movieMinutes <= 0 || recap.episodeMinutes <= 0) return
    val c = MaterialTheme.wl
    WlCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(stringResource(R.string.recap_time_split), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).height(10.dp).clip(RoundedCornerShape(5.dp))
            ) {
                Box(Modifier.weight(recap.movieMinutes.toFloat()).fillMaxSize().background(c.primary))
                Box(Modifier.weight(recap.episodeMinutes.toFloat()).fillMaxSize().background(c.secondary))
            }
            SplitLegend(c.primary, stringResource(R.string.media_movies), recap.movieMinutes)
            Spacer(modifier = Modifier.height(6.dp))
            SplitLegend(c.secondary, stringResource(R.string.recap_episodes), recap.episodeMinutes)
        }
    }
}

@Composable
private fun SplitLegend(color: androidx.compose.ui.graphics.Color, label: String, minutes: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.wl.textSecondary, modifier = Modifier.padding(start = 8.dp).weight(1f))
        Text(formatWatchMinutes(minutes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.wl.textPrimary)
    }
}

/** On how many days something was watched, the longest run in a row, and the busiest day. */
@Composable
private fun DaysCard(recap: MonthlyRecap, modifier: Modifier = Modifier) {
    val c = MaterialTheme.wl
    val dateFormatter = rememberDateFormatter()
    WlCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(stringResource(R.string.recap_days_title), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(
                text = stringResource(R.string.recap_active_days, recap.activeDays, recap.daysInMonth),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
            )
            WlProgressBar(recap.activeDays.toFloat() / recap.daysInMonth)

            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FactBlock(
                    label = stringResource(R.string.recap_longest_run),
                    value = pluralStringResource(R.plurals.streak_day_count, recap.longestRun, recap.longestRun),
                    modifier = Modifier.weight(1f)
                )
                recap.busiestDay?.let { day ->
                    FactBlock(
                        label = stringResource(R.string.recap_busiest_day),
                        value = dateFormatter.format(day.date),
                        detail = pluralStringResource(R.plurals.recap_watch_count, day.items, day.items),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FactBlock(label: String, value: String, modifier: Modifier = Modifier, detail: String? = null) {
    val c = MaterialTheme.wl
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, modifier = Modifier.padding(top = 2.dp))
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
    }
}

/** The show that took the most episodes and the movie rated highest, each with its poster. */
@Composable
private fun HighlightsCard(
    recap: MonthlyRecap,
    onMovieClick: (Int) -> Unit,
    onShowClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val topShow: RecapShow? = recap.mostWatchedShow
    val topMovie: RecapMovie? = recap.topRatedMovie
    val average = recap.averageMovieRating
    if (topShow == null && topMovie == null && average == null) return
    val c = MaterialTheme.wl

    WlCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.recap_highlights),
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
            )
            topShow?.let { show ->
                HighlightRow(
                    posterPath = show.show.posterPath,
                    label = stringResource(R.string.recap_top_show),
                    title = show.show.name,
                    detail = listOfNotNull(
                        pluralStringResource(R.plurals.tv_episode_count, show.episodes.size, show.episodes.size),
                        show.minutes.takeIf { it > 0 }?.let { formatWatchMinutes(it) }
                    ).joinToString(" · "),
                    onClick = { onShowClick(show.show.id) }
                )
            }
            topMovie?.let { movie ->
                HighlightRow(
                    posterPath = movie.movie.posterPath,
                    label = stringResource(R.string.recap_top_movie),
                    title = movie.movie.title,
                    detail = null,
                    rating = movie.rating,
                    onClick = { onMovieClick(movie.movie.id) }
                )
            }
            average?.let {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.profile_average_rating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(16.dp))
                    Text(
                        text = " ${String.format(java.util.Locale.US, "%.1f", it)}/10",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.personalRating
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightRow(
    posterPath: String?,
    label: String,
    title: String,
    detail: String?,
    onClick: () -> Unit,
    rating: Double? = null
) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoviePosterImage(posterPath = posterPath, contentDescription = title, size = TmdbImageSize.POSTER_SMALL, modifier = Modifier.width(52.dp))
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            if (rating != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = c.personalRating, modifier = Modifier.size(14.dp))
                    Text(
                        text = " ${formatRating(rating)}/10",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.personalRating
                    )
                }
            }
        }
    }
}

/** Watches per weekday, Monday first; the labels follow the language. */
@Composable
private fun WeekdayChart(counts: List<Int>) {
    val locale = LocalConfiguration.current.locales[0]
    val data = remember(counts, locale) {
        DayOfWeek.entries.mapIndexed { index, day ->
            day.getDisplayName(TextStyle.SHORT_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) } to counts[index]
        }
    }
    SimpleBarChart(data, barAreaHeight = 100.dp, barColor = MaterialTheme.wl.primary)
}

/** The shows of the month, each with how many of its episodes were watched. */
@Composable
private fun ShowsCarousel(shows: List<RecapShow>, onShowClick: (Int) -> Unit) {
    if (shows.isEmpty()) return
    Column(modifier = Modifier.padding(top = 8.dp)) {
        SectionHeader(title = stringResource(R.string.recap_shows_watched))
        LazyRow(
            modifier = Modifier.padding(top = WlDimens.titleGap),
            contentPadding = PaddingValues(horizontal = WlDimens.screenPadding)
        ) {
            items(shows, key = { it.show.id }) { item ->
                val poster = remember(item.show) { item.show.asListItem() }
                MoviePosterCard(
                    movie = poster,
                    onClick = { onShowClick(item.show.id) },
                    modifier = Modifier.padding(end = 12.dp),
                    subtitle = pluralStringResource(R.plurals.tv_episode_count, item.episodes.size, item.episodes.size)
                )
            }
        }
    }
}
