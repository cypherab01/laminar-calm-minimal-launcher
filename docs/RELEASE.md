# Laminar — Releasing

## Build
```sh
./gradlew :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk   → share with friends (sideload)
./gradlew :app:bundleRelease     # app/build/outputs/bundle/release/app-release.aab → upload to Google Play
```
Before every release: bump `versionCode` (+1 or more, never reuse) and `versionName` in `app/build.gradle.kts`,
add a `docs/CHANGELOG.md` entry, and run `./gradlew :app:testDebugUnitTest :app:lintDebug`.
Release builds use R8 (`optimization { enable = true }`) and are about 2 MB.

## Signing (upload key)
- Key: `~/keystores/laminar-upload.jks` (alias `laminar-upload`, RSA 4096, valid ~27 years).
- Passwords: `keystore.properties` at the repo root. **Never commit it** (it's in `.gitignore`, as are `*.jks` / `*.keystore`).
- Without `keystore.properties`, release builds come out unsigned (useful on CI or another machine).
- **Back up both files** (password manager + offline copy). Sideloaded installs can only be updated by an APK signed with
  the same key. On Play, enable **Play App Signing**: Google holds the real app-signing key and this file is only the
  *upload* key, which can be reset through Play support if it's ever lost.

## Giving it to friends
Send `app-release.apk`. They must allow "Install unknown apps" for the app they open it with, then press Home and pick **Laminar**.
Updates install over the top as long as they're signed with the same key and have a higher `versionCode`.
Better: a Play **internal testing** track (up to 100 testers by e-mail; updates arrive through Play).

## Google Play checklist
- [ ] Developer account. **Personal accounts created after Nov 2023 must run a closed test with at least 12 testers
      for 14 days** before they can publish to production. Start that early.
- [ ] Create the app, upload `app-release.aab`, enable Play App Signing.
- [ ] Store listing: icon `design/icon/play-store-512.png`, feature graphic `design/icon/feature-graphic-1024x500.png`,
      at least 2 phone screenshots (take on a device: home, search, settings), short + full description.
- [ ] **Privacy policy URL**: host `docs/PRIVACY.md` (e.g. GitHub Pages) and fill in the contact e-mail first.
- [ ] **Data safety**: no data shared or sold; approximate location is sent to Open-Meteo for weather (processed
      ephemerally, optional, not linked to identity); everything else stays on the device. Encryption in transit: yes (HTTPS).
- [ ] **Permission declarations** Play will ask about:
  - `QUERY_ALL_PACKAGES`: core purpose is a **launcher** (an approved use case).
  - **Accessibility API**: declare the use (lock screen + open notification shade, which launchers commonly do). Play requires
    the in-app prominent disclosure (the setup-guide card explains it before opening settings) and usually a short **video**
    of the flow. `isAccessibilityTool` is not set because Laminar isn't an accessibility tool. This is the most likely review
    question. If it's rejected, the fallback is device-admin lock (`lockNow`, but that disables fingerprint unlock once) or
    dropping double-tap-to-lock.
  - `PACKAGE_USAGE_STATS`, notification listener, `WRITE_SETTINGS`, `REQUEST_DELETE_PACKAGES`: explain them in the listing/declarations as in the privacy policy.
- [ ] Content rating questionnaire (no user content, no ads): expect "Everyone".
- [ ] Target audience: 13+ / adults. Category: Personalization.
- [ ] Contact details, then roll out internal → closed → production.
