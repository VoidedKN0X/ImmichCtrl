package com.vknxworks.immichctrl.data.net

import okhttp3.ConnectionSpec
import okhttp3.TlsVersion

/**
 * Which encryption versions ImmichCtrl speaks: TLS 1.3 and 1.2, never the outdated 1.0 and 1.1 (or SSL), which
 * can be downgraded and broken. Stated here instead of left to library and phone defaults, so it can't
 * change under the app. Plain HTTP stays possible only where the app's own rules allow it.
 */
object TlsPolicy {
    private val VERSIONS = arrayOf(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)

    /** For every OkHttp client the app builds. */
    val SPECS: List<ConnectionSpec> = listOf(
        ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS).tlsVersions(*VERSIONS).build(),
        ConnectionSpec.CLEARTEXT,
    )

    /** For a socket the app opens itself: the ones of [supported] that are TLS 1.2 or newer. */
    fun protocols(supported: Array<String>): Array<String> =
        supported.filter { name -> VERSIONS.any { it.javaName == name } }.toTypedArray()
}
