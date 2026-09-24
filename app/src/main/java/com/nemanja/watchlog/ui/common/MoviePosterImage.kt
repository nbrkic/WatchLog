package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

/** Every poster in the app: the same 2:3 ratio, the same corner radius, a quiet placeholder while it loads. */
@Composable
fun MoviePosterImage(
    posterPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: TmdbImageSize = TmdbImageSize.POSTER_MEDIUM
) {
    AsyncImage(
        model = rememberCrossfadeRequest(tmdbImageUrl(posterPath, size)),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(WlShapes.poster)
            .background(MaterialTheme.wl.surface2)
    )
}
