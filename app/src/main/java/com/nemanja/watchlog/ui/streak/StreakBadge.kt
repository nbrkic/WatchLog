package com.nemanja.watchlog.ui.streak

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.StreakLevel
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

/** The current streak as a flame and a number: the flame's color is the level, an outline flame means no streak yet. */
@Composable
fun StreakBadge(
    days: Int,
    level: StreakLevel?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.wl
    val tint = level.flameColor()
    val description = "${stringResource(R.string.streak_title)}: ${pluralStringResource(R.plurals.streak_day_count, days, days)}"
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = WlDimens.touchTarget)
            .semantics { contentDescription = description },
        shape = WlShapes.input,
        color = c.surface2,
        border = BorderStroke(1.dp, if (level != null) tint.copy(alpha = 0.35f) else c.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (level != null) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = days.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = c.textPrimary
            )
        }
    }
}
