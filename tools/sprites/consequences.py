"""Generates the consequence effect overlays for the pixel hamster.

Usage (from the repo root):
    py -3 tools/sprites/consequences.py

Each of the 9 consequences in src/pet/ConsequenceCatalog gets:
    assets/pet/consequences/<slug>_overlay.png          effect only, transparent, 18x19
    assets/pet/consequences/hamster_sulking_<slug>.png  the effect on top of the sulking face
and one preview sheet: docs/design/hamster_consequences_preview.png

Canvas: 18x19. The 14x15 hamster sprite sits at offset (2, 2), leaving 2 px around it for effects.
An overlay can be drawn over ANY mood sprite (all moods share the same silhouette) by pasting the
mood sprite at (2, 2) and the overlay at (0, 0).

Coordinates below are in sprite space (0,0 = top-left of the 14x15 hamster); the canvas offset is
applied automatically, so negative values and values past 13/14 land in the margin.
"""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
import hamster  # noqa: E402

OFFSET = 2
W, H = 18, 19

COLOURS = {
    "w": (0x80, 0xD0, 0xF0, 255),   # water
    "W": (0xF4, 0xF4, 0xFA, 255),   # water highlight / pie cream
    "F": (0xE3, 0xD9, 0xC6, 255),   # pie shade
    "g": (0xA6, 0xD8, 0x54, 255),   # slime
    "G": (0x7E, 0xA8, 0x3A, 255),   # slime shade
    "y": (0xFF, 0xD1, 0x66, 255),   # spark yellow
    "Y": (0xEF, 0x83, 0x54, 255),   # spark orange
    "v": (0x79, 0x52, 0xCC, 255),   # magic purple
    "V": (0xB4, 0x9C, 0xF0, 255),   # magic light
    "k": (0x4E, 0x47, 0x5C, 255),   # soot
    "K": (0x5C, 0x55, 0x68, 255),   # smoke
    "L": (0x9A, 0x93, 0xA6, 255),   # light smoke / metal
    "o": (0x2A, 0x22, 0x38, 255),   # outline
    "p": (0xFF, 0x5C, 0x7C, 255),   # hearts
    "c": (0xFF, 0xF0, 0xD2, 255),   # cream
    "b": (0xE8, 0xA8, 0x56, 255),   # fur
}
# Colours that must stay inside the hamster's silhouette (do not spill onto transparent pixels).
INSIDE_ONLY = {"k", "E", "e"}
COLOURS["E"] = (0xF4, 0xF4, 0xFA, 255)


def star(cx, cy):
    return [(cx, cy), (cx - 1, cy), (cx + 1, cy), (cx, cy - 1), (cx, cy + 1)]


def rect(x0, y0, x1, y1):
    return [(x, y) for y in range(y0, y1 + 1) for x in range(x0, x1 + 1)]


def outline_of(points):
    shape = set(points)
    ring = set()
    for x, y in shape:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in shape:
                ring.add((x + dx, y + dy))
    return sorted(ring)


def mirror(points):
    return [(13 - x, y) for x, y in points]


