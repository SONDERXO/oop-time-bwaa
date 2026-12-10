"""Generates the laboratory pixel art for Task or Trouble (B07), sized for the 1280x552 Home screen.

Usage (from the repo root):
    py -3 tools/sprites/lab.py

Native scale is 4x: the 320x138 scene fills the 1280x552 content area exactly.
Positions and sizes follow DESIGN_SPEC.md (machine at 64,186; enclosure 540x420 at 340,48; floor at y=468).
The hamster stays at 14x (spec) and the scientist at 8x (spec), drawn by the UI on top.

Writes to assets/lab/:
    lab_background.png      320x138  wall, ceiling pipes, lamps, chalkboard, shelf, floor
    power_machine_off.png    55x70   machine, idle    (draw at 64,188; 4x)
    power_machine_on.png     55x70   machine, running
    enclosure_back.png      135x105  inside of the glass (behind the pet)    (draw at 340,48; 4x)
    enclosure_front.png     135x105  glass frame, tint and reflections (in front of the pet)
    sleeping_pod*.png         18x14   open pod and transparent canopy at hamster scale
and docs/design/lab_preview.png with everything assembled at 1280x552.
"""
import os
import random
import sys

from PIL import Image, ImageDraw

SCENE_W, SCENE_H = 320, 138
MACHINE_W, MACHINE_H = 55, 70
ENC_W, ENC_H = 135, 105
SCALE = 4
FLOOR_TOP = 117  # row where the floor strip starts (y = 468)

# Layout in screen pixels (matches DESIGN_SPEC.md and src/ui/HomePanel.java)
MACHINE_POS = (64, 188)
ENCLOSURE_POS = (340, 48)
HAMSTER_SCALE = 14
HAMSTER_IN_ENCLOSURE = (172, 182)   # 196x210 sprite: centred, feet 28 px above the enclosure bottom
SCIENTIST_POS = (1000, 276)
SCIENTIST_SCALE = 8
BUBBLE_RECT = (920, 96, 300, 90)


def hexc(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


# Spec palette (DESIGN_SPEC.md) plus extra tones for lighting and depth.
NAVY = hexc("#292D3E")
SLATE = hexc("#353A52")
DEEP = hexc("#1D2030")
OUTLINE = hexc("#2A2238")
PURPLE = hexc("#7952CC")
LIME = hexc("#A6D854")
YELLOW = hexc("#FFD166")
ORANGE = hexc("#EF8354")
CLOUD = hexc("#F4F1E8")
GLASS = hexc("#7FD0F0")
WALL = hexc("#343960")
WALL_DARK = hexc("#2B2F4C")
WALL_LIGHT = hexc("#3F4575")
WAINSCOT = hexc("#262A44")
TRIM = hexc("#4C5390")
FLOOR_A = hexc("#1D2030")
FLOOR_B = hexc("#262A45")
BASEBOARD = hexc("#14151F")
CEILING = hexc("#3B2F6B")
CEILING_LIGHT = hexc("#5A46A0")
PIPE = hexc("#5A5F8F")
PIPE_HI = hexc("#7B82B8")
PIPE_DARK = hexc("#3E4270")
PURPLE_DARK = hexc("#53379A")
PURPLE_LIGHT = hexc("#A383F0")
LIME_DARK = hexc("#6FA02F")
GLASS_HI = hexc("#BDE9FF")
SAND = hexc("#C9A66B")
SAND_DARK = hexc("#A8874E")
SAND_LIGHT = hexc("#DDC088")
BOARD = hexc("#1F3B36")
BOARD_FRAME = hexc("#6B4F3A")
CHALK = hexc("#E8F0E8")
CLEAR = (0, 0, 0, 0)

POD_PALETTE = {
    ".": CLEAR, "o": OUTLINE, "p": hexc("#9D78DD"), "q": hexc("#C4A3FB"),
    "d": hexc("#283757"), "m": hexc("#38516E"), "t": hexc("#5FA6B6"),
    "l": hexc("#98D7DF"), "s": hexc("#5E457C"), "v": hexc("#43436B"),
    "g": hexc("#80DDFF", 44), "h": hexc("#C0F4FF", 135), "c": hexc("#5BFFE0"),
}

POD_OPEN = (
    "..................",
    "..................",
    ".....oooooooo.....",
    "...ooppppppppoo...",
    "..oppqqqqqqqqppo..",
    ".oppddddddddddppo.",
    ".opdmmmmmmmmmmdpo.",
    "opdmmmmmmmmmmmmdpo",
    "opdttttttttttttdpo",
    "opllllllllllllllpo",
    "opsssssssssssssspo",
    ".oppppppvvppppppo.",
    "..ovvvvoooovvvvo..",
    "...oooo....oooo...",
)

POD_CANOPY = (
    ".....oooooooo.....",
    "...ooggggggggoo...",
    "..oggggggggghggo..",
    ".ogggggggggghgggo.",
    ".oggggggggggggggo.",
    "oggggggggggggggggo",
    "oggggggggggggggggo",
    "oggggggggggggggggo",
    "oggggggggggggggggo",
    "opllllllllllllllpo",
    ".......ccll.......",
    "..................",
    "..................",
    "..................",
)

FONT = {  # 3x5 pixel font for chalkboard and machine label
    "P": ("111", "101", "111", "100", "100"),
    "O": ("111", "101", "101", "101", "111"),
    "W": ("101", "101", "101", "111", "101"),
    "E": ("111", "100", "110", "100", "111"),
    "R": ("111", "101", "110", "101", "101"),
    "M": ("101", "111", "111", "101", "101"),
    "C": ("111", "100", "100", "100", "111"),
    "2": ("111", "001", "111", "100", "111"),
    "=": ("000", "111", "000", "111", "000"),
}


def rect(im, x0, y0, x1, y1, c):
    ImageDraw.Draw(im).rectangle([x0, y0, x1, y1], fill=c)


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), c)


