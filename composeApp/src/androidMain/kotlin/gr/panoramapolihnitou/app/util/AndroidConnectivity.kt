package gr.panoramapolihnitou.app.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/** Feeds [Connectivity] from the system's default-network callbacks. */
fun startConnectivityMonitor(context: Context) {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
    fun NetworkCapabilities?.hasInternet() =
        this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

    Connectivity.update(cm.getNetworkCapabilities(cm.activeNetwork).hasInternet())
    runCatching {
        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                Connectivity.update(caps.hasInternet())
            }

            override fun onLost(network: Network) {
                Connectivity.update(false)
            }

            override fun onUnavailable() {
                Connectivity.update(false)
            }
        })
    }
}
