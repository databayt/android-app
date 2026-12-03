package org.hogwarts.android.feature.magazine.ui

import androidx.compose.ui.geometry.Offset
import org.hogwarts.android.feature.magazine.ui.reader.ZoomMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MagazineFormatTest {

    @Test
    fun `web url is built like the podcast one with the magazine path`() {
        assertEquals("https://alibda.balqalam.com/ar/magazine/iss_12", MagazineFormat.webUrl("alibda", "ar", "iss_12"))
        assertEquals("https://balqalam.com/en/magazine/iss_12", MagazineFormat.webUrl("", "en", "iss_12"))
    }

    @Test
    fun `zoom is clamped and the pan stays inside the content`() {
        val w = 1000f
        val h = 2000f
        assertEquals(Offset.Zero, ZoomMath.clampOffset(Offset(300f, 300f), 1f, w, h))
        assertEquals(Offset(500f, -1000f), ZoomMath.clampOffset(Offset(9999f, -9999f), 2f, w, h))
        val (scale, offset) = ZoomMath.transform(Offset.Zero, 1f, 100f, Offset(500f, 1000f), Offset.Zero, w, h)
        assertEquals(ZoomMath.MAX_SCALE, scale, 0f)
        assertEquals("zooming about the centre does not move the content", Offset.Zero, offset)
        val (back, o2) = ZoomMath.transform(Offset(100f, 100f), 2f, 0.01f, Offset(500f, 1000f), Offset.Zero, w, h)
        assertEquals(ZoomMath.MIN_SCALE, back, 0f)
        assertTrue(o2 == Offset.Zero)
    }
}
