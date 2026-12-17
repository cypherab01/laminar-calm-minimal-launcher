# Changelog

## Unreleased
- Repo clean-up for the public GitHub: removed the early UI sketch and stopped tracking IDE state, release output and caches.
- **Open source.** Laminar is now GPL-3.0; Settings → About → Source code opens the GitHub repository. New README.
- Play listing: new title (`Laminar: Calm Minimal Launcher`), short and full description, and five new screenshots
  (`design/store/screenshots/1.2/`).
- **Both calendars on home.** The date header adds the other calendar's date in small text at the right of the date
  (`17 December 2026` next to a BS date, `2 Poush 2083 BS` next to an AD one); Settings → Widgets → Also show AD/BS date turns
  it off. The year now follows the date, smaller and faint (`2 Poush 2083`).
- **Pixel-style home motion.** Opening an app, home shrinks back and fades behind it; returning, it grows back in. Unlocking
  straight to home, it rises in as the lock screen leaves; double-tap to lock, it sinks and fades before the screen goes off.
  Apps are also asked to open out of the tapped icon (honoured on some phones; Android 17 on Pixel keeps its own slide).
  Close-into-icon and power-button animations need a system-only permission, so they stay the system's.
- Dev: `-PidSuffix=.dev` installs a debug copy beside the Play build.
- **Today card can hide itself.** Settings → Widgets → Show Today card: **Always** (as before) or **With events**, which only
  shows the card while today still has events (hidden on a free day or without calendar access).

## 1.1.0 — 2026-12-14
- **Four new backgrounds**: Midnight, Dusk, Bloom and Sage (Settings → Background, now five per row). Each background has its
  own accent colour for switches, the cursor and highlights.
- **Liquid-glass look**: cards, dock and search get a soft highlight along the top and an edge that catches the light at both corners.
- **Undo after Remove**: dragging an app or button onto Remove shows `Removed … from home · Undo` for a few seconds.
- **Uninstall asks first**: dropping an app on Uninstall shows a small dialog with its icon before Android's own confirmation.
- **Forgiving app search**: `fce` finds Facebook, `yuotube` finds YouTube. Close guesses come after exact matches (three at most)
  and the matched letters are bold.
- **Web suggestions** (optional, off by default): Settings → Search → Web suggestions shows Google's suggestions above "Search the
  web". When on, what you type in search is sent to Google.
- **Keyboard comes up smoothly on swipe-up.** Android hands the keyboard to Laminar ~80–160 ms into the swipe (longer when
  the keyboard app was idle); it used to snap in at 75–99 % open at that moment, which felt late. It now eases in from the
  bottom to catch up with the finger, and if Android refuses or is still busy 150 ms after release, it's shown the normal way
  instead of waiting for search to finish opening.
- Fixed: **tapping the music card did nothing**. Android 14+ blocks another app's "open player" link unless Laminar allows it;
  it now does, so the tap opens the playing app's now-playing screen (falls back to opening the app).
- **App names under home icons by default** (Settings → Home → App labels turns them off).
- **Choose apps in one go.** Settings → Home → **Home apps** / **Dock apps** and Settings → Code screen → **Choose apps** open a
  picker with checkboxes and search. The setup guide gets a **Your apps** step showing the home and dock picked for this phone.
- **Long-press menu removed.** Dragging an app from home or the dock shows **Remove** and **App info** at the top; dragging from the
  app list shows **App info** and **Uninstall**, in new glass pills (the date fades out under them).
- **Better defaults on a fresh install**: Wi-Fi, Lock, **Laminar Settings** and ten everyday apps on home, the dock with phone,
  messages, contacts, browser and camera. Each is the phone's own app for that job (its default browser, gallery, notes app…).
- **Screen time closer to Digital Wellbeing.** Time is now counted per activity instead of per app (switching screens inside an
  app could drop time), an app already open at midnight counts from midnight, and screen off / lock / shutdown always end
  a stretch so a missed "paused" event can't keep counting. Longest break also counts a phone-off stretch.
- **Glance card labels no longer cut off** (`SCREEN TI…`, `KATHMAN…`): the icon drops out first, then the label tightens.
- Fixed: opening a **short-pause (code gate) app from search** left the keyboard up over the pause screen. Search now closes
  when the pause screen opens, like any other launch; Not now returns to home.
