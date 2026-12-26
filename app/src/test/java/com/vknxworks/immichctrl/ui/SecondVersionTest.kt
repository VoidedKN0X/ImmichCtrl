package com.vknxworks.immichctrl.ui

import com.vknxworks.immichctrl.data.api.AssetDto
import com.vknxworks.immichctrl.data.api.ContributorDto
import com.vknxworks.immichctrl.data.api.SearchPage
import com.vknxworks.immichctrl.data.api.SearchPlace
import com.vknxworks.immichctrl.data.backup.sameBeforeEdit
import com.vknxworks.immichctrl.data.timeline.PagedSource
import com.vknxworks.immichctrl.ui.library.contributions
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondVersionTest {
    @Test fun whoAddedHowMany() {
        val counts = listOf(ContributorDto("a", 3), ContributorDto("me", 12), ContributorDto("gone1", 2), ContributorDto("gone2", 4), ContributorDto("b", 0))
        assertEquals(listOf("You" to 12, "Alex" to 3, "left" to 6), contributions(counts, mapOf("a" to "Alex", "me" to "Test", "b" to "Sam"), "me", "You", "left"))
        assertEquals(emptyList<Pair<String, Int>>(), contributions(emptyList(), mapOf("a" to "Alex"), "me", "You", "left"))
    }

    @Test fun onlyTheSamePhotoIsStackedOn() {
        val taken = java.time.Instant.parse("2026-12-20T10:00:00Z").toEpochMilli()
        fun old(trashed: Boolean = false, visibility: String = "timeline") =
            AssetDto("x", originalFileName = "IMG_1.jpg", fileCreatedAt = "2026-12-20T10:00:00.000Z", localDateTime = "2026-12-20T10:00:00.000Z", isTrashed = trashed, visibility = visibility)
        assertTrue(sameBeforeEdit(old(), "IMG_1.jpg", taken))
        assertTrue("the server reads the time zone from the photo", sameBeforeEdit(old(), "IMG_1.jpg", taken + 7_200_000))
        assertFalse("another photo under the same number", sameBeforeEdit(old(), "IMG_2.jpg", taken))
        assertFalse(sameBeforeEdit(old(), "IMG_1.jpg", taken + 3 * 86_400_000L))
        assertFalse(sameBeforeEdit(old(trashed = true), "IMG_1.jpg", taken))
        assertFalse(sameBeforeEdit(old(visibility = "locked"), "IMG_1.jpg", taken))
    }

    @Test fun aFailedPageSaysSoAndCanBeAskedAgain() {
        var broken = true
        var asked = 0
        val s = PagedSource("t", CoroutineScope(Dispatchers.Unconfined)) { place ->
            asked++
            when {
                place == null -> SearchPage(listOf(AssetDto("1")), SearchPlace.Page(2))
                broken -> throw IOException("made up")
                else -> SearchPage(listOf(AssetDto("2")), null)
            }
        }
        assertTrue(s.canLoadMore)
        s.loadMore()
        assertNotNull(s.moreFailed); assertFalse("not again by itself", s.canLoadMore)
        assertEquals(2, asked)
        broken = false
        s.retryMore()
        assertNull(s.moreFailed); assertFalse(s.canLoadMore)
        assertEquals(listOf("1", "2"), s.buckets.first().assets.orEmpty().map { it.id })
    }
}
