package com.nemanja.watchlog.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** One corner-radius system for the whole app. */
object WlShapes {
    val control = RoundedCornerShape(10.dp)
    val card = RoundedCornerShape(14.dp)
    val largeCard = RoundedCornerShape(18.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val dialog = RoundedCornerShape(20.dp)
    val poster = RoundedCornerShape(12.dp)
    val input = RoundedCornerShape(12.dp)
}

/** Spacing shared by every screen, so margins and section rhythm never drift apart. */
object WlDimens {
    val screenPadding = 16.dp
    val sectionGap = 32.dp
    val titleGap = 12.dp
    val touchTarget = 44.dp
}

private fun WatchLogColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = primary,
        inversePrimary = secondary,
        secondary = secondary,
        onSecondary = textPrimary,
        secondaryContainer = primaryContainer,
        onSecondaryContainer = primary,
        tertiary = personalRating,
        onTertiary = onPrimary,
        tertiaryContainer = surface3,
        onTertiaryContainer = personalRating,
        background = background,
        onBackground = textPrimary,
        surface = background,
        onSurface = textPrimary,
        surfaceVariant = surface2,
        onSurfaceVariant = textSecondary,
        surfaceTint = primary,
        inverseSurface = surface3,
        inverseOnSurface = textPrimary,
        error = error,
        onError = Color(0xFF2A0A0D),
        errorContainer = offlineContainer,
        onErrorContainer = offlineText,
        outline = borderStrong,
        outlineVariant = border,
        scrim = Color.Black,
        surfaceBright = surface3,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface1,
        surfaceContainer = surface2,
        surfaceContainerHigh = surface2,
        surfaceContainerHighest = surface3
    )
}

/**
 * Dark is the intended experience; light keeps the same structure. There is deliberately no dynamic
 * (wallpaper) color: the app has one identity.
 */
@Composable
fun WatchLogTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkWatchLogColors else LightWatchLogColors
    CompositionLocalProvider(LocalWatchLogColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = Typography,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(6.dp),
                small = WlShapes.control,
                medium = WlShapes.card,
                large = WlShapes.largeCard,
                extraLarge = RoundedCornerShape(24.dp)
            ),
            content = content
        )
    }
}
