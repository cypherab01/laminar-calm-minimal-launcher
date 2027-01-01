# Laminar — Releasing

## Build
```sh
./gradlew :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk   → share with friends (sideload)
./gradlew :app:bundleRelease     # app/build/outputs/bundle/release/app-release.aab → upload to Google Play
```
Before every release: bump `versionCode` (+1 or more, never reuse) and `versionName` in `app/build.gradle.kts`,
add a `docs/CHANGELOG.md` entry, paste the **Next release** block of [PLAY_RELEASE_NOTES.md](./PLAY_RELEASE_NOTES.md) into the Play release notes (then retitle it with the version), and run `./gradlew :app:testDebugUnitTest :app:lintDebug`.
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

## Cutting a release
**Only when the owner says to release.** Until then every change goes under **Unreleased** in `docs/CHANGELOG.md`,
**Next release** in `docs/PLAY_RELEASE_NOTES.md`, and `versionName`/`versionCode` stay as they are. Released so far:
**1.1.0 (code 110)**, on GitHub (tag `v1.1.0`, asset `app-release.apk`) and on Google Play since 2026-12-14;
**1.2.0 (code 120)**, cut 2026-12-17 (tag `v1.2.0`).

When the owner says go:
1. Pick the version with the owner (next after 1.1.0; the screenshots and listing were prepared as **1.2**). Bump
   `versionName` and `versionCode` (e.g. 1.2.0 / 120) in `app/build.gradle.kts`.
2. `docs/CHANGELOG.md`: retitle **Unreleased** to `## <version> — <date>`, drop dev-only lines from it if wanted, and start a
   new empty **Unreleased** above.
3. `docs/PLAY_RELEASE_NOTES.md`: retitle **Next release** to the version (≤ 500 chars) and start a new empty one.
4. `design/store/play-listing.md`: update the *Play Console fields* "Last checked" line, Data safety if anything new leaves
   the phone, and paste the listing text + `design/store/screenshots/<ver>/` if they changed.
5. Build, test and try the release build on a phone (below), commit `release: <version> (code <n>)`, tag `v<version>`, push
   both.
6. GitHub release from the tag: title `<code> (<version>)` like 1.1.0, body = the CHANGELOG entry grouped as before
   (**New & Improved**, **Home Screen & Apps**, …), asset `app-release.apk`. Upload the `.aab` to Play with the Play notes.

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
Every field Play asks for (release, listing, Data safety, declarations) is answered in `design/store/play-listing.md` →
*Play Console fields*; this list is the order to do it in.
- [ ] Developer account. **Personal accounts created after Nov 2023 must run a closed test with at least 12 testers
      for 14 days** before they can publish to production. Start that early.
- [ ] Create the app, upload `app-release.aab`, enable Play App Signing.
- [ ] Store listing: icon `design/icon/play-store-512.png`, feature graphic `design/icon/feature-graphic-1024x500.png`,
      at least 2 phone screenshots, short + full description (paste-ready, with counts and the keyword reasoning, in
      `design/store/play-listing.md`). Current screenshots: `design/store/screenshots/1.2/`; how to retake them safely
      (a `.dev` copy, no real calendar) is in play-listing.md → *Screenshots*. Capture on the phone (1080×2400), then
      `python3 design/store/make_screenshots.py <captures dir> <out dir> app/src/main/res/font/inter_variable.ttf`
      writes `phone/` 1080×1920 (9:16, required, 2–8), `tablet-7/` 1920×1080 and `tablet-10/` 2560×1440 (16:9 landscape,
      optional, up to 8 each; 10-inch sides must be 1080–7680 px). Tablets are landscape because `screenOrientation="nosensor"`
      runs Laminar in a tablet's natural (landscape) orientation. Tablet images frame the phone capture; real tablet captures
      would be better for tablet listings. Chromebook screenshots are optional and not made.
- [ ] **Privacy policy URL**: host `docs/PRIVACY.md` (e.g. GitHub Pages) and fill in the contact e-mail first.
- [ ] **Data safety**: paste-ready answers in `design/store/play-listing.md` → *Play Console fields*. Since 1.1.0: approximate
      location → Open-Meteo (optional) only. Versions up to 1.2.0 also sent in-app search history → Google (web suggestions); untick it once
      the next release is live. Ephemeral, not linked to identity, HTTPS. Nothing sold. Update that section with every release.
- [ ] **Permission declarations** Play will ask about:
  - `QUERY_ALL_PACKAGES`: **removed in 1.0.2** (Play asked for a declaration + video). Laminar declares a `<queries>` intent
    for `MAIN`/`LAUNCHER` instead, which is all a launcher needs and needs no declaration. If Play still shows the
    QUERY_ALL_PACKAGES form, an older bundle (1.0.0/1.0.1) is still in a track: upload 1.0.2 so it replaces them.
  - **Store listing text** lives in `design/store/play-listing.md`. Its long description **must** keep the "Accessibility
    service" section: Play rejected the first submission (2026-12-10) because the description didn't mention the API.
  - **Accessibility API**: declare the use (lock screen + open notification shade, which launchers commonly do). Play requires
    the in-app prominent disclosure and a short **video** of the flow (Play asked for it on the 1.0.0 submission; 1.0.1 added
    the disclosure on every path: setup card, Settings row, double-tap / Lock dialog, all with Agree / Not now). The video is
    built by `design/store/make_review_video.py`; clips, screenshots and the ElevenLabs narration script (`NARRATION.md`) are in
    a private folder on the owner's machine (outside the repo, not shared); record on a clean install: setup → disclosure → Agree → enable → double-tap
    locks, plus double-tap with the service off showing the dialog. Upload as an unlisted YouTube link. `isAccessibilityTool` is not set because Laminar isn't an accessibility tool. This is the most likely review
    question. If it's rejected, the fallback is device-admin lock (`lockNow`, but that disables fingerprint unlock once) or
    dropping double-tap-to-lock.
  - `PACKAGE_USAGE_STATS`, notification listener, `WRITE_SETTINGS`, `REQUEST_DELETE_PACKAGES`: explain them in the listing/declarations as in the privacy policy.
- [ ] Content rating questionnaire (no user content, no ads): expect "Everyone".
- [ ] Target audience: 13+ / adults. Category: Personalization.
- [ ] Contact details, then roll out internal → closed → production.
