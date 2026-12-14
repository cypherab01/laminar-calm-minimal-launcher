# Google Play listing text (en-US)

Kept here so the listing, the in-app disclosure (`ACCESSIBILITY_DISCLOSURE`), `docs/PRIVACY.md` and the Play
Accessibility declaration say the same thing. Play rejected 1.0.x on 2026-12-10 because the long description didn't
mention the AccessibilityService API; the "Accessibility service" section below is the fix.

## App name (≤30)
Laminar: Calm Launcher

## Short description (≤80)
A calm, minimal home screen: your day, your apps, and nothing to distract you.

## Full description (≤4000)

Laminar is a calm, minimal home screen for Android. It shows what matters today, keeps your apps one swipe away, and leaves out the noise.

YOUR DAY AT A GLANCE
• Date header, in AD or Bikram Sambat (BS)
• Three glance cards you choose: weather, screen time, unlocks, longest break, battery, next alarm or a world clock
• Today card with what's left of your calendar day, including Google Calendar events
• Now-playing card with play and pause for your music or podcasts

YOUR APPS, YOUR WAY
• A home grid with 4 to 7 apps per row, with or without labels
• A dock for up to 6 favourite apps; pick your home and dock apps in one go
• Swipe up to search every app, or browse the A–Z list; press Enter to open the top result or search the web
• Forgiving search: "fce" finds Facebook and small typos still find the app
• Optional Google search suggestions (off unless you turn them on)
• Hold any app and drag it onto home, into the dock, or to the top to remove it (with Undo), see app info or uninstall
• Quick toggles on home: Wi-Fi, mobile data, auto-brightness, flashlight and lock screen

A PREMIUM GLASS LOOK
• Eight built-in backgrounds (Aurora, Ocean, Ember, Graphite, Midnight, Dusk, Bloom, Sage), each with its own accent colour, in light and dark
• Liquid-glass cards and dock with soft highlights, smooth spring animations
• Or use your own wallpaper with frosted glass

A SHORT PAUSE BEFORE DISTRACTING APPS
• Mark any app to ask for a short code before it opens, so opening it becomes a choice instead of a habit
• See how many minutes you've already spent in it today

GESTURES
• Swipe up: search and all apps
• Swipe down: notifications
• Double-tap empty space: lock the screen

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
• Usage access: screen time, longest break and per-app minutes
• Calendar: the Today card
• Approximate location: local weather
• Notification access: finding what's playing for the music card (notification contents are not read)
• Accessibility: lock screen and notification shade only, as described above
• Modify system settings: the auto-brightness toggle

Set Laminar as your home app and enjoy a quieter phone.

---

# Play Console fields (everything else Play asks for)

Paste-ready answers, kept in step with `docs/PRIVACY.md`. Update this section whenever a release changes what leaves the phone.
Last checked for **1.1.0 (code 110)**.

## Release (Production / testing track → Create release)
- App bundle: `app/build/outputs/bundle/release/app-release.aab` (versionCode **110**, versionName **1.1.0**)
- Release name: `1.1.0`
- Release notes: the **1.1.0** block in `docs/PLAY_RELEASE_NOTES.md` (497 / 500)
- Keep `app/build/outputs/mapping/release/mapping.txt` (Play takes it from the bundle; also archive a copy per release)

## Store listing (Grow → Store presence → Main store listing)
- App name, short description, full description: top of this file (full description updated for 1.1.0)
- Graphics: icon `design/icon/play-store-512.png`, feature graphic `design/icon/feature-graphic-1024x500.png`
- Screenshots: `design/store/make_screenshots.py` (see `docs/RELEASE.md`). 1.1.0 changed the look: retake at least one home
  screenshot with a new background (e.g. Midnight or Dusk) and one of search with a forgiving match (`fce` → Facebook)
- Category: **Personalization** · Tags: launcher, home screen, minimal, digital wellbeing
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
