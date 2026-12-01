package com.v2nox.app

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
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
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.background(colors.background)) {
        if (path != null) {
            val context = LocalContext.current
            val request = remember(context, path, revision) {
                ImageRequest.Builder(context)
                    .data(File(path))
                    .memoryCacheKeyExtra("wallpaperRevision", revision.orEmpty())
                    .build()
            }
            val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val imageModifier = Modifier.fillMaxSize()
            key(revision) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    modifier = if (supportsBlur) imageModifier.blur(strength.blurDp.dp) else imageModifier,
                    contentScale = ContentScale.Crop,
                )
            }
            Box(Modifier.matchParentSize().background(colors.surface.copy(alpha = strength.surfaceAlpha(supportsBlur))))
            Box(Modifier.matchParentSize().background(colors.primaryContainer.copy(alpha = strength.tintAlpha)))
        }
    }
}
