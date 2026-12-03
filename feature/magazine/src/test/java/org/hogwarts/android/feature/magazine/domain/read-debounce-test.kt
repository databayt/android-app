package org.hogwarts.android.feature.magazine.domain

import org.hogwarts.android.feature.magazine.domain.progress.ReadDebounce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadDebounceTest {

    @Test
    fun `a page is due only after the quiet window`() {
        val d = ReadDebounce()
        d.onPageChanged(0, nowMs = 0)
        assertNull(d.due(1_499))
        assertEquals(0, d.due(1_500))
        assertNull("sent once", d.due(9_000))
    }

    @Test
    fun `a fast swipe restarts the window and only the last page is sent`() {
        val d = ReadDebounce()
        d.onPageChanged(1, 0)
        d.onPageChanged(2, 1_000)
        d.onPageChanged(3, 2_000)
        assertNull(d.due(3_000))
        assertEquals(3, d.due(3_500))
    }

    @Test
    fun `landing again on the same page does not restart the window`() {
        val d = ReadDebounce()
        d.onPageChanged(4, 0)
        d.onPageChanged(4, 1_000)
        assertEquals(4, d.due(1_500))
    }

    @Test
    fun `flush sends the pending page at once, once`() {
        val d = ReadDebounce()
        assertNull(d.flush())
        d.onPageChanged(5, 0)
        assertEquals(5, d.flush())
        assertNull(d.flush())
        assertNull(d.due(10_000))
    }

    @Test
    fun `flush after a due send has nothing left`() {
        val d = ReadDebounce()
        d.onPageChanged(2, 0)
        assertEquals(2, d.due(2_000))
        assertNull(d.flush())
        d.onPageChanged(3, 2_100)
        assertEquals(3, d.flush())
    }

    @Test
    fun `a failed send is owed again`() {
        val d = ReadDebounce()
        d.onPageChanged(2, 0)
        assertEquals(2, d.due(2_000))
        d.markFailed(2)
        assertEquals(2, d.flush())
    }
}
