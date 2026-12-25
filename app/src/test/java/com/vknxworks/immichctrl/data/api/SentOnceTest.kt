package com.vknxworks.immichctrl.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/** A server that takes a change and ends the connection without an answer must have got it once. */
class SentOnceTest {
    /** How many times the server took a change ([kept]: over a connection that was used before). */
    private fun taken(kept: Boolean, change: suspend (Int, OkHttpClient) -> Unit): Int {
        val taken = AtomicInteger()
        val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        thread(isDaemon = true) {
            while (true) {
                val c = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        val r = c.getInputStream().bufferedReader()
                        while (true) {
                            val head = generateSequence { r.readLine()?.ifEmpty { null } }.toList().ifEmpty { break }
                            if (!head[0].startsWith("GET")) {
                                repeat(head.firstOrNull { it.startsWith("Content-Length: ") }?.substringAfter(": ")?.toInt() ?: 0) { r.read() }
                                taken.incrementAndGet()
                                break
                            }
                            c.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\n{}".toByteArray())
                        }
                    }
                    runCatching { c.close() }
                }
            }
        }
        val http = OkHttpClient()
        try {
            runBlocking {
                if (kept) client(server.localPort, http).raw("GET", "/users/me")
                val error = runCatching { change(server.localPort, http) }.exceptionOrNull()
                assertTrue("$error", error != null)
            }
        } finally {
            server.close()
        }
        return taken.get()
    }

    private fun client(port: Int, http: OkHttpClient) = ImmichClient("http://127.0.0.1:$port", "test", AuthType.PASSWORD, http)

    @Test fun aChangeGoesOutOnce() {
        for (kept in listOf(false, true)) {
            assertEquals(1, taken(kept) { port, http -> client(port, http).createStack(listOf("a", "b")) })
            assertEquals(1, taken(kept) { port, http -> client(port, http).deleteStack("a") })
        }
    }
}
