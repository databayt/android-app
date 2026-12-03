package org.hogwarts.android.feature.magazine.domain.pages

import org.hogwarts.android.feature.magazine.domain.model.IssuePage
import org.hogwarts.android.feature.magazine.domain.model.PageKind

/** The three tiles of the issue home: pages, games, distinct sections. */
data class IssueStats(val pageCount: Int, val gameCount: Int, val sectionCount: Int)

/**
 * Page numbering in one place. The wire and the pager are **0-based** (`lastPage`, `IssuePage.order`);
 * the web URL `/<lang>/magazine/<issueId>/<n>` is **1-based**. Mirrors `magazine/pages.ts`.
 */
object MagazinePages {

    /** "Open where the reader left off": the reader's route default. */
    const val RESUME = -1

    fun clamp(page: Int, pageCount: Int): Int = if (pageCount <= 0) 0 else page.coerceIn(0, pageCount - 1)

    /** The web `<n>` (1-based) to a 0-based index; a bad number is the first page. */
    fun fromWebPage(webPage: Int, pageCount: Int): Int = clamp(webPage - 1, pageCount)

    /** A 0-based index to the web `<n>`. */
    fun toWebPage(index: Int): Int = index + 1

    /**
     * Where the reader opens: the requested page, or (for [RESUME]) the saved `lastPage`, or the
     * first page for an issue never opened. Always inside `0 until pageCount`.
     */
    fun startPage(requested: Int, lastPage: Int?, pageCount: Int): Int =
        clamp(if (requested >= 0) requested else lastPage ?: 0, pageCount)

    fun stats(pages: List<IssuePage>): IssueStats = IssueStats(
        pageCount = pages.size,
        gameCount = pages.count { it.kind == PageKind.GAME },
        sectionCount = pages.mapNotNull { it.section?.trim()?.takeIf(String::isNotEmpty) }.toSet().size,
    )
}
