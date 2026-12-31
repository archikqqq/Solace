package com.v2nox.app

import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.theme.SolaceExpressiveTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class, qualifiers = "w392dp-h852dp-xxhdpi")
class DashboardVpnTest {
    @get:Rule val compose = createComposeRule(object : MotionDurationScale {
        override val scaleFactor = 0f
    })

    @Test
    fun recoveryIsReadableAndCancellableWithMotionDisabled() {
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
        for (font in listOf(1f, 2f)) {
            for (vpn in listOf(VpnState.VERIFYING, VpnState.WAITING_NETWORK, VpnState.DEGRADED, VpnState.RECOVERING, VpnState.ERROR)) {
                val title = vpn.label
                val action = if (vpn.idle) "Подключить VPN" else "Отменить подключение"
                compose.runOnIdle { scale.value = font; state.value = vpn }
                compose.onNodeWithContentDescription(action).performScrollTo().assertHeightIsAtLeast(48.dp)
                val layouts = mutableListOf<TextLayoutResult>()
                compose.onNodeWithText(title).performScrollTo().assertIsDisplayed().assert(live)
                    .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val layout = layouts.single()
                // Centered text can have a wider paragraph than its wrap-content node.
                // Measure the rendered lines and check that the final character is visible.
                val last = layout.lineCount - 1
                val label = "$vpn scale=$font"
                assertTrue(label, !layout.didOverflowHeight && layout.getLineEnd(last) == title.length)
                for (line in 0..last) {
                    val width = layout.getLineRight(line) - layout.getLineLeft(line)
                    assertTrue("$label width=$width node=${layout.size}", width <= layout.size.width + 1)
                    assertTrue(label, !layout.isLineEllipsized(line))
                }
            }
        }
    }
}
