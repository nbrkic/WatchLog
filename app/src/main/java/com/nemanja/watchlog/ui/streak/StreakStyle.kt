package com.nemanja.watchlog.ui.streak

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.StreakLevel
import com.nemanja.watchlog.ui.theme.wl

@StringRes
fun StreakLevel.nameRes(): Int = when (this) {
    StreakLevel.SPARK -> R.string.streak_level_spark
    StreakLevel.FLAME -> R.string.streak_level_flame
    StreakLevel.BLAZE -> R.string.streak_level_blaze
    StreakLevel.INFERNO -> R.string.streak_level_inferno
    StreakLevel.LEGEND -> R.string.streak_level_legend
}

/** The flame warms up with the level: muted, then the app's blue, periwinkle, amber and finally orange. */
@Composable
fun StreakLevel?.flameColor(): Color {
    val c = MaterialTheme.wl
    return when (this) {
        null -> c.textMuted
        StreakLevel.SPARK -> c.textSecondary
        StreakLevel.FLAME -> c.primary
        StreakLevel.BLAZE -> c.personalRating
        StreakLevel.INFERNO -> c.warning
        StreakLevel.LEGEND -> Color(0xFFFF8A5B)
    }
}
