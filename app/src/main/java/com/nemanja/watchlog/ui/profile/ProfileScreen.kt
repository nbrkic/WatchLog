package com.nemanja.watchlog.ui.profile

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.common.MediaKindSwitch
import com.nemanja.watchlog.ui.designsystem.WlIconButton
import com.nemanja.watchlog.ui.designsystem.WlTopBar
import com.nemanja.watchlog.ui.statistics.StatisticsContent
import com.nemanja.watchlog.ui.statistics.TvStatisticsContent
import com.nemanja.watchlog.ui.theme.wl

@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    onOpenRecaps: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    var kind by rememberSaveable { mutableStateOf(MediaKind.MOVIES) }
    val hasNewRecap by viewModel.hasNewRecap.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        WlTopBar(
            title = stringResource(R.string.profile_title),
            actions = {
                // The monthly recaps, at the very top; a dot says a new one has arrived.
                Box {
                    WlIconButton(
                        icon = Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(R.string.recaps_title),
                        onClick = onOpenRecaps,
                        tint = MaterialTheme.wl.textPrimary,
                        filled = true
                    )
                    if (hasNewRecap) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 7.dp, end = 7.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.wl.primary)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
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
