package org.hogwarts.android.feature.magazine.domain

import org.hogwarts.android.feature.magazine.domain.model.IssuePage
import org.hogwarts.android.feature.magazine.domain.model.PageKind
import org.hogwarts.android.feature.magazine.domain.pages.IssueStats
import org.hogwarts.android.feature.magazine.domain.pages.MagazinePages
import org.junit.Assert.assertEquals
import org.junit.Test

class MagazinePagesTest {

    @Test
    fun `web pages are 1-based, indexes are 0-based`() {
        assertEquals(1, MagazinePages.toWebPage(0))
        assertEquals(8, MagazinePages.toWebPage(7))
        assertEquals(0, MagazinePages.fromWebPage(1, 8))
        assertEquals(7, MagazinePages.fromWebPage(8, 8))
    }

    @Test
    fun `out-of-range pages are clamped`() {
        assertEquals(0, MagazinePages.clamp(-5, 8))
        assertEquals(7, MagazinePages.clamp(99, 8))
        assertEquals(0, MagazinePages.fromWebPage(0, 8))
        assertEquals(7, MagazinePages.fromWebPage(40, 8))
        assertEquals("an empty issue has no page but index 0 is safe", 0, MagazinePages.clamp(3, 0))
    }

    @Test
    fun `the reader starts at the requested page, else lastPage, else the first`() {
        assertEquals(4, MagazinePages.startPage(4, lastPage = 2, pageCount = 8))
        assertEquals(2, MagazinePages.startPage(MagazinePages.RESUME, lastPage = 2, pageCount = 8))
        assertEquals(0, MagazinePages.startPage(MagazinePages.RESUME, lastPage = null, pageCount = 8))
        assertEquals("a lastPage past the end after pages were removed", 7, MagazinePages.startPage(MagazinePages.RESUME, lastPage = 30, pageCount = 8))
        assertEquals(7, MagazinePages.startPage(12, lastPage = null, pageCount = 8))
        assertEquals(0, MagazinePages.startPage(0, lastPage = 5, pageCount = 8))
    }

    private fun page(order: Int, kind: PageKind = PageKind.PAGE, section: String? = null) = IssuePage(
        id = "p$order", order = order, imageUrl = null, width = null, height = null,
        section = section, title = null, summary = null, kind = kind,
    )

    @Test
    fun `stats count pages, games and distinct non-blank sections`() {
        val pages = listOf(
            page(0, section = "Cover"),
            page(1, PageKind.GAME, "Garden"),
            page(2, PageKind.GAME, " Garden "),
            page(3, section = "  "),
            page(4, section = null),
        )
        assertEquals(IssueStats(pageCount = 5, gameCount = 2, sectionCount = 2), MagazinePages.stats(pages))
        assertEquals(IssueStats(0, 0, 0), MagazinePages.stats(emptyList()))
    }
}
