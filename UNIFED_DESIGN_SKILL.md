# UNIFIED DESIGN, TASTE & ANTI-SLOP SKILL (MD3 EXPRESSIVE / JETPACK COMPOSE)
> Compiled from: `anthropics/frontend-design`, `Leonxlnx/taste-skill`, `nextlevelbuilder/ui-ux-pro-max`, `hardikpandya/stop-slop`, `hamen/material-3-skill` (I/O 2026 M3 Expressive), and `bergside/awesome-design-skills`.

---

## 0. Execution Workflow (Two-Pass Rule)
Before outputting any UI code, execute two internal passes:
1. **Pass 1 — Architectural & Token Plan:** Inspect existing project files (`DESIGN_SYSTEM.md`, theme tokens, motion specs, existing tests). Map every visual element to existing project tokens (`MaterialTheme.colorScheme`, `SolaceMotion`, `SolaceShapes`). Never invent parallel token systems.
2. **Pass 2 — Build & Restraint Critique ("Chanel Rule"):** Implement clean, complete production code, then mentally remove any unnecessary decorative layer, shadow, border, or redundant wrapper that adds noise without aiding comprehension.

---

## 1. Taste & Visual Restraint (`taste-skill` + `frontend-design`)
- **Surface Mode Discipline (`operate` vs `persuade`):**
  - Utility & product screens (dashboards, VPN controls, server lists, settings) run in **`operate` mode**: prioritize instant scannability, calm contrast, generous whitespace, and clear visual hierarchy over flashy marketing gimmicks.
  - Every screen carries **one focal hero moment** (e.g., the primary connection control on `Home`) and a clear primary action. Secondary controls must step back visually.
- **Atmosphere Calibration:**
  - `VISUAL_DENSITY`: Airy/balanced (`8.dp` base grid: `8.dp`, `12.dp`, `16.dp`, `20.dp`, `24.dp`, `32.dp`). Never cram cards edge-to-edge.
  - `COLOR_RESTRAINT`: Never introduce generic "AI purple/pink neon gradients", arbitrary `Color(0xFF...)` hex literals, or oversaturated accents. Derive all tints, scrims, and containers from `MaterialTheme.colorScheme` (Monet dynamic palette).
- **Wallpaper & Background Craft:**
  - Never dump raw white text over an unprotected user wallpaper, and never smother the entire wallpaper under a muddy, uniform gray fog that destroys image clarity.
  - Use **directional tonal scrims (`Brush.verticalGradient`)**: anchor top (status bar + headline) and bottom (cards + floating navigation dock) with subtle `surface` gradients while keeping the focal center crisp and transparent (`0.dp` blur on `Home`).
  - Cards over imagery use translucent tonal containers (`surfaceContainer.copy(alpha = 0.84f)`) rather than opaque bricks or fake iOS-style white-bordered glassmorphism.
- **Equal Edge Alignment:** Maintain strict horizontal alignment across screen sections (`widthIn(max = 520.dp)` / uniform horizontal padding).

---

## 2. Material Design 3 Expressive & Jetpack Compose Rules (`material-3-skill`)
- **Core MD3E Pillars:**
  - **Personal:** Respect dynamic color (`dynamicDarkColorScheme` / `dynamicLightColorScheme`) and user wallpapers.
  - **Adaptive:** Respect edge-to-edge rendering and `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`, `consumeWindowInsets()`). Never overlap system bars or floating docks.
  - **Expressive:** Pair organic morphing shapes (`MaterialShapes`) and spring physics with strict usability.
- **Spring Physics (`MotionScheme.expressive()` / `SolaceMotion`):**
  - Springs have no fixed duration and handle mid-flight interruption naturally when users tap rapidly between tabs.
  - **Spatial Springs** (`dampingRatio = 0.75f`, `stiffness = 380f` / `SolaceMotion.spatialSpring()`): Use for scale (`1.0f <-> 1.07f`), position, and shape morphing.
  - **Effects Springs** (`Spring.DampingRatioNoBouncy`, `stiffness = 800f` / `SolaceMotion.effectsSpring()`): Use for opacity (`alpha`), gradient scrims, and color transitions so values never overshoot `1.0f` or flicker.
