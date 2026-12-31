package com.v2nox.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.DnsResolver
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.CancellationSignal
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.InetAddress

internal class NetworkWatcher(
    private val context: Context,
    private val scope: CoroutineScope,
    private val signal: () -> Unit,
) : ConnectivityManager.NetworkCallback() {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private val networks = mutableMapOf<Network, String>()
    private var debounce: Job? = null
    private var dns: CancellationSignal? = null
    private var registered = false
    private var initial = true
    @Volatile var ready = false
        private set

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            scope.launch { powerChanged() }
        }
    }

    @Synchronized fun start() {
        if (registered) return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build()
        connectivity.registerNetworkCallback(request, this)
        registered = true
        ContextCompat.registerReceiver(context, receiver, IntentFilter().apply {
            addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        powerChanged()
    }

    @Synchronized private fun powerChanged() {
        if (!registered) return
        log("idle=${power.isDeviceIdleMode} save=${power.isPowerSaveMode}")
        if (!power.isDeviceIdleMode) changed()
    }

    @Synchronized override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
        if (!registered || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return
        val kind = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            else -> "other"
        }
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val value = "$kind validated=$validated"
        if (networks.put(network, value) != value) {
            scope.launch { log("available $value") }
            if (networks.size > 1) initial = false
            changed(immediate = initial && validated)
        }
    }

    @Synchronized override fun onLost(network: Network) {
        val value = networks.remove(network) ?: return
        initial = false
        scope.launch { log("lost $value") }
        changed()
    }

    private fun changed(immediate: Boolean = false) {
        debounce?.cancel()
        dns?.cancel()
        ready = false
        if (networks.isEmpty()) signal()
        else debounce = scope.launch {
            if (!immediate) delay(2_000)
            synchronized(this@NetworkWatcher) {
                if (!registered || debounce != coroutineContext[Job]) return@launch
                initial = false
                ready = true
                signal()
                val network = connectivity.activeNetwork?.takeIf { it in networks } ?: networks.keys.first()
                // Diagnostic only. Private DNS may be unavailable even with a working tunnel.
                dns = CancellationSignal()
                runCatching {
                    DnsResolver.getInstance().query(network, "www.gstatic.com", DnsResolver.FLAG_NO_CACHE_LOOKUP,
                        { task -> scope.launch { task.run() } }, dns,
                        object : DnsResolver.Callback<List<InetAddress>> {
                            override fun onAnswer(answer: List<InetAddress>, rcode: Int) =
                                log("DNS ok=${answer.isNotEmpty()} rcode=$rcode")
                            override fun onError(error: DnsResolver.DnsException) = log("DNS error=${error.code}")
                        })
                }.onFailure { log("DNS unavailable") }
            }
        }
    }

    @Synchronized fun stop() {
        if (!registered) return
        registered = false
        debounce?.cancel()
        dns?.cancel()
        runCatching { connectivity.unregisterNetworkCallback(this) }
        runCatching { context.unregisterReceiver(receiver) }
        networks.clear()
        initial = true
        ready = false
    }

    private fun log(message: String) = SolaceLogBuffer.append("INFO", "Network", message)
}
