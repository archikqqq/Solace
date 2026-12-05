package com.v2nox.app

import com.v2nox.app.ui.components.scrollBlurSource
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
import com.v2nox.app.ui.components.SegmentedSectionHeader
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceErrorBanner
import com.v2nox.app.ui.components.SolaceWavyLinearProgress
import com.v2nox.app.ui.components.horizontalSegmentedItemShape
import com.v2nox.app.ui.components.frostedSurface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import com.v2nox.app.ui.theme.SolaceMotion
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Dashboard(
    state: MainUiState,
    onToggle: () -> Unit,
    onServers: () -> Unit,
    onPing: () -> Unit,
    onRefreshActive: () -> Unit,
    onQuickSelect: (ServerConfig) -> Unit,
    onToggleRussiaRouting: (Boolean) -> Unit = {},
    onOpenLogs: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val busy = state.vpnState == VpnState.CONNECTING || state.vpnState == VpnState.STOPPING
    val connected = state.vpnState == VpnState.CONNECTED

    Column(
        modifier
            .navigationBarsPadding()
            .scrollBlurSource()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = FloatingDockContentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header Row: Greeting + Live Connection Status + Quick Logs Access
        Row(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = rememberDashboardGreeting(),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
                ConnectionStatusPill(state.vpnState)
            }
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

        Spacer(Modifier.height(28.dp))

        // Hero M3E Morphing Connect Button
        HeroMorphConnectButton(
            state = state.vpnState,
            onClick = onToggle,
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = when (state.vpnState) {
                VpnState.CONNECTED -> "Вы под защитой"
                VpnState.CONNECTING -> "Создаём защищённое соединение"
                VpnState.STOPPING -> "Завершаем соединение"
                VpnState.DISCONNECTED -> "Подключитесь к свободному интернету"
            },
            style = MaterialTheme.typography.titleLargeEmphasized,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (state.vpnState) {
                VpnState.CONNECTED -> "Нажмите на кнопку, чтобы отключить VPN"
                VpnState.CONNECTING, VpnState.STOPPING -> "Настраиваем маршруты и туннель…"
                VpnState.DISCONNECTED -> state.activeConfig?.let { "Готов профиль «${it.name}»" }
                    ?: "Выберите или добавьте профиль сервера"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        AnimatedVisibility(
            visible = busy,
            enter = fadeIn(SolaceMotion.defaultEffectsSpec()) + expandVertically(SolaceMotion.defaultSpatialSpec()),
            exit = fadeOut(SolaceMotion.fastEffectsSpec()) + shrinkVertically(SolaceMotion.defaultSpatialSpec()),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(14.dp))
                SolaceWavyLinearProgress(Modifier.width(196.dp))
            }
        }

        // Live Telemetry Strip (visible while connected)
        AnimatedVisibility(
            visible = connected,
            enter = fadeIn(SolaceMotion.defaultEffectsSpec()) + expandVertically(SolaceMotion.defaultSpatialSpec()),
            exit = fadeOut(SolaceMotion.fastEffectsSpec()) + shrinkVertically(SolaceMotion.defaultSpatialSpec()),
        ) {
            TelemetryRow(
                state = state,
                onPing = onPing,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(top = 24.dp),
            )
        }

        Spacer(Modifier.height(24.dp))

        // Quick Controls Segmented Group (Active Server + RU-Routing Quick Toggle)
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            SegmentedSectionHeader(title = "Быстрое управление")
            Spacer(Modifier.height(4.dp))
            SegmentedColumn {
                val activeServer = state.activeConfig
                val pingMs = activeServer?.let { state.pingResults[it.id] }
                val pinging = activeServer != null && state.pingingServerId == activeServer.id
                val subtitle = when {
                    activeServer == null -> "Добавьте профиль для подключения"
                    pinging -> "${activeServer.protocol} · замер пинга…"
                    pingMs != null && pingMs >= 0 -> "${activeServer.protocol} · $pingMs мс"
                    pingMs != null && pingMs < 0 -> "${activeServer.protocol} · пинг недоступен"
                    else -> "${activeServer.protocol} · ${activeServer.address}"
                }
                SegmentedListItem(
                    headline = activeServer?.name ?: "Выберите сервер",
                    supportingText = subtitle,
                    index = 0,
                    count = 2,
                    leadingContent = {
                        Icon(Icons.Rounded.Dns, contentDescription = null)
                    },
                    trailingContent = {
                        if (activeServer != null) {
                            FilledTonalIconButton(
                                onClick = onRefreshActive,
                                enabled = !state.isRefreshingActive && !state.isRefreshingAll &&
                                    state.refreshingSubscriptionId == null && state.pingingServerId == null,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.primaryContainer,
                                    contentColor = scheme.onPrimaryContainer,
                                ),
                            ) {
                                val scale by animateFloatAsState(
                                    if (state.isRefreshingActive) 0.84f else 1f,
                                    animationSpec = SolaceMotion.fastSpatialSpec(),
                                    label = "refreshScale",
                                )
                                val rotation = if (state.isRefreshingActive) {
                                    rememberInfiniteTransition(label = "refresh").animateFloat(
                                        initialValue = 0f,
                                        targetValue = 360f,
                                        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing)),
                                        label = "refreshRotation",
                                    )
                                } else null
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = if (state.isRefreshingActive) "Обновление…" else "Обновить активный сервер",
                                    modifier = Modifier.graphicsLayer {
                                        rotationZ = rotation?.value ?: 0f
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                        )
                    },
                    onClick = onServers,
                )

                SegmentedSwitchItem(
                    headline = "Маршрутизация для России",
                    supportingText = if (state.routeRussiaDirect) {
                        "Сайты и сервисы РФ (.ru / .рф) идут напрямую"
                    } else {
                        "Весь трафик направляется через VPN-туннель"
                    },
                    checked = state.routeRussiaDirect,
                    onCheckedChange = onToggleRussiaRouting,
                    index = 1,
                    count = 2,
                    leadingContent = {
                        Icon(Icons.Rounded.Language, contentDescription = null)
                    },
                )
            }
        }

        if (state.savedConfigs.size > 1) {
            Spacer(Modifier.height(16.dp))
            QuickServerRow(
                state = state,
                onSelect = onQuickSelect,
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            )
        }

        state.errorMessage?.let { message ->
            Spacer(Modifier.height(16.dp))
            SolaceErrorBanner(
                message = message,
                retryLabel = if (state.activeConfig != null && !connected && !busy) "Повторить" else null,
                onRetry = if (state.activeConfig != null && !connected && !busy) onToggle else null,
                onDismiss = onDismissError,
                modifier = Modifier.widthIn(max = 520.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ConnectionStatusPill(state: VpnState) {
    val ext = LocalSolaceExtendedColors.current
    val signal = when (state) {
        VpnState.CONNECTED -> ext.connected
        VpnState.CONNECTING, VpnState.STOPPING -> ext.connecting
        VpnState.DISCONNECTED -> ext.disconnected
    }
    val container by animateColorAsState(
        targetValue = signal.container,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "statusPillContainer",
    )
    val content by animateColorAsState(
        targetValue = signal.content,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "statusPillContent",
    )
    val label = when (state) {
        VpnState.DISCONNECTED -> "Отключено"
        VpnState.CONNECTING -> "Подключение…"
        VpnState.CONNECTED -> "Защищено"
        VpnState.STOPPING -> "Отключение…"
    }

    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(content),
            )
            Text(label, style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroMorphConnectButton(
    state: VpnState,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val connected = state == VpnState.CONNECTED
    val busy = state == VpnState.CONNECTING || state == VpnState.STOPPING

    // Morph between soft Cookie9Sided (idle) and Sunny/Flower badge (connected)
    val morph = remember {
        Morph(start = MaterialShapes.Cookie9Sided, end = MaterialShapes.Sunny)
    }
    val morphProgress by animateFloatAsState(
        targetValue = if (connected) 1f else if (busy) 0.55f else 0f,
        animationSpec = SolaceMotion.slowSpatialSpec(),
        label = "heroMorphProgress",
    )
    val pressScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.90f
            connected -> 1.04f
            else -> 1f
        },
        animationSpec = SolaceMotion.fastSpatialSpec(),
        label = "heroPressScale",
    )
    val containerColor by animateColorAsState(
        targetValue = when (state) {
            VpnState.CONNECTED -> cs.primary
            VpnState.CONNECTING, VpnState.STOPPING -> cs.primaryContainer
            VpnState.DISCONNECTED -> cs.surfaceContainerHigh
        },
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "heroContainerColor",
    )
    val iconColor by animateColorAsState(
        targetValue = when (state) {
            VpnState.CONNECTED -> cs.onPrimary
            VpnState.CONNECTING, VpnState.STOPPING -> cs.onPrimaryContainer
            VpnState.DISCONNECTED -> cs.primary
        },
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "heroIconColor",
    )
    val auraColor by animateColorAsState(
        targetValue = when (state) {
            VpnState.CONNECTED -> cs.primaryContainer.copy(alpha = 0.55f)
            VpnState.CONNECTING, VpnState.STOPPING -> cs.secondaryContainer.copy(alpha = 0.55f)
            VpnState.DISCONNECTED -> cs.surfaceContainer.copy(alpha = 0.70f)
        },
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "heroAuraColor",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "heroSpin")
    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (busy) 4_000 else 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "heroRotation",
    )
    val activeRotation = if (connected || busy) slowRotation else 0f
    val buttonShape = MorphingPolygonShape(
        morph = morph,
        progress = morphProgress,
        rotationDegrees = activeRotation,
    )
    val auraShape = MorphingPolygonShape(
        morph = morph,
        progress = morphProgress,
        rotationDegrees = -activeRotation * 0.45f,
    )

    Box(
        modifier = Modifier.size(196.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer soft tonal aura layer (no border, pure tonal containment)
        Box(
            modifier = Modifier
                .size(184.dp)
                .graphicsLayer {
                    val auraScale = if (connected) 1.06f else if (busy) 1.03f else 0.96f
                    scaleX = auraScale
                    scaleY = auraScale
                }
                .clip(auraShape)
                .background(auraColor),
        )

        Box(
            modifier = Modifier
                .size(152.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(buttonShape)
                .background(containerColor)
                .clickable(
                    interactionSource = source,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    enabled = state != VpnState.STOPPING,
                    onClick = onClick,
                )
                .semantics {
                    contentDescription = if (connected || state == VpnState.CONNECTING) {
                        "Отключить VPN"
                    } else {
                        "Подключить VPN"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularWavyProgressIndicator(
                    modifier = Modifier.size(56.dp),
                    color = iconColor,
                    trackColor = iconColor.copy(alpha = 0.22f),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TelemetryRow(
    state: MainUiState,
    onPing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.connectedSinceMs) {
        while (state.connectedSinceMs != null) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val elapsedSec = state.connectedSinceMs?.let { ((nowMs - it) / 1000L).coerceAtLeast(0L) } ?: 0L
    val durationText = remember(elapsedSec) { formatDuration(elapsedSec) }

    val activeId = state.activeConfig?.id
    val pingMs = activeId?.let { state.pingResults[it] }
    val pinging = activeId != null && state.pingingServerId == activeId
    val pingDisplay = when {
        pinging -> "…"
        pingMs == null -> "Замер"
        pingMs < 0 -> "Ошибка"
        else -> "$pingMs мс"
    }

    Row(
        modifier = modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Tile 1: Duration
        TelemetrySurface(
            modifier = Modifier.weight(1f),
            shape = horizontalSegmentedItemShape(0, 3),
            color = cs.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Timer, null, Modifier.size(15.dp), tint = cs.primary)
                    Text("Время", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false)
                }
                Text(
                    text = durationText,
                    autoSize = TextAutoSize.StepBased(10.sp, 16.sp),
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Tile 2: Throughput (Down / Up)
        TelemetrySurface(
            modifier = Modifier.weight(1f),
            shape = horizontalSegmentedItemShape(1, 3),
            color = cs.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Speed, null, Modifier.size(15.dp), tint = cs.primary)
                    Text("Трафик", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false)
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ArrowDownward, null, Modifier.size(13.dp), tint = cs.primary)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = formatSpeed(state.downloadBytesPerSec),
                            autoSize = TextAutoSize.StepBased(9.sp, 12.sp),
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(13.dp), tint = cs.tertiary)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = formatSpeed(state.uploadBytesPerSec),
                            autoSize = TextAutoSize.StepBased(9.sp, 12.sp),
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Tile 3: Ping Latency (clickable to re-measure)
        TelemetrySurface(
            onClick = onPing,
            enabled = state.pingingServerId == null,
            modifier = Modifier.weight(1f),
            shape = horizontalSegmentedItemShape(2, 3),
            color = cs.surfaceContainer,
            contentColor = cs.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.NetworkCheck, null, Modifier.size(15.dp), tint = if (pingMs != null && pingMs < 0) cs.error else cs.primary)
                    Text("Пинг", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
                Text(
                    text = pingDisplay,
                    autoSize = TextAutoSize.StepBased(10.sp, 16.sp),
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TelemetrySurface(
    modifier: Modifier,
    shape: Shape,
    color: Color,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val click = if (onClick == null) Modifier else Modifier.clickable(enabled = enabled, onClick = onClick)
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides contentColor,
    ) {
        Box(modifier.fillMaxHeight().heightIn(min = 104.dp).frostedSurface(shape, color).then(click)) { content() }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatSpeed(bytesPerSec: Long): String = when {
    bytesPerSec >= 1_000_000L -> String.format(Locale.US, "%.1f МБ/с", bytesPerSec / 1_000_000.0)
    bytesPerSec >= 1_000L -> String.format(Locale.US, "%d КБ/с", bytesPerSec / 1_000L)
    else -> "${bytesPerSec} Б/с"
}

@Composable
private fun QuickServerRow(state: MainUiState, onSelect: (ServerConfig) -> Unit, modifier: Modifier = Modifier) {
    val active = state.activeConfig?.identityKey
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        state.savedConfigs.forEachIndexed { index, config ->
            FilterChip(
                selected = config.identityKey == active,
                onClick = { onSelect(config) },
                label = { Text(config.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = if (config.identityKey == active) {
                    { Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp)) }
                } else null,
                shape = horizontalSegmentedItemShape(index, state.savedConfigs.size),
                border = null,
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        }
    }
}

@Composable
private fun rememberDashboardGreeting(): String {
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LaunchedEffect(Unit) {
        while (true) {
            hour = LocalTime.now().hour
            delay(60_000)
        }
    }
    return greetingForHour(hour)
}

internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Доброе утро!"
    in 12..16 -> "Добрый день!"
    in 17..22 -> "Добрый вечер!"
    else -> "Доброй ночи!"
}
