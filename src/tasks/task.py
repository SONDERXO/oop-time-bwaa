from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from datetime import datetime
from typing import Optional
import uuid


class TaskStatus:
    ACTIVE = "active"
    COMPLETED = "completed"
    FAILED = "failed"


class Task(ABC):
    """Base class for all tasks."""

    def __init__(
        self,
        name: str,
        description: str = "",
        deadline: Optional[datetime] = None,
        goal_id: Optional[str] = None,
        task_id: Optional[str] = None,
    ) -> None:
        self._task_id = task_id or str(uuid.uuid4())
        self.name = name  # uses setter validation
        self.description = description
        self._deadline = None
        self.deadline = deadline
        self._goal_id = goal_id
        self._completed = False
        self._failed = False
        # Guards to ensure rewards/consequences trigger only once per task.
        self._reward_claimed = False
        self._penalty_applied = False

    @property
    def task_id(self) -> str:
        return self._task_id

    @property
    def name(self) -> str:
        return self._name

    @name.setter
    def name(self, value: str) -> None:
        if not isinstance(value, str) or not value.strip():
            raise ValueError("Task name cannot be empty.")
        self._name = value.strip()

    @property
    def description(self) -> str:
        return self._description

    @description.setter
    def description(self, value: str) -> None:
        self._description = value.strip() if isinstance(value, str) else ""

    @property
    def deadline(self) -> Optional[datetime]:
        return self._deadline

    @deadline.setter
    def deadline(self, value: Optional[datetime]) -> None:
        if value is not None and not isinstance(value, datetime):
            raise ValueError("Deadline must be a datetime or None.")
        self._deadline = value

    @property
    def goal_id(self) -> Optional[str]:
        return self._goal_id

    @goal_id.setter
    def goal_id(self, value: Optional[str]) -> None:
        self._goal_id = value

    @property
    def completed(self) -> bool:
        return self._completed

    @property
    def failed(self) -> bool:
        return self._failed

    @property
    def reward_claimed(self) -> bool:
        return self._reward_claimed

    @property
    def penalty_applied(self) -> bool:
        return self._penalty_applied

    @property
    def status(self) -> str:
        if self._completed:
            return TaskStatus.COMPLETED
        if self._failed:
            return TaskStatus.FAILED
        return TaskStatus.ACTIVE

    @property
    @abstractmethod
    def difficulty(self) -> str:
        """Human-readable difficulty name."""

    @abstractmethod
    def coin_reward(self) -> int:
        """Coins awarded on successful completion."""

    @abstractmethod
    def happiness_reward(self) -> int:
        """Happiness gained on successful completion."""

    @abstractmethod
    def happiness_penalty(self) -> int:
        """Happiness lost on failure (positive magnitude)."""

    def is_expired(self, now: Optional[datetime] = None) -> bool:
        now = now or datetime.now()
        return self._deadline is not None and now > self._deadline and not self._completed

    def mark_completed(self, now: Optional[datetime] = None) -> bool:
        """Mark completed. Returns True if completion was accepted."""
        now = now or datetime.now()
        if self._completed or self._failed:
            return False
        if self._deadline is not None and now > self._deadline:
            # Past deadline: do not award completion; treat as failed state handled elsewhere.
            return False
        self._completed = True
        return True

    def mark_failed(self) -> bool:
        """Mark failed. Returns True if this is the first failure transition."""
        if self._completed or self._failed:
            return False
        self._failed = True
        return True

    def reopen(self, new_deadline: Optional[datetime] = None) -> None:
        """Reopen an active/failed task for rescheduling. Does not reset penalty/reward guards."""
        if self._completed:
            raise ValueError("Completed tasks cannot be reopened.")
        self._failed = False
        self._completed = False
        if new_deadline is not None:
            self.deadline = new_deadline

    def claim_reward(self) -> bool:
        """Mark reward as claimed once. Returns True only the first time."""
        if self._reward_claimed:
            return False
        self._reward_claimed = True
        return True

    def apply_penalty(self) -> bool:
        """Mark penalty as applied once. Returns True only the first time."""
        if self._penalty_applied:
            return False
        self._penalty_applied = True
        return True

    def to_dict(self) -> dict:
        return {
            "task_id": self._task_id,
            "type": self.__class__.__name__,
            "name": self._name,
            "description": self._description,
            "deadline": self._deadline.isoformat() if self._deadline else None,
            "goal_id": self._goal_id,
            "completed": self._completed,
            "failed": self._failed,
            "reward_claimed": self._reward_claimed,
            "penalty_applied": self._penalty_applied,
            "difficulty": self.difficulty,
        }
