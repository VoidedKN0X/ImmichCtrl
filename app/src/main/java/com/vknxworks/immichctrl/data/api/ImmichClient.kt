package com.vknxworks.immichctrl.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.vknxworks.immichctrl.data.auth.RefusedSignIn
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

/** A real answer from the server that says no (wrong password, not found, not allowed). */
class ApiException(message: String, val code: Int = 0, val redirected: Boolean = false, val noSuchRoute: Boolean = false, /** In Immich's own form; a page from something in between isn't. */ val own: Boolean = false) : Exception(message)

/** The newest Immich this app has been tested with. A newer or unknown one is spoken to like this one. */
const val NEWEST_MAJOR = 4

/** For [ImmichClient.raw]: change something that exists. Up to Immich 3 that is a PUT, from 4 on a PATCH ([updateMethod]). */
internal const val UPDATE = "UPDATE"

/** The last Immich that changes something with a PUT. */
internal const val LAST_WITH_PUT = 3

/** Only for the routes marked [UPDATE]; the other PUTs are the same in every version. */
internal fun updateMethod(serverMajor: Int): String = if (serverMajor > LAST_WITH_PUT) "PATCH" else "PUT"

/** [body] was made for the other way: an emptied name or description is null from Immich 4 on, and "" before ([textOrNull]). */
internal fun emptiedFor(body: JsonElement?, serverMajor: Int): JsonElement? {
    if (body !is JsonObject) return body
    return JsonObject(body.mapValues { (k, v) ->
        if ((k == "name" || k == "description") && (v is JsonNull || v == JsonPrimitive(""))) {
            if (serverMajor >= 4) JsonNull else JsonPrimitive("")
        } else {
            v
        }
    })
}

/**
 * True when Immich itself says that it has no such route or method: its "Cannot PUT /api/assets". Nothing was done then.
 * A photo that isn't there gets another answer, and so does a page from something in between.
 */
internal fun saysNoSuchRoute(code: Int, message: String?, method: String): Boolean =
    code == 405 || (code == 404 && message?.startsWith("Cannot $method /") == true)

/** Whether this Content-Type is a web page's. Immich never has one as a photo or video. */
internal fun isPage(type: String?): Boolean =
    type?.substringBefore(';')?.trim()?.lowercase() in setOf("text/html", "application/xhtml+xml")

/** A web page answered instead of Immich, for example the sign-in page of a proxy. */
class WebPageException(message: String) : IOException(message)

val ApiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
    coerceInputValues = true
    isLenient = true
}

private val JsonType = "application/json; charset=utf-8".toMediaType()

enum class AuthType { PASSWORD, API_KEY, OAUTH, PASSKEY }

/** Request tag: never attach saved credentials to this request. */
object NoAuth

/**
 * Talks to one Immich server as one user. [secret] is an access token (password and OAuth sign-in)
 * or an API key. Works with Immich 2.x, 3.x and 4.x: requests use endpoints that all of them have, except the ones
 * marked [UPDATE], and the models accept every version's shape.
 */
