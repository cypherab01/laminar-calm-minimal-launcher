# Laminar — Launcher Spec

Laminar is a calm, minimal Android home-screen launcher: one quiet page, a few front apps, everything else one gesture
away, plus gentle intentional-use tools (screen-time awareness, a short pause before chosen apps).
From v0.3 the look is **modern minimalist, iPhone-like glass with smooth spring motion**: see [`DESIGN.md`](./DESIGN.md).

- Brief: [`CLAUDE.md`](./CLAUDE.md) (in this folder) · Design language: [`DESIGN.md`](./DESIGN.md) · UI sketch: [`Untitled-2026-12-06-1747.png`](./Untitled-2026-12-06-1747.png)
- How the code is organised: [`DEVELOPMENT.md`](./DEVELOPMENT.md) · History: [`CHANGELOG.md`](./CHANGELOG.md)

---

## Decisions log

| Date | Topic | Decision |
|---|---|---|
| 2026-12-07 | UI toolkit | Jetpack Compose, single `:app` module, no DI framework, `SharedPreferences` for settings |
| 2026-12-07 | Locking | **Accessibility service** (`GLOBAL_ACTION_LOCK_SCREEN`, Android 9+), keeps biometrics working |
| 2026-12-07 | Code gate | Only for launches **from Laminar** (not notifications/recents) |
| 2026-12-07 | Weather | **Open-Meteo** (no key) at the device's last known **coarse** location |
| 2026-12-07 | Layout (v0.2) | **One page.** No separate app drawer. Swipe up = in-page search; A–Z rail = in-page app list |
| 2026-12-07 | App browsing (v0.2) | List-first model: the two bottom rows are the user's "front" apps; everything else via the A–Z rail + scrolling list |
| 2026-12-07 | Rows (v0.2) | Two rows, each **4, 5 or 6 slots** (set separately). Any slot holds an **app or an action**; slots can be relocated |
| 2026-12-07 | Visual style (v0.2) | **iOS-like glass**: translucent gradient surfaces, hairline bright edges, large radii, wallpaper blur behind overlays. The code screen keeps its retro mustard look from the sketch |
| 2026-12-07 | First run (v0.2) | Guided, one-permission-per-screen setup; skippable; re-runnable from Settings |
| 2026-12-07 | Background (v0.2.1) | Built-in **mesh-gradient backgrounds** (Aurora default, Ocean, Ember, Graphite; light + dark variants) for a consistent glass look; system wallpaper remains an option |
| 2026-12-07 | Layering (v0.2.1) | Never stack translucent layers: home widgets fade out fully under any overlay; controls nested in glass use a flat inset tint, not more glass |
| 2026-12-08 | Brief (v0.3) | Laminar stands on its own: references to other launchers removed from the docs; `docs/CLAUDE.md` rewritten as the new brief |
| 2026-12-08 | Visual style (v0.3) | **Modern minimalist + iPhone-like glass**: three glass thicknesses, continuous corners, one accent per background, type-led hierarchy, tabular numerals. Full spec in DESIGN.md |
| 2026-12-08 | Motion (v0.3) | **Spring physics everywhere**, finger-driven overlays (search, app list, settings sheet), predictive back, press feedback; only `graphicsLayer` animation during gestures |
| 2026-12-08 | Code screen (v0.3) | Old mustard/brown look dropped; restyled in glass like the rest of the app (DESIGN.md §9) |
| always | Performance | Pre-rendered icon bitmaps, A–Z index built off the main thread, rail wave drawn in the draw phase only (no recomposition per frame), no image/blur work on the home page itself |

---

## Current behaviour (v0.2)

> What ships today. The v0.3 redesign ([DESIGN.md](./DESIGN.md)) changes how this looks and moves, not what it does.

### Background
Settings → Background: **Aurora** (default), **Ocean**, **Ember**, **Graphite** are soft mesh gradients drawn by Laminar
(each has a light and a dark variant that follows the system theme). With these, the system wallpaper isn't composited at all.
**Wallpaper** uses the phone's wallpaper with a light scrim, blurred behind overlays on Android 12+.

### Layering rule
Only one translucent layer at a time: when search, the app list, settings or the setup guide is open, the home widgets fade
out completely (the A–Z rail stays while browsing apps). Controls inside a glass panel use a flat inset tint.

### Home page (single page, top → bottom)
Each widget can be switched off in Settings → Widgets.
1. **Date & weather**: `Mon Dec 7  मङ्सिर २१` on the left, weather icon + `10°` on the right.
   Tap the date to open the calendar app; tap the weather to refresh it, or to grant location if it's off.
2. **Clock & usage**: a glass strip with world clock (default Kathmandu), **Longest break** (longest screen-off stretch today)
   and **Screen time** (foreground time today, excluding Laminar). Tap usage → Digital Wellbeing, or usage-access settings.
3. **Today**: today's remaining events from every synced calendar (Google Calendar included): colour bar, title,
   `12:30–13:30 · in 27m` / location. Up to 4, then `+N more`.
