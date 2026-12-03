package org.hogwarts.android.feature.magazine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import org.hogwarts.android.feature.magazine.R
import org.hogwarts.android.feature.magazine.ui.MagazineFormat

/**
 * A page or cover image. The cache key is the row [id] (never the signed URL, which changes on
 * every response), so a re-fetched issue still hits the cache. [onError] reports a failed load
 * (most likely an expired signature).
 */
@Composable
fun MagazineImage(
    id: String,
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.TopCenter,
    onError: () -> Unit = {},
) {
    val context = LocalContext.current
    val request = ImageRequest.Builder(context)
        .data(url)
        .memoryCacheKey("magazine-$id")
        .diskCacheKey("magazine-$id")
        .listener(onError = { _, _ -> onError() })
        .build()
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier,
    )
}

/** An issue cover, or the accent colour with a magazine icon when there is none. */
@Composable
fun MagazineCover(
    issueId: String,
    coverUrl: String?,
    accentColor: String,
    modifier: Modifier = Modifier,
    corner: Dp = 16.dp,
) {
    val shape = RoundedCornerShape(corner)
    val accent = MagazineFormat.accent(accentColor)
    if (coverUrl != null) {
        MagazineImage("cover-$issueId", coverUrl, modifier.clip(shape).background(accent))
    } else {
        Box(modifier.clip(shape).background(accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
fun MagazineErrorBlock(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.magazine_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onRetry) { Text(stringResource(R.string.magazine_retry)) }
    }
}

@Composable
fun MagazineLoading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}
