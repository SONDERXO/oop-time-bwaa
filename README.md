# Task or Trouble

A Java Swing pixel-art productivity game where finishing tasks keeps your hamster happy and powers the scientist's lab. Miss deadlines and your hamster gets punished.

## Screenshots

### Home
![Home screen](docs/screenshots/home.png)

### Opening Cutscene
![Cutscene](docs/screenshots/cutscene.png)

### Tasks
![Tasks screen](docs/screenshots/tasks.png)

### Goals
![Goals screen](docs/screenshots/goals.png)

### Shop
![Shop screen](docs/screenshots/shop.png)

## Features
- **Task system:** create tasks with difficulty, due date/time, and optional goal link
- **Goals:** group tasks and earn a one-time bonus when all linked tasks are complete
- **Pet system:** hamster happiness/mood, pet/play interactions with cooldowns
- **Consequences & rewards:** missed tasks apply happiness penalties with visual/SFX feedback; completed tasks reward coins/happiness
- **Shop & inventory:** buy and equip cosmetic/utility items
- **Opening cutscene:** plays on app open with pet naming/start flow
- **Pixel-art UI:** Press Start 2P font, chiptune-style music/SFX, settings controls

## Tech stack
- **Language:** Java (JDK 17+)
- **UI:** Swing (standard library, no external dependencies)
- **Storage:** local JSON with migration from earlier Swing saves
- **Audio:** Java Sound and bundled WAV assets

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

Open `TaskOrTrouble.exe` inside the printed release folder. To move the build to another Windows computer, copy `TaskOrTrouble-Windows.zip`, extract it, and open `TaskOrTrouble.exe` from the extracted folder. The archive includes the Java runtime, game assets, and license notices.

## Run tests
Run every suite (from the repository root, so `assets/` resolves):
```powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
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

See the [asset credits](ASSET_CREDITS.md) and [asset conventions](docs/ASSET_CONVENTIONS.md) for license and naming details.
