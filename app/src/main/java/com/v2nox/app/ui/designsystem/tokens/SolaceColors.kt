package com.v2nox.app.ui.designsystem.tokens

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.v2nox.app.ui.theme.DarkColorScheme
import com.v2nox.app.ui.theme.LightColorScheme

@Immutable
data class SolaceSignalColor(val container: Color, val content: Color)

@Immutable
data class SolaceExtendedColors(
    val connected: SolaceSignalColor,
    val connecting: SolaceSignalColor,
    val disconnected: SolaceSignalColor,
    val error: SolaceSignalColor,
    val pingGood: SolaceSignalColor,
    val pingMedium: SolaceSignalColor,
    val pingBad: SolaceSignalColor,
)

private val darkNeutral = DarkColorScheme.copy(
    surface = Color(0xFF131314),
    background = Color(0xFF131314),
    surfaceDim = Color(0xFF131314),
    surfaceBright = Color(0xFF393B3D),
    surfaceContainerLowest = Color(0xFF0E0E0F),
    surfaceContainerLow = Color(0xFF1B1C1D),
    surfaceContainer = Color(0xFF212223),
    surfaceContainerHigh = Color(0xFF282A2C),
    surfaceContainerHighest = Color(0xFF333537),
    onSurface = Color(0xFFE3E3E3),
    onBackground = Color(0xFFE3E3E3),
    surfaceVariant = Color(0xFF444749),
    onSurfaceVariant = Color(0xFFC4C7C5),
    outline = Color(0xFF8E918F),
    outlineVariant = Color(0xFF444749),
    inverseSurface = Color(0xFFE3E3E3),
    inverseOnSurface = Color(0xFF303030),
)

private val lightNeutral = LightColorScheme.copy(
    surface = Color(0xFFFAFAFA),
    background = Color(0xFFFAFAFA),
    surfaceDim = Color(0xFFDADADA),
    surfaceBright = Color(0xFFFAFAFA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F4F4),
    surfaceContainer = Color(0xFFEFEFEF),
    surfaceContainerHigh = Color(0xFFE9E9E9),
    surfaceContainerHighest = Color(0xFFE3E3E3),
    onSurface = Color(0xFF131314),
    onBackground = Color(0xFF131314),
    surfaceVariant = Color(0xFFE0E3E1),
    onSurfaceVariant = Color(0xFF444749),
    outline = Color(0xFF747775),
    outlineVariant = Color(0xFFC4C7C5),
    inverseSurface = Color(0xFF282A2C),
    inverseOnSurface = Color(0xFFF4F4F4),
)

internal fun solaceExtendedColors(darkTheme: Boolean): SolaceExtendedColors {
    val positive = if (darkTheme) signal(0xFF123C2D, 0xFF9FE3BC) else signal(0xFFD5F5E2, 0xFF135238)
    val pending = if (darkTheme) signal(0xFF493304, 0xFFFFDB97) else signal(0xFFFFEDCB, 0xFF634400)
    val idle = if (darkTheme) signal(0xFF282A2C, 0xFFE3E3E3) else signal(0xFFE9E9E9, 0xFF282A2C)
    val negative = if (darkTheme) signal(0xFF582923, 0xFFFFDAD6) else signal(0xFFFFDAD6, 0xFF7B201A)
    return SolaceExtendedColors(
        connected = positive,
        connecting = pending,
        disconnected = idle,
        error = negative,
        pingGood = positive,
        pingMedium = pending,
        pingBad = negative,
    )
}

private fun signal(container: Long, content: Long) =
    SolaceSignalColor(Color(container), Color(content))

val LocalSolaceExtendedColors = staticCompositionLocalOf { solaceExtendedColors(false) }

@Composable
internal fun solaceColorScheme(darkTheme: Boolean, dynamicColor: Boolean): ColorScheme {
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    return if (darkTheme) darkNeutral else lightNeutral
}
