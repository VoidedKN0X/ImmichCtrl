package com.vknxworks.immichctrl.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** A server that ends a connection after half a second without a request, as Immich's own does after five. */
class ClosedConnectionTest {
    @Test fun changesAfterAPauseArriveOnce() {
        val taken = CopyOnWriteArrayList<String>()
        ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).use { server ->
            thread(isDaemon = true) {
                while (true) {
                    val c = runCatching { server.accept() }.getOrNull() ?: break
                    c.soTimeout = 500
                    thread(isDaemon = true) {
                        runCatching {
                            val input = c.getInputStream()
                            while (true) {
                                val head = StringBuilder()
                                while (!head.endsWith("\r\n\r\n")) { val b = input.read(); if (b < 0) return@runCatching; head.append(b.toChar()) }
                                var left = Regex("(?i)content-length: (\\d+)").find(head)?.groupValues?.get(1)?.toInt() ?: 0
                                while (left-- > 0) input.read()
                                taken += head.substring(0, head.indexOf(" HTTP/")).replace("/api", "")
                                val answer = """{"id":"a","status":"created","accessToken":"t","userId":"u"}"""
                                c.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: ${answer.length}\r\n\r\n$answer".toByteArray())
                            }
                        }
                        runCatching { c.close() }
                    }
                }
            }
            val client = ImmichClient("http://127.0.0.1:${server.localPort}", "test", AuthType.PASSWORD, OkHttpClient())
            val file = File.createTempFile("photo", ".jpg").apply { writeText("made up"); deleteOnExit() }
            runBlocking {
                val changes = listOf<Pair<String, suspend () -> Unit>>(
                    "PATCH /albums/a" to { client.sendUnit(UPDATE, "/albums/a", obj("description" to "x")) },
                    "DELETE /stacks/a" to { client.deleteStack("a") },
                    "POST /auth/exchange" to { client.passkeyLogin("code", "verifier") },
                    "POST /users/profile-image" to { client.setProfileImage(file.readBytes(), "image/jpeg") },
                    "POST /assets" to { client.uploadFile(file, "photo.jpg", "image/jpeg", 0, 0, "x") },
                )
                for ((what, change) in changes) {
                    client.raw("GET", "/users/me")
                    Thread.sleep(1200)
                    taken.clear()
                    change()
                    assertEquals(listOf(what), taken)
                }
            }
        }
    }
}
