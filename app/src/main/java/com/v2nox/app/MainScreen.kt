package com.v2nox.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.v2nox.app.ui.components.LocalSolaceHaze
import com.v2nox.app.ui.components.LocalGlassWallpaper
import com.v2nox.app.ui.components.rememberSolaceBlurEnabled
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2nox.app.ui.screens.AboutScreen
import com.v2nox.app.ui.screens.ConfigEditorScreen
import com.v2nox.app.ui.screens.LogsScreen
import com.v2nox.app.ui.screens.QrDisplayScreen
import com.v2nox.app.ui.screens.QrScannerScreen
import com.v2nox.app.ui.screens.RoutingRulesScreen
import com.v2nox.app.ui.screens.SplitTunnelingScreen

/** Presentation only: connection and import operations remain owned by the ViewModel. */
@Composable
internal fun MainScreen(
    viewModel: MainViewModel,
    appearance: AppearanceSettings,
    appearanceRepository: AppearanceRepository,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        viewModel.onVpnPermissionResult(context, result.resultCode == android.app.Activity.RESULT_OK)
    }
    LaunchedEffect(viewModel) {
        viewModel.permissionRequests.collect { permissionLauncher.launch(it) }
    }
    var destination by rememberSaveable { mutableStateOf(MainDestination.Home) }
    var editingConfigId by rememberSaveable { mutableStateOf<String?>(null) }
    var displayedQrConfigId by rememberSaveable { mutableStateOf<String?>(null) }
    var returnDestination by rememberSaveable { mutableStateOf(MainDestination.Servers) }
    BackHandler(enabled = destination != MainDestination.Home) {
        destination = when (destination) {
            MainDestination.Routing, MainDestination.SplitTunneling, MainDestination.Logs, MainDestination.About -> MainDestination.Settings
            MainDestination.ConfigEditor, MainDestination.QrDisplay, MainDestination.QrScanner -> returnDestination
            else -> MainDestination.Home
        }
    }
    // The dock overlays content; scroll containers reserve trailing space for it.
    val glassEnabled = rememberSolaceBlurEnabled(appearance.frostedGlass)
    val haze = if (glassEnabled) rememberHazeState() else null
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.refreshMessages.collect { snackbar.showSnackbar(it) }
    }
    CompositionLocalProvider(
        LocalSolaceHaze provides haze,
        LocalGlassWallpaper provides (glassEnabled && appearance.wallpaperPath != null),
    ) {
        Box(modifier.fillMaxSize()) {
            WallpaperBackground(
                path = appearance.wallpaperPath,
                revision = appearance.wallpaperRevision,
                strength = appearance.effectStrength,
                modifier = Modifier.matchParentSize().then(if (haze == null) Modifier else Modifier.hazeSource(haze, zIndex = 0f)),
                isHome = destination == MainDestination.Home,
                blurDpOverride = appearance.wallpaperBlurDpOverride,
                dimAlphaOverride = appearance.wallpaperDimOverride,
            )
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            ) { padding ->
                val screenModifier = Modifier.fillMaxSize().statusBarsPadding()
                    .padding(padding).consumeWindowInsets(padding)
                when (destination) {
                    MainDestination.Home -> Dashboard(
                        state = state,
                        onToggle = { if (state.vpnState == VpnState.DISCONNECTED) confirmHaptic(view) else contextHaptic(view); viewModel.toggleVpn(context) },
                        onServers = { destination = MainDestination.Servers },
                        onPing = { contextHaptic(view); viewModel.refreshPing() },
                        onRefreshActive = { contextHaptic(view); viewModel.refreshActiveConfig() },
                        onQuickSelect = { contextHaptic(view); viewModel.selectConfig(it) },
                        onToggleRussiaRouting = { enabled ->
                            tabHaptic(view)
                            viewModel.setRouteRussiaDirect(enabled)
                        },
                        onDismissError = viewModel::dismissError,
                        modifier = screenModifier,
                    )
                    MainDestination.Servers -> ProfilesScreen(
                        state = state,
                        onSelect = { contextHaptic(view); viewModel.selectConfig(it) },
                        onDelete = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); viewModel.deleteConfig(it) },
                        onRename = viewModel::renameConfig,
                        onImport = viewModel::importFromClipboard,
                        onAddSubscription = viewModel::addSubscription,
                        onRefreshSubscription = viewModel::refreshSubscription,
                        onDeleteSubscription = viewModel::deleteSubscription,
                        onRefreshAllSubscriptions = viewModel::refreshAllSubscriptions,
                        onPingServer = { contextHaptic(view); viewModel.pingServer(it) },
                        onPingAll = { contextHaptic(view); viewModel.pingAllServers() },
                        onDismissError = viewModel::dismissError,
                        onEditConfig = { editingConfigId = it.id; returnDestination = MainDestination.Servers; destination = MainDestination.ConfigEditor },
                        onShowQr = { displayedQrConfigId = it.id; returnDestination = MainDestination.Servers; destination = MainDestination.QrDisplay },
                        onOpenQrScanner = { returnDestination = MainDestination.Servers; destination = MainDestination.QrScanner },
                        modifier = screenModifier,
                    )
                    MainDestination.Settings -> SettingsScreen(
                        appearance, appearanceRepository, viewModel.subscriptionRepository,
                        onRouting = { destination = MainDestination.Routing },
                        onSplitTunneling = { destination = MainDestination.SplitTunneling },
                        onLogs = { destination = MainDestination.Logs },
                        onAbout = { destination = MainDestination.About },
                        modifier = screenModifier,
                    )
                    MainDestination.Routing -> RoutingRulesScreen(appearance, appearanceRepository, onBack = { destination = MainDestination.Settings }, modifier = screenModifier)
                    MainDestination.SplitTunneling -> SplitTunnelingScreen(appearance, appearanceRepository, onBack = { destination = MainDestination.Settings }, modifier = screenModifier)
                    MainDestination.Logs -> LogsScreen(onBack = { destination = MainDestination.Settings }, modifier = screenModifier)
                    MainDestination.About -> AboutScreen(onBack = { destination = MainDestination.Settings }, modifier = screenModifier)
                    MainDestination.ConfigEditor -> state.savedConfigs.firstOrNull { it.id == editingConfigId }?.let { config ->
                        ConfigEditorScreen(config, onSave = viewModel::updateConfig, onBack = { destination = returnDestination }, modifier = screenModifier)
                    } ?: ProfilesScreen(state, onSelect = viewModel::selectConfig, onDelete = viewModel::deleteConfig, onRename = viewModel::renameConfig,
                        onImport = viewModel::importFromClipboard, onAddSubscription = viewModel::addSubscription,
                        onRefreshSubscription = viewModel::refreshSubscription, onDeleteSubscription = viewModel::deleteSubscription,
                        onRefreshAllSubscriptions = viewModel::refreshAllSubscriptions, onPingServer = viewModel::pingServer,
                        onPingAll = viewModel::pingAllServers, onDismissError = viewModel::dismissError, modifier = screenModifier)
                    MainDestination.QrDisplay -> state.savedConfigs.firstOrNull { it.id == displayedQrConfigId }?.let { config ->
                        QrDisplayScreen(config, onBack = { destination = returnDestination }, modifier = screenModifier)
                    }
                    MainDestination.QrScanner -> QrScannerScreen(
                        onScanned = { viewModel.importFromClipboard(it); destination = returnDestination },
                        onBack = { destination = returnDestination }, modifier = screenModifier.padding(bottom = FloatingDockContentPadding),
                    )
                }
            }
            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(bottom = FloatingDockContentPadding),
            )
            FloatingNavigationDock(
                selected = when (destination) {
                    MainDestination.Home -> MainDestination.Home
                    MainDestination.Servers, MainDestination.ConfigEditor, MainDestination.QrDisplay, MainDestination.QrScanner -> MainDestination.Servers
                    else -> MainDestination.Settings
                },
                onSelect = { if (it != destination) { tabHaptic(view); destination = it } },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

internal val FloatingDockContentPadding = 112.dp

private fun confirmHaptic(view: View) {
    view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)
}

private fun contextHaptic(view: View) {
    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
}

/** Tab switch feedback uses the platform segment tick on Android 14+. */
private fun tabHaptic(view: View) {
    view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK
    )
}
