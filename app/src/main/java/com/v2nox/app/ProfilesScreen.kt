package com.v2nox.app
import com.v2nox.app.ui.components.scrollBlurSource
import com.v2nox.app.ui.components.GlassAlertDialog
import com.v2nox.app.ui.components.frostedSurface
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.material.icons.automirrored.rounded.Sort

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.UploadFile
import com.v2nox.app.ui.components.glassOverlay
import com.v2nox.app.ui.components.LocalSolaceHaze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.components.SegmentedSectionHeader
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceErrorBanner
import com.v2nox.app.ui.components.SolaceLoadingState
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.components.SolaceSearchField
import com.v2nox.app.ui.components.segmentedItemShape
import com.v2nox.app.ui.theme.SolaceMotion
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProfilesScreen(
    state: MainUiState,
    onSelect: (ServerConfig) -> Unit,
    onDelete: (ServerConfig) -> Unit,
    onRename: (ServerConfig, String) -> Unit,
    onImport: (String) -> Unit,
    onAddSubscription: (String) -> Unit,
    onRefreshSubscription: (String) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onRefreshAllSubscriptions: () -> Unit = {},
    onPingServer: (ServerConfig) -> Unit = {},
    onPingAll: () -> Unit = {},
    onEditConfig: (ServerConfig) -> Unit = {},
    onShowQr: (ServerConfig) -> Unit = {},
    onOpenQrScanner: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showImport by rememberSaveable { mutableStateOf(false) }
    var importSubscriptionDefault by rememberSaveable { mutableStateOf(false) }
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteSubscriptionId by rememberSaveable { mutableStateOf<String?>(null) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortByLatency by rememberSaveable { mutableStateOf(false) }
    var selectedProtocolFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var transientMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = fabMenuExpanded) { fabMenuExpanded = false }

    val fromClipboard: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.let { clip ->
            if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(context)?.toString() else null
        }
        if (text.isNullOrBlank()) {
            transientMessage = "В буфере обмена нет конфигурации профиля"
        } else {
            onImport(text)
        }
    }

    val importScope = rememberCoroutineScope()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("Не удалось прочитать файл")
                        SubscriptionFetcher.readBody(input, null).decodeToString()
                    }
                }
                result.onSuccess { content ->
                    if (content.isBlank()) transientMessage = "Выбранный файл пуст"
                    else onImport(content)
                }.onFailure {
                    transientMessage = it.message ?: "Не удалось прочитать файл конфигурации"
                }
            }
        }
    }

    LaunchedEffect(transientMessage) {
        transientMessage?.let {
            snackbar.showSnackbar(it)
            transientMessage = null
        }
    }

    val availableProtocols = remember(state.savedConfigs) {
        state.savedConfigs.map { it.protocol.uppercase() }.distinct().sorted()
    }

    val filteredConfigs by remember(state.savedConfigs, searchQuery, sortByLatency, selectedProtocolFilter, state.pingResults) {
        derivedStateOf {
            state.savedConfigs
                .asSequence()
                .filter { config ->
                    val matchesProto = selectedProtocolFilter == null ||
                        config.protocol.equals(selectedProtocolFilter, ignoreCase = true)
                    val q = searchQuery.trim()
                    val matchesQuery = q.isEmpty() ||
                        config.name.contains(q, ignoreCase = true) ||
                        config.address.contains(q, ignoreCase = true) ||
                        config.protocol.contains(q, ignoreCase = true)
                    matchesProto && matchesQuery
                }
                .let { seq ->
                    if (sortByLatency) {
                        seq.sortedWith(compareBy { cfg ->
                            val ping = state.pingResults[cfg.id]
                            when {
                                ping == null -> Long.MAX_VALUE - 1
                                ping < 0 -> Long.MAX_VALUE
                                else -> ping
                            }
                        })
                    } else seq
                }
                .toList()
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            SolaceMediumFlexibleTopAppBar(
                title = "Серверы",
                subtitle = "${state.savedConfigs.size} профилей · ${state.subscriptions.size} подписок",
                scrollBehavior = scrollBehavior,
                actions = {
                    if (state.subscriptions.isNotEmpty()) {
                        var splitMenuExpanded by remember { mutableStateOf(false) }
                        Box(Modifier.padding(end = 8.dp)) {
                            SplitButtonLayout(
                                leadingButton = {
                                    SplitButtonDefaults.TonalLeadingButton(
                                        onClick = onRefreshAllSubscriptions,
                                        enabled = !state.isRefreshingAll && state.refreshingSubscriptionId == null,
                                    ) {
                                        if (state.isRefreshingAll) {
                                            CircularWavyProgressIndicator(Modifier.size(18.dp))
                                        } else {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("Обновить")
                                    }
                                },
                                trailingButton = {
                                    SplitButtonDefaults.TonalTrailingButton(
                                        checked = splitMenuExpanded,
                                        onCheckedChange = { splitMenuExpanded = it },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Дополнительные действия",
                                            modifier = Modifier.graphicsLayer {
                                                rotationZ = if (splitMenuExpanded) 180f else 0f
                                            },
                                        )
                                    }
                                },
                            )
                            DropdownMenu(
                                expanded = splitMenuExpanded,
                                onDismissRequest = { splitMenuExpanded = false },
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Пинг всех серверов") },
                                    leadingIcon = { Icon(Icons.Rounded.NetworkCheck, null) },
                                    onClick = { splitMenuExpanded = false; onPingAll() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Импорт из буфера") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentPaste, null) },
                                    onClick = { splitMenuExpanded = false; fromClipboard() },
                                )
                            }
                        }
                    }
                },
            )

            Box(Modifier.weight(1f)) {
                when {
                    state.isInitialLoading || state.isAddingSubscription -> {
                        SolaceLoadingState(
                            message = if (state.isAddingSubscription) "Загружаем подписку…" else "Загружаем профили…",
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .scrollBlurSource(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = FloatingDockContentPadding + 68.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            state.errorMessage?.let { message ->
                                item(key = "error") {
                                    SolaceErrorBanner(
                                        message = message,
                                        onDismiss = onDismissError,
                                        modifier = Modifier.padding(bottom = 12.dp),
                                    )
                                }
                            }

                            if (state.savedConfigs.isEmpty() && state.subscriptions.isEmpty()) {
                                item(key = "empty") {
                                    SolaceEmptyState(
                                        icon = Icons.Rounded.CloudQueue,
                                        shapePolygon = MaterialShapes.Cookie9Sided,
                                        title = "Здесь начнётся подключение",
                                        description = "Вставьте ссылку на сервер, URL подписки или отсканируйте QR-код.",
                                        primaryActionLabel = "Добавить из буфера",
                                        onPrimaryAction = fromClipboard,
                                        secondaryActionLabel = "Ввести вручную",
                                        onSecondaryAction = {
                                            importSubscriptionDefault = false
                                            showImport = true
                                        },
                                    )
                                }
                            } else {
                                item(key = "search_and_actions") {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 520.dp)
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (state.savedConfigs.size > 2) {
                                            SolaceSearchField(
                                                query = searchQuery,
                                                onQueryChange = { searchQuery = it },
                                                placeholder = "Поиск серверов…",
                                            )
                                        }
                                        ButtonGroup(
                                            overflowIndicator = {},
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            clickableItem(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                    onPingAll()
                                                },
                                                label = if (state.pingingServerId != null) "Замер…" else "Пинг всех",
                                                icon = { Icon(Icons.Rounded.NetworkCheck, null, Modifier.size(18.dp)) },
                                                enabled = state.savedConfigs.isNotEmpty() && state.pingingServerId == null,
                                                weight = 1f,
                                            )
                                            toggleableItem(
                                                checked = sortByLatency,
                                                label = "По пингу",
                                                onCheckedChange = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                    sortByLatency = it
                                                },
                                                icon = { Icon(Icons.AutoMirrored.Rounded.Sort, null, Modifier.size(18.dp)) },
                                                weight = 1f,
                                            )
                                            if (availableProtocols.size > 1) {
                                                clickableItem(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                        val idx = selectedProtocolFilter?.let { availableProtocols.indexOf(it) } ?: -1
                                                        selectedProtocolFilter = availableProtocols.getOrNull(idx + 1)
                                                    },
                                                    label = selectedProtocolFilter ?: "Все",
                                                    icon = { Icon(Icons.Rounded.FilterList, null, Modifier.size(18.dp)) },
                                                    weight = 0.85f,
                                                )
                                            }
                                        }
                                    }
                                }

                                state.subscriptions.forEach { subscription ->
                                    val configs = filteredConfigs.filter { it.subscriptionId == subscription.id }
                                    item(key = "subscription:${subscription.id}") {
                                        SubscriptionHeader(
                                            subscription = subscription,
                                            refreshing = state.refreshingSubscriptionId == subscription.id,
                                            refreshEnabled = state.refreshingSubscriptionId == null && !state.isRefreshingAll,
                                            onRefresh = { onRefreshSubscription(subscription.id) },
                                            onDelete = { deleteSubscriptionId = subscription.id },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                    itemsIndexed(configs, key = { _, config -> config.id }) { index, config ->
                                        ProfileCard(
                                            config = config,
                                            index = index,
                                            count = configs.size,
                                            selected = state.activeConfig?.identityKey == config.identityKey,
                                            pingMs = state.pingResults[config.id],
                                            pinging = state.pingingServerId == config.id,
                                            onSelect = { onSelect(config) },
                                            onRename = { editId = config.id },
                                            onDelete = { deleteId = config.id },
                                            onPing = { onPingServer(config) },
                                            onEditConfig = { onEditConfig(config) },
                                            onShowQr = { onShowQr(config) },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }

                                val manualConfigs = filteredConfigs.filter { it.subscriptionId == null }
                                if (manualConfigs.isNotEmpty()) {
                                    item(key = "manual") {
                                        SegmentedSectionHeader(
                                            title = "Добавленные вручную",
                                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                                        )
                                    }
                                    itemsIndexed(manualConfigs, key = { _, config -> config.id }) { index, config ->
                                        ProfileCard(
                                            config = config,
                                            index = index,
                                            count = manualConfigs.size,
                                            selected = state.activeConfig?.identityKey == config.identityKey,
                                            pingMs = state.pingResults[config.id],
                                            pinging = state.pingingServerId == config.id,
                                            onSelect = { onSelect(config) },
                                            onRename = { editId = config.id },
                                            onDelete = { deleteId = config.id },
                                            onPing = { onPingServer(config) },
                                            onEditConfig = { onEditConfig(config) },
                                            onShowQr = { onShowQr(config) },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }

                                if (filteredConfigs.isEmpty() && state.savedConfigs.isNotEmpty()) {
                                    item(key = "empty_search") {
                                        SolaceEmptyState(
                                            icon = Icons.Rounded.FilterList,
                                            shapePolygon = MaterialShapes.Clover4Leaf,
                                            title = "Ничего не найдено",
                                            description = "Попробуйте изменить поисковый запрос или сбросить фильтр протокола.",
                                            primaryActionLabel = "Сбросить фильтры",
                                            onPrimaryAction = {
                                                searchQuery = ""
                                                selectedProtocolFilter = null
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = FloatingDockContentPadding),
                )
            }
        }

        // M3 Expressive FloatingActionButtonMenu + ToggleFloatingActionButton above dock
        FloatingActionButtonMenu(
            expanded = fabMenuExpanded,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = FloatingDockContentPadding),
            button = {
                ToggleFloatingActionButton(
                    checked = fabMenuExpanded,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        fabMenuExpanded = it
                    },
                ) {
                    val iconColor = ToggleFloatingActionButtonDefaults.iconColor()(checkedProgress)
                    Icon(
                        imageVector = if (checkedProgress > 0.5f) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = if (fabMenuExpanded) "Закрыть меню импорта" else "Добавить профиль",
                        tint = iconColor,
                    )
                }
            },
        ) {
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    onOpenQrScanner()
                },
                text = { Text("Сканировать QR") },
                icon = { Icon(Icons.Rounded.QrCodeScanner, null) },
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    fromClipboard()
                },
                text = { Text("Из буфера обмена") },
                icon = { Icon(Icons.Rounded.ContentPaste, null) },
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    importSubscriptionDefault = true
                    showImport = true
                },
                text = { Text("Подписка по URL") },
                icon = { Icon(Icons.Rounded.Link, null) },
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    filePicker.launch(arrayOf("*/*"))
                },
                text = { Text("Импорт файла") },
                icon = { Icon(Icons.Rounded.UploadFile, null) },
            )
        }
    }

    if (showImport) {
        ImportProfileSheet(
            initialSubscriptionMode = importSubscriptionDefault,
            onDismiss = { showImport = false },
            onImport = { onImport(it); showImport = false },
            onAddSubscription = { onAddSubscription(it); showImport = false },
        )
    }

    state.subscriptions.firstOrNull { it.id == deleteSubscriptionId }?.let { subscription ->
        GlassAlertDialog(
            onDismissRequest = { deleteSubscriptionId = null },
            shape = RoundedCornerShape(28.dp),
            icon = { Icon(Icons.Rounded.DeleteOutline, null) },
            title = { Text("Удалить подписку?") },
            text = { Text("«${subscription.name}» и все её серверы будут удалены.") },
            confirmButton = {
                TextButton(
                    onClick = { onDeleteSubscription(subscription.id); deleteSubscriptionId = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deleteSubscriptionId = null }) { Text("Отмена") } },
        )
    }

    state.savedConfigs.firstOrNull { it.id == deleteId }?.let { config ->
        GlassAlertDialog(
            onDismissRequest = { deleteId = null },
            shape = RoundedCornerShape(28.dp),
            icon = { Icon(Icons.Rounded.DeleteOutline, null) },
            title = { Text("Удалить профиль?") },
            text = { Text("«${config.name}» будет удалён из списка сохранённых серверов.") },
            confirmButton = {
                TextButton(
                    onClick = { onDelete(config); deleteId = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Отмена") } },
        )
    }

    state.savedConfigs.firstOrNull { it.id == editId }?.let { config ->
        RenameProfileSheet(config, onDismiss = { editId = null }, onSave = { onRename(config, it); editId = null })
    }
}

/**
 * Preserved signature for existing ExpressiveComponentsTest compatibility.
 * New M3E segmented lists use [segmentedItemShape] (20.dp / 4.dp).
 */
internal fun groupedShape(index: Int, count: Int): RoundedCornerShape {
    return segmentedItemShape(index, count)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SubscriptionHeader(
    subscription: SubscriptionConfig,
    refreshing: Boolean,
    refreshEnabled: Boolean,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = segmentedItemShape(0, 1),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp)
            .frostedSurface(segmentedItemShape(0, 1), cs.surfaceContainer),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(subscription.name, style = MaterialTheme.typography.titleMediumEmphasized)
                    if (subscription.totalBytes > 0) {
                        val gb = 1024.0 * 1024 * 1024
                        val used = subscription.uploadBytes.toDouble() + subscription.downloadBytes.toDouble()
                        Text(
                            text = String.format(LocalLocale.current.platformLocale, "Использовано %.2f / %.2f ГБ", used / gb, subscription.totalBytes / gb),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = cs.onSurfaceVariant,
                        )
                    }
                    if (subscription.expireEpochSeconds > 0) {
                        val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(subscription.expireEpochSeconds * 1000))
                        Text("Действует до $date", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    subscription.lastError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onRefresh()
                    },
                    enabled = refreshEnabled,
                ) {
                    if (refreshing) {
                        CircularWavyProgressIndicator(
                            Modifier
                                .size(22.dp)
                                .semantics { contentDescription = "Обновление подписки" },
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, "Обновить ${subscription.name}")
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, "Меню подписки ${subscription.name}")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Удалить подписку", color = cs.error) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = cs.error) },
                            onClick = { menuExpanded = false; onDelete() },
                        )
                    }
                }
            }
            if (subscription.totalBytes > 0) {
                val fraction = ((subscription.uploadBytes + subscription.downloadBytes).toFloat() / subscription.totalBytes.toFloat())
                    .coerceIn(0f, 1f)
                Spacer(Modifier.height(8.dp))
                LinearWavyProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp),
                )
            }
        }
    }
}

