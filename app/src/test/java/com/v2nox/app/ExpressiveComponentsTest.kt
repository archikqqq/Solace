package com.v2nox.app

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressiveComponentsTest {
    private val density = Density(1f)
    private val size = Size(200f, 200f)

    @Test fun singleItemHasFourLargeCorners() = assertCorners(0, 1, 20f, 20f)
    @Test fun firstItemHasLargeTopCorners() = assertCorners(0, 3, 20f, 4f)
    @Test fun middleItemHasFourSmallCorners() = assertCorners(1, 3, 4f, 4f)
    @Test fun lastItemHasLargeBottomCorners() = assertCorners(2, 3, 4f, 20f)
    @Test fun twoItemGroupHasNoMiddleItem() {
        assertCorners(0, 2, 20f, 4f)
        assertCorners(1, 2, 4f, 20f)
    }

    private fun assertCorners(index: Int, count: Int, top: Float, bottom: Float) {
        val shape = groupedShape(index, count)
        assertEquals(top, shape.topStart.toPx(size, density), 0f)
        assertEquals(top, shape.topEnd.toPx(size, density), 0f)
        assertEquals(bottom, shape.bottomStart.toPx(size, density), 0f)
        assertEquals(bottom, shape.bottomEnd.toPx(size, density), 0f)
    }
}
