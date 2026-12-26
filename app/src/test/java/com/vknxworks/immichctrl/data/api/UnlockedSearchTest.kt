package com.vknxworks.immichctrl.data.api

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** A server whose session is unlocked for the locked folder answers with everything that isn't left out by the question. */
class UnlockedSearchTest {
    private val photos = listOf("timeline", "locked", "hidden", "locked", "hidden", "archive", "timeline")

    /** Two photos a page, in the form that was asked; what every page of the search shows, and how many requests it took. */
    private fun search(version: String, fields: Map<String, Any?>, smart: Boolean = false): Pair<List<String>, Int> {
        var requests = 0
        ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).use { server ->
            thread(isDaemon = true) {
                while (true) {
                    val c = runCatching { server.accept() }.getOrNull() ?: break
                    runCatching {
                        val r = c.getInputStream().bufferedReader()
                        val head = generateSequence { r.readLine()?.ifEmpty { null } }.toList()
                        val asked = CharArray(head.first { it.startsWith("Content-Length: ") }.substringAfter(": ").toInt()).also { r.read(it) }
                        requests++
                        val answer = answer(ApiJson.parseToJsonElement(String(asked)).jsonObject)
                        c.getOutputStream().write("HTTP/1.1 200 OK\r\nConnection: close\r\nContent-Length: ${answer.length}\r\n\r\n$answer".toByteArray())
                    }
                    c.close()
                }
            }
            val client = ImmichClient("http://127.0.0.1:${server.localPort}", "test", AuthType.PASSWORD, OkHttpClient()).also { it.version = version }
            return runBlocking {
                val shown = ArrayList<String>()
                var place: SearchPlace? = null
                do {
                    val page = if (smart) client.smartPage("sea", null, fields, place) else client.searchPage(fields, place)
                    assertTrue("an empty page would end the list", page.items.isNotEmpty())
                    shown += page.items.map { it.id + it.visibility }
                    place = page.next
                } while (place != null)
                shown
            } to requests
        }
    }

    private fun answer(q: JsonObject): String {
        val filter = q["filter"]?.jsonObject
        val wanted = if (filter != null) filter["visibility"]?.jsonObject else null
        val only = (wanted?.get("eq") ?: q["visibility"])?.jsonPrimitive?.content?.let(::listOf)
            ?: wanted?.get("in")?.jsonArray?.map { it.jsonPrimitive.content }
        val found = photos.withIndex().filter { only == null || it.value in only }
        val page = q["cursor"]?.jsonPrimitive?.content?.toInt() ?: q["page"]?.jsonPrimitive?.content?.toInt() ?: 1
        val items = found.drop((page - 1) * 2).take(2).joinToString(",") {
            """{"id":"${it.index}","visibility":"${it.value}","type":"IMAGE","originalFileName":"a.jpg","fileCreatedAt":"2026-01-01T00:00:00.000Z","ownerId":"u"}"""
        }
        val next = if (found.size > page * 2) "\"${page + 1}\"" else "null"
        return """{"assets":{"items":[$items],"${if (filter != null) "nextCursor" else "nextPage"}":$next}}"""
    }

    private val both = listOf("0timeline", "5archive", "6timeline")

    @Test fun theNewFormAsksForWhatMayShow() = assertEquals(both to 2, search("v4.0.1", mapOf("city" to "Testville")))

    /** The second page has only locked and hidden ones: it is passed over. */
    @Test fun theOldFormLeavesTheRestOut() {
        assertEquals(both to 4, search("v2.7.5", mapOf("city" to "Testville")))
        assertEquals(both to 4, search("v3.1.0", emptyMap()))
    }

    @Test fun smartSearchLeavesTheRestOut() {
        for (v in listOf("v2.7.5", "v4.0.1")) assertEquals(both to 4, search(v, emptyMap(), smart = true))
    }

    @Test fun aQuestionThatSaysWhichStaysAsItIs() {
        for (v in listOf("v2.7.5", "v4.0.1")) assertEquals(listOf("0timeline", "6timeline") to 1, search(v, mapOf("visibility" to "timeline")))
    }
}
