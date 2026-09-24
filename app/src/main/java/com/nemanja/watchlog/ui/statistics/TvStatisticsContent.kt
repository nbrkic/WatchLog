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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.domain.model.episodesPerMonth
import com.nemanja.watchlog.domain.model.episodesPerYear
import com.nemanja.watchlog.domain.model.highestRatedShow
import com.nemanja.watchlog.domain.model.lowestRatedShow
import com.nemanja.watchlog.domain.model.ratingDistribution
import com.nemanja.watchlog.domain.model.watchMinutes
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.ui.common.HorizontalBarChart
import com.nemanja.watchlog.ui.common.SimpleBarChart
import com.nemanja.watchlog.ui.common.SkeletonBox
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject

private const val MAX_YEARS_SHOWN = 10

data class TvStatisticsUiState(
    val showsStarted: Int = 0,
    val showsCompleted: Int = 0,
    val episodesWatched: Int = 0,
    val totalWatchTimeMinutes: Int = 0,
    val averageRating: Double? = null,
    val favoriteGenre: String? = null,
    val highestRated: Pair<String, Double>? = null,
    /** Only set when it really is lower than the best one, so a single rating doesn't appear twice. */
    val lowestRated: Pair<String, Double>? = null,
    val ratingDistribution: List<Pair<String, Int>> = emptyList(),
    val genreDistribution: List<Pair<String, Int>> = emptyList(),
    val decadeDistribution: List<Pair<String, Int>> = emptyList(),
    val monthlyActivity: List<Pair<YearMonth, Int>> = emptyList(),
    val yearlyActivity: List<Pair<String, Int>> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class TvStatisticsViewModel @Inject constructor(
    progressRepository: TvProgressRepository,
    tvRepository: TvRepository
) : ViewModel() {

    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            tvRepository.getGenres().onSuccess { genres -> genreNames.value = genres.associate { it.id to it.name } }
        }
    }

    val uiState: StateFlow<TvStatisticsUiState> = combine(
        progressRepository.observeLibrary(),
        progressRepository.observeWatchTimes(),
        genreNames
    ) { library, watchTimes, names ->
        buildUiState(library, watchTimes, names)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TvStatisticsUiState())

    private fun buildUiState(library: List<TvLibraryItem>, watchTimes: List<Long>, names: Map<Int, String>): TvStatisticsUiState {
        if (library.isEmpty()) return TvStatisticsUiState(isLoading = false)

        val ratings = library.mapNotNull { it.note?.rating }

        // A show counts once per genre however many episodes were watched.
        val genreCounts = library.flatMap { it.show.genreIds }.groupingBy { it }.eachCount()
        val favoriteGenreId = genreCounts.maxByOrNull { it.value }?.key

        val best = highestRatedShow(library)
        val worst = lowestRatedShow(library)?.takeIf { (it.note?.rating ?: 0.0) < (best?.note?.rating ?: 0.0) }

        return TvStatisticsUiState(
            showsStarted = library.size,
            showsCompleted = library.count { it.progress.isCompleted },
            episodesWatched = library.sumOf { it.watched.size },
            totalWatchTimeMinutes = library.sumOf { it.watchMinutes() },
            averageRating = ratings.takeIf { it.isNotEmpty() }?.average(),
            favoriteGenre = favoriteGenreId?.let { names[it] },
            highestRated = best?.let { it.show.name to (it.note?.rating ?: 0.0) },
            lowestRated = worst?.let { it.show.name to (it.note?.rating ?: 0.0) },
            ratingDistribution = ratingDistribution(ratings),
            genreDistribution = genreCounts.entries
                .mapNotNull { (id, count) -> names[id]?.let { it to count } }
                .sortedByDescending { it.second }
                .take(8),
            decadeDistribution = library
                .mapNotNull { it.show.firstAirDate?.take(4)?.toIntOrNull() }
                .map { year -> (year / 10) * 10 }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedBy { it.key }
                .map { (decade, count) -> "${decade}s" to count },
            monthlyActivity = episodesPerMonth(watchTimes, YearMonth.now()),
            yearlyActivity = episodesPerYear(watchTimes).takeLast(MAX_YEARS_SHOWN).map { (year, count) -> year.toString() to count },
            isLoading = false
        )
    }
}

/** The Shows side of the statistics page; lives inside the Profile tab like the movie one. */
@Composable
fun TvStatisticsContent(
    modifier: Modifier = Modifier,
    viewModel: TvStatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when {
        uiState.isLoading -> Column(
            modifier = modifier.fillMaxSize().padding(WlDimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) { SkeletonBox(Modifier.fillMaxWidth().height(84.dp), WlShapes.card) }
        }

        uiState.showsStarted == 0 -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            WlEmptyState(
                icon = Icons.Outlined.BarChart,
                title = stringResource(R.string.stats_empty_title),
                message = stringResource(R.string.tv_stats_empty)
            )
        }

        else -> {
            val c = MaterialTheme.wl
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { TvSummaryGrid(uiState) }
                if (uiState.ratingDistribution.any { it.second > 0 }) {
                    item { ChartSection(stringResource(R.string.stats_ratings)) { SimpleBarChart(uiState.ratingDistribution, barColor = c.primary) } }
                }
                if (uiState.genreDistribution.isNotEmpty()) {
                    item { ChartSection(stringResource(R.string.stats_genres)) { HorizontalBarChart(uiState.genreDistribution, barColor = c.primary) } }
                }
                if (uiState.decadeDistribution.isNotEmpty()) {
                    item { ChartSection(stringResource(R.string.stats_by_decade)) { SimpleBarChart(uiState.decadeDistribution, barColor = c.secondary) } }
                }
                if (uiState.yearlyActivity.size >= 2) {
                    item { ChartSection(stringResource(R.string.tv_stats_per_year)) { SimpleBarChart(uiState.yearlyActivity, barColor = c.secondary) } }
                }
                item { ChartSection(stringResource(R.string.stats_activity)) { MonthlyActivityChart(uiState.monthlyActivity) } }
            }
        }
    }
}

/** The headline figures: two tiles per row, like the movie statistics. */
@Composable
private fun TvSummaryGrid(uiState: TvStatisticsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(stringResource(R.string.tv_stats_started), uiState.showsStarted.toString(), Modifier.weight(1f))
            StatTile(stringResource(R.string.tv_stats_completed), uiState.showsCompleted.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(stringResource(R.string.tv_stats_episodes), uiState.episodesWatched.toString(), Modifier.weight(1f))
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
        if (uiState.highestRated != null || uiState.lowestRated != null) {
            WlCard(modifier = Modifier.fillMaxWidth(), shape = WlShapes.card) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.highestRated?.let { (name, rating) -> RatedLine(stringResource(R.string.stats_highest_label), name, rating) }
                    uiState.lowestRated?.let { (name, rating) -> RatedLine(stringResource(R.string.stats_lowest_label), name, rating) }
                }
            }
        }
    }
}
