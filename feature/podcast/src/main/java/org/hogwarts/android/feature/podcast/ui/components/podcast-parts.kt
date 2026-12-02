package org.hogwarts.android.feature.podcast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.Show
import org.hogwarts.android.feature.podcast.ui.PodcastFormat

/** A cover, or the accent colour with a radio icon when there is none. */
@Composable
fun PodcastCover(
    coverUrl: String?,
    accentColor: String,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp,
) {
    val shape = RoundedCornerShape(corner)
    if (coverUrl != null) {
        AsyncImage(
            model = coverUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape).background(PodcastFormat.accent(accentColor)),
        )
    } else {
        Box(
            modifier = modifier.clip(shape).background(PodcastFormat.accent(accentColor)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Radio, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.fillMaxWidth(0.4f).size(48.dp))
        }
    }
}

/** The "▶ 32m" pill. */
@Composable
fun DurationPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val container = if (onDark) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
    val content = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier.clip(RoundedCornerShape(50)).background(container).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/** A square cover with the title and a one-line caption under it (the home shelf, the library). */
@Composable
fun ShowTile(show: Show, caption: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        PodcastCover(show.coverUrl, show.accentColor, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.size(8.dp))
        Text(show.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One episode in a list: relative date, bold title, thumbnail at the end, ▶ duration pill. */
@Composable
fun EpisodeRow(
    episode: Episode,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    showShowTitle: Boolean = false,
) {
    val resources = LocalResources.current
    // `LocalContext` resources follow the per-app locale; reading them recomposes with the configuration.
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onPlay).padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            val whenText = PodcastFormat.relativeTime(resources, episode.publishedAt)
            Text(
                if (showShowTitle) "${episode.showTitle} · $whenText" else whenText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(episode.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 3, overflow = TextOverflow.Ellipsis)
            episode.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.size(10.dp))
            val remaining = episode.durationSec - (episode.progress?.takeUnless { it.completed }?.positionSec ?: 0)
            DurationPill(PodcastFormat.duration(resources, remaining), onClick = onPlay)
        }
        PodcastCover(episode.coverUrl, episode.showAccentColor, Modifier.size(84.dp), corner = 10.dp)
    }
}
