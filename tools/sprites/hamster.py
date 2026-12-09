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


def ellipse(cx, cy, rx, ry):
    """Set of pixel coordinates inside an ellipse centred on (cx, cy)."""
    pts = set()
    for y in range(SIZE):
        for x in range(SIZE):
            if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                pts.add((x, y))
    return pts


def mirror(pts):
    return {(SIZE - 1 - x, y) for x, y in pts}


def draw_master():
    img = {}  # (x, y) -> colour

    def paint(pts, colour):
        for p in pts:
            img[p] = colour

    # Silhouette pieces (painted back to front)
    feet = ellipse(10.5, 28.5, 3.0, 1.8)
    feet |= mirror(feet)
    body = ellipse(15.5, 22.5, 8.4, 6.2)
    ears = ellipse(7.0, 5.0, 3.4, 3.4)
    ears |= mirror(ears)
    head = ellipse(15.5, 12.5, 11.2, 9.0)

    paint(feet, ORANGE_SHADE)
    paint(body, ORANGE)
    paint(ears, ORANGE)
    paint(head, ORANGE)

    # Inner ears
    inner = ellipse(7.0, 5.4, 1.8, 1.9)
    inner |= mirror(inner)
    paint(inner, PINK)

    # Cream belly and muzzle
    belly = ellipse(15.5, 24.0, 5.2, 4.2)
    paint(belly, CREAM)
    muzzle = ellipse(15.5, 15.6, 6.6, 4.6)
    paint(muzzle, CREAM)

    # Toes on the feet
    for x in (8, 10, 12, 19, 21, 23):
        img[(x, 29)] = ORANGE_SHADE
    for p in list(feet):
        if p[1] <= 27 and p not in body:
            img[p] = ORANGE_SHADE

    # Front arms: separated from the belly by a shade line, with a small paw at the end
    for y in (21, 22, 23, 24):
        img[(11, y)] = ORANGE_SHADE
        img[(20, y)] = ORANGE_SHADE
    for x, y in ((10, 25), (11, 25), (20, 25), (21, 25)):
        img[(x, y)] = ORANGE_LIGHT
    for x, y in ((12, 25), (19, 25)):
        img[(x, y)] = CREAM_SHADE

    # Forehead stripes
    for x in (14, 17):
        for y in (4, 5, 6):
            img[(x, y)] = ORANGE_SHADE
    for x in (15, 16):
        for y in (3, 4):
            img[(x, y)] = ORANGE_SHADE

    # Highlight on top-left of the head
    for p in ((9, 7), (10, 7), (8, 8)):
        img[p] = ORANGE_LIGHT

    # Shade the lower right edge of orange areas (light from top left)
    shape = set(img)
    for (x, y), c in list(img.items()):
        if c == ORANGE and (x + 1, y + 1) not in shape:
            img[(x, y)] = ORANGE_SHADE
        elif c == ORANGE and (x + 1, y) not in shape and (x, y + 1) not in shape:
            img[(x, y)] = ORANGE_SHADE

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

    # Cheek blush
    for x, y in ((6, 14), (7, 14), (8, 14), (7, 15), (23, 14), (24, 14), (25, 14), (24, 15)):
        img[(x, y)] = PINK

    # Eyes: 2x3 with a highlight pixel
    for x in (10, 11, 20, 21):
        for y in (10, 11, 12):
            img[(x, y)] = OUTLINE
    img[(10, 10)] = CREAM
    img[(20, 10)] = CREAM

    # Nose
    for x in (15, 16):
        img[(x, 13)] = NOSE
    img[(15, 14)] = NOSE
    img[(16, 14)] = NOSE

    # Smile: ends higher than the middle
    for p in ((13, 15), (18, 15), (14, 16), (15, 16), (16, 16), (17, 16)):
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
