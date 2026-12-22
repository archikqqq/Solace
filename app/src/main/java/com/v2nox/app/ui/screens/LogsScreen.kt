package com.v2nox.app.ui.screens

import com.v2nox.app.ui.components.scrollBlurSource
import com.v2nox.app.ui.components.glassOverlay
import com.v2nox.app.FloatingDockContentPadding
import com.v2nox.app.LocalDockHeight
import androidx.compose.ui.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2nox.app.SolaceLogBuffer
import com.v2nox.app.ui.components.SolaceEmptyState
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LogsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val allEntries by SolaceLogBuffer.entries.collectAsStateWithLifecycle()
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

    val listState = rememberLazyListState()
    LaunchedEffect(filtered.size) {
        if (filtered.isNotEmpty()) {
            listState.animateScrollToItem(filtered.lastIndex)
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            SolaceMediumFlexibleTopAppBar(
                title = "Журнал работы",
                subtitle = "Записей: ${filtered.size}",
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ButtonGroup(
                    overflowIndicator = {},
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(bottom = 10.dp),
                ) {
                    toggleableItem(
                        checked = filterMode == 0,
                        label = "Все",
                        onCheckedChange = { if (it) filterMode = 0 },
                        weight = 1f,
                    )
                    toggleableItem(
                        checked = filterMode == 1,
                        label = "Ошибки",
                        onCheckedChange = { if (it) filterMode = 1 },
                        icon = { Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(18.dp)) },
                        weight = 1f,
                    )
                    toggleableItem(
                        checked = filterMode == 2,
                        label = "Xray",
                        onCheckedChange = { if (it) filterMode = 2 },
                        icon = { Icon(Icons.Rounded.Terminal, null, Modifier.size(18.dp)) },
                        weight = 1f,
                    )
                }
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
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxSize()
                            .align(Alignment.TopCenter),
                    ) {
                        val ext = LocalSolaceExtendedColors.current
                        SelectionContainer {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize().navigationBarsPadding().scrollBlurSource(),
                                contentPadding = PaddingValues(
                                    start = 14.dp, end = 14.dp, top = 14.dp,
                                    bottom = FloatingDockContentPadding + 86.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(filtered) { entry ->
                                    val color = when {
                                        entry.level == "ERROR" -> ext.error.content
                                        entry.source.startsWith("Xray") -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Text(
                                        text = entry.formatLine(),
                                        color = color,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // M3E FloatingToolbar for copy / share / clear
        HorizontalFloatingToolbar(
            expanded = true,
            shape = CircleShape,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = Color.Transparent,
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = FloatingDockContentPadding)
                .glassOverlay(CircleShape, MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val text = SolaceLogBuffer.dumpText()
                        if (text.isNotEmpty()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Solace Logs", text))
                            scope.launch { snackbar.showSnackbar("Журнал скопирован") }
                        }
                    },
                    enabled = allEntries.isNotEmpty(),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать журнал")
                }
                IconButton(
                    onClick = {
                        val text = SolaceLogBuffer.dumpText()
                        if (text.isNotEmpty()) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Solace VPN Logs")
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Поделиться журналом"))
                        }
                    },
                    enabled = allEntries.isNotEmpty(),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Поделиться журналом")
                }
                IconButton(
                    onClick = {
                        SolaceLogBuffer.clear()
                        scope.launch { snackbar.showSnackbar("Журнал очищен") }
                    },
                    enabled = allEntries.isNotEmpty(),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Очистить журнал")
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = FloatingDockContentPadding + 84.dp),
        )
    }
}
