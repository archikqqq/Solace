package com.v2nox.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceMotion
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceMotion as DesignSystemMotion
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes
import com.v2nox.app.ui.designsystem.tokens.SolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.solaceExtendedColors

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val SolaceMotion: MotionScheme = MotionScheme.expressive()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val SolaceStandardMotion: MotionScheme = MotionScheme.standard()

internal val LocalHasCustomWallpaper = staticCompositionLocalOf { false }
internal val LocalIsOledBlack = staticCompositionLocalOf { false }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SolaceExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    oledBlack: Boolean = false,
    dynamicColor: Boolean = true,
    hasWallpaper: Boolean = false,
    spacing: SolaceSpacing = SolaceSpacing(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val effectiveScheme = if (darkTheme && oledBlack) baseScheme.asOledBlackScheme() else baseScheme
    val typography = remember(context) { buildSolaceTypography(context) }

    CompositionLocalProvider(
        LocalSolaceExtendedColors provides solaceExtendedColors(darkTheme),
        LocalSolaceSpacing provides spacing,
        LocalSolaceMotion provides DesignSystemMotion,
        LocalHasCustomWallpaper provides hasWallpaper,
        LocalIsOledBlack provides (darkTheme && oledBlack),
    ) {
        MaterialExpressiveTheme(
            colorScheme = effectiveScheme,
            motionScheme = SolaceMotion,
            typography = typography,
            shapes = SolaceShapes.material,
            content = content,
        )
    }
}

@Composable
fun V2NoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    oledBlack: Boolean = false,
    hasWallpaper: Boolean = false,
    content: @Composable () -> Unit,
) {
    SolaceExpressiveTheme(
        darkTheme = darkTheme,
        oledBlack = oledBlack,
        dynamicColor = dynamicColor,
        hasWallpaper = hasWallpaper,
        content = content,
    )
}
