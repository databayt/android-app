package org.hogwarts.android.feature.podcast.ui.components

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.hogwarts.android.feature.podcast.R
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

/** The system share sheet with "<episode title> - <url>". */
fun shareEpisodeText(context: Context, episode: Episode, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${episode.title} - $url")
    }
    context.startActivity(Intent.createChooser(send, null))
}

/** One episode in a list: date, bold title and blurb beside a thumbnail, then the ▶ pill and a ⋯ menu. */
@Composable
fun EpisodeRow(
    episode: Episode,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onOpenShow: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showShowTitle: Boolean = false,
) {
    val resources = LocalResources.current
    // `LocalContext` resources follow the per-app locale; reading them recomposes with the configuration.
    Column(modifier = modifier.fillMaxWidth().clickable(onClick = onPlay)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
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
                }
                PodcastCover(episode.coverUrl, episode.showAccentColor, Modifier.size(96.dp), corner = 12.dp)
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val remaining = episode.durationSec - (episode.progress?.takeUnless { it.completed }?.positionSec ?: 0)
                DurationPill(PodcastFormat.duration(resources, remaining), onClick = onPlay)
                EpisodeMenu(episode.showTitle, onShare, onOpenShow)
            }
        }
        HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** The ⋯ button of an episode: share, and (when [onOpenShow] is set) open its show. */
@Composable
private fun EpisodeMenu(showTitle: String, onShare: () -> Unit, onOpenShow: (() -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreHoriz, contentDescription = stringResource(R.string.podcast_more), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.podcast_share)) },
                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                onClick = { open = false; onShare() },
            )
            if (onOpenShow != null) {
                DropdownMenuItem(
                    text = { Text(showTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Radio, contentDescription = null) },
                    onClick = { open = false; onOpenShow() },
                )
            }
        }
    }
}
