package org.hogwarts.android.feature.podcast.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Forward30
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.podcast.R
import org.hogwarts.android.feature.podcast.player.PlayerState
import org.hogwarts.android.feature.podcast.ui.components.PodcastCover

/** The floating bar above the content whenever something is loaded. Tapping it opens the full player. */
@Composable
fun PodcastMiniPlayer(
    onOpenPlayer: (episodeId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PodcastPlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PodcastMiniPlayerContent(
        state = state,
        onOpen = { state.episodeId?.let(onOpenPlayer) },
        onToggle = viewModel::togglePlay,
        onForward = viewModel::forward30,
        modifier = modifier,
    )
}

@Composable
fun PodcastMiniPlayerContent(
    state: PlayerState,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onForward: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.episodeId == null) return
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onOpen).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PodcastCover(state.artworkUrl, state.accentColor, Modifier.size(44.dp), corner = 8.dp)
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.showTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onToggle) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (state.isPlaying) R.string.podcast_pause else R.string.podcast_play),
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = onForward) {
                Icon(Icons.Outlined.Forward30, contentDescription = stringResource(R.string.podcast_forward_30), modifier = Modifier.size(28.dp))
            }
        }
    }
}
