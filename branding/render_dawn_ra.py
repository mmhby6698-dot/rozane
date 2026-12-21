#!/usr/bin/env python3
"""Build Dawn Ra (Concept A) adaptive-icon assets from the official Figma artwork."""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent
RES = ROOT.parent / "app/src/main/res"
SRC = ROOT / "figma" / "concept-A-dawn-ra-1024.png"
VP = 1024

# Visual origin of the SVG viewBox on the 1024 canvas (group origin minus stroke/2).
OX, OY = 248.0, 190.0
# Centerline of the calligraphic ر, in 1024-space (SVG points + origin).
RA = [
    (684.006, 252.003),
    (700.006, 460.003), (628.006, 614.003), (484.006, 654.003),
    (402.006, 676.003), (350.006, 702.003), (310.006, 760.003),
]
RA_STROKE = 124.0
SUN_C = (420.0, 370.0)
SUN_R = 96.0

# Figma linear background: t=0 at (160, 0) → t=1 at (864, 1024), #8F7FFF → #3E24B8
BG_START = (160.0, 0.0)
BG_END = (864.0, 1024.0)
BG_A = (0x8F, 0x7F, 0xFF)
BG_B = (0x3E, 0x24, 0xB8)
BG_SOLID = "#5C3EE8"


def cubic(p0, p1, p2, p3, n=160):
    pts = []
    for i in range(n + 1):
        t = i / n
        u = 1 - t
        x = u**3 * p0[0] + 3 * u**2 * t * p1[0] + 3 * u * t**2 * p2[0] + t**3 * p3[0]
        y = u**3 * p0[1] + 3 * u**2 * t * p1[1] + 3 * u * t**2 * p2[1] + t**3 * p3[1]
        pts.append((x, y))
    return pts


def ra_points():
    a, c1, c2, b, c3, c4, c = RA
    return cubic(a, c1, c2, b) + cubic(b, c3, c4, c)[1:]


def stamp_stroke(draw, pts, width, fill):
    """Dense disc stamps along a polyline; avoids PIL's broken thick-line joins."""
    r = width / 2.0
    prev = None
    step = max(0.6, r / 40.0)
    for p in pts:
        if prev is None or math.hypot(p[0] - prev[0], p[1] - prev[1]) >= step:
            draw.ellipse((p[0] - r, p[1] - r, p[0] + r, p[1] + r), fill=fill)
            prev = p


def mark_mask(size: int, scale: float | None = None) -> Image.Image:
    """Opaque silhouette of the sun + ر, for monochrome and alpha."""
    if scale is None:
        scale = size / VP
    # Draw at 2x and downsample for a clean antialiased edge.
    over = 2
    s2 = size * over
    sc = (size / VP) * over
    img = Image.new("L", (s2, s2), 0)
    d = ImageDraw.Draw(img)
    pts = [(x * sc, y * sc) for x, y in ra_points()]
    stamp_stroke(d, pts, RA_STROKE * sc, 255)
    cx, cy, rr = SUN_C[0] * sc, SUN_C[1] * sc, SUN_R * sc
    d.ellipse((cx - rr, cy - rr, cx + rr, cy + rr), fill=255)
    return img.resize((size, size), Image.Resampling.LANCZOS)


def _lerp_rgb(a, b, t):
    t = 0.0 if t < 0 else 1.0 if t > 1 else t
    return tuple(int(a[i] + (b[i] - a[i]) * t + 0.5) for i in range(3))


def foreground_from_source(size: int = 1024) -> Image.Image:
    """Paint the mark with Figma gradients (no background), so edges have no violet fringe."""
    mask = mark_mask(size)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    mp = mask.load()
    # Ra stroke gradient (SVG / Figma): (300,240) → (700,740), #FFFFFF → #E4DEFF
    ra_a, ra_b = (255, 255, 255), (0xE4, 0xDE, 0xFF)
    rsx, rsy = 300.0 / VP * size, 240.0 / VP * size
    rex, rey = 700.0 / VP * size, 740.0 / VP * size
    rdx, rdy = rex - rsx, rey - rsy
    rden = rdx * rdx + rdy * rdy or 1.0
    # Sun vertical gradient: #FFE690 → #FFAE2E, y = 274..466
    sun_a, sun_b = (0xFF, 0xE6, 0x90), (0xFF, 0xAE, 0x2E)
    sy0, sy1 = 274.0 / VP * size, 466.0 / VP * size
    cx, cy, rr = SUN_C[0] / VP * size, SUN_C[1] / VP * size, SUN_R / VP * size
    rr2 = rr * rr
    for y in range(size):
        sun_t = (y - sy0) / (sy1 - sy0) if sy1 != sy0 else 0.0
        sun_col = _lerp_rgb(sun_a, sun_b, sun_t)
        for x in range(size):
            a = mp[x, y]
            if a == 0:
                continue
            if (x - cx) * (x - cx) + (y - cy) * (y - cy) <= rr2:
                col = sun_col
            else:
                t = ((x - rsx) * rdx + (y - rsy) * rdy) / rden
                col = _lerp_rgb(ra_a, ra_b, t)
            px[x, y] = (*col, a)
    return img


