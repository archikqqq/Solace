package com.v2nox.app

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.TrafficStats
import android.net.VpnService
import android.os.IBinder
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

data class MainUiState(
    val vpnState: VpnState = VpnState.DISCONNECTED,
    val activeConfig: ServerConfig? = null,
    val savedConfigs: List<ServerConfig> = emptyList(),
    val subscriptions: List<SubscriptionConfig> = emptyList(),
    val refreshingSubscriptionId: String? = null,
    val isRefreshingAll: Boolean = false,
    val isRefreshingActive: Boolean = false,
    val isAddingSubscription: Boolean = false,
    val isInitialLoading: Boolean = true,
    val errorMessage: String? = null,
    val pingResults: Map<String, Long> = emptyMap(),
    val pingingServerId: String? = null,
    val routeRussiaDirect: Boolean = false,
    val splitTunnelEnabled: Boolean = false,
    val splitTunnelCount: Int = 0,
    val connectedSinceMs: Long? = null,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val sessionDownloadBytes: Long = 0L,
    val sessionUploadBytes: Long = 0L,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val mutableUiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = mutableUiState.asStateFlow()
    private val serverRepository = ServerRepository(application)
    internal val subscriptionRepository = SubscriptionRepository(application)
    private val appearanceRepository = AppearanceRepository(application)

    private val mutablePermissionRequests = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val permissionRequests: SharedFlow<Intent> = mutablePermissionRequests.asSharedFlow()

    private val mutableRefreshMessages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val refreshMessages = mutableRefreshMessages.asSharedFlow()

    private val boundService = MutableStateFlow<V2NoxVpnService?>(null)
    private val service: V2NoxVpnService? get() = boundService.value
    private var boundContext: Context? = null
    private var pendingConfig: ServerConfig? = null
    private var trafficJob: Job? = null

    init {
        viewModelScope.launch {
            VpnStateHolder.state.collect { state ->
                mutableUiState.value = mutableUiState.value.copy(vpnState = state)
                if (state == VpnState.CONNECTED) {
                    startTrafficMonitor()
                } else {
                    stopTrafficMonitor()
                }
            }
        }
        viewModelScope.launch {
            VpnStateHolder.connectedSinceMs.collect { since ->
                mutableUiState.value = mutableUiState.value.copy(connectedSinceMs = since)
            }
        }
        viewModelScope.launch {
            appearanceRepository.settings
                .catch { }
                .collect { settings ->
                    mutableUiState.value = mutableUiState.value.copy(
                        routeRussiaDirect = settings.routeRussiaDirect,
                        splitTunnelEnabled = settings.splitTunnelEnabled,
                        splitTunnelCount = settings.splitTunnelApps.size,
                    )
                }
        }
        viewModelScope.launch {
            subscriptionRepository.subscriptions
                .catch { mutableUiState.value = mutableUiState.value.copy(errorMessage = "Не удалось загрузить подписки") }
                .collect { subscriptions ->
                    mutableUiState.value = mutableUiState.value.copy(subscriptions = subscriptions)
                }
        }
        viewModelScope.launch {
            serverRepository.selection.collect { (configs, activeId) ->
                val current = mutableUiState.value
                val previous = current.savedConfigs.associateBy { it.id }
                val matchingIds = configs.filter { config ->
                    previous[config.id]?.hasSameTunnelConfig(config) == true
                }.mapTo(hashSetOf()) { it.id }
                mutableUiState.value = current.copy(
                    savedConfigs = configs,
                    activeConfig = configs.firstOrNull { it.id == activeId },
                    pingResults = current.pingResults.filterKeys { it in matchingIds },
                    isInitialLoading = false,
                )
            }
        }
    }

    private fun startTrafficMonitor() {
        if (trafficJob?.isActive == true) return
        trafficJob = viewModelScope.launch {
            val uid = Process.myUid()
            var baseRx = TrafficStats.getUidRxBytes(uid).takeIf { it >= 0 } ?: 0L
            var baseTx = TrafficStats.getUidTxBytes(uid).takeIf { it >= 0 } ?: 0L
            var prevRx = baseRx
            var prevTx = baseTx
            while (isActive) {
                delay(1_000L)
                val nowRx = TrafficStats.getUidRxBytes(uid).takeIf { it >= 0 } ?: prevRx
                val nowTx = TrafficStats.getUidTxBytes(uid).takeIf { it >= 0 } ?: prevTx
                val downSpeed = (nowRx - prevRx).coerceAtLeast(0L)
                val upSpeed = (nowTx - prevTx).coerceAtLeast(0L)
                prevRx = nowRx
                prevTx = nowTx
                mutableUiState.value = mutableUiState.value.copy(
                    downloadBytesPerSec = downSpeed,
                    uploadBytesPerSec = upSpeed,
                    sessionDownloadBytes = (nowRx - baseRx).coerceAtLeast(0L),
                    sessionUploadBytes = (nowTx - baseTx).coerceAtLeast(0L),
                )
            }
        }
    }

    private fun stopTrafficMonitor() {
        trafficJob?.cancel()
        trafficJob = null
        mutableUiState.value = mutableUiState.value.copy(
            downloadBytesPerSec = 0L,
            uploadBytesPerSec = 0L,
            sessionDownloadBytes = 0L,
            sessionUploadBytes = 0L,
        )
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val instance = (binder as? V2NoxVpnService.LocalBinder)?.service ?: return
            boundService.value = instance
            viewModelScope.launch {
                instance.state.collect { value -> mutableUiState.value = mutableUiState.value.copy(vpnState = value) }
            }
            viewModelScope.launch {
                instance.error.collect { message ->
                    mutableUiState.value = mutableUiState.value.copy(errorMessage = message)
                }
            }
            pendingConfig?.also { pendingConfig = null; instance.startVpn(it) }
        }
        override fun onServiceDisconnected(name: ComponentName?) { boundService.value = null }
    }

    fun dismissError() {
        mutableUiState.value = mutableUiState.value.copy(errorMessage = null)
    }

    fun setRouteRussiaDirect(enabled: Boolean) {
        mutableUiState.value = mutableUiState.value.copy(routeRussiaDirect = enabled)
        viewModelScope.launch {
            try {
                appearanceRepository.setRouteRussiaDirect(enabled)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                mutableUiState.value = mutableUiState.value.copy(errorMessage = "Не удалось сохранить настройку маршрутизации")
            }
        }
    }

    fun importFromClipboard(text: String) {
        if (isSubscriptionUrl(text)) {
            addSubscription(text.trim())
            return
        }
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                runCatching { parseProfileImport(text) }
            }
            finishProfileImport(result)
        }
    }

    private fun finishProfileImport(result: Result<List<ServerConfig>>) {
        result
            .onSuccess { parsed ->
                val existing = mutableUiState.value.savedConfigs
                val identities = existing.map { it.identityKey }.toMutableSet()
                val added = parsed.filter { identities.add(it.identityKey) }
                if (added.isNotEmpty()) {
                    val shouldActivate = mutableUiState.value.activeConfig == null
                    mutableUiState.value = mutableUiState.value.copy(
                        savedConfigs = existing + added,
                        activeConfig = mutableUiState.value.activeConfig ?: added.first(),
                        errorMessage = null,
                    )
                    viewModelScope.launch {
                        added.forEach { serverRepository.saveServer(it) }
                        if (shouldActivate && serverRepository.activeServerId.first() == null) {
                            serverRepository.setActiveServerId(added.first().id)
                        }
                    }
                }
            }
            .onFailure { mutableUiState.value = mutableUiState.value.copy(errorMessage = it.message ?: "Не удалось прочитать конфигурацию") }
    }

    fun addSubscription(url: String) {
        if (mutableUiState.value.isAddingSubscription) return
        mutableUiState.value = mutableUiState.value.copy(isAddingSubscription = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val subscription = subscriptionRepository.add(url).getOrThrow()
                if (serverRepository.activeServerId.first() == null) {
                    serverRepository.servers.first().firstOrNull { it.subscriptionId == subscription.id }?.let {
                        serverRepository.setActiveServerId(it.id)
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                mutableUiState.value = mutableUiState.value.copy(
                    errorMessage = e.message ?: "Не удалось добавить подписку",
                )
            } finally {
                mutableUiState.value = mutableUiState.value.copy(isAddingSubscription = false)
            }
        }
    }

    fun refreshActiveConfig() {
        val state = mutableUiState.value
        val config = state.activeConfig ?: return
        if (state.isRefreshingActive || state.isRefreshingAll || state.refreshingSubscriptionId != null ||
            state.pingingServerId != null
        ) return
        val subscriptionId = config.subscriptionId
        mutableUiState.value = state.copy(
            isRefreshingActive = true,
            refreshingSubscriptionId = subscriptionId,
            pingingServerId = if (subscriptionId == null) config.id else null,
        )
        viewModelScope.launch {
            try {
                val message = if (subscriptionId != null) {
                    subscriptionRepository.update(subscriptionId).getOrThrow()
                    val count = serverRepository.servers.first().count { it.subscriptionId == subscriptionId }
                    "Подписка обновлена · серверов: $count"
                } else {
                    val runningService = service ?: if (ActiveProxyLatency.isActive(config.id)) {
                        bindVpnService(getApplication<Application>())
                        withTimeoutOrNull(1_500) { boundService.filterNotNull().first() }
                    } else null
                    val matchesTunnel = runningService?.reloadStandaloneIfChanged(config.id)
                        ?: ActiveProxyLatency.isActive(config.id)
                    val result = if (matchesTunnel) serverRepository.measurePing(config)
                    else measureTcpLatency(config)
                    val current = mutableUiState.value
                    if (current.savedConfigs.any { it.id == config.id && it.hasSameTunnelConfig(config) }) {
                        mutableUiState.value = current.copy(pingResults = current.pingResults + (config.id to result))
                    }
                    if (result >= 0) "Сервер отвечает · $result мс" else "Сервер недоступен"
                }
                mutableRefreshMessages.tryEmit(message)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableRefreshMessages.tryEmit(if (subscriptionId != null) "Не удалось обновить подписку" else "Не удалось проверить сервер")
            } finally {
                val current = mutableUiState.value
                mutableUiState.value = current.copy(
                    isRefreshingActive = false,
                    refreshingSubscriptionId = null,
                    pingingServerId = if (subscriptionId == null) null else current.pingingServerId,
                )
            }
        }
    }

    fun refreshSubscription(id: String) {
        if (mutableUiState.value.refreshingSubscriptionId != null) return
        mutableUiState.value = mutableUiState.value.copy(refreshingSubscriptionId = id, errorMessage = null)
        viewModelScope.launch {
            try {
                subscriptionRepository.update(id).getOrThrow()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                mutableUiState.value = mutableUiState.value.copy(
                    errorMessage = e.message ?: "Не удалось обновить подписку",
                )
            } finally {
                mutableUiState.value = mutableUiState.value.copy(refreshingSubscriptionId = null)
            }
        }
    }

    fun refreshAllSubscriptions() {
        val subs = mutableUiState.value.subscriptions
        if (subs.isEmpty() || mutableUiState.value.isRefreshingAll || mutableUiState.value.refreshingSubscriptionId != null) return
        mutableUiState.value = mutableUiState.value.copy(isRefreshingAll = true, errorMessage = null)
        viewModelScope.launch {
            try {
                for (sub in subs) {
                    mutableUiState.value = mutableUiState.value.copy(refreshingSubscriptionId = sub.id)
                    subscriptionRepository.update(sub.id)
                }
            } finally {
                mutableUiState.value = mutableUiState.value.copy(
                    refreshingSubscriptionId = null,
                    isRefreshingAll = false,
                )
            }
        }
    }

    fun deleteSubscription(id: String) {
        viewModelScope.launch {
            try {
                subscriptionRepository.remove(id)
                mutableUiState.value = mutableUiState.value.copy(errorMessage = null)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                mutableUiState.value = mutableUiState.value.copy(errorMessage = "Не удалось удалить подписку. Попробуйте ещё раз.")
            }
        }
    }

    fun selectConfig(config: ServerConfig) {
        val selected = mutableUiState.value.savedConfigs.firstOrNull { it.identityKey == config.identityKey } ?: return
        mutableUiState.value = mutableUiState.value.copy(activeConfig = selected, errorMessage = null)
        viewModelScope.launch { serverRepository.setActiveServerId(selected.id) }
    }

    fun updateConfig(updated: ServerConfig) {
        val current = mutableUiState.value
        mutableUiState.value = current.copy(
            savedConfigs = current.savedConfigs.map { if (it.id == updated.id) updated else it },
            activeConfig = if (current.activeConfig?.id == updated.id) updated else current.activeConfig,
            errorMessage = null,
        )
        viewModelScope.launch { serverRepository.saveServer(updated) }
    }

    fun refreshPing() {
        val state = mutableUiState.value
        val config = state.activeConfig ?: return
        if (state.vpnState != VpnState.CONNECTED || state.pingingServerId != null) return
        mutableUiState.value = state.copy(pingingServerId = config.id)
        viewModelScope.launch {
            try {
                val result = serverRepository.measurePing(config)
                val current = mutableUiState.value
                if (current.savedConfigs.any { it.id == config.id && it.hasSameTunnelConfig(config) }) {
                    mutableUiState.value = current.copy(pingResults = current.pingResults + (config.id to result))
                }
            } finally {
                mutableUiState.value = mutableUiState.value.copy(pingingServerId = null)
            }
        }
    }

    fun pingServer(config: ServerConfig) {
        val state = mutableUiState.value
        if (state.pingingServerId != null) return
        mutableUiState.value = state.copy(pingingServerId = config.id)
        viewModelScope.launch {
            try {
                val result = if (state.vpnState == VpnState.CONNECTED && state.activeConfig?.id == config.id) {
                    serverRepository.measurePing(config)
                } else {
                    measureTcpLatency(config)
                }
                val current = mutableUiState.value
                if (current.savedConfigs.any { it.id == config.id && it.hasSameTunnelConfig(config) }) {
                    mutableUiState.value = current.copy(pingResults = current.pingResults + (config.id to result))
                }
            } finally {
                mutableUiState.value = mutableUiState.value.copy(pingingServerId = null)
            }
        }
    }

    fun pingAllServers() {
        val state = mutableUiState.value
        if (state.savedConfigs.isEmpty() || state.pingingServerId != null) return
        viewModelScope.launch {
            for (config in state.savedConfigs) {
                mutableUiState.value = mutableUiState.value.copy(pingingServerId = config.id)
                val result = if (mutableUiState.value.vpnState == VpnState.CONNECTED &&
                    mutableUiState.value.activeConfig?.id == config.id
                ) {
                    serverRepository.measurePing(config)
                } else {
                    measureTcpLatency(config)
                }
                val current = mutableUiState.value
                if (current.savedConfigs.any { it.id == config.id && it.hasSameTunnelConfig(config) }) {
                    mutableUiState.value = current.copy(pingResults = current.pingResults + (config.id to result))
                }
            }
            mutableUiState.value = mutableUiState.value.copy(pingingServerId = null)
        }
    }

    private suspend fun measureTcpLatency(config: ServerConfig): Long = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val started = System.nanoTime()
        runCatching {
            java.net.Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress(config.address, config.port), 3_000)
            }
            ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
        }.getOrDefault(-1L).also { serverRepository.recordPing(config, it) }
    }

    fun renameConfig(config: ServerConfig, name: String) {
        val trimmed = name.trim().takeIf { it.isNotEmpty() } ?: return
        val current = mutableUiState.value
        val existing = current.savedConfigs.firstOrNull { it.id == config.id } ?: return
        val renamed = existing.copy(name = trimmed)
        mutableUiState.value = current.copy(
            savedConfigs = current.savedConfigs.map { if (it.id == renamed.id) renamed else it },
            activeConfig = if (current.activeConfig?.id == renamed.id) renamed else current.activeConfig,
        )
        viewModelScope.launch { serverRepository.saveServer(renamed) }
    }

    fun deleteConfig(config: ServerConfig) {
        val current = mutableUiState.value
        val updated = current.savedConfigs.filterNot { it.id == config.id }
        mutableUiState.value = current.copy(savedConfigs = updated, activeConfig = if (current.activeConfig?.id == config.id) updated.firstOrNull() else current.activeConfig)
        viewModelScope.launch {
            serverRepository.removeServer(config.id)
            if (current.activeConfig?.id == config.id) {
                serverRepository.setActiveServerId(updated.firstOrNull()?.id)
            }
        }
    }

    fun toggleVpn(context: Context) {
        val state = mutableUiState.value
        if (state.vpnState == VpnState.CONNECTED || state.vpnState == VpnState.CONNECTING) {
            if (service != null) service?.stopVpn() else context.startService(Intent(context, V2NoxVpnService::class.java).setAction(V2NoxVpnService.ACTION_STOP))
            return
        }
        val config = state.activeConfig ?: run {
            mutableUiState.value = state.copy(errorMessage = "Сначала выберите сервер")
            return
        }
        pendingConfig = config
        val permissionIntent = VpnService.prepare(context)
        if (permissionIntent != null) mutablePermissionRequests.tryEmit(permissionIntent)
        else onVpnPermissionResult(context, granted = true)
    }

    fun onVpnPermissionResult(context: Context, granted: Boolean) {
        if (!granted) {
            pendingConfig = null
            mutableUiState.value = mutableUiState.value.copy(errorMessage = "Разрешение VPN не предоставлено")
            return
        }
        val intent = Intent(context, V2NoxVpnService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        val running = service
        if (running == null) bindVpnService(context)
        else pendingConfig?.also { running.startVpn(it); pendingConfig = null }
    }

    private fun bindVpnService(context: Context) {
        if (boundContext != null) return
        val app = context.applicationContext
        if (app.bindService(Intent(app, V2NoxVpnService::class.java), connection, Context.BIND_AUTO_CREATE)) {
            boundContext = app
        }
    }

    override fun onCleared() {
        boundContext?.unbindService(connection)
        boundContext = null
        super.onCleared()
    }
}

