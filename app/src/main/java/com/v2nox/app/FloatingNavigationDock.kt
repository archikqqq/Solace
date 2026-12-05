package com.v2nox.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.v2nox.app.ui.components.SolaceFloatingNavigationDock

internal enum class MainDestination(val label: String) {
    Home("Главная"), Servers("Профили"), Settings("Настройки"),
    Routing("Маршрутизация"), SplitTunneling("Раздельное туннелирование"), Logs("Журнал"), About("О приложении"),
    ConfigEditor("Редактор профиля"), QrDisplay("QR-код"), QrScanner("Сканер QR"),
}

@Composable
internal fun FloatingNavigationDock(
    selected: MainDestination,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    SolaceFloatingNavigationDock(
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
    )
}
