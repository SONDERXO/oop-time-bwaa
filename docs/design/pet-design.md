# Pet design: Pixel Hamster (B01)

Master sprite: `assets/pet/hamster_master.png` (14x15 px, transparent background, "Normal" face).
Preview: `docs/design/hamster_master_preview.png`.
Regenerate with `py -3 tools/sprites/hamster.py` (needs Python 3 and Pillow).

## Design notes
- A pixel-for-pixel copy of the team's reference design (`Photos/hamster_design.png`, Normal face), stored as a character grid in the script. It was checked cell by cell against the reference: 210 of 210 cells match.
- Flat colours, thick plum outline, small ears with a pink inner pixel, wide-set tall eyes, pink nose on cream, 2-pixel mouth with whiskers, pink cheeks.
- Display at integer scales only (e.g. 8x or 10x in the lab) with nearest-neighbour scaling so pixels stay crisp.

## Palette
| Role | Hex |
|---|---|
| Outline | `#2A2238` |
| Orange | `#E8A856` |
| Pink (inner ears, cheeks) | `#F29AA8` |
| Cream | `#FFF0D2` |
| Nose | `#D9667A` |

## Mood states (to be drawn in B05, copied from the reference sheet)
Only the face rows change per mood: eyes (rows 5-6), nose (row 7), whiskers/mouth/cheeks (rows 8-9).

| Mood | Happiness |
|---|---|
| Happy | 75-100 |
| Normal | 50-74 (this master) |
| Grumpy | 25-49 |
| Sulking | 0-24 |
