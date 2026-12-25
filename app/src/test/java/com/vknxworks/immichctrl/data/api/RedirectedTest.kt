package com.vknxworks.immichctrl.data.api

import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test

/** A server on this computer that sends a change on to another address, and answers "ok" there. */
class RedirectedTest {
    @Test fun aGetAfterARedirectIsNotTheChange() {
        val seen = java.util.Collections.synchronizedList(mutableListOf<String>())
        ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).use { s ->
            thread(isDaemon = true) {
                while (!s.isClosed) {
                    val c = runCatching { s.accept() }.getOrNull() ?: break
                    runCatching {
                        c.use {
                            val r = it.getInputStream().bufferedReader()
                            val first = r.readLine()
                            while (!r.readLine().isNullOrEmpty()) Unit
                            seen += first.substringBeforeLast(' ')
                            val code = first.substringAfter("/").substringBefore(' ')
                            val head = if (code == "ok") "200 OK" else "$code Moved\r\nLocation: /ok"
                            it.getOutputStream().write("HTTP/1.1 $head\r\nConnection: close\r\nContent-Length: 15\r\n\r\n{\"status\":\"ok\"}".toByteArray())
                        }
                    }
                }
            }
            val client = OkHttpClient()
            fun ask(method: String, path: String) = client.newCall(
                Request.Builder().url("http://127.0.0.1:${s.localPort}/$path").method(method, if (method == "GET") null else Once()).build(),
            ).execute().use { it.isSuccessful to turnedIntoARead(it, method) }
            for (code in listOf("301", "302", "303")) for (method in listOf("DELETE", "POST")) {
                seen.clear()
                assertEquals("$code $method: answered well, and still not the change", true to true, ask(method, code))
                assertEquals(listOf("$method /$code", "GET /ok"), seen.toList())
            }
            assertEquals(true to false, ask("DELETE", "ok"))
            assertEquals(true to false, ask("GET", "301"))
            // The way every change of the app goes out, and an upload. The error's text needs the app, which a unit test has not.
            val photos = ImmichClient("http://127.0.0.1:${s.localPort}", "test", AuthType.PASSWORD, client)
            fun works(block: suspend () -> Unit) = runCatching { runBlocking { block() } }.isSuccess
            fun req(method: String, path: String) = photos.request("http://127.0.0.1:${s.localPort}/$path".toHttpUrl()).method(method, if (method == "GET") null else Once()).build()
            seen.clear()
            assertEquals(false, works { photos.executeText(req("POST", "302")) })
            assertEquals("not sent again", listOf("POST /302", "GET /ok"), seen.toList())
            assertEquals(true, works { photos.executeText(req("POST", "ok")) })
            assertEquals(true, works { photos.executeText(req("GET", "302")) })
        }
    }
}
