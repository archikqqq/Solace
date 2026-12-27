package com.v2nox.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import hev.htproxy.TProxyService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import java.io.File

class V2NoxVpnService : VpnService() {
    inner class LocalBinder : android.os.Binder() { val service: V2NoxVpnService get() = this@V2NoxVpnService }
    private val localBinder = LocalBinder()

    override fun onBind(intent: Intent): android.os.IBinder? =
        if (intent.action == SERVICE_INTERFACE) super.onBind(intent) else localBinder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_WIDGET_TOGGLE) {
            when (state.value) {
                VpnState.CONNECTED, VpnState.CONNECTING -> stopVpn()
                VpnState.STOPPING -> Unit
                VpnState.DISCONNECTED -> {
                    if (VpnService.prepare(this) != null) {
                        startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.widget_permission_required)))
                        android.widget.Toast.makeText(this, R.string.widget_permission_required, android.widget.Toast.LENGTH_LONG).show()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf(startId)
                    } else {
                        return onStartCommand(Intent(this, V2NoxVpnService::class.java).setAction(ACTION_START), flags, startId)
                    }
                }
            }
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_RECONNECT) {
            serviceScope.launch {
                operationMutex.withLock {
                    val config = runningConfig ?: return@withLock
                    if (destroyed || state.value != VpnState.CONNECTED) return@withLock
                    startVpnInternal(config, reconnect = true)
                }
            }
        }
        if (intent?.action == ACTION_STOP) stopVpn()
        if (intent?.action == ACTION_START) {
            startForeground(NOTIFICATION_ID, buildNotification("Подключение…"))
            serviceScope.launch {
                operationMutex.withLock {
                    if (destroyed) return@withLock
                    try {
                        val repository = ServerRepository(applicationContext)
                        val servers = repository.servers.first()
                        val activeServerId = repository.activeServerId.first()
                        val config = servers.firstOrNull { it.id == activeServerId }
                            ?: run {
                                android.os.Handler(mainLooper).post {
                                    android.widget.Toast.makeText(this@V2NoxVpnService, R.string.widget_no_server, android.widget.Toast.LENGTH_LONG).show()
                                }
                                error("Сначала выберите сервер")
                            }
                        startVpnInternal(config)
                    } catch (exception: Exception) {
                        if (exception is CancellationException) throw exception
                        failVpn(exception.message ?: "Не удалось загрузить активный сервер")
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val state: StateFlow<VpnState> = VpnStateHolder.state
    private val mutableError = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = mutableError.asStateFlow()

    @Volatile
    private var destroyed = false
    private var tunInterface: ParcelFileDescriptor? = null
    private var coreController: CoreController? = null
    private var bridgeConfig: File? = null
    private var geoAssets: File? = null
    private var bridgeStarted = false
    private var bridgeMonitor: Job? = null
    private var runningConfig: ServerConfig? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val repository = ServerRepository(applicationContext)
        serviceScope.launch {
            repository.selection.collect {
                operationMutex.withLock {
                    val running = runningConfig ?: return@withLock
                    val subscriptionId = running.subscriptionId ?: return@withLock
                    if (destroyed || state.value != VpnState.CONNECTED) return@withLock
                    val (saved, selectedId) = repository.selection.first()
                    val replacement = saved.firstOrNull { it.id == running.id }
                        ?: saved.firstOrNull { it.id == selectedId && it.subscriptionId == subscriptionId }
                        ?: return@withLock
                    reloadTunnelIfChanged(running, replacement)
                }
            }
        }
    }

    /** Safe to call from UI code; service operations are serialized on the IO dispatcher. */
    fun startVpn(config: ServerConfig) {
        serviceScope.launch {
            operationMutex.withLock {
                if (!destroyed) startVpnInternal(config)
            }
        }
    }

    internal suspend fun reloadStandaloneIfChanged(selectedId: String): Boolean = operationMutex.withLock {
        val running = runningConfig ?: return@withLock false
        if (destroyed || state.value != VpnState.CONNECTED || running.id != selectedId) return@withLock false
        val latest = ServerRepository(applicationContext).activeServer.first()
            ?.takeIf { it.id == selectedId && it.subscriptionId == null } ?: return@withLock false
        reloadTunnelIfChanged(running, latest)
        check(state.value == VpnState.CONNECTED && runningConfig?.hasSameTunnelConfig(latest) == true) {
            "Не удалось применить конфигурацию"
        }
        true
    }

    private suspend fun reloadTunnelIfChanged(running: ServerConfig, latest: ServerConfig) {
        if (running.id == latest.id && running.hasSameTunnelConfig(latest)) return
        startVpnInternal(latest)
    }

    private suspend fun startVpnInternal(config: ServerConfig, reconnect: Boolean = false) {
        // Validate against Android before tearing down a working connection.
        val builder = Builder()
        val settings: AppearanceSettings
        val applied = try {
            settings = AppearanceRepository(applicationContext).vpnSettings.first()
            settings.splitPolicy().applyTo(packageName) { pkg, allowed ->
                try {
                    if (allowed) builder.addAllowedApplication(pkg) else builder.addDisallowedApplication(pkg)
                    true
                } catch (_: PackageManager.NameNotFoundException) {
                    false
                }
            }
        } catch (exception: Exception) {
            if (exception is CancellationException) throw exception
            val message = if (exception is java.io.IOException) "Не удалось прочитать настройки VPN"
                else exception.message ?: "Не удалось применить список приложений"
            if (runningConfig == null) failVpn(message) else mutableError.value = message
            android.os.Handler(mainLooper).post {
                android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
            }
            return
        }
        if (destroyed || (reconnect && applied == VpnStateHolder.appliedSplitPolicy.value)) return
        releaseTunnel()
        mutableError.value = null
        VpnStateHolder.mutableConnectedSinceMs.value = null
        VpnStateHolder.mutableState.value = VpnState.CONNECTING
        SolaceLogBuffer.append("INFO", "VPN", "Подключение к VPN")
        try {
            startForeground(NOTIFICATION_ID, buildNotification("Подключение…"))
            val session = VpnTunnelConfig.create(config)
            val xray = session.xrayConfig(
                config = config,
                context = this,
                routeRussiaDirect = settings.routeRussiaDirect,
                customDirectRules = settings.customDirectRules,
                customProxyRules = settings.customProxyRules,
                logLevel = settings.xrayLogLevel,
            )
            geoAssets = XrayGeoAssets.prepare(this, xray)
            Libv2ray.initCoreEnv((geoAssets ?: filesDir).absolutePath, "")
            val controller = Libv2ray.newCoreController(coreCallbacks)
            coreController = controller
            controller.startLoop(xray, 0) // HEV, not Xray, owns TUN I/O.
            session.socks.verify()

            val yaml = File.createTempFile("hev-session-", ".yml", cacheDir)
            bridgeConfig = yaml
            yaml.writeText(session.hevConfig())

            val established = builder.setSession(config.name)
                .setMtu(VpnTunnelConfig.MTU)
                .addAddress(VpnTunnelConfig.TUN_IPV4, 32)
                .addAddress(VpnTunnelConfig.TUN_IPV6, 128)
                .addRoute("0.0.0.0", 0)
                .addRoute("::", 0)
                .addDnsServer(VpnTunnelConfig.DNS_IPV4)
                .establish() ?: error("Не удалось создать VPN-интерфейс")
            tunInterface = established
            check(TProxyService.TProxyStartService(yaml.absolutePath, established.fd)) {
                "Не удалось запустить tun2socks"
            }
            bridgeStarted = true
            check(TProxyService.TProxyIsRunning()) { "Мост tun2socks завершился при запуске" }

            runningConfig = config
            VpnStateHolder.appliedSplitPolicy.value = applied
            if (applied.mode != SplitMode.OFF) {
                val label = if (applied.mode == SplitMode.ONLY) "Через VPN" else "Исключено"
                val count = applied.packages.size
                SolaceLogBuffer.append("INFO", "Split", "$label: $count, пропущено: ${settings.splitTunnelApps.size - count}")
            }
            ActiveProxyLatency.start(config.id, session.socks)
            VpnStateHolder.mutableConnectedSinceMs.value = System.currentTimeMillis()
            VpnStateHolder.mutableState.value = VpnState.CONNECTED
            SolaceLogBuffer.append("INFO", "VPN", "Туннель активен")
            updateNotification("Подключено: ${config.name}")
            monitorBridge()
        } catch (exception: Exception) {
            failVpn(exception.message ?: "Не удалось запустить VPN")
        } catch (_: LinkageError) {
            failVpn("Не удалось загрузить нативную библиотеку VPN")
        }
    }

    private fun monitorBridge() {
        bridgeMonitor = serviceScope.launch {
            while (true) {
                delay(1_000)
                operationMutex.withLock {
                    if (destroyed) return@launch
                    if (!TProxyService.TProxyIsRunning()) {
                        failVpn("Мост tun2socks остановился")
                        return@launch
                    }
                }
            }
        }
    }

    /** Safe to call from UI code. */
    fun stopVpn() {
        serviceScope.launch {
            operationMutex.withLock {
                if (!destroyed) stopVpnInternal()
            }
        }
    }

    private fun failVpn(message: String) {
        SolaceLogBuffer.append("ERROR", "VPN", "Ошибка запуска или работы туннеля")
        mutableError.value = message
        stopVpnInternal()
    }

    private fun stopVpnInternal() {
        if (VpnStateHolder.mutableState.value != VpnState.DISCONNECTED) {
            VpnStateHolder.mutableState.value = VpnState.STOPPING
            SolaceLogBuffer.append("INFO", "VPN", "Остановка туннеля")
        }
        releaseTunnel()
        VpnStateHolder.mutableConnectedSinceMs.value = null
        VpnStateHolder.mutableState.value = VpnState.DISCONNECTED
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseTunnel() {
        runningConfig = null
        VpnStateHolder.appliedSplitPolicy.value = null
        ActiveProxyLatency.stop()
        bridgeMonitor?.cancel()
        bridgeMonitor = null
        // HEV borrows the descriptor; join its worker before closing the descriptor.
        if (bridgeStarted) runCatching { TProxyService.TProxyStopService() }
        bridgeStarted = false
        runCatching { tunInterface?.close() }
        tunInterface = null
        runCatching { coreController?.stopLoop() }
        coreController = null
        geoAssets?.deleteRecursively()
        geoAssets = null
        runCatching { bridgeConfig?.delete() }
        bridgeConfig = null
    }

    override fun onRevoke() {
        stopVpn()
    }

    override fun onDestroy() {
        destroyed = true
        serviceScope.launch {
            operationMutex.withLock {
                if (coreController != null) {
                    releaseTunnel()
                    VpnStateHolder.mutableConnectedSinceMs.value = null
                    VpnStateHolder.mutableState.value = VpnState.DISCONNECTED
                }
            }
            serviceScope.cancel()
        }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Solace VPN",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Состояние VPN-подключения" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(status: String): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.solace_icon_monochrome)
            .setContentTitle("Solace")
            .setContentText(status)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(status: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(status))
    }

    companion object {
        // The Xray environment and the HEV worker are process-wide.
        private val operationMutex = Mutex()
        private val coreCallbacks = object : CoreCallbackHandler {
            override fun startup(): Long {
                SolaceLogBuffer.append("INFO", "Xray", "Ядро Xray запущено")
                return 0L
            }
            override fun shutdown(): Long {
                SolaceLogBuffer.append("INFO", "Xray", "Ядро Xray остановлено")
                return 0L
            }
            override fun onEmitStatus(code: Long, message: String?): Long {
                if (!message.isNullOrBlank()) {
                    SolaceLogBuffer.append("CORE", "Xray", "Код состояния: $code")
                }
                return 0L
            }
        }
        const val CHANNEL_ID = "v2nox_vpn"
        const val ACTION_RECONNECT = "com.v2nox.app.action.RECONNECT_VPN"
        const val ACTION_START = "com.v2nox.app.action.START_VPN"
        const val ACTION_STOP = "com.v2nox.app.action.STOP_VPN"
        const val ACTION_WIDGET_TOGGLE = "com.v2nox.app.action.WIDGET_TOGGLE_VPN"
        private const val NOTIFICATION_ID = 2101
    }
}