def paint_background(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    sx, sy = BG_START[0] / VP * size, BG_START[1] / VP * size
    ex, ey = BG_END[0] / VP * size, BG_END[1] / VP * size
    dx, dy = ex - sx, ey - sy
    den = dx * dx + dy * dy or 1.0
    for y in range(size):
        for x in range(size):
            t = ((x - sx) * dx + (y - sy) * dy) / den
            t = 0.0 if t < 0 else 1.0 if t > 1 else t
            px[x, y] = (
                int(BG_A[0] + (BG_B[0] - BG_A[0]) * t + 0.5),
                int(BG_A[1] + (BG_B[1] - BG_A[1]) * t + 0.5),
                int(BG_A[2] + (BG_B[2] - BG_A[2]) * t + 0.5),
                255,
            )
    return img


def full_icon(size: int) -> Image.Image:
    """Prefer the official Figma 1024, scaled."""
    return Image.open(SRC).convert("RGBA").resize((size, size), Image.Resampling.LANCZOS)


def monochrome(size: int) -> Image.Image:
    mask = mark_mask(size)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    img.paste((0, 0, 0, 255), mask=mask)
    return img


def squircle_mask(size: int, radius_ratio=0.225) -> Image.Image:
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size - 1, size - 1), radius=size * radius_ratio, fill=255)
    return m


def circle_mask(size: int) -> Image.Image:
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size - 1, size - 1), fill=255)
    return m


def apply_mask(img: Image.Image, mask: Image.Image) -> Image.Image:
    out = img.copy()
    out.putalpha(mask)
    return out


