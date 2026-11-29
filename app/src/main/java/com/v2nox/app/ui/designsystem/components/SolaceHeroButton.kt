package com.v2nox.app.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.designsystem.SolacePreview
import com.v2nox.app.ui.designsystem.SolacePreviews
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceMotion
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceHaptics
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes
import com.v2nox.app.ui.designsystem.tokens.solaceMorphedShape

@Composable
fun SolaceHeroButton(
    state: SolaceConnectionState,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val motion = LocalSolaceMotion.current
    val connected = state == SolaceConnectionState.Connected
    val busy = state == SolaceConnectionState.Connecting
    val colorPair = when (state) {
        SolaceConnectionState.Connected -> colors.primaryContainer to colors.onPrimaryContainer
        SolaceConnectionState.Connecting -> colors.secondaryContainer to colors.onSecondaryContainer
        SolaceConnectionState.Disconnected -> colors.primary to colors.onPrimary
        SolaceConnectionState.Error -> colors.errorContainer to colors.onErrorContainer
    }
    val container by animateColorAsState(
        colorPair.first,
        motion.effectsSpring(),
        label = "Solace hero container",
    )
    val contentColor by animateColorAsState(
        colorPair.second,
        motion.effectsSpring(),
        label = "Solace hero content",
    )

    Button(
        onClick = {
            val pattern = if (connected) SolaceHaptics.Deactivate else SolaceHaptics.Activate
            pattern.perform(haptic)
            onClick()
        },
        modifier = modifier.heightIn(min = 64.dp),
        enabled = enabled && !busy,
        shape = solaceMorphedShape(
            resting = SolaceShapes.largeCard,
            pressed = enabled && !busy && pressed,
            selected = connected,
            selectedRadius = SolaceShapes.medium,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContainerColor = if (busy) container else colors.onSurface.copy(alpha = 0.12f),
            disabledContentColor = if (busy) contentColor else colors.onSurface.copy(alpha = 0.38f),
        ),
        interactionSource = interaction,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LocalSolaceSpacing.current.chipGap),
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp).clearAndSetSemantics {},
                    color = contentColor,
                    strokeWidth = 2.dp,
                )
            }
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@SolacePreviews
@Composable
private fun SolaceHeroButtonPreview() = SolacePreview {
    SolaceHeroButton(SolaceConnectionState.Disconnected, "Connect", onClick = {})
}
