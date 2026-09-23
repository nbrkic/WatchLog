package com.nemanja.watchlog.ui.discover

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.ReleaseStatus
import com.nemanja.watchlog.ui.common.filterLanguageCodes
import com.nemanja.watchlog.ui.common.languageLabel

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverFilterSheet(
    genres: List<Genre>,
    current: DiscoverFilters,
    onApply: (DiscoverFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(current) }
    var yearText by remember { mutableStateOf(current.year?.toString().orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            SectionTitle(stringResource(R.string.discover_sort_by))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sortOptions.forEach { (sort, labelRes) ->
                    FilterChip(
                        selected = draft.sort == sort,
                        onClick = { draft = draft.copy(sort = sort) },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.discover_genre))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                genres.forEach { genre ->
                    val selected = genre.id in draft.genreIds
                    FilterChip(
                        selected = selected,
                        onClick = {
                            draft = draft.copy(
                                genreIds = if (selected) draft.genreIds - genre.id else draft.genreIds + genre.id
                            )
                        },
                        label = { Text(genre.name) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.discover_release_year))
            OutlinedTextField(
                value = yearText,
                onValueChange = { text ->
                    yearText = text.filter { it.isDigit() }.take(4)
                    draft = draft.copy(year = yearText.toIntOrNull()?.takeIf { it in 1888..2100 })
                },
                placeholder = { Text(stringResource(R.string.discover_year_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle(
                draft.minRating?.let { stringResource(R.string.discover_min_rating, it) }
                    ?: stringResource(R.string.discover_min_rating_any)
            )
            Slider(
                value = (draft.minRating ?: 0).toFloat(),
                onValueChange = { value -> draft = draft.copy(minRating = value.toInt().takeIf { it > 0 }) },
                valueRange = 0f..9f,
                steps = 8
            )

            SectionTitle(stringResource(R.string.discover_language))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filterLanguageCodes.forEach { code ->
                    FilterChip(
                        selected = draft.originalLanguage == code,
                        onClick = { draft = draft.copy(originalLanguage = code) },
                        label = { Text(languageLabel(code)) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.discover_release_status))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                releaseStatusOptions.forEach { (status, labelRes) ->
                    FilterChip(
                        selected = draft.releaseStatus == status,
                        onClick = { draft = draft.copy(releaseStatus = status) },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.discover_runtime))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                runtimeBuckets.forEach { bucket ->
                    FilterChip(
                        selected = draft.minRuntime == bucket.min && draft.maxRuntime == bucket.max,
                        onClick = { draft = draft.copy(minRuntime = bucket.min, maxRuntime = bucket.max) },
                        label = { Text(stringResource(bucket.labelRes)) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = {
                    draft = DiscoverFilters()
                    yearText = ""
                }) { Text(stringResource(R.string.common_reset)) }
                Button(onClick = { onApply(draft) }, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(R.string.common_apply))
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
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}
