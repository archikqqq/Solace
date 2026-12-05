package com.v2nox.app.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.view.WindowManager
import androidx.compose.foundation.background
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
internal fun rememberSolaceBlurEnabled(requested: Boolean): Boolean {
    if (!requested || Build.VERSION.SDK_INT < 31 || !HazeBlurDefaults.isBlurEnabledByDefault()) return false
    val context = LocalContext.current
    val windows = context.getSystemService(WindowManager::class.java)
    val power = context.getSystemService(PowerManager::class.java)
    var crossWindowBlur by remember(windows) { mutableStateOf(windows.isCrossWindowBlurEnabled) }
    var batterySaver by remember(power) { mutableStateOf(power.isPowerSaveMode) }
    DisposableEffect(context, windows, power) {
        val listener = java.util.function.Consumer<Boolean> { crossWindowBlur = it }
        windows.addCrossWindowBlurEnabledListener(ContextCompat.getMainExecutor(context), listener)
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
            windows.removeCrossWindowBlurEnabledListener(listener)
            context.unregisterReceiver(receiver)
        }
    }
    return crossWindowBlur && !batterySaver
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
        modifier = if (enabled) Modifier.glassOverlay(shape, fallback) else Modifier,
        containerColor = if (enabled) Color.Transparent else fallback,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    )
}
