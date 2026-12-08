# OOP Time Bwaa

To-do list game with a pet mechanic, reward system, and shop system.

## Tech stack (proposed for MVP)
- Language: Python 3
- GUI: Tkinter (standard library)
- Save format: JSON (standard library)

This choice satisfies the OOP course requirement (classes/encapsulation/inheritance/polymorphism/abstraction) and runs with no external dependencies.

## Project structure
- `src/core` - shared game coordination (GameManager, placeholders)
- `src/tasks` - task models and task management
- `src/goals` - goal models
- `src/pet` - pet system (Member 2)
- `src/scientist` - scientist/dialogue (Member 2)
- `src/shop` - shop system (Member 3)
- `src/inventory` - inventory system (Member 3)
- `src/storage` - save/load (Member 3)
- `src/ui` - UI screens
- `assets` - game assets
- `tests` - automated tests
- `docs` - documentation (UML, etc.)

## Run
```bash
python -m src.main
```

## Test
```bash
python -m unittest discover -s tests -p "test_*.py"
```
