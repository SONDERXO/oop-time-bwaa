"""Generates the laboratory pixel art for Task or Trouble (B07).

Usage (from the repo root):
    py -3 tools/sprites/lab.py

Native resolution: the lab scene is 120x58 pixels and is shown at 8x (960x464) so every pixel in the
scene is the same size as a pixel of the hamster sprite (14x15).

Writes to assets/lab/:
    lab_background.png        120x58  wall, ceiling pipes, lamps, shelf, chalkboard, floor
    power_machine_off.png     18x30   the productivity-powered machine, idle
    power_machine_on.png      18x30   same machine running
    enclosure_back.png        46x42   inside of the glass enclosure (behind the pet)
    enclosure_front.png       46x42   frame, glass reflections and base (in front of the pet)
and docs/design/lab_preview.png with everything assembled.

Layout in scene pixels (see LAB_LAYOUT at the bottom, mirrored by src/ui/LabPanel.java):
    machine at (5, 20), enclosure at (30, 8), hamster at (enclosure + (16, 19)), scientist around x=86.
"""
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
import hamster  # noqa: E402

SCENE_W, SCENE_H = 120, 58
ENC_W, ENC_H = 46, 42
MACHINE_W, MACHINE_H = 18, 30
SCALE = 8

LAB_LAYOUT = {
    "machine": (5, 20),
    "enclosure": (30, 8),
    "pet_in_enclosure": (16, 19),
    "scientist": (86, 31),
    "bubble": (80, 8),
}


def hexc(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


# Palette: the team's navy / purple / lime identity, with extra tones for lighting and depth.
WALL = hexc("#343960")
WALL_DARK = hexc("#2B2F4C")
WALL_LIGHT = hexc("#3F4575")
WAINSCOT = hexc("#262A44")
TRIM = hexc("#4C5390")
FLOOR_A = hexc("#1F2238")
FLOOR_B = hexc("#282C4B")
BASEBOARD = hexc("#171829")
CEILING = hexc("#3B2F6B")
CEILING_LIGHT = hexc("#5A46A0")
PIPE = hexc("#5A5F8F")
PIPE_HI = hexc("#7B82B8")
PIPE_DARK = hexc("#3E4270")
PURPLE = hexc("#7952CC")
PURPLE_DARK = hexc("#53379A")
PURPLE_LIGHT = hexc("#A383F0")
LIME = hexc("#A6D854")
LIME_DARK = hexc("#6FA02F")
YELLOW = hexc("#FFD166")
ORANGE = hexc("#EF8354")
GLASS = hexc("#7CC8F0")
GLASS_HI = hexc("#BDE9FF")
SAND = hexc("#C9A86A")
SAND_DARK = hexc("#A8874E")
SAND_LIGHT = hexc("#DDC088")
BOARD = hexc("#1F3B36")
BOARD_FRAME = hexc("#6B4F3A")
CHALK = hexc("#E8F0E8")
OUTLINE = hexc("#2A2238")
CLEAR = (0, 0, 0, 0)


def rect(im, x0, y0, x1, y1, c):
    ImageDraw.Draw(im).rectangle([x0, y0, x1, y1], fill=c)


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), c)


def hline(im, x0, x1, y, c):
    rect(im, x0, y, x1, y, c)


def vline(im, x, y0, y1, c):
    rect(im, x, y0, x, y1, c)


