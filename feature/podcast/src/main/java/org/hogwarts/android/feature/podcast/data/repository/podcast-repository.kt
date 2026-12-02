package org.hogwarts.android.feature.podcast.data.repository

import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.podcast.data.remote.PodcastApi
import org.hogwarts.android.feature.podcast.data.remote.dto.EpisodeDto
import org.hogwarts.android.feature.podcast.data.remote.dto.EpisodeResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.FollowRequest
import org.hogwarts.android.feature.podcast.data.remote.dto.FollowResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.HomeResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.LibraryResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.OkResponse
import org.hogwarts.android.feature.podcast.data.remote.dto.ProgressRequest
import org.hogwarts.android.feature.podcast.data.remote.dto.ShowDto
import org.hogwarts.android.feature.podcast.data.remote.dto.ShowResponse
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.EpisodeProgress
import org.hogwarts.android.feature.podcast.domain.model.MediaKind
import org.hogwarts.android.feature.podcast.domain.model.PodcastHome
import org.hogwarts.android.feature.podcast.domain.model.PodcastLibrary
import org.hogwarts.android.feature.podcast.domain.model.PodcastResult
import org.hogwarts.android.feature.podcast.domain.model.Show
import org.hogwarts.android.feature.podcast.domain.model.ShowDetail
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

interface PodcastRepository {
    suspend fun home(): PodcastResult<PodcastHome>
    suspend fun show(showId: String): PodcastResult<ShowDetail>

    /** A fresh signed `mediaUrl`: call it again when a stream answers 403. */
    suspend fun episode(episodeId: String): PodcastResult<Episode>
    suspend fun library(): PodcastResult<PodcastLibrary>
    suspend fun follow(showId: String, follow: Boolean): PodcastResult<Boolean>
    suspend fun saveProgress(episodeId: String, positionSec: Int, completed: Boolean): PodcastResult<Unit>
}

@Singleton
class PodcastRepositoryImpl @Inject constructor(
    private val api: PodcastApi,
    private val tenantContext: TenantContext,
) : PodcastRepository {

    private fun lang(): String = if (Locale.getDefault().language == "ar") "ar" else "en"

    private suspend fun <D, T> call(
        map: (D) -> T,
        request: suspend (schoolId: String) -> Response<D>,
    ): PodcastResult<T> {
        val schoolId = tenantContext.schoolId ?: return PodcastResult.Failed("no school")
        return try {
            val response = request(schoolId)
            val body = response.body()
            when {
                response.isSuccessful && body != null -> PodcastResult.Ok(map(body))
                response.code() == 404 || response.code() == 403 -> PodcastResult.NotFound
                else -> PodcastResult.Failed("HTTP ${response.code()}")
            }
        } catch (e: IOException) {
            PodcastResult.Failed(e.message)
        }
    }

    override suspend fun home() = call(HomeResponse::toDomain) { api.home(it, lang()) }

    override suspend fun show(showId: String) = call(ShowResponse::toDomain) { api.show(showId, it, lang()) }

    override suspend fun episode(episodeId: String) =
        call({ r: EpisodeResponse -> r.episode.toDomain() }) {
            api.episode(episodeId, it, lang())
        }

    override suspend fun library() = call(LibraryResponse::toDomain) { api.library(it, lang()) }

    override suspend fun follow(showId: String, follow: Boolean) =
        call({ r: FollowResponse -> r.isFollowing }) {
            api.follow(showId, it, FollowRequest(follow))
        }

    override suspend fun saveProgress(episodeId: String, positionSec: Int, completed: Boolean) =
        call({ _: OkResponse -> Unit }) {
            api.saveProgress(episodeId, it, ProgressRequest(positionSec.toDouble(), completed))
        }
}

private fun parseInstant(value: String?): Instant? = value?.let { runCatching { Instant.parse(it) }.getOrNull() }

internal fun ShowDto.toDomain() = Show(
    id = id,
    title = title,
    author = author,
    description = description,
    coverUrl = coverUrl,
    accentColor = accentColor,
    category = category,
    cadence = cadence,
    episodeCount = episodeCount,
    latestPublishedAt = parseInstant(latestPublishedAt),
)

internal fun EpisodeDto.toDomain() = Episode(
    id = id,
    showId = showId,
    showTitle = showTitle,
    showAccentColor = showAccentColor,
    title = title,
    description = description,
    mediaUrl = mediaUrl,
    mediaKind = if (mediaType.equals("VIDEO", ignoreCase = true)) MediaKind.VIDEO else MediaKind.AUDIO,
    durationSec = durationSec.toInt(),
    coverUrl = coverUrl,
    publishedAt = parseInstant(publishedAt),
    progress = progress?.let { EpisodeProgress(it.positionSec.toInt(), it.completed) },
)

internal fun HomeResponse.toDomain() = PodcastHome(upNext?.toDomain(), shows.map { it.toDomain() }, latest.map { it.toDomain() })

internal fun ShowResponse.toDomain() = ShowDetail(show.toDomain(), episodes.map { it.toDomain() }, isFollowing)

internal fun LibraryResponse.toDomain() = PodcastLibrary(shows.map { it.toDomain() }, inProgress.map { it.toDomain() })
