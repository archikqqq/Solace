package com.v2nox.app.ui.screens

import com.v2nox.app.ui.components.scrollBlurSource
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.v2nox.app.AppearanceRepository
import com.v2nox.app.AppearanceSettings
import com.v2nox.app.FloatingDockContentPadding
import com.v2nox.app.ui.components.frostedSurface
import androidx.compose.ui.graphics.Color
import com.v2nox.app.XrayGeoAssets
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSectionHeader
import com.v2nox.app.ui.components.SegmentedSwitchItem
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceExtendedColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RoutingRulesScreen(
    settings: AppearanceSettings,
    repository: AppearanceRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var directRules by rememberSaveable(settings.customDirectRules) { mutableStateOf(settings.customDirectRules) }
    var proxyRules by rememberSaveable(settings.customProxyRules) { mutableStateOf(settings.customProxyRules) }

    val geositeInstalled = remember(context) { XrayGeoAssets.isInstalled(context, "geosite.dat") }
    val geoipInstalled = remember(context) { XrayGeoAssets.isInstalled(context, "geoip.dat") }
    val ext = LocalSolaceExtendedColors.current

    androidx.compose.foundation.layout.Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            SolaceMediumFlexibleTopAppBar(
                title = "Маршрутизация",
                subtitle = "Правила РФ, GeoSite / GeoIP и исключения",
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
                    SegmentedSectionHeader("Пресет для России")
                    SegmentedColumn {
                        SegmentedSwitchItem(
                            headline = "Маршрутизация для России",
                            supportingText = "Направлять .ru, .рф, .su и российские сервисы напрямую без VPN",
                            checked = settings.routeRussiaDirect,
                            onCheckedChange = { enabled ->
                                scope.launch { repository.setRouteRussiaDirect(enabled) }
                            },
                            index = 0,
                            count = 1,
                            leadingContent = { Icon(Icons.Rounded.Language, null) },
                        )
                    }

                    SegmentedSectionHeader("Базы GeoSite и GeoIP")
                    SegmentedColumn {
                        SegmentedListItem(
                            headline = "geosite.dat",
                            supportingText = if (geositeInstalled) "Активна · поддержка geosite:category-ru" else "Не найдена · работают regexp-правила .ru / .рф",
                            index = 0,
                            count = 2,
                            leadingContent = { Icon(Icons.Rounded.Public, null) },
                            trailingContent = {
                                Surface(
                                    shape = CircleShape,
                                    color = if (geositeInstalled) ext.connected.container else ext.connecting.container,
                                    contentColor = if (geositeInstalled) ext.connected.content else ext.connecting.content,
                                ) {
                                    Text(
                                        text = if (geositeInstalled) "Готово" else "Regexp",
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            },
                        )
                        SegmentedListItem(
                            headline = "geoip.dat",
                            supportingText = if (geoipInstalled) "Активна · поддержка geoip:ru и geoip:private" else "Не найдена · используются локальные диапазоны",
                            index = 1,
                            count = 2,
                            leadingContent = { Icon(Icons.Rounded.Shield, null) },
                            trailingContent = {
                                Surface(
                                    shape = CircleShape,
                                    color = if (geoipInstalled) ext.connected.container else ext.connecting.container,
                                    contentColor = if (geoipInstalled) ext.connected.content else ext.connecting.content,
                                ) {
                                    Text(
                                        text = if (geoipInstalled) "Готово" else "Базово",
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            },
                        )
                    }

                    SegmentedSectionHeader("Напрямую (Direct)")
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().frostedSurface(RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Домены, теги geosite:, IP или CIDR-подсети (по одному в строке), которые всегда пойдут в обход VPN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("domain:gosuslugi.ru", "domain:sberbank.ru", "domain:vk.com", "192.168.0.0/16").forEach { preset ->
                                    AssistChip(
                                        onClick = {
                                            if (!directRules.contains(preset)) {
                                                directRules = (directRules.trimEnd() + "\n" + preset).trim()
                                            }
                                        },
                                        label = { Text(preset) },
                                        leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.padding(0.dp)) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = directRules,
                                onValueChange = { directRules = it },
                                label = { Text("Правила Direct") },
                                placeholder = { Text("domain:example.ru\n10.0.0.0/8") },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    SegmentedSectionHeader("Через VPN (Proxy)")
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().frostedSurface(RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Домены или IP, которые всегда направляются через прокси-сервер, даже при включённой маршрутизации РФ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = proxyRules,
                                onValueChange = { proxyRules = it },
                                label = { Text("Правила Proxy") },
                                placeholder = { Text("domain:openai.com\n1.1.1.1") },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                repository.setCustomDirectRules(directRules.trim())
                                repository.setCustomProxyRules(proxyRules.trim())
                                snackbar.showSnackbar("Правила сохранены и применятся при следующем подключении")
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
                        modifier = Modifier.fillMaxWidth().frostedSurface(RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "Переподключите VPN после изменения пользовательских правил.",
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
