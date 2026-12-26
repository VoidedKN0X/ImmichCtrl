package com.vknxworks.immichctrl.ui

import com.vknxworks.immichctrl.data.api.AlbumDto
import com.vknxworks.immichctrl.data.api.AssetDto
import com.vknxworks.immichctrl.data.api.isAtLeast
import com.vknxworks.immichctrl.data.api.newSearchForm
import com.vknxworks.immichctrl.ui.library.pinnedFirst
import com.vknxworks.immichctrl.ui.photos.changedBy
import com.vknxworks.immichctrl.ui.search.SearchFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumsAndUndoTest {
    @Test fun pinnedAlbumsComeFirstAndKeepTheirOrder() {
        val list = listOf(AlbumDto("a"), AlbumDto("b", isPinned = true), AlbumDto("c", isPinned = false), AlbumDto("d", isPinned = true))
        assertEquals(listOf("b", "d", "a", "c"), pinnedFirst(list).map { it.id })
        val older = listOf(AlbumDto("x"), AlbumDto("y"))
        assertEquals(older, pinnedFirst(older))
    }

    @Test fun undoLeavesWhatWasArchivedBeforeAlone() {
        val photos = listOf("new" to "timeline", "old" to "archive", "notMine" to "timeline").map { (id, v) -> AssetDto(id, visibility = v).toAsset() }
        assertEquals(mapOf("timeline" to listOf("new")), changedBy(photos, setOf("new", "old"), "archive"))
        assertEquals(emptyMap<String, List<String>>(), changedBy(photos, setOf("old"), "archive"))
    }

    @Test fun theNewFiltersGoIntoBothForms() {
        val f = SearchFilters(lens = "RF 50mm", tags = mapOf("t1" to "Holiday", "t2" to "Beach"), rating = 4)
        assertEquals(3, f.active)
        val old = f.params(smart = false)
        assertEquals("RF 50mm", old["lensModel"]); assertEquals(listOf("t1", "t2"), old["tagIds"]); assertEquals(4, old["rating"])
        @Suppress("UNCHECKED_CAST") val filter = newSearchForm(old)["filter"] as Map<String, Any?>
        assertEquals(mapOf("eq" to "RF 50mm"), filter["lensModel"])
        assertEquals(mapOf("all" to listOf("t1", "t2")), filter["tagIds"])
        assertEquals(mapOf("eq" to 4), filter["rating"])
    }

    @Test fun anUnknownVersionIsNeverNewEnough() {
        assertTrue(isAtLeast("v3.2.0", 3, 2)); assertTrue(isAtLeast("4.0.1", 3, 2))
        for (v in listOf(null, "", "main", "v3.1.9", "v2.7.5")) assertFalse("$v", isAtLeast(v, 3, 2))
    }
}
