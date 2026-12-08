from __future__ import annotations

import tkinter as tk
from tkinter import ttk, messagebox
from datetime import datetime
from typing import Optional

from ..tasks import TaskManager, TaskStatus
from ..core.game_manager import GameManager


DATE_FMT = "%Y-%m-%d %H:%M"


def parse_deadline(value: str) -> datetime:
    return datetime.strptime(value.strip(), DATE_FMT)


class TaskManagementView(ttk.Frame):
    """A11: Task management interface (member-1).

    Provides list/filter, create/edit form, delete/complete actions.
    Designed as an embeddable frame so F06 can place it in the main window.
    """

    def __init__(self, master: tk.Misc, gm: GameManager, on_change=None) -> None:
        super().__init__(master, padding=12)
        self.gm = gm
        self.tm: TaskManager = gm.task_manager
        self.on_change = on_change
        self._selected_task_id: Optional[str] = None
        self._build()

    def _build(self) -> None:
        self.columnconfigure(0, weight=1)
        self.rowconfigure(1, weight=1)

        header = ttk.Frame(self)
        header.grid(row=0, column=0, sticky="ew", pady=(0, 8))
        header.columnconfigure(1, weight=1)
        ttk.Label(header, text="Tasks", font=("Segoe UI", 14, "bold")).grid(row=0, column=0, sticky="w")
        self.filter_var = tk.StringVar(value="all")
        filter_box = ttk.Combobox(header, textvariable=self.filter_var, values=["all", "active", "completed", "failed"], state="readonly", width=12)
        filter_box.grid(row=0, column=2, sticky="e")
        filter_box.bind("<<ComboboxSelected>>", lambda _e: self.refresh_list())
        ttk.Label(header, text="Filter:").grid(row=0, column=1, sticky="e", padx=(0, 6))

        # List
        list_frame = ttk.Frame(self)
        list_frame.grid(row=1, column=0, sticky="nsew")
        list_frame.columnconfigure(0, weight=1)
        list_frame.rowconfigure(0, weight=1)

        cols = ("name", "difficulty", "deadline", "status", "reward")
        self.tree = ttk.Treeview(list_frame, columns=cols, show="headings", height=12)
        for c, w in [("name", 220), ("difficulty", 80), ("deadline", 140), ("status", 80), ("reward", 120)]:
            self.tree.heading(c, text=c.title())
            self.tree.column(c, width=w, anchor="w")
        self.tree.grid(row=0, column=0, sticky="nsew")
        sb = ttk.Scrollbar(list_frame, orient="vertical", command=self.tree.yview)
        sb.grid(row=0, column=1, sticky="ns")
        self.tree.configure(yscrollcommand=sb.set)
        self.tree.bind("<<TreeviewSelect>>", self._on_select)

        # Form
        form = ttk.LabelFrame(self, text="Create / Edit Task", padding=10)
        form.grid(row=2, column=0, sticky="ew", pady=(10, 0))
        for i in range(4):
            form.columnconfigure(i, weight=1)

        ttk.Label(form, text="Name").grid(row=0, column=0, sticky="w")
        self.name_var = tk.StringVar()
        ttk.Entry(form, textvariable=self.name_var).grid(row=1, column=0, sticky="ew", padx=(0, 8))

        ttk.Label(form, text="Description").grid(row=0, column=1, sticky="w")
        self.desc_var = tk.StringVar()
        ttk.Entry(form, textvariable=self.desc_var).grid(row=1, column=1, sticky="ew", padx=(0, 8))

        ttk.Label(form, text="Deadline (YYYY-MM-DD HH:MM)").grid(row=0, column=2, sticky="w")
        self.deadline_var = tk.StringVar()
        ttk.Entry(form, textvariable=self.deadline_var).grid(row=1, column=2, sticky="ew", padx=(0, 8))

        ttk.Label(form, text="Difficulty").grid(row=0, column=3, sticky="w")
        self.diff_var = tk.StringVar(value="easy")
        ttk.Combobox(form, textvariable=self.diff_var, values=["easy", "medium", "hard"], state="readonly").grid(row=1, column=3, sticky="ew")

        # Buttons
        actions = ttk.Frame(self)
        actions.grid(row=3, column=0, sticky="ew", pady=(10, 0))
        ttk.Button(actions, text="Create", command=self.create_task).pack(side="left")
        ttk.Button(actions, text="Update Selected", command=self.update_task).pack(side="left", padx=6)
        ttk.Button(actions, text="Delete Selected", command=self.delete_task).pack(side="left")
        ttk.Button(actions, text="Complete Selected", command=self.complete_task).pack(side="left", padx=6)
        ttk.Button(actions, text="Refresh", command=self.refresh_list).pack(side="left")
        ttk.Button(actions, text="Clear Form", command=self.clear_form).pack(side="right")

        self.status_label = ttk.Label(self, text="", foreground="#555")
        self.status_label.grid(row=4, column=0, sticky="w", pady=(8, 0))

        self.refresh_list()

    def _notify(self, msg: str) -> None:
        self.status_label.config(text=msg)
        if self.on_change:
            self.on_change()

    def _on_select(self, _e=None) -> None:
        sel = self.tree.selection()
        if not sel:
            return
        task_id = sel[0]
        task = self.tm.get_task(task_id)
        if not task:
            return
        self._selected_task_id = task_id
        self.name_var.set(task.name)
        self.desc_var.set(task.description)
        self.deadline_var.set(task.deadline.strftime(DATE_FMT) if task.deadline else "")
        self.diff_var.set(task.difficulty)

    def refresh_list(self) -> None:
        # update expirations so statuses are current
        self.tm.check_expirations()
        for item in self.tree.get_children():
            self.tree.delete(item)
        filt = self.filter_var.get()
        tasks = self.tm.list_tasks() if filt == "all" else self.tm.filter_by_status(filt)
        # sort: active first, then by deadline
        def key(t):
            return (0 if t.status == TaskStatus.ACTIVE else 1, t.deadline or datetime.max)
        for t in sorted(tasks, key=key):
            deadline = t.deadline.strftime(DATE_FMT) if t.deadline else "-"
            reward = f"{t.coin_reward()}c / +{t.happiness_reward()}hp"
            self.tree.insert("", "end", iid=t.task_id, values=(t.name, t.difficulty, deadline, t.status, reward))

    def clear_form(self) -> None:
        self._selected_task_id = None
        self.name_var.set("")
        self.desc_var.set("")
        self.deadline_var.set("")
        self.diff_var.set("easy")
        self.tree.selection_remove(self.tree.selection())

    def _read_form(self, require_deadline: bool = True):
        name = self.name_var.get().strip()
        desc = self.desc_var.get().strip()
        diff = self.diff_var.get().strip().lower()
        dl_raw = self.deadline_var.get().strip()
        deadline = None
        if dl_raw:
            try:
                deadline = parse_deadline(dl_raw)
            except ValueError:
                raise ValueError("Deadline must be in YYYY-MM-DD HH:MM format.")
        elif require_deadline:
            raise ValueError("Deadline is required.")
        return name, desc, diff, deadline

    def create_task(self) -> None:
        try:
            name, desc, diff, deadline = self._read_form(require_deadline=True)
            task = self.tm.create_task(diff, name=name, description=desc, deadline=deadline)
            self._notify(f"Created task: {task.name}")
            self.refresh_list()
            self.clear_form()
        except Exception as e:
            messagebox.showerror("Cannot create task", str(e))

    def update_task(self) -> None:
        if not self._selected_task_id:
            messagebox.showinfo("Select a task", "Select a task to update.")
            return
        try:
            name, desc, _diff, deadline = self._read_form(require_deadline=False)
            # Difficulty change not supported by model; recreate not desired. Name/desc/deadline only.
            task = self.tm.get_task(self._selected_task_id)
            if task is None:
                raise ValueError("Selected task no longer exists.")
            if name:
                self.tm.edit_task(task.task_id, name=name, description=desc)
            if deadline is not None:
                # allow reschedule (handles expired reopen)
                if task.status != TaskStatus.COMPLETED:
                    self.tm.reschedule_task(task.task_id, deadline)
                else:
                    raise ValueError("Completed tasks cannot be rescheduled.")
            self._notify(f"Updated task: {task.name}")
            self.refresh_list()
        except Exception as e:
            messagebox.showerror("Cannot update task", str(e))

    def delete_task(self) -> None:
        if not self._selected_task_id:
            messagebox.showinfo("Select a task", "Select a task to delete.")
            return
        task = self.tm.get_task(self._selected_task_id)
        if not task:
            return
        if not messagebox.askyesno("Delete task", f"Delete '{task.name}'?"):
            return
        self.tm.delete_task(task.task_id)
        self._notify(f"Deleted task: {task.name}")
        self.clear_form()
        self.refresh_list()

    def complete_task(self) -> None:
        if not self._selected_task_id:
            messagebox.showinfo("Select a task", "Select a task to complete.")
            return
        res = self.gm.completeTask(self._selected_task_id)
        if res.success:
            self._notify(f"{res.message} (+{res.coins_delta} coins, +{res.happiness_delta} happiness)")
        else:
            messagebox.showwarning("Cannot complete task", res.message)
        self.refresh_list()
