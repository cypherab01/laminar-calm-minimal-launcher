# Laminar — Releasing

## Build
```sh
./gradlew :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk   → share with friends (sideload)
./gradlew :app:bundleRelease     # app/build/outputs/bundle/release/app-release.aab → upload to Google Play
```
Before every release: bump `versionCode` (+1 or more, never reuse) and `versionName` in `app/build.gradle.kts`,
add a `docs/CHANGELOG.md` entry, and run `./gradlew :app:testDebugUnitTest :app:lintDebug`.
Release builds use **full** R8 (`optimization { enable = true }`) and are about 1.8 MB. Don't add `packageScope`
(R8 partial mode): in 1.0.0 it moved a package-private kotlin-stdlib class (`CollectionsKt__MutableCollectionsJVMKt`) out
of its package and the app crashed at startup with `IllegalAccessError`. The app's only reflection targets a framework class.

### Always try the release build on a phone before sharing it
Debug builds don't run R8, so they can't catch problems like that. A phone with the debug build can't install the release
over it (different signing key), and uninstalling would wipe the layout. Instead, install a side-by-side copy: temporarily add
`applicationIdSuffix = ".rtest"` to the `release` block, run `assembleRelease`, `adb install` it, try it, then
`adb uninstall com.cypherab01.laminar.rtest` and revert the line. Note that installing any extra launcher makes Android
forget the default home app, so press Home and pick Laminar again afterwards. Crash logs: `adb logcat -b crash`. Decode
obfuscated stack traces with `app/build/outputs/mapping/release/mapping.txt` (keep it for every release you ship; Play does this automatically).

## Signing (upload key)
- Key: `~/keystores/laminar-upload.jks` (alias `laminar-upload`, RSA 4096, PKCS12, CN=Laminar, valid ~27 years).
  **Current key created 2026-12-09** on the Linux workstation; certificate SHA-256
  `F0:B3:D3:10:31:9F:61:CA:B9:42:06:34:2B:E2:88:4F:EA:1B:44:3A:CF:F9:DF:DF:15:7D:74:0C:A5:3A:98:47`.
  An earlier key (on the Mac, `/Users/cypherab01/keystores/`) was never used for a shared or published build and is
  **retired**: delete it so it can't be confused with this one. Its old `keystore.properties` is kept only as
  `~/keystores/keystore.properties.old-mac-key.bak` (delete it too once the Mac copy is gone).
- Passwords: `keystore.properties` at the repo root. **Never commit it** (it's in `.gitignore`, as are `*.jks` / `*.keystore`).
- Without `keystore.properties`, release builds come out unsigned (useful on CI or another machine).
- Testing an unsigned release on a phone: `zipalign -p 4` it, then `apksigner sign --ks ~/.android/debug.keystore`
  (pass `android`, alias `androiddebugkey`). R8 output doesn't depend on the key, so this is a valid crash test; never share that copy.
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
