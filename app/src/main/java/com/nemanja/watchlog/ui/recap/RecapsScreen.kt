package com.nemanja.watchlog.ui.recap

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.monthAndYear
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.designsystem.WlInfoChip
import com.nemanja.watchlog.ui.designsystem.WlTonalButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.wl
import java.time.YearMonth

/** Every month with something watched, newest first: open one to see its recap. */
@Composable
fun RecapsScreen(
    onBack: () -> Unit,
    onOpenRecap: (YearMonth) -> Unit,
    viewModel: RecapsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val locale = LocalConfiguration.current.locales[0]

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(title = stringResource(R.string.recaps_title), onBack = onBack)

        when {
            uiState.isLoading -> Unit

            uiState.items.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                if (uiState.notificationsEnabled) NotificationPermissionCard()
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    WlEmptyState(
                        icon = Icons.Outlined.CalendarMonth,
                        title = stringResource(R.string.recaps_empty_title),
                        message = stringResource(R.string.recaps_empty_message)
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = WlDimens.screenPadding, end = WlDimens.screenPadding, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.notificationsEnabled) item(key = "permission") { NotificationPermissionCard(inList = true) }
                items(uiState.items, key = { it.month.toString() }) { item ->
                    RecapCard(item = item, monthTitle = item.month.monthAndYear(locale), onClick = { onOpenRecap(item.month) })
                }
            }
        }
    }
}

@Composable
private fun RecapCard(item: RecapListItem, monthTitle: String, onClick: () -> Unit) {
    val c = MaterialTheme.wl
    WlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = monthTitle, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    when {
                        item.isCurrent -> WlInfoChip(stringResource(R.string.recap_so_far))
                        item.isNew -> WlInfoChip(stringResource(R.string.recap_new))
                    }
                }
                val parts = buildList {
                    if (item.movieWatches > 0) add(pluralStringResource(R.plurals.collections_movie_count, item.movieWatches, item.movieWatches))
                    if (item.episodeCount > 0) add(pluralStringResource(R.plurals.tv_episode_count, item.episodeCount, item.episodeCount))
                }
                Text(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
                if (item.totalMinutes > 0) {
                    Text(
                        text = formatWatchMinutes(item.totalMinutes),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Shown while the monthly notification is on but the phone would not show it (Android 13+ asks first, and it can
 * also be switched off in the system settings). Nothing is shown once notifications can be delivered.
 */
@Composable
private fun NotificationPermissionCard(inList: Boolean = false) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    if (allowed) return

    WlCard(
        modifier = Modifier.fillMaxWidth().then(if (inList) Modifier else Modifier.padding(horizontal = WlDimens.screenPadding, vertical = 4.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.wl.primary, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.recap_permission_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.wl.textPrimary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Text(
                text = stringResource(R.string.recap_permission_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.wl.textSecondary,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
            )
            WlTonalButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked) {
                    asked = true
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    // Already asked (or an older Android where the user switched them off): only the system settings can help.
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }) { Text(stringResource(R.string.recap_allow)) }
        }
    }
}