/** Imports the share-link formats commonly used by Xray-compatible clients. */
object ServerLinkParser {
    private val supportedSchemes = setOf("vless", "vmess", "trojan", "ss", "shadowsocks", "hysteria2", "hy2", "tuic", "wireguard")

    fun parse(text: String): ServerConfig {
        val link = text.trim().lineSequence().map(String::trim).firstOrNull { candidate ->
            candidate.substringBefore("://").lowercase() in supportedSchemes && "://" in candidate
        } ?: error("В буфере не найдена поддерживаемая ссылка Xray")
        val scheme = link.substringBefore("://").lowercase()
        val protocol = when (scheme) {
            "ss", "shadowsocks" -> "SHADOWSOCKS"
            "hy2", "hysteria2" -> "HYSTERIA2"
            else -> scheme.uppercase()
        }
        val parts = when (scheme) {
            "vmess" -> parseVmess(link)
            "ss", "shadowsocks" -> parseShadowsocks(link)
            else -> parseUri(link)
        }
        val (host, port) = parts.host to parts.port
        require(host.isNotBlank()) { "В конфигурации отсутствует адрес сервера" }
        require(port in 1..65535) { "Некорректный порт сервера" }
        val name = parts.name?.takeIf(String::isNotBlank) ?: host
        val security = parts.values["security"] ?: when (scheme) {
            "trojan", "hysteria2", "hy2", "tuic" -> "tls"
            else -> null
        }
        return ServerConfig(UUID.randomUUID().toString(), name, host, port, link, security, protocol)
    }

