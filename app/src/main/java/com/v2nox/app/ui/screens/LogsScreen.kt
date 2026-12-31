package com.v2nox.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2nox.app.ExpressiveButtonGroup
import com.v2nox.app.FloatingDockContentPadding
import com.v2nox.app.LocalDockHeight
import com.v2nox.app.SolaceLogBuffer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.components.scrollBlurSource
import com.v2nox.app.ui.components.segmentedItemShape
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LogsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val allEntries by SolaceLogBuffer.entries.collectAsStateWithLifecycle()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val snapshot = SolaceLogBuffer.snapshot()
                    checkNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(snapshot) }
                }.isSuccess
            }
            snackbar.showSnackbar(if (ok) "Журнал сохранён" else "Не удалось сохранить журнал")
        }
    }
    var filterMode by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Errors, 2=Xray

    val filtered by remember(allEntries, filterMode) {
        derivedStateOf {
            when (filterMode) {
                1 -> allEntries.filter { it.level.equals("ERROR", ignoreCase = true) }
                2 -> allEntries.filter { it.source.contains("Xray", ignoreCase = true) }
                else -> allEntries
            }
        }
    }

    var menu by remember { mutableStateOf(false) }
    val time = remember { DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault()) }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            SolaceMediumFlexibleTopAppBar(
                title = "Журнал работы",
                actions = {
                    Box {
                        FilledTonalIconButton(enabled = allEntries.isNotEmpty(), onClick = { menu = true }) {
                            Icon(Icons.Rounded.MoreVert, "Действия с журналом")
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Экспортировать весь журнал") }, onClick = {
                                menu = false
                                export.launch("Solace-diagnostics.txt")
                            })
                            DropdownMenuItem(text = { Text("Копировать последние записи") }, onClick = {
                                menu = false
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Solace Logs", SolaceLogBuffer.dumpText()))
                                scope.launch { snackbar.showSnackbar("Журнал скопирован") }
                            })
                            DropdownMenuItem(text = { Text("Поделиться последними записями") }, onClick = {
                                menu = false
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Solace VPN Logs")
                                    putExtra(Intent.EXTRA_TEXT, SolaceLogBuffer.dumpText())
                                }
                                context.startActivity(Intent.createChooser(share, "Поделиться журналом"))
                            })
                            DropdownMenuItem(text = { Text("Очистить журнал", color = MaterialTheme.colorScheme.error) }, onClick = {
                                menu = false
                                scope.launch {
                                    withContext(Dispatchers.IO) { SolaceLogBuffer.clear() }
                                    snackbar.showSnackbar("Журнал очищен")
                                }
                            })
                        }
                    }
                },
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ExpressiveButtonGroup(
                    options = listOf("Все", "Ошибки", "Xray"),
                    selectedIndex = filterMode, onSelect = { filterMode = it },
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(bottom = 10.dp),
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                if (filtered.isEmpty()) {
                    SolaceEmptyState(
                        icon = Icons.Rounded.Terminal,
                        shapePolygon = MaterialShapes.Pill,
                        title = "Журнал пока пуст",
                        description = "События подключения, ядра Xray и раздельного туннелирования появятся здесь автоматически.",
                        primaryActionLabel = "Вернуться",
                        onPrimaryAction = onBack,
                        modifier = Modifier.align(Alignment.Center).padding(bottom = LocalDockHeight.current),
                    )
                } else {
                    val colors = MaterialTheme.colorScheme
                    SelectionContainer(Modifier.widthIn(max = 520.dp).align(Alignment.TopCenter)) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().navigationBarsPadding().scrollBlurSource(),
                            contentPadding = PaddingValues(bottom = FloatingDockContentPadding),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            item {
                                Text("Записей: ${filtered.size}", Modifier.padding(8.dp), color = colors.primary,
                                    style = MaterialTheme.typography.titleSmall)
                            }
                            itemsIndexed(filtered.asReversed()) { index, entry ->
                                val error = entry.level.equals("ERROR", ignoreCase = true)
                                val accent = when {
                                    error -> colors.onErrorContainer
                                    entry.source.startsWith("Xray") -> colors.primary
                                    else -> colors.tertiary
                                }
                                Column(
                                    Modifier.fillMaxWidth().background(
                                        if (error) colors.errorContainer else colors.surfaceContainer,
                                        segmentedItemShape(index, filtered.size),
                                    ).padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(8.dp).background(accent, CircleShape))
                                        Text(if (error) "Ошибка · ${entry.source}" else if (entry.level == "INFO") entry.source else "${entry.level} · ${entry.source}",
                                            Modifier.weight(1f).padding(start = 8.dp), color = accent,
                                            style = MaterialTheme.typography.labelLarge)
                                        Text(time.format(Instant.ofEpochMilli(entry.timestampMs)),
                                            color = if (error) accent else colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(entry.message, Modifier.padding(start = 16.dp),
                                        color = if (error) accent else colors.onSurface,
                                        style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = FloatingDockContentPadding),
        )
    }
}
