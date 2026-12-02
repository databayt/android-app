package org.hogwarts.android.feature.podcast.ui

import android.content.res.Resources
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PodcastFormatTest {

    private val now = Instant.parse("2026-12-02T12:00:00Z")
    private fun resources(): Resources = org.robolectric.RuntimeEnvironment.getApplication().resources

    private fun days(n: Long) = PodcastFormat.relativeTime(resources(), now.minus(Duration.ofDays(n)), now)

    @Test
    @Config(qualifiers = "ar")
    fun `arabic day plurals - one, two, few, many`() {
        assertEquals("منذ يوم", days(1))
        assertEquals("منذ يومين", days(2))
        assertEquals("منذ ٣ أيام", days(3))
        assertEquals("منذ ١١ يومًا", days(11))
    }

    @Test
    @Config(qualifiers = "ar")
    fun `arabic hours and minutes use the same forms`() {
        assertEquals("منذ ساعتين", PodcastFormat.relativeTime(resources(), now.minus(Duration.ofHours(2)), now))
        assertEquals("منذ ٥ دقائق", PodcastFormat.relativeTime(resources(), now.minus(Duration.ofMinutes(5)), now))
        assertEquals("الآن", PodcastFormat.relativeTime(resources(), now.minus(Duration.ofSeconds(20)), now))
    }

    @Test
    @Config(qualifiers = "en")
    fun `english stays simple`() {
        assertEquals("1 day ago", days(1))
        assertEquals("3 days ago", days(3))
        assertEquals("11 days ago", days(11))
        assertEquals("22h ago", PodcastFormat.relativeTime(resources(), now.minus(Duration.ofHours(22)), now))
    }

    @Test
    fun `clock and duration`() {
        assertEquals("12:05", PodcastFormat.clock(725))
        assertEquals("1:02:03", PodcastFormat.clock(3723))
    }
}
