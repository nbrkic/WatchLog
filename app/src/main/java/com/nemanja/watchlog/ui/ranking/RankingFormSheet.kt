package com.nemanja.watchlog.ui.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.DEFAULT_RANKING_SIZE
import com.nemanja.watchlog.domain.model.MAX_RANKING_DESCRIPTION_LENGTH
import com.nemanja.watchlog.domain.model.MAX_RANKING_NAME_LENGTH
import com.nemanja.watchlog.domain.model.MAX_RANKING_SIZE
import com.nemanja.watchlog.domain.model.MIN_RANKING_SIZE
import com.nemanja.watchlog.domain.model.RANKING_SIZE_PRESETS
import com.nemanja.watchlog.domain.model.RankingKind
import com.nemanja.watchlog.ui.designsystem.WlBottomSheet
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlFieldLabel
import com.nemanja.watchlog.ui.designsystem.WlFilterChip
import com.nemanja.watchlog.ui.designsystem.WlSegmented
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTextField
import com.nemanja.watchlog.ui.theme.wl

/** The name a [RankingKind] goes by in the form and on cards. */
@Composable
fun RankingKind.label(): String = stringResource(
    when (this) {
        RankingKind.MIXED -> R.string.ranking_kind_mixed
        RankingKind.MOVIES -> R.string.ranking_kind_movies
        RankingKind.SHOWS -> R.string.ranking_kind_shows
    }
)

@Composable
private fun RankingKind.hint(): String = stringResource(
    when (this) {
        RankingKind.MIXED -> R.string.ranking_kind_mixed_hint
        RankingKind.MOVIES -> R.string.ranking_kind_movies_hint
        RankingKind.SHOWS -> R.string.ranking_kind_shows_hint
    }
)

/**
 * Making a ranking or changing one: name, description, how many places and what may go in. When editing, the size
 * cannot go below what is already in the ranking and only kinds that still fit those entries are offered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RankingFormSheet(
    title: String,
    onConfirm: (name: String, description: String?, size: Int, kind: RankingKind) -> Unit,
    onDismiss: () -> Unit,
    initialName: String = "",
    initialDescription: String = "",
    initialSize: Int = DEFAULT_RANKING_SIZE,
    initialKind: RankingKind = RankingKind.MIXED,
    /** How many entries the ranking already has: the size may not go below it. */
    entryCount: Int = 0,
    allowedKinds: List<RankingKind> = RankingKind.entries
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var sizeText by rememberSaveable { mutableStateOf(initialSize.toString()) }
    var kind by rememberSaveable { mutableStateOf(initialKind) }

    val minSize = maxOf(MIN_RANKING_SIZE, entryCount)
    val size = sizeText.toIntOrNull()
    val sizeValid = size != null && size in minSize..MAX_RANKING_SIZE
    val c = MaterialTheme.wl

    WlBottomSheet(
        onDismissRequest = onDismiss,
        actions = {
            WlTextButton(onClick = onDismiss, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) }
            WlButton(
                onClick = { onConfirm(name, description.ifBlank { null }, size ?: initialSize, kind) },
                enabled = name.isNotBlank() && sizeValid
            ) { Text(stringResource(R.string.common_save)) }
        }
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.textPrimary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        WlFieldLabel(stringResource(R.string.ranking_form_name))
        WlTextField(
            value = name,
            onValueChange = { name = it.take(MAX_RANKING_NAME_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.ranking_form_name_hint),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(16.dp))

        WlFieldLabel(stringResource(R.string.ranking_form_description))
        WlTextField(
            value = description,
            onValueChange = { description = it.take(MAX_RANKING_DESCRIPTION_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        Spacer(modifier = Modifier.height(16.dp))

        WlFieldLabel(stringResource(R.string.ranking_form_size))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RANKING_SIZE_PRESETS.filter { it >= minSize }.forEach { preset ->
                WlFilterChip(
                    selected = sizeText == preset.toString(),
                    onClick = { sizeText = preset.toString() },
                    label = stringResource(R.string.ranking_size_top, preset)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        WlTextField(
            value = sizeText,
            onValueChange = { input -> sizeText = input.filter(Char::isDigit).take(3) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Text(
            text = if (entryCount > 0) {
                stringResource(R.string.ranking_form_size_limits_with_entries, entryCount, MAX_RANKING_SIZE)
            } else {
                stringResource(R.string.ranking_form_size_limits, MIN_RANKING_SIZE, MAX_RANKING_SIZE)
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (sizeValid || sizeText.isEmpty()) c.textMuted else c.error,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))

        WlFieldLabel(stringResource(R.string.ranking_form_kind))
        if (allowedKinds.size > 1) {
            WlSegmented(
                options = allowedKinds.map { it to it.label() },
                selected = kind,
                onSelect = { kind = it }
            )
            Text(
                text = kind.hint(),
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        } else {
            // Only one kind still fits what is in the ranking (movies and shows together), so there is nothing to choose.
            Text(
                text = stringResource(R.string.ranking_form_kind_locked),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
        }
    }
}
