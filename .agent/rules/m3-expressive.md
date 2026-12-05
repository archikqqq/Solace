# Solace Material Design 3 Expressive (M3E 2025–2026) Rules

## Core Constraints
1. **Zero Business Logic Regression**: Never break or rewrite Xray/libXray core services (`V2NoxVpnService`), tunnel config (`VpnTunnelConfig`, `XrayOutbounds`, `XrayGeoAssets`), protocol parsers (`ServerLinkParser`, `RawConfigParser`, `SubscriptionParser`, `ProfileImport`), subscription sync (`SubscriptionRepository`, `SubscriptionFetcher`, `SubscriptionUpdateWorker`), or DataStore persistence (`ServerRepository`, `SubscriptionRepository`, `AppearanceRepository`). Existing unit tests must stay 100% green.
2. **100% Jetpack Compose + M3 Expressive**: Every user screen in Solace is Jetpack Compose using `androidx.compose.material3:material3:1.5.0` and `androidx.graphics:graphics-shapes`. Only AppWidget `RemoteViews` (`solace_widget.xml`, `solace_widget_wide.xml`) remain XML as required by Android `AppWidgetProvider`.
3. **Verified APIs Only**: Every `@ExperimentalMaterial3ExpressiveApi` symbol (`MaterialExpressiveTheme`, `MotionScheme`, `MaterialShapes`, `ContainedLoadingIndicator`, `LoadingIndicator`, `LinearWavyProgressIndicator`, `CircularWavyProgressIndicator`, `HorizontalFloatingToolbar`, `ShortNavigationBar`, `LargeFlexibleTopAppBar`, `MediumFlexibleTopAppBar`, `SearchBar`, `FloatingActionButtonMenu`, `ToggleFloatingActionButton`, `ButtonGroup`, `SplitButtonLayout`, `Slider`, etc.) must be verified against the compiled `material3` and `graphics-shapes` artifacts in the Gradle classpath.

## Strict Visual Rules & Anti-Patterns
- **Containment over borders**: Use tonal surface hierarchy (`surfaceContainerLowest` through `surfaceContainerHighest`) and segmented rounded list groups (`20.dp` outer corners, `4.dp` inner corners, `4.dp` gaps).
- **NO decorative borders**: NEVER use decorative `1.dp` borders around cards (`BorderStroke(1.dp, ...)` or `.border(...)` on cards).
- **NO nested cards**: NEVER nest cards inside cards; use tonal sections or segmented items.
- **Optional frosted glass**: Use one Haze source for the wallpaper and one for the scrolling body. Only floating bars, top overlays, sheets and dialogs use live blur. With both glass and custom wallpaper active, tonal cards may use translucent `surfaceContainerLow` fills. Use opaque fills when blur is unavailable and on screens without custom wallpaper.
- **Theme Modes**:
  1. **System / Dynamic Monet** (`dynamicDarkColorScheme` / `dynamicLightColorScheme` on Android 12+)
  2. **Curated Static M3E Fallback Palette** (Light & Dark)
  3. **Pure OLED Black** dark mode (`Color.Black` background/surface with stepped dark neutral `surfaceContainer*` tokens: `#000000` -> `#0A0A0C` -> `#121215` -> `#1A1A1E` -> `#222228` -> `#2C2C33` so card boundaries remain crisp on OLED screens)
- **Typography**: Configure **Google Sans Flex** (primary, via optional `res/font/google_sans_flex*.ttf` if present) with **Inter** (`R.font.inter_variable`) fallback, using variable font axes (`wght`, `opsz`) across the full **30-style M3E typography scale** (15 standard + 15 `*Emphasized` tokens).
- **Motion Physics**:
  - Use `MotionScheme.expressive()` as default in `MaterialExpressiveTheme` for hero interactions, connect state morphing, FAB menu, and expressive transitions.
  - Use `MotionScheme.standard()` (or `effects` / standard spatial specs) for utilitarian lists, switches, and settings controls.
  - Separate `spatial` specs (position, size, shape — with bounce) from `effects` specs (color, alpha — zero bounce / `DampingRatioNoBouncy`).
  - Animate `alpha`, `scaleX`, `scaleY`, `translation` inside `Modifier.graphicsLayer { ... }`.
- **UI States**: Every screen must handle Loading (`ContainedLoadingIndicator` / `Wavy` indicator), Empty (expressive shape/icon + clear CTA), Error (actionable retry), and interactive states.
- **Edge-to-Edge & Predictive Back**: Full `enableEdgeToEdge()`, proper `WindowInsets` (`statusBarsPadding`, `navigationBarsPadding`, `imePadding`, `safeDrawing`), and `BackHandler` / predictive back navigation across sub-screens and sheets.
