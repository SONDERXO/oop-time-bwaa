from __future__ import annotations

from typing import List, Optional
import uuid

from ..tasks.task import Task, TaskStatus


class Goal:
    """A larger goal consisting of multiple tasks."""

    def __init__(self, name: str, description: str = "", goal_id: Optional[str] = None) -> None:
        self._goal_id = goal_id or str(uuid.uuid4())
        self.name = name
        self.description = description
        self._task_ids: List[str] = []
        self._bonus_claimed = False

    @property
    def goal_id(self) -> str:
        return self._goal_id

    @property
    def name(self) -> str:
        return self._name

    @name.setter
    def name(self, value: str) -> None:
        if not isinstance(value, str) or not value.strip():
            raise ValueError("Goal name cannot be empty.")
        self._name = value.strip()

    @property
    def description(self) -> str:
        return self._description

    @description.setter
    def description(self, value: str) -> None:
        self._description = value.strip() if isinstance(value, str) else ""

    @property
    def task_ids(self) -> List[str]:
        return list(self._task_ids)

    @property
    def bonus_claimed(self) -> bool:
        return self._bonus_claimed

    def add_task(self, task_id: str) -> None:
        if not task_id:
            raise ValueError("task_id cannot be empty.")
        if task_id not in self._task_ids:
            self._task_ids.append(task_id)

    def remove_task(self, task_id: str) -> None:
        if task_id in self._task_ids:
            self._task_ids.remove(task_id)

    def progress(self, tasks: List[Task]) -> tuple[int, int]:
        """Return (completed_count, total_count) for tasks in this goal."""
        relevant = [t for t in tasks if t.task_id in self._task_ids]
        total = len(relevant)
        completed = sum(1 for t in relevant if t.status == TaskStatus.COMPLETED)
        return completed, total

    def is_complete(self, tasks: List[Task]) -> bool:
        completed, total = self.progress(tasks)
        return total > 0 and completed == total

    def claim_bonus(self) -> bool:
        """Claim goal bonus once. Returns True only the first time."""
        if self._bonus_claimed:
            return False
        self._bonus_claimed = True
        return True

    def to_dict(self) -> dict:
        return {
            "goal_id": self._goal_id,
            "name": self._name,
            "description": self._description,
            "task_ids": list(self._task_ids),
            "bonus_claimed": self._bonus_claimed,
        }
