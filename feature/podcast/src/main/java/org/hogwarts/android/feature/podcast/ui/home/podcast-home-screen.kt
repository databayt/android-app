package org.hogwarts.android.feature.podcast.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.podcast.R
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.PodcastHome
import org.hogwarts.android.feature.podcast.ui.PodcastFormat
import org.hogwarts.android.feature.podcast.ui.components.DurationPill
import org.hogwarts.android.feature.podcast.ui.components.EpisodeRow
import org.hogwarts.android.feature.podcast.ui.components.PodcastCover
import org.hogwarts.android.feature.podcast.ui.components.ShowTile
import org.hogwarts.android.feature.podcast.ui.components.shareEpisodeText
import org.hogwarts.android.feature.podcast.ui.player.PodcastMiniPlayer

@Composable
fun PodcastHomeScreen(
    onOpenShow: (showId: String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlayer: (episodeId: String) -> Unit,
    viewModel: PodcastHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lang = if (LocalConfiguration.current.locales[0].language == "ar") "ar" else "en"
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PodcastHomeContent(
            state = state,
            onOpenShow = onOpenShow,
            onOpenLibrary = onOpenLibrary,
            onPlay = viewModel::play,
            onShare = { episode -> shareEpisodeText(context, episode, viewModel.episodeUrl(lang, episode.id)) },
            onRetry = viewModel::load,
        )
        PodcastMiniPlayer(onOpenPlayer = onOpenPlayer, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** Large title «الإذاعة», the "Up Next" dark card, a snapping shelf of covers, then the latest episodes. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PodcastHomeContent(
    state: PodcastHomeUiState,
    onOpenShow: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onPlay: (Episode) -> Unit,
    onShare: (Episode) -> Unit,
    onRetry: () -> Unit,
) {
    val home = state.home
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 120.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.podcast_title), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenLibrary) {
                    Icon(Icons.Outlined.LibraryMusic, contentDescription = stringResource(R.string.podcast_library))
                }
            }
        }
        when {
            state.isLoading -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            home == null || state.failed -> item { ErrorBlock(onRetry) }
            home.upNext == null && home.shows.isEmpty() && home.latest.isEmpty() -> item {
                Text(stringResource(R.string.podcast_empty), modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> homeSections(home, onOpenShow, onPlay, onShare)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.homeSections(
    home: PodcastHome,
    onOpenShow: (String) -> Unit,
    onPlay: (Episode) -> Unit,
    onShare: (Episode) -> Unit,
) {
    home.upNext?.let { episode ->
        item { SectionTitle(stringResource(R.string.podcast_up_next)) }
        item { UpNextCard(episode, onPlay = { onPlay(episode) }, onOpenShow = { onOpenShow(episode.showId) }) }
    }
    if (home.shows.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.podcast_shows)) }
        item {
            val listState = rememberLazyListState()
            val width = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.width / 2.2f).toDp() }
            LazyRow(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(home.shows, key = { it.id }) { show ->
                    ShowTile(
                        show = show,
                        caption = show.cadence ?: show.category.orEmpty(),
                        onClick = { onOpenShow(show.id) },
                        modifier = Modifier.width(width),
                    )
                }
            }
        }
    }
    if (home.latest.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.podcast_latest_episodes)) }
        items(home.latest, key = { it.id }) { episode ->
            EpisodeRow(
                episode,
                onPlay = { onPlay(episode) },
                onShare = { onShare(episode) },
                onOpenShow = { onOpenShow(episode.showId) },
                showShowTitle = true,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
    )
}

@Composable
private fun UpNextCard(episode: Episode, onPlay: () -> Unit, onOpenShow: () -> Unit) {
    val resources = LocalResources.current
    val remaining = episode.durationSec - (episode.progress?.takeUnless { it.completed }?.positionSec ?: 0)
    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.inverseSurface)
            .clickable(onClick = onOpenShow),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.35f)) {
            PodcastCover(episode.coverUrl, episode.showAccentColor, Modifier.fillMaxSize(), corner = 0.dp)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0.55f to Color.Transparent, 1f to MaterialTheme.colorScheme.inverseSurface),
                ),
            )
        }
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(episode.showTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f))
            Text(episode.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.inverseOnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            episode.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.size(14.dp))
            DurationPill(PodcastFormat.duration(resources, remaining), onClick = onPlay, onDark = true)
        }
    }
}

@Composable
internal fun ErrorBlock(onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.podcast_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.podcast_retry)) }
    }
}
