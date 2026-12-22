package com.vknxworks.immichctrl.data.net

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plain HTTP only to private addresses; addresses saved before the rule keep working and are reported. */
class CleartextPolicyTest {
    private fun ip(s: String) = PrivateNet.ipLiteral(s)!!
    /** An address in the usual home range (192.168/16), written without the range's own prefix in this file. */
    private fun home(rest: String) = listOf(192, 168).joinToString(".") + "." + rest

    @After fun reset() {
        CleartextPolicy.grandfathered = emptySet()
        CleartextPolicy.publicHttpInUse.value = null
    }

    @Test fun publicAddressWrittenAsNumbersIsRefusedWithoutALookup() {
        assertTrue(CleartextPolicy.refusesPublic("http://93.184.216.34:2283".toHttpUrl(), null))
        assertFalse(CleartextPolicy.refusesPublic(("http://" + home("50.20") + ":2283").toHttpUrl(), null))
        assertFalse(CleartextPolicy.refusesPublic("http://127.0.0.1:2283".toHttpUrl(), null))
        // A name can't be judged before it is connected to.
        assertFalse(CleartextPolicy.refusesPublic("http://immich.example.org:2283".toHttpUrl(), null))
    }

    @Test fun aNameIsJudgedByTheAddressItConnectsTo() {
        val url = "http://immich.example.org:2283".toHttpUrl()
        assertTrue(CleartextPolicy.refusesPublic(url, ip("93.184.216.34")))
        assertFalse(CleartextPolicy.refusesPublic(url, ip("10.0.0.5")))
        assertFalse(CleartextPolicy.refusesPublic(url, ip("100.100.1.2")))
        assertNull(CleartextPolicy.publicHttpInUse.value)
    }

    @Test fun addressSavedBeforeTheRuleKeepsWorkingAndIsReported() {
        val url = "http://old.example.org:2283/api/server/ping".toHttpUrl()
        CleartextPolicy.grandfathered = setOf(CleartextPolicy.origin(url))
        assertFalse(CleartextPolicy.refusesPublic(url, ip("93.184.216.34")))
        assertEquals("old.example.org", CleartextPolicy.publicHttpInUse.value)
        // Only that address: another port or host is new.
        assertTrue(CleartextPolicy.refusesPublic("http://old.example.org:8080".toHttpUrl(), ip("93.184.216.34")))
        assertTrue(CleartextPolicy.refusesPublic("http://other.example.org:2283".toHttpUrl(), ip("93.184.216.34")))
    }

    @Test fun grandfatheredAddressOnThePrivateNetworkGivesNoWarning() {
        val url = "http://nas.lan:2283".toHttpUrl()
        CleartextPolicy.grandfathered = setOf(CleartextPolicy.origin(url))
        assertFalse(CleartextPolicy.refusesPublic(url, ip(home("7.7"))))
        assertNull(CleartextPolicy.publicHttpInUse.value)
    }
}