def save(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG", optimize=True)


def render_preview() -> Image.Image:
    big = 420
    pad = 56
    gap = 48
    smalls = [48, 72, 96]
    small_row = 96
    master = full_icon(big)
    circle = apply_mask(master, circle_mask(big))
    squir = apply_mask(master, squircle_mask(big))

    w = pad * 2 + big * 2 + gap
    h = pad * 2 + (big + 36 + small_row) * 2 + gap + 24
    canvas = Image.new("RGB", (w, h), (240, 241, 246))
    d = ImageDraw.Draw(canvas)
    mid = h // 2
    d.rectangle((0, mid, w, h), fill=(20, 20, 26))

    def shadow_paste(base, im, xy, dark=False):
        x, y = xy
        sh = Image.new("RGBA", (im.size[0] + 48, im.size[1] + 48), (0, 0, 0, 0))
        alpha = im.split()[-1]
        col = (0, 0, 0, 110) if not dark else (0, 0, 0, 160)
        sh.paste(col, (24, 28), alpha)
        sh = sh.filter(ImageFilter.GaussianBlur(14))
        tmp = Image.new("RGBA", base.size, (0, 0, 0, 0))
        tmp.paste(sh, (x - 24, y - 20), sh)
        tmp.paste(im, (x, y), im)
        return Image.alpha_composite(base.convert("RGBA"), tmp)

    canvas = shadow_paste(canvas, squir, (pad, pad))
    canvas = shadow_paste(canvas, circle, (pad + big + gap, pad))
    canvas = shadow_paste(canvas, squir, (pad, mid + pad), dark=True)
    canvas = shadow_paste(canvas, circle, (pad + big + gap, mid + pad), dark=True)

    src = full_icon(256)
    for row_y in (pad + big + 20, mid + pad + big + 20):
        x = pad
        for s in smalls:
            im = apply_mask(src.resize((s, s), Image.Resampling.LANCZOS), circle_mask(s))
            canvas.paste(im, (x, row_y + (small_row - s) // 2), im)
            x += s + 18
        x = pad + big + gap
        for s in smalls:
            im = apply_mask(src.resize((s, s), Image.Resampling.LANCZOS), squircle_mask(s))
            canvas.paste(im, (x, row_y + (small_row - s) // 2), im)
            x += s + 18
    return canvas.convert("RGBA")


def write_vectors():
    fg_vec_unused = None  # color FG is a PNG for exact Figma pixels
    bg = '''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="1024"
    android:viewportHeight="1024">
    <path android:pathData="M0,0 H1024 V1024 H0 Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="160"
                android:startY="0"
                android:endX="864"
                android:endY="1024">
                <item android:offset="0" android:color="#8F7FFF" />
                <item android:offset="1" android:color="#3E24B8" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
'''
    ra = (
        "M 684.006,252.003 "
        "C 700.006,460.003 628.006,614.003 484.006,654.003 "
        "C 402.006,676.003 350.006,702.003 310.006,760.003"
    )
    sun = "M 324,370 A 96,96 0 1 0 516,370 A 96,96 0 1 0 324,370 Z"
    mono = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="1024"
    android:viewportHeight="1024">
    <!-- Themed-icon silhouette of Dawn Ra: gold sun + calligraphic ر. -->
    <path
        android:fillColor="#000000"
        android:pathData="{sun}" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#000000"
        android:strokeWidth="124"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="{ra}" />
</vector>
'''
    adaptive = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
    (RES / "drawable").mkdir(parents=True, exist_ok=True)
    (RES / "mipmap-anydpi-v26").mkdir(parents=True, exist_ok=True)
    (RES / "drawable" / "ic_launcher_background.xml").write_text(bg)
    (RES / "drawable" / "ic_launcher_monochrome.xml").write_text(mono)
    (RES / "mipmap-anydpi-v26" / "ic_launcher.xml").write_text(adaptive)
    (RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml").write_text(adaptive)
    (RES / "values" / "colors.xml").write_text(
        f'''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">{BG_SOLID}</color>
</resources>
'''
    )


def write_foreground_png():
    # Adaptive FG must be a 108-unit canvas (we use 1024) with the mark already
    # in the 66% safe zone — same placement as the Figma 1024 master.
    fg = foreground_from_source(1024)
    # drawable-nodpi so Android does not density-scale twice
    save(fg, RES / "drawable-nodpi" / "ic_launcher_foreground.png")
    # also keep a copy in branding
    save(fg, ROOT / "roozaneh-icon-foreground-1024.png")
    return fg


def write_mipmaps():
    master = full_icon(1024)
    for dens, px in {
        "mdpi": 48,
        "hdpi": 72,
        "xhdpi": 96,
        "xxhdpi": 144,
        "xxxhdpi": 192,
    }.items():
        sq = master.resize((px, px), Image.Resampling.LANCZOS)
        save(sq, RES / f"mipmap-{dens}" / "ic_launcher.png")
        save(apply_mask(sq, circle_mask(px)), RES / f"mipmap-{dens}" / "ic_launcher_round.png")


def write_branding():
    store = full_icon(512)
    save(store, ROOT / "roozaneh-icon-512.png")
    save(apply_mask(store, squircle_mask(512)), ROOT / "roozaneh-icon-512-squircle.png")
    save(apply_mask(store, circle_mask(512)), ROOT / "roozaneh-icon-512-circle.png")
    save(render_preview(), ROOT / "roozaneh-icon-preview.png")
    save(monochrome(512), ROOT / "roozaneh-icon-mono-512.png")
    # QA: safe zone + 48px strip
    qa = full_icon(1024)
    d = ImageDraw.Draw(qa)
    inset = int(18 / 108 * 1024)
    d.ellipse((inset, inset, 1024 - inset - 1, 1024 - inset - 1), outline=(255, 0, 0, 180), width=3)
    save(qa, Path("/tmp/dawn-ra/safezone.png"))
    # adaptive simulation: our BG gradient + extracted FG, vs official
    composed = paint_background(1024)
    composed = Image.alpha_composite(composed, foreground_from_source(1024))
    save(composed, Path("/tmp/dawn-ra/composed-adaptive.png"))
    official = full_icon(1024)
    # difference
    import numpy as np
    a = np.asarray(composed.convert("RGB"), dtype=int)
    b = np.asarray(official.convert("RGB"), dtype=int)
    diff = np.abs(a - b).mean()
    print(f"mean abs RGB diff official vs composed: {diff:.3f}")


def main():
    # Remove the previous vector foreground if present (replaced by PNG).
    old = RES / "drawable" / "ic_launcher_foreground.xml"
    if old.exists():
        old.unlink()
        print("removed old vector foreground")
    write_vectors()
    write_foreground_png()
    write_mipmaps()
    write_branding()
    print("Dawn Ra assets written")


if __name__ == "__main__":
    main()
