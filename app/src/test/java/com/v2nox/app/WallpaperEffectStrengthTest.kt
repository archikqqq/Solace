package com.v2nox.app

import androidx.compose.ui.graphics.Color
import com.v2nox.app.ui.theme.DarkColorScheme
import com.v2nox.app.ui.theme.asOledBlackScheme
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperEffectStrengthTest {
    @Test
    fun oledKeepsSystemAccentsOnBlackSurfaces() {
        val system = DarkColorScheme.copy(primary = Color.Cyan, primaryContainer = Color.Blue)
        val oled = system.asOledBlackScheme()
        assertEquals(Color.Black, oled.surface)
        assertEquals(Color.Black, oled.background)
        assertEquals(system.primary, oled.primary)
        assertEquals(system.onPrimary, oled.onPrimary)
        assertEquals(system.primaryContainer, oled.primaryContainer)
        assertEquals(system.tertiary, oled.tertiary)
    }

    @Test
    fun oledOnlyHidesTheWallpaperUntilAnotherThemeIsSelected() {
        val oled = AppearanceSettings(
            followSystem = false, darkTheme = true, oledBlack = true, wallpaperPath = "saved.jpg",
        )
        assertEquals(SolaceThemeMode.OLED_BLACK, oled.themeMode)
        assertEquals(null, oled.activeWallpaperPath)
        assertEquals("saved.jpg", oled.wallpaperPath)
        val system = oled.copy(followSystem = true)
        assertEquals(SolaceThemeMode.SYSTEM, system.themeMode)
        assertEquals("saved.jpg", system.activeWallpaperPath)
        assertEquals("saved.jpg", oled.copy(oledBlack = false).activeWallpaperPath)
        assertEquals("saved.jpg", oled.copy(oledBlack = false, darkTheme = false).activeWallpaperPath)
    }

    @Test
    fun homeCapsBlurAtLightAndRespectsLowerSettings() {
        assertEquals(3f, wallpaperBlurDp(true, true, 12f), 0f)
        assertEquals(1f, wallpaperBlurDp(true, true, 1f), 0f)
        assertEquals(0f, wallpaperBlurDp(true, true, 0f), 0f)
        assertEquals(0f, wallpaperBlurDp(true, false, 12f), 0f)
        assertEquals(0f, wallpaperBlurDp(false, false, 12f), 0f)
        assertEquals(12f, wallpaperBlurDp(false, true, 12f), 0f)
    }

    @Test
    fun presetsUseSpecifiedBlurAndTint() {
        val presets = WallpaperEffectStrength.entries

        assertEquals(WallpaperEffectStrength.MEDIUM, AppearanceSettings().effectStrength)
        assertEquals(listOf(3, 6, 12), presets.map { it.blurDp })
        assertEquals(listOf(0.25f, 0.42f, 0.60f), presets.map { it.surfaceAlpha(supportsBlur = true) })
        assertEquals(listOf(0.08f, 0.12f, 0.16f), presets.map { it.tintAlpha })
    }

    @Test
    fun glassReducesTintAndScrimWithoutChangingBlurPresets() {
        val presets = WallpaperEffectStrength.entries
        assertEquals(listOf(0.04f, 0.06f, 0.08f), presets.map { it.tintAlpha(true) })
        assertEquals(presets.map { it.tintAlpha }, presets.map { it.tintAlpha(false) })
        assertEquals(0.46f, wallpaperScrim(0.42f, true), 0.001f)
        assertEquals(0.60f, wallpaperScrim(0.42f, false), 0.001f)
        assertEquals(0.80f, wallpaperScrim(0.95f, true), 0f)
        assertEquals(0.88f, wallpaperScrim(0.95f, false), 0f)
        for (preset in presets) {
            assertEquals(3f, wallpaperBlurDp(true, true, preset.blurDp.toFloat()), 0f)
            assertEquals(0f, wallpaperBlurDp(false, false, preset.blurDp.toFloat()), 0f)
        }
    }

    @Test
    fun olderAndroidUsesDenserSurfaceOverlay() {
        val presets = WallpaperEffectStrength.entries

        assertEquals(0.40f, presets[0].surfaceAlpha(supportsBlur = false), 0.001f)
        assertEquals(0.57f, presets[1].surfaceAlpha(supportsBlur = false), 0.001f)
        assertEquals(0.75f, presets[2].surfaceAlpha(supportsBlur = false), 0.001f)
    }
}
