package org.hogwarts.android.feature.podcast.ui.show

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.podcast.R
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.ShowDetail
import org.hogwarts.android.feature.podcast.ui.PodcastFormat
import org.hogwarts.android.feature.podcast.ui.components.EpisodeRow
import org.hogwarts.android.feature.podcast.ui.components.PodcastCover
import org.hogwarts.android.feature.podcast.ui.home.ErrorBlock
import org.hogwarts.android.feature.podcast.ui.player.PodcastMiniPlayer

@Composable
fun PodcastShowScreen(
    onBack: () -> Unit,
    onOpenPlayer: (episodeId: String) -> Unit,
    viewModel: PodcastShowViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lang = if (LocalConfiguration.current.locales[0].language == "ar") "ar" else "en"
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PodcastShowContent(
            state = state,
            onBack = onBack,
            onToggleFollow = viewModel::toggleFollow,
            onShare = { title ->
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "$title - ${viewModel.shareUrl(lang)}")
                }
                context.startActivity(Intent.createChooser(send, null))
            },
            onPlayLatest = viewModel::playLatest,
            onPlay = viewModel::play,
            onRetry = viewModel::load,
        )
        PodcastMiniPlayer(onOpenPlayer = onOpenPlayer, modifier = Modifier.align(Alignment.BottomCenter))
        if (state.showNotifySheet) NotifySheet(onDone = viewModel::dismissNotifySheet)
    }
}

/**
 * The show page: a header tinted with the show's accent (white text), a centred cover, a cream
 * "Latest Episode" pill, then the episode list. A back button and a [+/✓ | ⋯] capsule float on top.
 */
@Composable
fun PodcastShowContent(
    state: PodcastShowUiState,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onShare: (title: String) -> Unit,
    onPlayLatest: () -> Unit,
    onPlay: (Episode) -> Unit,
    onRetry: () -> Unit,
) {
    val detail = state.detail
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        detail == null -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.podcast_back)) }
            ErrorBlock(onRetry)
        }
        else -> Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
                item { ShowHeader(detail, onPlayLatest) }
                item {
                    Text(
                        stringResource(R.string.podcast_episodes),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
                items(detail.episodes, key = { it.id }) { episode -> EpisodeRow(episode, onPlay = { onPlay(episode) }) }
            }
            TopControls(detail, onBack, onToggleFollow, onShare)
        }
    }
}

@Composable
private fun ShowHeader(detail: ShowDetail, onPlayLatest: () -> Unit) {
    val show = detail.show
    val accent = PodcastFormat.accent(show.accentColor)
    Column(
        Modifier.fillMaxWidth().background(accent).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 56.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PodcastCover(show.coverUrl, show.accentColor, Modifier.size(200.dp), corner = 16.dp)
        Spacer(Modifier.size(16.dp))
        Text(show.title, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
        Text(show.author, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center)
        Spacer(Modifier.size(16.dp))
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.92f)).clickable(onClick = onPlayLatest).padding(horizontal = 36.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Black)
            Text(stringResource(R.string.podcast_latest_episode), style = MaterialTheme.typography.titleMedium, color = Color.Black)
        }
        show.description?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.size(16.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.fillMaxWidth())
        }
        val meta = listOfNotNull(show.category, show.cadence, stringResource(R.string.podcast_episode_count, show.episodeCount.toString()))
        Spacer(Modifier.size(10.dp))
        Text(meta.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TopControls(detail: ShowDetail, onBack: () -> Unit, onToggleFollow: () -> Unit, onShare: (String) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val chip = Color.White.copy(alpha = 0.28f)
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(chip)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.podcast_back), tint = Color.White)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(50)).background(chip), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleFollow) {
                Icon(
                    if (detail.isFollowing) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = stringResource(if (detail.isFollowing) R.string.podcast_following else R.string.podcast_follow),
                    tint = Color.White,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = stringResource(R.string.podcast_more), tint = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (detail.isFollowing) R.string.podcast_unfollow else R.string.podcast_follow)) },
                        leadingIcon = { Icon(if (detail.isFollowing) Icons.Filled.Check else Icons.Filled.Add, contentDescription = null) },
                        onClick = { menuOpen = false; onToggleFollow() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.podcast_share)) },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                        onClick = { menuOpen = false; onShare(detail.show.title) },
                    )
                }
            }
        }
    }
}

/** First follow: offer notifications once. "Enable" asks for POST_NOTIFICATIONS on Android 13+. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotifySheet(onDone: () -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }
    ModalBottomSheet(onDismissRequest = onDone) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.podcast_notify_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.podcast_notify_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.size(20.dp))
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onDone()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.podcast_notify_enable)) }
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.podcast_notify_later)) }
        }
    }
}
