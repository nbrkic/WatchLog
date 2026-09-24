package com.nemanja.watchlog.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.statistics.StatisticsContent
import com.nemanja.watchlog.ui.theme.wl

@Composable
fun ProfileScreen(onOpenSettings: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = stringResource(R.string.profile_title),
            actions = {
                WlIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    onClick = onOpenSettings,
                    tint = MaterialTheme.wl.textPrimary,
                    filled = true
                )
            }
        )
        StatisticsContent(modifier = Modifier.weight(1f))
    }
}
