package com.vknxworks.immichctrl.data.auth

import android.content.SharedPreferences
import com.vknxworks.immichctrl.data.api.ImmichClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import java.security.MessageDigest

/**
 * Sign-ins Immich itself has refused, so that nothing in the background sends one again: a server that blocks an address
 * after a few tries would lock you out. It ends with a new sign-in (another mark), or once the app itself got through with
 * the old one. Kept over a restart: the backup and the notices for admins also run without the app being opened.
 */
class RefusedSignIn(private val prefs: SharedPreferences, private val onForget: () -> Unit = {}) {
    /** Called when a sign-in that was refused since the app started got through again. */
    var onAgain: ((ImmichClient) -> Unit)? = null

    fun note(client: ImmichClient) = prefs.edit().putBoolean(mark(client), true).apply()

    fun forget(client: ImmichClient) {
        val was = client.refused
        client.refused = false
        if (prefs.contains(mark(client))) prefs.edit().remove(mark(client)).remove(TOLD).apply()
        onForget()
        if (was) onAgain?.invoke(client)
    }

    fun stands(client: ImmichClient): Boolean = client.refused || prefs.contains(mark(client))

    private val opened = MutableStateFlow(false)

    /** The app is in front of you: that asks once more. */
    fun appOpened() {
        opened.value = true
    }

    /** Returns at once, unless [client] was refused and only something in the background has started the app: then once it is opened. */
    suspend fun untilWorthAsking(client: ImmichClient) {
        if (stands(client)) opened.first { it }
    }

    /** Whether a notification has said it of this sign-in: once is enough. */
    fun isTold(client: ImmichClient): Boolean = prefs.getString(TOLD, null) == mark(client)

    fun told(client: ImmichClient) = prefs.edit().putString(TOLD, mark(client)).apply()

    companion object {
        private const val TOLD = "told"

        /** Never the sign-in itself. */
        internal fun mark(client: ImmichClient): String =
            MessageDigest.getInstance("SHA-256").digest("${client.baseUrl}\n${client.secret}".toByteArray()).joinToString("") { "%02x".format(it) }

        /**
         * What Immich says when it doesn't know the token or the key any more. Its other 401 answers are about something else
         * (the locked folder, a shared link), and what a proxy or a page in between answers has another text.
         */
        private val REFUSALS = setOf("Invalid user token", "Invalid API key")

        internal fun isRefusal(code: Int, message: String?): Boolean = code == 401 && message in REFUSALS
    }
}
