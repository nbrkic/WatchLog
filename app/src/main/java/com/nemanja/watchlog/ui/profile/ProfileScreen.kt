package com.nemanja.watchlog.ui.profile

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.statistics.StatisticsContent
import com.nemanja.watchlog.ui.statistics.TvStatisticsContent
import com.nemanja.watchlog.ui.theme.wl

@Composable
fun ProfileScreen(onOpenSettings: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf(MediaKind.MOVIES) }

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
        MediaKindSwitch(selected = kind, onSelect = { kind = it })
        Crossfade(targetState = kind, modifier = Modifier.weight(1f), animationSpec = tween(200), label = "statsKind") { current ->
            when (current) {
                MediaKind.MOVIES -> StatisticsContent()
                MediaKind.SHOWS -> TvStatisticsContent()
            }
        }
    }
}
