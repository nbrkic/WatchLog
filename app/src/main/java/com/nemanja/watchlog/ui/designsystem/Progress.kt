package com.nemanja.watchlog.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.ui.theme.wl

/** A thin progress track in the accent color; a sliver stays visible at zero so an empty bar still reads as a bar. */
@Composable
fun WlProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val c = MaterialTheme.wl
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(c.surface3)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f).coerceAtLeast(0.02f))
                .clip(RoundedCornerShape(3.dp))
                .background(c.primary)
        )
    }
}
