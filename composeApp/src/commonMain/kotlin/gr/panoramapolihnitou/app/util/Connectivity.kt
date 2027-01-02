package gr.panoramapolihnitou.app.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-wide network reachability. Each platform feeds it from its own monitor
 * (ConnectivityManager on Android, NWPathMonitor on iOS); the UI reads
 * [isOnline] to show the offline banner and to retry once the connection is back.
 * Starts optimistic so nothing flashes "offline" before the first callback.
 */
object Connectivity {
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    fun update(online: Boolean) {
        _isOnline.value = online
    }
}
