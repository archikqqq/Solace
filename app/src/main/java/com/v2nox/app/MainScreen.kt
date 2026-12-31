package com.v2nox.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.v2nox.app.ui.components.LocalSolaceHaze
import com.v2nox.app.ui.components.LocalGlassWallpaper
import com.v2nox.app.ui.components.LocalGlassRequested
import com.v2nox.app.ui.components.LocalWallpaperPowerSave
import com.v2nox.app.ui.components.LocalWallpaperScrim
import com.v2nox.app.ui.components.rememberBatterySaver
import com.v2nox.app.ui.components.rememberSolaceBlurEnabled
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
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
import com.v2nox.app.ui.theme.SolaceMotion

private fun MainDestination.tab(logsOrigin: MainDestination): MainDestination = when (this) {
    MainDestination.Home -> MainDestination.Home
    MainDestination.Logs -> logsOrigin
    MainDestination.Servers, MainDestination.ConfigEditor, MainDestination.QrDisplay,
    MainDestination.QrScanner -> MainDestination.Servers
    MainDestination.Settings, MainDestination.Routing, MainDestination.SplitTunneling,
    MainDestination.About -> MainDestination.Settings
}

internal fun MainDestination.backTarget(logsOrigin: MainDestination): MainDestination {
    val parent = tab(logsOrigin)
    return if (this == parent) MainDestination.Home else parent
}

