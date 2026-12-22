package com.v2nox.app

import com.v2nox.app.MainDestination.*
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTransitionTest {
    @Test
    fun backUsesTheCurrentScreenAndOnlyLogsDependOnTheirOrigin() {
        for (origin in listOf(Home, Settings)) {
            assertEquals(origin, Logs.backTarget(origin))
            for (screen in listOf(QrDisplay, QrScanner, ConfigEditor)) {
                assertEquals(Servers, screen.backTarget(origin))
            }
            for (screen in listOf(Routing, SplitTunneling, About)) {
                assertEquals(Settings, screen.backTarget(origin))
            }
            assertEquals(Home, Servers.backTarget(origin))
            assertEquals(Home, Settings.backTarget(origin))
        }
    }

    @Test
    fun tabChangesFollowDockOrderAndNestedScreensSlideBackToTheirOrigin() {
        assertEquals(20, screenEnterOffset(Home, Settings, Home, 320))
        assertEquals(-20, screenEnterOffset(Routing, Servers, Home, 320))
        for (origin in listOf(Home, Settings)) {
            assertEquals(40, screenEnterOffset(origin, Logs, origin, 320))
            assertEquals(-40, screenEnterOffset(Logs, origin, origin, 320))
        }
        assertEquals(-40, screenEnterOffset(QrScanner, Servers, Servers, 320))
    }
}
