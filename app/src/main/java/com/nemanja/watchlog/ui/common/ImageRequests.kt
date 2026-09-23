package com.nemanja.watchlog.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade

/** Posters and backdrops fade in when they arrive instead of popping in. */
@Composable
fun rememberCrossfadeRequest(url: String?): ImageRequest {
    val context = LocalPlatformContext.current
    return remember(context, url) { ImageRequest.Builder(context).data(url).crossfade(true).build() }
}
