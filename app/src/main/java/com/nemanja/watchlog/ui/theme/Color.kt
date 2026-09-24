package com.nemanja.watchlog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The WatchLog palette. Material's own color roles are filled from this (see Theme.kt) so that stock
 * components pick up the right tones, and everything the design needs beyond Material's roles - three
 * surface levels, borders, muted text, the personal-rating tone - lives here.
 */
@Immutable
data class WatchLogColors(
    val background: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textDisabled: Color,
    val border: Color,
    val borderStrong: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    /** The user's own rating: a different blue from the TMDB accent so the two are never confused. */
    val personalRating: Color,
    val offlineContainer: Color,
    val offlineText: Color,
    val skeletonBase: Color,
    val skeletonHighlight: Color,
    val isDark: Boolean
)

val DarkWatchLogColors = WatchLogColors(
    background = Color(0xFF080D14),
    surface1 = Color(0xFF0D141D),
    surface2 = Color(0xFF111B26),
    surface3 = Color(0xFF162332),
    primary = Color(0xFF63BFF5),
    onPrimary = Color(0xFF06202F),
    primaryContainer = Color(0xFF12324A),
    secondary = Color(0xFF24658F),
    textPrimary = Color(0xFFF2F6FA),
    textSecondary = Color(0xFFAAB7C5),
    textMuted = Color(0xFF718091),
    textDisabled = Color(0xFF4C5967),
    border = Color(0xFF1C2A38),
    borderStrong = Color(0xFF263849),
    success = Color(0xFF63D6A2),
    warning = Color(0xFFE8B85C),
    error = Color(0xFFF07078),
    personalRating = Color(0xFF9DB4FF),
    offlineContainer = Color(0xFF26191D),
    offlineText = Color(0xFFD8AEB2),
    skeletonBase = Color(0xFF111B26),
    skeletonHighlight = Color(0xFF162332),
    isDark = true
)

/** Light mode is still offered in Settings; it keeps the same structure and blue character. */
val LightWatchLogColors = WatchLogColors(
    background = Color(0xFFF4F7FA),
    surface1 = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEDF2F7),
    surface3 = Color(0xFFE3EAF1),
    primary = Color(0xFF1B78AE),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E9F6),
    secondary = Color(0xFF24658F),
    textPrimary = Color(0xFF0C1620),
    textSecondary = Color(0xFF465769),
    textMuted = Color(0xFF6B7B8C),
    textDisabled = Color(0xFFA5B1BD),
    border = Color(0xFFDBE4ED),
    borderStrong = Color(0xFFC6D3DF),
    success = Color(0xFF1F9E6E),
    warning = Color(0xFFB98212),
    error = Color(0xFFC63F4A),
    personalRating = Color(0xFF4A67D9),
    offlineContainer = Color(0xFFFBE8EA),
    offlineText = Color(0xFF86353D),
    skeletonBase = Color(0xFFE3EAF1),
    skeletonHighlight = Color(0xFFEDF2F7),
    isDark = false
)

val LocalWatchLogColors = staticCompositionLocalOf { DarkWatchLogColors }

/** `MaterialTheme.wl.surface2`, next to `MaterialTheme.colorScheme`. */
val MaterialTheme.wl: WatchLogColors
    @Composable get() = LocalWatchLogColors.current
