from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
LOGO = ROOT / "app/src/main/res/drawable/logo_yakuza0.png"
FONT = ROOT / "app/src/main/assets/fonts/edosz.ttf"
OUT = ROOT / "design"

BG = (11, 11, 15)
SURFACE = (20, 20, 27)
ACCENT = (215, 38, 61)
TEXT = (245, 245, 247)
MUTED = (154, 154, 168)


def tracked(draw, text, font, spacing, fill):
    widths = [draw.textlength(c, font=font) for c in text]
    total = sum(widths) + spacing * (len(text) - 1)
    return widths, total


def draw_tracked(draw, xy, text, font, spacing, fill, anchor_center=True):
    widths, total = tracked(draw, text, font, spacing, fill)
    x, y = xy
    if anchor_center:
        x -= total / 2
    for c, w in zip(text, widths):
        draw.text((x, y), c, font=font, fill=fill)
        x += w + spacing


def glow(size, center, radius, color, strength):
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy = center
    d.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), fill=color + (strength,))
    return layer.filter(ImageFilter.GaussianBlur(radius // 2))


def banner():
    w, h = 1600, 800
    img = Image.new("RGBA", (w, h), BG + (255,))
    img.alpha_composite(glow((w, h), (1180, 360), 420, ACCENT, 48))
    img.alpha_composite(glow((w, h), (420, 560), 360, (70, 70, 96), 60))
    d = ImageDraw.Draw(img)

    d.rounded_rectangle((26, 26, w - 26, h - 26), radius=28, outline=(38, 38, 48, 255), width=2)

    logo = Image.open(LOGO).convert("RGBA")
    lw = 880
    lh = round(logo.height * lw / logo.width)
    logo = logo.resize((lw, lh), Image.LANCZOS)
    lx = (w - lw) // 2
    ly = 96
    shadow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    shadow.alpha_composite(logo, (lx, ly + 8))
    shadow = shadow.filter(ImageFilter.GaussianBlur(14))
    dark = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    alpha = shadow.split()[-1].point(lambda a: int(a * 0.55))
    dark.putalpha(alpha)
    img.alpha_composite(dark)
    img.alpha_composite(logo, (lx, ly))

    d = ImageDraw.Draw(img)
    f_big = ImageFont.truetype(str(FONT), 128)
    f_small = ImageFont.truetype(str(FONT), 30)
    f_kicker = ImageFont.truetype(str(FONT), 34)

    title_y = 548
    spacing = 14
    widths, total = tracked(d, "WRAPPER", f_big, spacing, TEXT)
    x0 = (w - total) / 2
    for c, cw in zip("WRAPPER", widths):
        d.text((x0 + 4, title_y + 4), c, font=f_big, fill=(0, 0, 0, 170))
        d.text((x0, title_y), c, font=f_big, fill=TEXT)
        x0 += cw + spacing

    bar_y = title_y - 26
    d.rounded_rectangle((w // 2 - total / 2 - 150, bar_y, w // 2 - total / 2 - 36, bar_y + 8), radius=4, fill=ACCENT)
    d.rounded_rectangle((w // 2 + total / 2 + 36, bar_y, w // 2 + total / 2 + 150, bar_y + 8), radius=4, fill=ACCENT)

    k_y = 704
    k_spacing = 8
    _, k_total = tracked(d, "ANDROID LAUNCHER", f_small, k_spacing, MUTED)
    d.rounded_rectangle((w // 2 - k_total / 2 - 180, k_y + 14, w // 2 - k_total / 2 - 26, k_y + 18), radius=2, fill=(60, 60, 72))
    d.rounded_rectangle((w // 2 + k_total / 2 + 26, k_y + 14, w // 2 + k_total / 2 + 180, k_y + 18), radius=2, fill=(60, 60, 72))
    draw_tracked(d, (w / 2, k_y), "ANDROID LAUNCHER", f_small, k_spacing, MUTED)

    out = OUT / "logo-yakuza0-wrapper.png"
    img.convert("RGB").save(out, optimize=True)
    return out


def icon():
    s = 512
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    card = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle((0, 0, s - 1, s - 1), radius=96, fill=BG + (255,), outline=(46, 46, 58, 255), width=4)
    img.alpha_composite(card)
    img.alpha_composite(glow((s, s), (360, 200), 220, ACCENT, 70))
    img = Image.alpha_composite(img, Image.new("RGBA", (s, s), (0, 0, 0, 0)))
    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s - 1, s - 1), radius=96, fill=255)
    clipped = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    clipped.paste(img, (0, 0), mask)
    img = clipped

    logo = Image.open(LOGO).convert("RGBA")
    lw = 424
    lh = round(logo.height * lw / logo.width)
    logo = logo.resize((lw, lh), Image.LANCZOS)
    img.alpha_composite(logo, ((s - lw) // 2, 126))

    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(str(FONT), 58)
    spacing = 6
    widths, total = tracked(d, "WRAPPER", f, spacing, TEXT)
    x = (s - total) / 2
    for c, cw in zip("WRAPPER", widths):
        d.text((x + 2, 331), c, font=f, fill=TEXT)
        x += cw + spacing
    d.rounded_rectangle((s // 2 - 60, 404, s // 2 + 60, 410), radius=3, fill=ACCENT)

    out = OUT / "logo-yakuza0-wrapper-icon.png"
    img.save(out, optimize=True)
    return out


if __name__ == "__main__":
    print(banner())
    print(icon())
