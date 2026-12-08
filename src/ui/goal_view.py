from __future__ import annotations

import tkinter as tk
from tkinter import ttk, messagebox

from ..core.game_manager import GameManager
from ..goals.goal import Goal
from ..tasks import TaskStatus


class GoalManagementView(ttk.Frame):
    """A12: Goal management interface (member-1)."""

    def __init__(self, master: tk.Misc, gm: GameManager, on_change=None) -> None:
        super().__init__(master, padding=12)
        self.gm = gm
        self.tm = gm.task_manager
        self.on_change = on_change
        self._selected_goal_id: str | None = None
        self._build()

    def _build(self) -> None:
        self.columnconfigure(0, weight=1)
        self.columnconfigure(1, weight=1)
        self.rowconfigure(1, weight=1)

        ttk.Label(self, text="Goals", font=("Segoe UI", 14, "bold")).grid(row=0, column=0, sticky="w", pady=(0, 8))

        # Goals list
        left = ttk.Frame(self)
        left.grid(row=1, column=0, sticky="nsew", padx=(0, 8))
        left.rowconfigure(0, weight=1)
        left.columnconfigure(0, weight=1)
        cols = ("name", "progress", "bonus")
        self.goal_tree = ttk.Treeview(left, columns=cols, show="headings", height=12)
        for c, w in [("name", 220), ("progress", 120), ("bonus", 140)]:
            self.goal_tree.heading(c, text=c.title())
            self.goal_tree.column(c, width=w, anchor="w")
        self.goal_tree.grid(row=0, column=0, sticky="nsew")
        sb = ttk.Scrollbar(left, orient="vertical", command=self.goal_tree.yview)
        sb.grid(row=0, column=1, sticky="ns")
        self.goal_tree.configure(yscrollcommand=sb.set)
        self.goal_tree.bind("<<TreeviewSelect>>", self._on_select_goal)

        # Detail / actions
        right = ttk.LabelFrame(self, text="Goal Details", padding=10)
        right.grid(row=1, column=1, sticky="nsew")
        right.columnconfigure(0, weight=1)

        form = ttk.Frame(right)
        form.grid(row=0, column=0, sticky="ew")
        form.columnconfigure(1, weight=1)
        ttk.Label(form, text="Name").grid(row=0, column=0, sticky="w")
        self.name_var = tk.StringVar()
        ttk.Entry(form, textvariable=self.name_var).grid(row=0, column=1, sticky="ew", padx=(6, 0))
        ttk.Label(form, text="Description").grid(row=1, column=0, sticky="w", pady=(6, 0))
        self.desc_var = tk.StringVar()
        ttk.Entry(form, textvariable=self.desc_var).grid(row=1, column=1, sticky="ew", padx=(6, 0), pady=(6, 0))

        btns = ttk.Frame(right)
        btns.grid(row=1, column=0, sticky="ew", pady=8)
        ttk.Button(btns, text="Create Goal", command=self.create_goal).pack(side="left")
        ttk.Button(btns, text="Delete Selected", command=self.delete_goal).pack(side="left", padx=6)

        ttk.Label(right, text="Progress").grid(row=2, column=0, sticky="w")
        self.progress_var = tk.DoubleVar(value=0.0)
        self.progress_bar = ttk.Progressbar(right, maximum=100, variable=self.progress_var)
        self.progress_bar.grid(row=3, column=0, sticky="ew", pady=(4, 4))
        self.progress_label = ttk.Label(right, text="No goal selected")
        self.progress_label.grid(row=4, column=0, sticky="w")

        self.bonus_label = ttk.Label(right, text="Bonus on goal completion: +50 coins, +20 happiness (once)")
        self.bonus_label.grid(row=5, column=0, sticky="w", pady=(6, 10))

        ttk.Label(right, text="Attach existing task to selected goal").grid(row=6, column=0, sticky="w")
        attach = ttk.Frame(right)
        attach.grid(row=7, column=0, sticky="ew", pady=(4, 0))
        attach.columnconfigure(0, weight=1)
        self.task_var = tk.StringVar()
        self.task_combo = ttk.Combobox(attach, textvariable=self.task_var, state="readonly")
        self.task_combo.grid(row=0, column=0, sticky="ew")
        ttk.Button(attach, text="Attach Task", command=self.attach_task).grid(row=0, column=1, padx=(6, 0))

        ttk.Label(right, text="Tasks in selected goal:").grid(row=8, column=0, sticky="w", pady=(10, 0))
        self.goal_tasks_list = tk.Listbox(right, height=8)
        self.goal_tasks_list.grid(row=9, column=0, sticky="nsew")

        self.status_label = ttk.Label(self, text="", foreground="#555")
        self.status_label.grid(row=2, column=0, columnspan=2, sticky="w", pady=(8, 0))

        self.refresh()

    def _notify(self, msg: str) -> None:
        self.status_label.config(text=msg)
        if self.on_change:
            self.on_change()

    def refresh(self) -> None:
        # goals list
        for item in self.goal_tree.get_children():
            self.goal_tree.delete(item)
        all_tasks = self.tm.list_tasks()
        for g in self.gm.list_goals():
            done, total = g.progress(all_tasks)
            pct = int((done / total) * 100) if total else 0
            bonus = "Claimed" if g.bonus_claimed else "Available (+50c/+20hp)"
            self.goal_tree.insert("", "end", iid=g.goal_id, values=(g.name, f"{done}/{total} ({pct}%)", bonus))
        # task combo (only unassigned or all active tasks)
        self._refresh_task_combo()
        self._refresh_selected_detail()

    def _refresh_task_combo(self) -> None:
        tasks = [t for t in self.tm.list_tasks() if t.status != TaskStatus.COMPLETED]
        self._task_combo_items = {f"{t.name} [{t.difficulty}] ({t.task_id[:8]})": t.task_id for t in tasks}
        self.task_combo["values"] = list(self._task_combo_items.keys())
        if self._task_combo_items:
            self.task_combo.current(0)
        else:
            self.task_var.set("")

    def _on_select_goal(self, _e=None) -> None:
        sel = self.goal_tree.selection()
        if not sel:
            return
        self._selected_goal_id = sel[0]
        self._refresh_selected_detail()

    def _refresh_selected_detail(self) -> None:
        self.goal_tasks_list.delete(0, "end")
        goal = self.gm.get_goal(self._selected_goal_id) if self._selected_goal_id else None
        if not goal:
            self.progress_var.set(0)
            self.progress_label.config(text="No goal selected")
            return
        all_tasks = self.tm.list_tasks()
        done, total = goal.progress(all_tasks)
        pct = (done / total) * 100 if total else 0
        self.progress_var.set(pct)
        self.progress_label.config(text=f"{done}/{total} tasks completed ({int(pct)}%)")
        for t in all_tasks:
            if t.task_id in goal.task_ids:
                self.goal_tasks_list.insert("end", f"[{t.status}] {t.name} ({t.difficulty})")

    def create_goal(self) -> None:
        name = self.name_var.get().strip()
        desc = self.desc_var.get().strip()
        try:
            goal = Goal(name=name, description=desc)
            self.gm.add_goal(goal)
            self.name_var.set("")
            self.desc_var.set("")
            self._notify(f"Created goal: {goal.name}")
            self.refresh()
        except Exception as e:
            messagebox.showerror("Cannot create goal", str(e))

    def delete_goal(self) -> None:
        if not self._selected_goal_id:
            messagebox.showinfo("Select a goal", "Select a goal to delete.")
            return
        goal = self.gm.get_goal(self._selected_goal_id)
        if not goal:
            return
        if not messagebox.askyesno("Delete goal", f"Delete '{goal.name}'? (Tasks remain)"):
            return
        # detach goal from tasks
        for t in self.tm.list_tasks():
            if t.goal_id == goal.goal_id:
                t.goal_id = None
        del self.gm._goals[goal.goal_id]
        self._selected_goal_id = None
        self._notify(f"Deleted goal: {goal.name}")
        self.refresh()

    def attach_task(self) -> None:
        goal = self.gm.get_goal(self._selected_goal_id) if self._selected_goal_id else None
        if not goal:
            messagebox.showinfo("Select a goal", "Select a goal first.")
            return
        label = self.task_var.get()
        task_id = self._task_combo_items.get(label)
        if not task_id:
            messagebox.showinfo("No task", "Create a task first (Tasks tab).")
            return
        task = self.tm.get_task(task_id)
        if not task:
            messagebox.showerror("Missing task", "Task not found.")
            return
        goal.add_task(task_id)
        task.goal_id = goal.goal_id
        self._notify(f"Attached '{task.name}' to '{goal.name}'")
        self.refresh()
