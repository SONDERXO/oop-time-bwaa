"""Generates the pixel hamster sprite for Task or Trouble.

Usage (from the repo root):
    py -3 tools/sprites/hamster.py

Writes:
    assets/pet/hamster_master.png              14x15 px, transparent background (the game asset)
    docs/design/hamster_master_preview.png     scaled-up preview for review

The sprite is a pixel-for-pixel copy of the team's reference design (Photos/hamster_design.png,
"Normal" face). It is stored as a character grid so it is easy to compare against the reference,
and so the mood variants (B05) can be made by changing only the face rows.
"""
import os
import sys

from PIL import Image

# Legend: '.' transparent, o outline, b orange, p pink (inner ears, cheeks), c cream, n nose
PALETTE = {
    ".": (0, 0, 0, 0),
    "o": (0x2A, 0x22, 0x38, 255),
    "b": (0xE8, 0xA8, 0x56, 255),
    "p": (0xF2, 0x9A, 0xA8, 255),
    "c": (0xFF, 0xF0, 0xD2, 255),
    "n": (0xD9, 0x66, 0x7A, 255),
}

NORMAL = [
    ".oooo....oooo.",
    ".obbo....obbo.",
    ".obpoooooopbo.",
    ".oobbbbbbbboo.",
    "oobbbbbbbbbboo",
    "obbbobbbbobbbo",
    "obbbobbbbobbbo",
    "obbbbcnncbbbbo",
    "obppboccobppbo",
    "obbcccoocccbbo",
    "obbccccccccbbo",
    "obbccccccccbbo",
    "oobbccccccbboo",
    ".oobbbbbbbboo.",
    "..oooooooooo..",
]

# Notes for B05 (mood faces): everything that changes with mood lives in
#   eyes: rows 5-6 (cols 4 and 9), nose: row 7, whiskers/mouth: rows 8-9, cheeks: row 8.


def to_image(grid, palette=PALETTE):
    height = len(grid)
    width = len(grid[0])
    assert all(len(row) == width for row in grid), "rows must all be the same width"
    img = Image.new("RGBA", (width, height), palette["."])
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            img.putpixel((x, y), palette[ch])
    return img


def preview(sprite, scale=24, pad=24):
    big = sprite.resize((sprite.width * scale, sprite.height * scale), Image.NEAREST)
    sheet = Image.new("RGBA", (big.width + pad * 2, big.height + pad * 2), (0x35, 0x3A, 0x52, 255))
    sheet.alpha_composite(big, (pad, pad))
    return sheet


def main():
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    sprite = to_image(NORMAL)
    asset_path = os.path.join(root, "assets", "pet", "hamster_master.png")
    preview_path = os.path.join(root, "docs", "design", "hamster_master_preview.png")
    os.makedirs(os.path.dirname(asset_path), exist_ok=True)
    os.makedirs(os.path.dirname(preview_path), exist_ok=True)
    sprite.save(asset_path)
    preview(sprite).save(preview_path)
    print("wrote", asset_path)
    print("wrote", preview_path)


if __name__ == "__main__":
    sys.exit(main())
