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
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import hev.htproxy.TProxyService
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import java.io.File

class V2NoxVpnService : VpnService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository by lazy { ServerRepository(applicationContext) }
    private val settings by lazy { AppearanceRepository(applicationContext).vpnSettings }
    private val watcher by lazy { NetworkWatcher(this, scope) { wake.trySend(Unit) } }
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val status get() = VpnStateHolder.status.value
    private val intentFile by lazy { File(noBackupFilesDir, "vpn-requested") }
    private var worker: Job? = null
    private var stopping: Job? = null
    private var active: Tunnel? = null
    private var tun: ParcelFileDescriptor? = null
    private var bridgeStarted = false
    private var failures = 0
    private var retryAt = 0L
    private var nextProbe = 0L
    private var rejected: Pair<ServerConfig, TunnelOptions>? = null
    @Volatile private var destroyed = false
    @Volatile private var requested = false
    @Volatile private var lastStart = 0
    private val explicitReload = java.util.concurrent.atomic.AtomicBoolean()

    private class Tunnel(
        val config: ServerConfig,
        val options: TunnelOptions,
        val session: VpnTunnelConfig,
        val core: CoreController,
        val yaml: File,
        val geo: File?,
        val callbacks: Callbacks,
    ) {
        fun close() {
            callbacks.retired = true
            runCatching { timed("Xray.stopLoop") { core.stopLoop() } }
            yaml.delete()
        }
    }

    private class Callbacks(val signal: () -> Unit) : CoreCallbackHandler {
        @Volatile var retired = false
        @Volatile var stopped = false
        override fun startup() = 0L
        override fun shutdown(): Long {
            if (!retired) {
                stopped = true
                signal()
            }
            return 0L
        }
        override fun onEmitStatus(code: Long, message: String?) = 0L
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        scope.launch { log("service create") }
    }

    @Synchronized override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStart = startId
        val action = intent?.action
        val systemStart = action == SERVICE_INTERFACE || action == null
        startForeground(NOTIFICATION_ID, buildNotification(
            if (action == ACTION_STOP) VpnState.STOPPING.label else VpnState.CONNECTING.label))
        when {
            action == ACTION_STOP -> stopRequested()
            action == ACTION_RECONNECT && !requested -> stopRequested()
            action == ACTION_START || action == ACTION_RECONNECT || systemStart -> {
                if (requested) {
                    explicitReload.set(true)
                    wake.trySend(Unit)
                } else {
                    requested = true
                    val cleanup = stopping
                    worker = scope.launch {
                        cleanup?.join()
                        ensureActive()
                        runSession(systemStart, action == null)
                    }
                }
            }
            else -> stopRequested()
        }
        return START_NOT_STICKY
    }

    private suspend fun serialized(block: suspend () -> Unit) {
        val start = SystemClock.elapsedRealtime()
        log("operationMutex wait")
        operationMutex.withLock {
            log("operationMutex acquired ms=${SystemClock.elapsedRealtime() - start}")
            block()
        }
    }

    private suspend fun runSession(systemStart: Boolean, nullIntent: Boolean) {
        try {
            serialized {
                if (systemStart && !isAlwaysOn && (!nullIntent || !intentFile.exists())) {
                    stopRequested()
                    return@serialized
                }
                if (prepare(this) != null) throw SecurityException()
                if (repository.activeServer.first() == null) throw NoProfile()
                intentFile.writeText("1")
                cacheDir.listFiles()?.filter { it.name.startsWith("hev-session-") && it.extension == "yml" }
                    ?.forEach { it.delete() }
                log("service start alwaysOn=$isAlwaysOn system=$systemStart")
                VpnStateHolder.error.value = null
                publish(VpnState.CONNECTING)
                watcher.start()
                failures = 0
                rejected = null
                nextProbe = 0
                retryAt = 0
            }
            if (!requested) return
            coroutineScope {
                launch {
                    // Split selection has a dedicated Apply button. Routing edits are atomic.
                    combine(repository.activeServer, settings) { server, prefs ->
                        server to prefs.options(server?.fullConfigJson != null, SplitPolicy(SplitMode.OFF, emptySet()))
                    }.distinctUntilChanged().drop(1).collect {
                        explicitReload.set(true)
                        wake.trySend(Unit)
                    }
                }
                while (isActive) {
                    serialized {
                        ensureActive()
                        reconcile()
                    }
                    val interval = if (retryAt > 0) (retryAt - SystemClock.elapsedRealtime()).coerceIn(100, 5000) else 5000L
                    val event = withTimeoutOrNull(interval) { wake.receive() }
                    if (event != null) nextProbe = 0
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: LinkageError) {
            fail("Не удалось загрузить библиотеку VPN")
        } catch (_: NoProfile) {
            fail(getString(R.string.widget_no_server))
        } catch (_: SecurityException) {
            fail(getString(R.string.widget_permission_required))
        } catch (_: Exception) {
            fail("Не удалось запустить VPN. Проверьте профиль и правила.")
        }
    }

    private class NoProfile : Exception()

    private suspend fun reconcile() {
        val force = explicitReload.getAndSet(false)
        if (force) {
            failures = 0
            rejected = null
            retryAt = 0
        }
        val now = SystemClock.elapsedRealtime()
        if (!watcher.ready) {
            if (force) explicitReload.set(true)
            publish(VpnState.WAITING_NETWORK)
            retryAt = 0
            nextProbe = 0
            return
        }
        if (now < retryAt) return
        val previous = active
        val dead = previous != null && !healthy(previous)
        if (!force && !dead && now < nextProbe) return
        // Never tear down a functioning TUN solely because the probe destinations are blocked.
        if ((dead || previous == null) && failures >= 7) throw IllegalStateException()
        val config = repository.activeServer.first() ?: throw NoProfile()
        val prefs = settings.first()
        val builder = Builder()
        val options = try {
            val split = if (previous != null && !force) previous.options.split else prefs.splitPolicy()
            prefs.options(config.fullConfigJson != null, applySplit(builder, split))
        } catch (e: Exception) {
            if (previous == null || e is CancellationException) throw e
            VpnStateHolder.error.value = "Проверьте список приложений для VPN"
            if (previous.config.id != config.id) repository.restoreSelection(config.id, previous.config.id)
            rejected = config to previous.options
            previous.options
        }
        val changed = previous == null || previous.config.id != config.id ||
            !previous.config.hasSameTunnelConfig(config) || previous.options != options
        val target = config to options
        if (dead || (changed && rejected != target) || failures in setOf(2, 4, 6)) {
            val (server, desired) = if (rejected == target && previous != null)
                previous.config to previous.options else target
            publish(if (failures > 0 || dead) VpnState.RECOVERING else VpnState.CONNECTING, server.id)
            try {
                timed("start") { replace(server, desired, verifyFirst = previous != null && !dead) }
                if (active !== previous) succeeded()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                currentCoroutineContext().ensureActive()
                if (!watcher.ready) {
                    publish(VpnState.WAITING_NETWORK)
                    nextProbe = 0
                } else if (previous != null && previous === active && healthy(previous) && changed && !dead) {
                    rejected = target
                    VpnStateHolder.error.value = "Изменения не применены. Сохранено прежнее подключение."
                    if (previous.config.id != config.id) repository.restoreSelection(config.id, previous.config.id)
                    publish(VpnState.VERIFYING)
                    nextProbe = 0
                    wake.trySend(Unit)
                } else if (e is ProbeFailure || previous != null || e is java.io.IOException) {
                    degraded()
                } else throw e
            } finally {
                XrayGeoAssets.prune(this, active?.geo)
            }
        } else if (previous != null) {
            val ms = previous.session.socks.probe()
            currentCoroutineContext().ensureActive()
            if (ms == null) degraded() else {
                ServerRepository.lastPing.value = previous.config to ms
                succeeded()
            }
        }
    }

    private fun healthy(tunnel: Tunnel): Boolean {
        if (tunnel.callbacks.stopped) {
            log("Xray shutdown")
            return false
        }
        val running = timed("Xray.getIsRunning") { tunnel.core.isRunning }
        val bridge = bridgeStarted && timed("TProxyIsRunning") { TProxyService.TProxyIsRunning() }
        if (bridge && SystemClock.elapsedRealtime() >= nextProbe) {
            val stats = timed("TProxyGetStats") { TProxyService.TProxyGetStats() }
            log("stats counters=${stats.size} activity=${stats.any { it > 0 }}")
        }
        log("getIsRunning=$running bridge=$bridge")
        return running && bridge
    }

    private fun succeeded() {
        failures = 0
        retryAt = 0
        nextProbe = SystemClock.elapsedRealtime() + 60_000
        publish(VpnState.CONNECTED)
    }

    private fun degraded() {
        val delay = retryDelayMs(failures++)
        retryAt = SystemClock.elapsedRealtime() + delay
        nextProbe = 0
        log("retry=$failures delayMs=$delay")
        publish(VpnState.DEGRADED)
    }

    private fun applySplit(builder: Builder, split: SplitPolicy) = split.applyTo(packageName) { pkg, allowed ->
        try {
            if (allowed) builder.addAllowedApplication(pkg) else builder.addDisallowedApplication(pkg)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private class ProbeFailure : Exception()

    private suspend fun replace(config: ServerConfig, options: TunnelOptions, verifyFirst: Boolean) {
        val previous = active
        val key = java.security.MessageDigest.getInstance("SHA-256").digest(config.id.toByteArray())
            .take(5).joinToString("") { "%02x".format(it) }
        log("target=$key")
        val session = timed("validate") {
            RawConfigParser.validateStored(config)
            VpnTunnelConfig.create(config)
        }
        val xray = timed("routing") {
            session.xrayConfig(config, this, options.russia, options.direct, options.proxy, options.logLevel)
        }
        val geo = timed("geo") { XrayGeoAssets.prepare(this, xray) }
        currentCoroutineContext().ensureActive()
        val callbacks = Callbacks { wake.trySend(Unit) }
        timed("Xray.initCoreEnv") { Libv2ray.initCoreEnv((geo ?: filesDir).absolutePath, "") }
        val controller = timed("Xray.newCoreController") { Libv2ray.newCoreController(callbacks) }
        val yaml = File.createTempFile("hev-session-", ".yml", cacheDir)
        val candidate = Tunnel(config, options, session, controller, yaml, geo, callbacks)
        try {
            timed("yaml") { yaml.writeText(session.hevConfig()) }
            timed("Xray.startLoop") { controller.startLoop(xray, 0) }
            timed("Xray.getIsRunning") { check(controller.isRunning) }
            publish(VpnState.VERIFYING, config.id)
            timed("SOCKS.auth") { session.socks.verifyAuthentication() }
            suspend fun startupProbe(): Long = timed("internet") {
                session.socks.probe() ?: run {
                    log("probe retry delayMs=250")
                    delay(250)
                    if (!watcher.ready || callbacks.stopped) throw ProbeFailure()
                    session.socks.probe() ?: throw ProbeFailure()
                }
            }
            // Only gate handover when there is a working tunnel to preserve.
            val verified = if (verifyFirst) startupProbe() else null
            currentCoroutineContext().ensureActive()
            if (!watcher.ready || callbacks.stopped) throw ProbeFailure()
            val latest = repository.activeServer.first()
            val superseded = latest == null || latest.id != config.id || !latest.hasSameTunnelConfig(config)
            if (superseded && (latest == null || latest != rejected?.first)) {
                explicitReload.set(true)
                wake.trySend(Unit)
                return
            }
            currentCoroutineContext().ensureActive()
            timed("handover") { handover(candidate, previous) }
            active = candidate
            ActiveProxyLatency.start(config.id, session.socks)
            previous?.close()
            VpnStateHolder.error.value = null
            // A failed post-handover probe leaves the active tunnel up for degraded() retries.
            val latency = verified ?: startupProbe()
            currentCoroutineContext().ensureActive()
            if (!watcher.ready || callbacks.stopped) throw ProbeFailure()
            ServerRepository.lastPing.value = config to latency
        } finally {
            if (active !== candidate) candidate.close()
        }
    }

    private fun establish(tunnel: Tunnel): ParcelFileDescriptor {
        val builder = Builder()
        check(applySplit(builder, tunnel.options.split) == tunnel.options.split)
        return timed("TUN.establish") {
            builder.setSession(tunnel.config.name)
                .setMtu(VpnTunnelConfig.MTU)
                .addAddress(VpnTunnelConfig.TUN_IPV4, 32)
                .addAddress(VpnTunnelConfig.TUN_IPV6, 128)
                .addRoute("0.0.0.0", 0).addRoute("::", 0)
                .addDnsServer(tunnel.options.dns)
                .establish() ?: error("VPN revoked")
        }
    }

    private fun startBridge(tunnel: Tunnel) {
        val fd = checkNotNull(tun).fd
        bridgeStarted = timed("TProxyStartService") { TProxyService.TProxyStartService(tunnel.yaml.absolutePath, fd) }
        check(bridgeStarted && timed("TProxyIsRunning") { TProxyService.TProxyIsRunning() })
    }

    private fun stopBridge() {
        if (!bridgeStarted) return
        // HEV borrows the descriptor. Its pthread_join must finish before close.
        val stopped = timed("TProxyStopService pthread_join") { TProxyService.TProxyStopService() }
        log("TProxyStopService result=$stopped")
        bridgeStarted = false
    }

    private fun handover(candidate: Tunnel, previous: Tunnel?) {
        val old = tun
        val replaceTun = previous?.options?.split != candidate.options.split || old == null
        val next = if (replaceTun) establish(candidate) else old
        try {
            stopBridge()
            tun = next
            startBridge(candidate)
        } catch (e: Exception) {
            stopBridge()
            if (previous != null) {
                tun = if (replaceTun) establish(previous) else old
                startBridge(previous)
            }
            throw e
        } finally {
            if (tun !== old) runCatching { old?.close() }
            if (tun !== next) runCatching { next.close() }
        }
    }

    private fun publish(state: VpnState, pending: String? = null) {
        val connected = active?.config
        val since = if (connected == null) null else if (connected === status.connected) status.sinceMs
            else System.currentTimeMillis()
        val value = TunnelStatus(state, connected, pending, since, active?.options?.split)
        if (status != value) {
            VpnStateHolder.status.value = value
            log("state=$state")
        }
        if (!destroyed && requested) updateNotification(state.label)
    }

    private suspend fun fail(message: String) {
        SolaceLogBuffer.append("ERROR", "VPN", "service failed")
        VpnStateHolder.error.value = message
        finish(VpnState.ERROR)
    }

    @Synchronized private fun stopRequested() {
        requested = false
        worker?.cancel()
        val previous = stopping
        stopping = scope.launch {
            previous?.join()
            finish(VpnState.DISCONNECTED)
        }
    }

    private suspend fun finish(result: VpnState) {
        serialized {
            watcher.stop()
            timed("stop") {
                if (active != null) publish(VpnState.STOPPING)
                ActiveProxyLatency.stop()
                stopBridge()
                runCatching { timed("TUN.close") { tun?.close() } }
                tun = null
                active?.close()
                active = null
                if (!destroyed) intentFile.delete()
                publish(result)
            }
            synchronized(this) {
                if (result == VpnState.ERROR) requested = false
                if (!destroyed && !requested) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf(lastStart)
                }
            }
        }
    }

    override fun onRevoke() = stopRequested()

    override fun onDestroy() {
        destroyed = true
        worker?.cancel()
        scope.launch {
            stopping?.join()
            log("service destroy")
            if (requested || active != null) finish(VpnState.DISCONNECTED)
            scope.cancel()
        }
        super.onDestroy()
    }

    private fun log(message: String) = SolaceLogBuffer.append("INFO", "VPN", message)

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
        const val CHANNEL_ID = "v2nox_vpn"
        const val ACTION_RECONNECT = "com.v2nox.app.action.RECONNECT_VPN"
        const val ACTION_START = "com.v2nox.app.action.START_VPN"
        const val ACTION_STOP = "com.v2nox.app.action.STOP_VPN"
        private const val NOTIFICATION_ID = 2101
    }
}
