package com.v2nox.app

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.v2nox.app.ui.designsystem.tokens.SolaceMotion
import java.io.File

internal enum class WallpaperEffectStrength(val blurDp: Int, private val surfaceAlpha: Float, val tintAlpha: Float) {
    LIGHT(3, 0.25f, 0.08f),
    MEDIUM(6, 0.42f, 0.12f),
    STRONG(12, 0.60f, 0.16f);

    fun surfaceAlpha(supportsBlur: Boolean): Float = surfaceAlpha + if (supportsBlur) 0f else 0.15f
}

@Composable
internal fun WallpaperBackground(
    path: String?,
    revision: String?,
    strength: WallpaperEffectStrength,
    modifier: Modifier = Modifier,
    isHome: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val tabScale by animateFloatAsState(
        targetValue = if (isHome) 1.0f else 1.07f,
        animationSpec = SolaceMotion.spatialSpring(),
        label = "wallpaperTabScale",
    )
    val blurRadius by animateDpAsState(
        targetValue = if (isHome || !supportsBlur) 0.dp else strength.blurDp.dp,
        animationSpec = SolaceMotion.effectsSpring(),
        label = "wallpaperBlur",
    )
    val homeVignetteAlpha by animateFloatAsState(
        targetValue = if (isHome) 1f else 0f,
        animationSpec = SolaceMotion.effectsSpring(),
        label = "wallpaperHomeVignetteAlpha",
    )
    val secondaryScrimAlpha by animateFloatAsState(
        targetValue = if (isHome) 0f else (strength.surfaceAlpha(supportsBlur) + 0.14f).coerceAtMost(0.85f),
        animationSpec = SolaceMotion.effectsSpring(),
        label = "wallpaperSecondaryScrimAlpha",
    )
    val tintAlpha by animateFloatAsState(
        targetValue = strength.tintAlpha,
        animationSpec = SolaceMotion.effectsSpring(),
        label = "wallpaperTintAlpha",
    )

    Box(modifier.clipToBounds().background(colors.background)) {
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
                animationSpec = SolaceMotion.effectsSpring(),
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
                    animationSpec = SolaceMotion.effectsSpring(),
                    label = "wallpaperEntranceAlpha",
                )
                val entranceScale by animateFloatAsState(
                    targetValue = if (isLoaded) 1.0f else 1.05f,
                    animationSpec = SolaceMotion.spatialSpring(),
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

            val homeVignetteBrush = remember(colors.surface, strength) {
                val base = strength.surfaceAlpha(supportsBlur = true)
                Brush.verticalGradient(
                    0.00f to colors.surface.copy(alpha = 0.48f + base * 0.35f),
                    0.22f to colors.surface.copy(alpha = 0.18f + base * 0.20f),
                    0.40f to colors.surface.copy(alpha = 0.06f),
                    0.56f to colors.surface.copy(alpha = 0.22f + base * 0.25f),
                    0.78f to colors.surface.copy(alpha = 0.52f + base * 0.35f),
                    1.00f to colors.surface.copy(alpha = 0.62f + base * 0.30f),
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
