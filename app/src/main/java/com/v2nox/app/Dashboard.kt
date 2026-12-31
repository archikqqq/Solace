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
import androidx.compose.foundation.border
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.heightIn
import com.v2nox.app.ui.components.LocalGlassRequested
import com.v2nox.app.ui.components.LocalWallpaperScrim
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.compositeOver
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.v2nox.app.ui.components.MorphingPolygonShape
import com.v2nox.app.ui.components.LocalSolaceHaze
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceErrorBanner
import com.v2nox.app.ui.components.contentSurface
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
    traffic: Flow<TransferRate> = emptyFlow(),
    modifier: Modifier = Modifier,
) {
    val connected = state.vpnState == VpnState.CONNECTED
    val idle = state.vpnState.idle
    val needsServer = idle && state.activeConfig == null
    val spacing = LocalSolaceSpacing.current
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlassRequested.current
    val showCapsule = glass && (connected || idle)
    val protectStatus = LocalWallpaperScrim.current < 1f

    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight - LocalDockHeight.current < 660.dp || (glass && LocalDensity.current.fontScale >= 1.5f)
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
                        modifier = Modifier.animateContentSize(SolaceMotion.defaultSpatialSpec(), alignment = Alignment.TopCenter)
                            .then(if (protectStatus && !showCapsule) Modifier
                                .background(scheme.surface.copy(alpha = 0.92f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 20.dp, vertical = 12.dp) else Modifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(when {
                            !glass -> 4.dp
                            showCapsule -> 10.dp
                            else -> 6.dp
                        }),
                    ) {
                        Text(
                            text = state.vpnState.label,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = when {
                                compact -> MaterialTheme.typography.headlineSmallEmphasized
                                glass -> MaterialTheme.typography.headlineMediumEmphasized
                                else -> MaterialTheme.typography.headlineLargeEmphasized
                            }.let { style ->
                                if (protectStatus && showCapsule) style.copy(
                                    shadow = Shadow(scheme.surface, blurRadius = with(LocalDensity.current) { 3.dp.toPx() }),
                                ) else style
                            },
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (connected) {
                            SessionTimer(state.connectedSinceMs)
                        } else {
                            val hint = when {
                                needsServer -> "Выберите профиль для подключения"
                                idle -> "Нажмите, чтобы подключиться"
                                state.vpnState.cancellable -> "Нажмите, чтобы отменить"
                                else -> "Завершаем соединение…"
                            }
                            if (showCapsule) {
                                StatusCapsule(
                                    text = hint,
                                    icon = if (needsServer) Icons.Rounded.Dns else Icons.Rounded.PowerSettingsNew,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            } else {
                                Text(
                                    text = hint,
                                    style = if (glass) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                Box(Modifier.padding(top = spacing.cardGap)) { TelemetryRow(state, onPing, traffic) }
            }
            item {
                SegmentedColumn {
                    val server = state.displayedConfig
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
                        enabled = !state.jsonManaged,
                        supportingText = if (state.jsonManaged) "Маршрутизацией управляет JSON" else if (state.routeRussiaDirect) "Напрямую, без VPN" else "Через VPN",
                        checked = !state.jsonManaged && state.routeRussiaDirect,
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
    val busy = state.cancellable || state == VpnState.STOPPING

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
    val reduceMotion = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
    // Keep the last orientation while the cookie morphs back into a circle.
    val stoppedAngle = remember { mutableFloatStateOf(0f) }
    val rotation = if (connected && !reduceMotion) {
        val start = stoppedAngle.floatValue % 360f
        val angle = rememberInfiniteTransition(label = "connectedButton").animateFloat(
            initialValue = start,
            targetValue = start + 360f,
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
                    state.cancellable -> "Отменить подключение"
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
        if (busy && reduceMotion) {
            Icon(if (state.cancellable) Icons.Rounded.Close else Icons.Rounded.PowerSettingsNew,
                null, Modifier.size(48.dp), tint = iconColor)
        } else if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(68.dp),
                color = iconColor,
                trackColor = iconColor.copy(alpha = 0.22f),
            )
            if (state.cancellable) Icon(Icons.Rounded.Close, null, Modifier.size(34.dp), tint = iconColor)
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
    val duration = formatDuration(((now - (start ?: now)) / 1_000L).coerceAtLeast(0))
    val scheme = MaterialTheme.colorScheme
    if (!LocalGlassRequested.current) {
        Text(duration, style = SolaceTypography.timer, color = scheme.tertiary)
        return
    }
    StatusCapsule(
        text = duration,
        icon = Icons.Rounded.Schedule,
        style = SolaceTypography.timer.copy(fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = 0.6.sp),
    )
}

@Composable
private fun StatusCapsule(text: String, icon: ImageVector, style: TextStyle) {
    val scheme = MaterialTheme.colorScheme
    val tint = scheme.onSurface.copy(alpha = 0.15f).compositeOver(scheme.tertiary)
    val fill = tint.copy(alpha = 0.06f).compositeOver(scheme.surfaceContainer)
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .background(fill.copy(alpha = if (LocalSolaceHaze.current == null) 1f else 0.92f), shape)
            .border(Dp.Hairline, tint.copy(alpha = 0.26f), shape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = tint)
        Text(
            text = text,
            style = style,
            color = tint,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TelemetryRow(state: MainUiState, onPing: () -> Unit, traffic: Flow<TransferRate>) {
    val connected = state.vpnState == VpnState.CONNECTED
    val rate = if (connected) traffic.collectAsStateWithLifecycle(TransferRate()).value else TransferRate()
    val activeId = state.displayedConfig?.id
    val ping = activeId?.let { state.pingResults[it] }
    val pingDisplay = when {
        activeId != null && state.pingingServerId == activeId -> "Замер…"
        activeId == null -> "—"
        ping == null -> "Измерить"
        ping < 0 -> "Ошибка"
        else -> "$ping мс"
    }
    val colors = MaterialTheme.colorScheme
    val wallpaper = LocalWallpaperScrim.current < 1f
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
                        .contentSurface(shape, colors.surfaceContainer)
                        .then(action)
                        .heightIn(min = 48.dp)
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
                        color = if (index != 2 || wallpaper) colors.onSurface else if (ping != null && ping < 0) colors.error else colors.primary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Metric(0, "Приём", Icons.Rounded.ArrowDownward, if (connected) formatSpeed(rate.downloadBytesPerSec) else "—")
            Metric(1, "Отдача", Icons.Rounded.ArrowUpward, if (connected) formatSpeed(rate.uploadBytesPerSec) else "—")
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
