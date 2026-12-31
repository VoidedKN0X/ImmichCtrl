package com.vknxworks.immichctrl.data.net

import com.vknxworks.immichctrl.data.api.WebPageException
import com.vknxworks.immichctrl.data.api.isPage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Connection
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * How pictures come from the server. OkHttp lets five requests at a time go to one server, and pictures shared them with
 * everything else the app asks. Here they have places of their own, in three rows that don't wait for each other:
 * - the photo that was opened;
 * - the small pictures of the grids;
 * - large ones that only look nicer (covers, two photos side by side): once no small one is under way.
 *
 * The clients are copies of the app's own: the same certificate checks, redirect rules, interceptors and connections.
 */
class PictureCalls(app: OkHttpClient, private val heard: Heard) : Call.Factory {
    private val pool = app.connectionPool
    private val base = app.newBuilder()
        // Only a last resort: whether a connection is gone is judged by [Waiting].
        .readTimeout(LAST_RESORT_S, TimeUnit.SECONDS)
        .addNetworkInterceptor(Interceptor(::watched))
        .build()

    /**
     * A web page is not a picture: it would be kept in the cache as one, and never asked again. And while a picture is
     * under way, its connection is watched.
     */
    private fun watched(chain: Interceptor.Chain): okhttp3.Response {
        val connection = chain.connection() ?: return chain.proceed(chain.request())
        val waiting = Waiting(connection)
        waiting.check()
        val asked = System.nanoTime()
        val response = try {
            chain.proceed(chain.request())
        } catch (e: IOException) {
            waiting.over = true
            throw e
        }
        if (isPage(response.header("Content-Type"))) {
            waiting.over = true
            response.close()
            throw WebPageException("a web page instead of a picture")
        }
        return response.newBuilder().body(response.body.whileRead(onEnd = { whole ->
            waiting.over = true
            if (whole && chain.request().url.queryParameter("size") != "preview") came(System.nanoTime() - asked)
        }) {}).build()
    }

    /**
     * Ends a connection on which nothing at all came for [SILENCE_NS] while a picture waits, for that picture and all
     * others on it. When other connections do bring something, the line is there but slow, and it gets [SLOW_NS].
     * Changes and uploads have connections of their own (Fresh.kt) and are never on this one.
     */
    private inner class Waiting(private val connection: Connection) {
        @Volatile var over = false
        private val since = System.nanoTime()

        fun check() {
            if (over) return
            val now = System.nanoTime()
            val nothingAtAll = heard.allSilentFor(since, now) >= SILENCE_NS
            val left = (if (nothingAtAll) SILENCE_NS else SLOW_NS) - heard.silentFor(connection, since, now)
            if (left > 0) {
                timer.schedule(::check, left.coerceIn(STEP_NS, SILENCE_NS / 3), TimeUnit.NANOSECONDS)
                return
            }
            over = true
            // Closing can block on a dead line, so not on the timer.
            thread(isDaemon = true, name = "silent connection") {
                runCatching { connection.socket().close() }
                if (nothingAtAll) runCatching { pool.evictAll() }
            }
        }
    }

    private val opened = base.newBuilder().dispatcher(row(PLACES_OPENED)).build()
    private val small = base.newBuilder().dispatcher(row(PLACES_SMALL)).build()
    private val later = base.newBuilder().dispatcher(row(PLACES_LATER)).addInterceptor(Interceptor(::waitForSmall)).build()

    private fun row(places: Int) = Dispatcher().apply {
        maxRequests = places
        maxRequestsPerHost = places
    }

    override fun newCall(request: Request): Call = when {
        request.header(OPENED) != null -> opened.newCall(request.newBuilder().removeHeader(OPENED).build())
        request.url.queryParameter("size") == "preview" -> later.newCall(request)
        else -> Patient(small.newCall(request))
    }

    /** How long a small picture takes from the request to its last byte, lately; 0: not known on this network yet. */
    @Volatile private var takesNs = 0L

    private fun came(ns: Long) {
        takesNs = if (takesNs == 0L) ns else (takesNs * 3 + ns) / 4
        // The first ones have the line to themselves and say little.
        if (cameBefore.incrementAndGet() >= ENOUGH) comeSoon.value = takesNs <= SOON_NS
    }

