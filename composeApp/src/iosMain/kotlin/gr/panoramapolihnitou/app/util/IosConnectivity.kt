package gr.panoramapolihnitou.app.util

import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_get_main_queue

private var started = false

/** Feeds [Connectivity] from an NWPathMonitor (started once). */
fun startConnectivityMonitor() {
    if (started) return
    started = true
    val monitor = nw_path_monitor_create()
    nw_path_monitor_set_update_handler(monitor) { path ->
        Connectivity.update(nw_path_get_status(path) == nw_path_status_satisfied)
    }
    nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
    nw_path_monitor_start(monitor)
}
