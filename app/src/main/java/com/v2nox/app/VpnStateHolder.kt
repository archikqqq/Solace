package com.v2nox.app

import kotlinx.coroutines.flow.MutableStateFlow

internal data class TunnelStatus(
    val state: VpnState = VpnState.DISCONNECTED,
    val connected: ServerConfig? = null,
    val pendingServerId: String? = null,
    val sinceMs: Long? = null,
    val split: SplitPolicy? = null,
) {
    val connectedServerId get() = connected?.id
}

object VpnStateHolder {
    internal val status = MutableStateFlow(TunnelStatus())
    internal val error = MutableStateFlow<String?>(null)
    internal val state get() = status.value.state
}

internal data class TunnelOptions(
    val split: SplitPolicy,
    val russia: Boolean,
    val direct: String,
    val proxy: String,
    val logLevel: String,
    val dns: String = VpnTunnelConfig.DNS_IPV4,
)

internal fun AppearanceSettings.options(raw: Boolean, split: SplitPolicy = splitPolicy()) =
    if (raw) TunnelOptions(split, false, "", "", "")
    else TunnelOptions(split, routeRussiaDirect, customDirectRules, customProxyRules, xrayLogLevel)

private val retrySeconds = longArrayOf(2, 5, 10, 20, 40, 60)
internal fun retryDelayMs(failures: Int): Long =
    retrySeconds[failures.coerceIn(0, retrySeconds.lastIndex)] * 1000
