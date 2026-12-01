package org.hogwarts.android.feature.assignments.domain.model

import java.time.Instant

data class Assignment(
    val id: String,
    val title: String,
    val description: String?,
    val instructions: String?,
    val type: String,
    val status: String,
    val totalPoints: Double,
    val dueDate: Instant?,
    val isOverdue: Boolean,
    val className: String?,
    val subjectName: String?,
    /** Staff rows only. */
    val submissionsCount: Int?,
    val attachments: List<Attachment>,
    /** A student's own hand-in; null for staff rows and when nothing was handed in. */
    val submission: Submission?,
)

data class Attachment(val name: String, val url: String?)

data class Submission(
    val status: String,
    val submittedAt: Instant?,
    val content: String?,
    val attachments: List<Attachment>,
    val score: Double?,
    val feedback: String?,
    val gradedAt: Instant?,
) {
    /** Handed in (or graded): anything past "not submitted" and "draft". */
    val isHandedIn: Boolean get() = status !in setOf("NOT_SUBMITTED", "DRAFT", "")
}

data class AssignmentsPage(
    val items: List<Assignment>,
    val total: Int,
    val page: Int,
    val perPage: Int,
) {
    val hasMore: Boolean get() = page * perPage < total
}
