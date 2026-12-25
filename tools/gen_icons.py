# -*- coding: utf-8 -*-
"""生成「随心听」的 App 图标（全部由 PIL 画，无外部素材）。

设计：日落渐变底（橙 → 玫红 → 紫），白色音符 + 被风吹起的音符旗（带三道风的笔触）
= 「随心听」。输出：
  - res/mipmap-*/ic_launcher.png（旧式：圆角方块）
  - res/mipmap-*/ic_launcher_round.png（圆形）
  - res/drawable-nodpi/ic_launcher_bg.png / ic_launcher_fg.png（Android 8+ 自适应图标分层）
  - res/mipmap-anydpi-v26/ic_launcher(.round).xml
"""
import math
import os
from PIL import Image, ImageDraw

S = 1024
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")

C1 = (255, 138, 61)    # #FF8A3D 橙
C2 = (255, 77, 126)    # #FF4D7E 玫红
C3 = (124, 58, 237)    # #7C3AED 紫


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def gradient(size=S):
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            t = (x * 0.45 + y * 0.55) / size
            if t < 0.55:
                c = lerp(C1, C2, t / 0.55)
            else:
                c = lerp(C2, C3, (t - 0.55) / 0.45)
            px[x, y] = c
    return img.convert("RGBA")


def bezier(p0, p1, p2, p3, n=60):
    pts = []
    for i in range(n + 1):
        t = i / n
        mt = 1 - t
        x = mt ** 3 * p0[0] + 3 * mt ** 2 * t * p1[0] + 3 * mt * t ** 2 * p2[0] + t ** 3 * p3[0]
        y = mt ** 3 * p0[1] + 3 * mt ** 2 * t * p1[1] + 3 * mt * t ** 2 * p2[1] + t ** 3 * p3[1]
        pts.append((x, y))
    return pts


def stroke(draw, pts, width, color):
    """画一条圆头圆角的粗线"""
    draw.line(pts, fill=color, width=width, joint="curve")
    r = width / 2
    for p in (pts[0], pts[-1]):
        draw.ellipse((p[0] - r, p[1] - r, p[0] + r, p[1] + r), fill=color)


def draw_fg(size=1024, scale=1.0):
    """透明底的前景层：音符 + 风的笔触。整体居中缩放。"""
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    W = 255

    def sc(p):  # 以 (512,512) 为中心缩放
        return (512 + 46 + (p[0] - 512) * scale, 512 + 16 + (p[1] - 512) * scale)

    # ── 音符头（倾斜椭圆）──
    hw, hh = 205, 150
    head = Image.new("RGBA", (hw + 80, hh + 80), (0, 0, 0, 0))
    ImageDraw.Draw(head).ellipse((40, 40, 40 + hw, 40 + hh), fill=(255, 255, 255, W))
    head = head.rotate(22, resample=Image.BICUBIC, expand=True)
    hx, hy = sc((392, 640))
    layer.alpha_composite(head, (int(hx - head.width / 2), int(hy - head.height / 2)))

    # ── 符干 ──
    x0, y0 = sc((505, 300))
    x1, y1 = sc((552, 655))
    d.rounded_rectangle((x0, y0, x1, y1), radius=(x1 - x0) / 2, fill=(255, 255, 255, W))

    # ── 符旗：从符干顶端扫出，像被风吹起的旗子 ──
    a = bezier(sc((528, 300)), sc((700, 285)), sc((790, 390)), sc((716, 505)))
    a2 = bezier(sc((528, 300)), sc((665, 330)), sc((720, 420)), sc((716, 505)))
    flag = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(flag).polygon(a + list(reversed(a2)), fill=(255, 255, 255, W))
    layer.alpha_composite(flag)

    # ── 风的笔触（三道，越往下越短）──
    wind = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    wd = ImageDraw.Draw(wind)
    lines = [
        ((150, 470), (240, 415), (300, 470), (365, 430), 30),
        ((120, 560), (205, 515), (255, 560), (310, 528), 26),
        ((170, 645), (235, 612), (270, 645), (310, 622), 22),
    ]
    for p0, p1, p2, p3, w in lines:
        pts = bezier(sc(p0), sc(p1), sc(p2), sc(p3))
        stroke(wd, pts, int(w * scale), (255, 255, 255, 210))
    layer.alpha_composite(wind)
    return layer


def rounded_mask(size, radius_ratio=0.225, circle=False):
    m = Image.new("L", (size, size), 0)
    dm = ImageDraw.Draw(m)
    if circle:
        dm.ellipse((0, 0, size, size), fill=255)
    else:
        dm.rounded_rectangle((0, 0, size, size), radius=int(size * radius_ratio), fill=255)
    return m


def main():
    grad = gradient(S)

    # 背景上的一点柔光
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((-320, -380, 620, 520), fill=(255, 255, 255, 34))
    grad = Image.alpha_composite(grad, glow)

    # 1) 自适应图标：背景层（满幅渐变）+ 前景层（内容收在安全区里）
    bg = grad.resize((432, 432), Image.LANCZOS)
    fg_small = draw_fg(S, 0.86).resize((432, 432), Image.LANCZOS)
    nodpi = os.path.join(OUT, "drawable-nodpi")
    os.makedirs(nodpi, exist_ok=True)
    bg.save(os.path.join(nodpi, "ic_launcher_bg.png"))
    fg_small.save(os.path.join(nodpi, "ic_launcher_fg.png"))

    # 2) 旧式图标（Android 7）：圆角方块 / 圆形
    full = Image.alpha_composite(grad, draw_fg(S, 0.86))
    dens = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in dens.items():
        d = os.path.join(OUT, f"mipmap-{name}")
        os.makedirs(d, exist_ok=True)
        sq = full.resize((px, px), Image.LANCZOS)
        out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        out.paste(sq, (0, 0), rounded_mask(px))
        out.save(os.path.join(d, "ic_launcher.png"))
        out2 = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        out2.paste(sq, (0, 0), rounded_mask(px, circle=True))
        out2.save(os.path.join(d, "ic_launcher_round.png"))

    # 3) 自适应图标 xml
    anydpi = os.path.join(OUT, "mipmap-anydpi-v26")
    os.makedirs(anydpi, exist_ok=True)
    xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_bg" />
    <foreground android:drawable="@drawable/ic_launcher_fg" />
</adaptive-icon>
'''
    for n in ("ic_launcher.xml", "ic_launcher_round.xml"):
        with open(os.path.join(anydpi, n), "w", encoding="utf-8") as f:
            f.write(xml)

    # 预览
    prev = os.path.join(os.path.dirname(os.path.abspath(__file__)), "icon_preview.png")
    sheet = Image.new("RGBA", (768, 384), (246, 242, 240, 255))
    sheet.alpha_composite(full.resize((340, 340), Image.LANCZOS), (24, 22))
    sq = full.resize((340, 340), Image.LANCZOS)
    masked = Image.new("RGBA", (340, 340), (0, 0, 0, 0))
    masked.paste(sq, (0, 0), rounded_mask(340))
    sheet.alpha_composite(masked, (400, 22))
    sheet.save(prev)
    print("icons written to", OUT)


if __name__ == "__main__":
    main()