/** Read existing parser metadata for display only; never mutates or reinterprets a profile. */
internal fun profileBadges(config: ServerConfig): List<String> {
    val values = config.rawUrl?.let { runCatching { ServerLinkParser.parseRawLink(it).values }.getOrNull() }.orEmpty()
    val stream = config.outboundJson?.let {
        runCatching { org.json.JSONObject(it).getJSONObject("outbound").optJSONObject("streamSettings") }.getOrNull()
    }
    val transport = stream?.optString("network")?.takeIf(String::isNotBlank)
        ?: if (config.protocol.equals("VMESS", ignoreCase = true)) values["net"] else values["type"]
    val security = config.security ?: stream?.optString("security")?.takeIf(String::isNotBlank)
        ?: values["security"] ?: values["tls"]
    return listOfNotNull(
        transport?.takeIf { it.isNotBlank() && it != "none" }?.uppercase(),
        security?.takeIf { it.isNotBlank() && it != "none" }?.uppercase(),
    ).distinct()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportProfileSheet(
    initialSubscriptionMode: Boolean,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onAddSubscription: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var subscriptionMode by rememberSaveable { mutableStateOf(initialSubscriptionMode) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (LocalSolaceHaze.current == null) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        modifier = if (LocalSolaceHaze.current == null) Modifier else Modifier.glassOverlay(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .animateContentSize(SolaceMotion.defaultSpatialSpec())
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Icon(Icons.Rounded.AddLink, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Text("Новый профиль", Modifier.padding(top = 12.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineSmall)
            ExpressiveButtonGroup(
                options = listOf("Сервер", "Подписка по URL"),
                selectedIndex = if (subscriptionMode) 1 else 0,
                onSelect = { subscriptionMode = it == 1; error = null },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (subscriptionMode) "Вставьте HTTP- или HTTPS-ссылку на подписку." else "Вставьте ссылку на сервер или JSON-конфигурацию.",
                Modifier.padding(top = 10.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; error = null },
                label = { Text(if (subscriptionMode) "URL подписки" else "Ссылка или JSON") },
                placeholder = { Text(if (subscriptionMode) "https://…" else "vless://… · vmess://… · trojan://…") },
                minLines = 3,
                maxLines = 6,
                isError = error != null,
                supportingText = { error?.let { Text(it) } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = clipboard.primaryClip
                    val pasted = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(context)?.toString() else null
                    if (pasted.isNullOrBlank()) error = "Буфер обмена пуст" else { text = pasted; error = null }
                },
            ) {
                Icon(Icons.Rounded.ContentPaste, null)
                Spacer(Modifier.width(8.dp))
                Text("Вставить из буфера")
            }
            Spacer(Modifier.height(8.dp))
            ExpressiveActionButton(
                text = if (subscriptionMode) "Добавить подписку" else "Добавить профиль",
                onClick = {
                    if (subscriptionMode) onAddSubscription(text.trim())
                    else {
                        if (isSubscriptionUrl(text)) onAddSubscription(text.trim())
                        else scope.launch {
                            val input = text
                            val result = withContext(Dispatchers.Default) {
                                runCatching { parseProfileImport(input) }
                            }
                            if (input == text) result
                                .onSuccess { onImport(input) }
                                .onFailure { error = it.message ?: "Не удалось прочитать профиль" }
                        }
                    }
                },
                enabled = text.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenameProfileSheet(config: ServerConfig, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable(config.id) { mutableStateOf(config.name) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (LocalSolaceHaze.current == null) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        modifier = if (LocalSolaceHaze.current == null) Modifier else Modifier.glassOverlay(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(Icons.Rounded.Edit, null, tint = MaterialTheme.colorScheme.primary)
            Text("Имя профиля", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Меняется только название. Параметры подключения останутся прежними.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { onSave(name.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text("Сохранить") }
        }
    }
}
