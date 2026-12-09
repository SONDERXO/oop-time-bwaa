# Pet system, animation and consequence test report (B20)

Date: 2026-12-09. JDK 17. Run from the repository root.

## Automated (all passing)
| Suite | Checks | Covers |
|---|---|---|
| `PetSystemTests` | 32 | Happiness clamping, mood bands (75/50/25), mood keys, validation, use through `PetApi` / `Pet` |
| `ConsequenceTests` | 21 | Difficulty to level mapping, 3 consequences per level, seeded random pick, read-only catalogue |
| `InteractionTests` | 19 | Petting / Playing gains, cooldowns, no gain at max happiness, delta reporting |
| `HomePanelTests` | 25 | Every mood sprite, blink frame, consequence overlay, reward overlay and lab asset exists; Home screen renders in all four moods, with all 9 consequences; 10 simulated seconds of idle animation, reward and shake in every mood |
| `TaskSystemTests` (existing) | 46 | Task and goal logic |

Also checked: `SaveManager` save/load roundtrip restores happiness with the `Hamster`; the real `HomePanel` was rendered headless in
happy, sulking + slime, top hat + pet bed, sunglasses + soot, sunglasses + pie, and reward states and the screenshots inspected.

## Manual checklist (needs a person at a real window, not yet done)
- [ ] Launch the game; the hamster bounces and blinks.
- [ ] PET and PLAY: happiness rises, the button shows a cooldown and re-enables.
- [ ] Click the hamster: same as PET.
- [ ] Complete a task: hearts and sparkles appear, coins and happiness rise.
- [ ] Let a task expire: a consequence effect shows and the hamster shakes; happiness drops by 5 / 10 / 15.
- [ ] Drain happiness below 25: sulking face, no bounce, machine turns off.
- [ ] Buy and equip a top hat, sunglasses, decor: they follow the hamster on Home and in Items.
- [ ] Close and reopen: happiness and equipped items are restored.