# ---------------------------------------------------------------- background
def draw_background():
    im = Image.new("RGBA", (SCENE_W, SCENE_H), WALL)
    floor_top = 50

    # wall: vertical panel seams and a darker upper band under the ceiling
    for x in range(0, SCENE_W, 20):
        vline(im, x, 8, 34, WALL_DARK)
        vline(im, x + 1, 8, 34, WALL_LIGHT)
    rect(im, 0, 8, SCENE_W - 1, 10, WALL_DARK)

    # ceiling and pipes
    rect(im, 0, 0, SCENE_W - 1, 4, CEILING)
    hline(im, 0, SCENE_W - 1, 4, CEILING_LIGHT)
    hline(im, 0, SCENE_W - 1, 5, WALL_DARK)
    rect(im, 0, 6, SCENE_W - 1, 8, PIPE)
    hline(im, 0, SCENE_W - 1, 6, PIPE_HI)
    hline(im, 0, SCENE_W - 1, 8, PIPE_DARK)
    for x in (14, 44, 74, 104):
        rect(im, x, 5, x + 2, 9, PIPE_DARK)
        vline(im, x + 1, 5, 9, PIPE)
    for x in (8, 98):
        rect(im, x, 6, x + 1, 8, LIME)
        hline(im, x, x + 1, 8, LIME_DARK)

    # wainscot and trim
    rect(im, 0, 34, SCENE_W - 1, floor_top - 1, WAINSCOT)
    hline(im, 0, SCENE_W - 1, 34, TRIM)
    hline(im, 0, SCENE_W - 1, 35, WALL_DARK)
    for x in range(10, SCENE_W, 20):
        vline(im, x, 36, floor_top - 2, FLOOR_A)

    # floor: baseboard then tiles
    rect(im, 0, floor_top - 1, SCENE_W - 1, floor_top, BASEBOARD)
    for y in range(floor_top + 1, SCENE_H):
        for x in range(SCENE_W):
            tile = (x // 10 + (y - floor_top - 1) // 4) % 2
            px(im, x, y, FLOOR_A if tile == 0 else FLOOR_B)
    hline(im, 0, SCENE_W - 1, floor_top + 1, WALL_DARK)

    # lamps with light cones
    for lx in (38, 82):
        vline(im, lx, 9, 12, PIPE_DARK)
        rect(im, lx - 3, 13, lx + 3, 14, PIPE)
        hline(im, lx - 3, lx + 3, 13, PIPE_HI)
        rect(im, lx - 2, 15, lx + 2, 15, YELLOW)
        for y in range(16, 36):
            half = 2 + (y - 16) // 2
            for x in range(lx - half, lx + half + 1):
                if (x + y) % 2 == 0 and im.getpixel((x, y)) in (WALL, WALL_DARK, WALL_LIGHT, WAINSCOT):
                    px(im, x, y, WALL_LIGHT if im.getpixel((x, y)) != WAINSCOT else WALL_DARK)

    # cable from the machine up to the ceiling pipe (drawn before the chalkboard so it passes behind it)
    vline(im, 13, 9, 20, PURPLE)
    vline(im, 14, 9, 20, PURPLE_DARK)

    # chalkboard (top left, above the machine)
    rect(im, 3, 11, 28, 19, BOARD_FRAME)
    rect(im, 4, 12, 27, 18, BOARD)
    hline(im, 4, 27, 12, hexc("#2A5048"))
    for x, y in [(8, 13), (9, 13), (8, 14), (7, 15), (8, 15), (9, 15), (8, 16), (7, 17)]:
        px(im, x, y, YELLOW)
    for x, y in [(12, 13), (13, 13), (14, 13), (15, 13), (12, 14), (15, 14), (12, 15), (15, 15), (12, 16), (13, 16),
                 (14, 16), (15, 16), (18, 15), (19, 15), (20, 15), (21, 15), (21, 14), (21, 16), (22, 15),
                 (18, 17), (19, 17), (20, 17), (24, 14), (25, 15), (24, 16)]:
        px(im, x, y, CHALK)
    hline(im, 5, 26, 19, PIPE_DARK)

    # shelf with beakers (right wall)
    rect(im, 106, 32, 119, 33, PURPLE_DARK)
    hline(im, 106, 119, 32, PURPLE)
    for x in (108, 117):
        vline(im, x, 34, 36, PIPE_DARK)
    for bx, colour, h in [(108, LIME, 5), (112, PURPLE_LIGHT, 4), (116, ORANGE, 4)]:
        rect(im, bx, 32 - h, bx + 2, 31, colour)
        hline(im, bx, bx + 2, 32 - h, GLASS_HI)

    # hazard stripes in front of the machine, soft shadow under the enclosure
    for y in range(floor_top + 2, floor_top + 5):
        for x in range(3, 25):
            px(im, x, y, YELLOW if (x + y) % 6 < 3 else FLOOR_A)
    for y in range(floor_top + 1, floor_top + 4):
        for x in range(29, 78):
            c = im.getpixel((x, y))
            px(im, x, y, tuple(int(v * 0.65) for v in c[:3]) + (255,))

    return im


# ---------------------------------------------------------------- machine
def draw_machine(on):
    im = Image.new("RGBA", (MACHINE_W, MACHINE_H), CLEAR)
    # antenna and bulb
    vline(im, 8, 1, 3, PIPE_DARK)
    vline(im, 9, 1, 3, PIPE_DARK)
    bulb = YELLOW if on else hexc("#8B7A43")
    rect(im, 7, 0, 10, 1, bulb)
    if on:
        for x, y in ((6, 0), (11, 0), (8, -1), (9, -1)):
            px(im, x, y, hexc("#FFE9A8"))
    # body
    rect(im, 0, 4, 17, 27, OUTLINE)
    rect(im, 1, 5, 16, 26, PURPLE)
    rect(im, 1, 5, 16, 6, PURPLE_LIGHT)
    rect(im, 14, 7, 16, 26, PURPLE_DARK)
    # screen
    rect(im, 3, 8, 13, 15, OUTLINE)
    screen = LIME if on else hexc("#2E4A33")
    rect(im, 4, 9, 12, 14, screen)
    if on:
        for i, x in enumerate((5, 7, 9, 11)):
            rect(im, x, 14 - i - 1, x + 1, 14, LIME_DARK)
        hline(im, 4, 12, 9, hexc("#C9F08A"))
    else:
        for y in (10, 12):
            hline(im, 4, 12, y, hexc("#244028"))
    # slot, buttons and bolt icon
    rect(im, 3, 17, 13, 18, OUTLINE)
    for x, c in ((4, ORANGE), (7, LIME if on else LIME_DARK), (10, YELLOW)):
        rect(im, x, 20, x + 1, 21, c)
    bolt = [(8, 22), (7, 23), (8, 23), (7, 24), (8, 25)]
    for x, y in bolt:
        px(im, x, y, YELLOW if on else hexc("#8B7A43"))
    # feet
    rect(im, 1, 28, 4, 29, OUTLINE)
    rect(im, 13, 28, 16, 29, OUTLINE)
    return im


# ---------------------------------------------------------------- enclosure
def draw_enclosure_back():
    im = Image.new("RGBA", (ENC_W, ENC_H), CLEAR)
    rng = random.Random(7)
    # back wall: three soft bands
    bands = [hexc("#2D4766"), hexc("#34516F"), hexc("#3B5B79")]
    for y in range(2, 30):
        c = bands[min(2, (y - 2) // 10)]
        hline(im, 2, 43, y, c)
    for x in range(8, 42, 10):
        vline(im, x, 3, 28, hexc("#2A4260"))
    # sandy floor
    rect(im, 2, 29, 43, 36, SAND)
    hline(im, 2, 43, 29, SAND_LIGHT)
    hline(im, 2, 43, 36, SAND_DARK)
    for _ in range(40):
        px(im, rng.randint(2, 43), rng.randint(30, 35), SAND_DARK)
    for _ in range(20):
        px(im, rng.randint(2, 43), rng.randint(30, 35), SAND_LIGHT)
    return im


def draw_enclosure_front():
    im = Image.new("RGBA", (ENC_W, ENC_H), CLEAR)
    tint = hexc("#7CC8F0", 26)
    rect(im, 2, 2, 43, 36, tint)
    # frame
    rect(im, 0, 0, 45, 1, GLASS)
    rect(im, 0, 0, 1, 36, GLASS)
    rect(im, 44, 0, 45, 36, GLASS)
    hline(im, 0, 45, 0, GLASS_HI)
    vline(im, 0, 0, 36, GLASS_HI)
    # air holes in the top bar
    for x in range(10, 38, 4):
        px(im, x, 1, hexc("#4F8DB0"))
    # reflections
    for i in range(7):
        px(im, 6 + i, 12 - i, hexc("#FFFFFF", 120))
        px(im, 7 + i, 12 - i, hexc("#FFFFFF", 120))
    for i in range(4):
        px(im, 12 + i, 12 - i, hexc("#FFFFFF", 80))
    for i in range(3):
        px(im, 38 - i, 27 + i, hexc("#FFFFFF", 90))
    px(im, 36, 5, hexc("#FFFFFF", 120))
    px(im, 37, 4, hexc("#FFFFFF", 120))
    px(im, 37, 6, hexc("#FFFFFF", 120))
    px(im, 38, 5, hexc("#FFFFFF", 120))
    # base plinth with LEDs and vents
    rect(im, 0, 37, 45, 41, OUTLINE)
    rect(im, 1, 37, 44, 40, PURPLE)
    hline(im, 1, 44, 37, PURPLE_LIGHT)
    hline(im, 1, 44, 40, PURPLE_DARK)
    for x in (5, 9, 13):
        px(im, x, 39, LIME)
    px(im, 17, 39, ORANGE)
    for x in range(26, 42, 2):
        vline(im, x, 38, 39, PURPLE_DARK)
    return im


# ---------------------------------------------------------------- assemble + preview
def compose_scene(background, machine, enc_back, enc_front, pet, machine_on=True):
    scene = background.copy()
    mx, my = LAB_LAYOUT["machine"]
    scene.alpha_composite(machine, (mx, my))
    ex, ey = LAB_LAYOUT["enclosure"]
    scene.alpha_composite(enc_back, (ex, ey))
    px_, py_ = LAB_LAYOUT["pet_in_enclosure"]
    scene.alpha_composite(pet, (ex + px_, ey + py_))
    scene.alpha_composite(enc_front, (ex, ey))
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

    pet = hamster.to_image(hamster.NORMAL)
    scene = compose_scene(background, machine_on, enc_back, enc_front, pet)
    scene.resize((SCENE_W * SCALE, SCENE_H * SCALE), Image.NEAREST).save(os.path.join(docs, "lab_preview.png"))
    print("wrote lab assets and preview")


if __name__ == "__main__":
    sys.exit(main())
