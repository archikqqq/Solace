package com.v2nox.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2nox.app.MainDestination
import com.v2nox.app.ui.theme.SolaceMotion
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.text.font.FontWeight

private val DockHeight = 64.dp
private val DockItemHeight = 48.dp
private const val DockPressedScale = 0.92f

/**
 * Primary Material 3 Expressive FloatingToolbar navigation dock.
 * Replaces deprecated BottomAppBar; uses tonal containment with zero decorative borders.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SolaceFloatingNavigationDock(
    selected: MainDestination,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        val showLabel = maxWidth >= 320.dp && LocalDensity.current.fontScale <= 1.3f
        Row(
            Modifier
                .selectableGroup()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalFloatingToolbar(
                modifier = Modifier.glassOverlay(CircleShape, MaterialTheme.colorScheme.surfaceContainerHigh),
                expanded = true,
                contentPadding = PaddingValues(8.dp),
                shape = CircleShape,
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = Color.Transparent,
                ),
                expandedShadowElevation = 0.dp,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DockTab(
                        destination = MainDestination.Home,
                        icon = Icons.Rounded.Home,
                        active = selected == MainDestination.Home,
                        showLabel = showLabel,
                        onClick = { onSelect(MainDestination.Home) },
                    )
                    DockTab(
                        destination = MainDestination.Servers,
                        icon = Icons.Rounded.Dns,
                        active = selected == MainDestination.Servers,
                        showLabel = showLabel,
                        onClick = { onSelect(MainDestination.Servers) },
                    )
                }
            }
            SettingsActionCircle(
                selected = selected == MainDestination.Settings,
                showLabel = showLabel,
                onClick = { onSelect(MainDestination.Settings) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DockTab(
    destination: MainDestination,
    icon: ImageVector,
    active: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) DockPressedScale else 1f,
        animationSpec = SolaceMotion.fastSpatialSpec(),
        label = "dockTabScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "dockTabContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "dockTabContent",
    )
    Row(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(DockItemHeight)
            .clip(CircleShape)
            .background(containerColor)
            .selectable(
                selected = active,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (active && showLabel) null else destination.label,
            modifier = Modifier.size(24.dp),
            tint = contentColor,
        )
        DockLabel(destination, active && showLabel, contentColor)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.DockLabel(destination: MainDestination, visible: Boolean, color: Color) {
    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(SolaceMotion.defaultSpatialSpec(), Alignment.Start) +
            fadeIn(SolaceMotion.defaultEffectsSpec()),
        exit = shrinkHorizontally(SolaceMotion.defaultSpatialSpec(), Alignment.Start) +
            fadeOut(SolaceMotion.fastEffectsSpec()),
    ) {
        Text(
            text = destination.label,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = color,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsActionCircle(selected: Boolean, showLabel: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) DockPressedScale else 1f,
        animationSpec = SolaceMotion.fastSpatialSpec(),
        label = "settingsCircleScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "settingsCircleContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = SolaceMotion.defaultEffectsSpec(),
        label = "settingsCircleContent",
    )
    Surface(
        modifier = Modifier
            .height(DockHeight)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .frostedSurface(CircleShape, containerColor),
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 0.dp,
    ) {
        Row(
            Modifier
                .height(DockHeight)
                .clip(CircleShape)
                .selectable(
                    selected = selected,
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    role = Role.Tab,
                    onClick = onClick,
                )
                .padding(horizontal = (DockHeight - 24.dp) / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = if (selected && showLabel) null else MainDestination.Settings.label,
                modifier = Modifier.size(24.dp),
                tint = contentColor,
            )
            DockLabel(MainDestination.Settings, selected && showLabel, contentColor)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SolaceRootBar(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineLargeEmphasized)
        actions()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SolaceMediumFlexibleTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
) {
    MediumFlexibleTopAppBar(
        title = {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        },
        subtitle = subtitle?.let { sub ->
            { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        navigationIcon = {
            if (onBack != null) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
            }
        },
        actions = actions,
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = if (LocalSolaceHaze.current != null) TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ) else colors,
        scrollBehavior = scrollBehavior,
        modifier = if (LocalSolaceHaze.current != null) modifier.zIndex(1f)
            .glassOverlay(RectangleShape, MaterialTheme.colorScheme.surfaceContainerHigh) else modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SolaceLargeFlexibleTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
) {
    LargeFlexibleTopAppBar(
        title = {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        },
        subtitle = subtitle?.let { sub ->
            { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        navigationIcon = {
            if (onBack != null) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
            }
        },
        actions = actions,
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = if (LocalSolaceHaze.current != null) TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ) else colors,
        scrollBehavior = scrollBehavior,
        modifier = if (LocalSolaceHaze.current != null) modifier.zIndex(1f)
            .glassOverlay(RectangleShape, MaterialTheme.colorScheme.surfaceContainerHigh) else modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolaceSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val textFieldState = rememberTextFieldState(initialText = query)
    val searchBarState = rememberSearchBarState()
    LaunchedEffect(query) {
        if (textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { latest ->
            onQueryChange(latest)
        }
    }
    SearchBarDefaults.InputField(
        textFieldState = textFieldState,
        searchBarState = searchBarState,
        onSearch = {},
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (textFieldState.text.isNotEmpty()) {
                IconButton(onClick = {
                    textFieldState.setTextAndPlaceCursorAtEnd("")
                    onQueryChange("")
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Очистить поиск")
                }
            }
        },
        colors = SearchBarDefaults.inputFieldColors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
