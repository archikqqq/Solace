package com.v2nox.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.v2nox.app.MainDestination
import com.v2nox.app.ui.theme.SolaceMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SolaceFloatingNavigationDock(
    selected: MainDestination,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        val tabSize = 48.dp
        val gap = 4.dp
        val inset = 8.dp
        val labelWidth = (maxWidth - tabSize * 3 - gap * 2 - inset * 2).coerceAtLeast(0.dp)
        val colors = MaterialTheme.colorScheme
        Row(
            modifier = Modifier
                .selectableGroup()
                .padding(inset),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            @Composable
            fun Tab(destination: MainDestination, icon: ImageVector) {
                val active = selected == destination
                val fill by animateColorAsState(
                    if (active) colors.secondaryContainer else Color.Transparent,
                    SolaceMotion.defaultEffectsSpec(),
                    label = "tabFill",
                )
                val tint by animateColorAsState(
                    if (active) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    SolaceMotion.defaultEffectsSpec(),
                    label = "tabTint",
                )
                Row(
                    Modifier.heightIn(min = tabSize)
                        .clip(CircleShape)
                        .background(fill)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(destination) })
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, if (active) null else destination.label, Modifier.size(24.dp), tint)
                    AnimatedVisibility(
                        visible = active,
                        enter = expandHorizontally(SolaceMotion.defaultSpatialSpec(), Alignment.Start) +
                            fadeIn(SolaceMotion.defaultEffectsSpec()),
                        exit = shrinkHorizontally(SolaceMotion.defaultSpatialSpec(), Alignment.Start) +
                            fadeOut(SolaceMotion.fastEffectsSpec()),
                    ) {
                        Text(
                            destination.label,
                            modifier = Modifier.widthIn(max = labelWidth).padding(start = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            autoSize = TextAutoSize.StepBased(11.sp, 14.sp),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Tab(MainDestination.Home, Icons.Rounded.Home)
            Tab(MainDestination.Servers, Icons.Rounded.Dns)
            Tab(MainDestination.Settings, Icons.Rounded.Settings)
        }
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
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        subtitle = subtitle?.let { sub ->
            { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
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
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        subtitle = subtitle?.let { sub ->
            { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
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
            if (latest != query) onQueryChange(latest)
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
