package com.nemanja.watchlog.ui.watched

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.common.rememberTimeFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private enum class TimeTarget { START, END }

/** Assumed length of a movie when picking an end time before the runtime is known. */
private const val DEFAULT_RUNTIME_MINUTES = 120L

/**
 * One form for every way of recording a watch: marking a movie watched (from Details or the watchlist)
 * and editing an existing entry. Nothing beyond the date is required, so saving straight away is still
 * the quick path.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchEntrySheet(
    title: String,
    initial: WatchEntryDraft,
    runtimeMinutes: Int?,
    onSave: (WatchEntryDraft) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var draft by remember { mutableStateOf(initial) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf<TimeTarget?>(null) }
    val dateFormatter = rememberDateFormatter()
    val timeFormatter = rememberTimeFormatter()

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
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)

            SectionLabel(stringResource(R.string.watch_sheet_date))
            OutlinedButton(onClick = { pickingDate = true }) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(dateFormatter.format(draft.watchedOn))
            }

            val rating = draft.rating ?: 0
            SectionLabel(
                if (rating > 0) stringResource(R.string.watched_your_rating, rating) else stringResource(R.string.watched_no_rating)
            )
            Slider(
                value = rating.toFloat(),
                onValueChange = { draft = draft.copy(rating = it.toInt().takeIf { value -> value > 0 }) },
                valueRange = 0f..10f,
                steps = 9
            )

            OutlinedTextField(
                value = draft.review.orEmpty(),
                onValueChange = { draft = draft.copy(review = it) },
                label = { Text(stringResource(R.string.watched_review_label)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            OutlinedTextField(
                value = draft.notes.orEmpty(),
                onValueChange = { draft = draft.copy(notes = it) },
                label = { Text(stringResource(R.string.watch_notes_label)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )

            SectionLabel(stringResource(R.string.watch_sheet_session))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { pickingTime = TimeTarget.START }) {
                    Icon(Icons.Filled.Schedule, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(draft.sessionStart?.let { timeFormatter.format(it) } ?: stringResource(R.string.watch_sheet_start))
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = { pickingTime = TimeTarget.END }, enabled = draft.sessionStart != null) {
                    Icon(Icons.Filled.Schedule, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(draft.sessionEnd?.let { timeFormatter.format(it) } ?: stringResource(R.string.watch_sheet_end))
                }
                if (draft.sessionStart != null) {
                    IconButton(onClick = { draft = draft.copy(sessionStart = null, sessionEnd = null) }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.watch_sheet_clear_times))
                    }
                }
            }
            draft.session()?.durationMinutes?.let { minutes ->
                Text(
                    text = stringResource(R.string.watch_sheet_duration, formatWatchMinutes(minutes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.watched_delete_entry), color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
                Button(onClick = { onSave(draft) }, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(R.string.common_save))
                }
            }
        }
    }

    if (pickingDate) {
        WatchDatePickerDialog(
            initial = draft.watchedOn,
            onConfirm = { date -> draft = draft.copy(watchedOn = date); pickingDate = false },
            onDismiss = { pickingDate = false }
        )
    }

    pickingTime?.let { target ->
        val start = draft.sessionStart
        val seed = when (target) {
            TimeTarget.START -> start ?: defaultStartTime(draft.watchedOn)
            TimeTarget.END -> draft.sessionEnd
                ?: (start ?: LocalTime.of(20, 0)).plusMinutes(runtimeMinutes?.toLong() ?: DEFAULT_RUNTIME_MINUTES)
        }
        WatchTimePickerDialog(
            title = stringResource(
                if (target == TimeTarget.START) R.string.watch_sheet_pick_start else R.string.watch_sheet_pick_end
            ),
            initial = seed,
            onConfirm = { time ->
                draft = when (target) {
                    TimeTarget.START -> draft.copy(sessionStart = time)
                    TimeTarget.END -> draft.copy(sessionEnd = time)
                }
                pickingTime = null
            },
            onDismiss = { pickingTime = null }
        )
    }
}

/** For today the sensible guess is "now"; for a past day, a typical evening. */
private fun defaultStartTime(date: LocalDate): LocalTime =
    if (date == LocalDate.now()) LocalTime.now().truncatedTo(ChronoUnit.MINUTES) else LocalTime.of(20, 0)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchDatePickerDialog(initial: LocalDate, onConfirm: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // The picker works in UTC midnights, whatever the device's time zone is.
    val today = remember { LocalDate.now() }
    val todayUtcMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayUtcMillis
            override fun isSelectableYear(year: Int) = year <= today.year
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    } ?: onDismiss()
                }
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchTimePickerDialog(title: String, initial: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24Hour)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.common_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    ) {
        TimePicker(state = state)
    }
}
