package com.v2nox.app
import com.v2nox.app.ui.components.frostedSurface

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.components.segmentedItemShape
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import com.v2nox.app.ui.theme.SolaceStandardMotion

/**
 * M3 Expressive server card inside a segmented list group.
 * Uses pure tonal containment (no decorative borders) and color-coded latency pills.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProfileCard(
    config: ServerConfig,
    index: Int,
    count: Int,
    selected: Boolean,
    pingMs: Long?,
    pinging: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onPing: () -> Unit = {},
    onEditConfig: () -> Unit = {},
    onShowQr: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalSolaceExtendedColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = SolaceStandardMotion.fastSpatialSpec(),
        label = "profileCardScale",
    )
    val container by animateColorAsState(
        targetValue = if (selected) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        animationSpec = SolaceStandardMotion.defaultEffectsSpec(),
        label = "profileSelection",
    )
    val contentColor = scheme.onSurface
    val details = remember(config) { profileBadges(config) }
    var menuExpanded by remember { mutableStateOf(false) }

    val pingBadge: Pair<String, Pair<Color, Color>>? = when {
        pinging -> "Замер…" to (scheme.surfaceContainerHigh to scheme.onSurfaceVariant)
        pingMs == null -> null
        pingMs < 0 -> "Недоступен" to (ext.pingBad.container to ext.pingBad.content)
        pingMs >= 300 -> "$pingMs мс" to (ext.pingBad.container to ext.pingBad.content)
        pingMs >= 150 -> "$pingMs мс" to (ext.pingMedium.container to ext.pingMedium.content)
        else -> "$pingMs мс" to (ext.pingGood.container to ext.pingGood.content)
    }

    Card(
        onClick = onSelect,
        shape = segmentedItemShape(index, count),
        interactionSource = interactionSource,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
        ),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(Modifier.frostedSurface(segmentedItemShape(index, count), container))
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Dns,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = config.name,
                    style = if (selected) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ProfileBadge(
                        text = config.protocol.uppercase(),
                        containerColor = if (selected) scheme.primary.copy(alpha = 0.14f) else scheme.surfaceContainerHigh,
                        contentColor = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    )
                    details.forEach { badge ->
                        ProfileBadge(
                            text = badge,
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                        )
                    }
                    pingBadge?.let { (text, pair) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pair.first,
                            contentColor = pair.second,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (pinging) {
                                    CircularWavyProgressIndicator(Modifier.size(11.dp))
                                }
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Действия для ${config.name}")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(16.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text("Проверить пинг") },
                        leadingIcon = { Icon(Icons.Rounded.NetworkCheck, null) },
                        onClick = { menuExpanded = false; onPing() },
                    )
                    DropdownMenuItem(
                        text = { Text("Редактор конфигурации") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menuExpanded = false; onEditConfig() },
                    )
                    DropdownMenuItem(
                        text = { Text("Показать QR-код") },
                        leadingIcon = { Icon(Icons.Rounded.QrCode2, null) },
                        onClick = { menuExpanded = false; onShowQr() },
                    )
                    DropdownMenuItem(
                        text = { Text("Переименовать") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                        onClick = { menuExpanded = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить", color = scheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = scheme.error) },
                        onClick = { menuExpanded = false; onDelete() },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