    /** Pictures come fast enough here to fetch some that aren't on the screen yet; on a slow line those only hold up the others. Null: not known on this network yet. */
    val soon: StateFlow<Boolean?> get() = comeSoon
    private val comeSoon = MutableStateFlow<Boolean?>(null)
    private val cameBefore = AtomicInteger()

    /** Small pictures that wait for calm. */
    private val held = AtomicInteger()

    /** When a small picture was last given up: it left the screen before it came. */
    @Volatile private var givenUpAt = 0L

    /**
     * While the grid flies by, most pictures are gone before they come, and each one asked in vain takes the line from
     * those that stay. So while pictures are being given up, new ones wait until it is calm (a second at most), and only
     * those still wanted are asked. Scrolling past pictures that are there gives nothing up, and nothing waits. Neither
     * does it where pictures come at once: there the wait costs more than what is asked in vain.
     */
    private inner class Patient(private val call: Call) : Call by call {
        override fun enqueue(responseCallback: Callback) {
            held.incrementAndGet()
            whenCalm(System.nanoTime() + CALM_AT_MOST_NS, responseCallback)
        }

        private fun whenCalm(end: Long, callback: Callback) {
            val now = System.nanoTime()
            when {
                call.isCanceled() -> {
                    held.decrementAndGet()
                    callback.onFailure(call, IOException("Canceled"))
                }
                givenUpAt == 0L || takesNs in 1..QUICK_NS || now - givenUpAt > calmNs() || now > end -> {
                    call.enqueue(callback)
                    held.decrementAndGet()
                }
                else -> timer.schedule({ whenCalm(end, callback) }, CALM_STEP_MS, TimeUnit.MILLISECONDS)
            }
        }

        /** The sooner pictures come, the shorter the wait: it may not cost more than it saves. */
        private fun calmNs() = if (takesNs == 0L) CALM_NS else (takesNs / 4).coerceAtMost(CALM_NS)

        override fun cancel() {
            givenUpAt = System.nanoTime()
            call.cancel()
        }

        override fun clone(): Call = Patient(call.clone())
    }

    private val timer = ScheduledThreadPoolExecutor(1) { Thread(it, "pictures").apply { isDaemon = true } }

    /** Another network: what is under way on the old one never arrives. */
    fun cancelAll() {
        takesNs = 0L
        cameBefore.set(0)
        comeSoon.value = null
        listOf(opened, small, later).forEach { it.dispatcher.cancelAll() }
    }

    private fun waitForSmall(chain: Interceptor.Chain): okhttp3.Response {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(LATER_AT_MOST_S)
        do {
            // Also the first time: the small ones of the same page are asked in the same moment.
            Thread.sleep(LATER_STEP_MS)
            if (chain.call().isCanceled()) throw IOException("Canceled")
        } while (busy() && System.nanoTime() < end)
        return chain.proceed(chain.request())
    }

    /** For what can wait, such as the list of changes: it lets the pictures on the screen go first, [mostMs] at most. */
    suspend fun goFirst(mostMs: Long) {
        withTimeoutOrNull(mostMs) {
            // Right after the start the first pictures are asked a moment later than the list.
            val end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(FIRST_MS)
            while (!startIsOver && !busy() && System.nanoTime() < end) delay(LATER_STEP_MS)
            startIsOver = true
            while (busy()) delay(LATER_STEP_MS)
        }
    }

    @Volatile private var startIsOver = false

    fun busy() = held.get() > 0 || listOf(small, opened).any { it.dispatcher.runningCallsCount() + it.dispatcher.queuedCallsCount() > 0 }

    companion object {
        /** Marks the request for an opened photo. It never leaves the phone. */
        const val OPENED = "X-Ctrl-Opened"

        const val PLACES_SMALL = 8
        private const val ENOUGH = 5
        private const val SOON_NS = 400_000_000L
        private const val QUICK_NS = 60_000_000L
        private const val CALM_NS = 200_000_000L
        private const val CALM_STEP_MS = 25L
        private const val CALM_AT_MOST_NS = 1_000_000_000L
        private const val PLACES_OPENED = 4
        private const val PLACES_LATER = 2
        private const val SILENCE_NS = 15_000_000_000L
        private const val SLOW_NS = 30_000_000_000L
        private const val STEP_NS = 200_000_000L
        private const val LAST_RESORT_S = 90L
        private const val LATER_STEP_MS = 100L
        private const val FIRST_MS = 2_000L
        private const val LATER_AT_MOST_S = 10L
    }
}
