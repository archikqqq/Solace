package com.v2nox.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.v2nox.app.ui.components.MorphingPolygonShape
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceErrorBanner
import com.v2nox.app.ui.components.frostedSurface
import com.v2nox.app.ui.components.scrollBlurSource
import com.v2nox.app.ui.components.segmentedItemShape
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceTypography
import com.v2nox.app.ui.theme.SolaceMotion
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Dashboard(
    state: MainUiState,
    onToggle: () -> Unit,
    onServers: () -> Unit,
    onPing: () -> Unit,
    onRefreshActive: () -> Unit,
    onQuickSelect: (ServerConfig) -> Unit,
    onToggleRussiaRouting: (Boolean) -> Unit,
    onOpenLogs: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val connected = state.vpnState == VpnState.CONNECTED
    val idle = state.vpnState == VpnState.DISCONNECTED
    val needsServer = idle && state.activeConfig == null
    val spacing = LocalSolaceSpacing.current
    val scheme = MaterialTheme.colorScheme

    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight - LocalDockHeight.current < 660.dp
        val showLeadingIcons = maxWidth.value >= 288f * LocalDensity.current.fontScale
        LazyColumn(
            modifier = Modifier.widthIn(max = 552.dp).fillMaxSize().scrollBlurSource(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal, end = spacing.screenHorizontal,
                top = 12.dp, bottom = FloatingDockContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(painterResource(R.drawable.solace_icon), null, Modifier.size(48.dp))
                    Text(
                        text = "Solace",
                        modifier = Modifier.weight(1f).padding(start = 10.dp),
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                    )
                    FilledTonalIconButton(
                        onClick = onOpenLogs,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                        ),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = "Журнал работы")
                    }
                }
            }

            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = if (compact) 4.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HeroMorphConnectButton(
                        state = state.vpnState,
                        needsServer = needsServer,
                        onClick = if (needsServer) onServers else onToggle,
                        modifier = Modifier.size(if (compact) 132.dp else 192.dp),
                    )
                    Column(
                        modifier = Modifier.animateContentSize(SolaceMotion.defaultSpatialSpec(), alignment = Alignment.TopCenter),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = when (state.vpnState) {
                                VpnState.CONNECTED -> "VPN подключён"
                                VpnState.CONNECTING -> "Подключение…"
                                VpnState.STOPPING -> "Отключение…"
                                VpnState.DISCONNECTED -> "VPN отключён"
                            },
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = if (compact) MaterialTheme.typography.headlineSmallEmphasized else MaterialTheme.typography.headlineLargeEmphasized,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (connected) SessionTimer(state.connectedSinceMs) else Text(
                            text = when {
                                needsServer -> "Выберите профиль для подключения"
                                idle -> "Нажмите, чтобы подключиться"
                                state.vpnState == VpnState.CONNECTING -> "Нажмите, чтобы отменить"
                                else -> "Завершаем соединение…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Box(Modifier.padding(top = spacing.cardGap)) { TelemetryRow(state, onPing) }
            }
            item {
                SegmentedColumn {
                    val server = state.activeConfig
                    SegmentedListItem(
                        headline = server?.name ?: "Выбрать сервер",
                        supportingText = if (server == null) "Профили и подписки" else "${server.protocol} · ${server.address}",
                        index = 0,
                        count = 2,
                        leadingContent = if (showLeadingIcons) { { Icon(Icons.Rounded.Dns, null) } } else null,
                        trailingContent = {
                            if (server == null) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
                            } else {
                                FilledTonalIconButton(
                                    onClick = onRefreshActive,
                                    enabled = !state.isRefreshingActive && !state.isRefreshingAll &&
                                        state.refreshingSubscriptionId == null && state.pingingServerId == null,
                                ) {
                                    if (state.isRefreshingActive) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp).semantics { contentDescription = "Обновление конфигурации" },
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Refresh, "Обновить конфигурацию")
                                    }
                                }
                            }
                        },
                        onClick = onServers,
                    )
                    SegmentedSwitchItem(
                        headline = "Сайты России",
                        supportingText = if (state.routeRussiaDirect) "Напрямую, без VPN" else "Через VPN",
                        checked = state.routeRussiaDirect,
                        onCheckedChange = onToggleRussiaRouting,
                        index = 1,
                        count = 2,
                        leadingContent = if (showLeadingIcons) { { Icon(Icons.Rounded.Language, null) } } else null,
                    )
                }
            }
            if (state.savedConfigs.size > 1) {
                item { QuickServerRow(state, onQuickSelect) }
            }
            state.errorMessage?.let { message ->
                item {
                    val canRetry = idle && !needsServer
                    SolaceErrorBanner(
                        message = message,
                        retryLabel = if (canRetry) "Повторить" else null,
                        onRetry = if (canRetry) onToggle else null,
                        onDismiss = onDismissError,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroMorphConnectButton(
    state: VpnState,
    needsServer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val connected = state == VpnState.CONNECTED
    val busy = state == VpnState.CONNECTING || state == VpnState.STOPPING

    val morph = remember {
        Morph(start = MaterialShapes.Circle, end = MaterialShapes.Cookie9Sided)
    }
    val morphProgress by animateFloatAsState(
        targetValue = if (connected) 1f else if (busy) 0.55f else 0f,
        animationSpec = SolaceMotion.slowSpatialSpec(),
        label = "heroMorphProgress",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = SolaceMotion.fastSpatialSpec(),
        label = "heroPressScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (connected) cs.primary else cs.primaryContainer,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "heroContainerColor",
    )
    val iconColor by animateColorAsState(
        targetValue = if (connected) cs.onPrimary else cs.onPrimaryContainer,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "heroIconColor",
    )
    val buttonShape = remember(morph, morphProgress) { MorphingPolygonShape(morph, morphProgress) }
    // Keep the last angle as the shape morphs back to a circle on disconnect.
    val stoppedAngle = remember { mutableFloatStateOf(0f) }
    val rotation = if (connected) {
        val start = stoppedAngle.floatValue % 360f
        val angle = rememberInfiniteTransition(label = "connectedButton").animateFloat(
            initialValue = start, targetValue = start + 360f,
            animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
            label = "buttonRotation",
        )
        DisposableEffect(angle) {
            onDispose { stoppedAngle.floatValue = angle.value }
        }
        angle
    } else stoppedAngle
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Button,
                enabled = state != VpnState.STOPPING,
                onClick = onClick,
            )
            .semantics {
                contentDescription = when {
                    needsServer -> "Выбрать профиль"
                    state == VpnState.CONNECTING -> "Отменить подключение"
                    connected || state == VpnState.STOPPING -> "Отключить VPN"
                    else -> "Подключить VPN"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().graphicsLayer { rotationZ = rotation.value }) {
            Box(Modifier.matchParentSize().background(cs.primaryContainer, buttonShape))
            Box(Modifier.matchParentSize().padding(12.dp).background(containerColor, buttonShape))
        }
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(68.dp),
                color = iconColor,
                trackColor = iconColor.copy(alpha = 0.22f),
            )
            if (state == VpnState.CONNECTING) Icon(Icons.Rounded.Close, null, Modifier.size(34.dp), tint = iconColor)
        } else {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@Composable
private fun SessionTimer(start: Long?) {
    var now by remember(start) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(start) {
        if (start == null) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    Text(
        text = formatDuration(((now - (start ?: now)) / 1_000L).coerceAtLeast(0)),
        style = SolaceTypography.timer,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
private fun TelemetryRow(state: MainUiState, onPing: () -> Unit) {
    val connected = state.vpnState == VpnState.CONNECTED
    val activeId = state.activeConfig?.id
    val ping = activeId?.let { state.pingResults[it] }
    val pingDisplay = when {
        activeId != null && state.pingingServerId == activeId -> "Замер…"
        activeId == null -> "—"
        ping == null -> "Измерить"
        ping < 0 -> "Ошибка"
        else -> "$ping мс"
    }
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth.value < 312f * LocalDensity.current.fontScale
        FlowRow(
            maxItemsInEachRow = if (stacked) 1 else 3,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            @Composable
            fun Metric(index: Int, label: String, icon: ImageVector, value: String, action: Modifier = Modifier) {
                val shape = if (stacked) segmentedItemShape(index, 3) else RoundedCornerShape(20.dp)
                FlowRow(
                    modifier = Modifier.weight(1f)
                        .frostedSurface(shape, colors.surfaceContainer)
                        .then(action)
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = if (stacked) 16.dp else 6.dp, vertical = 12.dp),
                    horizontalArrangement = if (stacked) Arrangement.SpaceBetween else Arrangement.Center,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    maxItemsInEachRow = if (stacked) 2 else 1,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(icon, null, Modifier.size(16.dp), tint = colors.primary)
                        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    }
                    Text(
                        text = value,
                        style = SolaceTypography.speed,
                        color = if (index != 2) colors.onSurface else if (ping != null && ping < 0) colors.error else colors.primary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Metric(0, "Приём", Icons.Rounded.ArrowDownward, if (connected) formatSpeed(state.downloadBytesPerSec) else "—")
            Metric(1, "Отдача", Icons.Rounded.ArrowUpward, if (connected) formatSpeed(state.uploadBytesPerSec) else "—")
            Metric(2, "Пинг", Icons.Rounded.NetworkCheck, pingDisplay, Modifier.clickable(
                enabled = activeId != null && state.pingingServerId == null,
                role = Role.Button,
                onClickLabel = "Измерить пинг",
                onClick = onPing,
            ))
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatSpeed(bytesPerSec: Long): String = when {
    bytesPerSec >= 1_000_000_000L -> String.format(Locale.US, "%.1f ГБ/с", bytesPerSec / 1_000_000_000.0)
    bytesPerSec >= 1_000_000L -> String.format(Locale.US, "%.1f МБ/с", bytesPerSec / 1_000_000.0)
    bytesPerSec >= 1_000L -> String.format(Locale.US, "%d КБ/с", bytesPerSec / 1_000L)
    else -> "${bytesPerSec} Б/с"
}

@Composable
private fun QuickServerRow(state: MainUiState, onSelect: (ServerConfig) -> Unit, modifier: Modifier = Modifier) {
    val active = state.activeConfig?.id
    LazyRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(state.savedConfigs, key = { _, server -> server.id }) { index, config ->
            FilterChip(
                selected = config.id == active,
                onClick = { onSelect(config) },
                label = {
                    Text(
                        config.name,
                        modifier = Modifier.widthIn(max = 212.dp),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = if (config.id == active) {
                    { Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp)) }
                } else null,
                shape = if (config.id == active) CircleShape else RoundedCornerShape(12.dp),
                border = null,
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Доброе утро!"
    in 12..16 -> "Добрый день!"
    in 17..22 -> "Добрый вечер!"
    else -> "Доброй ночи!"
}
