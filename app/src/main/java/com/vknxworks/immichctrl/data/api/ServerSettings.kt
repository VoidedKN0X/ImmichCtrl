package com.vknxworks.immichctrl.data.api

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** What the server has turned on. [passkeys] is null when it doesn't say. */
data class ServerSettings(val features: ServerFeaturesDto, val config: ServerConfigDto, val passkeys: Boolean?)

private fun JsonObject?.at(path: String): JsonElement? =
    path.split('.').fold(this as JsonElement?) { o, k -> (o as? JsonObject)?.get(k) }

private fun JsonObject?.flag(path: String): Boolean? = (at(path) as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
private fun JsonObject?.number(path: String): Int? = (at(path) as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
private fun JsonObject?.text(path: String): String? = (at(path) as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

/** On only when all of [paths] are; null when that can't be told. */
private fun JsonObject?.all(vararg paths: String): Boolean? {
    val all = paths.map { flag(it) }
    return if (false in all) false else if (null in all) null else true
}

/**
 * Whether deleting photos is for good: you asked for that, or some of them are on a server whose trash is off, where
 * Immich keeps nothing to restore. Then the question says so, and it is always asked.
 */
internal fun forGood(asked: Boolean, anyOnServer: Boolean, serverTrash: Boolean): Boolean = asked || (anyOnServer && !serverTrash)

/**
 * Puts together what the server says: [now] is the answer Immich has from 4 on (`/config`, or `/public/config` before you
 * are signed in), [features] and [config] are the two it had before, which are to go. Each thing is looked up in the new
 * answer first and then in the old one. What neither has gets the value under which nothing is deleted or hidden for good:
 * above all, a trash that isn't mentioned is not a trash that is off.
 */
internal fun settingsFrom(now: JsonObject?, features: JsonObject?, config: JsonObject?): ServerSettings = ServerSettings(
    ServerFeaturesDto(
        oauth = now.flag("oauth.enabled") ?: features.flag("oauth") ?: false,
        oauthAutoLaunch = now.flag("oauth.autoLaunch") ?: features.flag("oauthAutoLaunch") ?: false,
        passwordLogin = now.flag("passwordLogin.enabled") ?: features.flag("passwordLogin") ?: true,
        smartSearch = now.all("$ML.enabled", "$ML.clip.enabled") ?: features.flag("smartSearch") ?: false,
        facialRecognition = now.all("$ML.enabled", "$ML.facialRecognition.enabled") ?: features.flag("facialRecognition") ?: false,
        map = now.flag("map.enabled") ?: features.flag("map") ?: false,
        trash = now.flag("trash.enabled") ?: features.flag("trash") ?: true,
        reverseGeocoding = now.flag("reverseGeocoding.enabled") ?: features.flag("reverseGeocoding") ?: false,
        search = features.flag("search") ?: true,
        duplicateDetection = now.all("$ML.enabled", "$ML.clip.enabled", "$ML.duplicateDetection.enabled") ?: features.flag("duplicateDetection") ?: false,
        streaming = now.flag("ffmpeg.realtime.enabled") ?: features.flag("realtimeTranscoding") ?: false,
        ocr = now.all("$ML.enabled", "$ML.ocr.enabled") ?: features.flag("ocr") ?: false,
    ),
    ServerConfigDto(
        externalDomain = now.text("server.externalDomain") ?: config.text("externalDomain") ?: "",
        loginPageMessage = now.text("server.loginPageMessage") ?: config.text("loginPageMessage") ?: "",
        oauthButtonText = now.text("oauth.buttonText") ?: config.text("oauthButtonText") ?: "",
        trashDays = now.number("trash.days") ?: config.number("trashDays") ?: 30,
        mapDarkStyleUrl = now.text("map.darkStyle") ?: config.text("mapDarkStyleUrl") ?: "",
        mapLightStyleUrl = now.text("map.lightStyle") ?: config.text("mapLightStyleUrl") ?: "",
    ),
    now.flag("passkey.enabled"),
)

private const val ML = "machineLearning"

/** Everything the app goes by is in the new answer, so the old ones needn't be asked. */
internal fun saysEverything(now: JsonObject, signedIn: Boolean): Boolean {
    val before = listOf(now.flag("oauth.enabled"), now.flag("passwordLogin.enabled"), now.text("server.loginPageMessage"), now.text("oauth.buttonText"))
    if (!signedIn) return null !in before
    return null !in before + listOf(
        now.flag("map.enabled"), now.text("map.darkStyle"), now.text("map.lightStyle"), now.flag("trash.enabled"), now.number("trash.days"),
        now.all("$ML.enabled", "$ML.clip.enabled"), now.all("$ML.enabled", "$ML.clip.enabled", "$ML.duplicateDetection.enabled"),
        now.all("$ML.enabled", "$ML.ocr.enabled"), now.text("server.externalDomain"),
    )
}

/**
 * Asks the server for [ServerSettings]. From Immich 4 on the new way first, and the old one only for what the new one
 * doesn't have. Before Immich 4, and when the version isn't known, the other way round. Only the server's own "there is no
 * such address" leads to the other way; a page from something in between, or no answer, is an error, as it always was.
 * [forTrash]: also an error when the part about the trash is what didn't come.
 */
internal suspend fun serverSettings(major: Int?, signedIn: Boolean, forTrash: Boolean = false, ask: suspend (String) -> JsonObject): ServerSettings {
    suspend fun known(path: String): JsonObject? = try {
        ask(path)
    } catch (e: ApiException) {
        if (!e.noSuchRoute) throw e
        null
    }
    suspend fun new(): JsonObject? = if (!signedIn) known("/public/config") else try {
        known("/config")
    } catch (e: ApiException) {
        // An API key that may not read it: then what everybody may see, and the rest the old way.
        if (e.code != 403) throw e
        known("/public/config")
    }
    var problem: Exception? = null
    /** One answer that doesn't come doesn't take away the others. */
    suspend fun part(block: suspend () -> JsonObject?): JsonObject? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        problem = e
        null
    }
    val now: JsonObject?
    val features: JsonObject?
    val config: JsonObject?
    if ((major ?: 0) >= 4) {
        now = new()
        if (now != null && saysEverything(now, signedIn)) return settingsFrom(now, null, null)
        features = part { known("/server/features") }
        config = part { known("/server/config") }
    } else {
        features = part { known("/server/features") }
        config = part { known("/server/config") }
        now = if (problem == null && (features == null || config == null)) part { new() } else null
    }
    val noTrash = forTrash && now.flag("trash.enabled") == null && features.flag("trash") == null
    if (noTrash || (now == null && features == null && config == null)) problem?.let { throw it }
    return settingsFrom(now, features, config)
}

suspend fun ImmichClient.serverSettings(major: Int?, signedIn: Boolean, forTrash: Boolean = false): ServerSettings = serverSettings(major, signedIn, forTrash) { path ->
    get<JsonObject>(path)
}
