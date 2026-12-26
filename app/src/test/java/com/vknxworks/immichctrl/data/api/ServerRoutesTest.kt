package com.vknxworks.immichctrl.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every call in the app against every Immich version in src/test/resources/immich-routes: "METHOD /path/{id}" lines, all
 * routes of that version, made from open-api/immich-openapi-specs.json in Immich's repository. A next version needs only
 * its file here.
 */
class ServerRoutesTest {
    private val versions = File("src/test/resources/immich-routes").listFiles()!!
        .associate { it.name.removePrefix("routes-").removeSuffix(".txt") to it.readLines().filter(String::isNotBlank).toSet() }

    private data class Call(val method: String, val path: String, val file: String)

    /** What is asked for with a built address instead of [ImmichClient.raw]. */
    private val built = mapOf(
        "/assets" to "POST", "/sync/stream" to "POST", "/users/profile-image" to "POST", "/assets/{id}/thumbnail" to "GET",
        "/assets/{id}/original" to "GET", "/assets/{id}/video/playback" to "GET", "/people/{id}/thumbnail" to "GET",
        "/users/{id}/profile-image" to "GET", "/assets/{id}/video/stream/main.m3u8" to "GET", "/uploads" to "OPTIONS", "/uploads/{id}" to "PATCH",
    )

    /** Tried only after another route turned out to be missing. */
    private val instead = mapOf("POST /people/{id}/merge" to "POST /people/merge", "POST /people/merge" to "POST /people/{id}/merge")

    /** Only asked of a server from this version on: the app checks the version first. */
    private val since = mapOf(
        "POST /auth/exchange" to (4 to 0), "GET /passkeys" to (4 to 0),
        "PATCH /passkeys/{id}" to (4 to 0), "DELETE /passkeys/{id}" to (4 to 0),
        "POST /tags/assets/search" to (4 to 0), "GET /albums/{id}/map-markers" to (3 to 0),
        "GET /assets/{id}/video/stream/main.m3u8" to (3 to 0), "DELETE /assets/{id}/video/stream/{id}" to (3 to 0), "OPTIONS /uploads" to (4 to 0), "PATCH /uploads/{id}" to (4 to 0),
        "GET /cluster-groups/{id}/users" to (4 to 0), "GET /cluster-groups/{id}/requests" to (4 to 0), "GET /cluster-groups/requests" to (4 to 0),
        "PUT /cluster-groups/{id}/requests" to (4 to 0), "POST /cluster-groups/requests/{id}/accept" to (4 to 0), "DELETE /cluster-groups/requests/{id}" to (4 to 0),
        "POST /cluster-groups/{id}/leave" to (4 to 0), "POST /cluster-groups/{id}/regenerate-people" to (4 to 0),
        "PUT /people/users" to (4 to 0), "DELETE /people/users" to (4 to 0),
    )

    private fun askedOf(version: String, route: String): Boolean {
        val (major, minor) = since[route] ?: return true
        val (hasMajor, hasMinor) = majorMinor(version)!!
        return hasMajor > major || (hasMajor == major && hasMinor >= minor)
    }

    private val calls: Set<Call> = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
        val src = f.readText()
        fun path(s: String) = s.replace(Regex("""\$\{[^}]*\}|\$\w+"""), "{id}")
        Regex("""\b(?:send|sendUnit|call|raw)(?:<[^(]*>)?\(\s*(?:"([A-Z]+)"|(UPDATE)),\s*"(/[^"]*)"""").findAll(src)
            .map { Call(it.groupValues[1] + it.groupValues[2], path(it.groupValues[3]), f.name) } +
            Regex("""\bget(?:<[^(]*>)?\(\s*"(/[^"]*)"""").findAll(src).map { Call("GET", path(it.groupValues[1]), f.name) } +
            Regex("""\burl\(\s*"(/[^"]*)"""").findAll(src).map { Call(built[path(it.groupValues[1])] ?: "?", path(it.groupValues[1]), f.name) }
    }.toSet()

    @Test fun everyCallExistsInEveryVersion() {
        assertTrue("only ${calls.size} calls found", calls.size > 110)
        assertTrue("${versions.keys}", versions.keys.map { majorVersion(it) }.containsAll((2..NEWEST_MAJOR).toList()))
        val missing = versions.flatMap { (version, routes) ->
            calls.map { c -> (if (c.method == UPDATE) updateMethod(majorVersion(version)!!) else c.method) + " " + c.path to c.file }
                .filter { (route, _) -> askedOf(version, route) && route !in routes && instead[route] !in routes }
                .map { (route, file) -> "$version: $route ($file)" }
        }
        assertEquals(emptyList<String>(), missing)
    }

    /** The server's settings are asked for in the way of each version, and in 4 not in the way that is to go. */
    @Test fun theSettingsAreThereInEveryVersion() {
        for ((version, routes) in versions) for (signedIn in listOf(true, false)) {
            val asked = ArrayList<String>()
            kotlinx.coroutines.runBlocking {
                serverSettings(majorVersion(version), signedIn) { path ->
                    asked += path
                    if ("GET $path" !in routes) throw ApiException("", 404, noSuchRoute = true)
                    ServerSettingsTest.sample(path)
                }
            }
            val want = if (majorVersion(version)!! >= 4) listOf(if (signedIn) "/config" else "/public/config") else listOf("/server/features", "/server/config")
            assertEquals("$version $signedIn", want, asked)
        }
    }

    /** A route is marked UPDATE exactly when its PUT is gone in the newest version. */
    @Test fun onlyTheMovedRoutesChangeTheirMethod() {
        val newest = versions.filterKeys { majorVersion(it) == NEWEST_MAJOR }.values.flatten().toSet()
        val updates = calls.filter { it.method == UPDATE }.map { it.path }.toSet()
        assertEquals(setOf("/assets", "/assets/{id}", "/people/{id}", "/stacks/{id}", "/tags/{id}", "/memories/{id}", "/users/me", "/api-keys/{id}"), updates)
        updates.forEach { assertTrue(it, "PUT $it" !in newest && "PATCH $it" in newest) }
        calls.filter { it.method == "PUT" }.forEach { assertTrue(it.path, "PUT ${it.path}" in newest) }
    }

    @Test fun aNewerOrUnknownVersionIsSpokenToLikeTheNewestOne() {
        assertEquals(listOf("PUT", "PUT", "PATCH", "PATCH", "PATCH"), listOf(2, 3, 4, 5, 12).map { updateMethod(it) })
        assertEquals("PATCH", updateMethod(majorVersion(null) ?: NEWEST_MAJOR))
    }

    /** "me" is no user id any more in Immich 4. */
    @Test fun leavingAnAlbumSendsYourOwnId() {
        assertTrue(File("src/main/java/com/vknxworks/immichctrl/ui/library/AlbumScreen.kt").readText().contains("removeAlbumUser(a.id, me.userId)"))
        File("src/main/java").walkTopDown().filter { it.extension == "kt" }.forEach { f ->
            assertTrue(f.name, !Regex("""removeAlbumUser\([^)]*"me"""").containsMatchIn(f.readText()))
        }
    }
}
