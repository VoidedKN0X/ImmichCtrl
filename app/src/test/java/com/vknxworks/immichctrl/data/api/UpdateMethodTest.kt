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

    /** [answer] gets "METHOD /path" and returns the status and the body; null: takes the request and hangs up. */
    private fun server(knownMajor: Int, answer: (String) -> Pair<Int, String>?, block: suspend (ImmichClient) -> Unit) {
        seen.clear()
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
                            repeat(length) { r.read() }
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

    @Test fun theSameVersionOrNoAnswerAboutItSendsNothingAgain() {
        val missing = { r: String -> 404 to """{"message":"Cannot $r"}""" }
        server(3, { r -> if (r.endsWith("version")) 200 to """{"major":3}""" else missing(r) }) { c ->
            assertTrue((runCatching { c.updateMe("Alice") }.exceptionOrNull() as ApiException).noSuchRoute)
        }
        assertEquals(listOf("PUT /api/users/me", "GET /api/server/version"), seen.toList())
        for (version in listOf("{}", "<html></html>", null)) {
            server(3, { r -> if (r.endsWith("version")) version?.let { 200 to it } else missing(r) }) { c ->
                assertTrue((runCatching { c.updateMe("Alice") }.exceptionOrNull() as ApiException).noSuchRoute)
                assertEquals(3, c.serverMajor)
            }
            assertEquals(1, seen.count { "/users/me" in it })
        }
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
}
