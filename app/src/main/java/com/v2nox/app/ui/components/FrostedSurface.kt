package com.v2nox.app.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

internal class FrostedBackdrop(layer: GraphicsLayer) {
    val layer: GraphicsLayer = layer
    var origin by mutableStateOf(Offset.Zero)
}

internal val LocalFrostedBackdrop = staticCompositionLocalOf<FrostedBackdrop?> { null }

internal fun Modifier.captureFrostedBackdrop(backdrop: FrostedBackdrop?): Modifier =
    if (backdrop == null) this else onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

internal fun frostedSurfaceAlpha(dark: Boolean, supportsBlur: Boolean): Float =
    if (!supportsBlur) 0.94f else if (dark) 0.72f else 0.62f

/** Samples only the shared wallpaper layer, never the surface's text or controls. */
internal fun Modifier.frostedSurface(shape: Shape, color: Color): Modifier = composed {
    val backdrop = LocalFrostedBackdrop.current
    if (backdrop == null) return@composed clip(shape).background(color)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val sample = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { 20.dp.toPx() }
    val blurEffect = remember(radius) { BlurEffect(radius, radius, TileMode.Clamp) }
    var position by remember { mutableStateOf(Offset.Zero) }
    val tint = color.copy(alpha = frostedSurfaceAlpha(dark, supportsBlur))
    val highlight = Color.White.copy(alpha = if (dark) 0.14f else 0.45f)
    clip(shape)
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawWithContent {
            if (supportsBlur && size.width > 0 && size.height > 0) {
                sample.renderEffect = blurEffect
                sample.record {
                    val offset = backdrop.origin - position
                    translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
                }
                drawLayer(sample)
            }
            drawRect(tint)
            drawContent()
        }
        .border(1.dp, highlight, shape)
}
