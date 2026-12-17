"""Builds Play Store screenshots from 1080x2400 phone captures.

Usage: python3 make_screenshots.py <captures dir> <out dir> <inter_variable.ttf>

Writes one sub-folder per Play Console slot:
  phone/      1080x1920 (9:16 portrait)  — required, 2–8, sides 320–3840 px
  tablet-7/   1920x1080 (16:9 landscape) — optional, up to 8, sides 320–3840 px
  tablet-10/  2560x1440 (16:9 landscape) — optional, up to 8, sides 1080–7680 px
Tablets are landscape because Laminar uses screenOrientation="nosensor" (a tablet's natural orientation).
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONT = None  # path to inter_variable.ttf; set from argv (or by an importing script)

# Captures for 1.2 live in design/store/captures/1.2 (taken 2026-12-17 on a Pixel, 1080x2400, a `.dev` copy with
# usage + location access but no calendar access, so no real events show). Order = order on Play.
SHOTS = [
    ("01-home.png", "A calm home screen", "Your day and your apps. Nothing else."),
    ("02-search.png", "Find any app fast", "Swipe up and type. Typos still work."),
    ("03-pause.png", "A short pause", "Type a code before apps that steal your time."),
    ("04-home-ember.png", "Make it yours", "Glass backgrounds, AD and BS dates."),
    ("05-settings.png", "Open source, no ads", "No account, no tracking. Code on GitHub."),
    ("06-backgrounds.png", "A fresh look every day", "Endless backgrounds. Your wallpaper too."),
]

TARGETS = [
    ("phone", 1080, 1920),
    ("tablet-7", 1920, 1080),
    ("tablet-10", 2560, 1440),
]

INK = (17, 17, 17)
MUTED = (85, 85, 95)


def font(size, weight, opsz=32):
    f = ImageFont.truetype(FONT, size)
    f.set_variation_by_axes([opsz, weight])  # Inter axes: optical size, weight
    return f


def aurora(w, h):
    """Soft lavender → blue → pink mesh, close to the app's Aurora background."""
    gw, gh = (54, 96) if h >= w else (96, 54)
    small = Image.new("RGB", (gw, gh))
    px = small.load()
    blobs = [((0.15, 0.10), (205, 200, 245)), ((0.90, 0.30), (200, 225, 240)),
             ((0.20, 0.75), (240, 205, 228)), ((0.85, 0.95), (245, 215, 235))]
    for y in range(gh):
        for x in range(gw):
            u, v = x / (gw - 1), y / (gh - 1)
            tw, acc = 0.0, [0.0, 0.0, 0.0]
            for (bx, by), c in blobs:
                wgt = 1.0 / (((u - bx) ** 2 + (v - by) ** 2) + 0.02) ** 1.6
                tw += wgt
                for i in range(3):
                    acc[i] += c[i] * wgt
            px[x, y] = tuple(int(a / tw) for a in acc)
    return small.resize((w, h), Image.BICUBIC).filter(ImageFilter.GaussianBlur(min(w, h) / 36))


def rounded_mask(size, r):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), r, fill=255)
    return m


def wrap(draw, text, f, max_w):
    lines, line = [], ""
    for word in text.split():
        trial = f"{line} {word}".strip()
        if draw.textlength(trial, font=f) <= max_w or not line:
            line = trial
        else:
            lines.append(line)
            line = word
    lines.append(line)
    return lines


def place_phone(canvas, shot_src, x, y, sh):
    """Pastes the capture at (x, y), [sh] px tall, with rounded corners, a bright edge and a soft shadow."""
    w, h = canvas.size
    sw = round(shot_src.width * sh / shot_src.height)
    shot = shot_src.resize((sw, sh), Image.LANCZOS)
    radius = round(sh * 0.037)
    edge = max(4, round(sh * 0.005))

    shadow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    off = round(sh * 0.012)
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + off, x + sw, y + sh + off), radius, fill=(40, 30, 70, 70))
    canvas = Image.alpha_composite(canvas, shadow.filter(ImageFilter.GaussianBlur(sh * 0.022)))

    frame = Image.new("RGBA", (sw + 2 * edge, sh + 2 * edge), (0, 0, 0, 0))
    ImageDraw.Draw(frame).rounded_rectangle((0, 0, sw + 2 * edge - 1, sh + 2 * edge - 1), radius + edge,
                                            fill=(255, 255, 255, 150))
    canvas.alpha_composite(frame, (x - edge, y - edge))
    canvas.paste(shot, (x, y), rounded_mask((sw, sh), radius))
    return canvas, sw


def portrait(bg, shot, title, sub):
    w, h = bg.size
    canvas = bg.convert("RGBA")
    d = ImageDraw.Draw(canvas)
    tf, sf = font(round(w * 0.070), 650), font(round(w * 0.035), 420, 20)
    for text, f, y, fill in ((title, tf, h * 0.0625, INK), (sub, sf, h * 0.1156, MUTED)):
        d.text(((w - d.textlength(text, font=f)) / 2, y), text, font=f, fill=fill)
    sh = round(h * 0.797)
    sw = round(shot.width * sh / shot.height)
    canvas, _ = place_phone(canvas, shot, (w - sw) // 2, h - sh - round(h * 0.031), sh)
    return canvas


def landscape(bg, shot, title, sub):
    """Caption on the left half, the phone capture on the right."""
    w, h = bg.size
    canvas = bg.convert("RGBA")
    sh = round(h * 0.86)
    sw = round(shot.width * sh / shot.height)
    px = round(w * 0.62 - sw / 2)
    canvas, _ = place_phone(canvas, shot, px, (h - sh) // 2, sh)

    d = ImageDraw.Draw(canvas)
    left, text_w = round(w * 0.08), round(px - w * 0.14)
    tf, sf = font(round(h * 0.085), 650), font(round(h * 0.040), 420, 20)
    t_lines, s_lines = wrap(d, title, tf, text_w), wrap(d, sub, sf, text_w)
    t_lh, s_lh = tf.size * 1.12, sf.size * 1.35
    block = len(t_lines) * t_lh + h * 0.03 + len(s_lines) * s_lh
    y = (h - block) / 2
    for line in t_lines:
        d.text((left, y), line, font=tf, fill=INK)
        y += t_lh
    y += h * 0.03
    for line in s_lines:
        d.text((left, y), line, font=sf, fill=MUTED)
        y += s_lh
    return canvas


def main():
    global FONT
    src, out_root, FONT = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
    for folder, w, h in TARGETS:
        out_dir = out_root / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        bg = aurora(w, h)
        for i, (name, title, sub) in enumerate(SHOTS, 1):
            shot = Image.open(src / name).convert("RGB")
            canvas = (portrait if h > w else landscape)(bg, shot, title, sub)
            slug = "-".join("".join(c for c in word if c.isalnum()) for word in title.lower().split())
            out = out_dir / f"laminar-{i:02d}-{slug}.png"
            canvas.convert("RGB").save(out, optimize=True)
            print(f"{folder}/{out.name}", canvas.size, round(out.stat().st_size / 1024), "KB")


if __name__ == "__main__":
    main()
