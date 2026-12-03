package org.hogwarts.android.feature.magazine.data

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.hogwarts.android.core.data.tenant.TenantContext
import org.hogwarts.android.feature.magazine.data.remote.MagazineApi
import org.hogwarts.android.feature.magazine.data.remote.dto.IssueResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.IssuesResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.OkResponse
import org.hogwarts.android.feature.magazine.data.remote.dto.ReadRequest
import org.hogwarts.android.feature.magazine.data.repository.MagazineRepositoryImpl
import org.hogwarts.android.feature.magazine.domain.model.MagazineResult
import org.hogwarts.android.feature.magazine.domain.model.PageKind
import org.hogwarts.android.feature.magazine.testing.MagazineFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.time.Instant

class MagazineRepositoryTest {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

    private fun repository(schoolId: String? = "school-1", api: MagazineApi): MagazineRepositoryImpl {
        val tenant = mockk<TenantContext>()
        every { tenant.schoolId } returns schoolId
        return MagazineRepositoryImpl(api, tenant)
    }

    @Test
    fun `maps the README shelf example`() = runBlocking {
        val body = json.decodeFromString(IssuesResponse.serializer(), MagazineFixtures.ISSUES_JSON)
        val api = mockk<MagazineApi>()
        var sentSchool: String? = null
        coEvery { api.issues(any()) } coAnswers { sentSchool = firstArg(); Response.success(body) }

        val issues = (repository(api = api).issues() as MagazineResult.Ok).value

        assertEquals("school-1", sentSchool)
        assertEquals(2, issues.size)
        val latest = issues[0]
        assertEquals("iss_12", latest.id)
        assertEquals(12, latest.number)
        assertEquals("#6b4a2f", latest.accentColor)
        assertEquals(Instant.parse("2026-12-03T08:00:00Z"), latest.publishedAt)
        assertEquals(8, latest.pageCount)
        assertEquals(2, latest.gameCount)
        assertEquals(2, latest.lastPage)
        assertTrue(latest.isRead)
        val older = issues[1]
        assertNull(older.coverUrl)
        assertNull(older.lastPage)
        assertFalse(older.isRead)
    }

    @Test
    fun `maps the README issue example, pages sorted by order`() = runBlocking {
        val body = json.decodeFromString(IssueResponse.serializer(), MagazineFixtures.ISSUE_JSON)
        val api = mockk<MagazineApi>()
        var sentId: String? = null
        coEvery { api.issue(any(), any()) } coAnswers { sentId = firstArg(); Response.success(body) }

        val detail = (repository(api = api).issue("iss_12") as MagazineResult.Ok).value

        assertEquals("iss_12", sentId)
        assertEquals("iss_12", detail.issue.id)
        assertEquals(2, detail.issue.lastPage)
        assertEquals("Welcome, readers! This time we walk through the garden.", detail.editorLetter)
        assertTrue(detail.pdfUrl!!.contains("issue-12.pdf"))
        assertEquals(listOf(0, 1, 2), detail.pages.map { it.order })
        assertEquals(listOf("pg_1", "pg_2", "pg_3"), detail.pages.map { it.id })
        val game = detail.pages[1]
        assertEquals(PageKind.GAME, game.kind)
        assertEquals("Garden", game.section)
        assertEquals(1131, game.width)
        assertEquals(1600, game.height)
        val bare = detail.pages[2]
        assertNull(bare.imageUrl)
        assertNull(bare.title)
        assertEquals(PageKind.PAGE, bare.kind)
    }

    @Test
    fun `saveRead posts the 0-based page with the school header`() = runBlocking {
        val api = mockk<MagazineApi>()
        var sent: ReadRequest? = null
        var sentSchool: String? = null
        coEvery { api.saveRead(any(), any(), any()) } coAnswers {
            sentSchool = secondArg()
            sent = thirdArg()
            Response.success(OkResponse(true))
        }

        val result = repository(api = api).saveRead("iss_12", 3)

        assertTrue(result is MagazineResult.Ok)
        assertEquals(ReadRequest(3), sent)
        assertEquals("school-1", sentSchool)
    }

    @Test
    fun `404 and 403 are NotFound, no school is a failure`() = runBlocking {
        val api = mockk<MagazineApi>()
        coEvery { api.issue(any(), any()) } returns Response.error(404, okhttp3.ResponseBody.create(null, "{}"))
        assertEquals(MagazineResult.NotFound, repository(api = api).issue("missing"))
        coEvery { api.issue(any(), any()) } returns Response.error(403, okhttp3.ResponseBody.create(null, "{}"))
        assertEquals(MagazineResult.NotFound, repository(api = api).issue("forbidden"))
        assertTrue(repository(schoolId = null, api = api).issue("x") is MagazineResult.Failed)
    }
}
