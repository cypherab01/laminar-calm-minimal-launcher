# Laminar — Development notes

See [SPEC.md](./SPEC.md) for what the launcher does and the v1 decisions.

## Build & run
```sh
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug           # with a device/emulator attached
./gradlew :app:testDebugUnitTest      # NepaliDate + Format unit tests
```
After installing, press Home and pick **Laminar** (or long-press home → Settings → *Default home app*),
then grant the permissions listed in Settings → Setup.

Stack: AGP 9.5 (built-in Kotlin 2.2.10), Jetpack Compose 1.10, Material3 1.4, minSdk 26, targetSdk 37.

## Code layout (`app/src/main/java/com/cypherab01/launcher/`)
| Path | What |
|---|---|
| `MainActivity.kt` | HOME activity; hosts `LauncherRoot` (home + drawer/settings/code-screen overlays + dialogs) |
| `LauncherViewModel.kt` | Single ViewModel: owns repositories, exposes StateFlows, launch/gate logic, permission status |
| `data/Models.kt` | `AppKey`, `AppEntry`, `Slot` (app / action / empty), `QuickAction`, `LauncherSettings` |
| `data/Prefs.kt` | SharedPreferences store (slots, gated apps, clock zone, weather cache) |
| `data/AppRepository.kt` | `LauncherApps` app list across profiles, launch, default dock |
| `data/UsageRepository.kt` | Screen time, longest break, per-app minutes from `UsageEvents` |
| `data/CalendarRepository.kt` | Today's events via `CalendarContract.Instances` |
| `data/WeatherRepository.kt` | Open-Meteo current weather at last known coarse location (30 min cache) |
| `system/LockAccessibilityService.kt` | Lock screen + open notifications via global actions |
| `system/MediaListenerService.kt` / `MediaRepository.kt` | Media-session access for the media card |
| `system/QuickActions.kt` | Actions row behaviour (Wi-Fi/data panels, auto-brightness, torch, lock) |
| `ui/home`, `ui/drawer`, `ui/gate`, `ui/settings` | Screens |
| `ui/Components.kt` | Slot view, dialogs, app search ranking |
| `ui/theme/Theme.kt` | Wallpaper-scrim colors (light/dark) + `Retro` accent palette |
| `util/NepaliDate.kt` | AD → BS (2070–2090) conversion, Devanagari digits |

## Conventions
- Persist new settings in `Prefs` and surface them through `LauncherSettings`.
- New home-row behaviour = new `QuickAction` entry + branch in `QuickActions.run` + icon in `Components.kt`.
- Anything that needs a permission gets a row in Settings → Setup and a graceful "tap to enable" state on home.

## Status
- v0.1.0 (2026-12-07): first version per SPEC v1. Compiles, unit tests pass, lint has no errors.
  **Not yet run on a device or emulator**, so UI and permission flows still need a hands-on check.