- New **Unlocks** glance card (hold a card to pick it): how many times the phone was unlocked today.
- Weather card without location permission now reads **Tap to allow** and asks for location when tapped (was "Location off", not tappable).
- World clock no longer says "Same time" when the city shares the phone's time zone.

## 1.0.2 — 2026-12-09
- **No more `QUERY_ALL_PACKAGES`.** Laminar now asks Android only for apps that have a launcher icon (a `<queries>` entry),
  which is everything it shows. Same app list, one less sensitive permission, no Play declaration needed.

## 1.0.1 — 2026-12-09
- **Accessibility prominent disclosure** (Google Play review): before Laminar opens Accessibility settings it always shows
  what the service does and doesn't do, and that no data is collected or shared, with **Agree** / **Not now**. The setup-guide
  card is now that disclosure; Settings → Permissions → Accessibility and double-tap / Lock (while the service is off) show it
  as a dialog instead of jumping straight to settings with a toast.
- The service description in system Accessibility settings now also mentions opening the notification shade.

## 1.0.0 — 2026-12-09
First public release. (Builds numbered 1.0.1 / 1.1.0 during testing were never shared; their changes ship here.)
- **New app icon**: three white streamlines calming from a wave into a straight line (turbulence settling into laminar flow),
  over the Aurora mesh. Supports Android 13 themed icons. Sources and Play Store graphics are in `design/`.
- **Release build**: signed, R8-optimised (full mode), about 1.8 MB. Play Store bundle (`.aab`) included.
  Fixed before distribution: the first release build crashed on launch (`IllegalAccessError` in kotlin-stdlib) because of R8's
  partial-optimisation mode; it now uses full R8 and was verified starting on a Pixel 6a.
- **Package name is now `com.cypherab01.laminar`** (was `com.cypherab01.launcher`), app ID and Kotlin package. Android treats
  it as a new app: settings and home layout from earlier test builds don't carry over; uninstall the old one.
- Accessibility service narrowed: it no longer receives any accessibility events (it only ever locked the screen and opened notifications).
- Privacy policy (`docs/PRIVACY.md`) and release guide (`docs/RELEASE.md`).
- Fixed: **"Make Laminar your home screen" did nothing** in the setup guide and Settings → Permissions. Android's
  "default home app" dialog only appears when the app opens it for a result; it's now opened that way. If Android
  won't show the dialog any more (declined twice before), Laminar opens the system's Default home app page instead.
- "Is Laminar the default?" is now checked with Android's role system on Android 10+, so the setup step ticks off reliably.
- Fixed: **Today and media cards touched** when home was short on space. The gap under the Today card was part of the card
  and got squeezed away first; it is now reserved by the home layout, so it always stays.
- **Apps per row on home: 4, 5, 6 or 7** (Settings → Home → Apps per row; default 4). Rows still fit the screen (up to 8),
  so 7 per row can hold up to 56 apps on a tall phone. Icons shrink a little in denser rows (54 → 50 → 46 → 42dp) and
  labels drop to 11sp at 6–7 so everything fits a 360dp-wide phone.
  - More per row: every app keeps its row and column. Fewer per row: home apps re-pack in reading order (top-left first,
    gaps closed). Refused if they wouldn't all fit.
- Fixed: **Back on the home page made Laminar look like it closed and reopened.** With nothing open, Back used to fall
  through to Android, which sent the launcher task to the back (with the back-to-home animation) and brought it straight
  back. Back on the plain home page now does nothing; it still closes search, the app list, settings and the code screen.
- Fixed: **an edge back swipe that started on an app opened that app.** When Android takes over a touch for a system
  gesture it cancels it; the app/slot touch handler treated that cancel as a tap. Now only a real finger lift opens an
  app, and a long-press drag cancelled by a system gesture is dropped without moving anything.
- **More room between home rows when app labels are on** (rows min 96dp / max 116dp instead of 78/104, label 6dp below
  the icon). Icons-only home is unchanged. On short screens this can mean one row fewer with labels on.

## 0.10.0 — 2026-12-08
- **AD or BS date**: Settings → Widgets → Date. **AD is the default** (for users outside Nepal); BS shows the Bikram Sambat date.
- **Cleaner date header**: a small `TUESDAY` label over the date (`8 December`, or `22 Mangsir` in BS) with the year on the right
  (`2026` / `2083 BS`), spanning the full width so it lines up with the cards. The weekday is no longer the oversized element.
