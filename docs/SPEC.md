# Laminar — Launcher Spec

Laminar is a calm, minimal Android home-screen launcher: one quiet page, a few front apps, everything else one gesture
away, plus gentle intentional-use tools (screen-time awareness, a short pause before chosen apps).
From v0.3 the look is **modern minimalist, iPhone-like glass with smooth spring motion**: see [`DESIGN.md`](./DESIGN.md).

- Brief: [`CLAUDE.md`](./CLAUDE.md) (in this folder) · Design language: [`DESIGN.md`](./DESIGN.md)
- How the code is organised: [`DEVELOPMENT.md`](./DEVELOPMENT.md) · History: [`CHANGELOG.md`](./CHANGELOG.md)

---

## Decisions log

| Date | Topic | Decision |
|---|---|---|
| 2026-12-07 | UI toolkit | Jetpack Compose, single `:app` module, no DI framework, `SharedPreferences` for settings |
| 2026-12-07 | Locking | **Accessibility service** (`GLOBAL_ACTION_LOCK_SCREEN`, Android 9+), keeps biometrics working |
| 2026-12-07 | Code gate | Only for launches **from Laminar** (not notifications/recents) |
| 2026-12-07 | Weather | **Open-Meteo** (no key) at the device's last known **coarse** location |
| 2026-12-07 | Layout (v0.2) | **One page.** No separate app drawer. Swipe up = in-page search; A–Z rail = in-page app list *(rail removed in v0.3)* |
| 2026-12-07 | App browsing (v0.2) | List-first model: the two bottom rows are the user's "front" apps; everything else via the A–Z rail + scrolling list *(superseded in v0.3)* |
| 2026-12-07 | Rows (v0.2) | Two rows, each **4, 5 or 6 slots** (set separately). Any slot holds an **app or an action**; slots can be relocated |
| 2026-12-07 | Visual style (v0.2) | **iOS-like glass**: translucent gradient surfaces, hairline bright edges, large radii, wallpaper blur behind overlays. The code screen keeps its retro mustard look from the sketch |
| 2026-12-07 | First run (v0.2) | Guided, one-permission-per-screen setup; skippable; re-runnable from Settings |
| 2026-12-07 | Background (v0.2.1) | Built-in **mesh-gradient backgrounds** (Aurora default, Ocean, Ember, Graphite; light + dark variants) for a consistent glass look; system wallpaper remains an option |
| 2026-12-07 | Layering (v0.2.1) | Never stack translucent layers: home widgets fade out fully under any overlay; controls nested in glass use a flat inset tint, not more glass |
| 2026-12-08 | Brief (v0.3) | Laminar stands on its own: references to other launchers removed from the docs; `docs/CLAUDE.md` rewritten as the new brief |
| 2026-12-08 | Visual style (v0.3) | **Modern minimalist + iPhone-like glass**: three glass thicknesses, continuous corners, one accent per background, type-led hierarchy, tabular numerals. Full spec in DESIGN.md |
| 2026-12-08 | Motion (v0.3) | **Spring physics everywhere**, finger-driven overlays (search, app list, settings sheet), predictive back, press feedback; only `graphicsLayer` animation during gestures |
| 2026-12-08 | Code screen (v0.3) | Old mustard/brown look dropped; restyled in glass like the rest of the app (DESIGN.md §9) |
| 2026-12-08 | Home top (v0.3) | **No date header**: date is in the notification shade. Top of home is **three glance cards**, each user-chosen (Weather, Screen time, Next alarm, Battery, Longest break, World clock; Unlocks added 2026-12-14); defaults Weather · Screen time · Next alarm |
| 2026-12-08 | Weather (v0.3) | Weather is **informational only, not tappable** (location is granted via setup guide / Settings). Shows today's high/low |
| 2026-12-08 | Today card (v0.3) | Keep the existing event list. **Tapping the card opens the calendar** (so events can be added), most useful when the day is empty; tapping an event opens that event |
| 2026-12-08 | App browsing (v0.3) | **A–Z rail and in-page app list removed.** Users pin apps to the home page (4-column grid above the rows); everything else via swipe-up search |
| 2026-12-08 | Date (v0.4) | AD date stays off home (it's in the shade). Home shows the **weekday + Nepali date in Latin script** (`Wednesday` / `Mangsir 07`, *superseded in v0.10: AD default, BS optional*) above the glance cards |
| 2026-12-08 | Screen time (v0.4) | Counts from **local midnight** (caption `since 12 am`, *removed in v0.8*); home refreshes it when the day rolls over |
| 2026-12-08 | Today card (v0.4) | Shows **3 / 5 / 8 events** (Settings); the rest **scroll inside the card** |
| 2026-12-08 | Home apps (v0.4) | **Pixel-style drag and drop**: long-press an app (home or search) and drag it onto home; drag a home app to reorder or onto "Remove" |
| 2026-12-08 | Search (v0.4) | Empty search shows **every app A–Z** (vertical, letter headers) instead of most-used suggestions. Search must open **instantly** with the keyboard |
| 2026-12-08 | Rows (v0.4.1) | Widget-button row and dock take part in drag and drop: drop an app on a slot to put it there; drag slots between rows, onto home, or onto Remove |
| 2026-12-08 | Layout (v0.5) | **No fixed slots anywhere.** The widget-button row is gone: widget buttons are placed on the **free home grid** like apps. The dock holds 0–6 items spread evenly. Empty space shows nothing (no "+"). Widgets will be added later from a dedicated page |
| 2026-12-08 | Drag preview (v0.5) | While dragging, show a **ghost of the icon where it will land** (Pixel-style), with the others shifted aside |
| 2026-12-08 | Home grid (v0.6) | **Positional grid like Pixel**: every cell is a real spot; items can sit in any cell with empty cells left blank (no reflow). Cells count from the bottom so layouts stay near the thumb on any screen height |
| 2026-12-08 | Home grid (v0.6.1) | Grid uses the **entire free space**: rows fit at a 78dp minimum, then stretch evenly (cap 104dp); up to 8 rows |
| 2026-12-08 | Today card (v0.7) | ~~Drag-to-resize height~~ (dropped in 0.7.1: apps shifted while dragging and got pushed out) |
| 2026-12-08 | Today card (v0.7.1) | **Height = Settings choice (3/5/8 events). Width = tap in edit mode** (long-press, then tap toggles full ↔ half) *(dropped in 0.9.2: always full width)*. **Placed apps are never pushed out**: the grid always keeps rows for every app; the Today card shrinks (events scroll) instead |
| 2026-12-08 | Search (v0.8) | **Finger-driven reveal**: swipe up moves search with the finger (no instant jump); keyboard comes up past halfway and goes again if the finger moves back down; release/flick decides. Swiping down on search pushes it away the same way |
| 2026-12-08 | Search (v0.8) | Results **scroll** (never squash the field), scroll bar when the list overflows. Trailing button reads **Close** / **Clear** instead of ✕ |
| 2026-12-08 | Screen time (v0.8) | **No caption** (counting from midnight is the norm). Screen time / Longest break are **not tappable** once usage access is granted; tap only asks for access when it's missing |
| 2026-12-08 | Search (v0.9) | **Keyboard moves with the finger** (Pixel-style, `WindowInsetsAnimationController`, Android 11+); plain show/hide below. Lists get **soft fading edges** where more content is |
| 2026-12-08 | Settings (v0.9) | Settings is reached from a **"Laminar Settings" app entry, always last** in the A–Z list (searchable, placeable on home/dock). **Long-press on empty home does nothing** now |
| 2026-12-08 | Search (v0.9.1) | **Home blurs with the swipe** (Pixel-style): blur radius scales with reveal progress (up to 14dp on home, wallpaper blur too when the system wallpaper is used). Android 12+; none at rest |
| 2026-12-08 | Today card (v0.9.2) | **Resize/width editing dropped**: always full width, no long-press edit mode. Height stays a Settings choice (3/5/8), **default 3** |
| 2026-12-08 | Date (v0.10) | Home date can be **AD or BS** (Settings → Widgets → Date), **AD default** since users may be outside Nepal. Header redesigned: small weekday label, date as the main line, year on the right (fills the width) |
| 2026-12-08 | Font (v0.10) | **Inter** everywhere (variable font, bundled in `res/font`, OFL), replacing the system sans. Not a downloadable font: home must render in its final font on the first frame |
| 2026-12-08 | App labels (v0.10) | Home grid shows **icons only by default**; Settings → Home → App labels turns names on *(superseded 2026-12-14: labels on by default)* |
| 2026-12-09 | Apps per row (test build "1.1.0", shipped in 1.0.0) | Home grid width is a setting: **4–7 apps per row, default 4**. Rows keep fitting the screen (max 8). Wider keeps positions; narrower **re-packs in reading order** (user choice) |
| 2026-12-09 | Package visibility (1.0.2) | Play asked for a `QUERY_ALL_PACKAGES` declaration + video. Dropped the permission; a `<queries>` intent for `MAIN`/`LAUNCHER` gives Laminar every app with a launcher icon, which is all it shows. **1.0.2 (code 102)** |
| 2026-12-09 | Accessibility disclosure (1.0.1) | Play review asked for a prominent disclosure video. Laminar now **never opens Accessibility settings without the disclosure first** (purpose, "does not read screen content", "collects and shares no data", **Agree / Not now**): as the setup-guide card, and as a dialog from Settings → Permissions and from double-tap / Lock while the service is off. Text lives in `ACCESSIBILITY_DISCLOSURE`. Ships as **1.0.1 (code 101)** because 1.0.0 was already uploaded |
| 2026-12-09 | Label spacing (1.0.2) | With labels on, home rows are taller (min 96dp, max 116dp) so labelled rows don't feel cramped; icons-only rows unchanged |
| 2026-12-08 | Release (1.0.0) | **1.0.0** is the first public release: sideloaded APK for friends, then Google Play. Signed with a local upload key (Play App Signing on Play). versionCode 100 |
| 2026-12-08 | Icon (1.0.0) | **Streamlines calming into laminar flow** (wave → curve → line, white at 100/75/50 %) over the Aurora mesh; themed-icon layer; generated by `design/icon/generate_icon.py` |
| 2026-12-08 | Privacy (1.0.0) | No accounts/analytics/ads; only approximate location ever leaves the device (Open-Meteo). Accessibility service subscribes to **no events** |
| 2026-12-08 | Package (1.0.0) | App ID and Kotlin package renamed to **`com.cypherab01.laminar`** before the first public release (it can't change once on Play). Old `com.cypherab01.launcher` builds are a separate app |
| 2026-12-14 | Screen time | Must **match Digital Wellbeing**: count per activity (not per package), include apps open across midnight, end stretches at screen off / lock / shutdown |
| 2026-12-14 | Glance cards | Labels and the world-clock city must **never be clipped**; World clock shows **no caption** when the city has the phone's time (no "Same time") |
| 2026-12-14 | Weather | Without location permission the Weather card is **tappable and asks for it** (`Tap to allow`), like Screen time / Today; informational once granted (amends the v0.3 "not tappable" decision) |
| 2026-12-14 | Glance cards | New **Unlocks** card: lock-screen dismissals since midnight (Digital Wellbeing's definition); screen-ons when the phone has no lock screen |
| 2026-12-14 | Long-press menu | **Removed.** Remove / App info (from home, dock) and App info / Uninstall (from the app list) are drag targets with a nicer pill UI, like Pixel. Code gate moves to a Settings picker |
| 2026-12-14 | Choosing apps | One **multi-select picker** for home apps, dock apps (≤6) and code-gated apps, from Settings and from a **Your apps** setup step, so nobody has to drag every app |
| 2026-12-14 | Default home | Fresh installs mirror the owner's own layout (screenshot of their phone): Wi-Fi/Lock + 10 apps incl. **Laminar Settings on home**, each resolved **by role** to what's on the phone (default browser, Morphe if no YouTube…), not hard-coded packages |
| 2026-12-14 | App labels | **On by default** (names under home icons). Anyone who never touched the switch sees labels after updating |
| 2026-12-14 | Backgrounds | **Four more built-in backgrounds** (Midnight, Dusk, Bloom, Sage; 8 + Wallpaper), each with its **own accent colour**. Glass gets an iOS 26 "liquid glass" finish (lens highlight on top, rim light catching both corners), still pure drawing |
| 2026-12-14 | Remove / Uninstall | **Uninstall** (drag target) asks first in a small Laminar dialog (icon, `Uninstall X?`, Cancel / Uninstall), then Android's own confirm. **Remove** has no dialog: a glass toast `Removed X from home · Undo` for 4 s puts it back in its old cell |
| 2026-12-14 | Web suggestions | Google search suggestions in search, **off by default** (Settings → Search → Web suggestions): when on, typed text is sent to Google. Privacy policy updated |
| 2026-12-14 | App search | **Forgiving matches** after every exact one: letters in order (`fce` → Facebook) and one typo (`yuotube`), max 3, matched letters shown in bold so a result never looks unexplained. App pickers stay exact-only |
| 2026-12-17 | Today card | New **Show Today card: Always / With events** (Settings → Widgets, default Always). With events = the card appears only while today has events left; hidden when the day is free or calendar access is missing (fades/expands in and out) |
| 2026-12-17 | App open/close motion | Pixel-style motion **within what a third-party launcher may do**: open-from-icon request, home content shrink/fade on open, grow back on return, rise on unlock, sink before double-tap lock. Window-into-icon on close and power-button animation are out of reach without root/system signing (user asked; answered no) |
| 2026-12-17 | Date header | The **chosen calendar stays big**; the other one's full date is added in small text at the right of the date line (header keeps its height). A switch hides it; **on by default**. The **year moves inline** after the big date, smaller and faint (rarely needed), instead of alone at the right |
| 2026-12-17 | License | Laminar is **GPL-3.0** (LICENSE at the repo root): open source, forks must stay open. Repo: github.com/cypherab01/laminar-calm-minimal-launcher, linked from Settings → About, README, the Play listing and PRIVACY.md |
| 2026-12-17 | Play listing / name | **Keep the name Laminar** (no other Play app uses it; package can't change). Title becomes `Laminar: Calm Minimal Launcher`; short and full descriptions rewritten around searched words (minimal launcher, home screen, focus, screen time) after an ASO e-mail said "clean calm" ranks nowhere. Details: `design/store/play-listing.md` |
| 2026-12-17 | Public repo | Not tracked: the early UI sketch, `.idea/` (held a device serial and another project's app ID), `app/release/` (signed APK + R8 mapping), Python caches. All ignored in `.gitignore`. The upload-key certificate fingerprint stays (it's public in every APK). **History purged** the same day (`git filter-branch`, force-pushed `main` + `v1.1.0`; pre-purge bundle kept outside the repo) |
| 2026-12-17 | Backgrounds (endless) | **Generated backgrounds** after the presets: `Background.Generated(n)`, n < 100,000, drawn from the number at run time (HSL scheme + jittered blobs + optional faint waves/rings/dunes); nothing stored, no images, so APK size is unchanged. Picker is a **5-wide grid with its own vertical scroll** (fixed height) inside Settings, plus **Surprise me** |
| 2026-12-17 | Daily background | **Change every day** (off by default) picks `Background.daily(epochDay)`, a generated one, at midnight / next resume; turning it on switches right away; a hand pick holds for the rest of the day |
| 2026-12-17 | Phone wallpaper | **Also set as phone wallpaper** (off by default) writes the current background (light or dark variant, as shown) to **both home and lock screen** (`WallpaperManager.setBitmap`, `SET_WALLPAPER`), so Material You colours follow it. Written 0.8 s after the last change and only when it differs from the last one written. Hidden while Wallpaper is the background (unless daily is on). Owner not asked about home-only vs home+lock: chose both for one consistent look |
| 2026-12-17 | Background picker (v2) | Endless grid dropped after owner feedback (too many near-identical choices, numbers mean nothing). Now: **Recent** row (last **20** used, newest first, incl. daily and Surprise picks) + **All backgrounds** full page: chips **All/Warm/Cool/Green/Mono/Patterned**, 3-wide **phone-shaped tiles**, presets + only **40 clearly different** generated ones (greedy pick by hue/scheme/pattern/muted distance; indices baked in code). Surprise me and daily still use all 100,000 |
| 2026-12-17 | Switches | Off state: track `content` 16 % (dark) / 10 % (light), thumb `content` 70 / 55 %, outline 45 / 35 %. Was white on translucent white and nearly invisible |
| 2027-01-01 | Hidden apps | Settings → **Hidden apps**: ticked apps leave home, dock, the A–Z list, search and the home/dock pickers; opened or unhidden from that section. Per app **and profile** (a work copy is separate). Unhiding doesn't put an app back on home or the dock. Owner asked only for "the app hide section"; these details are defaults chosen for it |
| 2027-01-01 | Hidden apps lock | Owner: **add a lock**. The section opens with the **phone's own** fingerprint / face / PIN screen (no separate Laminar PIN to forget), always on, no switch. Locks again when Settings closes or Laminar leaves the screen. A phone without a screen lock opens it without asking |
| 2027-01-01 | Web search | Owner: **dropped from app search** (the "Search the web" row and the Google suggestions setting); swipe-up search finds apps only. Replaced by an optional **Google search bar just above the dock** that opens the Google app, switched on/off in Settings. Google app missing → an alert when switching on. Chosen for it: off by default, Laminar's own glass bar rather than Google's widget, and the same alert if the app goes missing later and the bar is tapped |
| 2027-01-01 | Search bar style | Owner: offer **Google's own widget** besides the plain bar, for its AI and other buttons. Settings → Home → Search bar style **Plain** (default) / **Google**. AI, voice and Lens come only with the Google style: Google documents no way for other apps to open them directly |
| 2027-01-01 | Daily background source | Owner: auto change from **all** or from **one category** (e.g. stay on patterned ones). **Pick from** chips under Change every day: All (default) / Warm / Cool / Green / Mono / Patterned, the gallery's categories. A chosen category stays until changed, even if a background from another one is picked by hand |
| 2027-01-01 | Quick Settings tiles | Owner: tiles for **Auto-brightness** and **Lock screen** in Android's pull-down panel (Pixel has neither). Same permissions as before (Modify system settings, accessibility). Ideas offered, not built: screen timeout, screenshot, power menu |
| 2027-01-01 | Press feedback | An app only looks pressed after the finger rests 100 ms, so scrolling or swiping across icons shows nothing; a quick tap still dips |
| 2027-01-01 | Uninstall | Laminar's own confirm dialog **removed** (owner): Android asks anyway |
| 2027-01-01 | Media card | Hides when nothing plays: stopped → at once, paused → after **2 minutes** (time to resume), even if the player is still in recents |
| 2027-01-01 | App list | **Suggested apps** row (on), **Opens today** beside each app (on), **Package names** (off), each a switch in Settings → App list |
| 2027-01-01 | Daily open limits | Owner: a **strict** limit on opens per app per day, to use the phone less. Used up → Laminar refuses until tomorrow, no override. Raising or removing a limit waits for the next day; lowering counts at once. Opens from anywhere count, but only Laminar can refuse. The phone app is never offered. Code-gated and limited apps are never suggested |
| 2027-01-01 | New event | Owner: add events from the Today card, with the day picked in **AD or BS** (starts in the calendar chosen for the date header) and converted for them. Laminar fills in title, day, all day / time; **Google Calendar opens to save it** (reminders, repeats, account stay there), so no calendar write permission |
| 2027-01-01 | Today card views | Owner: see beyond today. **Today / Week / Month** in the card's header, same height in all three so home doesn't move; the last one used stays. **Week starts on** is the user's choice (default automatic: Sunday with BS, the region's habit with AD). Month = the BS or AD month in use. A free day names the next event |
| always | Performance | Pre-rendered icon bitmaps, home animations via `graphicsLayer` only, home-app grid never scrolls (shows only the rows that fit), no image/blur work on the home page itself |

---

## Current behaviour (1.1.0)

> 1.1.0 (2026-12-14) is the second public release; 1.0.0 was the first (see CHANGELOG for everything since v0.4). Privacy: [`PRIVACY.md`](./PRIVACY.md) · Shipping: [`RELEASE.md`](./RELEASE.md).
> Historical note: v0.4.0 added the date header, drag and drop, the A–Z search list and the scrolling Today card on top of v0.3.0, which shipped the new home layout and the first part of the design language (press springs, home recede/settle,
> specular glass, tabular numerals). The rest of [DESIGN.md](./DESIGN.md) is still to come (see its plan).

### Background
Settings → Background shows **Recent** (the last 20 backgrounds used, newest first, as small phone-shaped tiles in a sideways row;
tap to go back to one) and **All backgrounds**, a full page with colour chips (All, Warm, Cool, Green, Mono, Patterned) over a
3-wide grid of phone-shaped tiles. Presets: **Aurora** (default), **Ocean**, **Ember**, **Graphite**, **Midnight**, **Dusk**, **Bloom**,
**Sage** are soft mesh gradients drawn by Laminar (each has a light and a dark variant that follows the system theme, a faint
diagonal light sheen and a slightly darker bottom for dock contrast). Each brings its **own accent colour** (switches, caret,
Undo, hovered drag targets). With these, the system wallpaper isn't composited at all.
**Wallpaper** uses the phone's wallpaper with a light scrim, blurred behind overlays on Android 12+.
There are 100,000 **generated** backgrounds (`No. 1` …), each drawn from its number (a colour scheme from one base hue,
3–4 blobs around the top/sides/bottom, sometimes a faint wave, ring or dune pattern), with its own accent and light/dark variants.
The gallery only lists the **40 that look clearly different** from each other (after the presets); **Surprise me** jumps to a
random one of all 100,000 (it then shows in Recent). **Change every day** picks a new generated one each day (at midnight, or the next time home
shows); a hand pick holds for the rest of that day. **Pick from** (shown while it's on) limits it to one category: All / Warm / Cool / Green /
Mono / Patterned; tapping one switches to today's background from it right away. **Also set as phone wallpaper** writes the background to the phone's home and
lock screen (so Android 12+ system colours follow it), again whenever it or light/dark changes; hidden while Wallpaper is chosen.

### Layering rule
Only one translucent layer at a time: when search, settings or the setup guide is open, the home page recedes
(fades out completely and scales to 0.94 with a spring). With search it follows the finger, and home also **blurs slightly**
in proportion (Android 12+), as does the system wallpaper when that's the background. Controls inside a glass panel use a flat inset tint.

### Home page (single page, top → bottom)
0. **Day & date** (full width): small uppercase weekday label (`TUESDAY`) over the date with its **year inline, smaller and
   faint** (`2 Poush` 28sp + `2083` 16sp). On the right of that line, on the same baseline, the **other calendar's full date** in
   small text (`17 December 2026`, or `2 Poush 2083 BS` when AD is chosen). Settings → Widgets → **Date: AD | BS** (default
   **AD**) and **Also show AD/BS date** (default on). With the other date off, a BS year reads `2083 BS`. Outside BS 2070–2090
   BS falls back to AD (then no other date). On a narrow phone the small date ellipsizes; the big date never shrinks.
1. **Glance cards**: three equal glass tiles. Each shows a small icon + label, one big value (digits large, units small) and a caption.
   Card labels are never cut off: a long label (`SCREEN TIME`, `KATHMANDU`) first drops its icon, then tightens, then shrinks.
   Screen time = sum of each app's foreground time (per activity, resumed → paused/stopped), Laminar itself excluded;
   apps already open at midnight count from midnight; screen off / lock / shutdown end any open stretch.
   Hold a card (or Settings → Glance cards) to choose what it shows:
   | Card | Value · caption | Tap |
   |---|---|---|
   | Weather (default 1) | `18°` · `H 22°  L 9°`, label = condition | nothing (informational); without location: `Tap to allow` → system location prompt |
   | Screen time (default 2) | `2h 14m`, no caption (counted from local midnight, same way as Digital Wellbeing, see below) | nothing; without usage access: `Tap to allow` → usage-access settings |
   | Next alarm (default 3) | `7:00 am` · `in 8h 30m` / `Tomorrow` / weekday, or `Off` | Clock app's alarm list |
   | Battery | `82%` + thin meter (red ≤15%) · `Charging` / `On battery` | Battery usage settings |
   | Longest break | `3h 5m` · `longest today`: longest screen-off (or phone-off) stretch since local midnight; **resets at midnight**, so an overnight break counts from 12 am | as Screen time |
   | Unlocks | `23` · `today`: times the phone was unlocked since local midnight (lock-screen dismissals, as Digital Wellbeing counts; with no lock screen, each screen-on). Android 9+ | as Screen time |
   | World clock | `9:31 pm`, label = city · offset vs. phone (`+5h 45m`); **blank** when it's the phone's own time | nothing |
2. **Today**: what's ahead, from every synced calendar. Header: **Today** (what's left of today) · **Week** · **Month**, count at the right, **+**. Events: colour bar, title, `12:30–13:30 · in 27m` / location.
   Always **full width**. **Height**: 3 (default), 5 or 8 event rows (Settings → Widgets → Today card events), fixed regardless of how many events there are;
   extra events scroll inside (bottom edge fades, header shows `+N more`). If home needs the room for placed apps, the card
   gets shorter instead (the grid always keeps enough rows for every app). The 12dp gap under the card belongs to the layout,
   so a squeezed card never touches the media card below it.
   Tap an event → that event. Tap anywhere else on the card → the calendar app. Empty day: "Free for the rest of the day".
   **Week**: a strip of seven days (numbers in AD or BS, today tinted, past days faint, a dot where something is on) over the rest of the week's events, grouped by day.
   Tap a day → only that day (past ones too), again → back to the week. **Month**: the rest of the month in the calendar in use, grouped by day.
   A longer event is listed once, under its first day in view. Nothing left → a line saying so and `Next: title · Tomorrow 10:00` (up to 32 days ahead; tap opens it).
   **+** (top right of the card) → **New event**, on today or the day picked in the strip: title as the heading, the day in both calendars with an **AD / BS** switch, month grid,
   **All day** (default) or **At a time** with a start time and 30m / 1h / 2h / 3h. **Next** opens Google Calendar's new-event page filled in (another calendar app if it's missing, a toast if there's none); nothing is saved until
   the user saves there. Works without calendar permission. BS covers 2070–2090.
   **Show Today card** (Settings → Widgets, shown while Today is on): **Always** (default) or **With events**: the card is hidden
   while there's nothing left **today** (whatever the view) or calendar access is missing, and fades/expands in when an event appears (grid takes the space).
   Without calendar permission the card asks for it on tap.
3. **Media**: shown only while something is playing (slides in/out): art, title, artist, ⏮ ⏯ ⏭; tap opens the playing app at its
   now-playing screen (the session's own activity, sent with Android 14+'s explicit background-start allowance), else the app itself.
4. **Home grid** (positional, Pixel-style): 4–7 columns (Settings → Home → Apps per row, default 4; icons 54/50/46/42dp) × as many rows as fit at 78dp (96dp with labels; max 8), anchored to the bottom.
   Rows then **stretch to fill the entire free space** (up to 104dp each, 116dp with labels), so there's no unused strip above the grid.
   **Names under the icons by default**; Settings → Home → App labels turns them off (icons only). With labels on, rows are taller so
   each icon + name keeps a clear gap from the row below (may fit one row fewer on short screens).
   The grid never gets fewer rows than the highest placed app needs (`HomeMiddle` shrinks the Today card first).
   Apps **and widget buttons** (Lock, Wi-Fi, Mobile data, Auto-brightness, Flashlight) can sit in **any cell**; empty cells
   stay empty (nothing drawn, home's own double-tap works there). Nothing reflows: an app in row 4 stays in row 4
   even if row 1 is empty. Rows that don't fit (e.g. while the media card shows) are hidden, not lost.
   **New install default** (4 wide, bottom row first): Wi-Fi · video · chat · Lock / Laminar Settings · gallery · calendar · email /
   notes · maps · files · calculator. Each app is **the phone's own app for that role**, not a fixed package: the default handler where
   Android has one (gallery, calendar, email, maps, calculator), else the first installed from a short list (YouTube → Morphe/ReVanced
   YouTube; WhatsApp → WhatsApp Business → Telegram → Signal; Keep/Samsung/Xiaomi/ColorOS notes; Files by Google/OEM files).
   Missing roles are skipped (the rest move up). Only fresh installs get this; an updated install keeps its home. Widgets proper will
   come later from a "add widgets" page.
5. **Dock**: a glass bar holding **0–6 items** (apps or widget buttons) spread evenly; no slot count, no "+" placeholders.
   Empty dock reads "Drag apps here". Default: the phone's default dialer, messages, contacts, **browser** (e.g. Brave when that's the default) and camera.

**Drag and drop** (Pixel-style), between search, the home grid and the dock:
- Long-press an item → it lifts under the finger (1.12×, shadow). From search, search fades away and home shows.
- Where it will land is previewed **in place**: a **ghost** (soft outline with a faint copy of the icon) sits in the exact cell
  (grid) or position (dock) it will take on release. Its old spot stays as an empty gap until it lands elsewhere.
- Grid: dropping on an **empty cell** just puts it there. Dropping on a **taken cell** swaps with that item (if the dragged one
  came from the grid) or pushes it to the nearest free cell (new item); the pushed item is shown in its new cell during the drag.
- Dock: the other items slide aside (it's a row of up to 6, spread evenly).
- Release over the grid or dock → it goes there (moved if it came from home/dock, added if it came from search).
  Release anywhere else → nothing changes. A full dock (6) doesn't accept new items; a full grid only accepts swaps.
- While dragging, **glass pill targets** appear at the top (the date fades out under them), Pixel-style:
  - from home / dock: **Remove** (+ **App info** for apps; widget buttons and Laminar Settings only get Remove);
  - from the app list / search: **App info** + **Uninstall** (Uninstall only for user-installed apps; Laminar Settings gets none).
  Each pill's drop zone is generous (its band from the top of the screen to just below it); the pill grows and tints when hovered.
  - Dropped on **Remove** → gone at once, and a glass toast at the top reads `Removed YouTube from home` (or `from the dock`) ·
    **Undo** for 4 seconds; Undo puts it back in the same cell / dock position (first free cell if that one was taken since).
  - Dropped on **Uninstall** → Android's own confirmation.
- **No long-press menu**: long-press and release without moving does nothing. Placing = drag; code gate = Settings → Code screen;
  several apps at once = Settings → Home apps / Dock apps.

Every widget (Day & Nepali date, Glance cards, Today, Media) can be switched off in Settings → Widgets.
Anything tappable shrinks slightly with a spring while pressed (no ripple).
**Google search bar** (Settings → Home, off by default): a glass pill with the Google app's icon and `Search Google`, just above the dock.
Tapping it opens the Google app's search field (falls back to its global search, then the app itself); typing happens there. If the Google app
is code-gated, the code screen comes first and then the app opens. If it's missing or disabled, tapping shows the same alert as the switch.
**Search bar style** (shown while the bar is on): **Plain** = the pill above; **Google** = the Google app's own search widget (56dp tall), drawn by Google,
with whatever buttons it offers (voice, Lens, AI Mode…, set in the Google app). Choosing it opens Android's one-time "allow widgets" question;
declining keeps Plain. If the Google app goes away, the plain bar shows in its place. Taps on the widget go straight to Google: **the code
screen can't catch them**.
**Home motion** (Pixel-style, only Laminar's own content moves; the background stays): opening an app → home shrinks to 0.92 and
fades behind the opening window; coming back from an app → it grows back in; unlocking straight to home → it rises in as the lock
screen leaves; double-tap to lock → it sinks and fades, then the screen goes off. The opening window is asked to grow out of the
tapped icon (home, dock, search), but Android 17 on Pixel ignores that and slides the app in; older or other phones may honour it.
A window shrinking back into its icon on close, and power-button animations, need a system-only permission: not possible.

**Gestures**
| Gesture | Result |
|---|---|
| Swipe up | **Search** with all apps A–Z, **following the finger** (full at 280dp of travel) while home fades back. The **keyboard rises with the finger** (Android 11+; fully up at fully open) and goes back down if you move back down. Android hands the keyboard over a few frames into the swipe; it then **eases in** (~140 ms) to catch up rather than snapping, and if it isn't handed over within 150 ms of release (or is refused) it simply slides up the normal way. Below Android 11 it shows past halfway / hides below ~35 %. Release past 45 % or flick up → opens; otherwise it falls back |
| Swipe down | Notification shade |
| Double-tap empty space | Lock (sleep) |
| Long-press a glance card | Choose what it shows |
| Long-press an item on home / dock | Drag it (grid, dock, Remove, App info) |
| Home button / Back | Closes whatever overlay is open; on the plain home page Back does nothing (never leaves or reloads the launcher) |

### Search (swipe up)
- Glass search field at the bottom, above the keyboard. Results sit right above it, **best match closest to the field**.
- Ranking: label prefix → word prefix → substring → initials (`gm` → Google Maps); words also split at capitals (`WhatsApp` = Whats + App).
  Ties go to the app **used most today**.
- **Forgiving matches** (3+ letters), always listed after every exact match and at most 3 of them: letters **in order** starting a word
  and not spread far (`fce` → Facebook, `tgm` → Telegram), then **one typo** (two from 8 letters) with the first letter right
  (`yuotube` → YouTube, `calcualtor` → Calculator). If nothing matches exactly, the best forgiving match is pre-selected like any top result.
- Matched letters are **bold** in each result, so it's visible why an app is listed.
- The top result is **pre-selected** (highlighted, ↵ icon); **Enter opens it** without tapping. Typing `you` then Enter opens YouTube.
- Apps only. No match → `No apps found`, and Enter does nothing. (Web search moved to the Google search bar on home.)
- **Suggested** (Settings → App list, on by default, needs usage access): up to 5 likely next apps in a row above the A–Z list. Worked out on the phone
  from today's and the last 7 days' opens: same time of day (and weekday / weekend), what usually follows the app just used, and how often.
  Never the app just left, a hidden app, or one with a code screen or daily limit. Drag and tap work as in the list.
- **Opens today** (on by default), right of each app: `12×` over `34m`; with a limit `3 / 10`, red once used up. An open = the app comes to the front after
  another app or home (its own screens, system dialogs and unlocking back into it don't count). Without usage access only opens from Laminar count.
- **Package names** (off by default): under each app's name.
- Empty query → **every app A–Z** in a scrolling glass list with letter headers (`#` group last).
- Long-press + drag any row onto the home grid or dock.
- Long-press a result → drag it (home, dock, App info, Uninstall). Tap outside / Back / **Close** closes; with text typed the button reads **Clear** and empties the field.
- Results (up to 12) and the A–Z list **scroll** in the space above the field; the field never shrinks. A thin scroll bar shows when a list is longer than its space,
  and rows **fade out softly** at an edge where there's more to scroll to (Pixel-style).
- The A–Z list ends with a thin line and **Laminar Settings**.
- **Swipe down** on search (on the A–Z list once it's at the top, on the results, or anywhere else) pushes it down with the finger, keyboard included. Release / flick decides like opening.

### Choosing several apps at once (picker)
One dialog for home apps, dock apps, code-gated apps and hidden apps: search field, chosen apps listed first, then A–Z, a checkbox each and a
`n / max` count; unchosen rows grey out at the limit. **Done** applies everything at once, **Cancel** changes nothing.
- **Home apps**: limit = visible home cells minus widget buttons (never below what's placed). Apps still chosen keep their cells,
  unticked ones leave, new ones fill free cells from the bottom-left. Widget buttons are untouched.
- **Dock apps**: up to 6 (minus widget buttons in the dock), in the order ticked; reorder by dragging.
- **Code screen**: any number; Laminar Settings isn't offered.
- **Hidden apps**: any number; Laminar Settings isn't offered.

### Widget buttons available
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
Opened from search, search closes first (keyboard down) just like a normal launch; Not now returns to the home page.

### Settings ("Laminar Settings", last in the app list), iOS-style grouped glass sections
Open it from search (last row of the A–Z list, or type `settings`), or from home: **it's on home by default** so it's easy to find.
Dragging it only offers Remove (no app info / uninstall). Long-pressing empty home does nothing.
- **Background**: Recent row (last 20); All backgrounds (full page: chips + 3-wide phone tiles, presets + 40 distinct generated); Surprise me; Change every day (default off) + **Pick from** category chips (default All, shown while it's on); Also set as phone wallpaper (default off).
- **Home**: **Home apps** (picker, `N on home`), **Dock apps** (picker, `N of 6`), Apps per row (4/5/6/7, default 4; fewer re-packs home apps in reading order), App labels (on by default), **Google search bar** (off by default; without the Google app, switching it on shows `Google app not installed` and it stays off), **Search bar style** Plain / Google (only while the bar is on).
- **Widget buttons**: a switch per button: on = it's on home (first free cell), off = removed from home and dock.
- **Widgets**: switches for Day & date, Glance cards, Today, Media; Date AD/BS (default AD); Also show the other calendar's date (default on, hidden while Day & date is off); Show Today card Always / With events (default Always, row hidden while Today is off); Today card events 3/5/8 (default 3).
- **Glance cards**: Card 1/2/3 → what each shows; world-clock city (when a World clock card is chosen).
- **Permissions**: "Run setup guide" + every permission with status and Allow.
- **About**: "Source code" opens the GitHub repository (GPL-3.0) in the browser.
- **Code screen**: **Choose apps** (picker) + the gated apps listed with Remove.
- **App list**: Suggested apps (on), Opens today (on), Package names (off).
- **Quick Settings tiles**: Auto-brightness and Lock screen, each with **Add**, or a tick once it's in the panel (Android 13+ asks to add it; before that a toast explains how). Auto-brightness needs Modify system
  settings (a tap opens that page if missing); Lock needs the accessibility service (if off, a tap opens Laminar's disclosure).
- **Daily open limits**: **Choose apps** (picker; new ones start at 10 a day), then each app with `N opened today` and `N a day`; tap → 1/3/5/10/15/20/30/50 or no limit. A change that
  waits shows `20 from tomorrow`. Opening a limited app shows a toast (`YouTube: 4 of 10 opens today`); used up → a dialog (`Enough YouTube for today`) with only OK.
- **Hidden apps**: locked at first: one row, **Show hidden apps**, which asks for the phone's fingerprint / PIN (every time, even with nothing hidden, so it doesn't tell). Unlocked until
  Settings closes, an app opens or Laminar leaves the screen: **Choose apps** (picker, `N hidden`) + the hidden apps listed: tap opens one (through the code screen if it's gated), **Unhide** brings it back to the app list and search.
  Hiding takes the app off home and the dock. While locked, hidden apps are also left out of the Code screen section and its picker (they keep
  their code). Android's settings and recents still show them, and they open normally from there.

### First-run setup guide
Welcome → one card per missing permission (why it's needed, **Allow** / **Not now**) → **Your apps** → "You're all set".
**Your apps** shows the home and dock apps already chosen for this phone (icons in two glass strips); tapping a strip (**Change**)
opens the picker; **Looks good** moves on. Skip setup keeps the defaults.
The accessibility card is the Play **prominent disclosure** (title "Accessibility permission", buttons **Agree** / **Not now**).
Outside the guide, Accessibility settings only open after the same text in a dialog with Agree / Not now: from Settings →
Permissions → Accessibility, and from double-tap or the Lock button while the service is off (previously a toast + jump to settings).
Granted permissions are skipped; the guide moves on by itself after you return from a system settings page.
Default home app: Android 10+ shows the system "Set as default home app" dialog (launched for a result); if Android
refuses to show it (declined twice before) or below Android 10, the Default home app settings page opens instead.
Order: default home app, usage access, calendar, location, notification access, accessibility, modify system settings.

### Permissions used
Package visibility via a `<queries>` `MAIN`/`LAUNCHER` intent (no `QUERY_ALL_PACKAGES` since 1.0.2), `PACKAGE_USAGE_STATS`, `READ_CALENDAR`, `ACCESS_COARSE_LOCATION`, `INTERNET`,
`WRITE_SETTINGS`, `SET_WALLPAPER` (only used when Also set as phone wallpaper is on), `EXPAND_STATUS_BAR`, `CHANGE_WIFI_STATE`/`ACCESS_WIFI_STATE`, `REQUEST_DELETE_PACKAGES`,
notification listener (service), accessibility (service).

### Known limitations
- Items in rows that don't fit the current screen are hidden (and can't be dragged until space frees up).
- Bikram Sambat date covers BS 2070–2090 (AD 2013-04-14 → ~2034); outside it the header shows AD even with BS chosen.
- Upgrading: ≤ 0.4 pinned apps + visible widget-button slots, or the 0.5 ordered list, become cells at the same on-screen
  positions; the dock keeps its visible, non-empty slots.
- Next alarm only sees alarms set through `AlarmManager.setAlarmClock` (all mainstream clock apps).
- Lock needs Android 9+. Wallpaper blur needs Android 12+ **and** the device allowing cross-window blur
  (it's off in battery saver); otherwise overlays use the scrim only.
- If calendar/location was denied with "don't ask again", **Allow** does nothing; the user must enable it in app info.
- New event: a yearly repeat set in Google Calendar follows the AD date, so a BS birthday or tithi drifts by a day or so each year. With Show Today card on **With events**, the + is hidden along with the card.
- Daily open limits only stop launches from Laminar's app icons, search and plain Google bar: not notifications, recents, Google's widget, the media card or other apps. Changing the phone's date gets around them.
- When Laminar isn't the default home app, Android shows it in recents while it's in front.
- Code gate doesn't catch launches from outside Laminar, nor taps on Google's own search widget. Weather uses last known location only.

---

## Backlog (not started)
- Pixel-style close (window shrinks into its icon): needs `CONTROL_REMOTE_APP_TRANSITION_ANIMATIONS` (system-signed only) or root via QuickSwitch-style recents provider. Out of reach unless that changes.
- **Widgets page**: add real widgets (and bigger tiles) to the home grid.
- Folders; multiple home pages; dragging items between grid and glance-card area.
- Fast-scroll letter index on the A–Z search list.
- More glance cards: steps, next event, data usage.
- Code gate everywhere (accessibility foreground detection); daily limits that also cover notifications and recents; per-app time limits.
- App renaming, icon packs.
- Hidden apps extras: a "Hide" drag target.
- Notification dots on home/dock apps.
- More actions: Bluetooth, DND, hotspot, screenshot, alarm. More Quick Settings tiles: screen timeout, screenshot, power menu.
- Weather details/forecast, units; multiple world clocks.
- Backup/restore of settings.
- Background favourites (star any background; daily rotation only through favourites); a separate lock-screen choice for the wallpaper sync.
- Live blur of the background behind home glass (RenderEffect, Android 12+), only if it holds 60/120 fps.
