# Pet design: Pixel Hamster (B01)

Master sprite: `assets/pet/hamster_master.png` (32x32 px, transparent background, "Normal" face).
Preview sheet: `docs/design/hamster_master_preview.png`.
Regenerate with `py -3 tools/sprites/hamster.py` (needs Python 3 and Pillow).

## Design notes
- Based on the team reference mockup (`Photos/hamster_design.png`): chunky orange hamster, cream muzzle, pink nose and cheeks, dark plum outline.
- Improvements over the mockup: full sitting body (arms, belly, feet) so it fits the glass enclosure, forehead stripes, a lighter highlight tone and a darker shade tone for depth, a smile that reads clearly at 1x.
- Pixel-perfect symmetry; all shapes are generated from the script, so variants stay consistent.
- Display at integer scales only (8x or 10x in the lab) with nearest-neighbour scaling so pixels stay crisp.

## Palette
| Role | Hex |
|---|---|
| Outline | `#2A2238` |
| Orange (base) | `#E8A857` |
| Orange shade | `#C9843E` |
| Orange light | `#F5C882` |
| Cream | `#FFF0D2` |
| Cream shade | `#EAD3AE` |
| Pink (cheeks, inner ear) | `#F29AA8` |
| Nose | `#D9667A` |

Orange base, cream, pink, and outline come from the reference mockup; shade, light, cream shade and nose are additions.

## Mood states (to be drawn in B05)
`draw_face(img, mood)` in the script is the single place that changes per mood.

| Mood | Happiness | Face |
|---|---|---|
| Happy | 75-100 | Open smile, sparkle eyes |
| Normal | 50-74 | Small smile (this master) |
| Grumpy | 25-49 | Flat mouth, angled brows |
| Sulking | 0-24 | Downturned mouth, teardrop |
