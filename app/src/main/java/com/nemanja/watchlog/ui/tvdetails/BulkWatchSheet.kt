package com.nemanja.watchlog.ui.tvdetails

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.designsystem.WlBottomSheet
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.theme.wl

/**
 * Asked when a whole season (or everything up to an episode) is marked as watched: was it now, or a while ago with
 * no date to give? The second is a legacy watch: it counts as watched but has no date, so it does not touch the streak.
 */
@Composable
internal fun BulkWatchSheet(
    title: String,
    onToday: () -> Unit,
    onLegacy: () -> Unit,
    onDismiss: () -> Unit
) {
    WlBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.wl.textPrimary,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )
        OptionCard(
            icon = Icons.Outlined.Today,
            title = stringResource(R.string.tv_watch_now),
            description = stringResource(R.string.tv_watch_now_desc),
            onClick = onToday
        )
        Spacer(modifier = Modifier.height(10.dp))
        OptionCard(
            icon = Icons.Outlined.History,
            title = stringResource(R.string.watch_sheet_legacy),
            description = stringResource(R.string.tv_watch_legacy_desc),
            onClick = onLegacy
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun OptionCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    WlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, color = c.surface3) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
