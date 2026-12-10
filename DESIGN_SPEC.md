# Task or Trouble - UI Design Spec (for coding AI)

A productivity game: real-life tasks earn coins and keep a pixel hamster happy. Style: Stardew Valley-inspired pixel art, original designs. Fixed window 1280x720.

## How to use this package
- `DESIGN_SPEC.md` (this file): measurements and rules. Treat as the source of truth.
- `assets/`: ready PNG sprites and item icons (1x pixel size, transparent). Scale up with NO smoothing.
- `screens-source/*.dc.html`: the mockups as plain HTML/CSS. Use them only to read exact sizes, colors and text. Ignore the `<x-dc>`, `<helmet>` and `support.js` wrapper, which belongs to the design viewer. Inline styles hold the real values.
- Screenshots of each screen (if provided alongside) show the intended look. If the spec and a screenshot disagree, ask.

## Global rules
- Pixel art must stay sharp: nearest-neighbor scaling only. In JavaFX: `ImageView.setSmooth(false)` and `setPreserveRatio(true)`; use whole-number scales (hamster 14x, scientist 8x, item icons 7x).
- Font: "Press Start 2P" (Google Fonts, free). Download the .ttf from Google Fonts, put it in `assets/fonts/`, and load it with `Font.loadFont`. Sizes: 18 screen title, 16 top bar, 12 headings and prices, 11 body and buttons, 10 small, 9 labels, 8 tiny.
- No rounded corners anywhere. Borders are solid 3-4px. Buttons are real controls with a visible label.

### Palette
| Name | Hex | Use |
|---|---|---|
| Navy | #292D3E | Window and panel background |
| Slate | #353A52 | Content area, tiles, inactive nav |
| Deep | #1D2030 | Top bar, nav bar, borders |
| Outline | #2A2238 | Pixel outlines, button borders |
| Purple | #7952CC | Bar separators, goal chips, machine |
| Lime | #A6D854 | Primary buttons, active tab, progress fill |
| Yellow | #FFD166 | Coins, titles, bonus text |
| Orange | #EF8354 | Hard difficulty, warnings |
| Cloud | #F4F1E8 | Main text on dark |
| Mist | #C8CCE0 | Secondary text on dark |
| Glass | #7FD0F0 | Enclosure glass, tears |

Difficulty colors: Easy #A6D854, Medium #FFD166, Hard #EF8354 (dark text #292D3E on all three).

## Shared layout (every screen except cutscene)
Window 1280x720, vertical stack:
1. **Top bar**, height 72, bg Deep, bottom border 4 Purple, side padding 32. Left: "TASK OR TROUBLE" (16, Yellow). Center: "HAPPINESS" label (10) + bar 260x24 (border 4 Outline, track Navy, fill Lime with a stripe every 14px, width = happiness %) + "82/100" (10). Right: coin icon 24x24 + coin count (16, Yellow).
2. **Content**, height 552, bg Slate, padding 24 32.
3. **Nav bar**, height 96, bg Deep, top border 4 Purple, padding 20 32, six buttons 180x56, gap 16, centered: HOME, TASKS, GOALS, SHOP, ITEMS, SETTINGS. Active: bg Lime, text Navy. Inactive: bg Slate, text Cloud. Border 4 Deep, font 11.

### Reusable components
- **Tab**: height 40, border 4 Deep, font 10. Selected: Lime bg, Navy text. Unselected: Navy bg, Cloud text.
- **Panel**: bg Navy, border 4 Deep, padding 20 (cards use padding 16).
- **Primary button**: bg Lime, border 4 Outline (3 on small), text Navy.
- **Disabled/owned button**: bg #3B4160, text Mist.
- **Progress bar**: height 24, border 4 Outline, track Slate, fill Lime striped.
- **Text input**: height 36, bg Navy, border 3 Outline, text Cloud (10), padding 0 10, label above (9, Mist).
- **Coin amount**: coin icon + number in Yellow.

## Screens

