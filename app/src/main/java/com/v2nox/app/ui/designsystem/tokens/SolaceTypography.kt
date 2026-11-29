package com.v2nox.app.ui.designsystem.tokens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import com.v2nox.app.ui.theme.Typography

object SolaceTypography {
    val scale = Typography

    val ping: TextStyle
        @Composable get() = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")

    val speed: TextStyle
        @Composable get() = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")

    val timer: TextStyle
        @Composable get() = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
}
