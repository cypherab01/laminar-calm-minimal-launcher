# Laminar — Development notes

What the app does and why: [SPEC.md](./SPEC.md). How it looks and moves: [DESIGN.md](./DESIGN.md). What changed when: [CHANGELOG.md](./CHANGELOG.md).

## Build & run
```sh
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug           # with a device/emulator attached
./gradlew :app:testDebugUnitTest      # JVM unit tests (NepaliDate, Format, search rank, A–Z letters)
./gradlew :app:lintDebug              # expected: no errors; one intentional StaticFieldLeak warning
```
After installing, press Home and pick **Laminar**. On first launch the setup guide walks through permissions.

Stack: AGP 9.5 (built-in Kotlin 2.2.10), Jetpack Compose 1.10, Material3 1.4, minSdk 26, targetSdk 37.
Versions live in `gradle/libs.versions.toml`.

## Architecture in one paragraph
`MainActivity` (the HOME activity) hosts `LauncherRoot`, which stacks: `HomeScreen` (widgets, rows, A–Z rail and
the in-page app list) → `SearchOverlay` → `SettingsScreen` → `CodeGateScreen` → `OnboardingScreen`, plus dialogs.
Which overlay is open is a single `Overlay` enum in `LauncherViewModel`; Back/Home close it. The ViewModel owns all
repositories and exposes `StateFlow`s; the UI is stateless apart from transient picker/dialog state.
`MainActivity.setWallpaperBlur` animates window background blur whenever an overlay is open.

## Code layout (`app/src/main/java/com/cypherab01/launcher/`)
| Path | What |
|---|---|
| `MainActivity.kt` | HOME activity, `LauncherRoot` overlay stack, dialogs, permission launchers, wallpaper blur |
| `LauncherViewModel.kt` | Single ViewModel: repositories, StateFlows (`apps`, `appIndex`, `usageByPackage`, `settings`, …), `Overlay`, launch/gate logic |
| `data/Models.kt` | `AppKey`, `AppEntry`, `Slot` (app/action/empty), `QuickAction`, `HomeWidget`, `LauncherSettings`, `MAX_SLOTS`/`SLOT_COUNTS` |
| `data/Prefs.kt` | SharedPreferences store: slots (6 stored per row), counts, hidden widgets, gated apps, clock, onboarded, weather cache |
| `data/AppRepository.kt` | `LauncherApps` app list across profiles (icons pre-rendered to bitmaps), launch, default dock |
| `data/UsageRepository.kt` | Screen time, longest break, per-app minutes from `UsageEvents` |
| `data/CalendarRepository.kt` | Today's events via `CalendarContract.Instances` |
| `data/WeatherRepository.kt` | Open-Meteo current weather at coarse location (30 min cache) |
| `system/LockAccessibilityService.kt` | Lock screen + open notifications via global actions |
| `system/MediaListenerService.kt`, `MediaRepository.kt` | Media-session access for the media card |
| `system/QuickActions.kt` | Widget-button behaviour (Wi-Fi/data panels, auto-brightness, torch, lock) |
| `ui/home/HomeScreen.kt` | The single page: widgets, rows, rail placement, in-page A–Z list |
| `ui/apps/AppIndex.kt` | `AppIndex` (A–Z rows + letter starts), `AlphabetRail` (wave), `AppList` |
| `ui/search/SearchOverlay.kt` | Swipe-up search: auto-selected best match, Enter to open, web fallback, suggestions |
| `ui/settings/SettingsScreen.kt` | Grouped glass settings, slot-count segmented control, row editor, widget switches |
| `ui/setup/Permissions.kt` | `PERMISSION_STEPS` (shared by setup guide + settings), `PermissionActions` |
| `ui/setup/OnboardingScreen.kt` | First-run guide, `PillButton` |
| `ui/gate/CodeGateScreen.kt` | Code screen (pause before gated apps); still the v0.2 mustard look until restyled per DESIGN.md §9 |
| `ui/Components.kt` | `SlotView`, `GlassSearchField`, dialogs, `searchApps`/`matchRank` |
| `ui/theme/Theme.kt` | `LaminarColors` (light/dark), `Modifier.glass()` / `glassInset()`, `LocalInsideGlass`, `Radii`, typography, `Retro` palette (goes away with the v0.3 code-screen restyle) |
| `ui/theme/Backgrounds.kt` | `BackgroundStyle.palette()`, `MeshBackground` (cached radial-gradient mesh) |
| `ui/theme/Motion.kt` | *(planned v0.3)* spring tokens `press/snappy/smooth/gentle/bouncy`, `Modifier.pressScale()`, reduced-motion check |
| `util/NepaliDate.kt`, `util/Format.kt` | BS date conversion; durations/times |

## Conventions
- **No stacked translucency**: only one translucent layer may be over the home page; `HomeScreen` fades its widgets out
  when `overlay != NONE`. Inside a glass container, provide `LocalInsideGlass = true` and use `glassInset` for nested controls.
- **Backgrounds**: built-in styles clear `FLAG_SHOW_WALLPAPER` (`MainActivity.setShowWallpaper`) and draw `MeshBackground`;
  wallpaper blur is only applied for `BackgroundStyle.SYSTEM`.
- **Glass**: use `Modifier.glass(colors, shape)` for any surface over the background; text colours from `LocalLaminarColors`
  (`content` / `muted` / `faint`), "on" states use `selected` / `onSelected`. Dialogs use Material surfaces.
- **New setting**: add to `LauncherSettings` + `Prefs` (read/write) + a row in `SettingsScreen`.
- **New widget-button action**: `QuickAction` entry → branch in `QuickActions.run` → icon in `Components.kt` (`QuickAction.icon`).
- **New home widget**: `HomeWidget` entry (gets a Settings switch for free) → render it in `HomeScreen` behind `settings.shows(...)`.
- **New permission**: add a `PermissionStep` to `PERMISSION_STEPS` and its field to `PermissionStatus`; the setup guide and Settings pick it up.
- **Performance**: no work in composition that scales with app count (build it in the ViewModel, off main);
  animate via `graphicsLayer`/`offset {}` lambdas so drags don't recompose; keep icons as pre-rendered `ImageBitmap`s.
- **Design & motion** (v0.3): follow [DESIGN.md](./DESIGN.md). Springs from the `Motion` tokens, never ad-hoc `tween`s;
  one `Animatable` progress per overlay with everything derived from it; animate only `graphicsLayer` during gestures;
  no infinite animations on home; respect Remove animations. Glass via the `thin/regular/thick` materials only.
- Commits: author is the user only, no AI co-author trailers.

## Verification status
- v0.2.1: compiles, 10 unit tests pass, lint has no errors. **Not yet run on a device or emulator**, so check
  the rail wave, search keyboard focus, wallpaper blur (Android 12+), background switching and the setup guide by hand.
- v0.3 design (DESIGN.md): **docs only, nothing implemented yet.**
