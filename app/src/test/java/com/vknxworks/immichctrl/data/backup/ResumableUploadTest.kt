package com.vknxworks.immichctrl.data.backup

import android.content.SharedPreferences
import com.vknxworks.immichctrl.data.api.ApiException
import com.vknxworks.immichctrl.data.api.AuthType
import com.vknxworks.immichctrl.data.api.ImmichClient
import java.io.IOException
import java.io.InputStream
import java.lang.reflect.Proxy
import java.security.MessageDigest
import java.util.Base64
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A made-up server that keeps the parts the way Immich 4 says it does. */
class ResumableUploadTest {
    private val mb = 1024L * 1024
    private val size = 70 * mb
    private fun at(i: Long): Byte = (i * 31 + i / 1000).toByte()

    private inner class Phone(val length: Long = size, val shift: Long = 0) : InputStream() {
        var p = 0L
        override fun read(): Int = if (p >= length) -1 else (at(p++ + shift).toInt() and 0xff)
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (p >= length) return -1
            val n = minOf(len.toLong(), length - p).toInt()
            for (i in 0 until n) b[off + i] = at(p + i + shift)
            p += n
            return n
        }
        override fun skip(n: Long): Long { p += n; return n }
    }

    private val sha = MessageDigest.getInstance("SHA-1").let { d -> val b = ByteArray(1 shl 16); val s = Phone(); while (true) { val n = s.read(b, 0, b.size); if (n < 0) break; d.update(b, 0, n) }; d.digest() }
    /** In the form the backup has it: LocalMedia.sha1 gives Base64. */
    private val shaText = Base64.getEncoder().encodeToString(sha)

    private val kept = HashMap<String, Any?>()
    private val prefs: SharedPreferences = run {
        lateinit var editor: SharedPreferences.Editor
        editor = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences.Editor::class.java)) { _, m, a ->
            when (m.name) { "putString" -> { kept[a[0] as String] = a[1]; editor } "remove" -> { kept.remove(a[0]); editor } else -> null }
        } as SharedPreferences.Editor
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences::class.java)) { _, m, a ->
            when (m.name) { "getString" -> kept[a[0]] ?: a[1]; "getAll" -> HashMap(kept); "edit" -> editor; else -> error(m.name) }
        } as SharedPreferences
    }

    private val id = "11111111-2222-4333-8444-555555555555"
    private inner class Server(var limit: String? = "min-size=5242880, max-age=86400") {
        var got: Buffer? = null
        var done = false
        val heard = ArrayList<String>()
        /** Breaks off the part with this number after so many bytes. */
        var cut: Pair<Int, Long>? = null
        var parts = 0
        var startCode = 201
        fun answer(q: Request, code: Int, body: String = "", vararg h: Pair<String, String>): Response =
            Response.Builder().request(q).protocol(Protocol.HTTP_1_1).code(code).message("x").body(body.toResponseBody()).apply { h.forEach { header(it.first, it.second) } }.build()
        fun run(q: Request): Response {
            val at = q.header("Upload-Offset")?.toLong()
            heard += q.method + (at?.let { " " + it / mb } ?: "") + (q.header("Upload-Complete")?.let { " $it" } ?: "")
            val g = got
            return when (q.method) {
                "OPTIONS" -> answer(q, 200, "", *listOfNotNull(limit?.let { "Upload-Limit" to it }).toTypedArray())
                "POST" -> {
                    if (startCode != 201) throw ApiException("no", startCode)
                    assertEquals("sha=:" + Base64.getEncoder().encodeToString(sha) + ":", q.header("Repr-Digest"))
                    got = Buffer(); answer(q, 201, "", "Location" to "/api/uploads/$id")
                }
                "GET" -> if (g == null) throw ApiException("gone", 404) else answer(q, 204, "", "Upload-Offset" to g.size.toString(), "Upload-Complete" to if (done) "?1" else "?0")
                "PATCH" -> {
                    if (g == null) throw ApiException("gone", 404)
                    if (at != g.size) throw ApiException("place", 409)
                    val part = Buffer(); q.body!!.writeTo(part)
                    assertEquals(q.body!!.contentLength(), part.size)
                    parts++
                    cut?.takeIf { it.first == parts }?.let { g.write(part, it.second); throw IOException("connection lost") }
                    g.writeAll(part)
                    if (q.header("Upload-Complete") == "?0") return answer(q, 204, "", "Upload-Offset" to g.size.toString())
                    if (!g.snapshot().sha1().toByteArray().contentEquals(sha)) { got = null; throw ApiException("not what the checksum says", 400) }
                    done = true
                    answer(q, 200, "{\"id\":\"$id\",\"status\":\"created\"}")
                }
                else -> error(q.method)
            }
        }
    }

    private fun send(s: Server, version: String? = "4.0.1", length: Long = size, read: () -> InputStream? = { Phone(length) }) = runBlocking {
        val c = ImmichClient("http://127.0.0.1:1", "t", AuthType.PASSWORD, OkHttpClient()).also { it.version = version }
        ResumableUpload(c, prefs, "me", { s.run(it) }, { "text" }).send("video.mp4", length, 0, 0, false, shaText, read)
    }

    @Test fun inParts() {
        val s = Server()
        assertEquals("created", send(s)!!.status)
        assertEquals(listOf("OPTIONS", "POST ?0", "PATCH 0 ?0", "PATCH 32 ?0", "PATCH 64 ?1"), s.heard)
        assertTrue(kept.isEmpty())
    }

    @Test fun goesOnWhereTheConnectionWasLost() {
        val s = Server().apply { cut = 2 to 10 * mb }
        assertTrue(runCatching { send(s) }.exceptionOrNull() is IOException)
        s.heard.clear()
        assertEquals("created", send(s)!!.status)
        assertEquals(listOf("OPTIONS", "GET", "PATCH 42 ?1"), s.heard)
        assertTrue(kept.isEmpty())
    }

    @Test fun theLastAnswerWasLost() {
        val s = Server().apply { cut = 3 to 6 * mb }
        runCatching { send(s) }
        s.heard.clear()
        // Everything is there, only not finished yet.
        assertEquals("created", send(s)!!.status)
        assertEquals(listOf("OPTIONS", "GET", "PATCH 70 ?1"), s.heard)
        // Finished, and the answer didn't come: never noted without asking whether it's there.
        kept["me/$shaText"] = "$id|${System.currentTimeMillis()}"
        assertEquals(ServerCopy.ASK, ServerAnswers.ofUpload(send(s)!!))
    }

    @Test fun anotherFileByNow() {
        val s = Server().apply { cut = 2 to 0 }
        runCatching { send(s) }
        val e = runCatching { send(s) { Phone(size, shift = 7) } }.exceptionOrNull()
        assertEquals("the server compares the whole file", 400, (e as ApiException).code)
        assertTrue(kept.isEmpty())
        assertTrue(LocalReadException.isCause(runCatching { send(Server()) { Phone(size - 1) } }.exceptionOrNull()!!))
        assertTrue(LocalReadException.isCause(runCatching { send(Server()) { Phone(size + 1) } }.exceptionOrNull()!!))
    }

    @Test fun theServerDroppedTheParts() {
        val s = Server().apply { cut = 2 to 0 }
        runCatching { send(s) }
        s.got = null
        assertEquals("created", send(s)!!.status)
    }

    @Test fun theOrdinaryWay() {
        assertNull(send(Server(), version = "3.4.3")); assertNull(send(Server(), version = null))
        assertNull(send(Server(), length = 31 * mb))
        assertNull(send(Server(limit = null))); assertNull(send(Server(limit = "min-size=1, max-size=1000")))
        assertNull(send(Server(limit = "min-size=1, min-append-size=99999999999")))
        assertNull(send(Server().apply { startCode = 404 }))
        assertTrue(runCatching { send(Server().apply { startCode = 401 }) }.isFailure)
        assertTrue(kept.isEmpty())
    }

    @Test fun smallerPartsWhenTheServerWantsThem() {
        val s = Server(limit = "min-size=1, max-append-size=${50 * mb / 2}")
        assertEquals("created", send(s)!!.status)
        assertEquals(listOf("PATCH 0 ?0", "PATCH 25 ?0", "PATCH 50 ?1"), s.heard.filter { it.startsWith("PATCH") })
    }

    @Test fun names() {
        assertEquals("\"a \\\"b\\\".jpg\"", headerText("a \"b\".jpg"))
        assertEquals("%\"caf%c3%a9 100%25.mp4\"", headerText("caf\u00e9 100%.mp4"))
        assertEquals(id, uploadId("https://elsewhere.example.org/api/uploads/$id?x=1"))
        assertNull(uploadId("/api/uploads/..")); assertNull(uploadId(null))
    }
}
