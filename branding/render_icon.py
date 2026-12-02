#!/usr/bin/env python3
"""Render Roozaneh launcher artwork (sunrise + check) and Android assets."""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageChops

# Design space is 108×108 (Android adaptive icon viewport).
# Safe zone: inner 72 units (inset 18). Keep all mark geometry inside it.
VP = 108.0
SUN_C = (54.0, 55.4)
SUN_R = 17.0

# Horizon (day-arc) overlaps the bottom of the sun so it reads as a sunrise.
HORIZON_TOP = ((29.0, 67.6), (54.0, 73.6), (79.0, 67.6))
HORIZON_BOT = ((79.0, 73.2), (54.0, 79.4), (29.0, 73.2))

# Check sits on the sun; vertex stays above the horizon.
CHECK = ((42.2, 52.6), (51.0, 63.2), (73.2, 41.6))
CHECK_W = 6.6

# Rays: angle (0=east, 90=north), inner, outer, width. Kept inside the safe zone.
RAYS = (
    (90, 18.6, 29.4, 5.0),
    (58, 18.5, 27.8, 4.4),
    (122, 18.5, 27.8, 4.4),
    (28, 18.8, 26.0, 3.8),
    (152, 18.8, 26.0, 3.8),
)

# Brand colors (رنگی / default violet + warm gold)
BG_TOP = (126, 112, 245)  # #7E70F5
BG_MID = (92, 76, 224)    # #5C4CE0
BG_BOT = (62, 48, 184)    # #3E30B8
BG_SOLID = (91, 76, 219)  # #5B4CDB
SUN = (255, 208, 86)      # #FFD056
RAY = (255, 218, 110)     # #FFDA6E
HORIZON = (255, 244, 214) # #FFF4D6
CHECK_COL = (255, 255, 255)
GLOW = (255, 200, 80)

OUT = Path(__file__).resolve().parent
RES = OUT.parent / "app/src/main/res"


def lerp(a, b, t):
    return a + (b - a) * t


def lerp_rgb(c1, c2, t):
    return tuple(int(lerp(c1[i], c2[i], t) + 0.5) for i in range(3))


def bg_color_at(y, h):
    t = y / max(h - 1, 1)
    if t < 0.45:
        return lerp_rgb(BG_TOP, BG_MID, t / 0.45)
    return lerp_rgb(BG_MID, BG_BOT, (t - 0.45) / 0.55)


def paint_background(img: Image.Image) -> None:
    w, h = img.size
    px = img.load()
    cx, cy = SUN_C[0] / VP * w, SUN_C[1] / VP * h
    glow_r = 44 / VP * w
    for y in range(h):
        base = bg_color_at(y, h)
        for x in range(w):
            d = math.hypot(x - cx, y - cy)
            g = max(0.0, 1.0 - d / glow_r) ** 2 * 0.26
            px[x, y] = (
                min(255, int(base[0] + (255 - base[0]) * g * 0.55)),
                min(255, int(base[1] + (220 - base[1]) * g * 0.35)),
                min(255, int(base[2] + (80 - base[2]) * g * 0.1)),
                255,
            )


def xy(p, scale, ox=0.0, oy=0.0):
    return (p[0] * scale + ox, p[1] * scale + oy)


def draw_circle(draw, c, r, fill, scale, ox=0, oy=0):
    x, y = xy(c, scale, ox, oy)
    rr = r * scale
    draw.ellipse((x - rr, y - rr, x + rr, y + rr), fill=fill)


def draw_capsule_ray(draw, angle_deg, inner, outer, width, fill, scale, ox=0, oy=0):
    a = math.radians(angle_deg)
    ca, sa = math.cos(a), -math.sin(a)
    c = SUN_C
    p1 = (c[0] + ca * inner, c[1] + sa * inner)
    p2 = (c[0] + ca * outer, c[1] + sa * outer)
    w = width * scale
    pts = [xy(p1, scale, ox, oy), xy(p2, scale, ox, oy)]
    draw.line(pts, fill=fill, width=max(1, int(round(w))), joint="curve")
    r = w / 2
    for p in pts:
        draw.ellipse((p[0] - r, p[1] - r, p[0] + r, p[1] + r), fill=fill)


def draw_stroke_polyline(draw, points, width, fill, scale, ox=0, oy=0):
    pts = [xy(p, scale, ox, oy) for p in points]
    w = width * scale
    draw.line(pts, fill=fill, width=max(1, int(round(w))), joint="curve")
    r = w / 2.0
    for p in pts:
        draw.ellipse((p[0] - r, p[1] - r, p[0] + r, p[1] + r), fill=fill)


