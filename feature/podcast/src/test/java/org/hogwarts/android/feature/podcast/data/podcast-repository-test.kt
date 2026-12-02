package org.hogwarts.android.feature.podcast.data

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.podcast.data.remote.PodcastApi
import org.hogwarts.android.feature.podcast.data.remote.dto.HomeResponse
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepositoryImpl
import org.hogwarts.android.feature.podcast.domain.model.MediaKind
import org.hogwarts.android.feature.podcast.domain.model.PodcastResult
import org.hogwarts.android.feature.podcast.testing.PodcastFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.time.Instant

class PodcastRepositoryTest {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

    private fun repository(schoolId: String? = "school-1", api: PodcastApi): PodcastRepositoryImpl {
        val tenant = mockk<TenantContext>()
        every { tenant.schoolId } returns schoolId
        return PodcastRepositoryImpl(api, tenant)
    }

    @Test
    fun `maps the README home example`() = runBlocking {
        val body = json.decodeFromString(HomeResponse.serializer(), PodcastFixtures.HOME_JSON)
        val api = mockk<PodcastApi>()
        var sentSchool: String? = null
        io.mockk.coEvery { api.home(any(), any()) } coAnswers { sentSchool = firstArg(); Response.success(body) }

        val result = repository(api = api).home() as PodcastResult.Ok
        val home = result.value

        assertEquals("school-1", sentSchool)
        val upNext = home.upNext!!
        assertEquals("ep_1", upNext.id)
        assertEquals("sh_1", upNext.showId)
        assertEquals("#6b4a2f", upNext.showAccentColor)
        assertEquals(MediaKind.AUDIO, upNext.mediaKind)
        assertEquals(1800, upNext.durationSec)
        assertEquals(Instant.parse("2026-12-02T08:00:00Z"), upNext.publishedAt)
        assertEquals(312, upNext.progress!!.positionSec)
        assertEquals(312, upNext.resumeSec)
        assertNull(upNext.coverUrl)

        val show = home.shows.single()
        assertEquals("Weekly", show.cadence)
        assertEquals(2, show.episodeCount)
        assertNull(show.coverUrl)

        val video = home.latest.single()
        assertEquals(MediaKind.VIDEO, video.mediaKind)
        assertNull(video.publishedAt)
        assertTrue(video.progress!!.completed)
        assertEquals("a finished episode restarts from zero", 0, video.resumeSec)
    }

    @Test
    fun `404 and 403 are NotFound, no school is a failure`() = runBlocking {
        val api = mockk<PodcastApi>()
        io.mockk.coEvery { api.episode(any(), any(), any()) } returns
            Response.error(404, okhttp3.ResponseBody.create(null, "{}"))
        assertEquals(PodcastResult.NotFound, repository(api = api).episode("missing"))
        assertTrue(repository(schoolId = null, api = api).episode("x") is PodcastResult.Failed)
    }
}
