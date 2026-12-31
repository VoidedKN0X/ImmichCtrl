package com.vknxworks.immichctrl.data.net

import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import java.util.Collections
import java.util.WeakHashMap

/**
 * When something last came from the server, on each connection and at all. On a slow line one picture can wait long for
 * its turn while others arrive on the same connection: that connection is busy, not gone. A network interceptor.
 */
class Heard : Interceptor {
    private val at = Collections.synchronizedMap(WeakHashMap<Connection, Long>())
    @Volatile private var lastAt = 0L

    /** Nanoseconds since anything came on [connection], or since [since] when that is later. */
    fun silentFor(connection: Connection, since: Long, now: Long = System.nanoTime()): Long = now - maxOf(at[connection] ?: since, since)

    /** Nanoseconds since anything came on any connection, or since [since] when that is later. */
    fun allSilentFor(since: Long, now: Long = System.nanoTime()): Long = now - (if (lastAt == 0L) since else maxOf(lastAt, since))

    private fun heard(connection: Connection) {
        val now = System.nanoTime()
        at[connection] = now
        lastAt = now
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val connection = chain.connection() ?: return response
        heard(connection)
        // 101: from here on it is no answer any more but a conversation (live updates).
        if (response.code == 101) return response
        return response.newBuilder().body(response.body.whileRead { heard(connection) }).build()
    }
}

/** The same body; [onBytes] is called whenever some of it came, [onEnd] once: true when it was read to its end, false when it failed or was closed before. */
internal fun ResponseBody.whileRead(onEnd: (whole: Boolean) -> Unit = {}, onBytes: () -> Unit): ResponseBody {
    val body = this
    val source = object : ForwardingSource(body.source()) {
        private var ended = false

        private fun end(whole: Boolean) {
            if (!ended) onEnd(whole)
            ended = true
        }

        override fun read(sink: Buffer, byteCount: Long): Long {
            val n = try {
                super.read(sink, byteCount)
            } catch (e: Exception) {
                end(false)
                throw e
            }
            if (n < 0) end(true) else onBytes()
            return n
        }

        override fun close() {
            end(false)
            super.close()
        }
    }.buffer()
    return object : ResponseBody() {
        override fun contentType(): MediaType? = body.contentType()
        override fun contentLength(): Long = body.contentLength()
        override fun source(): BufferedSource = source
    }
}
