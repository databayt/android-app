package org.hogwarts.android.feature.assignments.data

import kotlinx.serialization.json.Json
import org.hogwarts.android.feature.assignments.data.remote.dto.PresignRequest
import org.hogwarts.android.feature.assignments.data.remote.dto.SubmitRequest
import org.hogwarts.android.feature.assignments.data.repository.SubmitError
import org.hogwarts.android.feature.assignments.data.repository.submitErrorFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class SubmitRequestTest {
    // The app's own Json encodes defaults, like the server route expects `content` / `attachments`.
    private val json = Json { encodeDefaults = true }

    @Test fun `hand-in body carries content and attachment urls`() {
        val body = json.encodeToString(SubmitRequest.serializer(), SubmitRequest("my answer", listOf("https://s3/a.jpg")))
        assertEquals("""{"content":"my answer","attachments":["https://s3/a.jpg"]}""", body)
    }

    @Test fun `a files-only hand-in sends a null content the route treats as absent`() {
        val body = json.encodeToString(SubmitRequest.serializer(), SubmitRequest(attachments = listOf("https://s3/a.jpg")))
        assertTrue(body, body.contains("\"content\":null"))
    }

    @Test fun `presign body uses the snake_case wire names`() {
        val body = json.encodeToString(PresignRequest.serializer(), PresignRequest(filename = "w.pdf", contentType = "application/pdf", size = 10))
        assertEquals("""{"purpose":"attachment","filename":"w.pdf","content_type":"application/pdf","size":10}""", body)
    }

    @Test fun `server refusal codes map to their own errors`() {
        assertEquals(SubmitError.AlreadyGraded, submitErrorFor(409, "ALREADY_GRADED"))
        assertEquals(SubmitError.NotOpen, submitErrorFor(403, "NOT_OPEN"))
        assertEquals(SubmitError.Stale, submitErrorFor(409, "STALE"))
        assertEquals(SubmitError.Invalid, submitErrorFor(400, "Invalid input"))
        assertEquals(SubmitError.Server, submitErrorFor(500, null))
    }

    @Test fun `no network is offline`() {
        assertEquals(SubmitError.Offline, submitErrorFor(UnknownHostException("x")))
    }
}
