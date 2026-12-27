package com.v2nox.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.v2nox.app.MainDestination
import com.v2nox.app.ui.theme.SolaceMotion

@Composable
internal fun SolaceFloatingNavigationDock(
    selected: MainDestination,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        val labels = maxWidth >= 312.dp && LocalDensity.current.fontScale <= 1.3f
        val surface = MaterialTheme.colorScheme.surface
        if (LocalSolaceHaze.current == null) {
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to surface.copy(alpha = 0f),
                0.4f to surface.copy(alpha = 0.88f),
                1f to surface,
            )))
        }
        Row(
            Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 330.dp).fillMaxWidth()
                .glassOverlay(CircleShape, MaterialTheme.colorScheme.surfaceContainerHigh)
                .selectableGroup().padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            DockTab(MainDestination.Home, Icons.Rounded.Home, selected, labels, onSelect)
            DockTab(MainDestination.Servers, Icons.Rounded.Dns, selected, labels, onSelect)
            DockTab(MainDestination.Settings, Icons.Rounded.Settings, selected, labels, onSelect)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.DockTab(
    destination: MainDestination,
    icon: ImageVector,
    selected: MainDestination,
    labels: Boolean,
    onSelect: (MainDestination) -> Unit,
) {
    val active = destination == selected
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        if (active) colors.primaryContainer else Color.Transparent,
        SolaceMotion.fastEffectsSpec(), label = "tabBackground",
    )
    Column(
        Modifier.weight(1f).clip(CircleShape)
            .selectable(active, role = Role.Tab, onClick = { onSelect(destination) })
            .heightIn(min = if (labels) 62.dp else 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(72.dp, 34.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, if (labels) null else destination.label, tint = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant)
        }
        if (labels) Text(
            destination.label,
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = if (active) colors.primary else colors.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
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
