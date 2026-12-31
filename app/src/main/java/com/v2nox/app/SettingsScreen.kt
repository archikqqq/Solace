package com.v2nox.app

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2nox.app.ui.components.GlassAlertDialog
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceRootBar
import com.v2nox.app.ui.components.scrollBlurSource
import com.v2nox.app.ui.theme.DarkColorScheme
import com.v2nox.app.ui.theme.LightColorScheme
import java.io.IOException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    settings: AppearanceSettings,
    repository: AppearanceRepository,
    subscriptions: SubscriptionRepository,
    jsonManaged: Boolean,
    onRouting: () -> Unit = {},
    onSplitTunneling: () -> Unit = {},
    onLogs: () -> Unit = {},
    onAbout: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val happEnabled by remember(context) { HappSpoof.enabled(context) }.collectAsStateWithLifecycle(initialValue = true)
    val autoUpdate by subscriptions.autoUpdateSettings.collectAsStateWithLifecycle(SubscriptionAutoUpdateSettings())
    val scope = rememberCoroutineScope()
    var saveError by remember { mutableStateOf(false) }
    var wallpaperBusy by remember { mutableStateOf(false) }
    var wallpaperError by remember { mutableStateOf<String?>(null) }
    var tileResult by remember { mutableStateOf<String?>(null) }
    var tileRequestPending by remember { mutableStateOf(false) }
    fun save(operation: suspend () -> Unit) {
        scope.launch {
            try { operation(); saveError = false } catch (_: IOException) { saveError = true }
        }
    }
    fun updateWallpaper(failureMessage: String, operation: suspend () -> Unit) {
        if (wallpaperBusy) return
        wallpaperBusy = true
        wallpaperError = null
        scope.launch {
            try {
                operation()
            } catch (_: IOException) {
                wallpaperError = failureMessage
            } catch (_: SecurityException) {
                wallpaperError = failureMessage
            } finally {
                wallpaperBusy = false
            }
        }
    }
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) updateWallpaper("Не удалось загрузить обои. Попробуйте выбрать другое фото.") {
            repository.setWallpaper(uri)
        }
    }
    var showWallpaper by rememberSaveable { mutableStateOf(false) }
    val oled = settings.themeMode == SolaceThemeMode.OLED_BLACK
    Column(modifier) {
        SolaceRootBar("Настройки") {
            FilledTonalIconButton(onClick = onRouting) { Icon(Icons.Rounded.Tune, "Правила маршрутизации") }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().scrollBlurSource(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = FloatingDockContentPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                Text("Оформление", Modifier.padding(start = 8.dp, bottom = 10.dp),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            item {
                ThemePicker(settings) { mode -> save { repository.setThemeMode(mode) } }
            }
            item {
                ExpressiveSwitchRow(
                    title = "Цвета системы",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Палитра Monet" else "Доступно с Android 12",
                    icon = { Icon(Icons.Rounded.Palette, null) },
                    checked = settings.dynamicColor,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    onCheckedChange = { save { repository.setDynamicColor(it) } },
                    shape = groupedShape(0, 3),
                )
            }
            item {
                ExpressiveSwitchRow(
                    title = "Матовое стекло",
                    subtitle = if (Build.VERSION.SDK_INT >= 31) "Панели и диалоги"
                        else "Доступно с Android 12",
                    icon = { Icon(Icons.Rounded.BlurOn, null) },
                    checked = settings.frostedGlass,
                    enabled = Build.VERSION.SDK_INT >= 31,
                    onCheckedChange = { save { repository.setFrostedGlass(it) } },
                    shape = groupedShape(1, 3),
                )
            }
            item {
                SegmentedListItem(
                    headline = "Фон приложения",
                    supportingText = when {
                        oled && settings.wallpaperPath != null -> "Обои вернутся при смене темы"
                        oled -> "Обои недоступны в OLED"
                        settings.wallpaperPath != null -> "Обои, размытие и затемнение"
                        else -> "Выбрать обои"
                    },
                    index = 2, count = 3,
                    leadingContent = { Icon(Icons.Rounded.Wallpaper, null) },
                    trailingContent = { if (!oled) Icon(if (showWallpaper) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                    onClick = if (oled) null else ({ showWallpaper = !showWallpaper }),
                )
            }
            if (!oled && showWallpaper) item {
                WallpaperSettingsCard(
                    settings = settings,
                    busy = wallpaperBusy,
                    error = wallpaperError,
                    onPick = {
                        wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onReset = {
                        updateWallpaper("Не удалось сбросить обои. Попробуйте ещё раз.", repository::resetWallpaper)
                    },
                    onStrengthChange = { strength ->
                        updateWallpaper("Не удалось сохранить силу эффекта. Попробуйте ещё раз.") {
                            repository.setEffectStrength(strength)
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            if (showWallpaper && settings.activeWallpaperPath != null) {
                item {
                    ExpressiveCard {
                        Text("Размытие обоев", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = settings.wallpaperBlurDpOverride ?: settings.effectStrength.blurDp.toFloat(),
                            onValueChange = { value -> scope.launch { repository.setWallpaperBlurOverride(value) } },
                            valueRange = 0f..24f,
                        )
                        Text("Затемнение обоев", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = settings.wallpaperDimOverride ?: 0.42f,
                            onValueChange = { value -> scope.launch { repository.setWallpaperDimOverride(value) } },
                            valueRange = 0.10f..0.90f,
                        )
                    }
                }
            }
            item {
                Text("Подключение", Modifier.padding(start = 8.dp, top = 24.dp, bottom = 10.dp),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            item {
                SegmentedListItem(
                    headline = "Раздельное туннелирование",
                    supportingText = when {
                        !settings.splitTunnelEnabled -> "Все приложения"
                        !settings.splitTunnelBypassMode && settings.splitTunnelApps.isEmpty() -> "Выберите приложения для VPN"
                        settings.splitTunnelBypassMode -> "В обход VPN выбрано: ${settings.splitTunnelApps.size}"
                        else -> "Через VPN выбрано: ${settings.splitTunnelApps.size}"
                    },
                    index = 0, count = 2,
                    leadingContent = { Icon(Icons.Rounded.Apps, null) },
                    trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                    onClick = onSplitTunneling,
                )
            }
            item {
                SegmentedListItem(
                    headline = "Правила маршрутизации",
                    supportingText = "Сайты России, домены и IP",
                    index = 1, count = 2,
                    leadingContent = { Icon(Icons.Rounded.Route, null) },
                    trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                    onClick = onRouting,
                )
            }
            item {
                Text("Подписки", Modifier.padding(start = 8.dp, top = 24.dp, bottom = 10.dp),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            item {
                val intervals = SubscriptionAutoUpdateSettings.intervals
                val count = if (autoUpdate.enabled) 3 else 1
                SegmentedColumn {
                    SegmentedSwitchItem(
                        headline = "Автообновление",
                        supportingText = if (autoUpdate.enabled) "Интервал · ${autoUpdate.intervalHours} ч" else "Выключено",
                        checked = autoUpdate.enabled,
                        onCheckedChange = { save { subscriptions.setAutoUpdate(enabled = it) } },
                        index = 0,
                        count = count,
                        leadingContent = { Icon(Icons.Rounded.Sync, null) },
                    )
                    if (autoUpdate.enabled) {
                        ExpressiveCard(shape = groupedShape(1, count)) {
                            Text("Интервал обновления", style = MaterialTheme.typography.titleSmall)
                            ExpressiveButtonGroup(
                                options = intervals.map { "$it ч" },
                                selectedIndex = intervals.indexOf(autoUpdate.intervalHours),
                                onSelect = { index -> save { subscriptions.setAutoUpdate(hours = intervals[index]) } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        SegmentedSwitchItem(
                            headline = "Только по Wi-Fi",
                            checked = autoUpdate.wifiOnly,
                            onCheckedChange = { save { subscriptions.setAutoUpdate(wifiOnly = it) } },
                            index = 2,
                            count = count,
                        )
                    }
                }
            }
            item {
                ExpressiveSwitchRow(
                    title = "Представляться как Happ",
                    subtitle = "Использовать заголовки Happ при загрузке подписок",
                    icon = { Icon(Icons.Rounded.Sync, null) },
                    checked = happEnabled,
                    onCheckedChange = { save { HappSpoof.setEnabled(context, it) } },
                    shape = groupedShape(0, 1),
                )
            }
            item {
                Text("Управление", Modifier.padding(start = 8.dp, top = 24.dp, bottom = 10.dp),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            item {
                ExpressiveSwitchRow(
                    title = "Автопроверка пинга",
                    subtitle = "При подключении",
                    icon = { Icon(Icons.Rounded.NetworkPing, null) },
                    checked = settings.autoPingOnConnect,
                    onCheckedChange = { save { repository.setAutoPingOnConnect(it) } },
                    shape = groupedShape(0, 4),
                )
            }
            item {
                ExpressiveListPreferenceRow(
                    title = "Уровень журнала Xray", value = if (jsonManaged) "Задан в JSON" else settings.xrayLogLevel, enabled = !jsonManaged,
                    options = listOf("none", "error", "warning", "info", "debug"),
                    onSelect = { save { repository.setXrayLogLevel(it) } },
                    shape = groupedShape(1, 4),
                )
            }
            item { SegmentedListItem(headline = "Журнал работы", supportingText = "События VPN и Xray", index = 2, count = 4,
                leadingContent = { Icon(Icons.Rounded.Terminal, null) },
                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) }, onClick = onLogs) }
            item { SegmentedListItem(headline = "О приложении", index = 3, count = 4,
                leadingContent = { Icon(Icons.Rounded.Info, null) },
                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) }, onClick = onAbout) }
            if (saveError) item {
                Text("Не удалось сохранить настройки. Попробуйте ещё раз.", Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            item {
                ExpressiveCard(shape = groupedShape(0, 1)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Dashboard, null, Modifier.padding(top = 2.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Плитка быстрого включения", style = MaterialTheme.typography.titleMedium)
                            Text("Включайте VPN из шторки", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(Modifier.height(12.dp))
                        ExpressiveActionButton(
                            text = "Добавить",
                            enabled = !tileRequestPending,
                            onClick = {
                                tileRequestPending = true
                                tileResult = null
                                try {
                                    context.getSystemService(StatusBarManager::class.java).requestAddTileService(
                                        ComponentName(context, V2NoxTileService::class.java), "Solace",
                                        Icon.createWithResource(context, R.drawable.solace_icon_monochrome), context.mainExecutor,
                                    ) { result ->
                                        tileRequestPending = false
                                        tileResult = when (result) {
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Плитка добавлена."
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Плитка уже добавлена."
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> "Добавление плитки отклонено."
                                            else -> "Не удалось добавить плитку. Попробуйте ещё раз."
                                        }
                                    }
                                } catch (_: RuntimeException) {
                                    tileRequestPending = false
                                    tileResult = "Не удалось добавить плитку. Попробуйте ещё раз."
                                }
                            },
                        )
                    }
                }
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) item {
                Text("Потяните шторку вниз → ✎ → перетащите Solace в панель", Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            tileResult?.let { result ->
                item {
                    Text(result, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemePicker(settings: AppearanceSettings, onSelect: (SolaceThemeMode) -> Unit) {
    val context = LocalContext.current
    val monet = settings.dynamicColor
    val light = if (monet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicLightColorScheme(context) else LightColorScheme
    val dark = if (monet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(context) else DarkColorScheme
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        val columns = if (maxWidth.value < 304 * LocalDensity.current.fontScale) 2 else 4
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup(),
            maxItemsInEachRow = columns,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SolaceThemeMode.entries.forEach { mode ->
                val selected = settings.themeMode == mode
                val preview = if (mode == SolaceThemeMode.LIGHT) light else dark
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                        .background(if (selected) colors.primaryContainer else colors.surfaceContainer)
                        .selectable(selected, role = Role.RadioButton, onClick = { onSelect(mode) })
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(58.dp, 60.dp).clip(RoundedCornerShape(13.dp))
                        .background(if (mode == SolaceThemeMode.OLED_BLACK) Color.Black else preview.surface)) {
                        if (mode == SolaceThemeMode.SYSTEM) Box(Modifier.fillMaxHeight().fillMaxWidth(.5f).background(light.surface))
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp).size(22.dp).background(preview.primary, CircleShape))
                        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                            .size(36.dp, 6.dp).background(preview.outline, CircleShape))
                        if (selected) Icon(Icons.Rounded.Check, null,
                            Modifier.align(Alignment.TopEnd).size(22.dp).background(colors.primary, CircleShape).padding(3.dp),
                            tint = colors.onPrimary)
                    }
                    Text(
                        when (mode) {
                            SolaceThemeMode.SYSTEM -> "Система"
                            SolaceThemeMode.LIGHT -> "Светлая"
                            SolaceThemeMode.DARK -> "Тёмная"
                            SolaceThemeMode.OLED_BLACK -> "OLED"
                        },
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveListPreferenceRow(
    title: String,
    value: String,
    options: List<String>,
    enabled: Boolean = true,
    onSelect: (String) -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
) {
    var expanded by remember { mutableStateOf(false) }
    ExpressiveCard(shape = shape, onClick = if (enabled) ({ expanded = true }) else null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
    if (expanded) {
        GlassAlertDialog(
            onDismissRequest = { expanded = false },
            title = { Text(title) },
            text = {
                Column {
                    options.forEach { option ->
                        TextButton(onClick = { onSelect(option); expanded = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(option, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { expanded = false }) { Text("Закрыть") } },
        )
    }
}

@Composable
private fun WallpaperSettingsCard(
    settings: AppearanceSettings,
    busy: Boolean,
    error: String?,
    onPick: () -> Unit,
    onReset: () -> Unit,
    onStrengthChange: (WallpaperEffectStrength) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text("Фон приложения", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (settings.wallpaperPath != null) {
            WallpaperBackground(
                path = settings.wallpaperPath,
                revision = settings.wallpaperRevision,
                strength = settings.effectStrength,
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(12.dp))
            Text("Сила эффекта", style = MaterialTheme.typography.labelLarge)
            ExpressiveButtonGroup(
                options = listOf("Слабо", "Средне", "Сильно"),
                selectedIndex = settings.effectStrength.ordinal,
                onSelect = { if (!busy) onStrengthChange(WallpaperEffectStrength.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            )
            Spacer(Modifier.height(8.dp))
        }
        FilledTonalButton(
            onClick = onPick,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Image, null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text("Выбрать обои")
        }
        if (settings.wallpaperPath != null) {
            TextButton(
                onClick = onReset,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Сбросить обои")
            }
        }
        error?.let {
            Text(
                it,
                Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
