# Laminar — Design language (v0.3)

Target look: **modern minimalist, iPhone-like glass, smooth motion**, in service of a **calm, minimal** launcher.
Status: **partly implemented in v0.3.0** (marked ✅). Implementation plan at the bottom.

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
- Home (SPEC → Home page) ✅ v0.3.0: no date header; a **bento row of three glance tiles** (radius 24dp, 112dp tall,
  10dp gaps), Today card, media card, pinned-app grid (4–7 columns per Settings, bottom-aligned), rows. Side margin 20dp.
  - Glance tile anatomy: 14dp icon + Micro label → big Light value with **digits large, units at 0.55em** (auto-shrinks to fit) → Caption.
  - The free space above the rows belongs to the user's pinned apps; with none pinned it stays empty except a faint hint.
  - The A–Z rail is gone (decision 2026-12-08). Above the cards: weekday (30sp SemiBold) + Nepali date (17sp muted) ✅ v0.4.0.
  - Today card edit mode (removed in v0.9.2) ✅ v0.7.1: 1.5dp accent outline + 36×4dp accent pill 5dp above the bottom edge; tap animates width
    1 ↔ 0.5 with `Motion.snappy` (no drag resize: it made the grid shift under the finger).
  - Home grid rows ✅ v0.6.1: min 78dp, stretched to fill the free space (max 104dp); 54dp icons, centred in the cell.
    With labels (1.0.2): min 96dp / max 116dp, label 6dp below the icon.
  - No fixed slots ✅ v0.5.0: nothing is drawn for empty space (no "+" circles). Drop preview = **ghost**: rounded square
    (radius 30% of icon), content 10% fill + 1.5dp content-45% outline, with the icon at 78% size and 35% alpha.
  - Drag and drop ✅ v0.4.0: lifted icon 64dp at 1.12× with 12dp shadow, floating above the finger; neighbours glide with a
    spring (0.8 / 500); "Remove" glass pill at the top turns red and grows when hovered; dragged icon shrinks to 0.85× over it.
- Touch targets ≥ 48dp, even where the visual is smaller.

## 3. Glass material
Three thicknesses, like iOS materials. All are **pure drawing** (gradient fill + hairline + optional highlight): no
real-time blur on the home page. The built-in mesh backgrounds are already soft, so panels read as frosted.

| Material | Used for | Dark fill (top → bottom) | Light fill (top → bottom) |
|---|---|---|---|
| `thin` | row slots, chips, search results, list highlight | white 10% → 6% | white 50% → 36% |
| `regular` | usage strip, dock, search field, media card | white 16% → 8% | white 62% → 44% |
| `thick` | settings sheet, setup cards, code screen, dialogs | `#1C1C1E` 78% → 70% | `#F2F2F7` 82% → 74% |

- **Edge** ✅ 2026-12-14 (liquid glass): 0.75dp hairline, diagonal gradient: bright at the top-left, dim along the sides, catching
  the light again (55%) at the bottom-right, like light through a thick pane.
- **Lens highlight** ✅ 2026-12-14: white 7% (dark) / 16% (light) → 0 over the top 45% (max 36dp) of every glass surface.
- **Specular highlight**: soft white radial glow from the top-left, built once in `drawWithCache` ✅ (on every `glass()` today: 10% dark / 22% light).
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
- ✅ 2026-12-14: accent per background lives in `MeshPalette.accent` (Midnight → periwinkle, Dusk → apricot, Bloom → rose, Sage → mint;
  darker variants in light mode).
- Backgrounds ✅ 2026-12-14: eight mesh gradients (Aurora, Ocean, Ember, Graphite + Midnight, Dusk, Bloom, Sage). The new four use a
  4-blob iOS 26-style layout (bloom near the top, colour down the sides); all get a faint diagonal sheen and a slightly darker bottom.
- Generated backgrounds ✅ 2026-12-17: endless, drawn from a number (`generatedPalette`). Same rules as the presets (deep and soft in
  dark, pale in light, luma-capped per hue, lit top, quiet middle); about half add a faint pattern (waves, rings or dunes) that must
  never compete with the clock or labels. Accent from the scheme's second hue; yellow leans to amber so it never goes olive.
  Picking: previews are phone-shaped (screen proportions), never tiny circles; the gallery only shows clearly different ones.

