package org.hogwarts.android.feature.magazine.data.remote.dto

import kotlinx.serialization.Serializable

/** The magazine mobile API wire shapes — camelCase, ISO dates (hogwarts `magazine/README.md`). */
@Serializable
data class IssueSummaryDto(
    val id: String,
    val number: Int = 0,
    val title: String = "",
    val coverUrl: String? = null,
    val accentColor: String = "",
    val publishedAt: String? = null,
    val pageCount: Int = 0,
    val gameCount: Int = 0,
    val lastPage: Int? = null,
    val isRead: Boolean = false,
)

@Serializable
data class IssuePageDto(
    val id: String,
    val order: Int = 0,
    val imageUrl: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val section: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val kind: String = "PAGE",
)

/** `IssueDetail = IssueSummary & { editorLetter, pdfUrl, pages }` — flat on the wire. */
@Serializable
data class IssueDetailDto(
    val id: String,
    val number: Int = 0,
    val title: String = "",
    val coverUrl: String? = null,
    val accentColor: String = "",
    val publishedAt: String? = null,
    val pageCount: Int = 0,
    val gameCount: Int = 0,
    val lastPage: Int? = null,
    val isRead: Boolean = false,
    val editorLetter: String? = null,
    val pdfUrl: String? = null,
    val pages: List<IssuePageDto> = emptyList(),
)

@Serializable data class IssuesResponse(val issues: List<IssueSummaryDto> = emptyList())

@Serializable data class IssueResponse(val issue: IssueDetailDto)

@Serializable data class ReadRequest(val lastPage: Int)

@Serializable data class OkResponse(val ok: Boolean = true)
