package com.vknxworks.immichctrl.data.api

import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerSettingsTest {
    companion object {
        /** Everything the other way round than the app's own defaults, so that a value that isn't read shows. */
        const val CONFIG = """{"ffmpeg":{"realtime":{"enabled":true}},"machineLearning":{"enabled":true,"clip":{"enabled":true},"duplicateDetection":{"enabled":true},
            "facialRecognition":{"enabled":true,"minFaces":3},"ocr":{"enabled":true}},"map":{"enabled":true,"darkStyle":"d","lightStyle":"l"},"oauth":{"enabled":true,"autoLaunch":true,"buttonText":"b"},
            "passkey":{"enabled":true},"passwordLogin":{"enabled":false},"reverseGeocoding":{"enabled":true},"server":{"externalDomain":"https://photos.example.org","loginPageMessage":"m"},"trash":{"enabled":false,"days":7}}"""
        const val FEATURES = """{"smartSearch":true,"facialRecognition":true,"duplicateDetection":true,"map":true,"reverseGeocoding":true,"search":true,"trash":false,"oauth":true,"oauthAutoLaunch":true,"ocr":true,"passwordLogin":false,"realtimeTranscoding":true}"""
        const val OLD = """{"externalDomain":"https://photos.example.org","loginPageMessage":"m","oauthButtonText":"b","trashDays":7,"mapDarkStyleUrl":"d","mapLightStyleUrl":"l"}"""
        fun json(s: String): JsonObject = ApiJson.parseToJsonElement(s).jsonObject
        fun sample(path: String): JsonObject = when (path) {
            "/config" -> json(CONFIG)
            // What everybody may see: no trash, no search, no external domain.
            "/public/config" -> JsonObject(json(CONFIG).filterKeys { it in setOf("ffmpeg", "map", "oauth", "passkey", "passwordLogin") } + ("server" to json("""{"loginPageMessage":"m"}""")))
            "/server/features" -> json(FEATURES)
            "/server/config" -> json(OLD)
            else -> error(path)
        }
    }

    private fun without(o: JsonObject, path: String): JsonObject {
        val k = path.substringBefore('.')
        return if ('.' !in path) JsonObject(o - k) else JsonObject(o + (k to without(o.getValue(k).jsonObject, path.substringAfter('.'))))
    }

    private val none: suspend (String) -> JsonObject = { throw ApiException("", 404, noSuchRoute = true) }
    private fun ask(major: Int?, signedIn: Boolean = true, answer: suspend (String) -> JsonObject): Pair<ServerSettings, List<String>> {
        val asked = ArrayList<String>()
        return runBlocking { serverSettings(major, signedIn) { asked += it; answer(it) } } to asked
    }

    @Test fun bothWaysSayTheSame() {
        val new = settingsFrom(sample("/config"), null, null)
        val old = settingsFrom(null, sample("/server/features"), sample("/server/config"))
        assertEquals(old.features, new.features); assertEquals(old.config, new.config)
        assertEquals(true, new.passkeys); assertNull(old.passkeys)
        assertFalse(new.features.trash); assertEquals(7, new.config.trashDays); assertFalse(new.features.passwordLogin)
    }

    /** Every field on its own: gone from the new answer it comes from the old one, gone from both it does no harm. */
    @Test fun aFieldThatIsGoneIsLookedUpInTheOldAnswer() {
        val full = settingsFrom(sample("/config"), null, null)
        for (path in listOf("trash", "trash.enabled", "trash.days", "machineLearning.enabled", "machineLearning.clip", "machineLearning.ocr.enabled", "machineLearning.duplicateDetection",
            "map.enabled", "map.darkStyle", "oauth", "oauth.buttonText", "passwordLogin", "server.externalDomain", "server.loginPageMessage")) {
            val now = without(sample("/config"), path)
            assertFalse(path, saysEverything(now, true))
            val (s, asked) = ask(4) { if (it == "/config") now else sample(it) }
            assertEquals(path, full.features to full.config, s.features to s.config)
            assertEquals(listOf("/config", "/server/features", "/server/config"), asked)
        }
        val (gone, _) = ask(5) { if (it == "/config") without(without(sample("/config"), "trash"), "passwordLogin") else none(it) }
        assertTrue("never a trash that is off", gone.features.trash); assertTrue(gone.features.passwordLogin)
        // A field that means something else by now is not read as one that is off.
        assertTrue(settingsFrom(json("""{"trash":{"enabled":"no"}}"""), null, null).features.trash)
        assertTrue(settingsFrom(json("""{"trash":false}"""), null, null).features.trash)
    }

    @Test fun whichWayIsAsked() {
        assertEquals(listOf("/config"), ask(4) { sample(it) }.second)
        assertEquals(listOf("/public/config"), ask(4, false) { sample(it) }.second)
        assertEquals(listOf("/server/features", "/server/config"), ask(3) { sample(it) }.second)
        assertEquals(listOf("/server/features", "/server/config"), ask(null) { sample(it) }.second)
        // The old way is gone, and the version isn't known or was an older one: the new way after all.
        for (major in listOf(null, 3)) {
            val (s, asked) = ask(major) { if (it.startsWith("/server/")) none(it) else sample(it) }
            assertEquals(listOf("/server/features", "/server/config", "/config"), asked)
            assertFalse(s.features.trash)
        }
        // A server that says 4 and doesn't know the new way.
        assertFalse(ask(4) { if (it == "/config") none(it) else sample(it) }.first.features.trash)
    }

    @Test fun anApiKeyThatMayNotReadIt() {
        val (s, asked) = ask(4) { if (it == "/config") throw ApiException("not allowed", 403) else sample(it) }
        assertEquals(listOf("/config", "/public/config", "/server/features", "/server/config"), asked)
        assertFalse(s.features.trash); assertTrue(s.features.smartSearch); assertEquals("https://photos.example.org", s.config.externalDomain)
    }

    @Test fun aPageOrNoAnswerIsNotTheOtherWay() {
        for (e in listOf(WebPageException("page"), IOException("none"), ApiException("a page", 404), ApiException("broken", 500), IllegalArgumentException("not json"))) {
            val asked = ArrayList<String>()
            assertTrue(runCatching { runBlocking { serverSettings(4, true) { asked += it; throw e } } }.isFailure)
            assertEquals(listOf("/config"), asked)
            asked.clear()
            assertTrue(runCatching { runBlocking { serverSettings(3, true) { asked += it; throw e } } }.isFailure)
            assertEquals(listOf("/server/features", "/server/config"), asked)
        }
        // One of the two old answers is enough for what is in it.
        assertFalse(ask(3) { if (it == "/server/config") throw IOException() else sample(it) }.first.features.trash)
    }

    @Test fun beforeDeletingTheTrashHasToBeKnown() {
        fun asked(major: Int, forTrash: Boolean = true, answer: (String) -> JsonObject) = runCatching { runBlocking { serverSettings(major, true, forTrash) { answer(it) } } }
        for (major in listOf(3, 4)) {
            // Only the part about the trash doesn't come: at the start that is no error, before deleting it is.
            val broken = { path: String -> if (path == "/config") throw ApiException("no", 403) else if (path == "/server/config") sample(path) else throw IOException("none") }
            assertTrue(asked(major, answer = broken).isFailure)
            assertFalse(asked(major, answer = { sample(it) }).getOrThrow().features.trash)
        }
        assertTrue(asked(3, forTrash = false) { if (it == "/server/config") sample(it) else throw IOException("none") }.isSuccess)
        // A server that never says it: as before, not taken for off.
        assertTrue(asked(3) { JsonObject(emptyMap()) }.getOrThrow().features.trash)
    }

    @Test fun deletingIsForGoodWhereTheTrashIsOff() {
        assertTrue(forGood(asked = false, anyOnServer = true, serverTrash = false))
        assertFalse(forGood(asked = false, anyOnServer = true, serverTrash = true))
        // Photos that are only on the phone go to the phone's trash, whatever the server has.
        assertFalse(forGood(asked = false, anyOnServer = false, serverTrash = false))
        assertTrue(forGood(asked = true, anyOnServer = true, serverTrash = true))
    }
}