def build():
    """Returns {slug: [(char, [(x, y), ...]), ...]} painted in order."""
    fx = {}

    fx["water_spray"] = [
        ("w", [(-2, 0), (-1, 2), (14, -1), (15, 3), (2, 3), (3, 3), (3, 4), (10, 3), (10, 4), (11, 4),
               (1, 7), (12, 9), (5, 10), (-2, 8), (15, 10), (-1, 12), (14, 12), (6, 1), (8, 0)]),
        ("W", [(2, 3), (10, 3), (-1, 2), (15, 3), (14, -1), (3, 4)]),
    ]

    pie = rect(2, 8, 11, 11) + rect(3, 12, 10, 12) + [(3, 7), (4, 7), (9, 7), (10, 7)]
    drips = [(4, 13), (4, 14), (9, 13)]
    fx["cream_pie"] = [
        ("o", outline_of(pie + drips)),
        ("W", pie + drips + [(-1, 10), (14, 7), (15, 9)]),
        ("F", rect(3, 12, 10, 12) + [(11, 8), (11, 9), (11, 10), (11, 11), (4, 14), (9, 13)]),
        ("W", [(4, 9), (5, 9), (4, 10)]),
    ]

    arcs = [(-1, 4), (-2, 5), (-2, 6), (-2, 7), (-1, 8), (-1, 2), (-2, 3), (-2, 9), (-1, 10)]
    fx["loud_buzzer"] = [
        ("y", arcs + mirror(arcs)),
        ("Y", [(-2, 1), (15, 1), (-2, 11), (15, 11), (6, -2), (7, -2), (5, -1), (8, -1)]),
    ]

    left_eye = ["ooo", "oco", "ooc"]
    right_eye = ["ooo", "oco", "coo"]
    eye_o, eye_c = [], []
    for x0, rows in ((3, left_eye), (8, right_eye)):
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                (eye_o if ch == "o" else eye_c).append((x0 + dx, 4 + dy))
    fx["spinning_machine"] = [
        ("b", rect(3, 4, 5, 6) + rect(8, 4, 10, 6)),
        ("c", eye_c),
        ("o", eye_o),
        ("y", star(1, -1) + star(12, -1) + star(-1, 6) + star(14, 11)),
    ]

    fx["spring_launcher"] = [
        ("Y", [(4, -2), (4, -1), (9, -2), (9, -1), (6, -2), (7, -2), (1, -1), (12, -1)]),
        ("y", [(0, -2), (13, -2), (6, -1), (7, -1)]),
        ("K", [(3, 15), (5, 15), (7, 15), (9, 15), (4, 16), (6, 16), (8, 16), (10, 16)]),
        ("L", [(4, 15), (6, 15), (8, 15), (10, 15), (5, 16), (7, 16), (9, 16), (3, 16)]),
    ]

    fx["slime_shower"] = [
        ("g", rect(3, 3, 10, 3) + rect(2, 4, 11, 4) + [(2, 5), (3, 5), (2, 6), (3, 6), (2, 7),
               (6, 5), (7, 5), (6, 6), (7, 6), (10, 5), (11, 5), (10, 6), (11, 6), (11, 7), (11, 8),
               (-1, 4), (14, 3), (15, 6), (-2, 9), (15, 12)]),
        ("G", [(3, 7), (11, 9), (6, 7), (7, 7), (2, 8), (10, 7), (3, 4), (10, 4)]),
    ]

    fx["temporary_transformation"] = [
        ("V", star(0, 0) + star(13, 1) + star(-1, 10) + star(14, 9) + star(6, -1)),
        ("v", [(1, -1), (-1, -1), (12, 0), (14, 0), (-2, 9), (0, 11), (13, 8), (15, 10), (5, -2), (7, -2),
               (-2, 14), (15, 15), (-2, 5), (15, 5)]),
        ("y", [(4, 15), (9, 15), (2, 16), (11, 16)]),
    ]

    fx["malfunctioning_invention"] = [
        ("K", [(5, -2), (6, -2), (7, -2), (6, -1), (4, -1), (8, -1), (3, 0)]),
        ("L", [(6, -2), (5, -1), (7, -1)]),
        ("y", [(-1, 2), (-2, 3), (-1, 4), (-2, 5), (14, 6), (15, 7), (14, 8), (15, 9)]),
        ("Y", [(0, 2), (-1, 3), (14, 5), (13, 9), (-2, 12), (15, 13)]),
        ("k", [(2, 8), (3, 8), (10, 8), (11, 8), (2, 9), (11, 9)]),
    ]

    fx["soot_explosion"] = [
        ("K", [(-2, 4), (-1, 3), (15, 4), (14, 3), (-1, 12), (-2, 13), (14, 12), (15, 13),
               (-2, 7), (15, 7), (0, -1), (13, -1)]),
        ("k", rect(1, 3, 12, 13)),
        ("K", [(5, 1), (6, 1), (7, 1), (8, 1), (5, 0), (7, 0), (6, -1), (8, -1), (4, -2), (9, -2)]),
        ("E", rect(3, 5, 4, 6) + rect(9, 5, 10, 6) + rect(5, 11, 8, 11)),
        ("o", [(4, 6), (9, 6)]),
    ]
    return fx


