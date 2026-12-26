package com.vknxworks.immichctrl.data.api

import kotlinx.serialization.json.JsonObject

/** Where the next page of a search starts: a page number (up to Immich 3.1, and smart search), or the place the server gave. */
sealed interface SearchPlace {
    data class Page(val number: Int) : SearchPlace
    data class After(val cursor: String) : SearchPlace
}

class SearchPage(val items: List<AssetDto>, val next: SearchPlace?)

/** "v3.2.4" -> (3, 2); null when it can't be read. */
internal fun majorMinor(version: String?): Pair<Int, Int>? {
    val parts = version?.trim()?.removePrefix("v")?.split('.', '-') ?: return null
    return (parts.getOrNull(0)?.toIntOrNull() ?: return null) to (parts.getOrNull(1)?.toIntOrNull() ?: return null)
}

/** False when the version isn't known. */
internal fun isAtLeast(version: String?, major: Int, minor: Int): Boolean {
    val (hasMajor, hasMinor) = majorMinor(version) ?: return false
    return hasMajor > major || (hasMajor == major && hasMinor >= minor)
}

/**
 * Whether the server searches with "filter" and "cursor" (Immich 3.2 and newer). An older one leaves out a field it
 * doesn't know and would answer with every photo, so an unknown version counts as an older one.
 */
internal fun searchesWithCursor(version: String?): Boolean {
    return isAtLeast(version, 3, 2)
}

/**
 * The search fields of Immich 2 and 3 in the form that goes with a cursor; a request can't hold both. What the old
 * form did by itself has to be asked for here: photos in the trash come along unless "trashedAt" leaves them out. And
 * without "visibility" the locked folder's photos do while it is open, and the video parts of live photos always.
 */
internal fun newSearchForm(fields: Map<String, Any?>): Map<String, Any?> {
    val filter = LinkedHashMap<String, Any?>()
    val taken = LinkedHashMap<String, Any?>()
    val created = LinkedHashMap<String, Any?>()
    var order = "desc"
    for ((k, v) in fields) if (v != null) when (k) {
        "personIds", "tagIds" -> filter[k] = mapOf("all" to v)
        "country", "state", "city", "make", "model", "lensModel", "type", "visibility", "isFavorite", "rating" -> filter[k] = mapOf("eq" to v)
        "description", "originalFileName" -> filter[k] = mapOf("like" to v)
        "ocr" -> filter[k] = mapOf("matches" to v)
        "isNotInAlbum" -> filter["hasAlbums"] = mapOf("eq" to (v != true))
        "takenAfter" -> taken["gte"] = v
        "takenBefore" -> taken["lte"] = v
        "createdAfter" -> created["gte"] = v
        "order" -> order = v.toString()
        // A field left out silently would show photos that weren't asked for.
        else -> throw IllegalArgumentException("search field $k")
    }
    if (taken.isNotEmpty()) filter["takenAt"] = taken
    if (created.isNotEmpty()) filter["createdAt"] = created
    filter["trashedAt"] = mapOf("eq" to Null)
    if ("visibility" !in filter) filter["visibility"] = mapOf("in" to listOf("timeline", "archive"))
    return mapOf("filter" to filter, "orderBy" to mapOf("field" to "fileCreatedAt", "direction" to order))
}

/** The body of one page of a metadata search. */
internal fun searchBody(fields: Map<String, Any?>, place: SearchPlace?, size: Int, withCursor: Boolean): JsonObject = when {
    place is SearchPlace.Page -> obj("page" to place.number, "size" to size, "withExif" to true, *fields.toList().toTypedArray())
    withCursor || place is SearchPlace.After -> obj(
        "size" to size, "withExif" to true, "cursor" to (place as? SearchPlace.After)?.cursor, *newSearchForm(fields).toList().toTypedArray(),
    )
    else -> obj("page" to 1, "size" to size, "withExif" to true, *fields.toList().toTypedArray())
}

/** What follows [asked]; null at the end. */
internal fun nextPlace(answer: SearchAssetsDto, asked: SearchPlace?): SearchPlace? = when {
    !answer.nextCursor.isNullOrEmpty() -> SearchPlace.After(answer.nextCursor)
    asked is SearchPlace.After -> null
    answer.nextPage != null -> SearchPlace.Page(answer.nextPage.toIntOrNull() ?: (((asked as? SearchPlace.Page)?.number ?: 1) + 1))
    else -> null
}

/**
 * [ask]'s page without the locked folder's photos and the video parts of live photos, when [fields] don't say which are
 * meant: the old form can't ask for "timeline and archive". A page with nothing else on it isn't the end: the next one is asked.
 */
private suspend fun shownOnly(fields: Map<String, Any?>, place: SearchPlace?, ask: suspend (SearchPlace?) -> SearchPage): SearchPage {
    var page = ask(place)
    if (fields["visibility"] != null) return page
    while (true) {
        val shown = page.items.filter { it.visibility != "locked" && it.visibility != "hidden" }
        val next = page.next
        if (shown.isNotEmpty() || page.items.isEmpty() || next == null) return SearchPage(shown, next)
        page = ask(next)
    }
}

/** One page of photos found by what is known about them. [place] null: the first page. */
suspend fun ImmichClient.searchPage(fields: Map<String, Any?>, place: SearchPlace?, size: Int = 200): SearchPage = shownOnly(fields, place) { at ->
    val answer: SearchResponseDto = send("POST", "/search/metadata", searchBody(fields, at, size, searchesWithCursor(version)))
    SearchPage(answer.assets.items, nextPlace(answer.assets, at))
}

/**
 * One page of photos that look like [query], or like the photo [likeAsset]. By page number in every version: the cursor
 * that Immich 4 has here too passes over photos that match exactly as well as the last one of a page, such as copies.
 */
suspend fun ImmichClient.smartPage(
    query: String?, likeAsset: String?, fields: Map<String, Any?>, place: SearchPlace?, size: Int = 100,
): SearchPage = shownOnly(fields, place) { at ->
    val number = (at as? SearchPlace.Page)?.number ?: 1
    val answer: SearchResponseDto = send(
        "POST", "/search/smart",
        obj("query" to query, "queryAssetId" to likeAsset, "page" to number, "size" to size, *fields.toList().toTypedArray()),
    )
    SearchPage(answer.assets.items, nextPlace(answer.assets, SearchPlace.Page(number)))
}
