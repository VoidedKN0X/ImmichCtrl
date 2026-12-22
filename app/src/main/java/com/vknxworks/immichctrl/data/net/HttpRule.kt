package com.vknxworks.immichctrl.data.net

import android.content.Context
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Remembers which plain-HTTP addresses were already saved when ImmichCtrl started limiting plain HTTP to
 * private addresses. Those keep working at a public address too (with a warning); every address saved or
 * changed afterwards must be private or use HTTPS. Looked at once, the first time the saved accounts are read
 * by a version that has the rule.
 */
class HttpRule(context: Context) {
    private val sp = context.getSharedPreferences("net_rules", Context.MODE_PRIVATE)

    /** [addresses]: every server and home address saved right now. Only the first call records anything. */
    fun start(addresses: Collection<String>) {
        if (!sp.getBoolean(DONE, false)) {
            val http = addresses.mapNotNull { it.toHttpUrlOrNull() }.filter { !it.isHttps }.map { CleartextPolicy.origin(it) }.toSet()
            sp.edit().putBoolean(DONE, true).putStringSet(LEGACY, http).apply()
        }
        CleartextPolicy.grandfathered = sp.getStringSet(LEGACY, emptySet()).orEmpty().toSet()
    }

    /** An account was removed or its address changed: addresses no longer saved lose the exception. */
    fun keepOnly(addresses: Collection<String>) {
        val still = addresses.mapNotNull { it.toHttpUrlOrNull() }.filter { !it.isHttps }.map { CleartextPolicy.origin(it) }.toSet()
        val kept = sp.getStringSet(LEGACY, emptySet()).orEmpty().filter { it in still }.toSet()
        sp.edit().putBoolean(DONE, true).putStringSet(LEGACY, kept).apply()
        CleartextPolicy.grandfathered = kept
    }

    private companion object {
        const val DONE = "http_rule_v1"
        const val LEGACY = "http_public_legacy"
    }
}
