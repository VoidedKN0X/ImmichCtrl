package com.vknxworks.immichctrl.ui.photos

import androidx.compose.ui.geometry.Offset
import com.vknxworks.immichctrl.data.api.TimelineQuery
import com.vknxworks.immichctrl.data.timeline.showsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    @Test fun aTimelineThatStartsAnewStandsAtItsMonth() {
        val was = month("2026-01-01", 0, loaded = 59) + month("2025-12-01", 1, loaded = 59) + month("2025-10-01", 2, loaded = 59)
        val place = placeOf(7, was, 90)!!
        assertEquals(GridPlace(7, "2025-12", 0.5f), place)
        // All months grey, as when the app was ended, and with a new month on top.
        val grey = month("2026-02-01", 0, grey = 19) + month("2026-01-01", 1, grey = 19) + month("2025-12-01", 2, grey = 19) + month("2025-10-01", 3, grey = 19)
        assertEquals(50, placeRow(grey, place))
        // Loaded again: the very row, from the server ("...T00:00:00.000Z") or the copy, and the other way round.
        assertEquals(90, placeRow(was, place))
        val turned = month("2025-10-01", 0, grey = 19) + month("2025-12-01T00:00:00.000Z", 1, loaded = 59)
        assertEquals(50, placeRow(turned, place))
        // Every row finds itself again, the last one too.
        was.indices.forEach { assertEquals(it, placeRow(was, placeOf(7, was, it)!!)) }
    }

    @Test fun aMonthThatIsGoneGivesTheNearestOlderOne() {
        val place = GridPlace(7, "2025-11", 0.9f)
        assertEquals(40, placeRow(month("2026-01-01", 0, grey = 19) + month("2025-12-01", 1, grey = 19) + month("2025-10-01", 2, grey = 19) + month("2025-01-01", 3, grey = 9), place))
        assertEquals(10, placeRow(month("2025-01-01", 0, grey = 9) + month("2025-10-01", 1, grey = 19) + month("2025-12-01", 2, grey = 19), place))
        assertEquals(null, placeRow(month("2026-01-01", 0, grey = 19), place))
        assertEquals(null, placeRow(emptyList(), place))
        // Above the first month, and a list without months.
        assertEquals(null, placeOf(7, month("2026-01-01", 0, grey = 19), -1))
        assertEquals(null, placeOf(7, List(5) { AssetRow("r:$it", 0, 0, emptyList()) }, 3))
    }

    @Test fun whatATimelineShowsIsTheSameNumberInEveryProcess() {
        val query = TimelineQuery(albumId = "7", order = "asc")
        val mine = showsOf("https://photos.example.org|alice", "album:7", query)
        assertEquals(2085823321, mine)
        assertNotEquals(mine, showsOf("https://photos.example.org|bob", "album:7", query))
        assertNotEquals(mine, showsOf("https://other.example.org|alice", "album:7", query))
        assertNotEquals(mine, showsOf("https://photos.example.org|alice", "album:7", query.copy(order = "desc")))
    }
}
