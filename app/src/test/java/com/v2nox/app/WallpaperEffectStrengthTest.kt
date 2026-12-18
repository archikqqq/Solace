package com.v2nox.app

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperEffectStrengthTest {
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
    fun olderAndroidUsesDenserSurfaceOverlay() {
        val presets = WallpaperEffectStrength.entries

        assertEquals(0.40f, presets[0].surfaceAlpha(supportsBlur = false), 0.001f)
        assertEquals(0.57f, presets[1].surfaceAlpha(supportsBlur = false), 0.001f)
        assertEquals(0.75f, presets[2].surfaceAlpha(supportsBlur = false), 0.001f)
    }
}
