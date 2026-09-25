package com.nemanja.watchlog.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.BuildConfig
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.AppLanguage
import com.nemanja.watchlog.domain.model.BackupSummary
import com.nemanja.watchlog.domain.model.ThemeMode
import com.nemanja.watchlog.ui.common.asString
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlCard
import com.nemanja.watchlog.ui.designsystem.WlDialog
import com.nemanja.watchlog.ui.designsystem.WlSegmented
import com.nemanja.watchlog.ui.designsystem.WlSnackbarHost
import com.nemanja.watchlog.ui.designsystem.WlSwitch
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val c = MaterialTheme.wl

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportTo) }
    // "*/*": some file managers label .json files as octet-stream; the content is validated anyway.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importFrom) }

    // Android 13+ asks before any notification; whatever the answer, the test says what happened.
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.sendTestNotification()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshNetworkStatus()
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(context)) }
    }

    uiState.pendingImport?.let { summary ->
        WlDialog(
            onDismissRequest = viewModel::cancelImport,
            title = stringResource(R.string.settings_import_dialog_title),
            confirmButton = { WlButton(onClick = viewModel::confirmImport) { Text(stringResource(R.string.settings_import_confirm)) } },
            dismissButton = {
                WlTextButton(onClick = viewModel::cancelImport, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) }
            }
        ) {
            Text(
                text = stringResource(R.string.settings_import_message, summary.describe()),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
        }
    }

    if (showClearDialog) {
        WlDialog(
            onDismissRequest = { showClearDialog = false },
            title = stringResource(R.string.settings_clear_title),
            confirmButton = {
                WlTextButton(onClick = { showClearDialog = false; viewModel.clearAllData() }, color = c.error) {
                    Text(stringResource(R.string.settings_clear_confirm))
                }
            },
            dismissButton = {
                WlTextButton(onClick = { showClearDialog = false }, color = c.textSecondary) { Text(stringResource(R.string.common_cancel)) }
            }
        ) {
            Text(
                text = stringResource(R.string.settings_clear_message),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            WlTopBar(title = stringResource(R.string.settings_title), onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = WlDimens.screenPadding)
                    .padding(bottom = 32.dp)
            ) {
                SectionHeader(stringResource(R.string.settings_appearance))
                WlCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        WlSegmented(
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(R.string.settings_system),
                                ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                                ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                            ),
                            selected = uiState.themeMode,
                            onSelect = viewModel::setThemeMode
                        )
                    }
                }

                SectionHeader(stringResource(R.string.settings_language))
                WlCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        WlSegmented(
                            options = listOf(
                                AppLanguage.SYSTEM to stringResource(R.string.settings_system),
                                AppLanguage.ENGLISH to stringResource(R.string.settings_language_english),
                                AppLanguage.SERBIAN to stringResource(R.string.settings_language_serbian)
                            ),
                            selected = uiState.language,
                            onSelect = viewModel::setLanguage
                        )
                        Text(
                            text = stringResource(R.string.settings_language_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }

                SectionHeader(stringResource(R.string.settings_notifications))
                WlCard {
                    Column {
                        SwitchRow(
                            icon = Icons.Outlined.CalendarMonth,
                            title = stringResource(R.string.settings_recap_notification),
                            subtitle = stringResource(R.string.settings_recap_notification_subtitle),
                            checked = uiState.recapNotifications,
                            onCheckedChange = viewModel::setRecapNotifications
                        )
                        HorizontalDivider(color = c.border)
                        ActionRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = stringResource(R.string.settings_recap_test),
                            subtitle = stringResource(R.string.settings_recap_test_subtitle),
                            enabled = true
                        ) {
                            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            if (needsPermission) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else viewModel.sendTestNotification()
                        }
                    }
                }

                SectionHeader(stringResource(R.string.settings_data))
                WlCard {
                    Column {
                        ActionRow(
                            icon = Icons.Outlined.FileUpload,
                            title = stringResource(R.string.settings_export),
                            subtitle = stringResource(R.string.settings_export_subtitle),
                            enabled = !uiState.isWorking
                        ) { exportLauncher.launch("watchlog-backup-${LocalDate.now()}.json") }
                        HorizontalDivider(color = c.border)
                        ActionRow(
                            icon = Icons.Outlined.FileDownload,
                            title = stringResource(R.string.settings_import),
                            subtitle = stringResource(R.string.settings_import_subtitle),
                            enabled = !uiState.isWorking
                        ) { importLauncher.launch(arrayOf("*/*")) }
                        HorizontalDivider(color = c.border)
                        ActionRow(
                            icon = Icons.Outlined.DeleteOutline,
                            title = stringResource(R.string.settings_clear),
                            subtitle = stringResource(R.string.settings_clear_subtitle),
                            tint = c.error,
                            enabled = !uiState.isWorking
                        ) { showClearDialog = true }
                    }
                }
                if (uiState.isWorking) {
                    CircularProgressIndicator(
                        color = c.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.padding(top = 16.dp).size(24.dp)
                    )
                }

                SectionHeader(stringResource(R.string.settings_network))
                WlCard {
                    Column {
                        InfoRow(
                            label = stringResource(R.string.settings_internet),
                            value = stringResource(if (uiState.isOnline) R.string.settings_connected else R.string.settings_not_connected),
                            valueColor = if (uiState.isOnline) c.success else c.error
                        )
                        HorizontalDivider(color = c.border)
                        InfoRow(
                            label = stringResource(R.string.settings_tmdb_key),
                            value = stringResource(if (uiState.hasApiToken) R.string.settings_key_set else R.string.settings_key_missing),
                            valueColor = if (uiState.hasApiToken) c.success else c.error
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_network_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                )

                SectionHeader(stringResource(R.string.settings_about))
                WlCard {
                    InfoRow(
                        label = stringResource(R.string.app_name),
                        value = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME)
                    )
                }
                Text(
                    text = stringResource(R.string.settings_tmdb_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                )
            }
        }

        WlSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
        )
    }
}

@Composable
private fun BackupSummary.describe(): String =
    stringResource(R.string.settings_import_summary, watchEntries, watchlist, favorites, collections, movies, shows, episodes, rankings)

/** A small accent-colored heading; deliberately quiet so the rows carry the weight. */
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.wl.primary,
        modifier = Modifier.padding(start = 4.dp, top = 28.dp, bottom = 10.dp)
    )
}

/** [icon] title / description. Only the icon and title take the destructive color, never the whole row. */
@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    tint: Color = MaterialTheme.wl.textPrimary,
    onClick: () -> Unit
) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(WlShapes.control).background(c.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (tint == c.textPrimary) c.textSecondary else tint, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.padding(start = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) tint else c.textDisabled)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
        }
    }
}

/** Like [ActionRow], with an on/off switch at the right instead of an action. */
@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = MaterialTheme.wl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(WlShapes.control).background(c.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
        }
        WlSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = MaterialTheme.wl.textSecondary) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.wl.textPrimary, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = valueColor)
    }
}
