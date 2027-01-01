# Changelog

Starts at **1.1.0**, the first release on GitHub (and the version live on Google Play since 2026-12-14). Earlier versions
are only in the git history.

## Unreleased
Collected for the next release. **Nothing ships until the owner says to release**; then this block becomes the version's
entry, the GitHub release text and (shortened) the Play notes. See `docs/RELEASE.md` → *Cutting a release*.

- **Hidden apps.** Settings → Hidden apps: tick apps to keep them out of home, the dock, the app list and search. They stay
  listed in that section, where a tap opens one and **Unhide** brings it back to the app list. The section opens with the phone's own
  fingerprint or PIN and locks again when you leave it. Android's settings and recents still show hidden apps.
- **Google search bar.** Settings → Home → Google search bar puts a glass bar just above the dock that opens the Google app's search. Off by
  default. If the Google app is missing or turned off, an alert says so.
  **Search bar style** picks the plain bar or Google's own widget with its extra buttons (Android asks once to allow widgets).
- **Change every day, from one category.** Settings → Background → Pick from: All, Warm, Cool, Green, Mono or Patterned.
- **Week and month on the Today card.** Switch between Today, Week and Month; tap a day to see only that day. Choose the day your week starts on
  (Settings → Widgets). On a free day the card tells you what's next.
- **Add events from the Today card.** Tap **+**, pick the day in BS or AD, all day or with a time; Google Calendar opens filled in, ready to save.
- **Daily open limits.** Settings → Daily open limits: choose apps and how often each may be opened a day. Used up, Laminar won't open it until tomorrow.
  Raising or removing a limit only counts from the next day.
- **Opens today** beside each app in the app list: how often and how long, before you tap (Settings → App list).
- **Suggested apps** above the app list: likely next apps from your own habits, worked out on the phone.
- **Package names** under app names, if you want them (off by default).
- **Quick Settings tiles** for auto-brightness and locking the screen (Settings → Quick Settings tiles).
- The music card goes away when the music does: at once when stopped, 2 minutes after a pause.
- Uninstall goes straight to Android's own confirmation.
- Fixed: apps looked pressed while scrolling or swiping across them.
- Fixed: Laminar could show up in recent apps as a blank card.
- **App search finds apps only.** The "Search the web" row and the Google suggestions setting are gone; Laminar no longer sends typed text anywhere.

## 1.2.0 — 2026-12-17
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
- **Many more backgrounds.** 100,000 generated backgrounds (`No. 1` …), each drawn by maths from its number (colour scheme
  from HSL, soft blobs, and on about half a faint wave, ring or dune pattern). No images shipped, so the app doesn't grow.
  Settings → Background shows **Recent** (the last 20 used) and **All backgrounds**: a full page with Warm / Cool / Green / Mono /
  Patterned chips and phone-shaped previews of the presets plus the 40 generated ones that look clearly different.
  **Surprise me** picks from all of them.
- **Change every day** (Settings → Background): a new generated background each day, switched at midnight or the next time
  home shows. Picking one by hand keeps it until the next day.
- **Also set as phone wallpaper** (Settings → Background): writes Laminar's background to the phone's home and lock screen, so
  Android 12+ Material You colours follow it (daily too). Off by default; uses the `SET_WALLPAPER` install-time permission.
- **Switches read clearly when off**: a tinted track, grey thumb and real outline instead of white on translucent white.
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
