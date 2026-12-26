package com.vknxworks.immichctrl.data.api

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFormTest {
    private val fields = mapOf(
        "personIds" to listOf("p"), "city" to "Testville", "takenAfter" to "a", "takenBefore" to "b", "isNotInAlbum" to true,
        "isFavorite" to true, "visibility" to "timeline", "order" to "asc", "originalFileName" to "img", "ocr" to "word", "rating" to 4, "tagIds" to listOf("t"),
    )

    @Test fun onlyAKnownVersionFrom32OnGetsTheNewForm() {
        for (v in listOf("v3.2.0", "3.2.0-rc.1", "v3.4.3", "v4.0.1", "v5.0.0")) assertTrue(v, searchesWithCursor(v))
        for (v in listOf(null, "", "v2.7.5", "v3.1.0", "v3.0.3", "unknown", "4")) assertFalse("$v", searchesWithCursor(v))
    }

    @Test fun olderServersGetTheOldFields() {
        val b = searchBody(fields, null, 100, withCursor = false)
        assertEquals("1", b["page"].toString())
        assertEquals("\"Testville\"", b["city"].toString())
        for (k in listOf("filter", "orderBy", "cursor")) assertFalse(k, k in b)
    }

    /** The server refuses a request that has fields of both forms. */
    @Test fun theNewFormHasNoOldFields() {
        val first = searchBody(fields, null, 100, withCursor = true)
        assertEquals(setOf("size", "withExif", "filter", "orderBy"), first.keys)
        val second = searchBody(fields, SearchPlace.After("abc"), 100, withCursor = true)
        assertEquals(setOf("size", "withExif", "filter", "orderBy", "cursor"), second.keys)
        assertEquals(first["filter"], second["filter"])
        assertEquals(
            Json.parseToJsonElement(
                """{"personIds":{"all":["p"]},"city":{"eq":"Testville"},"hasAlbums":{"eq":false},"isFavorite":{"eq":true},"visibility":{"eq":"timeline"},
                "originalFileName":{"like":"img"},"ocr":{"matches":"word"},"rating":{"eq":4},"tagIds":{"all":["t"]},"takenAt":{"gte":"a","lte":"b"},"trashedAt":{"eq":null}}""",
            ),
            first["filter"],
        )
        assertEquals("""{"field":"fileCreatedAt","direction":"asc"}""", first["orderBy"].toString())
    }

    @Test fun trashLockedAndHiddenStayOutAndAnUnknownFieldIsNeverDropped() {
        assertEquals("""{"trashedAt":{"eq":null},"visibility":{"in":["timeline","archive"]}}""", searchBody(emptyMap(), null, 10, true)["filter"].toString())
        assertThrows(IllegalArgumentException::class.java) { newSearchForm(mapOf("somethingNew" to 1)) }
    }

    @Test fun aSearchEndsWhereTheServerSaysSo() {
        assertEquals(SearchPlace.After("c"), nextPlace(SearchAssetsDto(nextCursor = "c"), null))
        assertEquals(SearchPlace.Page(3), nextPlace(SearchAssetsDto(nextPage = "3"), SearchPlace.Page(2)))
        assertNull(nextPlace(SearchAssetsDto(), SearchPlace.After("c")))
        assertNull(nextPlace(SearchAssetsDto(), SearchPlace.Page(2)))
    }

    /** The server was updated between two pages: the search goes on the way it began. */
    @Test fun aSearchDoesNotChangeItsFormHalfway() {
        assertTrue("page" in searchBody(fields, SearchPlace.Page(2), 100, withCursor = true))
        assertTrue("cursor" in searchBody(fields, SearchPlace.After("c"), 100, withCursor = false))
    }
}
