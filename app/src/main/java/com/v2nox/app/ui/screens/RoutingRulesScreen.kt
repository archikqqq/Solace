package com.v2nox.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.v2nox.app.AppearanceRepository
import com.v2nox.app.AppearanceSettings
import com.v2nox.app.ExpressiveButtonGroup
import com.v2nox.app.FloatingDockContentPadding
import com.v2nox.app.XrayGeoAssets
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSectionHeader
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.components.contentSurface
import com.v2nox.app.ui.components.scrollBlurSource
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RoutingRulesScreen(
    settings: AppearanceSettings,
    repository: AppearanceRepository,
    jsonManaged: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var proxy by rememberSaveable { mutableStateOf(false) }
    var directRules by rememberSaveable(settings.customDirectRules) { mutableStateOf(settings.customDirectRules) }
    var proxyRules by rememberSaveable(settings.customProxyRules) { mutableStateOf(settings.customProxyRules) }

    val geositeInstalled = remember(context) { XrayGeoAssets.isInstalled(context, "geosite.dat") }
    val geoipInstalled = remember(context) { XrayGeoAssets.isInstalled(context, "geoip.dat") }

    androidx.compose.foundation.layout.Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            SolaceMediumFlexibleTopAppBar(
                title = "Маршрутизация",
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
                    .scrollBlurSource()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = FloatingDockContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SegmentedColumn {
                        SegmentedSwitchItem(
                            headline = "Сайты России",
                            enabled = !jsonManaged,
                            supportingText = if (jsonManaged) "Маршрутизацией и DNS управляет JSON" else if (settings.routeRussiaDirect) "Напрямую, без VPN" else "Через VPN",
                            checked = !jsonManaged && settings.routeRussiaDirect,
                            onCheckedChange = { enabled ->
                                scope.launch { repository.setRouteRussiaDirect(enabled) }
                            },
                            index = 0,
                            count = 1,
                            leadingContent = { Icon(Icons.Rounded.Language, null) },
                        )
                    }

                    SegmentedSectionHeader("Базы адресов")
                    SegmentedColumn {
                        listOf("geosite.dat" to geositeInstalled, "geoip.dat" to geoipInstalled).forEachIndexed { index, (name, installed) ->
                            SegmentedListItem(
                                headline = name,
                                supportingText = when {
                                    installed -> null
                                    index == 0 -> "Используются правила .ru, .рф и .su"
                                    else -> "Используются локальные диапазоны"
                                },
                                index = index, count = 2,
                                leadingContent = { Icon(if (index == 0) Icons.Rounded.Public else Icons.Rounded.Shield, null) },
                                trailingContent = {
                                    Text(if (installed) "Доступна" else "Нет базы", color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge)
                                },
                            )
                        }
                    }

                    SegmentedSectionHeader("Свои правила")
                    ExpressiveButtonGroup(
                        options = listOf("Напрямую", "Через VPN"),
                        selectedIndex = if (proxy) 1 else 0,
                        onSelect = { proxy = it == 1 },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextField(
                        enabled = !jsonManaged,
                        value = if (proxy) proxyRules else directRules,
                        onValueChange = { if (proxy) proxyRules = it else directRules = it },
                        label = { Text("Одна запись в строке") },
                        placeholder = { Text(if (proxy) "domain:example.com\n1.1.1.1" else "domain:example.ru\n10.0.0.0/8") },
                        minLines = 3, maxLines = 6,
                        shape = RoundedCornerShape(20.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!proxy) Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("domain:gosuslugi.ru", "domain:sberbank.ru", "domain:vk.com", "192.168.0.0/16").forEach { preset ->
                            AssistChip(
                                enabled = !jsonManaged,
                                onClick = {
                                    if (!directRules.contains(preset)) directRules = (directRules.trimEnd() + "\n" + preset).trim()
                                },
                                label = { Text(preset) },
                                leadingIcon = { Icon(Icons.Rounded.Add, null) },
                            )
                        }
                    }

                    Button(
                        enabled = !jsonManaged,
                        onClick = {
                            scope.launch {
                                repository.setCustomRules(directRules.trim(), proxyRules.trim())
                                snackbar.showSnackbar("Правила сохранены")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(Icons.Rounded.Save, null)
                        Spacer(Modifier.padding(start = 8.dp))
                        Text("Сохранить правила", style = MaterialTheme.typography.labelLargeEmphasized)
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().contentSurface(RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (jsonManaged) "Изменяйте правила в JSON профиля." else "При сохранении правил активный VPN обновится автоматически.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = FloatingDockContentPadding),
        )
    }
}
