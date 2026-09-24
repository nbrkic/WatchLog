package com.nemanja.watchlog.ui.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

/** A soft highlight that sweeps across the element, so a placeholder reads as "loading" rather than "broken". */
@Composable
fun Modifier.shimmer(): Modifier {
    val highlight = MaterialTheme.wl.skeletonHighlight
    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerProgress"
    )
    return drawWithContent {
        drawContent()
        val sweep = size.width
        val start = -sweep + progress * 2f * sweep
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset(start, 0f),
                end = Offset(start + sweep, 0f)
            )
        )
    }
}

@Composable
fun SkeletonBox(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(6.dp)) {
    Box(modifier = modifier.clip(shape).background(MaterialTheme.wl.skeletonBase).shimmer())
}

/** Announces "loading" once for the whole placeholder instead of exposing its empty shapes one by one. */
@Composable
private fun Modifier.loadingSemantics(): Modifier {
    val description = stringResource(R.string.common_loading)
    return semantics { contentDescription = description }
}

@Composable
private fun MovieRowSkeleton() {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SkeletonBox(Modifier.width(68.dp).aspectRatio(2f / 3f), WlShapes.poster)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.height(102.dp)) {
            SkeletonBox(Modifier.fillMaxWidth(0.7f).height(16.dp))
            Spacer(modifier = Modifier.height(10.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.3f).height(12.dp))
            Spacer(modifier = Modifier.height(10.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.2f).height(12.dp))
        }
    }
}

/** Stand-in for a vertical list of movie rows. */
@Composable
fun MovieListSkeleton(modifier: Modifier = Modifier, count: Int = 8) {
    Column(modifier = modifier.fillMaxSize().loadingSemantics()) {
        repeat(count) { MovieRowSkeleton() }
    }
}

/** Stand-in for one titled row of posters. */
@Composable
fun CarouselSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SkeletonBox(Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp).width(140.dp).height(18.dp))
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(6) {
                Column(modifier = Modifier.width(124.dp)) {
                    SkeletonBox(Modifier.fillMaxWidth().aspectRatio(2f / 3f), WlShapes.poster)
                    Spacer(modifier = Modifier.height(6.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.8f).height(14.dp))
                }
            }
        }
    }
}

/** Stand-in for a screen made of stacked carousels (Home, Discover). */
@Composable
fun CarouselsSkeleton(modifier: Modifier = Modifier, rows: Int = 3) {
    Column(modifier = modifier.fillMaxSize().loadingSemantics()) {
        repeat(rows) { CarouselSkeleton() }
    }
}

/** Stand-in for the movie details header and first block of content. */
@Composable
fun DetailsSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().loadingSemantics()) {
        SkeletonBox(Modifier.fillMaxWidth().height(220.dp), RectangleShape)
        Row(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-48).dp)) {
            SkeletonBox(Modifier.width(120.dp).aspectRatio(2f / 3f), WlShapes.poster)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.padding(top = 96.dp)) {
                SkeletonBox(Modifier.width(180.dp).height(22.dp))
                Spacer(modifier = Modifier.height(10.dp))
                SkeletonBox(Modifier.width(110.dp).height(14.dp))
            }
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-32).dp)) {
            SkeletonBox(Modifier.fillMaxWidth().height(40.dp), RoundedCornerShape(20.dp))
            Spacer(modifier = Modifier.height(20.dp))
            repeat(4) {
                SkeletonBox(Modifier.fillMaxWidth().height(14.dp))
                Spacer(modifier = Modifier.height(8.dp))
            }
            SkeletonBox(Modifier.fillMaxWidth(0.6f).height(14.dp))
        }
    }
}