def quad(p1, p2, p3, steps=40):
    out = []
    for i in range(steps + 1):
        t = i / steps
        u = 1 - t
        x = u * u * p1[0] + 2 * u * t * p2[0] + t * t * p3[0]
        y = u * u * p1[1] + 2 * u * t * p2[1] + t * t * p3[1]
        out.append((x, y))
    return out


def draw_horizon(draw, scale, ox=0, oy=0, fill=HORIZON + (255,)):
    top = [xy(p, scale, ox, oy) for p in quad(*HORIZON_TOP)]
    bot = [xy(p, scale, ox, oy) for p in quad(*HORIZON_BOT)]
    draw.polygon(top + bot, fill=fill)


def render_mark(size: int, *, monochrome=False, with_bg=True) -> Image.Image:
    scale = size / VP
    if monochrome:
        layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        d = ImageDraw.Draw(layer)
        ink = (0, 0, 0, 255)
        for ang, inner, outer, w in RAYS:
            draw_capsule_ray(d, ang, inner, outer, w, ink, scale)
        draw_circle(d, SUN_C, SUN_R, ink, scale)
        draw_horizon(d, scale, fill=ink)
        cut = Image.new("L", (size, size), 0)
        draw_stroke_polyline(ImageDraw.Draw(cut), CHECK, CHECK_W, 255, scale)
        r, g, b, a = layer.split()
        a = ImageChops.subtract(a, cut)
        return Image.merge("RGBA", (r, g, b, a))

    if with_bg:
        img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        paint_background(img)
        glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        draw_circle(ImageDraw.Draw(glow), SUN_C, 26, (*GLOW, 64), scale)
        glow = glow.filter(ImageFilter.GaussianBlur(radius=max(1, size * 0.032)))
        img = Image.alpha_composite(img, glow)
    else:
        img = Image.new("RGBA", (size, size), (0, 0, 0, 0))

    mark = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(mark)
    for ang, inner, outer, w in RAYS:
        draw_capsule_ray(d, ang, inner, outer, w, RAY + (255,), scale)
    draw_circle(d, SUN_C, SUN_R, SUN + (255,), scale)
    draw_horizon(d, scale, fill=HORIZON + (255,))
    draw_stroke_polyline(d, CHECK, CHECK_W, CHECK_COL + (255,), scale)
    return Image.alpha_composite(img, mark)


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


