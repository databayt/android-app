package org.hogwarts.android.feature.podcast.domain

import org.hogwarts.android.feature.podcast.domain.progress.ProgressThrottle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressThrottleTest {

    @Test
    fun `sends the first call, then at most once every 10 seconds`() {
        val throttle = ProgressThrottle()
        assertTrue(throttle.shouldSend("ep", 0))
        assertFalse(throttle.shouldSend("ep", 3_000))
        assertFalse(throttle.shouldSend("ep", 9_999))
        assertTrue(throttle.shouldSend("ep", 10_000))
        assertFalse(throttle.shouldSend("ep", 12_000))
        assertTrue(throttle.shouldSend("ep", 20_000))
    }

    @Test
    fun `a pause or stop forces a send and restarts the window`() {
        val throttle = ProgressThrottle()
        assertTrue(throttle.shouldSend("ep", 0))
        assertTrue(throttle.shouldSend("ep", 1_000, force = true))
        assertFalse(throttle.shouldSend("ep", 10_500))
        assertTrue(throttle.shouldSend("ep", 11_000))
    }

    @Test
    fun `another episode is sent at once`() {
        val throttle = ProgressThrottle()
        assertTrue(throttle.shouldSend("a", 0))
        assertTrue(throttle.shouldSend("b", 100))
        assertFalse(throttle.shouldSend("b", 200))
    }
}
