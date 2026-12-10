# Laminar — design assets

Source files for the app icon and the Play Store graphics. Everything here is generated from
[`icon/generate_icon.py`](icon/generate_icon.py), so the app's icon and these files can't drift apart.

## The icon
Three white streamlines over the Aurora mesh (Laminar's default background). From top to bottom they
calm down: a wave, a gentle curve, then a straight line. That's turbulence settling into **laminar flow**,
the idea behind the name: calm, intentional phone use. The lines fade from 100% to 75% to 50% white,
like stacked layers of glass.

| File | What it is |
|---|---|
| `icon/icon-full.svg` | Full adaptive-icon canvas (108 × 108 units, incl. bleed). Start here when redesigning |
| `icon/icon-foreground.svg` | Foreground layer only (the lines), transparent background |
| `icon/icon-background.svg` | Background layer only (the mesh) |
| `icon/icon-monochrome.svg` | Android 13+ themed-icon layer (single colour; the system tints it) |
| `icon/preview-circle.svg` / `.png` | What a phone shows: the middle 72 × 72 units in a circle mask |
| `icon/play-store-512.svg` / `.png` | Play Store listing icon, 512 × 512 full square (Play applies the mask itself) |
| `icon/feature-graphic-1024x500.svg` / `.png` | Play Store feature graphic (wordmark in Inter, embedded in the SVG) |

### Constraints for a designer (Android adaptive icons)
- Canvas **108 × 108 dp**. Launchers show only the **middle 72 × 72** and mask it (circle, squircle, rounded square…).
  Keep the mark inside the central **66 dp circle** (safe zone).
- Separate **background** and **foreground** layers (launchers can move them apart for parallax).
- A **monochrome** layer for themed icons: one flat shape, no gradients or opacity.
- Colours: base `#0B1026`; glows violet `#6A55D6`, teal `#14A0B0`, magenta `#B8477F`; lines white.
- Typeface: **Inter** (`app/src/main/res/font/inter_variable.ttf`, SIL OFL).

### Changing it
Edit the geometry or colours at the top of `icon/generate_icon.py` and run, from the repo root:
```sh
python3 design/icon/generate_icon.py
```
This rewrites the SVGs here and the app drawables `app/src/main/res/drawable/ic_launcher_{background,foreground,monochrome}.xml`.
PNG exports are rendered with macOS Quick Look. On other systems, export the SVGs with any tool (Inkscape, Figma).
If a designer delivers new artwork instead, replace those three drawables (vector XML or PNG per density) and the store PNGs.

## store/
`make_screenshots.py`: turns 1080×2400 phone captures into Play Store screenshots with a caption over the Aurora gradient: phone 1080×1920, 7-inch tablet 1920×1080, 10-inch tablet 2560×1440. Usage and details: `docs/RELEASE.md` → Google Play checklist. Needs Pillow.

`make_review_video.py`: builds the Play "Accessibility prominent disclosure" review video (1080×1920) from three adb
`screenrecord` clips (`segA/B/C.mp4`) with a caption per scene, and mixes in optional per-scene narration MP3s
(`clips/audio/01.mp3`…). Scene timings are in `SEGMENTS` and match the 2026-12-09 recordings; re-record → re-time. Imports
`make_screenshots.py` for the gradient and font. Needs Pillow and ffmpeg.
