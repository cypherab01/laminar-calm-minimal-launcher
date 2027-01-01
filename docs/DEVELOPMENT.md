# Laminar — Development notes

What the app does and why: [SPEC.md](./SPEC.md). How it looks and moves: [DESIGN.md](./DESIGN.md). What changed when: [CHANGELOG.md](./CHANGELOG.md).

## Build & run
```sh
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug           # with a device/emulator attached
./gradlew :app:installDebug -PidSuffix=.dev   # debug copy next to the Play build (debug can't replace a Play-signed install)
./gradlew :app:testDebugUnitTest      # JVM unit tests (NepaliDate, Format incl. glance captions, search rank + fuzzy, backgrounds)
./gradlew :app:lintDebug              # expected: no errors; one intentional StaticFieldLeak warning
./gradlew :app:assembleRelease        # signed release APK (needs keystore.properties, see RELEASE.md)
./gradlew :app:bundleRelease          # Play Store bundle (.aab)
python3 design/icon/generate_icon.py  # regenerate the icon drawables + design/ SVG/PNG exports
```
Releasing (signing key, Play checklist, giving it to friends): [RELEASE.md](./RELEASE.md). Play "What's new" text: [PLAY_RELEASE_NOTES.md](./PLAY_RELEASE_NOTES.md). Privacy policy: [PRIVACY.md](./PRIVACY.md).
After installing, press Home and pick **Laminar**. On first launch the setup guide walks through permissions.

Stack: AGP 9.5 (built-in Kotlin 2.2.10), Jetpack Compose 1.10, Material3 1.4, minSdk 26, targetSdk 37.
Versions live in `gradle/libs.versions.toml`.

## Architecture in one paragraph
`MainActivity` (the HOME activity) hosts `LauncherRoot`, which stacks: `HomeScreen` (glance cards, Today, media,
pinned home apps, rows) → `SearchOverlay` → `SettingsScreen` → `CodeGateScreen` → `OnboardingScreen`, plus dialogs.
Which overlay is open is a single `Overlay` enum in `LauncherViewModel`; Back/Home close it. The ViewModel owns all
repositories and exposes `StateFlow`s; the UI is stateless apart from transient picker/dialog state.
`MainActivity.setWallpaperBlur` animates window background blur whenever an overlay is open.

