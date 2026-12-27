package com.v2nox.app.ui.screens

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2nox.app.AppearanceRepository
import com.v2nox.app.AppearanceSettings
import com.v2nox.app.ExpressiveButtonGroup
import com.v2nox.app.FloatingDockContentPadding
import com.v2nox.app.SplitMode
import com.v2nox.app.V2NoxVpnService
import com.v2nox.app.VpnState
import com.v2nox.app.VpnStateHolder
import com.v2nox.app.splitPolicy
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceLoadingState
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.components.SolaceSearchField
import com.v2nox.app.ui.components.scrollBlurSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val icon: ImageBitmap?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SplitTunnelingScreen(
    settings: AppearanceSettings,
    repository: AppearanceRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var query by rememberSaveable { mutableStateOf("") }
    var showSystem by rememberSaveable { mutableStateOf(false) }
    var onlySelected by rememberSaveable { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<InstalledAppItem>?>(null) }

    val applied = VpnStateHolder.appliedSplitPolicy.collectAsStateWithLifecycle().value
    val vpnState by VpnStateHolder.state.collectAsStateWithLifecycle()
    val available = remember(apps) { apps?.mapTo(hashSetOf()) { it.packageName } }
    val requested = remember(available, settings) { available?.let { settings.splitPolicy(it) } }
    val missing = remember(available, settings.splitTunnelApps, query) {
        if (available == null) emptyList() else (settings.splitTunnelApps - available).filter {
            it.contains(query.trim(), ignoreCase = true)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch {
            apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val selfPackage = context.packageName
                pm.getInstalledApplications(0)
                    .asSequence()
                    .filter { it.packageName != selfPackage }
                    .map { info ->
                        val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
                        val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val bitmap = runCatching {
                            pm.getApplicationIcon(info).toBitmap(width = 96, height = 96).asImageBitmap()
                        }.getOrNull()
                        InstalledAppItem(info.packageName, label, isSys, bitmap)
                    }
                    .sortedBy { it.label.lowercase() }
                    .toList()
            }
        }
    }

    val filteredApps by remember(apps, query, showSystem, onlySelected, settings.splitTunnelApps, applied) {
        derivedStateOf {
            val list = apps ?: return@derivedStateOf emptyList()
            val q = query.trim()
            list.filter { app ->
                val matchesSystem = showSystem || !app.isSystem || app.packageName in settings.splitTunnelApps ||
                    applied?.packages?.contains(app.packageName) == true
                val matchesSelected = !onlySelected || app.packageName in settings.splitTunnelApps
                val matchesQuery = q.isEmpty() ||
                    app.label.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true)
                matchesSystem && matchesSelected && matchesQuery
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        SolaceMediumFlexibleTopAppBar(
            title = "Приложения и VPN",
            onBack = onBack,
            scrollBehavior = scrollBehavior,
            actions = {
                if (settings.splitTunnelApps.isNotEmpty()) {
                    FilledTonalIconButton(onClick = { scope.launch { repository.clearSplitTunnelApps() } }) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = "Сбросить выбор")
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().scrollBlurSource(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = FloatingDockContentPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "controls") {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SegmentedColumn {
                        SegmentedSwitchItem(
                            headline = "Раздельный туннель",
                            supportingText = when (applied?.mode) {
                                SplitMode.ONLY -> "Сейчас через VPN: ${applied.packages.size}"
                                SplitMode.EXCLUDE -> "Сейчас в обход VPN: ${applied.packages.size}"
                                SplitMode.OFF -> "Сейчас VPN для всех приложений"
                                null -> "Применится при следующем подключении"
                            },
                            checked = settings.splitTunnelEnabled,
                            onCheckedChange = { scope.launch { repository.setSplitTunnelEnabled(it) } },
                            index = 0,
                            count = 1,
                            leadingContent = { Icon(Icons.Rounded.Apps, null) },
                        )
                    }

                    ExpressiveButtonGroup(
                        options = listOf("Исключить", "Только выбранные"),
                        selectedIndex = if (settings.splitTunnelBypassMode) 0 else 1,
                        onSelect = { index -> scope.launch { repository.setSplitTunnelBypassMode(index == 0) } },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        when {
                            !settings.splitTunnelEnabled -> "Список сохранится. Чтобы его применить, включите раздельный туннель."
                            settings.splitTunnelBypassMode -> "Отмеченные приложения идут в обход VPN."
                            else -> "VPN используют только отмеченные приложения."
                        },
                        modifier = Modifier.padding(horizontal = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val pending = vpnState == VpnState.CONNECTED && requested != null && applied != null && requested != applied
                    val invalid = requested?.valid == false
                    if (invalid || pending) {
                        val colors = MaterialTheme.colorScheme
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (invalid) colors.errorContainer else colors.primaryContainer,
                            contentColor = if (invalid) colors.onErrorContainer else colors.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(if (invalid) Icons.Rounded.Warning else Icons.Rounded.Sync, null)
                                    Text(if (invalid) "Список пуст" else "Изменения не применены",
                                        style = MaterialTheme.typography.titleMediumEmphasized)
                                }
                                if (invalid) {
                                    Text("Выберите хотя бы одно приложение или отключите раздельный туннель.")
                                } else {
                                    androidx.compose.foundation.layout.FlowRow(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        itemVerticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("VPN ненадолго\nотключится", style = MaterialTheme.typography.bodySmall)
                                        Button(onClick = {
                                            context.startService(Intent(context, V2NoxVpnService::class.java)
                                                .setAction(V2NoxVpnService.ACTION_RECONNECT))
                                        }) { Text("Переподключить") }
                                    }
                                }
                            }
                        }
                    }

                    SolaceSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Приложение или имя пакета",
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        )
                        FilterChip(
                            selected = onlySelected,
                            label = { Text("Выбранные (${settings.splitTunnelApps.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            onClick = { onlySelected = !onlySelected },
                            shape = CircleShape, border = null,
                            colors = chipColors,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = showSystem,
                            label = { Text("Системные", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            onClick = { showSystem = !showSystem },
                            shape = CircleShape, border = null,
                            colors = chipColors,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            itemsIndexed(missing, key = { _, pkg -> "missing:$pkg" }) { index, pkg ->
                SegmentedListItem(
                    headline = pkg,
                    supportingText = "Недоступно · нажмите, чтобы убрать из списка",
                    index = index,
                    count = missing.size,
                    onClick = { scope.launch { repository.toggleSplitTunnelApp(pkg) } },
                    leadingContent = { Icon(Icons.Rounded.Block, null) },
                )
            }
            item(key = "listSpacing") { Spacer(Modifier.height(8.dp)) }
            when {
                apps == null -> item(key = "loading") {
                    SolaceLoadingState(
                        message = "Сканируем установленные приложения…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                filteredApps.isEmpty() && missing.isEmpty() -> item(key = "empty") {
                    SolaceEmptyState(
                        icon = Icons.Rounded.Apps,
                        shapePolygon = MaterialShapes.Clover4Leaf,
                        title = "Приложения не найдены",
                        description = "Попробуйте очистить поиск или включить отображение системных приложений.",
                        primaryActionLabel = "Сбросить фильтры",
                        onPrimaryAction = {
                            query = ""
                            onlySelected = false
                            showSystem = true
                        },
                    )
                }
                else -> itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                    val selected = app.packageName in settings.splitTunnelApps
                    val pendingForRow = selected && settings.splitTunnelEnabled && applied != null &&
                        app.packageName !in applied.packages && requested?.valid == true
                    SegmentedListItem(
                        headline = app.label,
                        supportingText = when {
                            pendingForRow -> "После переподключения · ${app.packageName}"
                            applied?.packages?.contains(app.packageName) != true -> app.packageName
                            applied.mode == SplitMode.ONLY -> "Сейчас через VPN · ${app.packageName}"
                            else -> "Сейчас в обход VPN · ${app.packageName}"
                        },
                        index = index,
                        count = filteredApps.size,
                        selected = selected,
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        onClick = { scope.launch { repository.toggleSplitTunnelApp(app.packageName) } },
                        leadingContent = {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            } else {
                                Icon(Icons.Rounded.Apps, contentDescription = null)
                            }
                        },
                        trailingContent = {
                            Checkbox(checked = selected, onCheckedChange = null)
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}
