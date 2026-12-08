# Changelog

## Unreleased (v0.3 design, docs only)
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
