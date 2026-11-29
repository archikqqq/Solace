package com.v2nox.app.ui.designsystem.tokens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object SolaceShapes {
    val compact = 4.dp
    val chip = 8.dp
    val pressed = 12.dp
    val medium = 16.dp
    val card = 24.dp
    val largeCard = 32.dp
    val pill = CircleShape

    val material = Shapes(
        extraSmall = RoundedCornerShape(compact),
        small = RoundedCornerShape(chip),
        medium = RoundedCornerShape(medium),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(largeCard),
    )
}

@Composable
fun solaceMorphedShape(
    resting: Dp,
    pressed: Boolean,
    selected: Boolean = false,
    selectedRadius: Dp = resting,
    pressedRadius: Dp = SolaceShapes.pressed,
): RoundedCornerShape {
    val target = when {
        pressed -> pressedRadius
        selected -> selectedRadius
        else -> resting
    }
    val radius by animateDpAsState(
        targetValue = target,
        animationSpec = LocalSolaceMotion.current.spatialSpring(),
        label = "Solace corner radius",
    )
    return RoundedCornerShape(radius.coerceAtLeast(0.dp))
}
