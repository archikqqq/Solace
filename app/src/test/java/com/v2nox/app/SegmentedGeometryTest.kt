package com.v2nox.app

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.v2nox.app.ui.components.readableAlpha
import com.v2nox.app.ui.theme.LightColorScheme
import com.v2nox.app.ui.theme.DarkColorScheme
import com.v2nox.app.ui.theme.asOledBlackScheme
import org.junit.Assert.assertTrue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.components.GlassPalette
import com.v2nox.app.ui.components.SegmentedListDefaults
import com.v2nox.app.ui.components.glassWallpaperCardAlpha
import com.v2nox.app.ui.components.horizontalSegmentedItemShape
import com.v2nox.app.ui.components.segmentedItemShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SegmentedGeometryTest {
    private val density = Density(1f)
    private val size = Size(200f, 200f)

    @Test fun segmentedGapIsFourDp() {
        assertEquals(4.dp, SegmentedListDefaults.ItemGap)
    }

    @Test fun legacyAndNewVerticalShapesAgree() {
        for (count in 1..5) for (index in 0 until count) {
            assertEquals(segmentedItemShape(index, count), groupedShape(index, count))
        }
    }

    @Test fun telemetryUsesHorizontalOuterEdges() {
        for (index in 0..2) {
            val shape = horizontalSegmentedItemShape(index, 3)
            val start = if (index == 0) 20f else 4f
            val end = if (index == 2) 20f else 4f
            assertEquals(start, shape.topStart.toPx(size, density), 0f)
            assertEquals(start, shape.bottomStart.toPx(size, density), 0f)
            assertEquals(end, shape.topEnd.toPx(size, density), 0f)
            assertEquals(end, shape.bottomEnd.toPx(size, density), 0f)
        }
    }

    @Test fun glassMaterialsUseLightDarkAndOledValues() {
        val palettes = GlassPalette.entries
        assertEquals(listOf(1.20f, 1.25f, 1.12f), palettes.map { it.topSaturation })
        assertEquals(listOf(0.54f, 0.48f, 0.64f), palettes.map { it.topAlpha })
        assertEquals(listOf(1.16f, 1.20f, 1.10f), palettes.map { it.modalSaturation })
        assertEquals(listOf(0.68f, 0.62f, 0.76f), palettes.map { it.modalAlpha })
        assertEquals(listOf(0.72f, 0.68f, 0.80f), palettes.map { it.cardAlpha })
        assertEquals(listOf(0.020f, 0.025f, 0f), palettes.map { it.noise })
        assertEquals(listOf(0.35f, 0.10f, 0.08f), palettes.map { it.edgeAlpha })
    }

    @Test fun wallpaperContrastAtBothBrightnessExtremes() {
        fun ratio(a: Color, b: Color): Float {
            val x = a.luminance() + 0.05f
            val y = b.luminance() + 0.05f
            return maxOf(x, y) / minOf(x, y)
        }
        val schemes = listOf(LightColorScheme, DarkColorScheme, DarkColorScheme.asOledBlackScheme())
        for ((scheme, palette) in schemes.zip(GlassPalette.entries)) {
            for (image in listOf(Color.Black, Color.White)) {
                val status = scheme.surface.copy(alpha = 0.92f).compositeOver(image)
                assertTrue(ratio(status, scheme.onSurface) >= 7f)
                assertTrue(ratio(status, scheme.onSurfaceVariant) >= 4.5f)
                assertTrue(ratio(status, scheme.tertiary) >= 4.5f)
                val backdrop = scheme.surface.copy(alpha = 0.29f).compositeOver(image)
                val base = if (palette == GlassPalette.Oled) Color.Black else scheme.surfaceContainerHigh
                for (initial in listOf(palette.topAlpha, palette.modalAlpha)) {
                    val alpha = readableAlpha(base, backdrop, scheme.onSurfaceVariant, initial)
                    assertTrue(alpha >= initial)
                    val fill = base.copy(alpha = alpha).compositeOver(backdrop)
                    assertTrue(ratio(fill, scheme.onSurfaceVariant) >= 4.5f)
                    assertTrue(ratio(fill, scheme.onSurface) >= 4.5f)
                }
                val card = scheme.surfaceContainerLow.copy(alpha = palette.cardAlpha).compositeOver(backdrop)
                assertTrue(ratio(card, scheme.onSurfaceVariant) >= 4.5f)
                assertTrue(ratio(card, scheme.primary) >= 3f)
            }
        }
    }

    @Test fun glassIsOptInAndFallbackPreservesContrast() {
        assertFalse(AppearanceSettings().frostedGlass)
        assertEquals(0.84f, glassWallpaperCardAlpha(false), 0f)
        assertEquals(0.80f, glassWallpaperCardAlpha(true), 0f)
    }
}
