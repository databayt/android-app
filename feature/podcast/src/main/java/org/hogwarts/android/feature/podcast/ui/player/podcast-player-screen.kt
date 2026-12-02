package org.hogwarts.android.feature.podcast.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Forward30
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import org.hogwarts.android.feature.podcast.R
import org.hogwarts.android.feature.podcast.player.PlayerState
import org.hogwarts.android.feature.podcast.ui.PodcastFormat
import org.hogwarts.android.feature.podcast.ui.components.PodcastCover

private val SPEEDS = listOf(1f, 1.25f, 1.5f, 2f)

@Composable
fun PodcastPlayerScreen(
    onBack: () -> Unit,
    viewModel: PodcastPlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PodcastPlayerContent(
        state = state,
        videoSurface = {
            AndroidView(
                factory = { context -> PlayerView(context).apply { useController = false; player = viewModel.player() } },
                update = { it.player = viewModel.player() },
                modifier = Modifier.fillMaxSize(),
            )
        },
        onBack = onBack,
        onToggle = viewModel::togglePlay,
        onBack15 = viewModel::back15,
        onForward30 = viewModel::forward30,
        onSeek = viewModel::seekTo,
        onSpeed = viewModel::setSpeed,
    )
}

/** The full player: large cover (or the video surface), seek bar, −15 / ▶ / +30 and the speed chips. */
@Composable
fun PodcastPlayerContent(
    state: PlayerState,
    videoSurface: @Composable () -> Unit,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onBack15: () -> Unit,
    onForward30: () -> Unit,
    onSeek: (Long) -> Unit,
    onSpeed: (Float) -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val duration = state.durationMs.coerceAtLeast(1)
    val position = if (dragging) dragValue.toLong() else state.positionMs

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.podcast_close))
            }
        }
        Spacer(Modifier.weight(1f))
        if (state.isVideo) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)).background(Color.Black)) { videoSurface() }
        } else {
            PodcastCover(state.artworkUrl, state.accentColor, Modifier.fillMaxWidth(0.82f).aspectRatio(1f), corner = 20.dp)
        }
        Spacer(Modifier.size(28.dp))
        Text(state.title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 3)
        Text(state.showTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.size(20.dp))
        Slider(
            value = position.toFloat().coerceIn(0f, duration.toFloat()),
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = { onSeek(dragValue.toLong()); dragging = false },
            valueRange = 0f..duration.toFloat(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(PodcastFormat.clock(position / 1000), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("-" + PodcastFormat.clock((duration - position).coerceAtLeast(0) / 1000), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            IconButton(onClick = onBack15, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Outlined.Replay10, contentDescription = stringResource(R.string.podcast_back_15), modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = onToggle, modifier = Modifier.size(72.dp)) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (state.isPlaying) R.string.podcast_pause else R.string.podcast_play),
                    modifier = Modifier.size(56.dp),
                )
            }
            IconButton(onClick = onForward30, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Outlined.Forward30, contentDescription = stringResource(R.string.podcast_forward_30), modifier = Modifier.size(36.dp))
            }
        }
        Spacer(Modifier.size(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SPEEDS.forEach { speed ->
                FilterChip(
                    selected = state.speed == speed,
                    onClick = { onSpeed(speed) },
                    label = { Text(speedLabel(speed) + "x") },
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

private fun speedLabel(speed: Float): String = if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()
