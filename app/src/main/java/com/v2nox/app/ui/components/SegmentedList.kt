package com.v2nox.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.theme.SolaceStandardMotion
import com.v2nox.app.ui.designsystem.tokens.SolaceShapes

/**
 * Material 3 Expressive segmented list corner geometry:
 * 20.dp outer group corners, 4.dp inner item corners, 4.dp gap between items.
 */
object SegmentedListDefaults {
    val OuterCorner: Dp = SolaceShapes.card
    val InnerCorner: Dp = SolaceShapes.compact
    val ItemGap: Dp = 4.dp
}

fun horizontalSegmentedItemShape(index: Int, count: Int): RoundedCornerShape = RoundedCornerShape(
    topStart = if (index <= 0) SegmentedListDefaults.OuterCorner else SegmentedListDefaults.InnerCorner,
    bottomStart = if (index <= 0) SegmentedListDefaults.OuterCorner else SegmentedListDefaults.InnerCorner,
    topEnd = if (index >= count - 1) SegmentedListDefaults.OuterCorner else SegmentedListDefaults.InnerCorner,
    bottomEnd = if (index >= count - 1) SegmentedListDefaults.OuterCorner else SegmentedListDefaults.InnerCorner,
)

fun segmentedItemShape(
    index: Int,
    count: Int,
    outerCorner: Dp = SegmentedListDefaults.OuterCorner,
    innerCorner: Dp = SegmentedListDefaults.InnerCorner,
): RoundedCornerShape {
    val isFirst = index <= 0
    val isLast = index >= count - 1
    return RoundedCornerShape(
        topStart = if (isFirst) outerCorner else innerCorner,
        topEnd = if (isFirst) outerCorner else innerCorner,
        bottomStart = if (isLast) outerCorner else innerCorner,
        bottomEnd = if (isLast) outerCorner else innerCorner,
    )
}

@Composable
fun SegmentedSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = if (LocalWallpaperScrim.current < 1f) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .then(if (LocalWallpaperScrim.current < 1f) Modifier
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp) else Modifier)
                .semantics { heading() },
        )
        if (action != null) action()
    }
}

@Composable
fun SegmentedColumn(
    modifier: Modifier = Modifier,
    verticalGap: Dp = SegmentedListDefaults.ItemGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(verticalGap),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedListItem(
    headline: String,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
    supportingText: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    containerColor: Color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val shape = segmentedItemShape(index, count)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && enabled) 0.985f else 1f,
        animationSpec = SolaceStandardMotion.fastSpatialSpec(),
        label = "segmentedItemScale",
    )
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = SolaceStandardMotion.defaultEffectsSpec(),
        label = "segmentedItemBg",
    )
    val animatedFg by animateColorAsState(
        targetValue = contentColor,
        animationSpec = SolaceStandardMotion.defaultEffectsSpec(),
        label = "segmentedItemFg",
    )
    val haptic = LocalHapticFeedback.current
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Button,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            },
        )
    } else Modifier

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .contentSurface(shape, animatedBg, selected)
            .then(clickMod)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    leadingContent()
                }
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (LocalSolaceHaze.current != null) 4.dp else 2.dp),
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) animatedFg else animatedFg.copy(alpha = 0.38f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) {
                        if (selected) animatedFg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                    } else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingContent != null) {
            Spacer(Modifier.width(12.dp))
            CompositionLocalProvider(LocalContentColor provides animatedFg) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = trailingContent,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedSwitchItem(
    headline: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
    supportingText: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val shape = segmentedItemShape(index, count)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = SolaceStandardMotion.fastSpatialSpec(),
        label = "segmentedSwitchScale",
    )
    val fg = cs.onSurface

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .contentSurface(shape, cs.surfaceContainer)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onCheckedChange(it)
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (checked) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
                contentColor = if (checked) cs.primary else cs.onSurfaceVariant,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    leadingContent()
                }
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (LocalSolaceHaze.current != null) 4.dp else 2.dp)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) fg else fg.copy(alpha = 0.38f),
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) {
                        if (checked) fg.copy(alpha = 0.85f) else cs.onSurfaceVariant
                    } else cs.onSurfaceVariant.copy(alpha = 0.38f),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                disabledCheckedThumbColor = cs.onSurface.copy(alpha = 0.38f),
                disabledCheckedTrackColor = cs.surfaceVariant.copy(alpha = 0.6f),
                disabledCheckedBorderColor = cs.outline.copy(alpha = 0.38f),
                disabledUncheckedThumbColor = cs.onSurfaceVariant.copy(alpha = 0.38f),
                disabledUncheckedTrackColor = cs.surfaceContainerHighest,
                disabledUncheckedBorderColor = cs.outline.copy(alpha = 0.3f),
            ),
            thumbContent = {
                if (checked) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize))
                } else {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize).alpha(0.45f))
                }
            },
        )
    }
}