4. **Media**: shown only while something is playing: art, title, artist, ⏮ ⏯ ⏭; tap opens the player.
5. *(empty space with the A–Z rail on the right edge)*
6. **Widget buttons row**: 4–6 glass circles. Defaults: Lock, Wi-Fi, Mobile data, Auto-brightness, Flashlight.
7. **Essential apps row**: 4–6 slots on a glass dock. Defaults: Phone, Messages, Contacts, Browser, Camera.

**Gestures**
| Gesture | Result |
|---|---|
| Swipe up | In-page **search** (keyboard opens immediately) |
| Touch / drag the A–Z rail | In-page **A–Z app list**, jumps to the letter under the finger, with a wave + letter bubble |
| Swipe down | Notification shade |
| Double-tap empty space | Lock (sleep) |
| Long-press empty space | Settings |
| Long-press a row slot | Change it (choose app / choose action / clear) |
| Home button / Back | Closes whatever overlay is open |

### Search (swipe up)
- Glass search field at the bottom, above the keyboard. Results sit right above it, **best match closest to the field**.
- Ranking: label prefix → word prefix → substring → initials (`gm` → Google Maps); ties go to the app **used most today**.
- The top result is **pre-selected** (highlighted, ↵ icon); **Enter opens it** without tapping. Typing `you` then Enter opens YouTube.
- No match → "Search the web for …" (Enter does that too).
- Empty query → up to 5 **most-used-today** apps as suggestions.
- Long-press a result → app options. Tap outside / Back / ✕ closes.

### A–Z app list (rail)
- Rail lives in the empty middle area on the right edge, always at least 280dp tall.
- Dragging shows letters bulging out in a **wave** with a glass **bubble** of the current letter, with haptic ticks per letter.
- The list opens in place over a scrim (wallpaper blurred), simple rows (40dp icon + large label) with letter headers.
- Tap an app to open it, long-press for options. Tap empty space or pull down past the top to close.

### App options (long-press an app anywhere)
Add to essential apps… · Add to widget row… · Require code before opening ☐ · App info · Uninstall.

### Actions available
| Action | Implementation |
|---|---|
| Lock screen | Accessibility service global action |
| Wi-Fi | Android 10+: system Wi-Fi panel (apps can't toggle Wi-Fi directly anymore); ≤9: toggles |
| Mobile data | Internet-connectivity panel (Android 10+) / data settings |
| Auto-brightness | Toggles `SCREEN_BRIGHTNESS_MODE` (needs *Modify system settings*); filled when on |
| Flashlight | `CameraManager.setTorchMode`; filled when on |

### Code screen ("A short pause before the rest.")
Pause screen before gated apps (v0.2 look is mustard/brown; v0.3 restyles it in glass, see DESIGN.md §9): app icon + name, `Xm today`, random 4-digit code, keypad
(`1–9 / CLR / 0 / ⌫`), `NOT NOW`. Correct → launches; wrong → shake + new code.

### Settings (long-press home), iOS-style grouped glass sections
- **Background**: swatches for the built-in backgrounds + Wallpaper.
- **Essential apps**: slots 4/5/6 (segmented control) + row editor (tap slot → ← Change →).
- **Widget buttons**: same controls for the top row.
- **Widgets**: switches for Date & weather, Clock & usage, Today, Media; world-clock city.
- **Permissions**: "Run setup guide" + every permission with status and Allow.
- **Code screen**: gated apps with Remove.

### First-run setup guide
Welcome → one card per missing permission (why it's needed, **Allow** / **Not now**) → "You're all set".
Granted permissions are skipped; the guide moves on by itself after you return from a system settings page.
Order: default home app, usage access, calendar, location, notification access, accessibility, modify system settings.

### Permissions used
`QUERY_ALL_PACKAGES`, `PACKAGE_USAGE_STATS`, `READ_CALENDAR`, `ACCESS_COARSE_LOCATION`, `INTERNET`,
`WRITE_SETTINGS`, `EXPAND_STATUS_BAR`, `CHANGE_WIFI_STATE`/`ACCESS_WIFI_STATE`, `REQUEST_DELETE_PACKAGES`,
notification listener (service), accessibility (service).

### Known limitations
- Bikram Sambat date covers BS 2070–2090 (AD 2013-04-14 → ~2034); outside it only the Gregorian date shows.
- Lock needs Android 9+. Wallpaper blur needs Android 12+ **and** the device allowing cross-window blur
  (it's off in battery saver); otherwise overlays use the scrim only.
- If calendar/location was denied with "don't ask again", **Allow** does nothing; the user must enable it in app info.
- Code gate doesn't catch launches from outside Laminar. Weather uses last known location only.

---

## Backlog (not started)
- Apply the selected built-in background as the phone's wallpaper/lock screen too (`WallpaperManager.setBitmap`).
- Drag-and-drop slot relocation directly on the home page (today: Settings row editor).
- Slide finger from the rail onto an app and release to open.
- Code gate everywhere (accessibility foreground detection), per-app daily limits.
- Hidden apps, app renaming, icon packs.
- Notification dots on row apps.
- More actions: Bluetooth, DND, hotspot, screenshot, alarm.
- Weather details/forecast, units; multiple world clocks.
- Backup/restore of settings.
- Live blur of the background behind home glass (RenderEffect, Android 12+), only if it holds 60/120 fps.
- Optional custom font (e.g. Inter) instead of the system sans.
