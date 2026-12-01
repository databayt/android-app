package org.hogwarts.android.feature.assignments.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class AssignmentsFormatTest {
    // 2026-12-01 23:30 UTC is already 2 December, 01:30 in Khartoum (UTC+2).
    private val due = Instant.parse("2026-12-01T23:30:00.000Z")
    private val khartoum = ZoneId.of("Africa/Khartoum")

    @Test fun `due date prints on the school clock, not UTC`() {
        val text = formatDateTime(due, khartoum, Locale.ENGLISH)
        assertTrue(text, text.contains("Dec 2, 2026"))
        assertTrue(text, text.contains("1:30"))
    }

    @Test fun `arabic is Gregorian, never Hijri`() {
        val text = formatDateTime(due, khartoum, Locale("ar"))
        assertFalse(text, text.contains("1448") || text.contains("١٤٤٨"))
        assertTrue(text, text.contains("2026") || text.contains("٢٠٢٦"))
    }

    @Test fun `whole points drop the decimal`() {
        assertEquals("20", formatPoints(20.0))
        assertEquals("7.5", formatPoints(7.5))
    }
}
