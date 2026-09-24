package com.nemanja.watchlog.ui.streak

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.StreakLevel
import com.nemanja.watchlog.domain.model.StreakState
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import java.time.LocalDate

/** The calendar on top, then where you stand, then the whole ladder of levels and what each one takes. */
@Composable
fun StreakScreen(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    viewModel: StreakViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    StreakContent(streak = state, onBack = onBack, onOpenDay = onOpenDay)
}

/** The screen itself, apart from the view model, so it can be previewed with any streak. */
@Composable
internal fun StreakContent(streak: StreakState?, onBack: () -> Unit, onOpenDay: (LocalDate) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = stringResource(R.string.streak_title), onBack = onBack)
        streak?.let {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = WlDimens.screenPadding)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StreakCalendar(watchedDays = it.watchedDays, today = it.today, onDayClick = onOpenDay)
                CurrentStreakCard(it)
                Text(
                    text = stringResource(R.string.streak_levels_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.wl.textPrimary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                StreakLevel.entries.forEach { level -> LevelCard(level = level, streak = it) }
            }
        }
    }
}

@Composable
private fun CurrentStreakCard(streak: StreakState) {
    val c = MaterialTheme.wl
    val level = streak.level
    val tint = level.flameColor()
    WlCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(WlShapes.largeCard)
                        .background(c.surface2)
                        .border(1.dp, tint.copy(alpha = 0.4f), WlShapes.largeCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp))
                }
                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Text(stringResource(R.string.streak_current), style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                    Text(
                        text = pluralStringResource(R.plurals.streak_day_count, streak.current, streak.current),
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary
                    )
                    if (level != null) {
                        Text(stringResource(level.nameRes()), style = MaterialTheme.typography.labelLarge, color = tint)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            val next = streak.nextLevel
            if (next != null) {
                val from = level?.minDays ?: 0
                val fraction = ((streak.current - from).toFloat() / (next.minDays - from)).coerceIn(0f, 1f)
                ProgressBar(fraction)
                val remaining = next.minDays - streak.current
                Text(
                    text = pluralStringResource(R.plurals.streak_to_next, remaining, remaining, stringResource(next.nameRes())),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                Text(stringResource(R.string.streak_top_level), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(
                    when {
                        streak.watchedToday -> R.string.streak_done_today
                        streak.current > 0 -> R.string.streak_at_risk
                        else -> R.string.streak_start
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (streak.watchedToday) c.success else c.textPrimary
            )
            Text(
                text = stringResource(R.string.streak_best, pluralStringResource(R.plurals.streak_day_count, streak.best, streak.best)),
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float) {
    val c = MaterialTheme.wl
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(c.surface3)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                .clip(RoundedCornerShape(3.dp))
                .background(c.primary)
        )
    }
}

/** One rung of the ladder: its name, what it takes, and whether it is where you are, behind you, or still ahead. */
@Composable
private fun LevelCard(level: StreakLevel, streak: StreakState) {
    val c = MaterialTheme.wl
    val isCurrent = streak.level == level
    val reached = !isCurrent && (streak.bestLevel?.let { level.number <= it.number } == true)
    val unlocked = isCurrent || reached
    val tint = if (unlocked) level.flameColor() else c.textDisabled

    WlCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (isCurrent) c.primaryContainer.copy(alpha = 0.45f) else c.surface1
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isCurrent) Modifier.border(BorderStroke(1.dp, c.primary.copy(alpha = 0.5f)), WlShapes.largeCard) else Modifier)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(WlShapes.input).background(c.surface2),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (unlocked) Icons.Filled.LocalFireDepartment else Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(
                    text = "${level.number}. ${stringResource(level.nameRes())}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) c.textPrimary else c.textSecondary
                )
                Text(
                    text = pluralStringResource(R.plurals.streak_requirement, level.minDays, level.minDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (!unlocked) {
                    val remaining = level.minDays - streak.current
                    Text(
                        text = pluralStringResource(R.plurals.streak_days_to_go, remaining, remaining),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            when {
                isCurrent -> Text(stringResource(R.string.streak_status_current), style = MaterialTheme.typography.labelLarge, color = c.primary)
                reached -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.streak_status_reached), style = MaterialTheme.typography.labelLarge, color = c.success)
                }
                else -> Text(stringResource(R.string.streak_status_locked), style = MaterialTheme.typography.labelLarge, color = c.textMuted)
            }
        }
    }
}
