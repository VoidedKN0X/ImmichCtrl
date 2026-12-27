package com.vknxworks.immichctrl.data.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.work.Constraints
import androidx.work.NetworkType

/**
 * For work you started yourself: any network will do, also a Wi-Fi without internet, since the server is often at home.
 * NetworkType.CONNECTED alone waits until Android has reached the internet.
 */
fun anyNetwork(): Constraints = Constraints.Builder().setRequiredNetworkRequest(
    NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(),
    NetworkType.CONNECTED,
).build()

/** A Wi-Fi that wants you to sign in on its own page first: only that page would answer, whatever is asked. */
fun behindSignInPage(context: Context): Boolean = context.getSystemService(ConnectivityManager::class.java)
    ?.run { getNetworkCapabilities(activeNetwork) }?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
