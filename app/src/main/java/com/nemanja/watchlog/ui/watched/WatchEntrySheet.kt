package com.nemanja.watchlog.ui.watched

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.formatRating
import com.nemanja.watchlog.domain.model.ratingFromSlider
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.rememberDateFormatter
import com.nemanja.watchlog.ui.common.rememberTimeFormatter
import com.nemanja.watchlog.ui.designsystem.WlBottomSheet
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlFieldLabel
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlOutlinedButton
import com.nemanja.watchlog.ui.designsystem.WlSlider
import com.nemanja.watchlog.ui.designsystem.WlSwitch
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTextField
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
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
 * the quick path. Save / Cancel (and Delete when editing) stay in place while the form scrolls.
 */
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
    val c = MaterialTheme.wl

    WlBottomSheet(
        onDismissRequest = onDismiss,
        actions = {
            if (onDelete != null) {
                WlTextButton(onClick = onDelete, color = c.error) { Text(stringResource(R.string.watched_delete_entry)) }
            }
            Spacer(modifier = Modifier.weight(1f))
            WlTextButton(onClick = onDismiss, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) }
            WlButton(onClick = { onSave(draft) }, modifier = Modifier.padding(start = 8.dp)) {
                Text(stringResource(R.string.common_save))
            }
        }
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.textPrimary,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )

        LegacyToggle(
            checked = draft.isLegacy,
            onCheckedChange = { on ->
                draft = if (on) draft.copy(isLegacy = true, sessionStart = null, sessionEnd = null) else draft.copy(isLegacy = false)
            }
        )

        if (draft.isLegacy) {
            Text(
                text = stringResource(R.string.watch_sheet_legacy_help),
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted,
                modifier = Modifier.padding(top = 10.dp)
            )
        } else {
            SectionLabel(stringResource(R.string.watch_sheet_date))
            WlOutlinedButton(onClick = { pickingDate = true }) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(dateFormatter.format(draft.watchedOn))
            }
        }

        val rating = draft.rating ?: 0.0
        SectionLabel(stringResource(R.string.watch_sheet_rating))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (rating > 0) "${formatRating(rating)} / 10" else stringResource(R.string.watched_no_rating),
                style = MaterialTheme.typography.headlineSmall,
                color = if (rating > 0) c.personalRating else c.textMuted
            )
        }
        WlSlider(
            value = rating.toFloat(),
            onValueChange = { draft = draft.copy(rating = ratingFromSlider(it)) },
            valueRange = 0f..10f,
            steps = 19
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            Text("10", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        }

        SectionLabel(stringResource(R.string.watched_review_label))
        WlTextField(
            value = draft.review.orEmpty(),
            onValueChange = { draft = draft.copy(review = it) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
        SectionLabel(stringResource(R.string.watch_notes_label))
        WlTextField(
            value = draft.notes.orEmpty(),
            onValueChange = { draft = draft.copy(notes = it) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        if (!draft.isLegacy) {
            SectionLabel(stringResource(R.string.watch_sheet_session))
            Row(verticalAlignment = Alignment.CenterVertically) {
                WlOutlinedButton(onClick = { pickingTime = TimeTarget.START }) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(draft.sessionStart?.let { timeFormatter.format(it) } ?: stringResource(R.string.watch_sheet_start))
                }
                Spacer(modifier = Modifier.width(8.dp))
                WlOutlinedButton(onClick = { pickingTime = TimeTarget.END }, enabled = draft.sessionStart != null) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(draft.sessionEnd?.let { timeFormatter.format(it) } ?: stringResource(R.string.watch_sheet_end))
                }
                if (draft.sessionStart != null) {
                    WlIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.watch_sheet_clear_times),
                        onClick = { draft = draft.copy(sessionStart = null, sessionEnd = null) },
                        iconSize = 18
                    )
                }
            }
            draft.session()?.durationMinutes?.let { minutes ->
                Text(
                    text = stringResource(R.string.watch_sheet_duration, formatWatchMinutes(minutes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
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
    WlFieldLabel(text = text, modifier = Modifier.padding(top = 20.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WatchDatePickerDialog(initial: LocalDate, onConfirm: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.wl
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
    val colors = DatePickerDefaults.colors(
        containerColor = c.surface2,
        titleContentColor = c.textSecondary,
        headlineContentColor = c.textPrimary,
        weekdayContentColor = c.textMuted,
        subheadContentColor = c.textSecondary,
        navigationContentColor = c.textSecondary,
        yearContentColor = c.textPrimary,
        currentYearContentColor = c.primary,
        selectedYearContentColor = c.onPrimary,
        selectedYearContainerColor = c.primary,
        dayContentColor = c.textPrimary,
        disabledDayContentColor = c.textDisabled,
        selectedDayContentColor = c.onPrimary,
        selectedDayContainerColor = c.primary,
        todayContentColor = c.primary,
        todayDateBorderColor = c.primary
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = WlShapes.dialog,
        colors = colors,
        confirmButton = {
            WlTextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    } ?: onDismiss()
                }
            ) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = { WlTextButton(onClick = onDismiss, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) } }
    ) {
        DatePicker(state = state, colors = colors)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatchTimePickerDialog(title: String, initial: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.wl
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24Hour)
    val colors = TimePickerDefaults.colors(
        containerColor = c.surface2,
        clockDialColor = c.surface3,
        clockDialSelectedContentColor = c.onPrimary,
        clockDialUnselectedContentColor = c.textPrimary,
        selectorColor = c.primary,
        periodSelectorBorderColor = c.borderStrong,
        periodSelectorSelectedContainerColor = c.primaryContainer,
        periodSelectorUnselectedContainerColor = c.surface2,
        periodSelectorSelectedContentColor = c.primary,
        periodSelectorUnselectedContentColor = c.textSecondary,
        timeSelectorSelectedContainerColor = c.primaryContainer,
        timeSelectorUnselectedContainerColor = c.surface3,
        timeSelectorSelectedContentColor = c.primary,
        timeSelectorUnselectedContentColor = c.textPrimary
    )
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = c.textSecondary) },
        containerColor = c.surface2,
        shape = WlShapes.dialog,
        confirmButton = {
            WlTextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.common_ok))
            }
        },
        dismissButton = { WlTextButton(onClick = onDismiss, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) } }
    ) {
        TimePicker(state = state, colors = colors)
    }
}


/** The "legacy watch" switch: it happened a while ago and the date is not known, so none is recorded. */
@Composable
private fun LegacyToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = MaterialTheme.wl
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
        shape = WlShapes.input,
        color = if (checked) c.primaryContainer else c.surface3,
        border = BorderStroke(1.dp, if (checked) c.primary.copy(alpha = 0.35f) else c.border)
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.watch_sheet_legacy),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (checked) c.primary else c.textPrimary
                )
                Text(
                    text = stringResource(R.string.watch_sheet_legacy_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            WlSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
