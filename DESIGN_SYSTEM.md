# Дизайн-система Solace

`com.v2nox.app.ui.designsystem` — изолированный набор компонентов Jetpack Compose на базе Material 3 Expressive. Подключайте `SolaceDesignTheme` на границе нового UI. Все примеры используют эту обёртку.

![Шпаргалка Solace — палитры, типографика, компоненты, формы и отступы](docs/design-system-sheet.png)

## Тема и цвет

`SolaceDesignTheme` передаёт схему, типографику, формы и `MotionScheme.expressive()` в `MaterialExpressiveTheme`. Компоненты получают роли через `MaterialTheme.colorScheme`. При `dynamicColor = true` на Android 12+ применяется системная палитра Material You. На остальных устройствах и при `dynamicColor = false` доступны фиксированные палитры ниже. `darkTheme` по умолчанию следует настройке системы.

| Роль | Dark | Light | Назначение |
| --- | --- | --- | --- |
| `primary` | `#CEBDFF` | `#65548F` | Главное действие |
| `onPrimary` | `#35265D` | `#FFFFFF` | Контент на primary |
| `primaryContainer` | `#4D3D75` | `#E9DDFF` | Тональный контейнер |
| `onPrimaryContainer` | `#E9DDFF` | `#4D3D75` | Контент на primaryContainer |
| `inversePrimary` | `#65548F` | `#CEBDFF` | Акцент на инверсной поверхности |
| `secondary` | `#CAC2DB` | `#625A70` | Вторичный акцент |
| `onSecondary` | `#332D41` | `#FFFFFF` | Контент на secondary |
| `secondaryContainer` | `#4A4358` | `#E7DEF7` | Тональный контейнер |
| `onSecondaryContainer` | `#E7DEF7` | `#4A4358` | Контент на secondaryContainer |
| `tertiary` | `#A5D0C4` | `#3D685C` | Дополнительный акцент |
| `onTertiary` | `#07382E` | `#FFFFFF` | Контент на tertiary |
| `tertiaryContainer` | `#245045` | `#C0ECDF` | Тональный контейнер |
| `onTertiaryContainer` | `#C0ECDF` | `#245045` | Контент на tertiaryContainer |
| `background` | `#131314` | `#FAFAFA` | Фон интерфейса |
| `onBackground` | `#E3E3E3` | `#131314` | Контент на background |
| `surface` | `#131314` | `#FAFAFA` | Основная поверхность |
| `onSurface` | `#E3E3E3` | `#131314` | Контент на surface |
| `surfaceVariant` | `#444749` | `#E0E3E1` | Вариант поверхности |
| `onSurfaceVariant` | `#C4C7C5` | `#444749` | Контент на surfaceVariant |
| `surfaceTint` | `#CEBDFF` | `#65548F` | Тон для тональной высоты |
| `inverseSurface` | `#E3E3E3` | `#282A2C` | Инверсная поверхность |
| `inverseOnSurface` | `#303030` | `#F4F4F4` | Контент на инверсной поверхности |
| `surfaceDim` | `#131314` | `#DADADA` | Приглушённая поверхность |
| `surfaceBright` | `#393B3D` | `#FAFAFA` | Яркая поверхность |
| `surfaceContainerLowest` | `#0E0E0F` | `#FFFFFF` | Нижний слой контейнера |
| `surfaceContainerLow` | `#1B1C1D` | `#F4F4F4` | Низкий слой контейнера |
| `surfaceContainer` | `#212223` | `#EFEFEF` | Средний слой контейнера |
| `surfaceContainerHigh` | `#282A2C` | `#E9E9E9` | Высокий слой контейнера |
| `surfaceContainerHighest` | `#333537` | `#E3E3E3` | Верхний слой контейнера |
| `outline` | `#8E918F` | `#747775` | Контрастная граница |
| `outlineVariant` | `#444749` | `#C4C7C5` | Мягкая граница и разделитель |
| `error` | `#FFB4AB` | `#BA1A1A` | Цвет ошибки |
| `onError` | `#690005` | `#FFFFFF` | Контент на error |
| `errorContainer` | `#93000A` | `#FFDAD6` | Тональный контейнер |
| `onErrorContainer` | `#FFDAD6` | `#93000A` | Контент на errorContainer |
| `scrim` | `#000000` | `#000000` | Затемнение под оверлеем |
| `primaryFixed` | `#E9DDFF` | `#E9DDFF` | Постоянный акцент |
| `primaryFixedDim` | `#CEBDFF` | `#CEBDFF` | Приглушённый постоянный акцент |
| `onPrimaryFixed` | `#201047` | `#201047` | Контент на primaryFixed |
| `onPrimaryFixedVariant` | `#4D3D75` | `#4D3D75` | Контент на primaryFixed, приглушённый |
| `secondaryFixed` | `#E7DEF7` | `#E7DEF7` | Постоянный акцент |
| `secondaryFixedDim` | `#CAC2DB` | `#CAC2DB` | Приглушённый постоянный акцент |
| `onSecondaryFixed` | `#1E182B` | `#1E182B` | Контент на secondaryFixed |
| `onSecondaryFixedVariant` | `#4A4358` | `#4A4358` | Контент на secondaryFixed, приглушённый |
| `tertiaryFixed` | `#C0ECDF` | `#C0ECDF` | Постоянный акцент |
| `tertiaryFixedDim` | `#A5D0C4` | `#A5D0C4` | Приглушённый постоянный акцент |
| `onTertiaryFixed` | `#002119` | `#002119` | Контент на tertiaryFixed |
| `onTertiaryFixedVariant` | `#245045` | `#245045` | Контент на tertiaryFixed, приглушённый |

