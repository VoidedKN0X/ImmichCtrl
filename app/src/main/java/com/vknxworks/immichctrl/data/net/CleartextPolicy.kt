package com.vknxworks.immichctrl.data.net

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

/**
 * Plain HTTP is allowed by the platform (many Immich servers live on a home network), so the app
 * enforces it instead: an unencrypted request only goes out to a server address the user chose
 * (an http:// address they typed, or confirmed after HTTPS failed). Everything else must be HTTPS.
 * Installed as a network interceptor, so every redirect hop is checked: an HTTP hop is allowed only
 * when the call itself was started for an allowed HTTP address (so an HTTPS request can never be
 * redirected down to HTTP) and the hop's own address is an allowed one too.
 *
 * And plain HTTP only ever goes to a private address ([PrivateNet]: this phone, the home network, a VPN): the
 * address actually connected to is checked on every hop, before anything is sent, so a name that points at the
 * internet is refused however it was typed. The one exception are addresses that were saved before this rule
 * existed ([grandfathered]): they keep working, and the app warns ([publicHttpInUse]).
 */
object CleartextPolicy {
    private val allowed: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Plain-HTTP addresses saved before the private-addresses rule; set once at start by [HttpRule]. */
    @Volatile var grandfathered: Set<String> = emptySet()

    /** The host of a saved address that is reached over plain HTTP at a public address right now, for the warning. */
    val publicHttpInUse = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    fun origin(url: HttpUrl) = "${url.host.lowercase()}:${url.port}"

    /** Allows plain HTTP to the server at [baseUrl]. No-op for https addresses. */
    fun allowServer(baseUrl: String) {
        val url = baseUrl.toHttpUrlOrNull() ?: return
        if (url.isHttps) return
        allowed += origin(url)
        // A saved public address written as numbers is known to be public without connecting: warn right away.
        refusesPublic(url, null)
    }

    /**
     * Whether plain HTTP to [url] must be refused because it leaves the user's own network. [connected] is the
     * address the connection really goes to (null when it runs through a proxy, then only an address written
     * as numbers can be judged).
     */
    fun refusesPublic(url: HttpUrl, connected: java.net.InetAddress?): Boolean {
        val public = if (connected != null) !PrivateNet.isPrivateAddress(connected) else PrivateNet.literalIsPrivate(url.host) == false
        if (!public) return false
        if (origin(url) in grandfathered) {
            publicHttpInUse.value = url.host
            return false
        }
        return true
    }

    fun isAllowed(url: HttpUrl): Boolean = url.isHttps || origin(url) in allowed

    /** Request tag: the call was moved to the home address, which is where it really starts. */
    class RoutedTo(val url: HttpUrl)

    val interceptor = Interceptor { chain ->
        val url = chain.request().url
        if (!url.isHttps) {
            val original = chain.request().tag(RoutedTo::class.java)?.url ?: chain.call().request().url
            // Every plain-HTTP hop must itself be a server the user chose: an allowed server can't
            // redirect the call to plain HTTP somewhere else.
            if (original.isHttps || !isAllowed(original) || !isAllowed(url)) {
                throw IOException(Strings.str(R.string.blocked_an_unencrypted_http, url.host))
            }
            val route = chain.connection()?.route()
            val direct = route?.proxy?.type() == java.net.Proxy.Type.DIRECT
            if (refusesPublic(url, if (direct) route?.socketAddress?.address else null)) {
                throw PublicHttpRefusedException(url.host, Strings.str(R.string.http_public_refused, url.host))
            }
        }
        chain.proceed(chain.request())
    }
}
