package org.hogwarts.android.feature.magazine.domain.model

import java.time.Instant

enum class PageKind { PAGE, GAME }

/** One issue on the shelf. [lastPage] is a 0-based index (the same base as [IssuePage.order]). */
data class IssueSummary(
    val id: String,
    val number: Int,
    val title: String,
    /** A signed URL, new on every response: key images by [id], never by this. */
    val coverUrl: String?,
    /** `#rrggbb`: the tint of headers and tiles. */
    val accentColor: String,
    val publishedAt: Instant?,
    val pageCount: Int,
    val gameCount: Int,
    val lastPage: Int?,
    val isRead: Boolean,
)

data class IssuePage(
    val id: String,
    /** 0-based; pages come sorted by it. */
    val order: Int,
    /** A signed URL, new on every response: key images by [id], never by this. */
    val imageUrl: String?,
    val width: Int?,
    val height: Int?,
    val section: String?,
    val title: String?,
    val summary: String?,
    val kind: PageKind,
)

data class IssueDetail(
    val issue: IssueSummary,
    val editorLetter: String?,
    val pdfUrl: String?,
    val pages: List<IssuePage>,
)

sealed interface MagazineResult<out T> {
    data class Ok<T>(val value: T) : MagazineResult<T>
    data object NotFound : MagazineResult<Nothing>
    data class Failed(val message: String?) : MagazineResult<Nothing>
}