Статусы и качество пинга используют фиксированные контрастные пары `container / content` через `LocalSolaceExtendedColors.current` при любой настройке Material You.

| Роль | Dark | Light |
| --- | --- | --- |
| `connected`, `pingGood` | `#123C2D / #9FE3BC` | `#D5F5E2 / #135238` |
| `connecting`, `pingMedium` | `#493304 / #FFDB97` | `#FFEDCB / #634400` |
| `disconnected` | `#282A2C / #E3E3E3` | `#E9E9E9 / #282A2C` |
| `error`, `pingBad` | `#582923 / #FFDAD6` | `#FFDAD6 / #7B201A` |

## Типографика

`SolaceTypography.scale` использует встроенный вариативный Inter из действующей темы. Для Display, Headline и Title Large используется `opsz = 32`. Для остальных ролей действует `opsz = 14`. Размер, высота строки и трекинг указаны в sp. Усиленные варианты сохраняют метрики базовых стилей.

| Роль | Размер / строка | Трекинг | Вес | Усиленный вес |
| --- | ---: | ---: | ---: | ---: |
| `displayLarge` | 40 / 48 | -0.75 | 800 | 800 |
| `displayMedium` | 36 / 44 | -0.5 | 700 | 800 |
| `displaySmall` | 32 / 40 | -0.25 | 700 | 800 |
| `headlineLarge` | 30 / 38 | -0.25 | 700 | 800 |
| `headlineMedium` | 28 / 36 | -0.15 | 700 | 800 |
| `headlineSmall` | 24 / 32 | 0 | 600 | 700 |
| `titleLarge` | 22 / 28 | 0 | 600 | 700 |
| `titleMedium` | 16 / 24 | 0.1 | 600 | 700 |
| `titleSmall` | 14 / 20 | 0.1 | 600 | 700 |
| `bodyLarge` | 16 / 24 | 0.1 | 400 | 600 |
| `bodyMedium` | 14 / 20 | 0.1 | 400 | 600 |
| `bodySmall` | 12 / 16 | 0.1 | 400 | 600 |
| `labelLarge` | 14 / 20 | 0.1 | 600 | 700 |
| `labelMedium` | 12 / 16 | 0.2 | 600 | 700 |
| `labelSmall` | 11 / 16 | 0.2 | 600 | 700 |

Метрики используют OpenType `tnum` для одинаковой ширины цифр.

| Токен | Основа | Пример |
| --- | --- | --- |
| `SolaceTypography.ping` | `labelMedium` | 24 ms |
| `SolaceTypography.speed` | `headlineMedium` | 128.40 Mb/s |
| `SolaceTypography.timer` | `titleLarge` | 00:18:42 |

## Формы и отступы

| Токен `SolaceShapes` | Радиус | Применение |
| --- | ---: | --- |
| `compact` | 4 dp | Material `extraSmall` |
| `chip` | 8 dp | Material `small`, чип протокола |
| `pressed` | 12 dp | Нажатая форма интерактивных компонентов |
| `medium` | 16 dp | Material `medium`, активная Hero-кнопка, обычный сегмент |
| `card` | 24 dp | Material `large`, карточка, выбранный сегмент |
| `largeCard` | 32 dp | Material `extraLarge`, Hero-кнопка в покое |
| `pill` | 50% меньшей стороны | Бейдж и фон сегментированного переключателя |

`solaceMorphedShape(resting, pressed, selected, selectedRadius, pressedRadius)` анимирует радиус в dp. Нажатие имеет приоритет над выбором. После отпускания возвращается радиус выбранного элемента или исходной формы.

| Токен `LocalSolaceSpacing.current` | Значение | Применение |
| --- | ---: | --- |
| `screenHorizontal` | 16 dp | Боковые поля экрана |
| `cardGap` | 12 dp | Промежуток между карточками |
| `innerPadding` | 16 dp | Внутренний отступ карточки |
| `chipGap` | 8 dp | Интервал между компактными элементами |