- **Hard MD3 Bans (Never Violate):**
  1. **Never hardcode colors:** Always use `MaterialTheme.colorScheme.*` roles.
  2. **Never break tonal pairings:** Pair `surfaceContainer` with `onSurface` / `onSurfaceVariant`, `primaryContainer` with `onPrimaryContainer`, `secondaryContainer` with `onSecondaryContainer`.
  3. **Tonal elevation over drop shadows:** Communicate hierarchy via tonal surface steps (`surface` -> `surfaceContainerLow` -> `surfaceContainer` -> `surfaceContainerHigh`), not heavy `shadowElevation`.
  4. **Subtle boundaries:** Use `outlineVariant` (low alpha) for subtle hairlines; reserve `outline` for interactive field borders.
  5. **No dead libraries:** Never import `com.google.accompanist.*` or MD2 `androidx.compose.material.*` alongside `material3`.
  6. **120 FPS Graphics Layer Rule:** Apply all animated `alpha`, `scaleX`, `scaleY`, and `translation` transformations strictly inside `Modifier.graphicsLayer { ... }` to avoid layout/recomposition churn.
  7. **State Continuity:** Keep persistent background layers above navigation switching (`when (destination)`) so they animate smoothly instead of recreating on tab changes.

---

## 3. Production UI & Typography Safeguards (`ui-ux-pro-max`)
- **Typography Hygiene:**
  - Follow the project's `MaterialTheme.typography` scale (`headlineMedium`, `titleMedium`, `bodyMedium`, `labelLarge`).
  - Avoid AI typographic clichés: do not highlight single random words inside headings with different colors/italics, and avoid gratuitous `ALL CAPS` micro-labels.
  - Ensure long dynamic strings (server names, flags, protocols) handle `maxLines` and `TextOverflow.Ellipsis` gracefully without clipping or breaking row height.
- **Chips, Badges & Interactive States:**
  - Never rely on color alone to convey connection/ping status — pair color with explicit icons and live-region text (`LiveRegionMode.Polite`).
  - Interactive cards and chips must have clear touch targets, haptic feedback, and smooth state transitions.

---

## 4. UI Copywriting & Code Anti-Slop (`stop-slop`)
- **UI Copy Rules (Russian & English):**
  - Write from the user's perspective in plain, concrete verbs (`«Подключитесь к свободному интернету»`, `«Проверить пинг»`), not internal system jargon.
  - Keep vocabulary consistent across flows (action button -> status pill -> feedback message).
  - Error and empty states must state what happened and how to fix it directly — no fake apologies (`«Извините, произошла ошибка...»`), no vague filler.
  - Use sentence case; avoid unnecessary exclamation marks or em-dash bloat.
- **Code & Output Rules:**
  - Output complete, compilable Kotlin files or exact, unambiguous diffs.
  - Zero `TODO` placeholders, zero commented-out dead code, zero hallucinated imports (use exact Coil 3 `coil3.compose.AsyncImage` / `coil3.request.ImageRequest` signatures).
  - Preserve all existing function/enum signatures and default parameter values (`isHome: Boolean = true`) so existing unit tests pass untouched.

---

## 5. Pre-Delivery 10-Point Quality Gate
Before finalizing code, verify every item:
1. [ ] **Color Tokens:** Zero hardcoded hex colors; tonal pairings preserved.
2. [ ] **Clarity & Contrast:** `Home` wallpaper has `0.dp` blur (`100%` sharp) with directional vignette ensuring crisp text legibility; secondary tabs zoom subtly (`1.07f`) and dim cleanly.
3. [ ] **Typography:** Consistent scale, sentence case, proper overflow handling.
4. [ ] **Shape & Spacing:** Adheres to `8.dp` grid and `SolaceShapes`.
5. [ ] **Elevation:** Tonal containers (`surfaceContainer.copy(alpha = 0.84f)`) used instead of heavy shadows.
6. [ ] **Motion & Performance:** Uses `SolaceMotion.spatialSpring()` and `effectsSpring()` inside `Modifier.graphicsLayer { ... }`.
7. [ ] **State Continuity:** Wallpaper composable is not recreated on tab switch or image reload (`Crossfade` + `onSuccess` reveal).
8. [ ] **Insets & Layout:** Edge-to-edge safe; `FloatingNavigationDock` padding preserved.
9. [ ] **Copy & Naming:** Concise, human, active-voice Russian UI strings.
10. [ ] **Compatibility & Tests:** Existing signatures (`WallpaperEffectStrength.surfaceAlpha`) and unit tests remain 100% intact.
