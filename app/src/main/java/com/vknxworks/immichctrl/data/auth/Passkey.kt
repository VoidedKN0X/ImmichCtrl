package com.vknxworks.immichctrl.data.auth

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import com.vknxworks.immichctrl.data.api.majorVersion
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Whether the sign-in page offers a passkey. */
enum class PasskeyOffer { NO, NEEDS_DIRECT_ACCESS, YES }

/**
 * A passkey is used on the server's own page in the browser, and belongs to a host name with https. Immich has that page
 * for apps from version 4 on. Custom headers and a client certificate don't go along to the browser.
 */
internal fun passkeyOffer(address: String, version: String?, turnedOn: Boolean, headers: Boolean, clientCert: Boolean): PasskeyOffer {
    val url = address.toHttpUrlOrNull() ?: return PasskeyOffer.NO
    val name = url.host.any { it.isLetter() } && ':' !in url.host
    if (!turnedOn || (majorVersion(version) ?: 0) < 4 || !url.isHttps || !name || url.encodedPath != "/") return PasskeyOffer.NO
    return if (headers || clientCert) PasskeyOffer.NEEDS_DIRECT_ACCESS else PasskeyOffer.YES
}

/** What the browser came back with. */
internal sealed interface PasskeyAnswer {
    data class Code(val code: String) : PasskeyAnswer
    data object Cancelled : PasskeyAnswer
    data object Failed : PasskeyAnswer
    data object TooLate : PasskeyAnswer
}

/**
 * A passkey sign-in that was started and not answered yet. Only in memory: when Android ends the app meanwhile, the
 * sign-in starts again. The server gives its code only together with [verifier], which never leaves this app except in
 * the exchange with that server, so another app that catches the link has nothing to use.
 */
internal class PasskeyAsk(val probe: ServerProbe, val verifier: String, private val startedMs: Long) {
    fun read(code: String?, error: String?, nowMs: Long): PasskeyAnswer = when {
        nowMs - startedMs !in 0..LIMIT_MS -> PasskeyAnswer.TooLate
        !code.isNullOrBlank() -> PasskeyAnswer.Code(code)
        error != null -> PasskeyAnswer.Failed
        else -> PasskeyAnswer.Cancelled
    }

    private companion object {
        /** The page's own question ends after 5 minutes. */
        const val LIMIT_MS = 10 * 60_000L
    }
}

internal fun passkeyPage(baseUrl: String, challenge: String) = "$baseUrl/auth/passkey#codeChallenge=$challenge"

/** The browser that opens [CustomTabsIntent]s here, and whether it can open a page apart from its own sign-ins. */
class PageBrowser(private val packageName: String?, val apart: Boolean) {
    fun open(context: Context, url: String) {
        val tab = CustomTabsIntent.Builder().setShowTitle(true).setEphemeralBrowsingEnabled(apart).build()
        // The browser that was asked, not another one that can't keep the page apart.
        if (packageName != null) tab.intent.setPackage(packageName)
        tab.launchUrl(context, Uri.parse(url))
    }

    companion object {
        fun find(context: Context): PageBrowser {
            val name = CustomTabsClient.getPackageName(context, null)
            return PageBrowser(name, name != null && CustomTabsClient.isEphemeralBrowsingSupported(context, name))
        }
    }
}