def build_reward():
    """Hearts and sparkles shown when a task is completed (B16)."""
    heart = [(1, 0), (3, 0), (0, 1), (1, 1), (2, 1), (3, 1), (4, 1), (1, 2), (2, 2), (3, 2), (2, 3)]

    def at(dx, dy):
        return [(x + dx, y + dy) for x, y in heart]

    return [
        ("p", at(-3, 2) + at(11, 1) + at(4, -3)),
        ("y", star(-1, 11) + star(14, 10) + star(1, -1) + star(12, -1) + star(7, 15)),
        ("W", [(-1, 11), (14, 10), (1, -1), (12, -1)]),
    ]


def silhouette():
    """Opaque, non-outline pixels of the hamster (where inside-only colours may be painted)."""
    sprite = hamster.to_image(hamster.NORMAL)
    outline = hamster.PALETTE["o"]
    return {(x, y) for y in range(sprite.height) for x in range(sprite.width)
            if sprite.getpixel((x, y))[3] > 0 and sprite.getpixel((x, y)) != outline}


def make_overlay(layers, inside):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for ch, points in layers:
        colour = COLOURS[ch]
        for x, y in points:
            if ch in INSIDE_ONLY and (x, y) not in inside:
                continue
            cx, cy = x + OFFSET, y + OFFSET
            if 0 <= cx < W and 0 <= cy < H:
                img.putpixel((cx, cy), colour)
    return img


def compose(mood_sprite, overlay):
    canvas = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    canvas.alpha_composite(mood_sprite, (OFFSET, OFFSET))
    canvas.alpha_composite(overlay, (0, 0))
    return canvas


def main():
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    out_dir = os.path.join(root, "assets", "pet", "consequences")
    design_dir = os.path.join(root, "docs", "design")
    os.makedirs(out_dir, exist_ok=True)
    os.makedirs(design_dir, exist_ok=True)

    inside = silhouette()
    sulking = hamster.to_image(hamster.SULKING)
    composites = []
    for slug, layers in build().items():
        overlay = make_overlay(layers, inside)
        combined = compose(sulking, overlay)
        overlay.save(os.path.join(out_dir, "%s_overlay.png" % slug))
        combined.save(os.path.join(out_dir, "hamster_sulking_%s.png" % slug))
        composites.append((slug, combined))

    scale, pad, label_h, cols = 10, 14, 20, 3
    cell_w, cell_h = W * scale + pad, H * scale + pad + label_h
    rows = (len(composites) + cols - 1) // cols
    effects_dir = os.path.join(root, "assets", "pet", "effects")
    os.makedirs(effects_dir, exist_ok=True)
    make_overlay(build_reward(), inside).save(os.path.join(effects_dir, "reward_overlay.png"))
    sheet = Image.new("RGBA", (pad + cols * cell_w, pad + rows * cell_h), hamster.BACKGROUND)
    draw = ImageDraw.Draw(sheet)
    for i, (slug, img) in enumerate(composites):
        x = pad + (i % cols) * cell_w
        y = pad + (i // cols) * cell_h
        sheet.alpha_composite(img.resize((W * scale, H * scale), Image.NEAREST), (x, y))
        draw.text((x, y + H * scale + 4), slug.replace("_", " ").upper(), fill=(0xA6, 0xD8, 0x54, 255))
    sheet.save(os.path.join(design_dir, "hamster_consequences_preview.png"))
    print("wrote %d overlays + composites + preview" % len(composites))


if __name__ == "__main__":
    sys.exit(main())