    internal data class LinkParts(
        val host: String,
        val port: Int,
        val name: String?,
        val values: Map<String, String>,
        val username: String? = null,
        val password: String? = null,
    )

    internal fun parseRawLink(link: String): LinkParts = when (link.substringBefore("://").lowercase()) {
        "vmess" -> parseVmess(link)
        "ss", "shadowsocks" -> parseShadowsocks(link)
        else -> parseUri(link)
    }

    private fun parseUri(link: String): LinkParts {
        val uri = java.net.URI(LinkUtils.fixIllegalUrl(link))
        val values = decodeQuery(uri.rawQuery)
        val userInfo = uri.rawUserInfo?.let(::decode)
        return LinkParts(
            host = uri.host ?: error("В конфигурации отсутствует адрес сервера"),
            port = uri.port,
            name = uri.rawFragment?.let(::decode),
            values = values,
            username = userInfo?.substringBefore(':'),
            password = userInfo?.substringAfter(':', missingDelimiterValue = "")?.takeIf { ':' in userInfo },
        )
    }

    private fun parseVmess(link: String): LinkParts {
        val payload = link.substringAfter("://").substringBefore('#')
        val json = runCatching { decodeBase64(payload) }.getOrElse { error("Некорректная VMess-ссылка") }
        val item = runCatching { org.json.JSONObject(json) }.getOrElse { error("Некорректные данные VMess") }
        val values = buildMap {
            put("id", item.optString("id"))
            put("aid", item.optString("aid", "0"))
            put("scy", item.optString("scy", item.optString("security", "auto")))
            put("net", item.optString("net", "tcp"))
            put("type", item.optString("type", "none"))
            put("host", item.optString("host"))
            put("path", item.optString("path"))
            put("tls", item.optString("tls"))
            put("sni", item.optString("sni"))
            put("fp", item.optString("fp"))
        }
        val host = item.optString("add").takeIf(String::isNotBlank) ?: error("В конфигурации VMess отсутствует адрес сервера")
        val port = item.optString("port").toIntOrNull() ?: error("Некорректный порт сервера")
        return LinkParts(host, port, item.optString("ps").takeIf(String::isNotBlank), values)
    }

