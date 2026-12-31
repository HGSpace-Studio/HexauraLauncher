#!/usr/bin/env python3
from PIL import Image, ImageDraw
from pathlib import Path

OUT = Path(__file__).resolve().parent
S = 1024
SS = 4


def make_icon():
    W = S * SS
    img = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def sc(*v):
        return tuple(int(round(x * SS)) for x in v)

    d.rounded_rectangle(sc(32, 32, 992, 992), radius=210 * SS, fill=(23, 23, 23, 255), outline=(72, 72, 72, 255), width=10 * SS)
    d.rounded_rectangle(sc(72, 72, 952, 952), radius=176 * SS, fill=(31, 31, 31, 255), outline=(48, 48, 48, 255), width=4 * SS)
    d.rounded_rectangle(sc(100, 88, 924, 100), radius=6 * SS, fill=(40, 40, 40, 255))

    yellow = (255, 212, 71, 255)
    shade = (180, 128, 16, 255)
    hi = (255, 232, 140, 255)
    bars = [(280, 280, 400, 740), (624, 280, 744, 740), (400, 450, 624, 570)]

    def rect(x0, y0, x1, y1, c):
        d.rectangle(sc(x0, y0, x1, y1), fill=c)

    for (x0, y0, x1, y1) in bars:
        rect(x0 + 12, y0 + 14, x1 + 12, y1 + 14, shade)
    for (x0, y0, x1, y1) in bars:
        rect(x0, y0, x1, y1, yellow)
    rect(280, 280, 400, 308, hi)
    rect(624, 280, 744, 308, hi)
    rect(400, 450, 624, 474, hi)
    rect(280, 712, 400, 740, (226, 176, 38, 255))
    rect(624, 712, 744, 740, (226, 176, 38, 255))
    rect(400, 546, 624, 570, (226, 176, 38, 255))

    for ex in (340, 684):
        d.rounded_rectangle(sc(ex - 34, 186, ex + 34, 254), radius=16 * SS, fill=(245, 245, 245, 255), outline=(20, 20, 20, 255), width=8 * SS)
        d.ellipse(sc(ex - 14, 206, ex + 14, 238), fill=(24, 24, 24, 255))
        d.ellipse(sc(ex - 7, 211, ex + 1, 219), fill=(255, 255, 255, 255))

    d.rounded_rectangle(sc(470, 808, 554, 856), radius=16 * SS, fill=yellow)
    for sx in (-1, 1):
        cx = 512 + sx * 58
        d.rounded_rectangle(sc(cx - 18, 786, cx + 18, 822), radius=10 * SS, fill=yellow)
        rect(cx - 8, 800, cx + 8, 808, (24, 24, 24, 255))
    for sx in (-1, 1):
        for i in range(3):
            lx = 512 + sx * (48 + i * 18)
            ly = 828 + i * 12
            rect(lx - 7, ly, lx + 7, ly + 20, yellow)

    img = img.resize((S, S), Image.LANCZOS)
    img.save(OUT / 'hlauncher-icon.png')

    fg = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    fd = ImageDraw.Draw(fg)

    def frec(x0, y0, x1, y1, c):
        fd.rectangle(sc(x0, y0, x1, y1), fill=c)

    for (x0, y0, x1, y1) in bars:
        frec(x0 + 12, y0 + 14, x1 + 12, y1 + 14, (0, 0, 0, 110))
    for (x0, y0, x1, y1) in bars:
        frec(x0, y0, x1, y1, yellow)
    frec(280, 280, 400, 308, hi)
    frec(624, 280, 744, 308, hi)
    frec(400, 450, 624, 474, hi)
    frec(280, 712, 400, 740, (226, 176, 38, 255))
    frec(624, 712, 744, 740, (226, 176, 38, 255))
    frec(400, 546, 624, 570, (226, 176, 38, 255))
    for ex in (340, 684):
        fd.rounded_rectangle(sc(ex - 34, 186, ex + 34, 254), radius=16 * SS, fill=(245, 245, 245, 255), outline=(20, 20, 20, 255), width=8 * SS)
        fd.ellipse(sc(ex - 14, 206, ex + 14, 238), fill=(24, 24, 24, 255))
        fd.ellipse(sc(ex - 7, 211, ex + 1, 219), fill=(255, 255, 255, 255))
    fd.rounded_rectangle(sc(470, 808, 554, 856), radius=16 * SS, fill=yellow)
    for sx in (-1, 1):
        cx = 512 + sx * 58
        fd.rounded_rectangle(sc(cx - 18, 786, cx + 18, 822), radius=10 * SS, fill=yellow)
        frec(cx - 8, 800, cx + 8, 808, (24, 24, 24, 255))
    for sx in (-1, 1):
        for i in range(3):
            lx = 512 + sx * (48 + i * 18)
            ly = 828 + i * 12
            frec(lx - 7, ly, lx + 7, ly + 20, yellow)
    fg = fg.resize((S, S), Image.LANCZOS)
    safe = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    core = fg.resize((int(S * 0.68), int(S * 0.68)), Image.LANCZOS)
    safe.alpha_composite(core, ((S - core.width) // 2, (S - core.height) // 2))
    safe.save(OUT / 'hlauncher-foreground.png')

    bg = Image.new('RGBA', (S, S), (23, 23, 23, 255))
    bg.save(OUT / 'hlauncher-background.png')
    print('generated', OUT)


if __name__ == '__main__':
    make_icon()
