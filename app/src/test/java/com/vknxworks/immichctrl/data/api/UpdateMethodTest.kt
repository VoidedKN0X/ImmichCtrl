package com.vknxworks.immichctrl.data.api

import java.net.InetAddress
import java.net.ServerSocket
import java.util.Collections
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A server on this computer that knows only one of PUT and PATCH, as Immich 3 and 4 do. */
class UpdateMethodTest {
    private val seen = Collections.synchronizedList(mutableListOf<String>())
    private val bodies = Collections.synchronizedList(mutableListOf<String>())

    /** [answer] gets "METHOD /path" and returns the status and the body; null: takes the request and hangs up. */
    private fun server(knownMajor: Int, answer: (String) -> Pair<Int, String>?, block: suspend (ImmichClient) -> Unit) {
        seen.clear()
        bodies.clear()
        ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).use { s ->
            thread(isDaemon = true) {
                while (!s.isClosed) {
                    val c = runCatching { s.accept() }.getOrNull() ?: break
                    runCatching {
                        c.use {
                            val r = it.getInputStream().bufferedReader()
                            val first = r.readLine().substringBeforeLast(' ')
                            var length = 0
                            while (true) {
                                val h = r.readLine()
                                if (h.isNullOrEmpty()) break
                                if (h.startsWith("Content-Length:", true)) length = h.substringAfter(':').trim().toInt()
                            }
                            val body = CharArray(length) { r.read().toChar() }
                            if (length > 0) bodies += String(body)
                            seen += first
                            val a = answer(first) ?: return@use
                            it.getOutputStream().write("HTTP/1.1 ${a.first} x\r\nConnection: close\r\nContent-Type: application/json\r\nContent-Length: ${a.second.length}\r\n\r\n${a.second}".toByteArray())
                        }
                    }
                }
            }
            val client = ImmichClient("http://127.0.0.1:${s.localPort}", "test", AuthType.PASSWORD, OkHttpClient())
            client.serverMajor = knownMajor
            runBlocking { block(client) }
        }
    }

    private fun immich(major: Int): (String) -> Pair<Int, String> = { r ->
        val wrong = if (major >= 4) "PUT" else "PATCH"
        when {
            r == "GET /api/server/version" -> 200 to """{"major":$major,"minor":0,"patch":1,"prerelease":null}"""
            r.startsWith("$wrong ") -> 404 to """{"message":"Cannot $r"}"""
            else -> 200 to """{"id":"a"}"""
        }
    }

    @Test fun theVersionPicksTheMethod() {
        server(3, immich(3)) { it.updateAssets(listOf("a"), "isFavorite" to true) }
        assertEquals(listOf("PUT /api/assets"), seen.toList())
        server(4, immich(4)) { it.updateAssets(listOf("a"), "isFavorite" to true) }
        assertEquals(listOf("PATCH /api/assets"), seen.toList())
    }

    /** The server was updated while the app still had the old version, or the version isn't known yet. */
    @Test fun anOutdatedVersionIsAskedAgainAndTheChangeGoesOutTheOtherWay() {
        for ((had, has) in listOf(3 to 4, 4 to 3, 4 to 2)) server(had, immich(has)) {
            assertEquals("a", it.updateAsset("a", "isFavorite" to true).id)
            val (first, second) = if (had == 3) "PUT" to "PATCH" else "PATCH" to "PUT"
            assertEquals(listOf("$first /api/assets/a", "GET /api/server/version", "$second /api/assets/a"), seen.toList())
            assertEquals(has, it.serverMajor)
            seen.clear()
            it.updatePerson("p", "isHidden" to true)
            assertEquals("the next one goes the right way at once", listOf("$second /api/people/p"), seen.toList())
        }
    }

    @Test fun aPhotoThatIsNotThereIsNotAMissingRoute() {
        for (answer in listOf(400 to """{"message":"Not found or no asset.update access"}""", 404 to """{"message":"Asset not found"}""")) {
            server(3, { answer }) { c ->
                val e = runCatching { c.updateAsset("a", "isFavorite" to true) }.exceptionOrNull() as ApiException
                assertEquals(answer.first to false, e.code to e.noSuchRoute)
                assertEquals(listOf("PUT /api/assets/a"), seen.toList())
            }
        }
    }

    @Test fun theSameVersionSendsNothingAgain() {
        val missing = { r: String -> 404 to """{"message":"Cannot $r"}""" }
        server(3, { r -> if (r.endsWith("version")) 200 to """{"major":3}""" else missing(r) }) { c ->
            assertTrue((runCatching { c.updateMe("Alice") }.exceptionOrNull() as ApiException).noSuchRoute)
        }
        assertEquals(listOf("PUT /api/users/me", "GET /api/server/version"), seen.toList())
    }

    /** The answer itself says which way it isn't: the other one is tried once, and the guess isn't kept. */
    @Test fun aServerThatNeverTellsItsVersionGetsTheOtherWayOnce() {
        for (version in listOf("{}", "<html></html>", null)) for ((had, has) in listOf(4 to 3, 3 to 4)) {
            val known = immich(has)
            server(had, { r -> if (r.endsWith("version")) version?.let { 200 to it } else known(r) }) { c ->
                assertEquals("a", c.updateAsset("a", "description" to textOrNull("", c.serverMajor)).id)
                assertEquals(listOf(had, has).map { "${updateMethod(it)} /api/assets/a" }, seen.filter { "/assets/" in it })
                assertEquals(listOf(had, has).map { if (it >= 4) """{"description":null}""" else """{"description":""}""" }, bodies.toList())
                assertEquals(had, c.serverMajor)
            }
            server(had, { r -> if (r.endsWith("version")) version?.let { 200 to it } else 404 to """{"message":"Cannot $r"}""" }) { c ->
                assertTrue((runCatching { c.updateMe("Alice") }.exceptionOrNull() as ApiException).noSuchRoute)
            }
            assertEquals("knows neither way", 2, seen.count { "/users/me" in it })
        }
    }

    /** Only an emptied name or description changes; null means something of its own elsewhere. */
    @Test fun theSecondTryHasItsOwnEmptiedText() {
        val b = obj("name" to "", "description" to Null, "rating" to Null, "city" to "", "isFavorite" to true)
        assertEquals("""{"name":"","description":"","rating":null,"city":"","isFavorite":true}""", emptiedFor(b, 3).toString())
        assertEquals("""{"name":null,"description":null,"rating":null,"city":"","isFavorite":true}""", emptiedFor(b, 4).toString())
    }

    /** Taken without an answer: it may have been done, so it isn't sent again in either way. */
    @Test fun aChangeWithoutAnAnswerStaysSentOnce() {
        server(3, { null }) { c -> assertTrue(runCatching { c.updateAssets(listOf("a"), "isFavorite" to true) }.isFailure) }
        assertEquals(listOf("PUT /api/assets"), seen.toList())
    }

    @Test fun otherCallsKeepTheirMethod() {
        server(4, { 404 to """{"message":"Cannot $it"}""" }) { c -> assertTrue(runCatching { c.setAlbumUserRole("a", "u", "viewer") }.isFailure) }
        assertEquals(listOf("PUT /api/albums/a/user/u"), seen.toList())
    }

    @Test fun whatIsWrongWithTheFieldsIsSaid() {
        assertEquals("Validation failed: Too short; Not a date", serverMessage("""{"message":"Validation failed","errors":[{"message":"Too short","code":"too_small"},{"message":"Not a date"}]}"""))
        assertEquals("a; b", serverMessage("""{"message":["a","b"],"error":"Bad Request","statusCode":400}"""))
        assertEquals(null, serverMessage("<html>"))
    }

    /** "On this day": a moment up to Immich 3.0, only the date from 3.1 on. */
    @Test fun memoriesAreAskedForTheWayTheServerWants() {
        val now = java.time.OffsetDateTime.parse("2026-12-25T21:30:00+01:00")
        val date = "GET /api/memories?for=2026-12-25"
        fun wants(dateOnly: Boolean): (String) -> Pair<Int, String> = { r ->
            if ((r == date) == dateOnly) 200 to """[{"id":"m","type":"on_this_day","memoryAt":"2024-12-25T00:00:00.000Z","assets":[],"data":{"year":2024}}]"""
            else 400 to """{"message":"Validation failed"}"""
        }
        for ((major, dateOnly, times) in listOf(Triple(4, true, 1), Triple(3, true, 1), Triple(3, false, 2), Triple(2, false, 1), Triple(2, true, 2)))
            server(major, wants(dateOnly)) {
                assertEquals("m", it.memories(now).single().id)
                assertEquals("$major $dateOnly", times, seen.size)
                assertEquals(dateOnly, seen.last() == date)
            }
        server(4, { 500 to "{}" }) {
            assertTrue(runCatching { it.memories(now) }.isFailure)
            assertEquals("only after a 400", 1, seen.size)
        }
    }
}