    private fun parseShadowsocks(link: String): LinkParts {
        val sanitized = LinkUtils.fixIllegalUrl(link)
        val body = sanitized.substringAfter("://").substringBefore('#')
        val userAt = body.lastIndexOf('@')
        val userInfo: String
        val server: String
        if (userAt >= 0) {
            userInfo = body.substring(0, userAt)
            server = body.substring(userAt + 1)
        } else {
            val decoded = runCatching { decodeBase64(body) }.getOrElse { error("Некорректная Shadowsocks-ссылка") }
            val split = decoded.lastIndexOf('@')
            require(split > 0) { "В Shadowsocks-ссылке отсутствуют параметры шифрования" }
            userInfo = decoded.substring(0, split)
            server = decoded.substring(split + 1)
        }
        val credentials = runCatching { decodeBase64(userInfo) }.getOrDefault(decode(userInfo))
        val colon = credentials.indexOf(':')
        require(colon > 0) { "Некорректные параметры Shadowsocks" }
        val uri = java.net.URI(LinkUtils.fixIllegalUrl("ss://$server"))
        val fragment = sanitized.substringAfter('#', "").takeIf(String::isNotBlank)?.let(::decode)
        return LinkParts(
            host = uri.host ?: error("В конфигурации отсутствует адрес сервера"),
            port = uri.port,
            name = fragment,
            values = mapOf("method" to credentials.substring(0, colon)),
            username = credentials.substring(0, colon),
            password = credentials.substring(colon + 1),
        )
    }

    private fun decodeQuery(query: String?): Map<String, String> = query.orEmpty()
        .split('&').mapNotNull { entry ->
            if (entry.isBlank()) return@mapNotNull null
            val split = entry.split('=', limit = 2)
            decode(split[0]) to decode(split.getOrElse(1) { "" })
        }.toMap()

    private fun decode(value: String): String = java.net.URLDecoder.decode(value.replace("+", "%2B"), Charsets.UTF_8.name())

    private fun decodeBase64(value: String): String {
        val normalized = value.replace('-', '+').replace('_', '/')
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        return String(java.util.Base64.getDecoder().decode(padded), Charsets.UTF_8)
    }
}

/** Kept as a source-compatible alias for clients which used the original parser name. */
@Deprecated("Use ServerLinkParser")
object VlessParser {
    fun parse(text: String): ServerConfig = ServerLinkParser.parse(text)
}
