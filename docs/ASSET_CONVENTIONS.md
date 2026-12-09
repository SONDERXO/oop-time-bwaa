# Asset Folders & Naming Conventions (F07)

## Folders
- `assets/sprites/` — character sprites (hamster/scientist expressions)
- `assets/pet/` — pet mood sprites, blink frames, effects, consequence overlays
- `assets/lab/` — home/lab background and enclosure/machine art
- `assets/items/` — shop/inventory item icons (food/cosmetic/utility/coin)
- `assets/cutscenes/` — opening cutscene scene images
- `assets/audio/` — background music and sound effects (`.wav`)
- `assets/fonts/` — pixel fonts (`.ttf`)

## Naming
- Use lowercase snake_case.
- Sprites: `<character>_<state>.png` (e.g. `hamster_happy.png`, `scientist_excited.png`)
- Blink frames: `<sprite>_blink.png`
- Consequence overlays: `<effect_name>_overlay.png`
- Audio: short functional names (`bgm.wav`, `click.wav`, `complete.wav`, `buy.wav`, `fail.wav`, `pet.wav`)
- Cutscenes: `sceneN_name.png`

## Formats / Pixel-Art Rules
- Images: PNG with transparency where needed.
- Audio: WAV (Java Sound compatible).
- Fonts: TTF.
- Pixel art should be authored at a base size and scaled by whole-number factors.
- Rendering uses nearest-neighbor scaling (no blur) via `PixelAssets.scaleNearest(...)`.

## UI/Visual Guidelines (F05 reference)
- Pixel-art UI, limited palette (see `ui/PixelAssets` colors).
- Pixel font: Press Start 2P (`assets/fonts/PressStart2P.ttf`) with fallback.
- Panels/buttons/dialogue use dark navy/slate panels with pixel borders and high-contrast text.
