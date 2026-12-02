package org.hogwarts.android.feature.podcast.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.hogwarts.android.feature.podcast.ui.home.PodcastHomeScreen
import org.hogwarts.android.feature.podcast.ui.library.PodcastLibraryScreen
import org.hogwarts.android.feature.podcast.ui.player.PodcastPlayerScreen
import org.hogwarts.android.feature.podcast.ui.show.PodcastShowScreen

/** Web `/podcast`. */
@Serializable data object PodcastHome

/** Web `/podcast/library`. */
@Serializable data object PodcastLibrary

/** Web `/podcast/<showId>`. */
@Serializable data class PodcastShow(val showId: String)

/** Web `/podcast/episode/<episodeId>` — the full player; [autoplay] starts it on open. */
@Serializable data class PodcastPlayer(val episodeId: String, val autoplay: Boolean = false)

/** «الإذاعة»: home, library, show and the full player. The mini-player is drawn inside each screen. */
fun NavGraphBuilder.podcastGraph(
    onOpenShow: (showId: String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlayer: (episodeId: String) -> Unit,
    onBack: () -> Unit,
) {
    composable<PodcastHome> {
        PodcastHomeScreen(onOpenShow = onOpenShow, onOpenLibrary = onOpenLibrary, onOpenPlayer = onOpenPlayer)
    }
    composable<PodcastLibrary> {
        PodcastLibraryScreen(onBack = onBack, onOpenShow = onOpenShow, onOpenPlayer = onOpenPlayer)
    }
    composable<PodcastShow> {
        PodcastShowScreen(onBack = onBack, onOpenPlayer = onOpenPlayer)
    }
    composable<PodcastPlayer> {
        PodcastPlayerScreen(onBack = onBack)
    }
}
