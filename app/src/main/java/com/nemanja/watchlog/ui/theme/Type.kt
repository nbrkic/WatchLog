package com.nemanja.watchlog.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nemanja.watchlog.R

/** Inter, as a variable font: one 850 KB file gives every weight below (supported since API 26 = our minSdk). */
private fun inter(weight: Int) = Font(
    resId = R.font.inter_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val InterFamily = FontFamily(inter(400), inter(500), inter(600), inter(700))

private fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: Double = 0.0) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

/**
 * Hierarchy comes from size and weight rather than decoration:
 * hero 34 / screen title 28 / section title 20 / card title 16 / body 15-14 / secondary 13 / metadata 12-11.
 */
val Typography = Typography(
    displayLarge = style(36, 44, FontWeight.Bold, -0.5),
    displayMedium = style(34, 42, FontWeight.Bold, -0.4),
    displaySmall = style(32, 40, FontWeight.Bold, -0.3),
    headlineLarge = style(28, 34, FontWeight.SemiBold, -0.3),
    headlineMedium = style(26, 32, FontWeight.SemiBold, -0.2),
    headlineSmall = style(22, 28, FontWeight.SemiBold, -0.1),
    titleLarge = style(20, 26, FontWeight.SemiBold),
    titleMedium = style(16, 22, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(15, 22, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium, 0.1),
    labelSmall = style(11, 14, FontWeight.Medium, 0.2)
)
