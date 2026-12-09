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

## Consequence effects (B05 / B10)
One transparent effect layer per consequence in `ConsequenceCatalog`, in `assets/pet/consequences/`:
`water_spray`, `cream_pie`, `loud_buzzer`, `spinning_machine`, `spring_launcher`, `slime_shower`, `temporary_transformation`, `malfunctioning_invention`, `soot_explosion`.

- `<slug>_overlay.png` is the effect only (18x19, transparent). To show it on any mood: draw the mood sprite (14x15) at offset (2, 2), then the overlay at (0, 0). All moods share the same silhouette, so one overlay fits all four.
- `hamster_sulking_<slug>.png` is the ready-made result on the Sulking face.
- Preview of all nine: `docs/design/hamster_consequences_preview.png`.
- Regenerate with `py -3 tools/sprites/consequences.py`.
- These are original designs (no team reference existed), in the same palette plus water blue, slime green, magic purple and smoke grey. `temporary_transformation` is shown as magic sparkles; a full transformed sprite can be added if the team wants one.

## Idle animation and effects (B16)
Implemented in `HomePanel.advanceAnimation` (60 ms timer):
- **Bounce:** the hamster moves up one sprite pixel (14 px) every 800 ms. A sulking pet stays still.
- **Blink:** every 3.6 to 5 s the eyes close for 170 ms using `hamster_<mood>_blink.png` (happy, normal, grumpy; sulking eyes are already closed).
- **Shake:** when a consequence hits, the hamster and its overlay jitter for 0.7 s, then the effect stays for 3.5 s.
- **Reward:** completing a task shows `assets/pet/effects/reward_overlay.png` (hearts and sparkles) for 1.6 s, via `HomeVisuals.playRewardAnimation`.
- Hat, sunglasses and overlays move with the hamster. Regenerate art with `py -3 tools/sprites/hamster.py` and `py -3 tools/sprites/consequences.py`.
