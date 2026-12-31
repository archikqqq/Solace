package com.v2nox.app

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.file.Files

class VpnRegressionTest {
    @Test fun optionsTrackRoutingAndIgnoreAppearanceAndRawOverrides() {
        val prefs = AppearanceSettings()
        val changed = prefs.copy(customDirectRules = "domain:test.ru", routeRussiaDirect = true)
        assertNotEquals(prefs.options(false), changed.options(false))
        assertEquals(prefs.options(true), changed.options(true))
        assertEquals(prefs.options(false), prefs.copy(darkTheme = true).options(false))
        assertNotEquals(prefs.options(false), prefs.options(false).copy(dns = "8.8.8.8"))
        assertNotEquals(prefs.options(true), prefs.copy(splitTunnelEnabled = true).options(true))
    }

    @Test fun recoveryIsBoundedAndCancellable() {
        assertEquals(listOf(2L, 5L, 10L, 20L, 40L, 60L, 60L), (0..6).map { retryDelayMs(it) / 1000 })
        for (state in listOf(VpnState.WAITING_NETWORK, VpnState.VERIFYING, VpnState.RECOVERING, VpnState.DEGRADED)) {
            assertTrue(state.cancellable)
            assertFalse(state.idle)
            assertEquals(state.label, tileModelFor(state, "test").subtitle)
        }
        assertTrue(VpnState.ERROR.idle)
    }

    @Test fun selectedAndPendingDoNotMasqueradeAsConnected() {
        val old = ServerConfig("A", "A", "a.example", 443)
        val state = MainUiState(vpnState = VpnState.VERIFYING, activeConfig = old.copy(id = "B"),
            connectedConfig = old, pendingServerId = "B")
        assertEquals("B", state.selectedServerId)
        assertEquals("B", state.pendingServerId)
        assertEquals("A", state.connectedServerId)
        assertEquals(old, state.displayedConfig)
    }

    @Test fun diskRingRotatesInOrderSurvivesReopeningAndClears() {
        val dir = Files.createTempDirectory("diagnostics").toFile()
        try {
            val first = DiagnosticRing(dir, 4)
            repeat(12) { first.append(it.toString().padStart(3, '0')) }
            val ring = DiagnosticRing(dir, 4)
            assertEquals(listOf("009", "010", "011"), ring.tail(3))
            val export = ByteArrayOutputStream()
            ring.export(export)
            assertEquals("008\n009\n010\n011\n", export.toString("UTF-8"))
            ring.clear()
            assertTrue(first.tail(4).isEmpty())
        } finally { dir.deleteRecursively() }
    }

    @Test fun editorImportAndLaunchRejectUnsafeRawProfiles() {
        val root = JSONObject("""{"outbounds":[{"protocol":"trojan","settings":{"address":"test.example","port":443,"password":"x"}}],
            "inbounds":[{"listen":"0.0.0.0","protocol":"socks"}]}""")
        val invalid = root.toString()
        assertTrue(runCatching { RawConfigParser.singleProfile(invalid) }.isFailure)
        assertTrue(runCatching { parseProfileImport(invalid) }.isFailure)
        val server = ServerConfig("x", "test", "test.example", 443, fullConfigJson = invalid)
        assertTrue(runCatching { RawConfigParser.validateStored(server) }.isFailure)
        root.getJSONArray("inbounds").getJSONObject(0).put("listen", "127.0.0.1")
        val safe = RawConfigParser.singleProfile(root.toString())
        RawConfigParser.validateStored(safe)
        RawConfigParser.validateStored(RawConfigParser.singleProfile(safe.outboundJson!!))
        assertTrue(runCatching { RawConfigParser.singleProfile("{}") }.isFailure)
    }
}
