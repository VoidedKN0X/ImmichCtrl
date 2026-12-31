package com.vknxworks.immichctrl.data.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/**
 * Connections that nothing answers on any more. After a change between Wi-Fi and mobile data, or after some minutes
 * without traffic, a kept connection can be gone without anyone saying so. A request sent on it waits until its time is up.
 */
class OldConnections(private val http: OkHttpClient, private val pictures: PictureCalls) {
    /** The kept connections nothing uses now go; the next request makes a new one. Not on the main thread. */
    fun drop() = http.connectionPool.evictAll()

    fun watch(context: Context, scope: CoroutineScope) {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                private val seen = NetworkSeen<Network>()

                override fun onAvailable(network: Network) = act(seen.available(network))

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) =
                    act(seen.carriedBy(network, CARRIERS.filterTo(HashSet()) { caps.hasTransport(it) }))

                private fun act(changed: Boolean) {
                    if (changed) scope.launch(Dispatchers.IO) {
                        // The pictures under way are asked again by themselves (see PictureRetry).
                        pictures.cancelAll()
                        drop()
                    }
                }
            })
        }
    }

    private companion object {
        val CARRIERS = listOf(
            NetworkCapabilities.TRANSPORT_CELLULAR, NetworkCapabilities.TRANSPORT_WIFI, NetworkCapabilities.TRANSPORT_BLUETOOTH,
            NetworkCapabilities.TRANSPORT_ETHERNET, NetworkCapabilities.TRANSPORT_VPN,
        )
    }
}

/**
 * Tells whether the way to the server changed. With a VPN the phone's network stays the VPN when Wi-Fi changes to mobile
 * data under it; only what carries it is another. Signal and speed are reported the same way, and are no change.
 */
internal class NetworkSeen<N : Any> {
    private var network: N? = null
    private var carriers: Set<Int>? = null

    @Synchronized fun available(now: N): Boolean {
        val changed = network != null && network != now
        if (network != now) carriers = null
        network = now
        return changed
    }

    @Synchronized fun carriedBy(now: N, by: Set<Int>): Boolean {
        val other = network != null && network != now
        val changed = other || (carriers != null && carriers != by)
        network = now
        carriers = by
        return changed
    }
}
