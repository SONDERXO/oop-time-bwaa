# Windows release regression report

Tested on Windows with JDK 17. The Windows archive contains the application launcher, Java runtime, game assets, and license notices.

## Course specification, section 15

| Scenario | Verification |
| --- | --- |
| Complete easy, medium, and hard tasks | `TaskSystemTests` verifies each difficulty's coin and happiness rewards and completes tasks of all three difficulties. |
| Miss a deadline and reopen an expired task | `TaskSystemTests` verifies expiration, happiness loss, and that a previous penalty is applied only once. `ConsequenceTests` checks the consequence catalog for all three difficulties. |
| Finish a goal | `TaskSystemTests` verifies that the coin and happiness bonus is awarded once. |
| Purchase affordable and unaffordable items | `Member3IntegrationTests` verifies purchase validation, coin deduction, and inventory changes. |
| Use a consumable and activate protection | `Member3IntegrationTests` verifies both consumables, helmet mitigation, and Scientist Distraction blocking the penalty and consequence. |
| Equip a cosmetic | `Member3IntegrationTests` verifies equipment slots and persistence. `HomePanelTests` checks that equipping and removing the top hat changes what is displayed on Home. |
| Reach maximum and zero happiness | `PetSystemTests` verifies both bounds, the Sulking mood at zero, and recovery through restored happiness. |
| Close and reopen the application | `SwingPersistenceTests` opens the real Swing window twice and verifies the saved pet name and settings. `Member3IntegrationTests` checks restored tasks, goals, coins, happiness, inventory, and equipment. |
| Disable sound effects | `SwingPersistenceTests` checks that the playback setting changes immediately, music and sound effects have independent controls, and both settings persist. `Member3IntegrationTests` reads all seven WAV files. |
| Reschedule an active task | `Member3IntegrationTests` verifies that an updated deadline survives a save and reload. |

`InteractionTests` also covers petting, play, cooldowns, and happiness limits. The integration and desktop tests were repeated against the JAR extracted from the Windows ZIP, with the working directory outside the repository. A separate smoke test launched the extracted `TaskOrTrouble.exe` with its bundled runtime, completed the opening cutscene, closed the window normally, and verified the isolated save.

Classmate usability feedback and listening checks on a release machine remain part of the team's release review. [Usability testing](https://github.com/SONDERXO/task-or-trouble/issues/64) · [Regression and sign-off](https://github.com/SONDERXO/task-or-trouble/issues/65)
