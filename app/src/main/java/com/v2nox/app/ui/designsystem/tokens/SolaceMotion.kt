package com.v2nox.app.ui.designsystem.tokens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.staticCompositionLocalOf

object SolaceMotion {
    fun <T> spatialSpring(): SpringSpec<T> = spring(dampingRatio = 0.75f, stiffness = 380f)

    fun <T> effectsSpring(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 800f)
}

val LocalSolaceMotion = staticCompositionLocalOf { SolaceMotion }
