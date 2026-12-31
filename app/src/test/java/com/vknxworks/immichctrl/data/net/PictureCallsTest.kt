package com.vknxworks.immichctrl.data.net

import com.vknxworks.immichctrl.ui.components.canPass
import com.vknxworks.immichctrl.ui.components.waitBeforeRound
import coil3.network.HttpException
import coil3.network.NetworkResponse
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** The way of the pictures, against a stand-in server on this computer only. */
class PictureCallsTest {
    private val heads = CopyOnWriteArrayList<String>()
    private val hold = CountDownLatch(1)
    private val listener = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val base = "http://127.0.0.1:${listener.localPort}/api/assets"
    private val heard = Heard()
    private val app = OkHttpClient.Builder().addNetworkInterceptor(heard).build()
    private val pictures = PictureCalls(app, heard)

    init {
        thread(isDaemon = true) { runCatching { while (true) { val s = listener.accept(); thread(isDaemon = true) { runCatching { serve(s) } } } } }
    }

    /** Pictures named "held" are answered once [hold] is open; "page" is a web page. */
    private fun serve(s: Socket) = s.use {
        val input = s.getInputStream()
        while (true) {
            val head = StringBuilder()
            while (!head.endsWith("\r\n\r\n")) { val b = input.read(); if (b < 0) return@use; head.append(b.toChar()) }
            heads += head.toString()
            if ("/held" in head) hold.await(40, TimeUnit.SECONDS)
            val type = if ("/page" in head) "text/html; charset=utf-8" else "image/webp"
            s.getOutputStream().apply { write("HTTP/1.1 200 OK\r\nContent-Type: $type\r\nContent-Length: 2\r\n\r\nok".toByteArray()); flush() }
        }
    }

    @After fun stop() { hold.countDown(); listener.close() }

    private fun ask(path: String, opened: Boolean = false) =
        pictures.newCall(Request.Builder().url("$base/$path").apply { if (opened) header(PictureCalls.OPENED, "1") }.build())

