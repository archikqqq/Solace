package com.v2nox.app.ui.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SolaceSpacing(
    val screenHorizontal: Dp = 16.dp,
    val cardGap: Dp = 12.dp,
    val innerPadding: Dp = 16.dp,
    val chipGap: Dp = 8.dp,
)

val LocalSolaceSpacing = staticCompositionLocalOf { SolaceSpacing() }