- **New font: Inter** across the whole app (closest open typeface to iOS's SF Pro). Bundled, so it's there from the first frame.
- **App labels are off by default**: home shows icons only. Turn names back on in Settings → Home → App labels.

## 0.9.2 — 2026-12-08
- Today card: the width setting is gone. Long-pressing the card no longer enters edit mode; the card is always full width.
  Height stays in Settings (3 / 5 / 8 events), **3 by default**.

## 0.9.1 — 2026-12-08
- **Home blurs as you swipe**, like Pixel Launcher: the home page gets slightly blurrier the further search is pulled up (and clears again as you
  swipe it away). With the phone wallpaper as background, the wallpaper blur follows the finger too. Android 12+.

## 0.9.0 — 2026-12-08
- **The keyboard follows your finger** (Android 11+), like Pixel Launcher: swipe up and it rises from the bottom bit by bit,
  fully up when search is fully open; move back down and it goes back down with you. Swiping search away takes it down the same way.
  Older Android versions keep the simple show/hide.
- **Soft edges on the app lists**: rows fade out at the top/bottom edge while there's more to scroll to.
- **Laminar Settings** is now an app at the very end of the app list (under a thin line). Open it, search for it, or drag it to home/dock like any app.
- Long-pressing empty space on home no longer opens Settings.

## 0.8.0 — 2026-12-08
- **Search follows your finger.** Swipe up and hold: search rises with your finger and the home page fades with it.
  Past halfway the keyboard comes up; move back down (still holding) and it goes away again. Let go past ~45 % or flick up to open; otherwise it falls back.
- **Swipe down to put search away**: on the app list (once it's at the top), the results or anywhere else on search. It follows the finger the same way.
- **Results scroll** instead of squashing the search bar: with many matches the list scrolls above the field, and both lists show a thin scroll bar when they're longer than the screen. Up to 12 results now.
- The ✕ in the search bar is now a label: **Close** when the field is empty, **Clear** when you've typed something.
- Screen time card: no "since 12 am" caption, and it's **no longer tappable** once usage access is granted (same for Longest break). Without access, tapping still asks for it.

## 0.7.1 — 2026-12-08
- Today card: drag-to-resize removed. Apps shifted around while dragging, and a tall card pushed apps out of view.
  - **Height** is back in Settings (3 / 5 / 8 events).
  - **Width**: long-press the card, then tap it to switch between full and half width, like resizing a Quick Settings tile.
- **Placed apps are never pushed out of view any more.** The grid always keeps enough rows for them; the Today card gets shorter instead and its events scroll.

## 0.7.0 — 2026-12-08
- **Resizable Today card**, like an app widget.
  - Long-press it: an outline and handle appear. Drag up or down to set its height from 1 to 8 event rows. It ticks at each row and snaps on release.
  - The app grid makes room live. Tap anywhere or press Back to finish.
  - The card keeps its size; more events scroll inside it. Replaces the 3/5/8 setting.

## 0.6.1 — 2026-12-08
- The home grid now fills all the free space. It fits as many rows as possible (smaller minimum row height), then stretches them evenly, so no strip above the apps goes unused. Up to 8 rows on tall screens.

## 0.6.0 — 2026-12-08
- **Place apps in any cell**, like Pixel Launcher.
  - The home grid now has fixed positions, so an app can sit in row 4 while row 1 is empty. Nothing shifts to fill gaps.
  - Dropping on a taken cell swaps the two apps, or nudges the other app to the nearest free cell. You see where everything will end up before you let go.
  - Your current layout keeps the same on-screen positions.

## 0.5.0 — 2026-12-08
- **No more fixed slots.**
  - The widget-button row is gone. Widget buttons (Lock, Wi-Fi, …) now live on the home grid like apps, and can be dragged anywhere, dock included.
  - The dock holds up to 6 items, spread evenly, with no 4/5/6 setting.
  - Existing layouts are migrated automatically.
- **Empty means empty**: no "+" placeholders anywhere.
- **Pixel-style drop preview**: while you drag, a ghost of the icon shows exactly where it will land and the others slide aside.
- Settings: the slot editors are replaced by a "Widget buttons" list with on/off switches.
- App options: Add/Remove home and Add/Remove dock; widget buttons get a Remove option.

## 0.4.1 — 2026-12-08
- The widget-button row and the dock now work with drag and drop too:
  - Drop an app from search or home onto any slot.
  - Drag slots between the two rows to swap them, drag an app out onto home, or drop a slot on "Remove" to clear it.
  - The slot under your finger grows to show where it will land.
  - Long-press a slot and let go to get the old editor.

## 0.4.0 — 2026-12-08
- **Day & Nepali date** back on home in the new style: `Wednesday` with `Mangsir 07` under it (AD date stays in the shade).
- **Pixel-style drag and drop**: long-press an app in search or on home and drag it where you want it; other icons slide aside.
  Drag a home app onto "Remove" to unpin it. Long-press and let go to get the app options.
- **Search opens instantly**: it's pre-built while closed and opens as soon as your swipe passes the threshold, keyboard included.
- **All apps A–Z** in search when the field is empty (replaces the most-used suggestions).
- **Today card** shows 3, 5 or 8 events (Settings → Widgets); more scroll inside the card.
- Screen time is labelled "since 12 am" and resets at midnight even if home stays open.

## 0.3.0 — 2026-12-08
- **New home top**: the date header is gone (it's in the notification shade). In its place, three **glance cards**.
  - Each card can show Weather, Screen time, Next alarm, Battery, Longest break or World clock.
  - Hold a card, or use Settings → Glance cards, to change it. Defaults: Weather · Screen time · Next alarm.
- Weather now shows today's high/low and the condition, and is **no longer tappable**.
- **Today card**: tap the card to open your calendar and add events; tap an event to open it. Empty days read "Free for the rest of the day".
- **Pin apps to the home page**: hold an app in search → "Add to home page". Pinned apps sit in a 4-column grid above the rows.
  Hold a pinned app to remove it or move it earlier/later.
- **Removed** the A–Z rail and the in-page scrolling app list. Search (swipe up) reaches every other app.
- Motion: everything tappable springs in on press (no ripple); home recedes under overlays and settles back when you return; the media card slides in/out.
- Glass gets a soft specular highlight; numbers use tabular figures.
- Settings: new "Glance cards" group; the Widgets group is now Glance cards / Today / Media.

## Unreleased (v0.3 design, docs only) — folded into 0.3.0
- Docs: Laminar now stands on its own; references to other launchers removed. `docs/CLAUDE.md` rewritten as the new brief.
- New `docs/DESIGN.md`: modern minimalist, iPhone-like glass design language and spring-based motion spec, plus the v0.3 implementation plan.
- SPEC decisions log: v0.3 visual style, motion and code-screen restyle. No code changes yet.

## 0.2.1 — 2026-12-07
- Built-in glass-friendly mesh backgrounds (Aurora/Ocean/Ember/Graphite, light + dark) with a picker in Settings.
  The system wallpaper is still available as "Wallpaper".
- Fixed opacity overlap:
  - Home widgets now fade out completely under search, the app list, settings and the setup guide.
  - Controls nested inside glass panels use a flat inset tint instead of another glass layer.
  - The overlay scrim is lighter with built-in backgrounds and heavier over a raw wallpaper.

## 0.2.0 — 2026-12-07
- **One page**: removed the full-screen app drawer.
  - Swipe up opens an in-page search: the keyboard opens at once, the best match is auto-selected and Enter opens it.
  - It also suggests your most-used apps and falls back to a web search.
- **A–Z rail** with wave + letter bubble + haptics; opens the full app list in place.
- **Rows**: essential apps and widget buttons each support 4/5/6 slots. Any slot holds an app or an action, and slots can be relocated in Settings.
  - Default dock is now Phone, Messages, Contacts, Browser, Camera.
- **Widgets** can be switched on/off individually.
- **First-run setup guide**, one permission per card; re-runnable from Settings.
- **iOS-style glass redesign**: translucent gradient surfaces, hairline edges, large radii, clean sans type, grouped settings.
  - The wallpaper blurs behind overlays (Android 12+). The code screen keeps its retro look.
- Search ranking breaks ties by today's usage.

## 0.1.0 — 2026-12-07
- First version: home widgets (date + BS date, weather, world clock, longest break, screen time, today's events, media),
  actions row + dock, Pixel-style app drawer, code screen, settings with permission checklist.
