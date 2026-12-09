# OOP Time Bwaa (Task or Trouble)

Java Swing to-do/pet game where completing tasks keeps your hamster (and the scientist's machine) happy. Miss tasks and the hamster gets punished.

## Tech stack
- **Language:** Java (JDK 17+)
- **UI:** Swing (standard library, no external dependencies)
- **Storage:** local properties save file (savegame.properties, auto-saved)

## Features
- Task system: create/edit/complete/fail tasks with difficulty, due date/time, and optional goal link
- Goals: group tasks into goals and earn a one-time bonus when completed
- Pet system: hamster happiness/mood + interactions (pet/play with cooldowns)
- Consequences/rewards: task failure applies happiness penalty + consequence visuals/SFX; completion gives rewards
- Shop & inventory: buy/equip cosmetic/utility items
- Opening cutscene (plays on app open) with pet naming/start flow
- Pixel-art UI, scientist dialogue, and background music/SFX with settings controls

## Project structure
- src/core - game coordination (GameManager) and shared APIs
- src/tasks - task models/manager (EasyTask, MediumTask, HardTask)
- src/goals - goal model/progress logic
- src/pet - pet, mood, interactions, consequences
- src/inventory / src/shop - inventory and shop systems
- src/storage - save/load (SaveManager)
- src/ui - Swing UI screens/panels, assets/audio helpers, cutscene
- ssets - sprites, lab art, items, fonts, audio, cutscenes
- 	ests - automated test suites
- docs - asset conventions / project docs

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
