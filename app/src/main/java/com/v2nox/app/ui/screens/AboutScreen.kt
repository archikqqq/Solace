package com.v2nox.app.ui.screens
import com.v2nox.app.FloatingDockContentPadding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.v2nox.app.R
import com.v2nox.app.ui.components.SegmentedColumn
import com.v2nox.app.ui.components.SegmentedListItem
import com.v2nox.app.ui.components.SegmentedSectionHeader
import com.v2nox.app.ui.components.SolaceMediumFlexibleTopAppBar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.1.1"
    }
    var showNotices by remember { mutableStateOf(false) }
    val noticesText = remember(context) {
        runCatching {
            context.assets.open("THIRD-PARTY-NOTICES.md").bufferedReader().use { it.readText() }
        }.getOrDefault("Xray-core (MPL-2.0)\nhev-socks5-tunnel (MIT)")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        SolaceMediumFlexibleTopAppBar(
            title = "О приложении",
            subtitle = "Solace VPN · v$versionName",
            onBack = onBack,
            scrollBehavior = scrollBehavior,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = FloatingDockContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = MaterialShapes.Flower.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(96.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.solace_icon),
                            contentDescription = "Solace",
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Solace", style = MaterialTheme.typography.headlineMediumEmphasized)
                    Text(
                        "Версия $versionName · Material 3 Expressive",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SegmentedSectionHeader("Архитектура ядра")
                SegmentedColumn {
                    SegmentedListItem(
                        headline = "Xray Core (libXray)",
                        supportingText = "VLESS, Reality, VMess, Trojan, Shadowsocks, WireGuard, Hysteria2",
                        index = 0,
                        count = 3,
                        leadingContent = { Icon(Icons.Rounded.Memory, null) },
                    )
                    SegmentedListItem(
                        headline = "hev-socks5-tunnel",
                        supportingText = "Высокопроизводительный TUN-мост для Android VpnService",
                        index = 1,
                        count = 3,
                        leadingContent = { Icon(Icons.Rounded.Code, null) },
                    )
                    SegmentedListItem(
                        headline = "Уведомления и лицензии",
                        supportingText = if (showNotices) "Нажмите, чтобы свернуть" else "Открытый исходный код и сторонние компоненты",
                        index = 2,
                        count = 3,
                        onClick = { showNotices = !showNotices },
                        leadingContent = { Icon(Icons.Rounded.Description, null) },
                    )
                }

                if (showNotices) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = noticesText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, null)
                        Text("Приватность без телеметрии", style = MaterialTheme.typography.titleMediumEmphasized)
                        Text(
                            "Все профили, правила маршрутизации и настройки хранятся локально на вашем устройстве.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