class ImmichClient(
    baseUrl: String,
    val secret: String,
    val authType: AuthType,
    val http: OkHttpClient,
) {
    /** Server root without a trailing slash or /api, e.g. https://photos.example.com */
    val baseUrl: String = baseUrl.trim().trimEnd('/').removeSuffix("/api").trimEnd('/')
    val apiUrl: String = "${this.baseUrl}/api"

    /** Origin the auth interceptor attaches credentials to. */
    val origin: HttpUrl = this.baseUrl.toHttpUrl()

    /** Headers for requests made before an account exists (signing in to a server behind a proxy). */
    var extraHeaders: Map<String, String> = emptyMap()

    /** Set once the server version is known; some requests differ between versions. */
    @Volatile var serverMajor: Int = NEWEST_MAJOR

    /** The version as the server told it; null while it isn't known. For what came with a smaller version. */
    @Volatile var version: String? = null

    /** Immich itself refused this sign-in since the app started: nothing sends it again by itself. */
    @Volatile var refused: Boolean = false

    /** Called when Immich refuses this sign-in. */
    var onRefused: ((ImmichClient) -> Unit)? = null

    val authHeader: Pair<String, String>
        get() = if (authType == AuthType.API_KEY) "x-api-key" to secret else "Authorization" to "Bearer $secret"

    fun url(path: String, vararg query: Pair<String, Any?>): HttpUrl {
        val b = "$apiUrl$path".toHttpUrl().newBuilder()
        query.forEach { (k, v) ->
            when (v) {
                null -> Unit
                is Collection<*> -> v.forEach { b.addQueryParameter(k, it.toString()) }
                else -> b.addQueryParameter(k, v.toString())
            }
        }
        return b.build()
    }

    fun request(url: HttpUrl): Request.Builder {
        val b = Request.Builder().url(url).header("Accept", "application/json")
        extraHeaders.forEach { (k, v) -> b.header(k, v) }
        if (secret.isNotBlank()) b.header(authHeader.first, authHeader.second)
        else b.tag(NoAuth::class.java, NoAuth) // signing in: don't let the interceptor add the active account's credentials
        return b
    }

    /** [over]: [forChanges] for a request that goes out once, [forUploads] for many files, otherwise the app's own connections. */
    suspend fun execute(req: Request, over: OkHttpClient = http): Response = execute(over.newCall(req))

    /** Like [execute], for a call the caller keeps so it can cancel it (a long stream it reads itself). */
    suspend fun execute(call: Call): Response {
        val resp = call.await()
        if (turnedIntoARead(resp, call.request().method)) {
            resp.close()
            throw ApiException(Strings.str(R.string.error_change_redirected, resp.request.url.host), redirected = true)
        }
        if (!resp.isSuccessful) {
            // Reading a body reads from the network: never on the main thread (NetworkOnMainThreadException).
            val body = withContext(Dispatchers.IO) { resp.body?.string().orEmpty() }
            resp.close()
            if (secret.isNotBlank() && RefusedSignIn.isRefusal(resp.code, serverMessage(body))) {
                refused = true
                onRefused?.invoke(this)
            }
            val noRoute = saysNoSuchRoute(resp.code, serverMessage(body), call.request().method)
            throw ApiException(errorMessage(resp.code, body), resp.code, noSuchRoute = noRoute, own = serverMessage(body) != null)
        }
        return resp
    }

    /**
     * [execute] and read the whole body as text. The body is read off the main thread: only its first few
     * kilobytes arrive with the headers, the rest comes from the network while it is read, and Android ends a
     * network read on the main thread with NetworkOnMainThreadException (large timeline months, search results).
     */
    suspend fun executeText(req: Request, over: OkHttpClient = http): String =
        execute(req, over).use { resp -> withContext(Dispatchers.IO) { resp.body?.string().orEmpty() } }

    /** [execute] for a photo or video that is saved: a page from something in between never counts as one, also with "200 OK". */
    suspend fun executeFile(req: Request): Response {
        val resp = execute(req)
        if (isPage(resp.header("Content-Type"))) {
            resp.close()
            throw WebPageException(Strings.str(R.string.why_web_page))
        }
        return resp
    }

    suspend fun raw(method: String, path: String, body: JsonElement? = null, vararg query: Pair<String, Any?>): String {
        if (method != UPDATE) return send(method, path, body, *query)
        val first = updateMethod(serverMajor)
        return try {
            send(first, path, body, *query)
        } catch (e: ApiException) {
            // The server may have been updated since its version was asked. It didn't do anything with this request, so it
            // may go out again, but only in the other way.
            if (!e.noSuchRoute) throw e
            val told = majorNow()?.also { serverMajor = it }
            // A server that doesn't tell its version did say which way it isn't. That guess isn't kept.
            val major = told ?: if (first == updateMethod(NEWEST_MAJOR)) LAST_WITH_PUT else NEWEST_MAJOR
            val second = updateMethod(major)
            if (second == first) throw e
            send(second, path, emptiedFor(body, major), *query)
        }
    }

    private suspend fun majorNow(): Int? = try {
        serverVersion().major.takeIf { it > 0 }
    } catch (e: IOException) {
        null
    } catch (e: ApiException) {
        null
    } catch (e: IllegalArgumentException) {
        null // Not Immich's answer.
    }

    private suspend fun send(method: String, path: String, body: JsonElement?, vararg query: Pair<String, Any?>): String {
        val rb: RequestBody? = when {
            body != null -> body.toString().toRequestBody(JsonType)
            method == "GET" || method == "HEAD" -> null
            else -> "".toRequestBody(JsonType)
        }
        // A change goes out once: OkHttp would repeat it by itself when the connection ends before the answer.
        val once = if (method == "GET" || method == "HEAD" || onlyAsks(path)) null else Once(rb ?: "".toRequestBody(JsonType))
        val req = request(url(path, *query)).method(method, once ?: rb).build()
        val text = try {
            executeText(req, if (once != null) http.forChanges() else http)
        } catch (e: IOException) {
            if (once?.sent == true && !path.startsWith("/auth/") && !path.startsWith("/oauth/")) throw IOException(Strings.str(R.string.no_answer_outcome_unknown), e)
            throw e
        }
        // A page from something in between (a proxy's sign-in) isn't the server's answer, also with "200 OK".
        if (once != null && text.trimStart().startsWith("<")) throw WebPageException(Strings.str(R.string.page_answered))
        return text
    }

    suspend fun <T> call(
        method: String,
        path: String,
        de: DeserializationStrategy<T>,
        body: JsonElement? = null,
        vararg query: Pair<String, Any?>,
    ): T {
        val text = raw(method, path, body, *query)
        return ApiJson.decodeFromString(de, text.ifBlank { "{}" })
    }

    /** These are a POST, but only ask for something. */
    private fun onlyAsks(path: String) = path.startsWith("/search/") || path == "/assets/bulk-upload-check"

    private fun errorMessage(code: Int, body: String): String {
        val msg = serverMessage(body)
        return when {
            code == 401 -> msg?.let { Strings.str(R.string.not_signed_in_2, it) } ?: Strings.str(R.string.your_session_has_expired_sign_in)
            code == 403 -> msg ?: Strings.str(R.string.you_don_t_have_permission_to_do_that)
            code == 404 -> msg ?: Strings.str(R.string.not_found)
            !msg.isNullOrBlank() -> msg
            else -> Strings.str(R.string.server_error, code)
        }
    }

    // ---- URLs for images and media (credentials are added by the app's auth interceptor) ----

    fun thumbnailUrl(assetId: String, size: String = "thumbnail", cacheKey: String? = null): String =
        url("/assets/$assetId/thumbnail", "size" to size, "c" to cacheKey).toString()

    fun originalUrl(assetId: String): String = url("/assets/$assetId/original").toString()

    fun videoUrl(assetId: String): String = url("/assets/$assetId/video/playback").toString()

    /** The video in parts of several sizes, made while it is watched. */
    fun streamUrl(assetId: String): String = url("/assets/$assetId/video/stream/main.m3u8").toString()

    fun personThumbUrl(personId: String, updatedAt: String? = null): String =
        url("/people/$personId/thumbnail", "c" to updatedAt).toString()

    fun profileImageUrl(userId: String, changedAt: String? = null): String =
        url("/users/$userId/profile-image", "c" to changedAt).toString()
}

/** What the server says in [body]. Immich 4 lists what is wrong with a request's fields apart, in "errors". */
internal fun serverMessage(body: String): String? {
    val parsed = runCatching { ApiJson.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
    val msg = when (val m = parsed["message"]) {
        is JsonPrimitive -> m.contentOrNull
        is JsonArray -> m.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString("; ")
        else -> null
    }
    val errors = (parsed["errors"] as? JsonArray)?.mapNotNull { ((it as? JsonObject)?.get("message") as? JsonPrimitive)?.contentOrNull }.orEmpty()
    return listOfNotNull(msg?.ifBlank { null }, errors.joinToString("; ").ifBlank { null }).joinToString(": ").ifEmpty { null }
}

suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            cont.resume(response)
        }
    })
    cont.invokeOnCancellation { runCatching { cancel() } }
}

/** "1.2.3" or "v3.3.3" -> 3; null when it can't be read. */
fun majorVersion(version: String?): Int? =
    version?.trim()?.removePrefix("v")?.substringBefore('.')?.toIntOrNull()

internal fun JsonElement?.stringOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull

internal fun JsonElement.asLongOrNull(): Long? = runCatching { jsonPrimitive.contentOrNull?.toLongOrNull() }.getOrNull()
