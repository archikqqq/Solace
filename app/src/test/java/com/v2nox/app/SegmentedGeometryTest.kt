package com.v2nox.app

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.components.SegmentedListDefaults
import com.v2nox.app.ui.components.frostedSurfaceAlpha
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

    @Test fun glassIsOptInAndFallbackPreservesContrast() {
        assertFalse(AppearanceSettings().frostedGlass)
        assertEquals(0.62f, frostedSurfaceAlpha(false, true), 0f)
        assertEquals(0.72f, frostedSurfaceAlpha(true, true), 0f)
        assertEquals(0.94f, frostedSurfaceAlpha(true, false), 0f)
    }
}