    private fun later(call: Call, done: CountDownLatch? = null) = call.enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) = Unit
        override fun onResponse(call: Call, response: Response) { response.close(); done?.countDown() }
    })

    private fun until(what: () -> Boolean): Boolean { repeat(100) { if (what()) return true; Thread.sleep(50) }; return what() }

    @Test fun theOpenedPhotoDoesNotWaitForAFullGrid() {
        repeat(40) { later(ask("held$it/thumbnail?size=thumbnail")) }
        assertTrue(until { heads.size == PictureCalls.PLACES_SMALL })
        val done = CountDownLatch(1)
        later(ask("photo/thumbnail?size=preview", opened = true), done)
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertEquals(PictureCalls.PLACES_SMALL + 1, heads.size)
    }

    @Test fun theAppsOtherRequestsDoNotWaitForPictures() {
        repeat(40) { later(ask("held$it/thumbnail?size=thumbnail")) }
        assertTrue(until { heads.size == PictureCalls.PLACES_SMALL })
        app.newCall(Request.Builder().url("$base/other").build()).execute().use { assertEquals(200, it.code) }
    }

    @Test fun largeOnesComeAfterTheSmallOnes() {
        later(ask("cover/thumbnail?size=preview"))
        later(ask("held/thumbnail?size=thumbnail"))
        assertTrue(until { heads.size == 1 })
        Thread.sleep(600)
        assertTrue(heads.none { "/cover" in it })
        hold.countDown()
        assertTrue(until { heads.any { "/cover" in it } })
    }

    @Test fun whatFliesByIsNotAsked() {
        val first = ask("held/thumbnail?size=thumbnail").also { later(it) }
        assertTrue(until { heads.size == 1 })
        first.cancel()
        val done = CountDownLatch(1)
        repeat(30) { i -> ask("gone$i/thumbnail?size=thumbnail").also { later(it) }.cancel() }
        later(ask("stays/thumbnail?size=thumbnail"), done)
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertTrue(heads.none { "/gone" in it })
    }

    @Test fun wherePicturesComeAtOnceNothingWaits() {
        fun msAfterOneWasGivenUp(name: String): Long {
            ask("held/thumbnail?size=thumbnail").also { later(it) }.cancel()
            val start = System.nanoTime()
            val done = CountDownLatch(1)
            later(ask("$name/thumbnail?size=thumbnail"), done)
            assertTrue(done.await(3, TimeUnit.SECONDS))
            return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        }
        repeat(5) { ask("quick/thumbnail?size=thumbnail").execute().use { it.body.string() } }
        assertTrue(msAfterOneWasGivenUp("a") < 200)
        assertEquals(true, pictures.soon.value)
        // On another network it isn't known yet: calm first.
        pictures.cancelAll()
        assertEquals(null, pictures.soon.value)
        assertTrue(msAfterOneWasGivenUp("b") >= 200)
    }

    @Test fun whatCanWaitLetsThePicturesGoFirst() {
        fun msFor(most: Long) = System.nanoTime().let { start -> runBlocking { pictures.goFirst(most) }; TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) }
        // At the start the list of changes is asked first: it waits for the pictures that come a moment later.
        thread { Thread.sleep(700); later(ask("held/thumbnail?size=thumbnail")) }
        assertTrue(msFor(3_000) >= 2_900)
        hold.countDown()
        assertTrue(until { !pictures.busy() })
        assertTrue(msFor(3_000) < 300)
    }

    @Test fun theMarkOfAnOpenedPhotoStaysOnThePhone() {
        ask("photo/thumbnail?size=preview", opened = true).execute().close()
        assertFalse(heads.single().contains(PictureCalls.OPENED, ignoreCase = true))
    }

    @Test fun aWebPageIsNoPicture() {
        assertThrows(IOException::class.java) { ask("page/thumbnail?size=thumbnail").execute() }
    }

    @Test fun onlyWhatCanPassIsAskedAgain() {
        fun http(code: Int) = HttpException(NetworkResponse(code = code))
        assertTrue(canPass(SocketTimeoutException()))
        assertTrue(listOf(408, 429, 500, 502, 503, 504).all { canPass(http(it)) })
        assertFalse(listOf(400, 401, 403, 404).any { canPass(http(it)) })
        assertFalse(canPass(IllegalStateException()))
        assertEquals(listOf(2_000L, 5_000L, 15_000L, 30_000L, 30_000L), (1..5).map(::waitBeforeRound))
    }

    @Test fun aConnectionThatWentSilentIsGivenUp() {
        val start = System.nanoTime()
        assertThrows(IOException::class.java) { ask("held/thumbnail?size=thumbnail").execute() }
        assertTrue((System.nanoTime() - start) / 1e9 in 14.0..19.0)
        ask("next/thumbnail?size=thumbnail").execute().use { assertEquals("ok", it.body.string()) }
    }

    @Test fun aSlowLineIsNotASilentOne() {
        // Another connection brings something every two seconds: the held picture waits on, longer than for a silent line.
        val end = CountDownLatch(1)
        thread(isDaemon = true) { while (!end.await(2, TimeUnit.SECONDS)) runCatching { app.newCall(Request.Builder().url("$base/other").build()).execute().close() } }
        thread(isDaemon = true) { Thread.sleep(18_500); hold.countDown() }
        ask("held/thumbnail?size=thumbnail").execute().use { assertEquals("ok", it.body.string()) }
        end.countDown()
    }

    @Test fun onlyAnotherWayIsAChangeOfNetwork() {
        val wifi = setOf(1, 4); val mobile = setOf(0, 4)
        val n = NetworkSeen<String>()
        assertFalse(n.available("vpn"))
        assertFalse(n.carriedBy("vpn", wifi))
        // Signal and speed
        repeat(3) { assertFalse(n.carriedBy("vpn", wifi)) }
        assertTrue(n.carriedBy("vpn", mobile))
        assertFalse(n.carriedBy("vpn", mobile))
        assertTrue(n.available("home"))
        assertFalse(n.carriedBy("home", setOf(1)))
        assertFalse(n.available("home"))
        assertFalse(n.carriedBy("home", setOf(1)))
    }

    @Test fun aServerWithTwoAddressesIsReachedByTheOneThatAnswers() = assertTrue(app.fastFallback)
}
