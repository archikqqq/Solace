package com.v2nox.app.ui.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceSpacing
import com.v2nox.app.ui.theme.SolaceExpressiveTheme

@Composable
fun SolaceDesignTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    oledBlack: Boolean = false,
    spacing: SolaceSpacing = SolaceSpacing(),
    content: @Composable () -> Unit,
) {
    SolaceExpressiveTheme(
        darkTheme = darkTheme,
        oledBlack = oledBlack,
        dynamicColor = dynamicColor,
        spacing = spacing,
        content = content,
    )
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
