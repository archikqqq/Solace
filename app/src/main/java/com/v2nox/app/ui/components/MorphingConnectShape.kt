package com.v2nox.app.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.toPath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph

/**
 * Compose [Shape] backed by an `androidx.graphics.shapes.Morph` normalized to [0..1]
 * and scaled/centered cleanly to the composable's bounds.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MorphingPolygonShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotationDegrees: Float = 0f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        morph.toPath(progress = progress.coerceIn(0f, 1f), path = path)
        if (rotationDegrees != 0f) {
            val rotMatrix = Matrix().apply {
                translate(0.5f, 0.5f)
                rotateZ(rotationDegrees)
                translate(-0.5f, -0.5f)
            }
            path.transform(rotMatrix)
        }
        val scaleMatrix = Matrix().apply { scale(x = size.width, y = size.height) }
        path.transform(scaleMatrix)
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }
}