### Home / Laboratory (content area is 1280x552, absolute positions)
- Floor strip: y=468, height 84, bg Deep, top border 4 Outline.
- Machine: x=64, y=186, 220x282, bg Purple, border 6 Outline; inside: green window 110x64 (Lime, border 6), dark bar 140x20, "POWER" (10).
- Glass enclosure: x=340, y=48, 540x420, border 8 Glass, bg Glass at 16% opacity. Inside: bedding along the bottom (56 high, #C9A66B), pink bed 120x40 at left 36, orange bowl 64x24 at right 44, soft white glass shine bar 16x120 at (28,32).
- Hamster: 224x224 (14x), centered in enclosure, bottom 28 (feet rest on the bedding). Sprite changes with happiness: 75-100 happy, 50-74 normal, 25-49 grumpy, 0-24 sulking.
- Scientist: x=1000, y=276, 128x192 (8x).
- Speech bubble: x=920, y=96, width 300, padding 16, bg #F4F4FA, border 4 Outline, text 10 Navy, pointer square under it.

### Tasks
Two columns: left list (flex), gap 24, right form panel 380 wide.
- Header: "TASKS" (18, Yellow, 140 wide) + tabs ACTIVE / COMPLETED / FAILED (140 each, gap 20).
- Task row: height 72, panel style, padding 0 16, gap 16. Parts: difficulty badge 88x28 (9, centered), title (11) over a line with deadline (9; Orange if due within hours, else Mist) and optional goal chip (Purple bg, 8, padding 3x6), reward = coin + "+N" (12, 90 wide), COMPLETE button 140x40. Rows gap 12.
- Rewards: Easy +10, Medium +25, Hard +50. A task must be at least 10 minutes old when completed to pay out.
- Daily task/goal income is capped at 200 coins; the cap resets on a new calendar day.
- Form panel: "NEW TASK" (12, Lime), fields TASK NAME, DEADLINE, DIFFICULTY (three equal buttons EASY/MEDIUM/HARD, one selected), GOAL (OPTIONAL), CREATE TASK button height 48.

### Shop
- Header: "SHOP" + tabs ALL (120), FOOD (120), PROTECTION (160), COSMETIC (140).
- Grid 4 columns, gap 16 rows / 20 columns. Card height 220, padding 16: icon tile 72x72 (Slate, border 3 Deep, icon 56x56), name (11), effect (8, Mist), bottom row: coin price (12) left, BUY button 96x36 right.
- Items: Snack 15 (restores 15 happiness), Favorite Food 30 (restores 35), Protective Helmet 50 (halves next penalty), Scientist Distraction 40 (blocks next penalty), Top Hat 50 (OWNED example), Sunglasses 25, Rubber Duck 50, Pet Bed 100.

### Goals
- Left: "GOALS" + goal cards (height 132, gap 12): title (12) + bonus chip on the right ("BONUS +50" with coin, or lime "BONUS CLAIMED" when done), progress bar + "3/5 TASKS" (10), bonus note (9, Yellow). Completed goals have a full bar and a Lime note.
- Right panel 380: "NEW GOAL", GOAL NAME input, "ADD TASKS" checklist (checkbox 18x18 + task title, 9), bonus note, CREATE GOAL button.
- Goal bonus: 50 coins + 20 happiness, awarded once, and only when the goal has at least 2 tasks (all completed and reward-eligible).

### Inventory ("ITEMS")
- Left: tabs ALL/FOOD/PROTECTION/COSMETIC, grid 3 columns gap 16, card height 220 like the shop, but with an "OWNED xN" or "EQUIPPED" line and a full-width action button: USE (food), ACTIVATE (protective), REMOVE/EQUIP (cosmetic), PLACE (furniture). Equipped card has a Lime border.
- Right panel 380: "EQUIPPED", hamster preview 224 wide wearing its hat, then three 72x72 slots: HAT, GLASSES, DECOR (equipped slot border Lime, empty slot border Deep).

### Settings
- Centered panel 720 wide, padding 28. Rows height 56 with a 3px Deep divider: MUSIC (switch), MUSIC VOLUME (slider 240 wide + %), SOUND EFFECTS (switch), EFFECTS VOLUME (slider), AUTO-SAVE (switch). Footer note (9, Mist).
- Switch: 72x32, border 3 Outline, on = Lime bg with knob right + "ON" text, off = #3B4160 with knob left + "OFF".

## Sprites (in `assets/sprites`, 1px margin so outlines are not clipped)
- Hamster 18x18: hamster_happy, _normal, _grumpy, _sulking.
- Scientist 18x26: scientist_neutral (default dialogue), _excited (task done), _frustrated (task failed), _laughing (consequence).
- Items 8x8 in `assets/items`: snack, favorite_food, protective_helmet, scientist_distraction, top_hat, sunglasses, rubber_duck, pet_bed, coin.
- Still to draw by the team (not in this package): hamster eating/sleeping/celebrating/wet/slime/dizzy/soot/transformed/surprised, laboratory backgrounds, four cutscene scenes, effect sprites.

## Suggested prompt for the coding AI
"Build the Task or Trouble UI in Java with JavaFX using DESIGN_SPEC.md and the files in assets/. Create one FXML or code-built view per screen, a shared layout with the top bar and nav bar, and one CSS file with the palette. Keep UI code separate from game logic (Task, Goal, Pet, Shop, Inventory classes are written by teammates). Use placeholder data. Use nearest-neighbor scaling for all pixel art."
