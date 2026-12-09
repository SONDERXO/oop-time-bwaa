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
- **Storage:** local auto-save (savegame.properties)

## Build & run (PowerShell)
`powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { .FullName })
java -cp out Main
`

## Run tests
`powershell
javac -d out -cp out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { .FullName })
javac -d out -cp out tests/TaskSystemTests.java tests/ConsequenceTests.java tests/PetSystemTests.java tests/InteractionTests.java tests/HomePanelTests.java
java -cp out TaskSystemTests
java -cp out ConsequenceTests
java -cp out PetSystemTests
java -cp out InteractionTests
java -cp out HomePanelTests
`

## Notes
- The app auto-saves to savegame.properties in the project root.
- Audio uses Java Sound (javax.sound.sampled) and bundled WAV assets.
- See ASSET_CREDITS.md and docs/ASSET_CONVENTIONS.md for asset/license/naming info.
