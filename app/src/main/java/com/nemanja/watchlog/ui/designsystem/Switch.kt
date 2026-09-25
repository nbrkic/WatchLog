package com.nemanja.watchlog.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nemanja.watchlog.ui.theme.wl

/** An on/off switch in the app's palette: the accent blue when on, quiet surfaces when off. */
@Composable
fun WlSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = MaterialTheme.wl
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onPrimary,
            checkedTrackColor = c.primary,
            checkedBorderColor = c.primary,
            uncheckedThumbColor = c.textMuted,
            uncheckedTrackColor = c.surface3,
            uncheckedBorderColor = c.borderStrong,
            disabledCheckedThumbColor = c.textDisabled,
            disabledCheckedTrackColor = c.surface3,
            disabledUncheckedThumbColor = c.textDisabled,
            disabledUncheckedTrackColor = c.surface2
        )
    )
}
