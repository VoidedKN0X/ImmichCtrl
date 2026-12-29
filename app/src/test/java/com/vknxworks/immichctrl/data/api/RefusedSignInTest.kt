package com.vknxworks.immichctrl.data.api

import com.vknxworks.immichctrl.data.auth.RefusedSignIn
import com.vknxworks.immichctrl.data.lock.PretendPhone
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Only what Immich itself says about the sign-in counts as refused. */
class RefusedSignInTest {
    /** Whether a client takes this answer for a refusal, and how often it was told. */
    private fun after(code: Int, body: String, secret: String = "token"): Pair<Boolean, Int> {
        val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        thread(isDaemon = true) {
            while (true) {
                val c = runCatching { server.accept() }.getOrNull() ?: break
                runCatching {
                    val r = c.getInputStream().bufferedReader()
                    while (!r.readLine().isNullOrEmpty()) Unit
                    c.getOutputStream().write("HTTP/1.1 $code X\r\nConnection: close\r\nContent-Length: ${body.toByteArray().size}\r\n\r\n$body".toByteArray())
                }
                runCatching { c.close() }
            }
        }
        var told = 0
        val client = ImmichClient("http://127.0.0.1:${server.localPort}", secret, AuthType.PASSWORD, OkHttpClient())
        client.onRefused = { told++ }
        runBlocking { runCatching { client.raw("GET", "/users/me") } }
        server.close()
        return client.refused to told
    }

    private fun immich(message: String) = "{\"message\":\"$message\",\"error\":\"Unauthorized\",\"statusCode\":401}"

    @Test fun theServersOwnRefusalCounts() {
        assertEquals(true to 1, after(401, immich("Invalid user token")))
        assertEquals(true to 1, after(401, immich("Invalid API key")))
    }

    @Test fun nothingElseCounts() {
        // The locked folder, a shared link, a server under maintenance.
        for (m in listOf("Elevated permission is required", "Invalid share key", "Missing JWT Token", "Authentication required")) assertEquals(m, false to 0, after(401, immich(m)))
        // A page in between.
        assertEquals(false to 0, after(401, "<html>Sign in to the network</html>"))
        assertEquals(false to 0, after(403, immich("Invalid user token")))
        assertEquals(false to 0, after(502, "Bad gateway"))
        // Signing in: there is no saved sign-in yet.
        assertEquals(false to 0, after(401, immich("Invalid user token"), secret = ""))
    }

    @Test fun anotherSignInHasAnotherMark() {
        fun mark(url: String, secret: String) = RefusedSignIn.mark(ImmichClient(url, secret, AuthType.PASSWORD, OkHttpClient()))
        val one = mark("http://127.0.0.1", "a")
        assertEquals(one, mark("http://127.0.0.1/", "a"))
        assertNotEquals(one, mark("http://127.0.0.1", "b"))
        assertNotEquals(one, mark("http://127.0.0.2", "a"))
        assertFalse("a" == one)
        assertTrue(one.length == 64)
    }

    @Test fun aRefusedSignInWaitsUntilTheAppIsOpened() = runBlocking {
        val phone = PretendPhone()
        try {
            val client = ImmichClient("http://127.0.0.1", "a", AuthType.PASSWORD, OkHttpClient())
            // Something in the background starts the app: a sign-in that is fine is used at once.
            withTimeout(2_000) { RefusedSignIn(phone.prefs).untilWorthAsking(client) }
            RefusedSignIn(phone.prefs).note(client)
            // The next start of the app reads that it was refused.
            val next = RefusedSignIn(phone.prefs)
            val asks = async(start = CoroutineStart.UNDISPATCHED) { next.untilWorthAsking(client) }
            assertFalse(asks.isCompleted)
            next.appOpened()
            withTimeout(2_000) { asks.await() }
            withTimeout(2_000) { next.untilWorthAsking(client) }
        } finally {
            phone.stop()
        }
    }
}
