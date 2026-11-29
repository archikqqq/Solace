package com.v2nox.app.ui.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceMotion
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceMotion
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes
import com.v2nox.app.ui.designsystem.tokens.SolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceTypography
import com.v2nox.app.ui.designsystem.tokens.solaceColorScheme
import com.v2nox.app.ui.designsystem.tokens.solaceExtendedColors
import com.v2nox.app.ui.theme.SolaceMotion as ExpressiveMotionScheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SolaceDesignTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    spacing: SolaceSpacing = SolaceSpacing(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSolaceExtendedColors provides solaceExtendedColors(darkTheme),
        LocalSolaceSpacing provides spacing,
        LocalSolaceMotion provides SolaceMotion,
    ) {
        MaterialExpressiveTheme(
            colorScheme = solaceColorScheme(darkTheme, dynamicColor),
            typography = SolaceTypography.scale,
            shapes = SolaceShapes.material,
            motionScheme = ExpressiveMotionScheme,
            content = content,
        )
    }
}

@Preview(name = "Light", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
internal annotation class SolacePreviews

@Composable
internal fun SolacePreview(content: @Composable () -> Unit) {
    val nightMode = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK
    SolaceDesignTheme(darkTheme = nightMode == Configuration.UI_MODE_NIGHT_YES, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            androidx.compose.foundation.layout.Box(
                Modifier.padding(LocalSolaceSpacing.current.innerPadding),
            ) { content() }
        }
    }
}
