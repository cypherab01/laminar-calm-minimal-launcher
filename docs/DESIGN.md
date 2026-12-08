# Laminar — Design language (v0.3)

Target look: **modern minimalist, iPhone-like glass, smooth motion**, in service of a **calm, minimal** launcher.
Status: **spec only**. Nothing here is implemented yet unless marked ✅. Implementation plan at the bottom.

Related: [SPEC.md](./SPEC.md) (behaviour) · [DEVELOPMENT.md](./DEVELOPMENT.md) (code) · [CLAUDE.md](./CLAUDE.md) (brief).

---

## 1. Principles
1. **Calm first.** The home page is mostly empty space. Every element has to earn its place; decoration never does.
2. **Content over chrome.** Time, date and apps are the content. Glass, borders and icons stay quiet around them.
3. **One layer of glass at a time.** No glass on glass (rule since v0.2.1, see SPEC → Layering rule).
4. **Type does the hierarchy**, not boxes. Size and weight separate things before a container does.
5. **Motion explains, never performs.** Animations show where something came from and where it went. Nothing loops on the home page.
6. **Smooth beats fancy.** If an effect cannot hold 60/120 fps on a mid-range phone, it is cut.

## 2. Layout & spacing
- **8dp grid**, 4dp for fine adjustments. Screen side margin **24dp**; gap between home sections **24dp**; inside panels **16dp**.
- Home keeps the v0.2 single-page structure (SPEC → Home page) but is visually lighter:
  - Date & weather and the clock become plain text on the background; glass only where text needs contrast
    (usage strip) or the thing is interactive (rows, media card).
  - The empty middle is intentional. The A–Z rail shows faint letters until touched.
- Touch targets ≥ 48dp, even where the visual is smaller.

## 3. Glass material
Three thicknesses, like iOS materials. All are **pure drawing** (gradient fill + hairline + optional highlight): no
real-time blur on the home page. The built-in mesh backgrounds are already soft, so panels read as frosted.

| Material | Used for | Dark fill (top → bottom) | Light fill (top → bottom) |
|---|---|---|---|
| `thin` | row slots, chips, search results, list highlight | white 10% → 6% | white 50% → 36% |
| `regular` | usage strip, dock, search field, media card | white 16% → 8% | white 62% → 44% |
| `thick` | settings sheet, setup cards, code screen, dialogs | `#1C1C1E` 78% → 70% | `#F2F2F7` 82% → 74% |

- **Edge**: 0.5–0.75dp hairline, vertical gradient white 40% → 6% (dark) / 90% → 25% (light).
- **Specular highlight** (`regular`/`thick` only): soft white radial glow, ~8% alpha, top-left, built once in `drawWithCache`.
- **Shadow**: only on floating things (search field, dock, sheets): one soft ambient shadow, ~24dp blur,
  black 18% (dark) / 8% (light), y +8dp. No shadows on in-flow cards.
- **Nested controls** inside glass: flat inset tint (`glassInset`, ✅ since v0.2.1), never another glass layer.
- **Real blur** only behind full-page overlays when the system wallpaper is used (Android 12+ window blur, ✅ since v0.2).

## 4. Shape
- **Continuous corners** (squircle-like, iOS smooth corners) instead of plain circular arcs: one `ContinuousShape`
  (cubic-curve path, cached per size) replaces `RoundedCornerShape` in `Radii`.
- Radii: sheet **32dp**, dock/panels **28dp**, cards **22dp**, rows/results **16dp**, chips **12dp**, buttons = full pill.
  Nested rule: inner radius = outer radius − padding.
- App icons keep the system adaptive-icon shape.

## 5. Colour
- **Neutral base**: content white / `#111111`; `muted` 60%, `faint` 36%.
- **One accent** per background, from its palette (Aurora → soft violet, Ocean → blue, Ember → coral,
  Graphite/Wallpaper → system blue). Used sparingly: selection, toggles on, caret.
- On states: filled `selected` (white in dark, near-black in light), as today.
- Backgrounds: keep the four mesh gradients, desaturated ~10–15% for calmer contrast.

## 6. Typography
- System sans (Roboto Flex where available). **Tabular numerals** (`fontFeatureSettings = "tnum"`) for every time,
  duration and temperature so digits do not jitter.

| Role | Size / weight / tracking | Where |
|---|---|---|
| Hero | 64sp / Light 300 / −1.5sp | clock on home, code on code screen |
| Title | 22sp / SemiBold / −0.4sp | date, sheet titles |
| Body | 16sp / Regular / 0 | events, list labels, search results |
| Caption | 13sp / Medium / 0 | weather, `in 27m`, settings footers |
| Micro | 11sp / SemiBold / +0.6sp, uppercase | section labels (`SCREEN TIME`, `TODAY`) |

- At most two weights in one screen region.

## 7. Iconography
- Rounded outlined Material Symbols for actions, 22dp, one stroke weight; filled variant only for on states.
- No coloured icons except app icons and the weather glyph.

