package org.hogwarts.android.feature.podcast.domain.model

import java.time.Instant

enum class MediaKind { AUDIO, VIDEO }

data class EpisodeProgress(val positionSec: Int, val completed: Boolean)

data class Show(
    val id: String,
    val title: String,
    val author: String,
    val description: String?,
    val coverUrl: String?,
    /** `#rrggbb`, dark enough for white text. */
    val accentColor: String,
    val category: String?,
    val cadence: String?,
    val episodeCount: Int,
    val latestPublishedAt: Instant?,
)

data class Episode(
    val id: String,
    val showId: String,
    val showTitle: String,
    val showAccentColor: String,
    val title: String,
    val description: String?,
    /** A signed URL, new on every response: key players by [id], never by this. */
    val mediaUrl: String,
    val mediaKind: MediaKind,
    val durationSec: Int,
    val coverUrl: String?,
    val publishedAt: Instant?,
    val progress: EpisodeProgress?,
) {
    /** Where playback starts: the saved position, unless the episode was finished. */
    val resumeSec: Int get() = progress?.takeUnless { it.completed }?.positionSec ?: 0
}

data class PodcastHome(val upNext: Episode?, val shows: List<Show>, val latest: List<Episode>)

data class ShowDetail(val show: Show, val episodes: List<Episode>, val isFollowing: Boolean)

data class PodcastLibrary(val shows: List<Show>, val inProgress: List<Episode>)

sealed interface PodcastResult<out T> {
    data class Ok<T>(val value: T) : PodcastResult<T>
    data object NotFound : PodcastResult<Nothing>
    data class Failed(val message: String?) : PodcastResult<Nothing>
}
