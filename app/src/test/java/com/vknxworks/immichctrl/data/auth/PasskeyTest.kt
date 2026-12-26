package com.vknxworks.immichctrl.data.auth

import com.vknxworks.immichctrl.data.api.ServerConfigDto
import com.vknxworks.immichctrl.data.api.ServerFeaturesDto
import org.junit.Assert.assertEquals
import org.junit.Test

class PasskeyTest {
    private fun offer(address: String = "https://photos.example.com", version: String? = "v4.0.1", on: Boolean = true, headers: Boolean = false, cert: Boolean = false) =
        passkeyOffer(address, version, on, headers, cert)

    @Test fun offeredOnlyWhereItCanWork() {
        assertEquals(PasskeyOffer.YES, offer())
        assertEquals(PasskeyOffer.YES, offer("https://photos.example.com:8443", "v5.1.0"))
        assertEquals(PasskeyOffer.NO, offer(on = false))
        for (v in listOf(null, "v2.7.5", "v3.4.3", "unknown")) assertEquals("$v", PasskeyOffer.NO, offer(version = v))
        for (a in listOf("http://photos.example.com", "https://192.0.2.10:2283", "https://[2001:db8::1]", "https://example.com/photos", "photos.example.com"))
            assertEquals(a, PasskeyOffer.NO, offer(a))
    }

    @Test fun headersAndACertificateDoNotGoAlongToTheBrowser() {
        assertEquals(PasskeyOffer.NEEDS_DIRECT_ACCESS, offer(headers = true))
        assertEquals(PasskeyOffer.NEEDS_DIRECT_ACCESS, offer(cert = true))
        assertEquals("nothing to explain where it isn't there anyway", PasskeyOffer.NO, offer(version = "v3.4.3", headers = true))
    }

    private val ask = PasskeyAsk(ServerProbe("https://photos.example.com", features = ServerFeaturesDto(), config = ServerConfigDto(), version = "v4.0.1"), "verifier", 1_000L)

    @Test fun whatTheBrowserCanAnswer() {
        assertEquals(PasskeyAnswer.Code("abc"), ask.read("abc", null, 2_000L))
        assertEquals(PasskeyAnswer.Cancelled, ask.read(null, null, 2_000L))
        assertEquals(PasskeyAnswer.Cancelled, ask.read("", null, 2_000L))
        assertEquals(PasskeyAnswer.Failed, ask.read(null, "Error: x", 2_000L))
        assertEquals(PasskeyAnswer.TooLate, ask.read("abc", null, 1_000L + 11 * 60_000L))
        assertEquals("a clock that went back", PasskeyAnswer.TooLate, ask.read("abc", null, 0L))
    }

    @Test fun thePageGetsOnlyTheChallenge() {
        assertEquals("https://photos.example.com/auth/passkey#codeChallenge=xyz", passkeyPage("https://photos.example.com", "xyz"))
    }
}
