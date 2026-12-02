package org.hogwarts.android.feature.podcast.domain.progress

/**
 * Decides when listening progress is worth a POST: every [intervalMs] while playing, at once on a
 * pause or a stop (`force`), and at once when another episode starts. The endpoint is an idempotent
 * upsert, so a repeat is harmless — this only keeps the radio from chattering.
 */
class ProgressThrottle(private val intervalMs: Long = DEFAULT_INTERVAL_MS) {
    private var lastEpisodeId: String? = null
    private var lastSentAtMs: Long = 0

    fun shouldSend(episodeId: String, nowMs: Long, force: Boolean = false): Boolean {
        val due = force || episodeId != lastEpisodeId || nowMs - lastSentAtMs >= intervalMs
        if (due) {
            lastEpisodeId = episodeId
            lastSentAtMs = nowMs
        }
        return due
    }

    companion object {
        const val DEFAULT_INTERVAL_MS = 10_000L
    }
}