---

## 8. Motion
Everything animates with **springs** (`spring()` / `Animatable` with velocity), not fixed-duration linear tweens.
Springs keep the momentum of the finger and can be interrupted mid-flight without a jump.

### 8.1 Motion tokens (`ui/theme/Motion.kt`)
| Token | dampingRatio / stiffness | Use |
|---|---|---|
| `Motion.press` | 0.80 / 1400 | press-in / release scale on anything tappable |
| `Motion.snappy` | 0.85 / 700 | toggles, selection highlight, segmented-control thumb |
| `Motion.smooth` | 0.92 / 380 | overlays open/close (search, app list, sheets), home recede |
| `Motion.gentle` | 1.00 / 200 | fades, widget appear/disappear, colour changes, background switch |
| `Motion.bouncy` | 0.65 / 500 | rail letter bubble only (the one playful element) |

Time-based crossfades (text swaps) use 220ms, easing `CubicBezier(0.2, 0, 0, 1)`.

### 8.2 Interactions
| Moment | Motion |
|---|---|
| Press any slot / button / result | scale → 0.94, alpha → 0.85 (`press`); springs back on release |
| Swipe up → search | **Finger-driven**: field and results follow the drag; home content recedes (scale 1 → 0.96, alpha 1 → 0) in proportion. On release, position **and** fling velocity decide open/close; finishes with `smooth` from the current velocity |
| Search results | Enter with fade + 8dp rise, 18ms stagger, max 6 staggered; re-ranking uses `animateItem()` so rows glide |
| Selected result changes | Highlight pill slides to the new row (`snappy`) |
| A–Z rail → app list | List fades in and scales 0.98 → 1 from the rail side (`smooth`); bubble follows the finger (`bouncy`); wave stays in draw phase ✅ |
| Close app list | Finger-driven pull-down with rubber-band resistance, then `smooth` |
| Settings (long-press) | Sheet rises from the bottom (`smooth`), home recedes to 0.94 behind it; drag down to dismiss |
| Predictive back (Android 14+) | Every overlay follows back-gesture progress (scale to 0.92, shift toward the edge), commits or cancels with `smooth` |
| Opening an app | Slot springs back; launch uses `ActivityOptions.makeScaleUpAnimation` from the icon bounds |
| Returning home | Home content settles 0.96 → 1 with `gentle` |
| Media card appears / leaves | Height + fade with `gentle` (the only layout animation on home) |
| Clock minute / usage change | Changed digits roll vertically (`AnimatedContent`) |
| Toggles (Wi-Fi, torch, …) | Fill crossfade + icon swap (`snappy`), light haptic |
| Code screen wrong code | Horizontal shake, damped spring (0.3 / 1500) from 12dp; new code rolls in |
| Background switch | Crossfade old → new mesh (`gentle`), both layers cached |

### 8.3 Haptics
- Rail letter change: clock tick ✅.
- Overlay commit (search / sheet opens): light `CONTEXT_CLICK`.
- Toggle, long-press menu: `CONFIRM` / `LONG_PRESS` (Android 11+), fallback `VIRTUAL_KEY`.
- Never on scroll.

### 8.4 Motion rules (performance)
- During gestures animate only **`graphicsLayer`** properties (scale, alpha, translation). No size/padding animation except the media card.
- Read animated values in **lambdas** (`graphicsLayer {}`, `offset {}`, `drawBehind {}`) so gestures do not recompose.
- One `Animatable<Float>` progress (0 closed → 1 open) per overlay; derive every other value from it.
- **No infinite animations** on the home page.
- Respect **Remove animations** (`ANIMATOR_DURATION_SCALE == 0`): snap to the end state, keep haptics.
- No hard-coded frame timings; check on 120Hz.

---

## 9. Code screen (restyled)
Decision 2026-12-08: the old mustard/brown look is dropped. Same behaviour (SPEC → Code screen), new look:
- Full-screen `thick` glass over the background, centred column.
- Micro label `A SHORT PAUSE`; app icon (56dp) + name (Title); `Xm today` (Caption, muted).
- The 4-digit code in Hero tabular numerals; typed digits shown as 4 soft dots that fill in.
- Keypad: 3×4 circular `thin` keys (72dp), iOS passcode style; `Not now` as a quiet text button.

---

## 10. Implementation plan (v0.3)
1. `ui/theme/Motion.kt` (tokens, `Modifier.pressScale()`, reduced-motion check) and `ContinuousShape`.
2. Theme: `thin/regular/thick` glass, highlight + shadow, accent per background, type scale + `tnum`.
3. Home: lighter widgets, hero clock, press feedback on rows.
4. Finger-driven search overlay + staggered / animated results.
5. App list open/close + pull-to-close; settings as a draggable sheet; home recede.
6. Predictive back for all overlays.
7. Code screen restyle.
8. App launch scale-up, background crossfade, digit roll.
9. Verify on device: 60Hz + 120Hz, light + dark, Remove animations on.
