package com.v2nox.app.ui.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.designsystem.SolacePreview
import com.v2nox.app.ui.designsystem.SolacePreviews
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceMotion
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes
import com.v2nox.app.ui.designsystem.tokens.solaceMorphedShape

@Composable
fun SolaceCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    cornerRadius: Dp = SolaceShapes.card,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val padding = LocalSolaceSpacing.current.innerPadding
    if (onClick == null) {
        Surface(modifier = modifier, color = color, shape = RoundedCornerShape(cornerRadius)) {
            Box(Modifier.padding(padding), content = content)
        }
        return
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.98f else 1f,
        animationSpec = LocalSolaceMotion.current.spatialSpring(),
        label = "Solace card scale",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        shape = solaceMorphedShape(cornerRadius, pressed = enabled && pressed),
        color = color,
        interactionSource = interaction,
    ) {
        Box(Modifier.padding(padding), content = content)
    }
}

@SolacePreviews
@Composable
private fun SolaceCardPreview() = SolacePreview {
    SolaceCard(onClick = {}) { Text("Frankfurt · DE", style = MaterialTheme.typography.titleMedium) }
}