## 6. Typography
- **Inter** (v0.10, bundled variable font; weights via the `wght` axis). **Tabular numerals** (`fontFeatureSettings = "tnum"`) for every time,
  duration and temperature so digits do not jitter (✅ on glance tiles and event times).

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
- **App icon (1.0.0)**: three white streamlines over the Aurora mesh, calming from a wave to a straight line (100/75/50 % white).
  Mark scaled to ~0.7 of the canvas so it sits well inside the 66dp safe zone. Themed-icon layer included. Source: `design/icon/generate_icon.py`, see `design/README.md`.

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
| `Motion.bouncy` | 0.65 / 500 | reserved for one playful element (was the rail bubble) |

Time-based crossfades (text swaps) use 220ms, easing `CubicBezier(0.2, 0, 0, 1)`.

### 8.2 Interactions
| Moment | Motion |
|---|---|
| Press any slot / button / result | scale → 0.94, alpha → 0.85 (`press`); springs back on release ✅ (slots, home apps, glance tiles, Today, events, media) |
| Swipe up → search (v0.4 ✅ partly: opens mid-swipe, keyboard first, then fade + 48dp rise with `smooth`; not yet finger-driven) | **Finger-driven**: field and results follow the drag; home content recedes (scale 1 → 0.96, alpha 1 → 0) in proportion. On release, position **and** fling velocity decide open/close; finishes with `smooth` from the current velocity |
| Search results | Enter with fade + 8dp rise, 18ms stagger, max 6 staggered; re-ranking uses `animateItem()` so rows glide |
| Selected result changes | Highlight pill slides to the new row (`snappy`) |
| Settings (Laminar Settings entry) | Sheet rises from the bottom (`smooth`), home recedes to 0.94 behind it; drag down to dismiss |
| Predictive back (Android 14+) | Every overlay follows back-gesture progress (scale to 0.92, shift toward the edge), commits or cancels with `smooth` |
| Opening an app | Slot springs back; home **content** scales 1 → 0.92 and fades out (`smooth`, Pixel's numbers) behind the opening window; launch also asks for `ActivityOptions.makeScaleUpAnimation` from the icon bounds ✅ (Android 17 on a Pixel ignores that request and plays its own slide: only Laminar's own content moves there) |
| Overlay opens / closes | Home recedes: alpha 1 → 0, scale 1 → 0.94 (`smooth`) ✅ |
| Returning home | Home content scales 0.92 → 1 and fades in with `gentle` ✅ (only after home was fully hidden, i.e. `onStop`) |
| Unlocking to home | Content rises 32dp → 0 while scaling 0.94 → 1 and fading in (`smooth`), starting as the lock screen leaves |
| Double-tap to lock | Content sinks to 0.96 and fades (180ms, fast-out) before the screen goes off; comes back if it didn't lock |
| Close app → icon, power button | Not possible for a third-party launcher (system-only permission); the system draws those |
| Media card appears / leaves | Height + fade (the only layout animation on home) ✅ |
| Clock minute / usage change | Changed digits roll vertically (`AnimatedContent`) |
| Toggles (Wi-Fi, torch, …) | Fill crossfade + icon swap (`snappy`), light haptic |
| Code screen wrong code | Horizontal shake, damped spring (0.3 / 1500) from 12dp; new code rolls in |
| Background switch | Crossfade old → new mesh (`gentle`), both layers cached |

### 8.3 Haptics
- Long-press anything: `LongPress` ✅ (via `pressable`).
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
1. ✅ `ui/theme/Motion.kt` (tokens, `Modifier.pressable()`; Compose already honours Remove animations). Open: `ContinuousShape`.
2. Theme: ✅ specular highlight, ✅ `tnum`. Open: `thin/regular/thick` split, shadow, accent per background, type scale.
3. ✅ Home: glance tiles, pinned-app grid, press feedback, recede/settle.
4. Finger-driven search overlay + staggered / animated results.
5. Settings as a draggable sheet.
6. Predictive back for all overlays.
7. Code screen restyle.
8. App launch scale-up, background crossfade, digit roll.
9. Verify on device: 60Hz + 120Hz, light + dark, Remove animations on.