def save_png(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG", optimize=True)


def render_preview() -> Image.Image:
    """Circle + squircle on light and dark launcher backgrounds, plus small sizes."""
    big = 420
    pad = 56
    gap = 48
    master = render_mark(big)
    circle = apply_mask(master, circle_mask(big))
    squir = apply_mask(master, squircle_mask(big))

    smalls = [48, 72, 96]
    small_row = 96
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

    # Small-size row under each pair
    for row_y, dark in ((pad + big + 20, False), (mid + pad + big + 20, True)):
        x = pad
        src = render_mark(256)
        for s in smalls:
            im = src.resize((s, s), Image.Resampling.LANCZOS)
            im = apply_mask(im, circle_mask(s))
            canvas.paste(im, (x, row_y + (small_row - s) // 2), im)
            x += s + 18
        x = pad + big + gap
        for s in smalls:
            im = src.resize((s, s), Image.Resampling.LANCZOS)
            im = apply_mask(im, squircle_mask(s))
            canvas.paste(im, (x, row_y + (small_row - s) // 2), im)
            x += s + 18
    return canvas.convert("RGBA")


def write_mipmaps(master_size=1024) -> None:
    master = render_mark(master_size)
    for dens, px in {
        "mdpi": 48,
        "hdpi": 72,
        "xhdpi": 96,
        "xxhdpi": 144,
        "xxxhdpi": 192,
    }.items():
        sq = master.resize((px, px), Image.Resampling.LANCZOS)
        save_png(sq, RES / f"mipmap-{dens}" / "ic_launcher.png")
        save_png(apply_mask(sq, circle_mask(px)), RES / f"mipmap-{dens}" / "ic_launcher_round.png")


# ---------- Vector path helpers ----------

def fmt(n: float) -> str:
    s = f"{n:.2f}"
    return s.rstrip("0").rstrip(".")


def pt(p) -> str:
    return f"{fmt(p[0])},{fmt(p[1])}"


def vsub(p, q):
    return (p[0] - q[0], p[1] - q[1])


def vadd(p, q):
    return (p[0] + q[0], p[1] + q[1])


def vmul(p, s):
    return (p[0] * s, p[1] * s)


def vlen(p):
    return math.hypot(p[0], p[1]) or 1.0


def vunit(p):
    L = vlen(p)
    return (p[0] / L, p[1] / L)


def vleft(d):
    return (-d[1], d[0])


def ang(v):
    return math.atan2(v[1], v[0])


def arc_via(center, p_from, p_to, via, r):
    """Pick SVG/Android arc flags so the arc around center passes near `via`."""
    a1 = ang(vsub(p_from, center))
    a2 = ang(vsub(p_to, center))
    best = None
    for sweep in (0, 1):
        d = a2 - a1
        # Screen coordinates (y down): atan2 increases clockwise.
        # SVG sweep=1 is clockwise, so clockwise means positive d.
        if sweep == 1:
            if d < 0:
                d += 2 * math.pi
        else:
            if d > 0:
                d -= 2 * math.pi
        mid_a = a1 + d / 2.0
        mid = (center[0] + r * math.cos(mid_a), center[1] + r * math.sin(mid_a))
        dist = math.hypot(mid[0] - via[0], mid[1] - via[1])
        large = 1 if abs(d) > math.pi + 1e-6 else 0
        if best is None or dist < best[0]:
            best = (dist, large, sweep, mid)
    return best[1], best[2]


def A_via(center, p_from, p_to, via, r):
    large, sweep = arc_via(center, p_from, p_to, via, r)
    return f"A {fmt(r)},{fmt(r)} 0 {large} {sweep} {pt(p_to)}"


def capsule_path(p1, p2, width) -> str:
    r = width / 2.0
    d = vunit(vsub(p2, p1))
    n = vleft(d)
    a = vadd(p1, vmul(n, r))
    b = vadd(p2, vmul(n, r))
    c = vadd(p2, vmul(n, -r))
    dd = vadd(p1, vmul(n, -r))
    via_end = vadd(p2, vmul(d, r))
    via_start = vadd(p1, vmul(d, -r))
    return (
        f"M {pt(a)} L {pt(b)} "
        f"{A_via(p2, b, c, via_end, r)} "
        f"L {pt(dd)} "
        f"{A_via(p1, dd, a, via_start, r)} Z"
    )


def circle_path(c, r) -> str:
    # Two half-arcs make a reliable circle in VectorDrawable.
    s = (c[0] - r, c[1])
    e = (c[0] + r, c[1])
    return (
        f"M {pt(s)} "
        f"A {fmt(r)},{fmt(r)} 0 1 0 {pt(e)} "
        f"A {fmt(r)},{fmt(r)} 0 1 0 {pt(s)} Z"
    )


def quad_path(p1, p2, p3) -> str:
    return f"{pt(p1)} Q {pt(p2)} {pt(p3)}"


def horizon_path() -> str:
    t1, t2, t3 = HORIZON_TOP
    b1, b2, b3 = HORIZON_BOT
    # Walk the bottom edge first so the winding matches the sun (negative area)
    # and a nonZero monochrome union does not punch a hole at the overlap.
    return f"M {quad_path(b3, b2, b1)} L {quad_path(t3, t2, t1)} Z"


def ray_start_end(angle_deg, inner, outer):
    a = math.radians(angle_deg)
    ca, sa = math.cos(a), -math.sin(a)
    c = SUN_C
    return (c[0] + ca * inner, c[1] + sa * inner), (c[0] + ca * outer, c[1] + sa * outer)


def _check_guides(points, width):
    r = width / 2.0
    a, b, c = points
    d1 = vunit(vsub(b, a))
    d2 = vunit(vsub(c, b))
    n1 = vleft(d1)
    n2 = vleft(d2)
    g = {
        "r": r,
        "a_l": vadd(a, vmul(n1, r)),
        "a_r": vadd(a, vmul(n1, -r)),
        "c_l": vadd(c, vmul(n2, r)),
        "c_r": vadd(c, vmul(n2, -r)),
        "b_l1": vadd(b, vmul(n1, r)),
        "b_r1": vadd(b, vmul(n1, -r)),
        "b_l2": vadd(b, vmul(n2, r)),
        "b_r2": vadd(b, vmul(n2, -r)),
        "via_a": vadd(a, vmul(d1, -r)),
        "via_c": vadd(c, vmul(d2, r)),
        "via_in": vadd(b, vmul(vunit(vadd(n1, n2)), r)),
        "via_out": vadd(b, vmul(vunit(vadd(n1, n2)), -r)),
        "a": a, "b": b, "c": c,
    }
    return g


def inner_miter(points, width):
    """Intersection of the two inside offset lines (sharp inner corner)."""
    r = width / 2.0
    a, b, c = points
    d1 = vunit(vsub(b, a))
    d2 = vunit(vsub(c, b))
    n1 = vleft(d1)
    n2 = vleft(d2)
    denom = 1.0 + n1[0] * n2[0] + n1[1] * n2[1]
    if abs(denom) < 1e-4:
        return vadd(b, vmul(n1, r))
    return vadd(b, vmul(vadd(n1, n2), r / denom))


def offset_polyline(points, width) -> str:
    """Filled outline of a 3-point polyline with round caps and a round outer join."""
    g = _check_guides(points, width)
    r = g["r"]
    im = inner_miter(points, width)
    return " ".join([
        f"M {pt(g['a_l'])}",
        f"L {pt(im)}",
        f"L {pt(g['c_l'])}",
        A_via(g["c"], g["c_l"], g["c_r"], g["via_c"], r),
        f"L {pt(g['b_r2'])}",
        A_via(g["b"], g["b_r2"], g["b_r1"], g["via_out"], r),
        f"L {pt(g['a_r'])}",
        A_via(g["a"], g["a_r"], g["a_l"], g["via_a"], r),
        "Z",
    ])


def offset_polyline_reversed(points, width) -> str:
    """Same outline walked the opposite way, so it punches a hole under nonZero fill."""
    g = _check_guides(points, width)
    r = g["r"]
    im = inner_miter(points, width)
    return " ".join([
        f"M {pt(g['a_l'])}",
        A_via(g["a"], g["a_l"], g["a_r"], g["via_a"], r),
        f"L {pt(g['b_r1'])}",
        A_via(g["b"], g["b_r1"], g["b_r2"], g["via_out"], r),
        f"L {pt(g['c_r'])}",
        A_via(g["c"], g["c_r"], g["c_l"], g["via_c"], r),
        f"L {pt(im)}",
        f"L {pt(g['a_l'])}",
        "Z",
    ])


def all_mark_paths() -> dict[str, str]:
    paths = {}
    ray_paths = []
    for ang, inner, outer, w in RAYS:
        p1, p2 = ray_start_end(ang, inner, outer)
        ray_paths.append(capsule_path(p1, p2, w))
    paths["rays"] = " ".join(ray_paths)
    paths["sun"] = circle_path(SUN_C, SUN_R)
    paths["horizon"] = horizon_path()
    paths["check"] = offset_polyline(CHECK, CHECK_W)
    paths["check_hole"] = offset_polyline_reversed(CHECK, CHECK_W)
    return paths


def write_vectors():
    p = all_mark_paths()
    fg = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Sunrise rays -->
    <path
        android:fillColor="#FFDA6E"
        android:pathData="{p['rays']}" />
    <!-- Sun disc -->
    <path
        android:fillColor="#FFD056"
        android:pathData="{p['sun']}" />
    <!-- Day-arc / horizon -->
    <path
        android:fillColor="#FFF4D6"
        android:pathData="{p['horizon']}" />
    <!-- Completion check -->
    <path
        android:fillColor="#FFFFFF"
        android:pathData="{p['check']}" />
</vector>
'''
    mono = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Themed-icon silhouette: sunrise + day-arc with the check as a hole. -->
    <path
        android:fillColor="#000000"
        android:fillType="nonZero"
        android:pathData="{p['rays']} {p['sun']} {p['horizon']} {p['check_hole']}" />
</vector>
'''
    bg = '''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <gradient
        android:type="linear"
        android:angle="270"
        android:startColor="#7E70F5"
        android:centerColor="#5C4CE0"
        android:endColor="#3E30B8" />
</shape>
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
    (RES / "drawable" / "ic_launcher_foreground.xml").write_text(fg)
    (RES / "drawable" / "ic_launcher_monochrome.xml").write_text(mono)
    (RES / "drawable" / "ic_launcher_background.xml").write_text(bg)
    (RES / "mipmap-anydpi-v26" / "ic_launcher.xml").write_text(adaptive)
    (RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml").write_text(adaptive)
    print("wrote vector drawables")


def write_colors():
    colors = RES / "values" / "colors.xml"
    colors.write_text(
        '''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#5B4CDB</color>
</resources>
'''
    )


def main():
    write_vectors()
    write_colors()
    store = render_mark(512)
    save_png(store, OUT / "roozaneh-icon-512.png")
    save_png(apply_mask(store, squircle_mask(512)), OUT / "roozaneh-icon-512-squircle.png")
    save_png(apply_mask(store, circle_mask(512)), OUT / "roozaneh-icon-512-circle.png")
    save_png(render_preview(), OUT / "roozaneh-icon-preview.png")
    write_mipmaps()
    # Debug safe-zone (not shipped in the APK)
    qa = render_mark(1080)
    d = ImageDraw.Draw(qa)
    inset = int(18 / 108 * 1080)
    d.ellipse((inset, inset, 1080 - inset - 1, 1080 - inset - 1), outline=(255, 0, 0, 180), width=3)
    save_png(qa, Path("/tmp/rozane-icon/safezone.png"))
    # Foreground-only (transparent) for visual comparison with the vector
    save_png(render_mark(512, with_bg=False), Path("/tmp/rozane-icon/fg-only.png"))
    save_png(render_mark(512, monochrome=True), Path("/tmp/rozane-icon/mono.png"))
    print("wrote branding + mipmaps")


if __name__ == "__main__":
    main()
