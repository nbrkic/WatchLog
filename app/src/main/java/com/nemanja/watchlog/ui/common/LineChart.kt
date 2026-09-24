package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.ui.theme.wl
import java.util.Locale

/**
 * The value range a line chart shows: the data with half a point of padding on each side (at least one
 * point tall, so a flat line has room), shifted to stay inside the 1..10 rating scale.
 */
internal fun ratingAxisRange(values: List<Double>): Pair<Double, Double> {
    val min = values.min()
    val max = values.max()
    val center = (min + max) / 2
    val half = maxOf(0.5, (max - min) / 2 + 0.5)
    var low = center - half
    var high = center + half
    if (low < 1.0) {
        high += 1.0 - low
        low = 1.0
    }
    if (high > 10.0) {
        low -= high - 10.0
        high = 10.0
    }
    return low.coerceAtLeast(1.0) to high
}

/**
 * A trend line for a short, ordered series of ratings (1-10). Only the first and last label are shown so
 * the axis never gets crowded; the scale adapts to the data because averages barely move on a fixed 0-10.
 */
@Composable
fun RatingLineChart(
    points: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.wl.primary,
    chartHeight: Dp = 120.dp
) {
    if (points.size < 2) return
    val (low, high) = ratingAxisRange(points.map { it.second })
    val gridColor = MaterialTheme.wl.border

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
            Column(
                modifier = Modifier.fillMaxHeight().width(32.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(String.format(Locale.US, "%.1f", high), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.wl.textMuted)
                Text(String.format(Locale.US, "%.1f", low), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.wl.textMuted)
            }
            Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val inset = 4.dp.toPx()
                val width = size.width - 2 * inset
                val height = size.height - 2 * inset
                fun x(index: Int) = inset + width * index / (points.size - 1)
                fun y(value: Double) = inset + height * (1f - ((value - low) / (high - low)).toFloat())

                drawLine(gridColor, Offset(0f, inset), Offset(size.width, inset), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, size.height - inset), Offset(size.width, size.height - inset), strokeWidth = 1.dp.toPx())

                val path = Path()
                points.forEachIndexed { index, (_, value) ->
                    if (index == 0) path.moveTo(x(index), y(value)) else path.lineTo(x(index), y(value))
                }
                drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                points.forEachIndexed { index, (_, value) ->
                    drawCircle(lineColor, radius = 3.5.dp.toPx(), center = Offset(x(index), y(value)))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.wl.textMuted)
            Text(points.last().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.wl.textMuted)
        }
    }
}
