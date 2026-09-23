package com.nemanja.watchlog.ui.discover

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.Genre

private data class RuntimeBucket(val label: String, val min: Int?, val max: Int?)

private val runtimeBuckets = listOf(
    RuntimeBucket("Bilo koje", null, null),
    RuntimeBucket("Kratki (do 90 min)", null, 90),
    RuntimeBucket("Srednji (90–120)", 90, 120),
    RuntimeBucket("Dugi (120+)", 120, null)
)

private val languages = listOf(
    null to "Bilo koji",
    "en" to "Engleski",
    "sr" to "Srpski",
    "hr" to "Hrvatski",
    "de" to "Nemački",
    "fr" to "Francuski",
    "es" to "Španski",
    "it" to "Italijanski",
    "ja" to "Japanski",
    "ko" to "Korejski"
)

private val sortOptions = listOf(
    DiscoverSort.POPULARITY to "Popularnost",
    DiscoverSort.RATING to "Ocena",
    DiscoverSort.RELEASE_DATE to "Datum izlaska"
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
            SectionTitle("Sortiraj po")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sortOptions.forEach { (sort, label) ->
                    FilterChip(
                        selected = draft.sort == sort,
                        onClick = { draft = draft.copy(sort = sort) },
                        label = { Text(label) }
                    )
                }
            }

            SectionTitle("Žanr")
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

            SectionTitle("Godina izlaska")
            OutlinedTextField(
                value = yearText,
                onValueChange = { text ->
                    yearText = text.filter { it.isDigit() }.take(4)
                    draft = draft.copy(year = yearText.toIntOrNull()?.takeIf { it in 1888..2100 })
                },
                placeholder = { Text("npr. 1999") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle(
                if (draft.minRating == null) "Minimalna TMDB ocena: bilo koja"
                else "Minimalna TMDB ocena: ${draft.minRating}+"
            )
            Slider(
                value = (draft.minRating ?: 0).toFloat(),
                onValueChange = { value -> draft = draft.copy(minRating = value.toInt().takeIf { it > 0 }) },
                valueRange = 0f..9f,
                steps = 8
            )

            SectionTitle("Jezik")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { (code, label) ->
                    FilterChip(
                        selected = draft.originalLanguage == code,
                        onClick = { draft = draft.copy(originalLanguage = code) },
                        label = { Text(label) }
                    )
                }
            }

            SectionTitle("Trajanje")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                runtimeBuckets.forEach { bucket ->
                    FilterChip(
                        selected = draft.minRuntime == bucket.min && draft.maxRuntime == bucket.max,
                        onClick = { draft = draft.copy(minRuntime = bucket.min, maxRuntime = bucket.max) },
                        label = { Text(bucket.label) }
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
                }) { Text("Poništi") }
                Button(onClick = { onApply(draft) }, modifier = Modifier.padding(start = 8.dp)) {
                    Text("Primeni")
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
