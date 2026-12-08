from __future__ import annotations

import tkinter as tk
from tkinter import ttk

from .core.game_manager import GameManager
from .ui.task_view import TaskManagementView
from .ui.goal_view import GoalManagementView


def main() -> None:
    root = tk.Tk()
    root.title("OOP Time Bwaa")
    root.geometry("1000x700")

    gm = GameManager()

    def refresh_status() -> None:
        coins = getattr(gm.player, "coins", "-")
        happiness = getattr(gm.pet, "happiness", "-")
        status_var.set(f"Coins: {coins}   |   Pet Happiness: {happiness}/100")

    status_var = tk.StringVar(value="")
    top = ttk.Frame(root, padding=(12, 10, 12, 0))
    top.pack(fill="x")
    ttk.Label(top, text="OOP Time Bwaa", font=("Segoe UI", 16, "bold")).pack(side="left")
    ttk.Label(top, textvariable=status_var).pack(side="right")

    notebook = ttk.Notebook(root)
    notebook.pack(fill="both", expand=True, padx=12, pady=12)

    task_view = TaskManagementView(notebook, gm=gm, on_change=refresh_status)
    goal_view = GoalManagementView(notebook, gm=gm, on_change=refresh_status)
    notebook.add(task_view, text="Tasks")
    notebook.add(goal_view, text="Goals")

    def on_tab_changed(_e=None):
        # keep views in sync (goals may reference tasks)
        goal_view.refresh()
        refresh_status()

    notebook.bind("<<NotebookTabChanged>>", on_tab_changed)
    refresh_status()

    # Periodic expiration check (A05 hook)
    def tick():
        newly_failed = gm.task_manager.check_expirations()
        if newly_failed:
            # apply failure workflow for newly expired tasks
            for t in newly_failed:
                gm.failTask(t.task_id)
            task_view.refresh_list()
            goal_view.refresh()
            refresh_status()
        root.after(30000, tick)

    root.after(30000, tick)
    root.mainloop()


if __name__ == "__main__":
    main()
