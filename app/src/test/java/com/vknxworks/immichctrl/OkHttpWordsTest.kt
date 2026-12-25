package com.vknxworks.immichctrl

import com.vknxworks.immichctrl.ui.components.OKHTTP_WORDS
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** OkHttp's own English text, with the server's address, is never shown; ImmichCtrl's own text always is. */
class OkHttpWordsTest {
    @Test fun okHttpsTextIsKnown() {
        for (m in listOf("unexpected end of stream on http://192.168.0.10:2283/...", "stream was reset: CANCEL", "timeout", "Canceled", "Socket closed", "closed"))
            assertTrue(m, OKHTTP_WORDS.containsMatchIn(m))
    }

    @Test fun ownTextStays() {
        for (m in listOf("Blocked a redirect that would resend your sign-in to example.org.", "No space left on device", "The server didn't answer, so it isn't known whether this was carried out."))
            assertFalse(m, OKHTTP_WORDS.containsMatchIn(m))
    }
}
