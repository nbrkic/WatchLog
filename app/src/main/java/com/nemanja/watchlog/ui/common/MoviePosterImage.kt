package com.nemanja.watchlog.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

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
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}
