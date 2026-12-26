package com.vknxworks.immichctrl.data.backup

import android.content.SharedPreferences
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.data.api.ApiException
import com.vknxworks.immichctrl.data.api.ApiJson
import com.vknxworks.immichctrl.data.api.ImmichClient
import com.vknxworks.immichctrl.data.api.forUploads
import com.vknxworks.immichctrl.data.api.UploadResultDto
import com.vknxworks.immichctrl.data.api.WebPageException
import com.vknxworks.immichctrl.data.api.isAtLeast
import java.io.InputStream
import java.time.Instant
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink

/** What the server allows, in bytes; null where it sets no limit. */
internal data class UploadLimits(val minSize: Long, val maxSize: Long?, val minPart: Long, val maxPart: Long?)

/** The server's Upload-Limit header; null when it isn't there, so when this isn't a server that takes files in parts. */
internal fun uploadLimits(header: String?): UploadLimits? {
    val m = header?.split(',')?.mapNotNull { x -> x.trim().split('=', limit = 2).takeIf { it.size == 2 }?.let { (k, v) -> v.substringBefore(';').trim().toLongOrNull()?.let { k.trim() to it } } }?.toMap()
    if (m.isNullOrEmpty() || "min-size" !in m) return null
    return UploadLimits(m.getValue("min-size"), m["max-size"], m["min-append-size"] ?: 0, m["max-append-size"])
}

/** [text] for a structured header (RFC 9651): plain when it can be, otherwise as a display string. */
internal fun headerText(text: String): String {
    if (text.all { it in ' '..'~' }) return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    return "%\"" + text.toByteArray().joinToString("") { b ->
        val c = b.toInt() and 0xff
        if (c in 0x20..0x7e && c != '%'.code && c != '"'.code) c.toChar().toString() else "%%%02x".format(c)
    } + "\""
}

/** The upload's number, from the address the server gave. Only the number is used, so nothing is ever sent to another place. */
internal fun uploadId(location: String?): String? =
    location?.substringBefore('?')?.trimEnd('/')?.substringAfterLast('/')?.takeIf { Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}").matches(it) }

/**
 * Sends a big file in parts (Immich 4), so that a lost connection costs one part and not the whole file, also after the
 * app was ended. What counts stays the same: a file is on the server only when the server says so for the whole file,
 * after comparing it with its checksum. Parts alone are never noted as a backup.
 */
