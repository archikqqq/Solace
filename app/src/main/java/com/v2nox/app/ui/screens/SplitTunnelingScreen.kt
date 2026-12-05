package com.v2nox.app.ui.screens

import com.v2nox.app.ui.components.scrollBlurSource
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.v2nox.app.AppearanceRepository
import com.v2nox.app.AppearanceSettings
import com.v2nox.app.FloatingDockContentPadding
import com.v2nox.app.ExpressiveButtonGroup
import com.v2nox.app.ui.components.horizontalSegmentedItemShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceLoadingState
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.components.SolaceSearchField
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
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var query by rememberSaveable { mutableStateOf("") }
    var showSystem by rememberSaveable { mutableStateOf(false) }
    var onlySelected by rememberSaveable { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<InstalledAppItem>?>(null) }

    LaunchedEffect(context) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val selfPackage = context.packageName
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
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

    val filteredApps by remember(apps, query, showSystem, onlySelected, settings.splitTunnelApps) {
        derivedStateOf {
            val list = apps ?: return@derivedStateOf emptyList()
            val q = query.trim()
            list.filter { app ->
                val matchesSystem = showSystem || !app.isSystem || app.packageName in settings.splitTunnelApps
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
            title = "Раздельное туннелирование",
            subtitle = if (settings.splitTunnelEnabled) {
                "Выбрано приложений: ${settings.splitTunnelApps.size}"
            } else {
                "Применяется ко всем приложениям"
            },
            onBack = onBack,
            scrollBehavior = scrollBehavior,
            actions = {
                if (settings.splitTunnelApps.isNotEmpty()) {
                    IconButton(onClick = { scope.launch { repository.clearSplitTunnelApps() } }) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = "Сбросить выбор")
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().scrollBlurSource(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = FloatingDockContentPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "controls") {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SegmentedColumn {
                        SegmentedSwitchItem(
                            headline = "Включить раздельное туннелирование",
                            supportingText = "Настройка применяется при новом подключении VPN",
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

                    SolaceSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Поиск приложений…",
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        FilterChip(
                            selected = onlySelected,
                            label = { Text("Выбранные (${settings.splitTunnelApps.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            onClick = { onlySelected = !onlySelected },
                            shape = horizontalSegmentedItemShape(0, 2),
                            colors = chipColors,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = showSystem,
                            label = { Text("Системные", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            onClick = { showSystem = !showSystem },
                            shape = horizontalSegmentedItemShape(1, 2),
                            colors = chipColors,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(key = "listSpacing") { Spacer(Modifier.height(8.dp)) }
            when {
                apps == null -> item(key = "loading") {
                    SolaceLoadingState(
                        message = "Сканируем установленные приложения…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                filteredApps.isEmpty() -> item(key = "empty") {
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
                    SegmentedListItem(
                        headline = app.label,
                        supportingText = app.packageName,
                        index = index,
                        count = filteredApps.size,
                        selected = selected,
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
