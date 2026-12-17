# Google Play listing text (en-US)

Kept here so the listing, the in-app disclosure (`ACCESSIBILITY_DISCLOSURE`), `docs/PRIVACY.md` and the Play
Accessibility declaration say the same thing. Play rejected 1.0.x on 2026-12-10 because the long description didn't
mention the AccessibilityService API; the "Accessibility service" section below is the fix. **Keep it.**

Paste the three blocks below into Play Console → Grow → Store presence → Main store listing. Counts are checked
(`python3` `len()`); re-check after any edit.

## App name (30 / 30)
```text
Laminar: Calm Minimal Launcher
```

## Short description (80 / 80)
```text
Minimal launcher for a calm, clean home screen. No ads, no tracking. Open source
```

## Full description (3984 / 4000)
```text
Laminar is a minimal launcher for a calm, clean home screen. It shows what matters today, keeps every app one swipe away, and leaves out the noise. No ads, no account, no tracking, and the code is open source.

YOUR DAY AT A GLANCE
• The date in AD or the Nepali calendar (Bikram Sambat, BS), with the other calendar's date beside it
• Three glance cards you choose: weather, screen time, unlocks, longest break, battery, next alarm or a world clock
• Today card with what's left of your calendar day, including Google Calendar events; show it always or only when you have something on
• Now-playing card with play and pause for your music or podcasts

YOUR APPS, YOUR WAY
• A clean home grid with 4 to 7 apps per row, with or without labels
• A dock for up to 6 favourite apps; pick your home and dock apps in one go
• Swipe up to search every app, or browse the A–Z app drawer; press Enter to open the top result or search the web
• Forgiving search: "fce" finds Facebook and small typos still find the app
• Optional Google search suggestions (off unless you turn them on)
• Hold any app and drag it onto home, into the dock, or to the top to remove it (with Undo), see app info or uninstall
• Quick toggles on home: Wi-Fi, mobile data, auto-brightness, flashlight and lock screen

FOCUS WITHOUT NAGGING
• Mark distracting apps to ask for a short code before they open, so opening one becomes a choice instead of a habit
• See how many minutes you've already spent in it today
• Screen time, unlocks and your longest break on the home screen, for digital wellbeing without another app

A CALM GLASS LOOK
• Eight built-in backgrounds (Aurora, Ocean, Ember, Graphite, Midnight, Dusk, Bloom, Sage), each with its own accent colour, in light and dark
• Liquid-glass cards and dock, smooth spring animations, Pixel-style motion when apps open and close
• Or use your own wallpaper with frosted glass

GESTURES
• Swipe up: search and all apps
• Swipe down: notifications
• Double-tap empty space: lock the screen

OPEN SOURCE
Laminar is free software under the GPL-3.0 license. Read the code, report issues or contribute on GitHub: github.com/cypherab01/laminar-calm-minimal-launcher

ACCESSIBILITY SERVICE (OPTIONAL)
Laminar includes an optional accessibility service. It uses the Android AccessibilityService API for two actions only:
• Locking the screen when you double-tap the home screen or tap the Lock toggle
• Opening the notification shade when you swipe down on the home screen

Laminar uses the API instead of device administrator rights so fingerprint and face unlock keep working after locking.

The service does not read screen content, see what you type, watch or control other apps, or change any settings. It subscribes to no accessibility events. Laminar collects and shares no data through it.

Laminar is not an accessibility tool. Before you're taken to Android's Accessibility settings, Laminar shows a clear explanation and asks you to agree. The service is off until you turn it on, and you can turn it off at any time in Settings → Accessibility → Laminar. Everything else in Laminar works without it.

PRIVACY
• No account, no ads, no analytics, no tracking
• Everything stays on your phone, with two optional exceptions: your approximate location is sent to Open-Meteo for the weather (only if you allow location), and what you type in search is sent to Google for suggestions (only if you turn web suggestions on; off by default)
• Every permission is optional and explained when Laminar asks for it

PERMISSIONS, AND WHY
• Usage access: screen time, unlocks, longest break and per-app minutes
• Calendar: the Today card
• Approximate location: local weather
• Notification access: finding what's playing for the music card (notification contents are not read)
• Accessibility: lock screen and notification shade only, as described above
• Modify system settings: the auto-brightness toggle
• Set wallpaper: only if you choose to use Laminar's background as your phone wallpaper

Set Laminar as your launcher (home app) and enjoy a quieter phone.
```

## Naming and keywords (ASO)
Updated 2026-12-17 for 1.2. Why the listing reads this way:

