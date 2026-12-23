package com.vknxworks.immichctrl.ui.photos

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastScrollTest {
    private fun hit(x: Float, y: Float) = onHandle(Offset(x, y), width = 1000, thumbTop = 300f, thumbPx = 100f, reachX = 80f, reachY = 20f)

    @Test fun onlyTheHandleItselfIsTaken() {
        assertTrue(hit(995f, 350f))
        assertTrue(hit(930f, 285f))
        // The last column beside, above and below the handle belongs to the photos.
        assertFalse(hit(900f, 350f))
        assertFalse(hit(995f, 200f))
        assertFalse(hit(995f, 500f))
    }

    @Test fun theHandleCoversTheWholeGridAndNoMore() {
        assertEquals(0f, handleFraction(-50f, 1100, 100f), 0f)
        assertEquals(0.5f, handleFraction(500f, 1100, 100f), 0.001f)
        assertEquals(1f, handleFraction(5000f, 1100, 100f), 0f)
        assertEquals(1f, handleFraction(5f, 0, 100f), 0f)
    }
}
