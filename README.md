# OOP Time Bwaa

To-do list game with a pet mechanic, reward system, and shop system (Java).

## Tech stack
- Language: Java (JDK 17+)
- GUI: Swing (standard library)
- Storage: Local JSON save

This matches the OOP course requirements (encapsulation, inheritance, polymorphism, abstraction) and runs with no external dependencies.

## Project structure
- `src/core` - shared game coordination (`GameManager`, placeholder APIs)
- `src/tasks` - task models and task management (Member 1)
- `src/goals` - goal models (Member 1)
- `src/pet` - pet system (Member 2)
- `src/scientist` - scientist/dialogue (Member 2)
- `src/shop` - shop system (Member 3)
- `src/inventory` - inventory system (Member 3)
- `src/storage` - save/load (Member 3)
- `src/ui` - UI screens (Swing)
- `assets` - game assets
- `tests` - automated tests
- `docs` - documentation (UML, etc.)

## Build & run (PowerShell)
```powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
java -cp out Main
```

Run the source build from the repository root so it can find the shop icons. Progress saves on normal window close and loads on startup from `~/.task-or-trouble/game.json`. If a save is unreadable, the app starts a fresh game and backs up the original before saving.

## Package for Windows

With a Windows JDK 17 or later on your PATH, run:

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\package-windows.ps1
```

Open `TaskOrTrouble.exe` inside the printed release folder. Keep the whole application folder together when copying it to another machine. It includes its Java runtime, game assets, and asset credits.

## Run tests
```powershell
javac -d out -cp out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
javac -d out -cp out (Get-ChildItem tests -Filter *.java | ForEach-Object { $_.FullName })
java -cp out TaskSystemTests
java -Djava.awt.headless=true -cp out Member3Tests
java -cp out SwingPersistenceTests
```

`SwingPersistenceTests` opens and closes the application twice using a temporary save directory. Run it on a desktop with a display.

## Member 3 integration

- Task rewards use `core.Player`. Read the balance through `PlayerApi.getCoins()` and spend through `Shop.purchaseItem(itemId)`.
- Call `GameManager.useItem(itemId)` to apply an item to the game's current pet. For the real pet, construct `GameManager` with the real `PetApi` implementation, player, scientist, and visual system. Pass a fresh-game factory to `LoadManager.loadGame(factory)` to use those same implementations on startup.
- Read active protection with `Inventory.getActiveProtection()`. `GameManager.failTask` consumes it once when it handles a penalty. The helmet halves happiness loss, and Scientist Distraction skips both the loss and the consequence.
- The lab can read `Inventory.getEquippedItems()` by `ACCESSORY`, `FURNITURE`, and `BACKGROUND`. Equipment uses stable catalog IDs that match the icon filenames.
- Audio playback can read `SettingsManager.isMusicEnabled()` and `isSoundEffectsEnabled()` from the settings instance returned by `LoadManager`. The Settings tab and save manager share that instance.
