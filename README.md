# OOP Time Bwaa

To-do list game with a pet mechanic, reward system, and shop system (Java).

## Tech stack
- Language: Java (JDK 17+)
- GUI: Swing (standard library)
- Storage (planned): JSON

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

## Run tests
```powershell
javac -d out -cp out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
javac -d out -cp out tests/TaskSystemTests.java
java -cp out TaskSystemTests
```

Run every suite (from the repository root, so `assets/` resolves):
```powershell
javac -d out -cp out (Get-ChildItem tests -Filter *.java | ForEach-Object { $_.FullName })
foreach ($t in 'TaskSystemTests','PetSystemTests','ConsequenceTests','InteractionTests','HomePanelTests') { java -Djava.awt.headless=true -cp out $t }
```

## Regenerate pixel art (optional, needs Python 3 + Pillow)
```powershell
py -3 tools/sprites/hamster.py        # hamster moods and blink frames
py -3 tools/sprites/consequences.py   # consequence and reward overlays
py -3 tools/sprites/lab.py            # laboratory art
```
