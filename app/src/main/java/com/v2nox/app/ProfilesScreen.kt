package com.v2nox.app

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.v2nox.app.ui.components.GlassAlertDialog
import com.v2nox.app.ui.components.LocalSolaceHaze
import com.v2nox.app.ui.components.SegmentedSectionHeader
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceErrorBanner
import com.v2nox.app.ui.components.SolaceLoadingState
import com.v2nox.app.ui.components.SolaceRootBar
import com.v2nox.app.ui.components.SolaceSearchField
import com.v2nox.app.ui.components.glassOverlay
import com.v2nox.app.ui.components.scrollBlurSource
import com.v2nox.app.ui.components.segmentedItemShape
import com.v2nox.app.ui.theme.SolaceMotion
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var showImport by rememberSaveable { mutableStateOf(false) }
    var sourceFilter by rememberSaveable { mutableStateOf(0) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteSubscriptionId by rememberSaveable { mutableStateOf<String?>(null) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortByLatency by rememberSaveable { mutableStateOf(false) }
    var selectedProtocolFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var transientMessage by remember { mutableStateOf<String?>(null) }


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

    val filteredConfigs by remember(state.savedConfigs, searchQuery, sourceFilter, sortByLatency, selectedProtocolFilter, state.pingResults) {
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
                    val matchesSource = when (sourceFilter) {
                        1 -> config.subscriptionId != null
                        2 -> config.subscriptionId == null
                        else -> true
                    }
                    matchesProto && matchesQuery && matchesSource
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

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SolaceRootBar("Профили") {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    FilledTonalIconButton(onClick = { expanded = true }) {
                        Icon(Icons.Rounded.MoreVert, "Действия с профилями")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        if (state.subscriptions.isNotEmpty()) DropdownMenuItem(
                            text = { Text("Обновить подписки") },
                            enabled = !state.isRefreshingAll && state.refreshingSubscriptionId == null,
                            onClick = { expanded = false; onRefreshAllSubscriptions() },
                        )
                        DropdownMenuItem(
                            text = { Text("Пинг всех серверов") },
                            enabled = state.savedConfigs.isNotEmpty() && state.pingingServerId == null,
                            onClick = { expanded = false; onPingAll() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (sortByLatency) "Исходный порядок" else "Сортировать по пингу") },
                            onClick = { expanded = false; sortByLatency = !sortByLatency },
                        )
                        if (availableProtocols.size > 1 || selectedProtocolFilter != null) {
                            DropdownMenuItem(
                                text = { Text("Все протоколы") },
                                onClick = { expanded = false; selectedProtocolFilter = null },
                            )
                            availableProtocols.forEach { protocol ->
                                DropdownMenuItem(
                                    text = { Text("Только $protocol") },
                                    onClick = { expanded = false; selectedProtocolFilter = protocol },
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("Импорт из буфера") },
                            onClick = { expanded = false; fromClipboard() },
                        )
                    }
                }
            }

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
                                        SolaceSearchField(
                                            query = searchQuery,
                                            onQueryChange = { searchQuery = it },
                                            placeholder = "Название или адрес",
                                        )
                                        ExpressiveButtonGroup(
                                            options = listOf("Все", "Подписки", "Вручную"),
                                            selectedIndex = sourceFilter,
                                            onSelect = { sourceFilter = it },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        if (sortByLatency || selectedProtocolFilter != null) TextButton(
                                            onClick = { sortByLatency = false; selectedProtocolFilter = null },
                                        ) {
                                            Text(listOfNotNull(selectedProtocolFilter, "По пингу".takeIf { sortByLatency })
                                                .joinToString(" · ") + "  ×")
                                        }
                                    }
                                }

                                if (sourceFilter != 2) state.subscriptions.forEach { subscription ->
                                    val configs = filteredConfigs.filter { it.subscriptionId == subscription.id }
                                    if (configs.isEmpty() && (searchQuery.isNotBlank() || selectedProtocolFilter != null)) return@forEach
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
                                            selected = state.activeConfig?.id == config.id,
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
                                            selected = state.activeConfig?.id == config.id,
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
                                            description = "Измените запрос или сбросьте фильтры.",
                                            primaryActionLabel = "Сбросить фильтры",
                                            onPrimaryAction = {
                                                sourceFilter = 0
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

        Button(
            onClick = { showImport = true },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                .padding(end = 20.dp, bottom = FloatingDockContentPadding).height(50.dp),
        ) {
            Icon(Icons.Rounded.Add, null)
            Spacer(Modifier.width(10.dp))
            Text("Добавить")
        }
    }

    if (showImport) {
        ImportProfileSheet(
            onScan = { showImport = false; onOpenQrScanner() },
            onFile = { showImport = false; filePicker.launch(arrayOf("*/*")) },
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
            .padding(top = 8.dp, bottom = 4.dp),
    ) {
        Column(Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(subscription.name, style = MaterialTheme.typography.titleMediumEmphasized, color = cs.primary)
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
    onScan: () -> Unit,
    onFile: () -> Unit,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onAddSubscription: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var subscriptionMode by rememberSaveable { mutableStateOf(false) }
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
            Text("Новый профиль", Modifier.padding(bottom = 16.dp), style = MaterialTheme.typography.headlineMedium)
            ExpressiveButtonGroup(
                options = listOf("Сервер", "Подписка по URL"),
                selectedIndex = if (subscriptionMode) 1 else 0,
                onSelect = { subscriptionMode = it == 1; error = null },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            TextField(
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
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
            Button(
                modifier = Modifier.fillMaxWidth().height(52.dp),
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onScan, modifier = Modifier.weight(1f).height(50.dp)) {
                    Icon(Icons.Rounded.QrCodeScanner, null)
                    Spacer(Modifier.width(8.dp))
                    Text("QR-код")
                }
                FilledTonalButton(onClick = onFile, modifier = Modifier.weight(1f).height(50.dp)) {
                    Icon(Icons.Rounded.UploadFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Файл")
                }
            }
            Spacer(Modifier.height(8.dp))
            if (text.isBlank()) TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Отмена")
            } else ExpressiveActionButton(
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
