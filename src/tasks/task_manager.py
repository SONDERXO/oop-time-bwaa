from __future__ import annotations

from datetime import datetime
from typing import Dict, List, Optional

from .task import Task, TaskStatus
from .task_types import EasyTask, MediumTask, HardTask


class TaskManager:
    """Manages task creation, editing, deletion, filtering, and expiration."""

    def __init__(self) -> None:
        self._tasks: Dict[str, Task] = {}

    def _validate_name(self, name: str) -> str:
        if not isinstance(name, str) or not name.strip():
            raise ValueError("Task name cannot be empty.")
        return name.strip()

    def _validate_deadline(self, deadline: Optional[datetime]) -> Optional[datetime]:
        if deadline is None:
            raise ValueError("Deadline is required.")
        if not isinstance(deadline, datetime):
            raise ValueError("Deadline must be a datetime.")
        return deadline

    def _create_task(
        self,
        difficulty: str,
        name: str,
        description: str = "",
        deadline: Optional[datetime] = None,
        goal_id: Optional[str] = None,
    ) -> Task:
        name = self._validate_name(name)
        deadline = self._validate_deadline(deadline)
        diff = (difficulty or "").strip().lower()
        mapping = {
            "easy": EasyTask,
            "medium": MediumTask,
            "hard": HardTask,
        }
        cls = mapping.get(diff)
        if cls is None:
            raise ValueError("Difficulty must be easy, medium, or hard.")
        task = cls(name=name, description=description, deadline=deadline, goal_id=goal_id)
        self._tasks[task.task_id] = task
        return task

    def create_task(
        self,
        difficulty: str,
        name: str,
        description: str = "",
        deadline: Optional[datetime] = None,
        goal_id: Optional[str] = None,
    ) -> Task:
        return self._create_task(difficulty, name, description, deadline, goal_id)

    def get_task(self, task_id: str) -> Optional[Task]:
        return self._tasks.get(task_id)

    def list_tasks(self) -> List[Task]:
        return list(self._tasks.values())

    def edit_task(
        self,
        task_id: str,
        *,
        name: Optional[str] = None,
        description: Optional[str] = None,
        deadline: Optional[datetime] = None,
    ) -> Task:
        task = self._tasks.get(task_id)
        if task is None:
            raise KeyError(f"Task not found: {task_id}")
        if name is not None:
            task.name = name  # setter validates
        if description is not None:
            task.description = description
        if deadline is not None:
            if not isinstance(deadline, datetime):
                raise ValueError("Deadline must be a datetime.")
            task.deadline = deadline
        return task

    def delete_task(self, task_id: str) -> bool:
        if task_id not in self._tasks:
            return False
        del self._tasks[task_id]
        return True

    def reschedule_task(self, task_id: str, new_deadline: datetime) -> Task:
        task = self._tasks.get(task_id)
        if task is None:
            raise KeyError(f"Task not found: {task_id}")
        if task.completed:
            raise ValueError("Completed tasks cannot be rescheduled.")
        if not isinstance(new_deadline, datetime):
            raise ValueError("Deadline must be a datetime.")
        # Allow reopening an expired/failed active task by giving it a new deadline.
        if task.failed or task.is_expired():
            task.reopen(new_deadline=new_deadline)
        else:
            task.deadline = new_deadline
        return task

    # --- Filtering / status (A10) ---
    def filter_by_status(self, status: str) -> List[Task]:
        status = (status or "").strip().lower()
        if status not in {TaskStatus.ACTIVE, TaskStatus.COMPLETED, TaskStatus.FAILED}:
            raise ValueError("Status must be active, completed, or failed.")
        # Refresh expiration so status reflects current time.
        self.check_expirations()
        return [t for t in self._tasks.values() if t.status == status]

    def get_status(self, task_id: str, now: Optional[datetime] = None) -> str:
        task = self._tasks.get(task_id)
        if task is None:
            raise KeyError(f"Task not found: {task_id}")
        # Update expiration-aware status view.
        if task.status == TaskStatus.ACTIVE and task.is_expired(now):
            # Do not mutate here; caller may want explicit check_expirations.
            return TaskStatus.FAILED
        return task.status

    # --- Deadline / expiration (A05) ---
    def check_expirations(self, now: Optional[datetime] = None) -> List[Task]:
        """Mark expired active tasks as failed. Returns tasks that newly expired."""
        now = now or datetime.now()
        newly_failed: List[Task] = []
        for task in self._tasks.values():
            if task.status == TaskStatus.ACTIVE and task.is_expired(now):
                # mark_failed respects once-only / completed guards
                if task.mark_failed():
                    newly_failed.append(task)
        return newly_failed
