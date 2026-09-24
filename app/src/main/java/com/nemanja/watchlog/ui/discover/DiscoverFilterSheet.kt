package com.nemanja.watchlog.ui.discover

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.ReleaseStatus
import com.nemanja.watchlog.ui.common.filterLanguageCodes
import com.nemanja.watchlog.ui.common.languageLabel
import com.nemanja.watchlog.ui.designsystem.WlBottomSheet
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlFilterChip
import com.nemanja.watchlog.ui.designsystem.WlSlider
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTextField
import com.nemanja.watchlog.ui.theme.wl
import kotlin.math.roundToInt

private data class RuntimeBucket(@StringRes val labelRes: Int, val min: Int?, val max: Int?)

private val runtimeBuckets = listOf(
    RuntimeBucket(R.string.discover_runtime_any, null, null),
    RuntimeBucket(R.string.discover_runtime_short, null, 90),
    RuntimeBucket(R.string.discover_runtime_medium, 90, 120),
    RuntimeBucket(R.string.discover_runtime_long, 120, null)
)

private val sortOptions = listOf(
    DiscoverSort.POPULARITY to R.string.discover_sort_popularity,
    DiscoverSort.RATING to R.string.discover_sort_rating,
    DiscoverSort.RELEASE_DATE to R.string.discover_sort_release_date
)

private val releaseStatusOptions = listOf(
    ReleaseStatus.ANY to R.string.discover_any_language,
    ReleaseStatus.RELEASED to R.string.discover_status_released,
    ReleaseStatus.UPCOMING to R.string.discover_status_upcoming
)

/**
 * Every discovery filter in one sheet; nothing takes effect until "Apply", and "Reset" only clears the draft.
 * Shows have no runtime or release-status filter, so with [forShows] those two sections are left out.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverFilterSheet(
    genres: List<Genre>,
    current: DiscoverFilters,
    onApply: (DiscoverFilters) -> Unit,
    onDismiss: () -> Unit,
    forShows: Boolean = false
) {
    var draft by remember { mutableStateOf(current) }
    var yearText by remember { mutableStateOf(current.year?.toString().orEmpty()) }

    WlBottomSheet(
        onDismissRequest = onDismiss,
        actions = {
            WlTextButton(
                onClick = {
                    draft = DiscoverFilters()
                    yearText = ""
                },
                color = MaterialTheme.wl.textSecondary
            ) { Text(stringResource(R.string.common_reset)) }
            WlButton(onClick = { onApply(draft) }, modifier = Modifier.padding(start = 8.dp)) {
                Text(stringResource(R.string.common_apply))
            }
        }
    ) {
        Text(
            text = stringResource(R.string.discover_filters),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.wl.textPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )

        SectionTitle(stringResource(R.string.discover_sort_by))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sortOptions.forEach { (sort, labelRes) ->
                WlFilterChip(
                    selected = draft.sort == sort,
                    onClick = { draft = draft.copy(sort = sort) },
                    label = stringResource(labelRes)
                )
            }
        }

        SectionTitle(stringResource(R.string.discover_genre))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            genres.forEach { genre ->
                val selected = genre.id in draft.genreIds
                WlFilterChip(
                    selected = selected,
                    onClick = {
                        draft = draft.copy(genreIds = if (selected) draft.genreIds - genre.id else draft.genreIds + genre.id)
                    },
                    label = genre.name
                )
            }
        }

        SectionTitle(stringResource(R.string.discover_release_year))
        WlTextField(
            value = yearText,
            onValueChange = { text ->
                yearText = text.filter { it.isDigit() }.take(4)
                draft = draft.copy(year = yearText.toIntOrNull()?.takeIf { it in 1888..2100 })
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.discover_year_hint),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        SectionTitle(
            draft.minRating?.let { stringResource(R.string.discover_min_rating, it) }
                ?: stringResource(R.string.discover_min_rating_any)
        )
        WlSlider(
            value = (draft.minRating ?: 0).toFloat(),
            onValueChange = { value -> draft = draft.copy(minRating = value.roundToInt().takeIf { it > 0 }) },
            valueRange = 0f..9f,
            steps = 8
        )

        SectionTitle(stringResource(R.string.discover_language))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filterLanguageCodes.forEach { code ->
                WlFilterChip(
                    selected = draft.originalLanguage == code,
                    onClick = { draft = draft.copy(originalLanguage = code) },
                    label = languageLabel(code)
                )
            }
        }

        if (!forShows) {
            SectionTitle(stringResource(R.string.discover_release_status))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                releaseStatusOptions.forEach { (status, labelRes) ->
                    WlFilterChip(
                        selected = draft.releaseStatus == status,
                        onClick = { draft = draft.copy(releaseStatus = status) },
                        label = stringResource(labelRes)
                    )
                }
            }

            SectionTitle(stringResource(R.string.discover_runtime))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                runtimeBuckets.forEach { bucket ->
                    WlFilterChip(
                        selected = draft.minRuntime == bucket.min && draft.maxRuntime == bucket.max,
                        onClick = { draft = draft.copy(minRuntime = bucket.min, maxRuntime = bucket.max) },
                        label = stringResource(bucket.labelRes)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.wl.textSecondary,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)
    )
}
