package org.hogwarts.android.feature.assignments.data

import kotlinx.serialization.json.Json
import org.hogwarts.android.feature.assignments.data.remote.dto.AssignmentListResponse
import org.hogwarts.android.feature.assignments.data.repository.toDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssignmentDtoTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Test fun `a student row keeps its submission and signed files`() {
        val body = """
            {"data":[{"id":"a1","title":"Fractions","description":null,"instructions":"Do 1-10",
             "attachments":["https://cdn.x/files/work%20sheet.pdf?v=1"],"attachment_urls":["https://signed/1"],
             "type":"HOMEWORK","status":"PUBLISHED","total_points":20,"due_date":"2026-12-03T10:00:00.000Z",
             "is_overdue":false,"class_id":null,"class_name":"Grade 5 A","subject_name":"Math",
             "submission":{"id":"s1","status":"GRADED","submitted_at":"2026-12-02T08:00:00.000Z","content":"done",
             "attachments":[],"attachment_urls":[],"score":17.5,"feedback":"Good","graded_at":null}}],
             "total":1,"page":1,"per_page":20}
        """.trimIndent()
        val page = json.decodeFromString(AssignmentListResponse.serializer(), body).toDomain()
        val a = page.items.single()
        assertEquals("work sheet.pdf", a.attachments.single().name)
        assertEquals("https://signed/1", a.attachments.single().url)
        assertEquals(20.0, a.totalPoints, 0.0)
        assertNull(a.submissionsCount)
        assertTrue(a.submission!!.isHandedIn)
        assertEquals(17.5, a.submission!!.score!!, 0.0)
        assertFalse(page.hasMore)
    }

    @Test fun `a staff row has a count and no submission`() {
        val body = """{"data":[{"id":"a2","title":"Quiz","type":"QUIZ","status":"DRAFT","total_points":10,
            "due_date":"2026-12-05T08:00:00.000Z","submissions_count":4}],"total":45,"page":1,"per_page":20}"""
        val page = json.decodeFromString(AssignmentListResponse.serializer(), body).toDomain()
        assertEquals(4, page.items.single().submissionsCount)
        assertNull(page.items.single().submission)
        assertTrue(page.hasMore)
    }
}
