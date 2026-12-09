# OOP Time Bwaa

To-do list game with a pet mechanic, reward system, and shop system (Java).

## Tech stack
- Language: Java (JDK 17+)
- GUI: Swing (standard library)
- Storage: local JSON with migration from earlier Swing saves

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

Progress and settings are saved to `~/.task-or-trouble/game.json` when you close the game. Auto-save also saves during play. The first launch can import `savegame.properties` from the working directory if a JSON save does not exist.

## Package for Windows

Use a Windows JDK 17 or later on your PATH.

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\package-windows.ps1
```

Open `TaskOrTrouble.exe` inside the printed release folder. Copy the full application folder to move the game to another Windows computer. The application image includes its Java runtime, game assets, and asset credits.

## Run tests
```powershell
javac -d out -cp out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
javac -d out -cp out tests/TaskSystemTests.java
java -cp out TaskSystemTests
```

Run every suite (from the repository root, so `assets/` resolves):
```powershell
javac -d out -cp out (Get-ChildItem tests -Filter *.java | ForEach-Object { $_.FullName })
foreach ($t in 'TaskSystemTests','PetSystemTests','ConsequenceTests','InteractionTests','HomePanelTests','Member3IntegrationTests') { java -Djava.awt.headless=true -cp out $t }
```

Run `java -cp out SwingPersistenceTests` on a desktop to test closing and reopening the Swing game with a temporary save directory.

## Regenerate pixel art (optional, needs Python 3 + Pillow)
```powershell
py -3 tools/sprites/hamster.py        # hamster moods and blink frames
py -3 tools/sprites/consequences.py   # consequence and reward overlays
py -3 tools/sprites/lab.py            # laboratory art
```
