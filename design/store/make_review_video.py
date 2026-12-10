#!/usr/bin/env python3
"""
Builds the Google Play "Accessibility prominent disclosure" review video from adb screen recordings.

    python3 make_review_video.py <clips dir> <out dir> <inter_variable.ttf>

<clips dir> holds segA.mp4 (setup guide -> disclosure -> Agree -> enable), segB.mp4 (service off: double-tap and
Lock show the disclosure -> Agree -> enable) and segC.mp4 (Lock button locks the screen), recorded on a Pixel 6a
(1080x2400) with `adb shell screenrecord`. Optional narration: put <clips dir>/audio/01.mp3 ... NN.mp3 (one per
SEGMENTS entry, numbered in order, e.g. from ElevenLabs). Each segment then lasts at least as long as its line
(the last frame is held) and the audio is mixed in. Without audio the video is captions only.

Output: <out dir>/laminar-accessibility-disclosure.mp4 (1080x1920, H.264/AAC, 30 fps).
"""
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw

import make_screenshots as ms

W, H = 1080, 1920
PHONE_H = 1560                     # phone recording scaled to this height (1080x2400 -> 702x1560)
PHONE_W = round(1080 * PHONE_H / 2400 / 2) * 2
PHONE_Y = H - PHONE_H - 40
CAPTION_TOP, CAPTION_H = 60, PHONE_Y - 80

# (clip, start s, end s, speed, caption). clip None = title/end card held for `end` seconds.
SEGMENTS = [
    (None, 0, 5, 1, "Laminar\nAccessibility permission: prominent disclosure"),
    ("segA", 2.6, 8.0, 1, "A fresh install opens Laminar's setup guide."),
    ("segA", 8.0, 27.0, 3, "Each permission has its own card. We skip the first five."),
    ("segA", 27.0, 40.6, 1, "Before Accessibility settings ever open, Laminar shows this disclosure and asks the user to agree."),
    ("segA", 40.6, 63.0, 1.5, "Agree opens Android's Accessibility settings. The user turns on Laminar and confirms."),
    ("segA", 63.0, 75.5, 2, "Back in the guide, setup finishes on the home screen."),
    ("segB", 0.0, 14.0, 1, "With the service off, double-tap shows the same disclosure. Not now opens nothing."),
    ("segB", 14.0, 24.5, 1, "The Lock button shows it too. Agree opens settings."),
    ("segB", 24.5, 44.5, 1.5, "The user turns on Laminar again."),
    ("segC", 0.0, 3.65, 1, "Now the Lock button locks the screen."),
    (None, 0, 6, 1, "Laminar uses Accessibility only to lock the screen and open the notification shade.\nIt reads no screen content and collects or shares no data."),
]


def run(*cmd):
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)


def duration(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
                         check=True, capture_output=True, text=True).stdout
    return float(out.strip())


def card(text, path, full):
    """Background with caption. full=True: title/end card (text centered, no phone)."""
    bg = ms.aurora(W, H)
    d = ImageDraw.Draw(bg)
    paras = text.split("\n")
    if full:
        fonts = [ms.font(76, 700)] + [ms.font(46, 500)] * (len(paras) - 1)
        colors = [ms.INK] + [ms.MUTED] * (len(paras) - 1)
        blocks = [(ms.wrap(d, p, f, W - 160), f, c) for p, f, c in zip(paras, fonts, colors)]
        total = sum(len(ls) * f.size * 1.25 for ls, f, _ in blocks) + 40 * (len(blocks) - 1)
        y = (H - total) / 2
    else:
        f = ms.font(50, 600)
        blocks = [(ms.wrap(d, p, f, W - 140), f, ms.INK) for p in paras]
        total = sum(len(ls) * f.size * 1.25 for ls, f, _ in blocks)
        y = CAPTION_TOP + (CAPTION_H - total) / 2
    for lines, f, c in blocks:
        for line in lines:
            d.text(((W - d.textlength(line, font=f)) / 2, y), line, font=f, fill=c)
            y += f.size * 1.25
        y += 40
    if not full:  # soft shadow + rounded frame under the phone
        mask = ms.rounded_mask((PHONE_W, PHONE_H), 44)
        shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        shadow.paste((0, 0, 0, 70), ((W - PHONE_W) // 2, PHONE_Y + 14), mask)
        bg = Image.alpha_composite(bg.convert("RGBA"), shadow.filter(ms.ImageFilter.GaussianBlur(24))).convert("RGB")
    bg.save(path)


def main():
    clips, out_dir = Path(sys.argv[1]), Path(sys.argv[2])
    ms.FONT = sys.argv[3]
    out_dir.mkdir(parents=True, exist_ok=True)
    audio_dir = clips / "audio"
    tmp = Path(tempfile.mkdtemp(prefix="laminar-video-"))
    mask = tmp / "mask.png"
    ms.rounded_mask((PHONE_W, PHONE_H), 44).save(mask)
    parts = []
    for i, (clip, start, end, speed, text) in enumerate(SEGMENTS, 1):
        bg = tmp / f"bg{i:02d}.png"
        card(text, bg, full=clip is None)
        video_len = (end - start) / speed
        audio = audio_dir / f"{i:02d}.mp3"
        has_audio = audio.exists()
        seg_len = max(video_len, duration(audio) + 0.5) if has_audio else video_len
        part = tmp / f"part{i:02d}.mp4"
        cmd = ["ffmpeg", "-y", "-loop", "1", "-framerate", "30", "-i", str(bg)]
        if clip is None:
            vf = "[0:v]format=yuv420p[v]"
        else:
            cmd += ["-ss", str(start), "-to", str(end), "-i", str(clips / f"{clip}.mp4"), "-loop", "1", "-i", str(mask)]
            vf = (f"[1:v]setpts=(PTS-STARTPTS)/{speed},fps=30,scale={PHONE_W}:{PHONE_H},format=rgba,"
                  # Narration longer than the clip: hold the first frame (scenes start on what the line describes).
                  f"tpad=start_mode=clone:start_duration={seg_len - video_len:.2f}:stop_mode=clone:stop_duration=1[p];"
                  f"[2:v]format=gray,scale={PHONE_W}:{PHONE_H}[m];[p][m]alphamerge[pm];"
                  f"[0:v][pm]overlay=(W-w)/2:{PHONE_Y},format=yuv420p[v]")
        a_in = len([x for x in cmd if x == "-i"])
        if has_audio:
            cmd += ["-i", str(audio)]
            af = f";[{a_in}:a]adelay=250|250,apad,aformat=sample_rates=48000:channel_layouts=stereo[a]"
        else:
            cmd += ["-f", "lavfi", "-i", "anullsrc=r=48000:cl=stereo"]
            af = f";[{a_in}:a]anull[a]"
        cmd += ["-filter_complex", vf + af, "-map", "[v]", "-map", "[a]", "-t", f"{seg_len:.2f}",
                "-c:v", "libx264", "-preset", "medium", "-crf", "20", "-r", "30", "-threads", "2",
                "-c:a", "aac", "-b:a", "160k", str(part)]
        run(*cmd)
        parts.append(part)
        print(f"{i:02d} {seg_len:5.1f}s {'audio' if has_audio else '     '} {text.splitlines()[0][:60]}")
    listing = tmp / "list.txt"
    listing.write_text("".join(f"file '{p}'\n" for p in parts))
    out = out_dir / "laminar-accessibility-disclosure.mp4"
    run("ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", str(listing), "-c", "copy", "-movflags", "+faststart", str(out))
    print(f"{out}  {duration(out):.1f}s")


if __name__ == "__main__":
    main()
