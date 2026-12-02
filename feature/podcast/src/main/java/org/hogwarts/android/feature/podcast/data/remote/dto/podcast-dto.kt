package org.hogwarts.android.feature.podcast.data.remote.dto

import kotlinx.serialization.Serializable

/** The podcast mobile API wire shapes — camelCase, ISO dates (hogwarts `podcast/README.md`). */
@Serializable
data class ShowDto(
    val id: String,
    val title: String = "",
    val author: String = "",
    val description: String? = null,
    val coverUrl: String? = null,
    val accentColor: String = "",
    val category: String? = null,
    val cadence: String? = null,
    val episodeCount: Int = 0,
    val latestPublishedAt: String? = null,
)

@Serializable
data class ProgressDto(
    val positionSec: Double = 0.0,
    val completed: Boolean = false,
)

@Serializable
data class EpisodeDto(
    val id: String,
    val showId: String = "",
    val showTitle: String = "",
    val showAccentColor: String = "",
    val title: String = "",
    val description: String? = null,
    val mediaUrl: String = "",
    val mediaType: String = "AUDIO",
    val durationSec: Double = 0.0,
    val coverUrl: String? = null,
    val publishedAt: String? = null,
    val progress: ProgressDto? = null,
)

@Serializable
data class HomeResponse(
    val upNext: EpisodeDto? = null,
    val shows: List<ShowDto> = emptyList(),
    val latest: List<EpisodeDto> = emptyList(),
)

@Serializable
data class ShowResponse(
    val show: ShowDto,
    val episodes: List<EpisodeDto> = emptyList(),
    val isFollowing: Boolean = false,
)

@Serializable
data class EpisodeResponse(
    val episode: EpisodeDto,
    val show: ShowDto? = null,
)

@Serializable
data class LibraryResponse(
    val shows: List<ShowDto> = emptyList(),
    val inProgress: List<EpisodeDto> = emptyList(),
)

@Serializable data class FollowRequest(val follow: Boolean)

@Serializable data class FollowResponse(val isFollowing: Boolean = false)

@Serializable data class ProgressRequest(val positionSec: Double, val completed: Boolean)

@Serializable data class OkResponse(val ok: Boolean = true)
