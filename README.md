# Laminar: calm, minimal launcher for Android

Laminar is a minimal home screen that shows what matters today, keeps every app one swipe away and leaves out the
noise. Glass cards, spring animations, a short pause before the apps that steal your time, and nothing that tracks you.

<a href="https://play.google.com/store/apps/details?id=com.cypherab01.laminar">Get it on Google Play</a>

<p>
  <img src="design/store/screenshots/1.2/phone/laminar-01-a-calm-home-screen.png" width="19%" alt="Calm home screen">
  <img src="design/store/screenshots/1.2/phone/laminar-02-find-any-app-fast.png" width="19%" alt="Forgiving app search">
  <img src="design/store/screenshots/1.2/phone/laminar-03-a-short-pause.png" width="19%" alt="Code screen before an app">
  <img src="design/store/screenshots/1.2/phone/laminar-04-make-it-yours.png" width="19%" alt="Ember background">
  <img src="design/store/screenshots/1.2/phone/laminar-05-open-source-no-ads.png" width="19%" alt="Settings">
</p>

## What it does
- **Your day at a glance**: the date in AD or Bikram Sambat (BS), with the other calendar beside it; three glance cards
  you choose (weather, screen time, unlocks, longest break, battery, next alarm, world clock); a Today card with what's
  left on your calendar (always, or only when there's something); a now-playing card.
- **Your apps**: a 4–7 column home grid and a dock, chosen in one picker. Swipe up to search every app; typos and
  shorthand still match (`fce` → Facebook). Hold and drag to move, remove (with Undo), see app info or uninstall.
  An optional Google search bar sits above the dock. Hide the apps you'd rather not see, behind your phone's fingerprint or PIN.
- **Less phone**: see how often you've opened each app today, and set a daily limit that holds until tomorrow.
- **A short pause**: mark any app to ask for a short code before it opens, and see your minutes in it today.
- **Calm motion**: Pixel-style home motion when apps open and close, on unlock and on double-tap lock.
- **Private**: no account, no ads, no analytics. Only one optional thing leaves the phone: approximate location for
  weather (Open-Meteo). See [PRIVACY.md](docs/PRIVACY.md).

## Build
Android Studio or the command line, JDK 17+:
```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:installDebug -PidSuffix=.dev   # a debug copy next to the Play build
```
Then press Home and pick Laminar. Release signing and the Play checklist: [docs/RELEASE.md](docs/RELEASE.md).

## Docs
- [docs/SPEC.md](docs/SPEC.md): what the app does, decisions log, backlog
- [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md): architecture, code layout, conventions, verification status
- [docs/DESIGN.md](docs/DESIGN.md): design language and motion
- [docs/CHANGELOG.md](docs/CHANGELOG.md): what changed
- [design/store/play-listing.md](design/store/play-listing.md): Play listing text, keywords, screenshots

## Contributing
Issues and pull requests are welcome. Keep the home screen calm and fast: read the performance rules in
[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) first.

## License
Laminar is free software under the [GNU General Public License v3.0](LICENSE). The bundled Inter font is under the
[SIL Open Font License](docs/licenses/Inter-OFL.txt).
