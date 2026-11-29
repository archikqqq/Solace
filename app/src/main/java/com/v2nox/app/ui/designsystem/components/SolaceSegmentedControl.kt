package com.v2nox.app.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.designsystem.SolacePreview
import com.v2nox.app.ui.designsystem.SolacePreviews
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceMotion
import com.v2nox.app.ui.designsystem.tokens.SolaceHaptics
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes
import com.v2nox.app.ui.designsystem.tokens.solaceMorphedShape

@Composable
fun SolaceSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return

    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val motion = LocalSolaceMotion.current
    Row(
        modifier = modifier
            .selectableGroup()
            .background(colors.surfaceContainer, SolaceShapes.pill)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val shape = solaceMorphedShape(
                resting = SolaceShapes.medium,
                pressed = enabled && pressed,
                selected = selected,
                selectedRadius = SolaceShapes.card,
            )
            val container by animateColorAsState(
                if (selected) colors.primaryContainer else colors.surfaceContainer,
                motion.effectsSpring(),
                label = "Solace segment container",
            )
            val foreground = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(container)
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        interactionSource = interaction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = {
                            if (!selected) {
                                SolaceHaptics.Select.perform(haptic)
                                onSelected(index)
                            }
                        },
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (enabled) foreground else foreground.copy(alpha = 0.38f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@SolacePreviews
@Composable
private fun SolaceSegmentedControlPreview() = SolacePreview {
    var selected by remember { mutableIntStateOf(0) }
    SolaceSegmentedControl(listOf("Auto", "TCP", "UDP"), selected, onSelected = { selected = it })
}