internal class ResumableUpload(
    private val client: ImmichClient,
    private val open: SharedPreferences,
    private val account: String,
    private val execute: suspend (Request) -> Response = { client.execute(it, client.http.forUploads()) },
    private val say: (Int) -> String = { Strings.str(it) },
) {
    private var asked = false
    private var limits: UploadLimits? = null

    /** Null: not in parts here, so the file has to go in one go. */
    suspend fun send(name: String, size: Long, takenMs: Long, modifiedMs: Long, favorite: Boolean, sha1: String, read: () -> InputStream?): UploadResultDto? {
        if (size < FROM || !isAtLeast(client.version, 4, 0)) return null
        val limit = askLimits() ?: return null
        val part = minOf(PART, limit.maxPart ?: PART)
        if (size < limit.minSize || (limit.maxSize != null && size > limit.maxSize) || part <= 0 || limit.minPart > part) return null

        val key = "$account/$sha1"
        var offset = 0L
        var id = open.getString(key, null)?.substringBefore('|')
        if (id != null) {
            val s = status(id)
            when {
                s == null -> { forget(key); id = null }
                s.complete -> { forget(key); return UploadResultDto(id, "duplicate") } // It is asked again whether it's really there.
                else -> offset = s.offset
            }
        }
        if (id == null) {
            val started = try {
                start(name, size, takenMs, modifiedMs, favorite, sha1)
            } catch (e: ApiException) {
                if (e.code in NOT_THIS_WAY) return null
                throw e
            }
            started.use { r ->
                if (r.code != 201) return result(r)
                id = uploadId(r.header("Location")) ?: return null
            }
            remember(key, id!!)
        }
        val upload = id!!
        var lastPlace = -1L
        while (true) {
            if (offset > size) { forget(key); return null }
            val n = minOf(part, size - offset)
            val last = offset + n == size
            val answer = try {
                append(upload, name, offset, n, size, last, read)
            } catch (e: ApiException) {
                when (e.code) {
                    // The server has more or less of it than was thought: go on from there, but not for ever.
                    409 -> {
                        val now = status(upload)?.takeIf { !it.complete }?.offset ?: throw e
                        if (now == lastPlace) throw e
                        lastPlace = now
                        offset = now
                        continue
                    }
                    404 -> { forget(key); return null }
                    // Not the file it was begun with: the server has dropped the parts. From the start next time.
                    400 -> { forget(key); throw e }
                    else -> throw e
                }
            }
            answer.use { r ->
                if (r.code == 200) return result(r).also { forget(key) }
                // Anything but an answer about the parts (a page from something in between) says nothing about the file.
                if (last || r.code != 204) throw ApiException(say(R.string.server_error_2), 500)
                val next = r.header("Upload-Offset")?.toLongOrNull() ?: throw WebPageException(say(R.string.page_answered))
                if (next <= offset) throw ApiException(say(R.string.server_error_2), 500)
                offset = next
            }
        }
    }

    private suspend fun askLimits(): UploadLimits? {
        if (!asked) {
            limits = try {
                execute(client.request(client.url("/uploads")).method("OPTIONS", null).build()).use { uploadLimits(it.header("Upload-Limit")) }
            } catch (_: ApiException) {
                null // Not this way; the ordinary upload says what is wrong, if anything is.
            }
            asked = true
        }
        return limits
    }

    private class Status(val offset: Long, val complete: Boolean)

    private suspend fun status(id: String): Status? = try {
        execute(client.request(client.url("/uploads/$id")).get().build()).use { r ->
            val offset = r.header("Upload-Offset")?.toLongOrNull() ?: throw WebPageException(say(R.string.page_answered))
            Status(offset, r.header("Upload-Complete") == "?1")
        }
    } catch (e: ApiException) {
        if (e.code != 404) throw e
        null
    }

    private suspend fun start(name: String, size: Long, takenMs: Long, modifiedMs: Long, favorite: Boolean, sha1: String): Response {
        val digest = Base64.getEncoder().encodeToString(sha1.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
        val about = "original-file-name=${headerText(name)}, file-created-at=\"${Instant.ofEpochMilli(takenMs)}\", " +
            "file-modified-at=\"${Instant.ofEpochMilli(modifiedMs)}\", is-favorite=${if (favorite) "?1" else "?0"}"
        return execute(
            client.request(client.url("/uploads"))
                .header("Repr-Digest", "sha=:$digest:")
                .header("X-Immich-Asset-Data", about)
                .header("Upload-Length", size.toString())
                .header("Upload-Complete", "?0")
                .post(ByteArray(0).toBody())
                .build(),
        )
    }

    private suspend fun append(id: String, name: String, offset: Long, n: Long, size: Long, last: Boolean, read: () -> InputStream?): Response =
        execute(
            client.request(client.url("/uploads/$id"))
                .header("Upload-Offset", offset.toString())
                .header("Upload-Length", size.toString())
                .header("Upload-Complete", if (last) "?1" else "?0")
                .patch(object : RequestBody() {
                    override fun contentType() = PARTIAL
                    override fun contentLength() = n
                    override fun writeTo(sink: BufferedSink) = writeLocalPart(sink, offset, n, size, name, read)
                })
                .build(),
        )

    private suspend fun result(r: Response): UploadResultDto {
        val text = withContext(Dispatchers.IO) { r.body?.string().orEmpty() }
        if (text.trimStart().startsWith("<")) throw WebPageException(say(R.string.page_answered))
        return try {
            ApiJson.decodeFromString(UploadResultDto.serializer(), text)
        } catch (_: IllegalArgumentException) {
            throw ApiException(say(R.string.server_error_2), 500)
        }
    }

    private fun remember(key: String, id: String) {
        val now = System.currentTimeMillis()
        open.edit().apply {
            // Of files that are gone from the phone; the server drops its parts by itself.
            open.all.forEach { (k, v) -> if (now - ((v as? String)?.substringAfter('|')?.toLongOrNull() ?: 0) > KEEP_MS) remove(k) }
            putString(key, "$id|$now")
        }.apply()
    }

    private fun forget(key: String) = open.edit().remove(key).apply()

    private fun ByteArray.toBody() = object : RequestBody() {
        override fun contentType() = "application/octet-stream".toMediaType()
        override fun contentLength() = size.toLong()
        override fun writeTo(sink: BufferedSink) { sink.write(this@toBody) }
    }

    companion object {
        /** Smaller files go in one go, as before. */
        const val FROM = 32L * 1024 * 1024
        const val PART = 32L * 1024 * 1024
        private const val KEEP_MS = 30L * 86_400_000
        private val PARTIAL = "application/partial-upload".toMediaType()

        /** The start is refused as such: not known there, or not allowed to be done this way. */
        private val NOT_THIS_WAY = setOf(400, 404, 405, 411, 415, 501)
    }
}
