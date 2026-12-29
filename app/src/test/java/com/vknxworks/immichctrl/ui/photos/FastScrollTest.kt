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

    private fun month(key: String, bucket: Int, loaded: Int = 0, grey: Int = 0): List<GridItem> =
        listOf<GridItem>(MonthHeader("m:$key", bucket, key)) +
            List(loaded) { AssetRow("r:$key:$it", bucket, 0, emptyList()) } + List(grey) { PlaceholderRow("p:$key:$it", bucket, 4) }

    @Test fun whatIsShownStaysWhenMonthsLoad() {
        val old = month("c", 0, grey = 9) + month("b", 1, grey = 9) + month("a", 2, grey = 9)
        // Half-way in the second month; the first one loads too, and both have three times as many rows then.
        val new = month("c", 0, loaded = 29) + month("b", 1, loaded = 29) + month("a", 2, grey = 9)
        val held = heldRow(old, new, 15)!!
        assertEquals(45, held)
        assertEquals("r:b:14", new[held].key)
        // The last grey row goes near the month's end, never into the next one.
        assertEquals(1, new[heldRow(old, new, 19)!!].bucket)
    }

    @Test fun aRowThatIsStillThereIsFollowed() {
        val old = month("c", 0, grey = 9) + month("b", 1, grey = 9)
        assertEquals(35, heldRow(old, month("c", 0, loaded = 29) + month("b", 1, grey = 9), 15))
        assertEquals(30, heldRow(old, month("c", 0, loaded = 29) + month("b", 1, grey = 9), 10))
        // Months of a year above it at once: further than the list looks by itself.
        val year = (0..11).flatMap { month("y$it", it, grey = 19) } + month("b", 12, grey = 9)
        val loaded = (0..11).flatMap { month("y$it", it, loaded = 59) } + month("b", 12, grey = 9)
        assertEquals(725, heldRow(year, loaded, 245))
        // Nothing moved; the header above the photos; a month that is gone; nothing at all.
        assertEquals(null, heldRow(old, month("c", 0, grey = 9) + month("b", 1, loaded = 29), 5))
        assertEquals(null, heldRow(old, old, -1))
        assertEquals(null, heldRow(old, month("c", 0, grey = 9), 15))
        assertEquals(null, heldRow(emptyList(), old, 0))
    }

    @Test fun aFlingIsOnlyStoppedWhereTheListWouldLoseItsPlace() {
        assertEquals(true, listFinds(585, 585))
        assertEquals(true, listFinds(585, 685))
        assertEquals(true, listFinds(585, 485))
        assertEquals(false, listFinds(585, 686))
        assertEquals(false, listFinds(585, 484))
    }
}
