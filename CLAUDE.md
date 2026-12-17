# Laminar (Android launcher): instructions for Claude

Start every session by reading, in order:
1. `docs/SPEC.md`: what the app does, the decisions log, known limitations, backlog.
2. `docs/DEVELOPMENT.md`: build commands, architecture, code layout, conventions, verification status.
3. `docs/DESIGN.md`: design language and motion rules (v0.3 on).
4. `docs/CHANGELOG.md`: what changed recently.

`docs/CLAUDE.md` is the brief. The repo is public (GPL-3.0): never commit private files (IDE state, release output, personal screenshots or data).

## Keep the docs current (required)
Every piece of work must leave the docs accurate enough that the next session can continue without this one's context:
- Behaviour or UX change → update the relevant section of `docs/SPEC.md`. New user decision → add a row to its decisions log.
- New/moved files, new conventions → update `docs/DEVELOPMENT.md`.
- Every shipped change → add a line under **Unreleased** in `docs/CHANGELOG.md`. **Never bump the version, tag or cut a release until the user says to release**; then follow `docs/RELEASE.md` → *Cutting a release* (1.1.0 is the only release so far).
- User-facing change → add a line to **Next release** in `docs/PLAY_RELEASE_NOTES.md` (paste-ready Play "What's new", ≤500 chars; update the count).
- Anything not verified on a device → say so in DEVELOPMENT.md → Verification status.
- Move finished backlog items out of the SPEC backlog; add newly deferred ideas to it.

## Working rules
- Always weigh performance (the home screen must stay smooth): see DEVELOPMENT.md → Conventions → Performance.
- Ask the user when a requirement is genuinely ambiguous; record the answer in the SPEC decisions log.
- Verify with `./gradlew :app:assembleDebug :app:testDebugUnitTest` (and `:app:lintDebug` for bigger changes).
- Git: commit only when asked. Author is the user's configured git identity only. **No `Co-Authored-By` or any AI attribution** in commits or PRs.
