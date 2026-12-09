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

## Mood sprites (B05)
All four are pixel-for-pixel copies of the reference sheet, checked cell by cell (210/210 each). Only the face changes.

| Mood | Happiness | File | Face |
|---|---|---|---|
| Happy | 75-100 | `assets/pet/hamster_happy.png` | Open mouth with whisker dots |
| Normal | 50-74 | `assets/pet/hamster_normal.png` | Closed mouth block under the nose (also `hamster_master.png`) |
| Grumpy | 25-49 | `assets/pet/hamster_grumpy.png` | Angled brow pixels, frown with whisker dots |
| Sulking | 0-24 | `assets/pet/hamster_sulking.png` | Closed eyes, blue tears, frown |

Side-by-side preview: `docs/design/hamster_moods_preview.png`. The sulking tear colour is `#80D0F0`.
The file name suffix matches the mood name, so the UI can load `hamster_<mood in lowercase>.png` for a pet's current mood (see `MoodState` in `src/pet`).
