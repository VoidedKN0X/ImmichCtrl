package com.vknxworks.immichctrl.data.auth

import com.vknxworks.immichctrl.data.api.AuthType
import org.junit.Assert.assertEquals
import org.junit.Test

class SignInAgainTest {
    private val fresh = Account("https://photos.example.org", "u", "alice@example.org", "Alice", AuthType.PASSKEY, "new")
    private val old = fresh.copy(
        authType = AuthType.PASSWORD, secretEnc = "old", localUrl = "http://192.168.0.10:2283", useLocalUrl = true,
        headers = mapOf("X-Test" to "1"), headersEnc = "sealed", clientCert = "cert",
    )

    @Test fun theConnectionStaysAndTheSignInIsNew() {
        assertEquals(old.copy(authType = AuthType.PASSKEY, secretEnc = "new"), fresh.withConnectionOf(old))
        assertEquals(fresh, fresh.withConnectionOf(null))
    }

    @Test fun headersTypedNowCount() {
        val now = fresh.copy(headers = mapOf("X-Test" to "2")).withConnectionOf(old)
        assertEquals(mapOf("X-Test" to "2"), now.headers)
        assertEquals("encrypted again when it's saved", null, now.headersEnc)
    }

    /** Their key is lost: kept, they would shut the account again right after signing in. */
    @Test fun headersThatCannotBeReadDoNotStay() = assertEquals(null, fresh.withConnectionOf(old.copy(headers = emptyMap())).headersEnc)
}
