"""Generates the pixel hamster sprite for Task or Trouble.

Usage (from the repo root):
    py -3 tools/sprites/hamster.py

Writes:
    assets/pet/hamster_master.png              32x32, transparent background (the game asset)
    docs/design/hamster_master_preview.png     scaled-up preview sheet for review

The palette extends the team's reference mockup (Photos/hamster_design.png) with a shade and
a highlight tone so the sprite has a little depth.
"""
import math
import os
import sys

from PIL import Image

SIZE = 32

# Palette: first six come from the reference mockup, shade/highlight/nose are additions.
OUTLINE = (0x2A, 0x22, 0x38, 255)
ORANGE = (0xE8, 0xA8, 0x57, 255)
ORANGE_SHADE = (0xC9, 0x84, 0x3E, 255)
ORANGE_LIGHT = (0xF5, 0xC8, 0x82, 255)
CREAM = (0xFF, 0xF0, 0xD2, 255)
CREAM_SHADE = (0xEA, 0xD3, 0xAE, 255)
PINK = (0xF2, 0x9A, 0xA8, 255)
NOSE = (0xD9, 0x66, 0x7A, 255)
CLEAR = (0, 0, 0, 0)


def ellipse(cx, cy, rx, ry, power=2.0):
    """Pixels inside a (super)ellipse centred on (cx, cy); power > 2 gives a squarer, rounder-rect shape."""
    pts = set()
    for y in range(SIZE):
        for x in range(SIZE):
            if abs((x - cx) / rx) ** power + abs((y - cy) / ry) ** power <= 1.0:
                pts.add((x, y))
    return pts


def mirror(pts):
    return {(SIZE - 1 - x, y) for x, y in pts}


def draw_master():
    img = {}  # (x, y) -> colour

    def paint(pts, colour):
        for p in pts:
            img[p] = colour

    # Round head with two small ears (head only, like the reference mockup)
    ears = ellipse(7.0, 5.5, 3.3, 3.3)
    ears |= mirror(ears)
    head = ellipse(15.5, 17.0, 13.8, 12.4, power=2.6)
    paint(ears, ORANGE)
    paint(head, ORANGE)

    # Inner ears
    inner = ellipse(7.0, 5.9, 1.7, 1.8)
    inner |= mirror(inner)
    paint({p for p in inner if p in ears}, PINK)

    # Cream lower face / muzzle (clipped to the head)
    muzzle = ellipse(15.5, 23.2, 10.2, 8.0, power=2.4) & head
    paint(muzzle, CREAM)

    # Highlight top-left, shade along the bottom-right edge (light from top left)
    for p in ((8, 9), (9, 9), (7, 10)):
        if p in head:
            img[p] = ORANGE_LIGHT
    shape = set(img)
    for (x, y), c in list(img.items()):
        if c == ORANGE and ((x + 1, y + 1) not in shape or ((x + 1, y) not in shape and (x, y + 1) not in shape)):
            img[(x, y)] = ORANGE_SHADE
        elif c == CREAM and ((x + 1, y + 1) not in shape):
            img[(x, y)] = CREAM_SHADE

    # Face (normal mood). Kept in one function so B05 can vary it per mood.
    draw_face(img, "normal")

    # Outline: any empty pixel next to a filled pixel (4-neighbourhood)
    filled = set(img)
    for x in range(SIZE):
        for y in range(SIZE):
            if (x, y) in filled:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if (x + dx, y + dy) in filled:
                    img[(x, y)] = OUTLINE
                    break
    return img


def draw_face(img, mood):
    """Eyes, nose, mouth and cheeks. `mood` currently supports only "normal"."""
    if mood != "normal":
        raise ValueError("only the normal face is drawn for the master design (moods are B05)")

    # Cheek blush, where the orange meets the cream
    for x, y in ((5, 20), (6, 20), (7, 20), (6, 21), (24, 20), (25, 20), (26, 20), (25, 21)):
        img[(x, y)] = PINK

    # Eyes: wide set, 2 wide x 3 tall, with a highlight pixel
    for x in (9, 10, 21, 22):
        for y in (14, 15, 16):
            img[(x, y)] = OUTLINE
    img[(9, 14)] = CREAM
    img[(21, 14)] = CREAM

    # Nose
    for p in ((15, 18), (16, 18), (15, 19), (16, 19)):
        img[p] = NOSE

    # Small smile (ends higher than the middle)
    for p in ((13, 21), (18, 21), (14, 22), (15, 22), (16, 22), (17, 22)):
        img[p] = OUTLINE


def to_image(pixels):
    out = Image.new("RGBA", (SIZE, SIZE), CLEAR)
    for (x, y), colour in pixels.items():
        if 0 <= x < SIZE and 0 <= y < SIZE:
            out.putpixel((x, y), colour)
    return out


def preview_sheet(sprite):
    """Sprite on the game's dark panel colours at 12x, plus the palette swatches."""
    scale = 12
    pad = 24
    swatch = 28
    palette = [
        ("outline", OUTLINE), ("orange", ORANGE), ("shade", ORANGE_SHADE), ("light", ORANGE_LIGHT),
        ("cream", CREAM), ("cream shade", CREAM_SHADE), ("pink", PINK), ("nose", NOSE),
    ]
    big = sprite.resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    width = pad * 2 + SIZE * scale
    height = pad * 3 + SIZE * scale + swatch
    sheet = Image.new("RGBA", (width, height), (0x35, 0x3A, 0x52, 255))
    panel = Image.new("RGBA", (SIZE * scale, SIZE * scale), (0x2E, 0x33, 0x4A, 255))
    sheet.paste(panel, (pad, pad))
    sheet.alpha_composite(big, (pad, pad))
    x = pad
    y = pad * 2 + SIZE * scale
    gap = (SIZE * scale - swatch * len(palette)) // (len(palette) - 1)
    for _, colour in palette:
        sheet.paste(Image.new("RGBA", (swatch, swatch), colour), (x, y))
        x += swatch + gap
    return sheet


def main():
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    sprite = to_image(draw_master())
    asset_path = os.path.join(root, "assets", "pet", "hamster_master.png")
    preview_path = os.path.join(root, "docs", "design", "hamster_master_preview.png")
    os.makedirs(os.path.dirname(asset_path), exist_ok=True)
    os.makedirs(os.path.dirname(preview_path), exist_ok=True)
    sprite.save(asset_path)
    preview_sheet(sprite).save(preview_path)
    print("wrote", asset_path)
    print("wrote", preview_path)


if __name__ == "__main__":
    sys.exit(main())