## Code layout (`app/src/main/java/com/cypherab01/laminar/`)
| Path | What |
|---|---|
| `MainActivity.kt` | HOME activity, `LauncherRoot` overlay stack, dialogs, permission launchers, wallpaper blur |
| `LauncherViewModel.kt` | Single ViewModel: repositories, StateFlows (`apps` = all, `visibleApps` = without hidden, `azRows` (built on `Dispatchers.Default`), `usageByPackage`, `deviceStatus`, `settings`, …), `Overlay` (NONE/SEARCH/SETTINGS), launch/gate logic, home-app + glance setters |
| `data/Models.kt` | `AppKey`, `AppEntry`, `Slot` (app/action), `Zone`, `placeItem`/`placeInCell`/`listToCells`, `QuickAction`, `HomeWidget`, `CalendarSystem` (AD/BS), `BackgroundStyle` (presets) + `Background` (`Preset`/`Generated(index)`, ids `gen:<n>`, `PRESETS`, `daily(epochDay, attempt)`), `BackgroundFilter` (categories; ids are saved), `GENERATED_COUNT`, `MAX_RECENT_BACKGROUNDS`, `GlanceCard`, `LauncherSettings`, `GLANCE_COUNT`, `MAX_HOME_ROWS`/`MAX_DOCK`, `DEFAULT_HOME_COLUMNS`/`HOME_COLUMN_CHOICES` + `reflowCells` (cell numbers depend on the column count), `TODAY_ROWS`, `AzRow` + `buildAzRows`/`azLetter` |
| `data/Prefs.kt` | SharedPreferences store: hidden widgets, gated apps, `hidden_apps` (encoded `AppKey` set; `setHiddenApps` also clears them from home/dock), clock, onboarded, glance cards, home grid + dock (`home_cells` = `cell@slot|…`, `dock_items` = `|`-joined `Slot`s; migrates older keys), Today rows, `calendar` (`CalendarSystem` id, default AD), `show_labels` (default true), `google_search_bar` (default false), `background` (`Background.id`; every write goes through `putBackground`, which also pushes it to `recent_backgrounds`, `|`-joined ids, max 20), `daily_background` + `daily_background_day` + `daily_background_filter` (`applyDailyBackground`; the pick is passed in by the ViewModel), `set_as_wallpaper` + `wallpaper_applied` (`id|dark` last written), `home_columns` (4–7, default 4; changing it re-numbers `home_cells` via `reflowCells`), weather cache (incl. high/low) |
| `data/AppRepository.kt` | `LauncherApps` app list across profiles (icons pre-rendered to bitmaps), launch, default dock |
| `data/UsageRepository.kt` | Screen time, longest break, per-app minutes from `UsageEvents`. The maths is the pure `UsageCalculator.summarize` (unit-tested in `UsageCalculatorTest`): per-activity RESUMED→PAUSED/STOPPED intervals, 6h look-back clipped to midnight, screen off / keyguard / shutdown close open intervals; unlocks = KEYGUARD_HIDDEN since midnight (screen-ons without a lock screen) |
| `data/CalendarRepository.kt` | Events from 6 days back to 32 ahead in one query (`upcoming`), via `CalendarContract.Instances`; `insert` opens the calendar's new-event page |
| `data/Agenda.kt` | `AgendaView`; events into days, week start, month end, busy days; pure, tested |
| `ui/home/TodayCard.kt` | Today card (moved out of `HomeScreen.kt`): view tabs, week strip, event list |
| `data/NewEvent.kt` | Event from the Today card; `beginMs` picks an all-day instant that is the right date in UTC and locally; pure, tested |
| `util/MonthPage.kt` | One AD or BS month for the date picker, days as `LocalDate`; pure, tested |
| `ui/home/NewEventDialog.kt` | New event form (title, AD/BS month grid, all day / time); `CalendarRepository.insert` hands it to the calendar app |
| `data/AppLimit.kt` | Daily open limit: `on(day)`, `pendingOn`, `change` (strict rules), encode/decode; pure, tested |
| `data/AppPredictor.kt` | `AppOpen`, `rank(opens, now, zone)` for the Suggested row; pure, tested |
| `system/Tiles.kt` | Quick Settings tiles (`AutoBrightnessTile`, `LockTile`), `LaminarTile.requestAdd`, `AddedTiles` (remembered from tile callbacks, prefs file `tiles`; Android can't be asked), `TileRequests` (Lock tile → disclosure on next resume) |
| `system/GoogleWidget.kt` | `AppWidgetHost` for one widget, Google's search bar: `begin` (bind or ask) → `finish`, `info`, `createView`, `setSize`, `start`/`stop`. Id kept in `google_widget_id` (0 = plain bar). Listens only between onStart/onStop while in use (`vm.onScreen`) |
| `system/GoogleSearch.kt` | Google app package, `isAvailable` (installed and enabled), `open` (search field → global search → app); needs the `<package>` entry in the manifest's `<queries>` |
| `data/WeatherRepository.kt` | Open-Meteo current weather + today's high/low at coarse location (30 min cache) |
| `system/LockAccessibilityService.kt` | Lock screen + open notifications via global actions |
| `system/MediaListenerService.kt`, `MediaRepository.kt` | Media-session access for the media card |
| `system/DeviceStatus.kt` | Battery level/charging + next alarm (`AlarmManager.nextAlarmClock`); receiver registered only between `onStart`/`onStop` |
| `system/LaunchOrigin.kt` | Last tapped icon's bounds + `makeScaleUpAnimation` options, recorded by `Modifier.dragSource` on tap and taken by `AppRepository.launch` within 600 ms (stale = plain launch) |
| `system/WallpaperSync.kt` | `WallpaperSync.apply(context, palette)`: renders a background at screen size (`renderBackground`, off main) and sets it as home + lock wallpaper. Called only by `vm.syncWallpaper` |
| `system/QuickActions.kt` | Widget-button behaviour (Wi-Fi/data panels, auto-brightness, torch, lock) |
| `ui/home/AppDrag.kt` | Drag and drop: `DragItem`/`DragSource`(Search/Placed(zone))/`DropTarget`(Place(zone, index)/Remove)/`Drop`, `AppDragState` (finger, target, per-zone `indexAt`, `homeCellCount`, `previewHome()`/`previewDock()`/`look()` for ghost + gap), `homeCellAt` / `gridIndexAt` (pure hit tests), `Modifier.dragSource`, `LauncherViewModel.applyDrop`, `DraggedIcon`, `RemoveZone` |
| `ui/home/HomeTransitions.kt` | Home content's open / return / unlock / lock motion (`HomeMotion`): one `progress` read in `graphicsLayer`. `MainActivity` posts `leave`/`hold`/`enter` (onPause decides APP vs UNLOCK by `isInteractive`, onResume enters after onStop, polls `isKeyguardLocked` while held); `Drive()` runs them **in composition**: a Compose `Animatable` started from `lifecycleScope` has no frame clock and crashes |
| `ui/home/HomeScreen.kt` | The single page: day + Nepali date header, glance cards (`glanceFor` maps a `GlanceCard` to label/value/caption), Today, media, pinned home-app grid (`LazyVerticalGrid` + `animateItem`, drop-index hit test), Today card (full width, height from `todayRows`), `HomeMiddle`, rows; recede/settle animation, midnight refresh |
| `ui/search/SearchOverlay.kt` | Swipe-up search, **always composed** and parked off-screen while closed (instant open); A–Z list on empty query, reverse-layout scrolling results (best match above the field), Enter to open, web fallback, Close/Clear label, drag source; swipe-down pull via `NestedScrollConnection` + root drag |
| `ui/search/SearchReveal.kt` | `SearchReveal` (shared 0–1 `progress`, `dragTo`/`settle`/`animateTo`, `keyboardWanted` with show/hide hysteresis), `RevealDistance`, `shouldOpenSearch` (pure release rule, unit-tested) |
| `ui/search/ImeControl.kt` | `ImeControl` (Android 11+ `WindowInsetsAnimationController`: `start`/`setFraction`/`finish`), `rememberImeControl()` (null below API 30) |
| `ui/ScrollIndicator.kt` | `Modifier.scrollIndicator(LazyListState)` (thin draw-phase scroll bar when the list overflows), `Modifier.fadingEdges(LazyListState)` (offscreen layer + `DstIn` gradient on sides with more content) |
| `ui/settings/SettingsScreen.kt` | Grouped glass settings, slot-count segmented control, row editor, widget switches; Background: `RecentBackgrounds` (LazyRow), `BackgroundGallery` (full page that replaces the list while open, own `BackHandler`, `rememberSaveable` so a recreate keeps it), `BackgroundTile` |
| `ui/setup/Permissions.kt` | `PERMISSION_STEPS` (shared by setup guide + settings), `PermissionActions` |
| `ui/setup/OnboardingScreen.kt` | First-run guide, `PillButton` |
| `ui/gate/CodeGateScreen.kt` | Code screen (pause before gated apps); still the v0.2 mustard look until restyled per DESIGN.md §9 |
| `ui/Components.kt` | `ItemIcon` (app / widget button / ghost), `Slot.label`, `dockIconSize`, `GlassSearchField`, dialogs (`GlanceCardDialog`, `AccessibilityDisclosureDialog`, …), `weatherIcon`/`weatherLabel` |
| `ui/AppSearch.kt` | Pure app search: `searchHits` (ranked `SearchHit`s, max `MAX_FUZZY` forgiving), `searchApps`, `matchApp` → `AppMatch(rank, highlight)`, `RANK_*`, `typoDistance` (OSA). Tested in `AppSearchTest` / `UtilTest` |
| `ui/Feedback.kt` | `UndoToast` (glass "Removed X · Undo" at the top, springs in, 4 s) and `UninstallDialog` (icon + Cancel / Uninstall) |
| `ui/theme/Theme.kt` | `LaminarColors` (light/dark), `Modifier.glass()` (fill + specular glow + hairline) / `glassInset()`, `LocalInsideGlass`, `Radii`, `TABULAR`, `Inter` (font family from `res/font/inter_variable.ttf`), `TabularStyle`, typography (Inter on every style), `Retro` palette (goes away with the v0.3 code-screen restyle) |
| `ui/theme/Backgrounds.kt` | `Background.palette(dark)` / `BackgroundStyle.palette(dark)` → `MeshPalette(base, blobs, accent, sheen, floor, pattern)`; preset layouts `classic` (3 blobs) / `bloom` (4); `generatedPalette(index, dark)` (seeded `Random`, HSL scheme, `toned()` caps luma per hue, `Pattern` WAVES/RINGS/DUNES, `GenTraits` per palette); `dailyBackground(epochDay, filter)` (first of the day's candidates that `fits`); browsing: `traitDistance`, `CURATED_INDICES` (baked output of `computeCuratedIndices`) → `CURATED_GENERATED`, `galleryFor(filter)`; `meshPainter(palette, size)` builds brushes + paths once and is shared by `MeshBackground` (drawWithCache) and `renderBackground` (bitmap for the wallpaper) |
| `ui/theme/Motion.kt` | Spring tokens `press/snappy/smooth/gentle/bouncy`, `Modifier.pressable()` (spring press scale, no ripple, long-press haptic) |
| `util/NepaliDate.kt`, `util/Format.kt` | BS date conversion (`fromGregorian`, `monthLatin`); `Format.dateParts(date, bs)` → weekday/day/month/year for the home header (BS falls back to AD out of range); durations/times, `clockShort`, `alarmCaption`, `zoneDifference` |

## Outside `app/src/main/java`
| Path | What |
|---|---|
| `design/store/play-listing.md` | Play listing text **and** every other Play Console answer (Data safety, declarations, release fields). Update with any change to what leaves the phone. Also holds the ASO/keyword reasoning and how to retake screenshots |
| `design/store/captures/<ver>/`, `design/store/screenshots/<ver>/` | Raw 1080×2400 phone captures and the Play images built from them by `make_screenshots.py` (captions in its `SHOTS`) |
| `README.md`, `LICENSE` | Public repo front page (screenshots, build, docs) and the GPL-3.0 license |
| `design/` | Icon + Play Store graphics sources (SVG/PNG) and `design/icon/generate_icon.py`, the single source of truth for the icon. See `design/README.md` |
| `app/src/main/res/drawable/ic_launcher_{background,foreground,monochrome}.xml` | Adaptive icon layers, **generated**: edit the script, not these. No density bitmaps (minSdk 26 always uses `mipmap-anydpi`) |
| `app/src/main/res/font/inter_variable.ttf` | Inter (OFL, licence in `docs/licenses/`) |
| `app/src/main/res/xml/accessibility_service.xml` | No event types, no window content: the service only calls `performGlobalAction` |
| `keystore.properties` (git-ignored) | Release signing; read by `app/build.gradle.kts` (missing → unsigned release) |

## Conventions
- **No stacked translucency**: only one translucent layer may be over the home page; `HomeScreen` fades its widgets out
  when `overlay != NONE`. Inside a glass container, provide `LocalInsideGlass = true` and use `glassInset` for nested controls.
- **New background**: `BackgroundStyle` entry (id never changes) → branch in `basePalette` with dark + light `MeshPalette` and an accent. The accent replaces `LaminarColors.accent` in `MainActivity`; the picker lists it automatically (5 per row). Adding a preset shifts the picker index of generated ones but not their ids (`gen:<n>`).
- **Generated backgrounds**: `generatedPalette` must stay deterministic for a given index (saved ids and the daily pick depend on it). Changing the recipe changes every generated background, so treat it like a visual release note. `BackgroundTest` checks ids, daily stability, luma bounds, light/dark sharing traits, and that `CURATED_INDICES` still equals `computeCuratedIndices()`: if you change the recipe or `traitDistance`, paste the new output (the walk takes ~13,000 palettes, too slow to run on the phone). Patterns stay faint (alpha ≤ ~0.14 for lines) so home text stays legible.
- **Wallpaper sync**: only through `vm.syncWallpaper(dark)` (a `LaunchedEffect` in `LauncherRoot` keyed on background, the switch and dark). It debounces and skips when `wallpaper_applied` already matches, which also stops a loop when Android recreates the activity after the system colours change.
- **Backgrounds**: built-in styles clear `FLAG_SHOW_WALLPAPER` (`MainActivity.setShowWallpaper`) and draw `MeshBackground`;
  wallpaper blur is only applied for `BackgroundStyle.SYSTEM`.
- **Glass**: use `Modifier.glass(colors, shape)` for any surface over the background; text colours from `LocalLaminarColors`
  (`content` / `muted` / `faint`), "on" states use `selected` / `onSelected`. Dialogs use Material surfaces.
- **Font**: Inter comes from the theme typography (`LocalTextStyle`). Any explicit `style = TextStyle(…)` or `BasicTextField`
  `textStyle` **replaces** it, so include `fontFamily = Inter` (or use `TabularStyle` / `wallpaperText()`). Licence: `docs/licenses/Inter-OFL.txt`
  (keep it if the font ships).
- **New setting**: add to `LauncherSettings` + `Prefs` (read/write) + a row in `SettingsScreen`.
- **New widget button**: `QuickAction` entry (with a `short` label for the grid) → branch in `QuickActions.run` → icon in `Components.kt` (`QuickAction.icon`); Settings lists it automatically.
- **New glance card**: `GlanceCard` entry → branch in `glanceFor` (and in `HomeScreen`'s `onClick` if it's tappable). Prefs fall back to the default for unknown ids.
- **Layout model**: `Zone.HOME` = `homeCells: Map<Int, Slot>` (cell numbers **from the bottom**: `homeCell(rowFromBottom, col)`,
  4 × `MAX_HOME_ROWS`); `Zone.DOCK` = ordered `List<Slot>` (≤ `MAX_DOCK`). No `Slot.Empty` stored. Change layouts only through
  `Prefs.place/remove/add` (pure cores: `placeInCell`, `nearestFreeCell`, `placeItem`). Older keys are read once for migration (`listToCells`).
- **Drag and drop**: one `AppDragState` lives in `LauncherRoot`; anything draggable uses `Modifier.dragSource`; each drop zone
  registers `drag.indexAt[zone]` (`homeCellAt` / `gridIndexAt`) and renders `drag.previewHome/previewDock` with `drag.look(zone, slot)`
  (Ghost/Gap); new drop rules go in `applyDrop`. `dragSource` (it consumes the
  down so home's tap/long-press don't fire, but leaves moves alone until the long-press so lists scroll and home swipes work).
  The finger position is only read in `graphicsLayer`; the drop index comes from grid geometry, not item positions.
- **Free space**: `HomeMiddle` (multi-content `Layout`) splits the space between Today, media and the grid; the grid's minimum is
  `MinCellHeight × rows needed by the highest placed cell`, and Today is measured with what's left (its events area clamps to
  `constraints.maxHeight`). Never let a widget push placed apps out of view.
- **Search reveal**: one `SearchReveal` lives in `LauncherRoot`. Gestures call `dragTo` (snap, finger-driven) and `settle` (release);
  if the outcome changes the overlay they also call `vm.openSearch`/`closeOverlay`.
  Home's alpha/scale multiply in `1 - progress` (ignored while an app is dragged out of search), and its `graphicsLayer.renderEffect`
  is a `BlurEffect` of `HomeBlur × progress` (API 31+, null at 0 so idle home has no effect). `MainActivity` sets the window
  wallpaper blur to `max(other-overlay tween, progress × BLUR_RADIUS_PX)` via `snapshotFlow`.
  `settle` runs the spring itself and only *notifies* the overlay; `animateTo` (non-gesture open/close) is a no-op when `target` already matches.
  Keyboard: while `reveal.moving` (finger or settle spring), `ImeControl` drives the IME to `progress` (the field has
  `showKeyboardOnFocus = false`, so focusing doesn't pop it up); at rest `finish(keyboardWanted)`. If control isn't granted or below API 30,
  it falls back to plain show/hide from `keyboardWanted`. Guard every `ImeControl` call with an inline `SDK_INT >= R` check (lint NewApi).
- **Laminar Settings entry**: `AppRepository` keeps Laminar's own launcher activity (main profile) as an `AppEntry` with `isSettings = true`
  and label `SETTINGS_LABEL`, appended after the sorted list; `buildAzRows` puts it last after `AzRow.Divider`; `vm.launch` opens Settings
  for it; drag targets offer it only Remove; the code-gate picker leaves it out.
- **Choosing apps at once**: `ui/AppPicker.kt` (`AppPickerDialog` + `HomeAppsPicker` / `DockAppsPicker` / `CodeGatePicker` / `HiddenAppsPicker`,
  `homeAppCapacity`). Applying is pure: `applyHomeSelection` → `reselectCells` (tested in `SelectionTest`), `applyDockSelection`.
  Used by Settings → Home and the setup guide's **Your apps** step (`AppsStep` in `OnboardingScreen.kt`).
- **Hidden apps**: anything that lists apps for the user to browse or place takes `vm.visibleApps`, never `vm.apps`. `apps` stays complete
  for resolving slots (`appsByKey`), the code-gate picker and Settings → Hidden apps.
  Lock: `vm.hiddenUnlocked` (in memory only; cleared by `lockHidden()` when the overlay isn't SETTINGS and in `MainActivity.onStop`),
  set only after `confirmOwnerIntent()` (`KeyguardManager.createConfirmDeviceCredentialIntent`, launched for a result) returns OK, or when
  the phone has no screen lock. `SettingsScreen` must not name a hidden app while it's false (see `secretGated`).
- **Defaults by role**: `AppRepository.defaultDock` / `defaultHomeApps` / `defaultHome` resolve each slot to the phone's default
  handler for an intent (or a package fallback list). The VM writes the default home only on a fresh install
  (`!homeInitialized && !onboarded`).
- **Drag targets**: `DropTarget.Remove / AppInfo / Uninstall`, chosen per drag by `AppDragState.actions`; `DragActions` draws the
  pills and registers `actionZones`; `applyDrop` runs them. Remove → `vm.removeWithUndo` (remembers zone + cell/index in `RemovedItem`;
  `undoRemove` → `Prefs.restore`); Uninstall → `vm.uninstall` (Android confirms). `dragSource` has no menu callback any more.
- **Search matching**: change ranking only in `ui/AppSearch.kt` and add a case to `AppSearchTest`. Forgiving kinds must stay after every
  exact match and capped, and must return highlight indices when they can (the bold letters are what keeps them from looking random).
- **Opening apps**: always through `vm.launch` (daily limit, then code screen, then `launchNow`, which also counts the open). `vm.opensToday` = the higher of
  Android's count (`UsageCalculator.opens`) and Laminar's own (`own_opens`, for phones without usage access).
- **Home task only**: `MainActivity.leaveStrayTask` moves a launch from the app icon into the home task (ordinary tasks show in recents while in front,
  even with `excludeFromRecents`). Don't open `MainActivity` by component; use MAIN + HOME with the package set.
- **Network**: weather is the only request Laminar makes. Any new network call must be opt-in
  and added to `PRIVACY.md` + the Play Data safety form.
- **Search stays composed**: never wrap it in `AnimatedVisibility`; it parks off-screen via `layout {}` so opening is just focus + keyboard.
- **Tappable things**: use `Modifier.pressable(onLongClick) { … }` (spring press, no ripple), placed before `glass()` so the whole surface scales.
- **New home widget**: `HomeWidget` entry (gets a Settings switch for free) → render it in `HomeScreen` behind `settings.shows(...)`.
- **Opening system screens**: special-access pages (usage, notifications, accessibility…) open with plain `startActivity`, but the
  **home role dialog must use `rememberLauncherForActivityResult(StartActivityForResult)`** (it's closed instantly otherwise). A non-OK
  result within `HOME_DIALOG_AUTO_DENY_MS` means Android auto-denied it → open `homeSettingsIntent()`.
- **New permission**: add a `PermissionStep` to `PERMISSION_STEPS` and its field to `PermissionStatus`; the setup guide and Settings pick it up.
- **Accessibility settings (Play policy)**: never open `ACTION_ACCESSIBILITY_SETTINGS` without the prominent disclosure first.
  `PermissionActions.accessibility` shows `AccessibilityDisclosureDialog` (vm `accessibilityDisclosure`); only the dialog's Agree and the
  setup-guide card (`PermissionStep.consented`) call `accessibilitySettings`. `QuickActions.lock()` calls its `onNeedAccessibility`
  callback instead of opening settings. The text is `ACCESSIBILITY_DISCLOSURE` in `ui/setup/Permissions.kt`; keep PRIVACY.md and the
  Play declaration in sync.
- **Performance**: no work in composition that scales with app count (build it in the ViewModel, off main);
  animate via `graphicsLayer`/`offset {}` lambdas so drags don't recompose; keep icons as pre-rendered `ImageBitmap`s.
- **Design & motion** (v0.3): follow [DESIGN.md](./DESIGN.md). Springs from the `Motion` tokens, never ad-hoc `tween`s;
  one `Animatable` progress per overlay with everything derived from it; animate only `graphicsLayer` during gestures;
  no infinite animations on home; respect Remove animations. Glass via the `thin/regular/thick` materials only.
- Commits: author is the user only, no AI co-author trailers.

## Verification status
- **Today / Week / Month on the Today card, new popup look (2027-01-01)**: compiles, 84 unit tests and lint pass. Seen on the Pixel 6a: the card's
  header and the popup in BS (all day and timed). The owner then tried it and
  reported it works. Not confirmed one by one: layout of the week strip at 3 rows and on a narrow phone, swipe up from the card still opening search, dots and day taps, BS numbers,
  each week start, the popup with the keyboard up.
- **New event from the Today card (2027-01-01)**: compiles, unit tests (every BS month 2070–2090, all-day dates across time zones) and lint pass.
  The owner reported it works on the Pixel 6a.
  Not confirmed one by one: a BS day arriving as the right AD day in Google Calendar (all day and timed),
  the saved event on the card after going home, the keyboard over the form on a small screen.
- **Tick for tiles already in Quick Settings (2027-01-01)**: compiles, unit tests and lint pass. On the Pixel 6a, both tiles, added
  before this was tracked, were recorded as added soon after the panel was opened.
  The owner confirmed it works.
  Not confirmed separately: adding a tile from Settings, and Add coming back after removing one.
- **Tiles, limits, suggestions, opens, media / recents / press fixes (2027-01-01)**: compiles, 75 unit tests (limits, predictor, open counting) and lint
  pass (0 errors). The owner tried the `.dev` copy on their Pixel 6a and reported it works. Not confirmed one by one: both tiles (add, tap, with and without their permission), no press while scrolling but a
  dip on tap, music card 2 min after a pause and at once after stop, a limit being reached (set 1), counts against Digital Wellbeing, the Suggested row,
  and that Laminar opened from its icon no longer shows in recents (the cause was worked out from Android's rules, not reproduced).
- **Daily background from one category (2027-01-01)**: compiles, 67 unit tests (a year of picks per category stays in it, never repeats the day
  before, and All picks the same as before) and lint pass (0 errors). On the owner's Pixel 6a in the same `.dev` copy they approved;
  not confirmed separately: the Pick from chips, and the switch at midnight.
- **Search bar style: Google's widget (2027-01-01)**: compiles, 65 unit tests and lint pass (0 errors). The owner tried the
  `.dev` copy on their Pixel 6a and reported it works. Not confirmed one by one, and the release (R8) build is untried:
  the allow-widgets question (Allow and decline), the widget's height and padding, which buttons it shows, each button opening, swiping up
  from it, a restart keeping it, switching back to Plain.
- **Google search bar, web search removed (2027-01-01)**: compiles, 65 unit tests and lint pass (0 errors). On the owner's Pixel 6a the Google app
  resolves both `…GOOGLE_SEARCH` and `GLOBAL_SEARCH`. The owner tried the `.dev` copy on
  that phone and reported it works. Not confirmed separately: dark mode and the missing-app alert (disable the Google app to try it).
- **Hidden apps (2027-01-01)**: compiles, unit tests (66) and lint pass (0 errors), also with the lock; no unit test covers hiding or the lock. The owner
  tried the `.dev` copy on their Pixel 6a (Android 17) and reported it works. Steps given to them covered: hide an app that's on home and in the dock (gone from both, the A–Z list and search), open it from Settings → Hidden
  apps (also a code-gated one), Unhide (back in search), and that hidden apps survive a restart.
  Lock: fingerprint and PIN both unlock, Cancel stays locked, the section stays open after the prompt closes (the prompt may stop
  Laminar first), and it locks again after closing Settings, pressing Home and screen off; a phone with no screen lock opens it directly.
- **1.2.0 release build (2026-12-17)**: signed R8 release tried as a side-by-side `.rtest` copy on the owner's Pixel (dark mode):
  setup skip, home, Settings, All backgrounds, Patterned chip, picking `No. 9`, Back, Recent updating. No crashes (`logcat -b crash`
  empty). Gallery page also checked in the debug build. APK 1.9 MB.
- **Background picker v2: Recent + gallery + chips (2026-12-17)**: compiles, 66 unit tests and lint pass. On the owner's Pixel
  (dark mode, `.dev` copy): Recent row and the All backgrounds row render; Recent grew as backgrounds changed. With wallpaper sync on
  (the owner turned it on), the system colours followed the background. **Not looked at**: whether the gallery stays open across the recreate that a wallpaper
  recolour causes (now `rememberSaveable`).
- **Endless backgrounds, daily background, wallpaper sync, off-switch contrast (2026-12-17)**: compiles, unit tests (63) and lint
  pass (no errors). On the owner's Pixel (`.dev` debug copy, light mode): off switches now clearly visible; picker grid scrolls
  inside Settings (flinging to `No. 70000`+ stayed smooth); picking `No. 15` (rings) and `No. 3` (dunes) looked calm on home;
  Change every day switched to today's pick and scrolled the grid to it. **Not tried**: dark mode, the midnight switch, and
  **Also set as phone wallpaper** (not turned on, so the owner's real wallpaper wasn't replaced): check that it sets home + lock,
  that Material You colours follow, and that it doesn't loop when the activity is recreated.
- **Open source + Play listing (2026-12-17)**: `LICENSE` (GPL-3.0, from `/usr/share/common-licenses/GPL-3`), root `README.md`,
  Settings → About → Source code (`SOURCE_URL`, `LocalUriHandler`). Compiles, tests + lint pass. Tapping the About row on the
  owner's Pixel opened the repository in the default browser. Listing counts checked with `len()` (title 30/30, short 80/80, full under 4000). Play screenshots built from
  captures on the owner's Pixel and looked at.
- **Other calendar in the date header (2026-12-17)**: compiles, tests pass, lint 0 errors. On the owner's Pixel (`.dev` copy)
  checked by screenshot: AD (`17 December 2026` + `2 Poush 2083 BS`), BS (`2 Poush 2083` + `17 December 2026`), switch off
  (`2 Poush 2083 BS`). Not tried: dark mode, a narrow phone (long month ellipsizing the small date).
- **Home motion + open-from-icon (2026-12-17)**: compiles, tests pass, lint 0 errors. On the owner's **Pixel (Android 17)** with a
  `.dev` copy temporarily made default home (then the Play build restored as home): opening Calculator from home → home content
  shrinks + fades as the app comes in, pressing Home → app slides out and home grows back, no crash (recorded, frame by frame). The
  scale-up launch options **are sent** (`animType=2`) **but Android 17's shell ignores them** (no `opt=` on the transition, also with
  clip reveal and with plain `startActivity`): the app slides in from the right as before. **Not tried**: unlock-to-home rise (phone
  has a PIN), double-tap lock sink (accessibility not enabled on the `.dev` copy), Android ≤ 16 / other OEMs (may honour scale-up),
  launching from the dock and search.
- **Today card "With events" mode (2026-12-17)**: compiles, unit tests pass. **Not tried on a device**: switching modes, the card
  appearing/disappearing as events start/end, no calendar permission, the fade/expand with the media card showing.
- **1.1.0 release build (2026-12-14)**: tests + lint (0 errors) pass; signed `app-release.apk` (~1.9 MB) + `app-release.aab`,
  versionCode 110, upload-key cert SHA-256 F0:B3:…:98:47 (matches RELEASE.md). Side-by-side `.rtest` R8 copy installed on the
  owner's Pixel and launched with `am start`: process stayed up, `logcat -b crash` empty. The phone screen was off (dozing), so
  **the release UI was not looked at**: open it once on the phone (home, search, Settings → Background) before rolling out wide.
- **1.1.0: backgrounds, liquid glass, undo/uninstall dialog, fuzzy search, web suggestions (2026-12-14)**: compiles, 57 unit
  tests pass (new `AppSearchTest`), lint 0 errors. Installed (debug, over existing data) on the owner's **Pixel**: home renders in
  light Aurora with the new glass edges; search `whtsap` → WhatsApp (pre-selected, matched letters bold), `yuotube` → YouTube.
  **Not tried**: the new backgrounds and the picker's 5-per-row layout, dark mode, dropping on Remove (toast + Undo, also after the
  cell was taken), the Uninstall dialog, web suggestions on (Settings → Search) incl. offline / slow network, a fresh install.
- **Swipe-up keyboard (2026-12-14)**: measured on the owner's Pixel with timing logs (since removed). Before: control granted
  80–160 ms after the request, keyboard snapped to 75–99 % in one frame. After: still granted (6/6 quick swipes), keyboard rises
  over ~7 frames (screen recording, frame by frame). Tried and rejected: keeping the search field focused while closed (Compose
  re-requests the keyboard whenever the connection restarts, so it popped up over home on launch). Not tried: a cold keyboard
  app (the 150 ms fallback path), Android 10 and older (plain show/hide, unchanged).
- **Media card tap (2026-12-14)**: on the owner's Pixel, tapping the card with a paused Morphe YouTube session opened its player;
  logcat shows the start allowed (`BAL_ALLOW_VISIBLE_WINDOW [realCaller]`). Not tried with Spotify / YT Music / a session with no activity.
- **1.1.0: app pickers, drag targets, role defaults (2026-12-14)**: compiles, unit tests pass (new `SelectionTest`). On the
  owner's **Pixel** (debug build over existing data): dragging a home app shows Remove + App info with the date faded; dragging
  Brave from search shows App info + Uninstall; Settings → Home apps picker opens with the 10 home apps ticked, `10 / 10`;
  setup guide → Your apps step shows the home and dock strips. **Not tried**: actually dropping on App info / Uninstall / Remove,
  the dock and code-gate pickers' Done, a **fresh install** default layout (needs clearing app data), and phones without some roles.
- **1.1.0: screen time accuracy + glance label fit (2026-12-14)**: compiles, unit tests pass (new `UsageCalculatorTest`).
  **Not tried on a device** (no phone attached): compare the Screen time card with Digital Wellbeing over a day (expect a few
  minutes' difference at most), check "SCREEN TIME" / "KATHMANDU" labels show in full on a 4-wide home (icon drops first, then
  tighter type), and that the World clock caption is blank when the city is in the phone's zone. With location denied, tapping Weather should show
  the system prompt and the card fill in after Allow (after "don't ask again" the tap does nothing, same as calendar).
  Code gate from search (type + Enter, and tap): keyboard must be down on the pause screen; Not now lands on home.
  Unlocks card: compare with Digital Wellbeing's unlock count, and check it on a phone with no lock screen (counts screen-ons).
- **1.0.2 package visibility (2026-12-09)**: `QUERY_ALL_PACKAGES` replaced by a `<queries>` `MAIN`/`LAUNCHER` intent. Tests pass,
  signed release APK + AAB (1.0.2 / code 102); installed over 1.0.1 on the Pixel 6a (permission gone per `dumpsys package`).
  `dumpsys package queries`: Laminar sees every launchable package (Play Store, Settings and SIM Toolkit are force-queryable).
  UI check on the phone: the A–Z list has every app (checked by scrolling + searching Daraz, Messenger, realme Link), search →
  Enter launched WhatsApp, no crashes. SIM Toolkit never appears because `LauncherApps` leaves it out on this phone, which is
  unrelated to the change (it's visible to Laminar). Not re-tested on a fresh install: the default dock (its dialer, messages,
  contacts, browser and camera apps are all in the visible set) and the media card's "open app".
- **1.0.1 accessibility disclosure (2026-12-09)**: unit tests pass; signed release APK + AAB (1.0.1 / code 101). On a **Pixel 6a**,
  after a clean uninstall + install of the release APK: setup guide → accessibility card shows the full disclosure → Agree opens
  Accessibility settings → enabling works; with the service off, double-tap, the Lock button and Settings → Permissions → Accessibility
  each show the disclosure dialog, Not now opens nothing; double-tap locks once enabled. Screen recordings and screenshots were made
  for the Play review video (not stored in the repo).
- **1.0.0 release candidate (2026-12-09)**: 37 unit tests pass, lint 0 errors (20 warnings). `assembleRelease` (full R8, ~1.8 MB) +
  `bundleRelease` OK. The upload key was **not on this machine** (no `keystore.properties`, no `~/keystores/laminar-upload.jks`),
  so the APK came out unsigned; a copy signed with the debug key was installed on a **Pixel 6a** (debug build uninstalled first):
  launched with **no crashes** (`logcat -b crash` empty), setup guide → Skip → home, swipe-up search + Enter, Settings via search,
  Apps per row 4 → 6 (positions kept), all rendered. Then a **new upload key** was created (see RELEASE.md) and the properly
  signed `app-release.apk` (1.0.0 / code 100, cert SHA-256 F0:B3:…:98:47) + `app-release.aab` were built; the signed APK
  installed on the Pixel 6a and launched with no crashes.
- Test build "1.1.0" (shipped in 1.0.0, not the 2026-12-14 release): compiles, 37 unit tests pass (incl. reflow + 7-column hit test). **Not tried on a device**: check Apps per row 4→7→4
  (positions kept going wider, re-packed in order going narrower), drag-and-drop into every column at 5/6/7, icon/label fit on
  a narrow phone at 7, and that an existing 4-wide layout is unchanged after updating.
  Verified on a Pixel 6a: Today ↔ media card gap now stays 12dp with media playing (screenshot), existing 4-wide layout unchanged.
- 1.0.2 (test build, folded into 1.0.0): compiles, unit tests pass. **Not tried on a device**: check that a back gesture on the plain home page does nothing
  (no close/reopen animation), that Back still closes search / app list / settings / code screen, and that an edge back swipe
  starting on an app row in the A–Z list or search results does not open the app. Also check the home grid spacing with
  App labels on (taller rows) and off (unchanged), and that every placed app still fits with labels on.
- 1.0.1: compiles, 32 unit tests pass, lint has no errors, release builds. **Not tried on a device** (phone disconnected): check the setup
  guide's first step shows the "Set Laminar as default home app" dialog, that choosing Laminar ticks the step off, that cancelling
  stays on the card, and the fallback to the settings page after declining twice.
- 1.0.0 (package `com.cypherab01.laminar`): clean build of debug + release + bundle OK after the rename; manifest components resolve to the
  new package. The renamed build was not installed on a device (the R8 run below used the old ID; nothing else changed).
- 1.0.0: compiles; signed `assembleRelease` (≈1.8 MB) + `bundleRelease` OK, `apksigner verify` passes, badging shows 1.0.0 / code 100;
  32 unit tests pass, lint has no errors. The first release build **crashed at startup** (R8 partial mode, see RELEASE.md); with
  full R8 a side-by-side release copy **launched on a Pixel 6a (Android 16)** with no crashes, rendered the setup guide in Inter,
  and bound its notification listener and accessibility service. Still to try by hand on the release build: home, search, drag and
  drop, settings, double-tap lock, media card, weather; the icon in other launchers and as a themed icon.
- v0.10.0: compiles, 32 unit tests pass (incl. `dateParts` AD/BS/fallback), lint has no errors. Not run on a device: check header alignment
  with the glance cards, the year sitting on the date's baseline, long month names (`September`, `Shrawan`) with large font sizes, AD/BS switch.
  Also in 0.10.0: Inter font + app-labels setting. Check every screen renders in Inter (search field, dialogs, settings, code screen
  keeps its serif/mono), weights look right (variable `wght` axis), tabular digits still on, and icons-only home with labels off/on.
- v0.9.2: compiles, 29 unit tests pass, lint has no errors. Not run on a device: check the Today card is full width (also for users who had
  set it to half: the old `today_wide` pref is simply ignored now), long-press on it does nothing, a fresh install shows 3 rows.
- v0.9.1: compiles, 29 unit tests pass, lint has no errors. **Not run on a device.** Check: blur builds smoothly with the swipe (60/120 fps on
  a mid-range phone), clears fully when search closes, no blur on home while dragging an app out of search, wallpaper blur with the System background.
- v0.9.0: compiles, 29 unit tests pass, lint has no errors. **Not run on a device.** Most important to check: the keyboard actually
  follows the finger on Android 11+ (control may be refused if the field's input connection isn't up yet; then it falls back to show/hide at
  rest), no keyboard flash when a short swipe falls back, swipe-down from open search lowering the keyboard, fading edges on both lists,
  Laminar Settings last in the list / in search / on home, long-press empty home does nothing.
- v0.8.0: compiles, 29 unit tests pass, lint has no errors. **Not run on a device.** Check: swipe-up follows the finger and keyboard
  appears/disappears around halfway without jank (imePadding moving the list mid-gesture), slow vs. flick release, swipe down on the A–Z
  list at top / mid-list / on results / on the field, scroll bar position on both lists (results list is reverse-layout), Close/Clear,
  swipe down on home still opens the shade, screen-time card not tappable with access, dragging an app out of search (home must show).
- v0.7.1: compiles, 25 unit tests pass, lint clean. Not run on a device: check Today at 3/5/8 with a full grid (card should shrink,
  apps stay), media card appearing, edit mode tap → width toggle animation, exits.
- v0.7.0: compiles, 25 unit tests pass, lint clean. Not run on a device: check long-press → resize mode, drag smoothness with the grid
  re-fitting, row haptics, snap, exits (tap, Back, swipe up, returning from an app), grid shrinking to 0 rows.
- v0.6.1: compiles, 25 unit tests pass. Not run on a device: check row count/height with Today at 3/5/8, with and without media, and large font sizes (labels may crowd at 78dp).
- v0.6.0: compiles, 25 unit tests pass (cell placement, swap/push, bottom-anchored hit test, migration), lint has no errors.
  **Not yet run on a device.** Check: dropping into a far empty cell, swap and push previews, rows hiding when the media card appears,
  migration from 0.5 data.
- v0.5.0: compiles, 20 unit tests pass (incl. placement + drop-index hit tests), lint has no errors, no Kotlin warnings.
  **Not yet run on a device.** Check: upgrade migration from 0.4.x data, ghost preview position on grid and dock, dock spreading
  with 1–6 items, Remove pill, widget-button switches in Settings, empty dock hint.
- v0.4.1: compiles, 15 unit tests pass, lint has no errors, no Kotlin warnings. **Not yet run on a device.** Check: drag search/home
  apps onto both rows, slot↔slot swaps across rows, slot → home, slot → Remove, the slot-grow highlight, long-press-release editor.
- v0.4.0: compiles, 15 unit tests pass, lint has no errors, no Kotlin warnings. **Not yet run on a device or emulator**. Check by hand:
  drag from search onto home (search fades, gap opens, drop lands at the right index), reorder + Remove pill, long-press-release
  opens options, A–Z list scrolls without starting drags, swipe-up opens search mid-swipe with the keyboard, Today card scroll
  vs. swipe-up, date header, screen time after midnight.
- v0.3.0: compiles, 12 unit tests pass, lint has no errors. **Not yet run on a device or emulator**. Check by hand:
  glance tiles at narrow widths (value auto-shrinks), alarm/battery updates, weather high/low after the cache expires,
  Today card tap targets, home-app grid row fitting with/without the media card, press springs, home recede/settle.
- v0.2.1: compiles, 10 unit tests pass, lint has no errors. **Not yet run on a device or emulator**, so check
  the rail wave, search keyboard focus, wallpaper blur (Android 12+), background switching and the setup guide by hand.
- v0.3 design (DESIGN.md): steps 1 (partly: motion tokens + press, no `ContinuousShape`), 2 (partly: specular glass, `tnum`) and 3 done; 4–9 open.
