#!/usr/bin/env python3
"""Buat ikon launcher Android + banner Android TV untuk RadioTV Indonesia."""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "res"
FONT_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONT_REG = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"

BG_TOP = (11, 18, 32)
BG_BOTTOM = (30, 41, 59)
ACCENT = (34, 211, 238)
DARK = (15, 23, 42)
WHITE = (241, 245, 249)
MUTED = (148, 163, 184)


def gradient(size):
    img = Image.new("RGB", (size, size), BG_TOP)
    px = img.load()
    for y in range(size):
        t = y / max(1, size - 1)
        color = tuple(round(BG_TOP[i] + (BG_BOTTOM[i] - BG_TOP[i]) * t) for i in range(3))
        for x in range(size):
            px[x, y] = color
    return img


def draw_radio(draw, size, scale=1.0, cx=0.5, cy=0.55):
    """Gambar radio sederhana, koordinat relatif terhadap ukuran kanvas."""
    w = size * 0.68 * scale
    h = w * 0.62
    left = size * cx - w / 2
    top = size * cy - h / 2
    radius = w * 0.14

    # antena
    draw.line(
        [(left + w * 0.72, top), (left + w * 0.94, top - h * 0.55)],
        fill=ACCENT,
        width=max(2, round(size * 0.035 * scale)),
    )
    # badan radio
    draw.rounded_rectangle([left, top, left + w, top + h], radius=radius, fill=ACCENT)
    # speaker
    r = h * 0.30
    scx = left + w * 0.26
    scy = top + h * 0.56
    draw.ellipse([scx - r, scy - r, scx + r, scy + r], fill=DARK)
    draw.ellipse(
        [scx - r * 0.45, scy - r * 0.45, scx + r * 0.45, scy + r * 0.45],
        fill=ACCENT,
    )
    # garis gelombang
    lw = max(2, round(size * 0.022 * scale))
    for i in range(3):
        y = top + h * (0.34 + i * 0.20)
        draw.line(
            [(left + w * 0.52, y), (left + w * 0.86, y)],
            fill=DARK,
            width=lw,
        )


def make_icon(size):
    img = gradient(size)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        [0, 0, size - 1, size - 1], radius=round(size * 0.22), fill=255
    )
    icon = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    icon.paste(img, (0, 0), mask)
    draw = ImageDraw.Draw(icon)
    draw_radio(draw, size)
    return icon


def make_banner(width=320, height=180):
    img = Image.new("RGB", (width, height), BG_TOP)
    draw = ImageDraw.Draw(img)
    for y in range(height):
        t = y / (height - 1)
        color = tuple(round(BG_TOP[i] + (BG_BOTTOM[i] - BG_TOP[i]) * t) for i in range(3))
        draw.line([(0, y), (width, y)], fill=color)

    icon_size = 104
    icon = make_icon(icon_size)
    img.paste(icon, (20, (height - icon_size) // 2), icon)

    title_font = ImageFont.truetype(FONT_BOLD, 34)
    sub_font = ImageFont.truetype(FONT_REG, 15)

    x = 140
    draw.text((x, 52), "RadioTV", font=title_font, fill=WHITE)
    w = draw.textlength("RadioTV", font=title_font)
    draw.text((x + w + 8, 52), "Indonesia", font=title_font, fill=ACCENT)
    draw.text((x, 98), "Radio & TV streaming Indonesia", font=sub_font, fill=MUTED)
    return img


DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def main():
    for density, px in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        make_icon(px * 2).resize((px, px), Image.LANCZOS).save(folder / "ic_launcher.png")
        print(f"icon {density} {px}px")

    banner_dir = RES / "drawable-xhdpi"
    banner_dir.mkdir(parents=True, exist_ok=True)
    make_banner().save(banner_dir / "tv_banner.png")
    print("banner 320x180")

    preview = ROOT / "icon-preview.png"
    make_icon(512).save(preview)
    print(f"preview {preview}")


if __name__ == "__main__":
    main()
