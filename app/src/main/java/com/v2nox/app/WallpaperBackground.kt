package com.v2nox.app

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.v2nox.app.ui.theme.SolaceMotion
import com.v2nox.app.ui.components.LocalGlassRequested
import com.v2nox.app.ui.components.LocalWallpaperPowerSave
import java.io.File

internal fun wallpaperBlurDp(isHome: Boolean, supportsBlur: Boolean, requested: Float): Float =
    when {
        !supportsBlur -> 0f
        isHome -> requested.coerceIn(0f, WallpaperEffectStrength.LIGHT.blurDp.toFloat())
        else -> requested
    }

internal enum class WallpaperEffectStrength(val blurDp: Int, private val surfaceAlpha: Float, val tintAlpha: Float) {
    LIGHT(3, 0.25f, 0.08f),
    MEDIUM(6, 0.42f, 0.12f),
    STRONG(12, 0.60f, 0.16f);

    fun tintAlpha(glass: Boolean) = if (glass) tintAlpha / 2f else tintAlpha

    fun surfaceAlpha(supportsBlur: Boolean): Float = surfaceAlpha + if (supportsBlur) 0f else 0.15f
}

internal fun wallpaperScrim(dim: Float, glass: Boolean) =
    if (glass) (dim + 0.04f).coerceAtMost(0.80f) else (dim + 0.18f).coerceAtMost(0.88f)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WallpaperBackground(
    path: String?,
    revision: String?,
    strength: WallpaperEffectStrength,
    modifier: Modifier = Modifier,
    isHome: Boolean = true,
    blurDpOverride: Float? = null,
    dimAlphaOverride: Float? = null,
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassRequested.current
    val powerSave = LocalWallpaperPowerSave.current
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !powerSave
    val targetBlur = blurDpOverride ?: strength.blurDp.toFloat()
    val targetDim = dimAlphaOverride?.let { if (powerSave) (it + 0.15f).coerceAtMost(1f) else it }
        ?: strength.surfaceAlpha(supportsBlur)

    val tabScale by animateFloatAsState(
        targetValue = if (isHome) 1.0f else 1.06f,
        animationSpec = SolaceMotion.defaultSpatialSpec(),
        label = "wallpaperTabScale",
    )
    val blurRadius by animateDpAsState(
        targetValue = wallpaperBlurDp(isHome, supportsBlur, targetBlur).dp,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "wallpaperBlur",
    )
    val homeVignetteAlpha by animateFloatAsState(
        targetValue = if (isHome) 1f else 0f,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "wallpaperHomeVignetteAlpha",
    )
    val secondaryScrimAlpha by animateFloatAsState(
        targetValue = if (isHome) 0f else wallpaperScrim(targetDim, glass),
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "wallpaperSecondaryScrimAlpha",
    )
    val tintAlpha by animateFloatAsState(
        targetValue = strength.tintAlpha(glass),
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "wallpaperTintAlpha",
    )

    Box(modifier.clipToBounds().background(colors.surface)) {
        if (path != null) {
            val context = LocalContext.current
            val imageLayerModifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = tabScale
                    scaleY = tabScale
                }
                .let { baseModifier ->
                    if (supportsBlur && blurRadius > 0.dp) baseModifier.blur(blurRadius) else baseModifier
                }

            Crossfade(
                targetState = path to revision,
                modifier = imageLayerModifier,
                animationSpec = SolaceMotion.defaultEffectsSpec(),
                label = "wallpaperRevisionCrossfade",
            ) { (targetPath, targetRevision) ->
                val request = remember(context, targetPath, targetRevision) {
                    ImageRequest.Builder(context)
                        .data(File(targetPath))
                        .memoryCacheKeyExtra("wallpaperRevision", targetRevision.orEmpty())
                        .build()
                }
                var isLoaded by remember(targetPath, targetRevision) { mutableStateOf(false) }
                val entranceAlpha by animateFloatAsState(
                    targetValue = if (isLoaded) 1f else 0f,
                    animationSpec = SolaceMotion.defaultEffectsSpec(),
                    label = "wallpaperEntranceAlpha",
                )
                val entranceScale by animateFloatAsState(
                    targetValue = if (isLoaded) 1.0f else 1.04f,
                    animationSpec = SolaceMotion.defaultSpatialSpec(),
                    label = "wallpaperEntranceScale",
                )
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    onSuccess = { isLoaded = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = entranceAlpha
                            scaleX = entranceScale
                            scaleY = entranceScale
                        },
                    contentScale = ContentScale.Crop,
                )
            }

            val homeVignetteBrush = remember(colors.surface, targetDim, glass, supportsBlur, strength, dimAlphaOverride) {
                val center = if (glass && supportsBlur && strength == WallpaperEffectStrength.MEDIUM && dimAlphaOverride == null) {
                    0.36f
                } else (0.28f + targetDim * 0.38f).coerceAtMost(0.70f)
                Brush.verticalGradient(
                    0.00f to colors.surface.copy(alpha = (0.78f + targetDim * 0.18f).coerceAtMost(0.92f)),
                    0.24f to colors.surface.copy(alpha = (0.36f + targetDim * 0.36f).coerceAtMost(0.80f)),
                    0.46f to colors.surface.copy(alpha = center),
                    0.72f to colors.surface.copy(alpha = (0.45f + targetDim * 0.35f).coerceAtMost(0.90f)),
                    1.00f to colors.surface.copy(alpha = (0.64f + targetDim * 0.30f).coerceAtMost(0.94f)),
                )
            }

            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = homeVignetteAlpha }
                    .background(homeVignetteBrush),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = secondaryScrimAlpha }
                    .background(colors.surface),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = tintAlpha }
                    .background(colors.primaryContainer),
            )
        }
    }
}
