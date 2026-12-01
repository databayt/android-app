package org.hogwarts.android.feature.assignments.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/mobile/assignments` — `{ data, total, page, per_page }`. */
@Serializable
data class AssignmentListResponse(
    val data: List<AssignmentDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("per_page") val perPage: Int = 20,
)

/**
 * One assignment, as the server's `studentAssignmentDto` (a student's own row, with their
 * `submission`) or `assignmentDto` (a staff row, with `submissions_count`) sends it. Both shapes
 * share these fields; each side leaves the other's null.
 */
@Serializable
data class AssignmentDto(
    val id: String,
    val title: String = "",
    val description: String? = null,
    val instructions: String? = null,
    /** Stored URLs; [attachmentUrls] are the short-lived signed ones, index-aligned. */
    val attachments: List<String> = emptyList(),
    @SerialName("attachment_urls") val attachmentUrls: List<String> = emptyList(),
    val type: String = "",
    val status: String = "",
    @SerialName("total_points") val totalPoints: Double = 0.0,
    @SerialName("due_date") val dueDate: String? = null,
    @SerialName("is_overdue") val isOverdue: Boolean = false,
    @SerialName("class_name") val className: String? = null,
    @SerialName("subject_name") val subjectName: String? = null,
    @SerialName("submissions_count") val submissionsCount: Int? = null,
    val submission: SubmissionDto? = null,
)

@Serializable
data class SubmissionDto(
    val id: String = "",
    val status: String = "",
    @SerialName("submitted_at") val submittedAt: String? = null,
    val content: String? = null,
    val attachments: List<String> = emptyList(),
    @SerialName("attachment_urls") val attachmentUrls: List<String> = emptyList(),
    val score: Double? = null,
    val feedback: String? = null,
    @SerialName("graded_at") val gradedAt: String? = null,
)
