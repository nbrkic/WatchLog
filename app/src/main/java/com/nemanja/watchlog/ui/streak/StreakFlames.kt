package com.nemanja.watchlog.ui.streak

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.StreakLevel

/**
 * One flame per streak level, each with its own silhouette so the ladder can be read from the shape alone (the
 * color, see [flameColor], says the same thing a second time):
 * a teardrop with two sparks, the classic flame, three tongues, five tongues around a glowing core, and a crown
 * of flames. No streak yet is a plain outline.
 *
 * They are drawn on a 24 x 24 canvas in a single color with even-odd filling, so the cut-outs (the cores) stay
 * see-through under any tint.
 */
private object FlamePaths {
    val spark = listOf(
        "M13 5 C 13.6 8 17.5 10.5 17.5 15.5 C 17.5 18.9 15 21.5 12 21.5 C 9 21.5 6.5 18.9 6.5 15.5 C 6.5 12.6 8.4 11 9.6 9.4 C 10 10.6 10.6 11.2 11.4 11.4 C 11 9 11.6 6.6 13 5 Z",
        "M12 19.6 C 10.6 19.6 9.6 18.6 9.6 17.3 C 9.6 15.9 10.9 15.2 12 13.6 C 13.1 15.2 14.4 15.9 14.4 17.3 C 14.4 18.6 13.4 19.6 12 19.6 Z",
        "M18.6 3.2 L19.5 4.8 L18.6 6.4 L17.7 4.8 Z",
        "M5.4 5.6 L6 6.7 L5.4 7.8 L4.8 6.7 Z"
    ).joinToString(" ")

    val flame = listOf(
        "M12.5 2 C 13 6 18 8.5 18 14.5 C 18 18.5 15.4 22 12 22 C 8.6 22 6 18.8 6 15 C 6 12.4 7.3 10.6 8.6 9 C 8.9 10.6 9.6 11.4 10.6 11.6 C 10 8.4 10.8 4.8 12.5 2 Z",
        "M12 20 C 10.3 20 9 18.7 9 17 C 9 15.3 10.6 14.3 12 12.4 C 13.4 14.3 15 15.3 15 17 C 15 18.7 13.7 20 12 20 Z"
    ).joinToString(" ")

    val blaze = listOf(
        "M12 1.5 C 12.4 5 14.8 6.6 15.3 9.6 C 16.2 8.7 17.6 8.2 19 7 C 19.7 10 21.4 11.6 21.4 15.2 C 21.4 19.2 17.3 22.5 12 22.5 C 6.7 22.5 2.6 19.2 2.6 15.2 C 2.6 12.6 3.6 10.4 5 8 C 6.4 9.4 7.6 10.2 8.8 10.6 C 8.4 7.2 10.4 5 12 1.5 Z",
        "M12 20.4 C 9.8 20.4 8.2 18.8 8.2 16.6 C 8.2 14.4 10.4 13.2 12 10.6 C 13.6 13.2 15.8 14.4 15.8 16.6 C 15.8 18.8 14.2 20.4 12 20.4 Z"
    ).joinToString(" ")

    val inferno = listOf(
        "M12 1 C 12.4 4.4 14.2 5.8 14.6 8.2 C 15.4 7.2 16.4 5.8 17 4 C 17.4 6.4 18.4 8 18.3 10.8 C 19.2 10.4 19.8 10 20.6 9.2 C 21.8 11 22 12.6 22 15.2 C 22 19.4 17.6 23 12 23 C 6.4 23 2 19.4 2 15.2 C 2 12.6 2.2 11 3.4 9.2 C 4.2 10 4.8 10.4 5.7 10.8 C 5.6 8 6.6 6.4 7 4 C 7.6 5.8 8.6 7.2 9.4 8.2 C 9.8 5.8 11.6 4.4 12 1 Z",
        "M12 21 C 9.2 21 7.2 19 7.2 16.4 C 7.2 13.6 10.2 12.2 12 8.6 C 13.8 12.2 16.8 13.6 16.8 16.4 C 16.8 19 14.8 21 12 21 Z",
        "M12 19.4 C 10.6 19.4 9.5 18.4 9.5 17 C 9.5 15.6 11 14.8 12 13 C 13 14.8 14.5 15.6 14.5 17 C 14.5 18.4 13.4 19.4 12 19.4 Z"
    ).joinToString(" ")

    val legend = listOf(
        "M4 22.5 L4 19.4 C 3.4 15.4 3.6 10.6 4.8 6 C 6.4 8.6 8.2 10.2 8.7 12.8 C 8.4 8.4 10.6 5.8 12 1.5 C 13.4 5.8 15.6 8.4 15.3 12.8 C 15.8 10.2 17.6 8.6 19.2 6 C 20.4 10.6 20.6 15.4 20 19.4 L20 22.5 Z",
        "M12 17.4 C 10.4 17.4 9.4 16.4 9.4 15 C 9.4 13.4 11 12.6 12 10.6 C 13 12.6 14.6 13.4 14.6 15 C 14.6 16.4 13.6 17.4 12 17.4 Z"
    ).joinToString(" ")

    val outline = "M12.5 2 C 13 6 18 8.5 18 14.5 C 18 18.5 15.4 22 12 22 C 8.6 22 6 18.8 6 15 C 6 12.4 7.3 10.6 8.6 9 C 8.9 10.6 9.6 11.4 10.6 11.6 C 10 8.4 10.8 4.8 12.5 2 Z"
}

private fun flame(name: String, pathData: String): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = PathParser().parsePathString(pathData).toNodes(),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color.Black)
        )
        .build()

private val outlineFlame: ImageVector =
    ImageVector.Builder(name = "StreakNone", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = PathParser().parsePathString(FlamePaths.outline).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
        .build()

private val sparkFlame by lazy { flame("StreakSpark", FlamePaths.spark) }
private val classicFlame by lazy { flame("StreakFlame", FlamePaths.flame) }
private val blazeFlame by lazy { flame("StreakBlaze", FlamePaths.blaze) }
private val infernoFlame by lazy { flame("StreakInferno", FlamePaths.inferno) }
private val legendFlame by lazy { flame("StreakLegend", FlamePaths.legend) }

/** The flame that stands for this level; an outline while there is no streak. */
fun StreakLevel?.flameIcon(): ImageVector = when (this) {
    null -> outlineFlame
    StreakLevel.SPARK -> sparkFlame
    StreakLevel.FLAME -> classicFlame
    StreakLevel.BLAZE -> blazeFlame
    StreakLevel.INFERNO -> infernoFlame
    StreakLevel.LEGEND -> legendFlame
}
