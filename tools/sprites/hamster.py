"""Generates the pixel hamster sprites for Task or Trouble.

Usage (from the repo root):
    py -3 tools/sprites/hamster.py

Writes (14x15 px, transparent background; these are the game assets):
    assets/pet/hamster_happy.png      happiness 75-100
    assets/pet/hamster_normal.png     happiness 50-74
    assets/pet/hamster_grumpy.png     happiness 25-49
    assets/pet/hamster_sulking.png    happiness 0-24
    assets/pet/hamster_master.png     same as normal (the master design, B01)
    assets/pet/hamster_<mood>_blink.png   blink frame for happy / normal / grumpy (B16)
    assets/pet/hamster_sleeping*.png    side-lying nap and breathing poses
    docs/design/hamster_master_preview.png   normal, scaled up
    docs/design/hamster_moods_preview.png    all four moods side by side

Each sprite is a pixel-for-pixel copy of the team's reference design (Photos/*.png), stored as a
character grid so it is easy to compare against the reference. Only the face rows differ per mood:
eyes rows 4-6, nose row 7, whiskers/mouth/cheeks/tears rows 7-9.
"""
import os
import sys

from PIL import Image, ImageDraw

# Legend: '.' transparent, o outline, b orange, p pink (inner ears, cheeks), c cream, n nose,
#         t tear (sulking only)
PALETTE = {
    ".": (0, 0, 0, 0),
    "o": (0x2A, 0x22, 0x38, 255),
    "b": (0xE8, 0xA8, 0x56, 255),
    "p": (0xF2, 0x9A, 0xA8, 255),
    "c": (0xFF, 0xF0, 0xD2, 255),
    "n": (0xD9, 0x66, 0x7A, 255),
    "t": (0x80, 0xD0, 0xF0, 255),
}

HAPPY = [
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

NORMAL = [
    ".oooo....oooo.",
    ".obbo....obbo.",
    ".obpoooooopbo.",
    ".oobbbbbbbboo.",
    "oobbbbbbbbbboo",
    "obbbobbbbobbbo",
    "obbbobbbbobbbo",
    "obbbbcnncbbbbo",
    "obppbcoocbppbo",
    "obbccccccccbbo",
    "obbccccccccbbo",
    "obbccccccccbbo",
    "oobbccccccbboo",
    ".oobbbbbbbboo.",
    "..oooooooooo..",
]

GRUMPY = [
    ".oooo....oooo.",
    ".obbo....obbo.",
    ".obpoooooopbo.",
    ".oobbbbbbbboo.",
    "oobobbbbbboboo",
    "obbbobbbbobbbo",
    "obbbobbbbobbbo",
    "obbbbcnncbbbbo",
    "obppbcoocbppbo",
    "obbccoccoccbbo",
    "obbccccccccbbo",
    "obbccccccccbbo",
    "oobbccccccbboo",
    ".oobbbbbbbboo.",
    "..oooooooooo..",
]

SULKING = [
    ".oooo....oooo.",
    ".obbo....obbo.",
    ".obpoooooopbo.",
    ".oobbbbbbbboo.",
    "oobbbbbbbbbboo",
    "obbbbbbbbbbbbo",
    "obboobbbboobbo",
    "obbbtcnnctbbbo",
    "obpptcooctppbo",
    "obbccoccoccbbo",
    "obbccccccccbbo",
    "obbccccccccbbo",
    "oobbccccccbboo",
    ".oobbbbbbbboo.",
    "..oooooooooo..",
]

# Side-lying pose: head on the left, with both frames anchored to the mattress.
SLEEPING = [".............."] * 6 + [
    "..oooo........",
    ".ooppo...ooo..",
    ".obbooooooboo.",
    "oobbbbbbbbbbo.",
    "obboobbbbbbbbo",
    "onccpbccccbbbo",
    "occcccbccccbbo",
    ".occccbccccbo.",
    "..oooooooooo..",
]

# Move the chest highlight one pixel on the inhale, keeping the silhouette still.
SLEEPING_INHALE = SLEEPING[:10] + ["obboobbccbbbbo"] + SLEEPING[11:]

MOODS = [
    ("happy", HAPPY),
    ("normal", NORMAL),
    ("grumpy", GRUMPY),
    ("sulking", SULKING),
]

BACKGROUND = (0x35, 0x3A, 0x52, 255)


def blink(grid):
    """Blink frame: the eye bars (rows 5-6, cols 4 and 9) lose their top pixel, so the eyes look half closed."""
    rows = list(grid)
    for col in (4, 9):
        row = list(rows[5])
        assert row[col] == "o", "expected an open eye"
        row[col] = "b"
        rows[5] = "".join(row)
    return rows


def to_image(grid, palette=PALETTE):
    height = len(grid)
    width = len(grid[0])
    assert height == 15 and width == 14, "sprites are 14x15"
    assert all(len(row) == width for row in grid), "rows must all be the same width"
    img = Image.new("RGBA", (width, height), palette["."])
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            img.putpixel((x, y), palette[ch])
    return img


def preview(sprite, scale=24, pad=24):
    big = sprite.resize((sprite.width * scale, sprite.height * scale), Image.NEAREST)
    sheet = Image.new("RGBA", (big.width + pad * 2, big.height + pad * 2), BACKGROUND)
    sheet.alpha_composite(big, (pad, pad))
    return sheet


def moods_preview(sprites, scale=12, pad=16, label_h=22):
    w = sprites[0][1].width * scale
    h = sprites[0][1].height * scale
    sheet = Image.new("RGBA", (pad + len(sprites) * (w + pad), pad * 2 + h + label_h), BACKGROUND)
    draw = ImageDraw.Draw(sheet)
    for i, (name, sprite) in enumerate(sprites):
        x = pad + i * (w + pad)
        sheet.alpha_composite(sprite.resize((w, h), Image.NEAREST), (x, pad))
        draw.text((x, pad + h + 6), name.upper(), fill=(0xA6, 0xD8, 0x54, 255))
    return sheet


def main():
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    pet_dir = os.path.join(root, "assets", "pet")
    design_dir = os.path.join(root, "docs", "design")
    os.makedirs(pet_dir, exist_ok=True)
    os.makedirs(design_dir, exist_ok=True)

    sprites = [(name, to_image(grid)) for name, grid in MOODS]
    for name, sprite in sprites:
        sprite.save(os.path.join(pet_dir, "hamster_%s.png" % name))
    for name, grid in MOODS:
        if name != "sulking":  # sulking eyes are already closed
            to_image(blink(grid)).save(os.path.join(pet_dir, "hamster_%s_blink.png" % name))
    to_image(SLEEPING).save(os.path.join(pet_dir, "hamster_sleeping.png"))
    to_image(SLEEPING_INHALE).save(os.path.join(pet_dir, "hamster_sleeping_inhale.png"))
    normal = dict(sprites)["normal"]
    normal.save(os.path.join(pet_dir, "hamster_master.png"))
    preview(normal).save(os.path.join(design_dir, "hamster_master_preview.png"))
    moods_preview(sprites).save(os.path.join(design_dir, "hamster_moods_preview.png"))
    print("wrote %d mood sprites + master + 2 previews" % len(sprites))


if __name__ == "__main__":
    sys.exit(main())
