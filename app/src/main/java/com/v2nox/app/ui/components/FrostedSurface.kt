package com.v2nox.app.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.v2nox.app.ui.theme.LocalIsOledBlack
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

internal val LocalSolaceHaze = staticCompositionLocalOf<HazeState?> { null }
internal val LocalGlassWallpaper = staticCompositionLocalOf { false }

@Composable
internal fun rememberSolaceBlurEnabled(requested: Boolean, batterySaver: Boolean): Boolean {
    if (!requested || Build.VERSION.SDK_INT < 31 || !HazeBlurDefaults.isBlurEnabledByDefault()) return false
    val context = LocalContext.current
    val windows = context.getSystemService(WindowManager::class.java)
    var crossWindowBlur by remember(windows) { mutableStateOf(windows.isCrossWindowBlurEnabled) }
    DisposableEffect(context, windows) {
        val listener = java.util.function.Consumer<Boolean> { crossWindowBlur = it }
        windows.addCrossWindowBlurEnabledListener(ContextCompat.getMainExecutor(context), listener)
        onDispose { windows.removeCrossWindowBlurEnabledListener(listener) }
    }
    return crossWindowBlur && !batterySaver
}

@Composable
internal fun rememberBatterySaver(): Boolean {
    val context = LocalContext.current
    val power = context.getSystemService(PowerManager::class.java)
    var batterySaver by remember(power) { mutableStateOf(power.isPowerSaveMode) }
    DisposableEffect(context, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                batterySaver = power.isPowerSaveMode
            }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        batterySaver = power.isPowerSaveMode
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }
    return batterySaver
}

internal fun Modifier.scrollBlurSource(): Modifier = composed {
    LocalSolaceHaze.current?.let { hazeSource(it, zIndex = 1f) } ?: this
}

internal fun glassWallpaperCardAlpha(dark: Boolean): Float = if (dark) 0.80f else 0.84f

// Scroll items draw a single tonal fill over the wallpaper.
internal fun Modifier.frostedSurface(shape: Shape, color: Color): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val isTonal = color == scheme.surfaceContainer || color == scheme.surfaceContainerHigh ||
        color == scheme.surfaceContainerLow
    val fill = if (LocalGlassWallpaper.current && isTonal) {
        scheme.surfaceContainerLow.copy(alpha = glassWallpaperCardAlpha(scheme.surface.luminance() < 0.5f))
    } else color
    clip(shape).background(fill)
}

internal fun Modifier.glassOverlay(shape: Shape, fallback: Color): Modifier = composed {
    val haze = LocalSolaceHaze.current ?: return@composed clip(shape).background(fallback)
    val scheme = MaterialTheme.colorScheme
    val oled = LocalIsOledBlack.current
    val dark = scheme.surface.luminance() < 0.5f
    val effects = remember(scheme, oled, dark) {
        when {
            oled -> listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.72f), BlendMode.SrcOver))
            dark -> listOf(
                HazeColorEffect.tint(scheme.surfaceContainerHigh.copy(alpha = 0.68f), BlendMode.SrcOver),
                HazeColorEffect.tint(Color.Black.copy(alpha = 0.10f), BlendMode.SrcOver),
            )
            else -> listOf(
                HazeColorEffect.tint(scheme.surfaceContainerHigh.copy(alpha = 0.76f), BlendMode.SrcOver),
                HazeColorEffect.tint(scheme.surfaceTint.copy(alpha = 0.04f), BlendMode.SrcOver),
            )
        }
    }
    val currentEffects by rememberUpdatedState(effects)
    val background by rememberUpdatedState(scheme.background)
    val currentRadius by rememberUpdatedState(if (oled) 28.dp else 25.dp)
    val noise by rememberUpdatedState(if (oled) 0f else if (dark) 0.05f else 0.08f)
    val opaqueFallback by rememberUpdatedState(remember(fallback) { HazeColorEffect.tint(fallback) })
    val style = remember {
        HazeBlurStyle {
            blurRadius(currentRadius)
            backgroundColor(background)
            colorEffects(currentEffects)
            noiseFactor(noise)
            fallbackColorEffect(opaqueFallback)
        }
    }
    clip(shape).hazeBlur(
        input = HazeInput.Sources(haze),
        style = style,
        performanceMode = HazePerformanceMode.Default,
        expandLayerBounds = true,
    )
}

internal val LocalGlassRequested = staticCompositionLocalOf { false }
internal val LocalWallpaperScrim = staticCompositionLocalOf { 1f }
internal val LocalWallpaperPowerSave = staticCompositionLocalOf { false }

internal enum class GlassPalette(
    val topSaturation: Float, val topAlpha: Float,
    val modalSaturation: Float, val modalAlpha: Float,
    val cardAlpha: Float, val noise: Float, val edgeAlpha: Float,
) {
    Light(1.20f, 0.54f, 1.16f, 0.68f, 0.72f, 0.020f, 0.35f),
    Dark(1.25f, 0.48f, 1.20f, 0.62f, 0.68f, 0.025f, 0.10f),
    Oled(1.12f, 0.64f, 1.10f, 0.76f, 0.80f, 0f, 0.08f),
}