Объект `SolaceSpacing` можно передать в параметр `spacing` темы. У компактных чипов и бейджей внутренние отступы 8 × 4 dp. Сегментированный переключатель использует 4 dp для поля и интервала. Минимальная высота кликабельной карточки и сегмента — 48 dp, Hero-кнопки — 64 dp.

## Движение и тактильный отклик

| Токен `LocalSolaceMotion.current` | Затухание `ζ` | Жёсткость | Применение |
| --- | ---: | ---: | --- |
| `spatialSpring<T>()` | 0.75 | 380 | Радиус и масштаб. Карточка при нажатии масштабируется до 0.98 |
| `effectsSpring<T>()` | 1.0 | 800 | Цвет и прозрачность. Критическое затухание |

Обе кривые — физические пружины Compose без фиксированной длительности. Пространственная пружина слегка проходит за целевое значение. Пружина эффектов возвращается к цели без колебаний из состояния покоя. Системный масштаб анимаций применяется через Compose.

| `SolaceHaptics` | Тип Compose | Момент |
| --- | --- | --- |
| `Activate` | `Confirm` | Нажатие Hero для подключения или повтора |
| `Deactivate` | `ToggleOff` | Нажатие Hero для отключения |
| `Select` | `SegmentTick` | Выбор другого сегмента |

`SolaceHaptics.Select.perform(LocalHapticFeedback.current)` использует системный тактильный отклик. Фактическая вибрация зависит от устройства и настроек Android.

## Компоненты

Вызовы передают состояние и обработчики из вызывающего кода. Передавайте локализованный текст Hero и бейджей. Границы качества пинга определяет вызывающая сторона. У каждого компонента есть светлый и тёмный предпросмотр в Android Studio.

```kotlin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.v2nox.app.ui.designsystem.SolaceDesignTheme
import com.v2nox.app.ui.designsystem.components.*
import com.v2nox.app.ui.designsystem.tokens.LocalSolaceSpacing
import com.v2nox.app.ui.designsystem.tokens.SolaceTypography

@Composable
fun ConnectionExample(
    state: SolaceConnectionState,
    heroLabel: String,
    statusLabel: String,
    selectedMode: Int,
    onSelectMode: (Int) -> Unit,
    onToggle: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    SolaceDesignTheme {
        Column(verticalArrangement = Arrangement.spacedBy(LocalSolaceSpacing.current.cardGap)) {
            SolaceSectionHeader("Профили") {
                TextButton(onClick = onOpenProfiles) { Text("Все") }
            }
            SolaceHeroButton(state = state, label = heroLabel, onClick = onToggle)
            SolaceCard(onClick = onOpenProfile) { Text("Frankfurt · DE") }
            SolaceProtocolChip(SolaceProtocol.WireGuard)
            SolaceStatusBadge(state = state, label = statusLabel)
            SolaceStatusBadge(
                quality = SolacePingQuality.Good,
                label = "24 мс",
                qualityDescription = "Низкая задержка",
            )
            SolaceSegmentedControl(
                options = listOf("Авто", "TCP", "UDP"),
                selectedIndex = selectedMode,
                onSelected = onSelectMode,
            )
            Text("128,40 Мбит/с", style = SolaceTypography.speed)
            Text("00:18:42", style = SolaceTypography.timer)
        }
    }
}
```

| Компонент | Настройка |
| --- | --- |
| `SolaceCard` | `color`, `cornerRadius`, опциональный `onClick` и `enabled` для интерактивной карточки |
| `SolaceHeroButton` | `Disconnected` использует primary, `Connecting` использует secondaryContainer и индикатор, `Connected` использует primaryContainer и радиус 16 dp, `Error` использует errorContainer. В `Connecting` нажатия заблокированы |
| `SolaceProtocolChip` | VLESS, VMess, Trojan, Shadowsocks, WireGuard, Hysteria2 |
| `SolaceStatusBadge` | Состояние соединения или качество пинга. У пинга есть табличные цифры и доступное описание качества |
| `SolaceSegmentedControl` | Равные по ширине варианты, один выбранный индекс, callback при смене выбора. Пустой список пропускается |
| `SolaceSectionHeader` | Заголовок с семантикой heading и опциональным слотом действия справа |

Шпаргалка отрендерена в Chrome из локального HTML/CSS при 2 физических пикселях на единицу макета. Она показывает статические состояния фиксированной палитры. Для отрисовки Android-компонентов и проверки взаимодействий используйте Compose Preview.

[Material 3 и Material 3 Expressive в Compose](https://developer.android.com/develop/ui/compose/designsystems/material3)
