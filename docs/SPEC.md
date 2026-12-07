# Laminar — Launcher Spec

Laminar is an Android home-screen launcher that fuses the minimal, list-first feel of
**Niagara Launcher** with the intentional-use ideas of **SmarterPhone: Retro Launcher**
(a "pause" before distracting apps, screen-time awareness, retro styling).

UI reference sketch: [`Untitled-2026-12-06-1747.png`](./Untitled-2026-12-06-1747.png)

---

## v1 (current) — scope

### Decisions (agreed 2026-12-07)

| Topic | Decision |
|---|---|
| UI toolkit | Jetpack Compose, single `:app` module, no DI framework |
| Visual style | Minimal home over the wallpaper; **retro accents** (bordered tiles, serif headings, mustard/brown code screen) |
| Locking (double-tap / lock tile) | **Accessibility service** (`GLOBAL_ACTION_LOCK_SCREEN`, Android 9+) — keeps biometrics working |
| Code gate | Triggers only for launches **from Laminar** (not from notifications / recents) |
| Weather | **Open-Meteo** (no API key) using the device's **last known location** (coarse) |
| Persistence | `SharedPreferences` |

### 1. Home screen (top → bottom)

1. **Header line** — `Mon Dec 7 | मङ्सिर २१` (Gregorian + Bikram Sambat date in Devanagari) on the left,
   current temperature (`10°C`) on the right. Tap date → calendar app. Tap weather → refresh.
2. **Info strip** — three bordered cells:
   - **World clock**: city + time (default *Kathmandu*, `Asia/Kathmandu`; changeable in settings).
   - **Longest break**: longest stretch today the screen was off (from `UsageEvents` screen on/off).
   - **Screen time**: total foreground app time today (excluding Laminar).
   Tap a usage cell → Digital Wellbeing / usage-access settings.
3. **Today card** — today's remaining events from all device calendars (Google Calendar syncs here)
   via `CalendarContract.Instances`: colored bar (calendar color), title, `12:30–13:30 · in 27m` / location.
   Max 4 shown. Tap event → opens it in the calendar app.
4. **Media card** — shown only while a media session is active: album art, title, artist,
   ⏮ ⏯ ⏭. Needs notification-listener access. Tap card → opens the playing app.
5. **Actions row** — 5 slots of "app-like widgets".
6. **Dock** — 5 essential apps inside a rounded, bordered container.

Any slot (actions row or dock) can hold **an app or an action**; long-press a slot to change/clear it.

**Actions available in v1**

| Action | Implementation |
|---|---|
| Lock screen | Accessibility service global action |
| Wi-Fi | Android 10+: system Wi-Fi panel (apps can't toggle Wi-Fi directly anymore); ≤9: toggles |
| Mobile data | Internet-connectivity panel (Android 10+) / data settings |
| Auto-brightness | Toggles `SCREEN_BRIGHTNESS_MODE` (needs *Modify system settings*); icon shows state |
| Flashlight | `CameraManager.setTorchMode` toggle; icon shows state |

**Gestures**
- Swipe up anywhere → app drawer.
- Swipe down → expand notification shade.
- Double-tap empty space → lock (sleep).
- Long-press empty space → Laminar settings.
- Home button while on home → closes drawer / dialogs.

### 2. App drawer (swipe up) — "same as Pixel launcher search"
- Search field at top (`Search apps`), grid of all launchable apps (incl. work profile) sorted A→Z.
- Typing filters by label (prefix matches first, then contains, then initials). Enter launches the top hit.
- Long-press an app → *Put in dock/actions slot…*, *Require code before opening* (toggle), *App info*, *Uninstall*.
- Optional setting: open keyboard automatically when the drawer opens.
- Back / swipe down at top of list → closes the drawer.

### 3. Code screen ("A short pause before the rest.")
- Apps marked *Require code* show this screen before launching (from home, dock, drawer, search).
- Retro mustard/brown styling: `THE CODE SCREEN`, serif headline, app icon + name, `Xm today` usage,
  random 4-digit code to type, 4 blanks, keypad `1–9 / CLR / 0 / ⌫`, `NOT NOW` button.
- Correct code → app launches. Wrong code → shake, new code.

### 4. Settings (long-press home)
- Set Laminar as default home app.
- Permission checklist with status + grant buttons: usage access, calendar, location,
  notification access (media), accessibility (lock), modify system settings (auto-brightness).
- World-clock city (picker of common time zones).
- Gated apps list (remove gating).
- Auto-open keyboard in drawer (toggle).

### Permissions used
`QUERY_ALL_PACKAGES`, `PACKAGE_USAGE_STATS`, `READ_CALENDAR`, `ACCESS_COARSE_LOCATION`, `INTERNET`,
`WRITE_SETTINGS`, `EXPAND_STATUS_BAR`, `CHANGE_WIFI_STATE`/`ACCESS_WIFI_STATE`,
`BIND_NOTIFICATION_LISTENER_SERVICE` (service), `BIND_ACCESSIBILITY_SERVICE` (service).

### Known v1 limitations
- Bikram Sambat conversion covers BS 2070–2090 (AD 2013-04-14 → ~2034); outside it the BS part is hidden.
- Lock via accessibility needs Android 9+ (minSdk is 8.0); on 8.x the lock action explains this.
- Code gate does not catch launches from outside Laminar.
- Weather uses last known location only (no active GPS fix); if none, shows `--`.

---

## Backlog (later versions)
- Code gate everywhere (via accessibility foreground detection), per-app daily limits.
- Hidden apps, app renaming, icon packs, folders.
- Niagara-style alphabetical list with fast-scroll letter rail as an alternate drawer mode.
- Notification dots / inline notifications on dock apps.
- More actions: Bluetooth, DND, hotspot, screenshot, camera, alarm.
- Weather details (forecast), choose units; multiple world clocks.
- Theming: fonts, accent colors, full retro mode.
- Backup/restore of settings.
