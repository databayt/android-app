package org.hogwarts.android.feature.assignments.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `POST /api/mobile/assignments/:id/submissions` — at least one of the two must be non-empty. */
@Serializable
data class SubmitRequest(
    val content: String? = null,
    /** URLs returned by the presign step (`file_url`): files in this school's storage. */
    val attachments: List<String> = emptyList(),
)

/** `POST /api/mobile/upload/presign` — `purpose` is "attachment" for hand-in files. */
@Serializable
data class PresignRequest(
    val purpose: String = "attachment",
    val filename: String,
    @SerialName("content_type") val contentType: String,
    val size: Long,
)

@Serializable
data class PresignResponse(
    @SerialName("upload_url") val uploadUrl: String,
    @SerialName("file_url") val fileUrl: String,
    val headers: Map<String, String> = emptyMap(),
)

/** Error bodies are `{ "error": "<CODE or message>" }`. */
@Serializable
data class ErrorBody(val error: String? = null)