def hline(im, x0, x1, y, c):
    rect(im, x0, y, x1, y, c)


def vline(im, x, y0, y1, c):
    rect(im, x, y0, x, y1, c)


def text(im, x, y, word, colour):
    for ch in word:
        for dy, row in enumerate(FONT[ch]):
            for dx, bit in enumerate(row):
                if bit == "1":
                    px(im, x + dx, y + dy, colour)
        x += 4
    return x


# ---------------------------------------------------------------- background
def draw_background():
    im = Image.new("RGBA", (SCENE_W, SCENE_H), WALL)

    # wall panel seams
    for x in range(0, SCENE_W, 40):
        vline(im, x, 15, 85, WALL_DARK)
        vline(im, x + 1, 15, 85, WALL_LIGHT)
    rect(im, 0, 15, SCENE_W - 1, 19, WALL_DARK)

    # ceiling and pipes
    rect(im, 0, 0, SCENE_W - 1, 8, CEILING)
    hline(im, 0, SCENE_W - 1, 8, CEILING_LIGHT)
    hline(im, 0, SCENE_W - 1, 9, WALL_DARK)
    rect(im, 0, 10, SCENE_W - 1, 14, PIPE)
    hline(im, 0, SCENE_W - 1, 10, PIPE_HI)
    hline(im, 0, SCENE_W - 1, 11, PIPE_HI)
    hline(im, 0, SCENE_W - 1, 14, PIPE_DARK)
    for x in range(30, SCENE_W, 60):
        rect(im, x, 9, x + 3, 15, PIPE_DARK)
        vline(im, x + 1, 9, 15, PIPE)
    for x in (18, 250):
        rect(im, x, 10, x + 3, 14, LIME)
        hline(im, x, x + 3, 14, LIME_DARK)

    # wainscot, trim, baseboard
    rect(im, 0, 86, SCENE_W - 1, 114, WAINSCOT)
    hline(im, 0, SCENE_W - 1, 86, TRIM)
    hline(im, 0, SCENE_W - 1, 87, WALL_DARK)
    for x in range(20, SCENE_W, 40):
        vline(im, x, 89, 113, FLOOR_A)
        vline(im, x + 1, 89, 113, WALL_DARK)
    rect(im, 0, 115, SCENE_W - 1, 116, BASEBOARD)

    # floor tiles
    for y in range(FLOOR_TOP, SCENE_H):
        for x in range(SCENE_W):
            tile = (x // 20 + (y - FLOOR_TOP) // 7) % 2
            px(im, x, y, FLOOR_A if tile == 0 else FLOOR_B)
    hline(im, 0, SCENE_W - 1, FLOOR_TOP, WALL_DARK)

    # lamps with dithered light cones
    for lx in (58, 202):
        vline(im, lx, 15, 20, PIPE_DARK)
        for i, half in enumerate((2, 3, 4, 5)):
            hline(im, lx - half, lx + half, 21 + i, PIPE if i else PIPE_HI)
        hline(im, lx - 3, lx + 3, 25, YELLOW)
        for y in range(26, 85):
            half = 3 + (y - 26) // 2
            for x in range(lx - half, lx + half + 1):
                if (x + y) % 2 == 0 and im.getpixel((x, y)) in (WALL, WALL_DARK, WALL_LIGHT):
                    px(im, x, y, WALL_LIGHT)

    # chalkboard (top left), with the machine's cable running beside it
    rect(im, 4, 18, 40, 37, BOARD_FRAME)
    rect(im, 5, 19, 39, 36, BOARD)
    hline(im, 5, 39, 19, hexc("#2A5048"))
    text(im, 13, 22, "E=MC2", CHALK)
    for x, y in [(8, 22), (9, 22), (8, 23), (7, 24), (8, 24), (9, 24), (8, 25), (7, 26), (8, 26), (7, 27)]:
        px(im, x, y, YELLOW)
    for x in range(10, 36):
        px(im, x, 30, CHALK if x % 3 else BOARD)
    for x in range(10, 28):
        px(im, x, 33, CHALK if x % 4 else BOARD)
    hline(im, 6, 38, 37, PIPE_DARK)
    vline(im, 43, 15, 46, PURPLE)
    vline(im, 44, 15, 46, PURPLE_DARK)

    # shelf with beakers (right wall, clear of the scientist and speech bubble)
    rect(im, 290, 70, 316, 72, PURPLE_DARK)
    hline(im, 290, 316, 70, PURPLE)
    for x in (293, 312):
        vline(im, x, 73, 78, PIPE_DARK)
    for bx, colour, h in [(293, LIME, 9), (299, PURPLE_LIGHT, 7), (305, YELLOW, 11), (311, ORANGE, 8)]:
        rect(im, bx, 69 - h, bx + 3, 69, colour)
        hline(im, bx, bx + 3, 69 - h, GLASS_HI)
        vline(im, bx + 1, 70 - h, 68, hexc("#FFFFFF", 90))

    # hazard stripes in front of the machine, soft shadow under the enclosure
    for y in range(FLOOR_TOP + 3, FLOOR_TOP + 8):
        for x in range(8, 82):
            px(im, x, y, YELLOW if (x + y) % 10 < 5 else FLOOR_A)
    for y in range(FLOOR_TOP + 1, FLOOR_TOP + 6):
        for x in range(82, 224):
            r, g, b, _ = im.getpixel((x, y))
            px(im, x, y, (int(r * 0.6), int(g * 0.6), int(b * 0.6), 255))
    return im


# ---------------------------------------------------------------- machine
def draw_machine(on):
    im = Image.new("RGBA", (MACHINE_W, MACHINE_H), CLEAR)
    # antenna and bulb
    rect(im, 26, 3, 28, 7, PIPE_DARK)
    bulb = YELLOW if on else hexc("#8B7A43")
    rect(im, 23, 0, 31, 3, bulb)
    if on:
        hline(im, 24, 30, 0, hexc("#FFE9A8"))
        for x, y in ((21, 1), (33, 1), (22, 3), (32, 3)):
            px(im, x, y, hexc("#FFE9A8", 160))
    # body
    rect(im, 0, 7, 54, 66, OUTLINE)
    rect(im, 2, 9, 52, 64, PURPLE)
    rect(im, 2, 9, 52, 11, PURPLE_LIGHT)
    rect(im, 46, 12, 52, 64, PURPLE_DARK)
    for x, y in ((4, 12), (50, 12), (4, 61), (50, 61)):
        rect(im, x, y, x + 1, y + 1, PURPLE_DARK if y < 20 else PURPLE_LIGHT)
    # screen
    rect(im, 11, 12, 43, 31, OUTLINE)
    screen = LIME if on else hexc("#2E4A33")
    rect(im, 13, 14, 41, 29, screen)
    if on:
        for y in range(15, 29, 3):
            hline(im, 13, 41, y, hexc("#8FC23F"))
        for i, x in enumerate((16, 21, 26, 31, 36)):
            h = 3 + i * 2
            rect(im, x, 28 - h, x + 2, 28, LIME_DARK)
            hline(im, x, x + 2, 28 - h, hexc("#D6F59C"))
        hline(im, 13, 41, 14, hexc("#D6F59C"))
    else:
        for y in (18, 23):
            hline(im, 15, 39, y, hexc("#244028"))
    # slot, label, buttons, bolt, vents
    rect(im, 9, 34, 45, 38, OUTLINE)
    rect(im, 10, 35, 44, 37, FLOOR_A)
    text(im, 18, 42, "POWER", CLOUD if on else hexc("#9A97A0"))
    for x, c in ((13, ORANGE), (23, LIME if on else LIME_DARK), (33, YELLOW)):
        rect(im, x, 50, x + 3, 53, OUTLINE)
        rect(im, x + 1, 51, x + 2, 52, c)
    bolt = [(27, 56), (28, 56), (29, 56), (26, 57), (27, 57), (28, 57), (25, 58), (26, 58), (27, 58),
            (24, 59), (25, 59), (26, 59), (27, 59), (28, 59), (29, 59), (27, 60), (28, 60), (26, 61),
            (27, 61), (25, 62), (26, 62), (25, 63)]
    for x, y in bolt:
        px(im, x, y, YELLOW if on else hexc("#8B7A43"))
    for y in (57, 59, 61):
        hline(im, 39, 45, y, PURPLE_DARK)
    # feet
    rect(im, 3, 67, 11, 69, OUTLINE)
    rect(im, 43, 67, 51, 69, OUTLINE)
    return im


# ---------------------------------------------------------------- enclosure
def draw_enclosure_back():
    im = Image.new("RGBA", (ENC_W, ENC_H), CLEAR)
    rng = random.Random(11)
    bands = [hexc("#2D4766"), hexc("#34516F"), hexc("#3B5B79")]
    for y in range(2, 89):
        hline(im, 2, 132, y, bands[min(2, (y - 2) // 29)])
    for x in range(12, 133, 20):
        vline(im, x, 3, 88, hexc("#2A4260"))
    for y in (31, 60):
        hline(im, 2, 132, y, hexc("#2A4260"))
    # wall vent
    rect(im, 100, 8, 116, 15, hexc("#2A4260"))
    for y in range(9, 15, 2):
        hline(im, 101, 115, y, hexc("#223955"))

    # bedding
    rect(im, 2, 89, 132, 102, SAND)
    hline(im, 2, 132, 89, SAND_LIGHT)
    hline(im, 2, 132, 102, SAND_DARK)
    for _ in range(110):
        px(im, rng.randint(2, 132), rng.randint(90, 101), SAND_DARK)
    for _ in range(60):
        px(im, rng.randint(2, 132), rng.randint(90, 101), SAND_LIGHT)

    # hay pile (left)
    hay, hay_dark = hexc("#D8B35A"), hexc("#B8923E")
    for i, (x0, x1) in enumerate(((10, 36), (8, 40), (6, 42))):
        hline(im, x0, x1, 86 + i, hay)
    for x in range(8, 42, 3):
        px(im, x, 88, hay_dark)
        px(im, x + 1, 87, hay_dark)

    # food bowl (right) with pellets
    rect(im, 104, 83, 121, 90, OUTLINE)
    rect(im, 105, 85, 120, 89, ORANGE)
    hline(im, 105, 120, 85, hexc("#F5A583"))
    hline(im, 106, 119, 90, OUTLINE)
    for x in (108, 111, 114, 117):
        px(im, x, 83, hexc("#8A5A3A"))
        px(im, x + 1, 84, hexc("#6B4429"))
    # water bottle on the left wall
    rect(im, 8, 14, 14, 45, OUTLINE)
    rect(im, 9, 15, 13, 44, hexc("#5BB8E8"))
    vline(im, 10, 16, 43, hexc("#A8E2FF"))
    hline(im, 9, 13, 15, hexc("#8FD3F5"))
    rect(im, 9, 12, 13, 13, PIPE)
    rect(im, 10, 46, 12, 52, PIPE)
    rect(im, 9, 53, 13, 55, PIPE_HI)
    px(im, 11, 56, hexc("#A8E2FF"))
    return im


def draw_enclosure_front():
    im = Image.new("RGBA", (ENC_W, ENC_H), CLEAR)
    rect(im, 2, 2, 132, 102, hexc("#7FD0F0", 41))  # 16% glass tint (spec)
    rect(im, 0, 0, 134, 1, GLASS)
    rect(im, 0, 0, 1, 104, GLASS)
    rect(im, 133, 0, 134, 104, GLASS)
    rect(im, 0, 103, 134, 104, GLASS)
    hline(im, 0, 134, 0, GLASS_HI)
    vline(im, 0, 0, 104, GLASS_HI)
    for x, y in ((0, 0), (130, 0), (0, 100), (130, 100)):
        rect(im, x, y, x + 4, y + 4, PIPE)
        rect(im, x + 1, y + 1, x + 3, y + 3, PIPE_HI)
        px(im, x + 2, y + 2, PIPE_DARK)
    for x in range(20, 116, 6):
        px(im, x, 1, hexc("#4F8DB0"))
    # reflections: the spec's soft shine bar plus glints
    rect(im, 7, 8, 10, 37, hexc("#FFFFFF", 50))
    for i in range(9):
        px(im, 22 + i, 24 - i, hexc("#FFFFFF", 110))
        px(im, 23 + i, 24 - i, hexc("#FFFFFF", 110))
    for i in range(5):
        px(im, 34 + i, 24 - i, hexc("#FFFFFF", 70))
    for i in range(6):
        px(im, 116 - i, 70 + i, hexc("#FFFFFF", 80))
    for x, y in ((120, 14), (119, 14), (121, 14), (120, 13), (120, 15)):
        px(im, x, y, hexc("#FFFFFF", 150))
    hline(im, 6, 128, 100, hexc("#FFFFFF", 35))
    return im


# ---------------------------------------------------------------- assemble + preview
def scale(im, factor):
    return im.resize((im.width * factor, im.height * factor), Image.NEAREST)


def compose_preview(background, machine, enc_back, enc_front, hamster_img, scientist_img):
    scene = scale(background, SCALE)
    scene.alpha_composite(scale(machine, SCALE), MACHINE_POS)
    scene.alpha_composite(scale(enc_back, SCALE), ENCLOSURE_POS)
    hx = ENCLOSURE_POS[0] + HAMSTER_IN_ENCLOSURE[0]
    hy = ENCLOSURE_POS[1] + HAMSTER_IN_ENCLOSURE[1]
    scene.alpha_composite(scale(hamster_img, HAMSTER_SCALE), (hx, hy))
    scene.alpha_composite(scale(enc_front, SCALE), ENCLOSURE_POS)
    if scientist_img is not None:
        scene.alpha_composite(scale(scientist_img, SCIENTIST_SCALE), SCIENTIST_POS)
    bx, by, bw, bh = BUBBLE_RECT
    d = ImageDraw.Draw(scene)
    d.rectangle([bx, by, bx + bw, by + bh], fill=hexc("#F4F4FA"), outline=OUTLINE, width=4)
    d.text((bx + 14, by + 14), "Excellent! My machine lives", fill=NAVY)
    d.text((bx + 14, by + 32), "another day!", fill=NAVY)
    return scene


def main():
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    out = os.path.join(root, "assets", "lab")
    docs = os.path.join(root, "docs", "design")
    os.makedirs(out, exist_ok=True)
    os.makedirs(docs, exist_ok=True)

    background = draw_background()
    machine_off, machine_on = draw_machine(False), draw_machine(True)
    enc_back, enc_front = draw_enclosure_back(), draw_enclosure_front()
    background.save(os.path.join(out, "lab_background.png"))
    machine_off.save(os.path.join(out, "power_machine_off.png"))
    machine_on.save(os.path.join(out, "power_machine_on.png"))
    enc_back.save(os.path.join(out, "enclosure_back.png"))
    enc_front.save(os.path.join(out, "enclosure_front.png"))
    for name, grid in (("sleeping_pod", POD_OPEN), ("sleeping_pod_canopy", POD_CANOPY)):
        pod = Image.new("RGBA", (18, 14))
        pod.putdata([POD_PALETTE[pixel] for row in grid for pixel in row])
        pod.save(os.path.join(out, name + ".png"))

    hamster_img = Image.open(os.path.join(root, "assets", "pet", "hamster_normal.png")).convert("RGBA")
    sci_path = os.path.join(root, "assets", "sprites", "scientist_neutral.png")
    scientist_img = Image.open(sci_path).convert("RGBA") if os.path.exists(sci_path) else None
    preview = compose_preview(background, machine_on, enc_back, enc_front, hamster_img, scientist_img)
    preview.save(os.path.join(docs, "lab_preview.png"))
    print("wrote lab assets and preview")


if __name__ == "__main__":
    sys.exit(main())
