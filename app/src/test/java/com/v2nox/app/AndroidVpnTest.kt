package com.v2nox.app

import android.app.Application
import android.content.Intent
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowVpnService
import org.robolectric.shadows.ShadowNetwork
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.delay
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AndroidVpnTest {
    @Test fun batchSelectionMigrationAndProviderIsolation() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val servers = ServerRepository(app)
        val first = ServerConfig("a", "One", "a.example", 443)
        servers.saveServers(listOf(first, first.copy(id = "b")), selectFirst = true)
        assertEquals(2, servers.selection.first().first.size)
        servers.setActiveServerId("b")
        servers.restoreSelection("c", "a")
        assertEquals("b", servers.activeServerId.first())
        servers.restoreSelection("b", "a")
        assertEquals("a", servers.activeServerId.first())
        val key = stringPreferencesKey("subscription_list")
        app.subscriptionPreferences.edit { it[key] = """[{"id":"sub","url":"https://example.org"}]""" }
        assertEquals("sub", SubscriptionRepository(app).subscriptions.first().single().id)
        assertNull(app.subscriptionPreferences.data.first()[key])
        val a = HappSpoof.fingerprint(app, "one.example")!!
        val b = HappSpoof.fingerprint(app, "two.example")!!
        assertNotEquals(a.userId, b.userId)
        assertNotEquals(a.hwid, b.hwid)
        assertEquals(a, HappSpoof.fingerprint(app, "ONE.EXAMPLE"))
        HappSpoof.setEnabled(app, false)
        assertNull(HappSpoof.fingerprint(app, "one.example"))
    }

    @Test fun realGeoAssetsPrepareAndReuseSlices() {
        val app = RuntimeEnvironment.getApplication()
        val server = ServerLinkParser.parse("trojan://demo@example.org:443")
        val config = VpnTunnelConfig.create(server).xrayConfig(server, app, routeRussiaDirect = true,
            customProxyRules = "domain:shop.ru,geoip:ru")
        val slice = checkNotNull(XrayGeoAssets.prepare(app, config))
        assertTrue(java.io.File(slice, "geoip.dat").length() > 0)
        assertTrue(java.io.File(slice, "geosite.dat").length() > 0)
        assertEquals(slice, XrayGeoAssets.prepare(app, config))
        val rules = org.json.JSONObject(config).getJSONObject("routing").getJSONArray("rules")
        val matches = (0 until rules.length()).map(rules::getJSONObject).filter {
            it.optJSONArray("ip")?.optString(0) == "geoip:ru"
        }
        assertEquals(listOf("proxy", "direct"), matches.map { it.getString("outboundTag") })
    }

    @Test fun startWaitsForPhysicalNetworkAndManualStopCancelsDebounce() = runBlocking {
        val controller = Robolectric.buildService(V2NoxVpnService::class.java).create()
        val service = controller.get()
        SolaceLogBuffer.initialize(service)
        ShadowVpnService.setPrepareResult(null)
        val networkManager = shadowOf(service.getSystemService(ConnectivityManager::class.java))
        val server = ServerConfig("private-id", "secret", "private.example", 443)
        ServerRepository(service).saveServers(listOf(server), selectFirst = true)
        service.onStartCommand(Intent(V2NoxVpnService.ACTION_START), 0, 1)
        assertNotNull(shadowOf(service as android.app.Service).lastForegroundNotification)
        withTimeout(8000) { VpnStateHolder.status.first { it.state == VpnState.WAITING_NETWORK } }
        val callback = networkManager.networkCallbacks.filterIsInstance<NetworkWatcher>().single()
        val network = ShadowNetwork.newInstance(123)
        callback.onCapabilitiesChanged(network, shadowOf(org.robolectric.shadows.ShadowNetworkCapabilities.newInstance())
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN))
        assertFalse(callback.ready)
        callback.onCapabilitiesChanged(network, shadowOf(org.robolectric.shadows.ShadowNetworkCapabilities.newInstance())
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI))
        assertFalse(callback.ready)
        service.onStartCommand(Intent(V2NoxVpnService.ACTION_STOP), 0, 2)
        withTimeout(5000) { VpnStateHolder.status.first { it.state == VpnState.DISCONNECTED } }
        delay(2200)
        assertFalse(callback.ready)
        assertFalse(networkManager.networkCallbacks.contains(callback))
        assertEquals(VpnState.DISCONNECTED, VpnStateHolder.state)
        val log = SolaceLogBuffer.snapshot().decodeToString()
        assertFalse(log.contains("private.example") || log.contains("private-id") || log.contains("secret"))
        controller.destroy()
        Unit
    }

    @Test fun foregroundStopWithoutBindingCannotRestart() {
        val controller = Robolectric.buildService(V2NoxVpnService::class.java).create()
        val service = controller.get()
        SolaceLogBuffer.initialize(service)
        VpnStateHolder.status.value = TunnelStatus(VpnState.WAITING_NETWORK)
        val result = service.onStartCommand(Intent(V2NoxVpnService.ACTION_STOP), 0, 1)
        assertEquals(android.app.Service.START_NOT_STICKY, result)
        runBlocking { withTimeout(5000) { VpnStateHolder.status.first { it.state == VpnState.DISCONNECTED } } }
        assertTrue(SolaceLogBuffer.snapshot().decodeToString().contains("operationMutex"))
        controller.destroy()
    }
}
