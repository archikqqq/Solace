package com.v2nox.app

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import com.v2nox.app.ui.components.LocalGlassRequested
import com.v2nox.app.ui.components.LocalWallpaperScrim
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.theme.SolaceExpressiveTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DashboardTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dockShowsAllThreeLabelsAndSwitchesTabs() {
        var selected = MainDestination.Home
        compose.setContent {
            SolaceExpressiveTheme {
                FloatingNavigationDock(MainDestination.Home, { selected = it }, Modifier.size(392.dp, 156.dp))
            }
        }
        for (tab in listOf(MainDestination.Home, MainDestination.Servers, MainDestination.Settings)) {
            compose.onNodeWithText(tab.label).assertIsDisplayed().performClick()
            compose.runOnIdle { org.junit.Assert.assertEquals(tab, selected) }
        }
    }

    @Test
    fun largeTextKeepsNavigationAndServerActionsReachable() {
        val server = ServerConfig("1", "Нидерланды", "ams.example.org", 443)
        var refreshed = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                SolaceExpressiveTheme {
                    Scaffold(
                        modifier = Modifier.size(320.dp, 556.dp),
                        bottomBar = { FloatingNavigationDock(MainDestination.Home, {}, Modifier.testTag("dock")) },
                    ) { padding ->
                        DockContent(padding) { modifier ->
                            Dashboard(
                                state = MainUiState(vpnState = VpnState.CONNECTED, activeConfig = server),
                                onToggle = {},
                                onServers = { error("Refresh must not open the profile list") },
                                onPing = {},
                                onRefreshActive = { refreshed = true },
                                onQuickSelect = {},
                                onToggleRussiaRouting = {},
                                onOpenLogs = {},
                                onDismissError = {},
                                modifier = modifier,
                            )
                        }
                    }
                }
            }
        }
        for (label in listOf("Главная", "Профили", "Настройки")) {
            compose.onNodeWithText(label).assertDoesNotExist()
            compose.onNodeWithContentDescription(label).assertIsDisplayed()
        }
        val list = compose.onNode(hasScrollToIndexAction())
        val dock = compose.onNodeWithTag("dock").fetchSemanticsNode()
        assertTrue(list.fetchSemanticsNode().boundsInRoot.bottom >= dock.boundsInRoot.bottom)
        list.performScrollToIndex(2)
        compose.onNodeWithContentDescription("Обновить конфигурацию").performClick()
        assertTrue(refreshed)
        val row = compose.onNodeWithText("Сайты России").assertIsDisplayed().fetchSemanticsNode()
        assertTrue(row.boundsInRoot.bottom <= dock.boundsInRoot.top)
    }
}

class StaticDashboardTest {
    @get:Rule val compose = createComposeRule(object : MotionDurationScale {
        override val scaleFactor = 0f
    })

    @Test
    fun statusWrapsAndOnlyTheTitleIsLiveWithMotionDisabled() {
        val scale = mutableStateOf(1f)
        val state = mutableStateOf(VpnState.DISCONNECTED)
        compose.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, scale.value),
                LocalGlassRequested provides true,
                LocalWallpaperScrim provides 0.46f,
            ) {
                SolaceExpressiveTheme {
                    Dashboard(
                        state = MainUiState(vpnState = state.value, activeConfig = ServerConfig("1", "Test", "example.org", 443)),
                        onToggle = {}, onServers = {}, onPing = {}, onRefreshActive = {}, onQuickSelect = {},
                        onToggleRussiaRouting = {}, onOpenLogs = {}, onDismissError = {},
                        modifier = Modifier.size(320.dp, 556.dp),
                    )
                }
            }
        }
        val live = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        for (font in listOf(1f, 1.3f, 1.5f, 2f)) {
            for ((vpn, title, action) in listOf(
                Triple(VpnState.DISCONNECTED, "VPN отключён", "Подключить VPN"),
                Triple(VpnState.CONNECTING, "Подключение…", "Отменить подключение"),
                Triple(VpnState.CONNECTED, "VPN подключён", "Отключить VPN"),
                Triple(VpnState.STOPPING, "Отключение…", "Отключить VPN"),
            )) {
                compose.runOnIdle { scale.value = font; state.value = vpn }
                compose.onNodeWithContentDescription(action).performScrollTo().assertHeightIsAtLeast(48.dp)
                val layouts = mutableListOf<TextLayoutResult>()
                compose.onNodeWithText(title).performScrollTo().assertIsDisplayed().assert(live)
                    .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                assertTrue(!layouts.single().hasVisualOverflow)
                if (vpn == VpnState.CONNECTED) {
                    compose.onNodeWithText("00:00:00").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
                }
            }
        }
    }
}