internal fun screenEnterOffset(
    from: MainDestination,
    to: MainDestination,
    logsOrigin: MainDestination,
    width: Int,
): Int {
    val sourceTab = from.tab(logsOrigin)
    val targetTab = to.tab(logsOrigin)
    return when {
        targetTab > sourceTab -> width / 16
        targetTab < sourceTab -> -width / 16
        to == targetTab -> -width / 8
        else -> width / 8
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScreenTransition(
    destination: MainDestination,
    logsOrigin: MainDestination,
    padding: PaddingValues,
    content: @Composable (MainDestination, Modifier) -> Unit,
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            val from = initialState
            val to = targetState
            val enter = fadeIn(SolaceMotion.defaultEffectsSpec()) +
                slideInHorizontally(SolaceMotion.defaultSpatialSpec()) { width ->
                    screenEnterOffset(from, to, logsOrigin, width)
                }
            // Release the camera immediately when leaving the scanner.
            val exit = if (from == MainDestination.QrScanner) {
                ExitTransition.None
            } else {
                fadeOut(SolaceMotion.fastEffectsSpec())
            }
            enter togetherWith exit
        },
        label = "screenTransition",
    ) { screen ->
        DockContent(padding) { modifier -> content(screen, modifier) }
    }
}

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
    var logsOrigin by rememberSaveable { mutableStateOf(MainDestination.Home) }
    val navigateBack = { destination = destination.backTarget(logsOrigin) }
    BackHandler(enabled = destination != MainDestination.Home, onBack = navigateBack)
    val batterySaver = appearance.frostedGlass && rememberBatterySaver()
    val glassEnabled = rememberSolaceBlurEnabled(appearance.frostedGlass, batterySaver)
    val haze = if (glassEnabled) rememberHazeState() else null
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.refreshMessages.collect { snackbar.showSnackbar(it) }
    }
    CompositionLocalProvider(
        LocalSolaceHaze provides haze,
        LocalGlassRequested provides appearance.frostedGlass,
        LocalWallpaperPowerSave provides batterySaver,
        LocalWallpaperScrim provides if (appearance.frostedGlass && appearance.activeWallpaperPath != null) {
            wallpaperScrim(appearance.wallpaperDimOverride ?: appearance.effectStrength.surfaceAlpha(true), true)
        } else 1f,
        LocalGlassWallpaper provides (glassEnabled && appearance.activeWallpaperPath != null),
    ) {
        Box(modifier.fillMaxSize()) {
            WallpaperBackground(
                path = appearance.activeWallpaperPath,
                revision = appearance.wallpaperRevision,
                strength = appearance.effectStrength,
                modifier = Modifier.matchParentSize().then(if (haze == null) Modifier else Modifier.hazeSource(haze, zIndex = 0f)),
                isHome = destination == MainDestination.Home,
                blurDpOverride = appearance.wallpaperBlurDpOverride,
                dimAlphaOverride = appearance.wallpaperDimOverride,
            )
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    FloatingNavigationDock(
                        selected = destination.tab(logsOrigin),
                        onSelect = { if (it != destination) { tabHaptic(view); destination = it } },
                    )
                },
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            ) { padding ->
                ScreenTransition(destination, logsOrigin, padding) { screen, screenModifier ->
                    when (screen) {
                        MainDestination.Home -> Dashboard(
                            state = state,
                            traffic = viewModel.traffic,
                            onToggle = { if (state.vpnState.idle) confirmHaptic(view) else contextHaptic(view); viewModel.toggleVpn(context) },
                            onServers = { destination = MainDestination.Servers },
                            onPing = { state.displayedConfig?.let { contextHaptic(view); viewModel.pingServer(it) } },
                            onRefreshActive = { contextHaptic(view); viewModel.refreshActiveConfig() },
                            onQuickSelect = { contextHaptic(view); viewModel.selectConfig(it) },
                            onToggleRussiaRouting = viewModel::setRouteRussiaDirect,
                            onOpenLogs = { logsOrigin = MainDestination.Home; destination = MainDestination.Logs },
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
                            onEditConfig = { editingConfigId = it.id; destination = MainDestination.ConfigEditor },
                            onShowQr = { displayedQrConfigId = it.id; destination = MainDestination.QrDisplay },
                            onOpenQrScanner = { destination = MainDestination.QrScanner },
                            modifier = screenModifier,
                        )
                        MainDestination.Settings -> SettingsScreen(
                            appearance, appearanceRepository, viewModel.subscriptionRepository, jsonManaged = state.jsonManaged,
                            onRouting = { destination = MainDestination.Routing },
                            onSplitTunneling = { destination = MainDestination.SplitTunneling },
                            onLogs = { logsOrigin = MainDestination.Settings; destination = MainDestination.Logs },
                            onAbout = { destination = MainDestination.About },
                            modifier = screenModifier,
                        )
                        MainDestination.Routing -> RoutingRulesScreen(appearance, appearanceRepository, jsonManaged = state.jsonManaged, onBack = navigateBack, modifier = screenModifier)
                        MainDestination.SplitTunneling -> SplitTunnelingScreen(appearance, appearanceRepository, onBack = navigateBack, modifier = screenModifier)
                        MainDestination.Logs -> LogsScreen(onBack = navigateBack, modifier = screenModifier)
                        MainDestination.About -> AboutScreen(onBack = navigateBack, modifier = screenModifier)
                        MainDestination.ConfigEditor -> state.savedConfigs.firstOrNull { it.id == editingConfigId }?.let { config ->
                            ConfigEditorScreen(config, onSave = viewModel::updateConfig, onBack = navigateBack, modifier = screenModifier)
                        } ?: ProfilesScreen(state, onSelect = viewModel::selectConfig, onDelete = viewModel::deleteConfig, onRename = viewModel::renameConfig,
                            onImport = viewModel::importFromClipboard, onAddSubscription = viewModel::addSubscription,
                            onRefreshSubscription = viewModel::refreshSubscription, onDeleteSubscription = viewModel::deleteSubscription,
                            onRefreshAllSubscriptions = viewModel::refreshAllSubscriptions, onPingServer = viewModel::pingServer,
                            onPingAll = viewModel::pingAllServers, onDismissError = viewModel::dismissError, modifier = screenModifier)
                        MainDestination.QrDisplay -> state.savedConfigs.firstOrNull { it.id == displayedQrConfigId }?.let { config ->
                            QrDisplayScreen(config, onBack = navigateBack, modifier = screenModifier)
                        }
                        MainDestination.QrScanner -> QrScannerScreen(
                            onScanned = {
                                if (destination == MainDestination.QrScanner) {
                                    viewModel.importFromClipboard(it)
                                    navigateBack()
                                }
                            },
                            onBack = navigateBack,
                            modifier = screenModifier,
                        )
                    }
                }
            }
        }
    }
}

internal val LocalDockHeight = compositionLocalOf { 0.dp }

internal val FloatingDockContentPadding
    @Composable get() = LocalDockHeight.current + 16.dp

// Keep the viewport behind the dock. Only scroll tails and fixed actions need bottom clearance.
@Composable
internal fun DockContent(padding: PaddingValues, content: @Composable (Modifier) -> Unit) {
    val direction = LocalLayoutDirection.current
    CompositionLocalProvider(LocalDockHeight provides padding.calculateBottomPadding()) {
        content(
            Modifier.fillMaxSize().statusBarsPadding()
                .padding(start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction))
                .consumeWindowInsets(padding),
        )
    }
}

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
