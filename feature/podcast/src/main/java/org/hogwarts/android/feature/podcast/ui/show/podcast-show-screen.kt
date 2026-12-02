package org.hogwarts.android.feature.podcast.ui.show

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import org.hogwarts.android.feature.podcast.domain.model.Show
import org.hogwarts.android.feature.podcast.ui.components.shareEpisodeText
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
            onShareEpisode = { episode -> shareEpisodeText(context, episode, viewModel.episodeUrl(lang, episode.id)) },
            onRetry = viewModel::load,
        )
        PodcastMiniPlayer(onOpenPlayer = onOpenPlayer, modifier = Modifier.align(Alignment.BottomCenter))
        val sheetShow = state.detail?.show
        if (state.showNotifySheet && sheetShow != null) NotifySheet(sheetShow, onDone = viewModel::dismissNotifySheet)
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
    onShareEpisode: (Episode) -> Unit,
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
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
                items(detail.episodes, key = { it.id }) { episode -> EpisodeRow(episode, onPlay = { onPlay(episode) }, onShare = { onShareEpisode(episode) }, onOpenShow = null) }
            }
            TopControls(detail, onBack, onToggleFollow, onShare)
        }
    }
}

@Composable
private fun ShowHeader(detail: ShowDetail, onPlayLatest: () -> Unit) {
    val show = detail.show
    val accent = PodcastFormat.accent(show.accentColor)
    val cream = lerp(accent, Color.White, 0.90f)
    Column(
        Modifier.fillMaxWidth().background(accent).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 56.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PodcastCover(show.coverUrl, show.accentColor, Modifier.fillMaxWidth(0.5f).widthIn(max = 224.dp).aspectRatio(1f), corner = 12.dp)
        Spacer(Modifier.size(16.dp))
        Text(show.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White, textAlign = TextAlign.Center)
        Text(show.author, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center)
        Spacer(Modifier.size(16.dp))
        Row(
            Modifier.widthIn(max = 240.dp).fillMaxWidth().clip(RoundedCornerShape(50)).background(cream).clickable(onClick = onPlayLatest).padding(horizontal = 36.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Ink)
            Text(stringResource(R.string.podcast_latest_episode), style = MaterialTheme.typography.titleMedium, color = Ink)
        }
        show.description?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.size(16.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.fillMaxWidth())
        }
        val meta = listOfNotNull(show.category, show.cadence, stringResource(R.string.podcast_episode_count, show.episodeCount.toString()))
        Spacer(Modifier.size(10.dp))
        Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TopControls(detail: ShowDetail, onBack: () -> Unit, onToggleFollow: () -> Unit, onShare: (String) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = PodcastFormat.accent(detail.show.accentColor)
    val glass = lerp(accent, Color.White, 0.72f)
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(glass)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.podcast_back), tint = Ink)
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(glass), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFollow) {
                    Icon(
                        if (detail.isFollowing) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = stringResource(if (detail.isFollowing) R.string.podcast_following else R.string.podcast_follow),
                        tint = Ink,
                    )
                }
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = stringResource(R.string.podcast_more), tint = Ink)
                }
            }
            // Anchored under the capsule (the Column's end edge), 8dp below it.
            Box(Modifier.size(0.dp)) {
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    offset = DpOffset(0.dp, 8.dp),
                    containerColor = glass,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MenuTile(
                            icon = if (detail.isFollowing) Icons.Filled.CheckCircle else Icons.Outlined.AddCircle,
                            label = stringResource(if (detail.isFollowing) R.string.podcast_unfollow else R.string.podcast_follow),
                            modifier = Modifier.weight(1f),
                            onClick = { menuOpen = false; onToggleFollow() },
                        )
                        MenuTile(
                            icon = Icons.Outlined.Share,
                            label = stringResource(R.string.podcast_share),
                            modifier = Modifier.weight(1f),
                            onClick = { menuOpen = false; onShare(detail.show.title) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.widthIn(min = 88.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Ink)
        Text(label, style = MaterialTheme.typography.labelLarge, color = Ink, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** First follow: offer notifications once. "Enable" asks for POST_NOTIFICATIONS on Android 13+. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotifySheet(show: Show, onDone: () -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    ModalBottomSheet(onDismissRequest = onDone, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().height(screenHeight * 0.92f).padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PhoneMock(show, Modifier.weight(0.46f).fillMaxWidth())
            Spacer(Modifier.size(20.dp))
            Text(
                stringResource(R.string.podcast_notify_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.podcast_notify_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(0.1f))
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onDone()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
            ) { Text(stringResource(R.string.podcast_notify_enable)) }
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.podcast_notify_later), color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.weight(0.1f))
        }
    }
}

/** A drawn phone: outline, a notification banner (cover, show title, two skeleton lines), a home bar. */
@Composable
private fun PhoneMock(show: Show, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val skeleton = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.62f)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .border(2.dp, outline, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 40.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PodcastCover(show.coverUrl, show.accentColor, Modifier.size(40.dp), corner = 8.dp)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(show.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.fillMaxWidth(0.9f).height(6.dp).clip(RoundedCornerShape(50)).background(skeleton))
                    Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(50)).background(skeleton))
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).width(72.dp).height(4.dp).clip(RoundedCornerShape(50)).background(outline),
            )
        }
    }
}

private val Ink = Color(0xFF171717)