- **Play ranks on the title, short description and full description** (in that order of weight), using the words people
  actually type. An ASO tool e-mailed (2026-12-17) that the listing, then titled "Laminar: Clean & Calm", isn't on page 1
  for "clean calm" in the US. True but beside the point: nobody searches "clean calm". People search **launcher**,
  **minimal launcher**, **minimalist launcher**, **home screen**, **focus**, **digital wellbeing**, **screen time**.
  (The e-mail's report link was not opened: unsolicited, tracked; nothing in it is needed.)
- **Keep the name "Laminar"**. A web search (2026-12-17) found no other Play app called Laminar, so the brand is free and
  distinctive; the package `com.cypherab01.laminar` can't change anyway. What carries search is the **descriptor after
  the colon**, so it now says what the app is: `Calm Minimal Launcher` (uses all 30 characters).
- **Short description** starts with the main keyword (`Minimal launcher`) and packs `calm`, `clean`, `home screen`,
  plus the reasons people pick a minimal launcher (`No ads, no tracking`, `Open source`).
- **Full description**: first sentence repeats `minimal launcher`, `calm`, `clean home screen`; the sections then use
  `app drawer`, `focus`, `screen time`, `digital wellbeing`, `Nepali calendar` / `Bikram Sambat` naturally. Nepali-calendar
  search is a niche other launchers don't serve. Keep it readable: Play penalises keyword stuffing and repeated lists.
- **Not allowed** in title/short description (Play metadata policy): ranking or price claims (`best`, `#1`, `free`, `top`),
  emoji, ALL CAPS, other apps' names. `Open source` and `No ads` are facts, so they're fine.
- **Tags** (Store settings): Launcher, Personalization; add Productivity / digital wellbeing tags if offered.
- **Measure**: Play Console → Statistics → Acquisition → search terms. Re-check after 2–4 weeks; change one field at a
  time so the effect is readable. Store listing experiments can A/B test the short description and screenshots.
- **Later**: localise the listing for Nepali (`ne-NP`); Play treats each language as its own keyword set.

## Screenshots
Phone (required, 2–8): `design/store/screenshots/1.2/phone/` (1080×1920). Tablets (optional): `tablet-7/`, `tablet-10/`.
Captions are set in `design/store/make_screenshots.py` (`SHOTS`); raw 1080×2400 captures are in
`design/store/captures/1.2/`. Order: calm home → forgiving search → code screen → Ember background → settings
("Open source, no ads") → background gallery, Patterned filter ("A fresh look every day", added for 1.2.0).

To retake: install a `.dev` copy (`./gradlew :app:installDebug -PidSuffix=.dev`), skip setup, give it usage + location
access but **not calendar** (the owner's real events would show), set card 3 to Unlocks, Today to "With events", swap
any modded or private app off home, capture with `adb exec-out screencap -p`, then run
`python3 design/store/make_screenshots.py design/store/captures/<ver> design/store/screenshots/<ver> app/src/main/res/font/inter_variable.ttf`.
Never use the owner's own home for captures: it shows banking apps and real calendar entries.

---

# Play Console fields (everything else Play asks for)

Paste-ready answers, kept in step with `docs/PRIVACY.md`. Update this section whenever a release changes what leaves the phone.
Last checked for **1.2.0 (code 120)** on 2026-12-17 (listing text, screenshots, Data safety: nothing new leaves the phone; `SET_WALLPAPER` is a normal permission with no declaration).

## Release (Production / testing track → Create release)
- App bundle: `app/build/outputs/bundle/release/app-release.aab` (versionCode **120**, versionName **1.2.0**)
- Release name: `1.2.0`
- Release notes: the **1.2.0** block in `docs/PLAY_RELEASE_NOTES.md`
- Keep `app/build/outputs/mapping/release/mapping.txt` (Play takes it from the bundle; also archive a copy per release)

## Store listing (Grow → Store presence → Main store listing)
- App name, short description, full description: top of this file (rewritten 2026-12-17: keywords, open source)
- Graphics: icon `design/icon/play-store-512.png`, feature graphic `design/icon/feature-graphic-1024x500.png`
- Screenshots: `design/store/screenshots/1.2/` (see *Screenshots* above); replace all old ones
- Category: **Personalization** · Tags: launcher, home screen, minimal, digital wellbeing
- Website (optional field): `https://github.com/cypherab01/laminar-calm-minimal-launcher`
- Contact e-mail: required (also add it to `docs/PRIVACY.md`, which still has a placeholder)
- Privacy policy URL: the hosted `docs/PRIVACY.md` (**re-publish it**: updated 2026-12-14 for web suggestions)

## App content → Data safety
Overview answers:
- Does your app collect or share any of the required user data types? **Yes**
- Is all of the user data collected by your app encrypted in transit? **Yes** (HTTPS only)
- Do you provide a way for users to request that their data is deleted? **No** (nothing is stored off the phone; see note)
  Note: Play allows "No" here when no data is stored server-side; Laminar keeps nothing on any server it runs.
- Account creation: **No accounts**

Data types (only these two; tick nothing else):

| Data type | Collected | Shared | Ephemeral | Required / optional | Purpose |
|---|---|---|---|---|---|
| **Location → Approximate location** | Yes | Yes (Open-Meteo, to fetch weather) | Yes | Optional (only with location permission) | App functionality |
| **App activity → In-app search history** | Yes | Yes (Google, to fetch search suggestions) | Yes | Optional (Settings → Search → Web suggestions, **off by default**) | App functionality |

Why search counts: with suggestions on, text typed in Laminar's search goes to `suggestqueries.google.com`. Play treats sending
data to a third party as "shared" unless an exception applies; declaring it is the safe reading. Laminar sends no identifier with
either request and stores neither (search suggestions: in memory for the session only; weather: last result cached on the phone).

Not collected (leave unticked): personal info, financial info, health, messages, photos/videos, audio, files, calendar
(read on the phone only), contacts, app info and performance, device or other IDs, web browsing. "Installed apps" are read on the
phone only and never leave it, so they are not "collected" in Play's sense.

## App content → other declarations
- **Ads**: No ads
- **Content rating**: questionnaire → no user content, no violence etc. → Everyone
- **Target audience**: 13+ (not designed for children)
- **News app**: No · **Government app**: No · **Financial features**: None · **Health**: No
- **Accessibility API declaration**: unchanged since 1.0.1 (see `docs/RELEASE.md`); the full description above keeps the
  required "Accessibility service" section. Re-use the existing review video.
- **Sensitive permissions**: none new in 1.1.0. `REQUEST_DELETE_PACKAGES` (uninstall from the app list) and the others are
  unchanged; no `QUERY_ALL_PACKAGES` since 1.0.2.
- **Internet use** changed (web suggestions): no Play form for it, but the Data safety row above and the privacy policy cover it.