@Composable
private fun glassPalette() = when {
    LocalIsOledBlack.current -> GlassPalette.Oled
    MaterialTheme.colorScheme.surface.luminance() < 0.5f -> GlassPalette.Dark
    else -> GlassPalette.Light
}

@Composable
private fun GlassPalette.edge() =
    (if (this == GlassPalette.Light) MaterialTheme.colorScheme.outlineVariant else Color.White)
        .copy(alpha = edgeAlpha)

internal fun Modifier.topBarGlass() = overlayGlass(androidx.compose.ui.graphics.RectangleShape, modal = false)

internal fun Modifier.modalGlass(shape: Shape) = overlayGlass(shape, modal = true)

// Bound the wallpaper contribution using the least favourable monochrome image.
// Keep the prescribed tint whenever it already gives sufficient text contrast.
internal fun readableAlpha(base: Color, backdrop: Color, text: Color, initial: Float): Float {
    val foreground = text.luminance() + 0.05f
    var alpha = initial
    while (alpha < 1f) {
        val background = base.copy(alpha = alpha).compositeOver(backdrop).luminance() + 0.05f
        if (maxOf(foreground, background) / minOf(foreground, background) >= 4.5f) break
        alpha = (alpha + 0.04f).coerceAtMost(1f)
    }
    return alpha
}

private fun Modifier.overlayGlass(shape: Shape, modal: Boolean): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val palette = glassPalette()
    val base = if (palette == GlassPalette.Oled) Color.Black else scheme.surfaceContainerHigh
    val haze = LocalSolaceHaze.current ?: return@composed clip(shape).background(base)
    val scrim = LocalWallpaperScrim.current
    val style = remember(scheme, palette, modal, scrim) {
        val extreme = if (palette == GlassPalette.Light) Color.Black else Color.White
        val backdrop = scheme.surface.copy(alpha = scrim).compositeOver(extreme)
        val alpha = readableAlpha(base, backdrop, scheme.onSurfaceVariant,
            if (modal) palette.modalAlpha else palette.topAlpha)
        val matrix = ColorMatrix().apply {
            setToSaturation(if (modal) palette.modalSaturation else palette.topSaturation)
        }
        val effects = listOf(
            HazeColorEffect.colorFilter(ColorFilter.colorMatrix(matrix)),
            HazeColorEffect.tint(base.copy(alpha = alpha)),
        )
        HazeBlurStyle {
            blurRadius(if (modal) 28.dp else 24.dp)
            backgroundColor(scheme.background)
            colorEffects(effects)
            noiseFactor(palette.noise)
            fallbackColorEffect(HazeColorEffect.tint(base))
        }
    }
    clip(shape).border(Dp.Hairline, palette.edge(), shape).hazeBlur(
        input = HazeInput.Sources(haze),
        style = style,
        performanceMode = HazePerformanceMode.Default,
        expandLayerBounds = true,
    )
}

internal fun Modifier.contentSurface(shape: Shape, color: Color, selected: Boolean = false): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    if (LocalSolaceHaze.current == null || selected ||
        (color != scheme.surfaceContainer && color != scheme.surfaceContainerHigh && color != scheme.surfaceContainerLow)
    ) return@composed clip(shape).background(color)

    val palette = glassPalette()
    val base = if (palette == GlassPalette.Oled) Color.Black else scheme.surfaceContainerLow
    val edge = palette.edge()
    val surface = clip(shape).background(base.copy(alpha = palette.cardAlpha))
    // Lazy rows may be composed independently. Extend the stroke past shared ends
    // so the clip retains only the group's outside edges.
    val inner = SegmentedListDefaults.InnerCorner
    val topOpen = shape is RoundedCornerShape && shape.topStart == androidx.compose.foundation.shape.CornerSize(inner)
    val bottomOpen = shape is RoundedCornerShape && shape.bottomStart == androidx.compose.foundation.shape.CornerSize(inner)
    if (!topOpen && !bottomOpen) return@composed surface.border(Dp.Hairline, edge, shape)
    surface.drawWithContent {
        drawContent()
        val radius = SegmentedListDefaults.OuterCorner.toPx()
        val top = if (topOpen) -radius else 0.5f
        val bottom = if (bottomOpen) size.height + radius else size.height - 0.5f
        drawRoundRect(edge, Offset(0.5f, top), Size(size.width - 1f, bottom - top),
            CornerRadius(radius - 0.5f), style = Stroke(1f))
    }
}

@Composable
internal fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    shape: Shape = androidx.compose.material3.AlertDialogDefaults.shape,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val fallback = MaterialTheme.colorScheme.surfaceContainerHigh
    val enabled = LocalSolaceHaze.current != null
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        modifier = if (enabled) Modifier.modalGlass(shape) else Modifier,
        containerColor = if (enabled) Color.Transparent else fallback,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    )
}
