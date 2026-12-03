package org.hogwarts.android.feature.magazine.domain.progress

/**
 * Decides when the reading position is worth a POST: [debounceMs] after the reader stopped on a
 * page ([due]), and at once when the reader is left ([flush]). The endpoint is an idempotent
 * upsert, so a repeat is harmless; this only keeps a fast swipe from chattering. Pure: the caller
 * owns the clock and the timer.
 */
class ReadDebounce(private val debounceMs: Long = DEFAULT_DEBOUNCE_MS) {
    private var pending: Int? = null
    private var changedAtMs: Long = 0
    private var lastSent: Int? = null

    /** The reader landed on [page] (0-based) at [nowMs]; restarts the quiet window. */
    fun onPageChanged(page: Int, nowMs: Long) {
        if (page == pending) return
        pending = page
        changedAtMs = nowMs
    }

    /** The page to send now, or null (nothing new, or the window has not elapsed). Marks it sent. */
    fun due(nowMs: Long): Int? {
        val page = pending ?: return null
        if (page == lastSent || nowMs - changedAtMs < debounceMs) return null
        lastSent = page
        return page
    }

    /** Leaving the reader: whatever was not sent yet, at once. */
    fun flush(): Int? {
        val page = pending ?: return null
        if (page == lastSent) return null
        lastSent = page
        return page
    }

    /** A send failed: the page is owed again. */
    fun markFailed(page: Int) {
        if (lastSent == page) lastSent = null
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 1_500L
    }
}
