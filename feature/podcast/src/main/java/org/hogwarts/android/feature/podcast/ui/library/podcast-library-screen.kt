package org.hogwarts.android.feature.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.podcast.R
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.ui.components.EpisodeRow
import org.hogwarts.android.feature.podcast.ui.components.ShowTile
import org.hogwarts.android.feature.podcast.ui.components.shareEpisodeText
import org.hogwarts.android.feature.podcast.ui.home.ErrorBlock
import org.hogwarts.android.feature.podcast.ui.player.PodcastMiniPlayer

@Composable
fun PodcastLibraryScreen(
    onBack: () -> Unit,
    onOpenShow: (showId: String) -> Unit,
    onOpenPlayer: (episodeId: String) -> Unit,
    viewModel: PodcastLibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lang = if (LocalConfiguration.current.locales[0].language == "ar") "ar" else "en"
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PodcastLibraryContent(
            state,
            onBack,
            onOpenShow,
            viewModel::play,
            { episode -> shareEpisodeText(context, episode, viewModel.episodeUrl(lang, episode.id)) },
            viewModel::load,
        )
        PodcastMiniPlayer(onOpenPlayer = onOpenPlayer, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** Followed shows (two across) and the episodes started but not finished. */
@Composable
fun PodcastLibraryContent(
    state: PodcastLibraryUiState,
    onBack: () -> Unit,
    onOpenShow: (String) -> Unit,
    onPlay: (Episode) -> Unit,
    onShare: (Episode) -> Unit,
    onRetry: () -> Unit,
) {
    val library = state.library
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 120.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.podcast_back)) }
                Text(stringResource(R.string.podcast_library), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold))
            }
        }
        when {
            state.isLoading -> item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            library == null -> item { ErrorBlock(onRetry) }
            library.shows.isEmpty() && library.inProgress.isEmpty() -> item {
                Text(stringResource(R.string.podcast_library_empty), modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                if (library.inProgress.isNotEmpty()) {
                    item { LibraryTitle(stringResource(R.string.podcast_library_in_progress)) }
                    items(library.inProgress, key = { it.id }) { EpisodeRow(it, onPlay = { onPlay(it) }, onShare = { onShare(it) }, onOpenShow = { onOpenShow(it.showId) }, showShowTitle = true) }
                }
                if (library.shows.isNotEmpty()) {
                    item { LibraryTitle(stringResource(R.string.podcast_library_shows)) }
                    items(library.shows.chunked(2)) { pair ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { show ->
                                ShowTile(show, show.cadence ?: show.category.orEmpty(), { onOpenShow(show.id) }, Modifier.weight(1f))
                            }
                            if (pair.size == 1) Box(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp))
}
