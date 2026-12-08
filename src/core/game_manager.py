from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Optional

from ..goals.goal import Goal
from ..tasks.task import Task, TaskStatus
from ..tasks.task_manager import TaskManager


# Placeholder interfaces for Members 2 and 3 until real classes exist.
class PlaceholderPlayer:
    def __init__(self) -> None:
        self.coins = 0

    def addCoins(self, amount: int) -> None:
        self.coins += max(0, int(amount))

    def deductCoins(self, amount: int) -> bool:
        amount = max(0, int(amount))
        if self.coins < amount:
            return False
        self.coins -= amount
        return True


class PlaceholderPet:
    def __init__(self) -> None:
        self.happiness = 100

    def restoreHappiness(self, amount: int) -> None:
        self.happiness = min(100, self.happiness + max(0, int(amount)))

    def applyPenalty(self, amount: int) -> None:
        self.happiness = max(0, self.happiness - max(0, int(amount)))


class PlaceholderInventory:
    def has_active_protective_item(self) -> bool:
        return False

    def consume_protective_item(self) -> Optional[str]:
        return None

    def mitigation_for_next_penalty(self) -> float:
        """Return fraction of penalty to apply (1.0 = full, 0.5 = half, 0.0 = none)."""
        return 1.0


class PlaceholderScientist:
    def on_task_completed(self, task: Task) -> str:
        return f"Excellent. {task.name} is done."

    def on_task_failed(self, task: Task) -> str:
        return f"Disappointing. {task.name} was not finished."


class PlaceholderVisualSystem:
    def play_reward_animation(self, task: Task) -> None:
        return None

    def play_consequence(self, difficulty: str) -> None:
        return None


@dataclass
class ActionResult:
    success: bool
    message: str
    coins_delta: int = 0
    happiness_delta: int = 0
    triggered_consequence: bool = False


class GameManager:
    """Coordinates task completion/failure workflows (PDF 3.1 / 3.2)."""

    GOAL_BONUS_COINS = 50
    GOAL_BONUS_HAPPINESS = 20

    def __init__(
        self,
        task_manager: Optional[TaskManager] = None,
        player: Optional[object] = None,
        pet: Optional[object] = None,
        scientist: Optional[object] = None,
        inventory: Optional[object] = None,
        visual_system: Optional[object] = None,
    ) -> None:
        self.task_manager = task_manager or TaskManager()
        self.player = player or PlaceholderPlayer()
        self.pet = pet or PlaceholderPet()
        self.scientist = scientist or PlaceholderScientist()
        self.inventory = inventory or PlaceholderInventory()
        self.visual_system = visual_system or PlaceholderVisualSystem()
        self._goals: dict[str, Goal] = {}

    # Goal helpers (A08 support)
    def add_goal(self, goal: Goal) -> None:
        self._goals[goal.goal_id] = goal

    def get_goal(self, goal_id: str) -> Optional[Goal]:
        return self._goals.get(goal_id)

    def list_goals(self):
        return list(self._goals.values())

    def completeTask(self, task_id: str, now: Optional[datetime] = None) -> ActionResult:
        """Workflow 3.1: verify -> reward -> update pet -> visual -> (save handled elsewhere)."""
        now = now or datetime.now()
        task = self.task_manager.get_task(task_id)
        if task is None:
            return ActionResult(False, "Task not found.")

        # Expire first if needed.
        self.task_manager.check_expirations(now)

        if task.status == TaskStatus.COMPLETED:
            return ActionResult(False, "Task already completed.")
        if task.status == TaskStatus.FAILED or task.is_expired(now):
            return ActionResult(False, "Task is expired/failed and cannot award completion.")
        if not task.mark_completed(now):
            return ActionResult(False, "Task could not be completed.")

        coins = 0
        happiness = 0
        # Rewards trigger only once per task.
        if task.claim_reward():
            coins = task.coin_reward()
            happiness = task.happiness_reward()
            if hasattr(self.player, "addCoins"):
                self.player.addCoins(coins)
            if hasattr(self.pet, "restoreHappiness"):
                self.pet.restoreHappiness(happiness)

        if hasattr(self.scientist, "on_task_completed"):
            self.scientist.on_task_completed(task)
        if hasattr(self.visual_system, "play_reward_animation"):
            self.visual_system.play_reward_animation(task)

        # Goal completion bonus (A08) - awarded once per goal.
        bonus_msg = ""
        if task.goal_id:
            goal = self._goals.get(task.goal_id)
            if goal is not None:
                goal_tasks = [t for t in self.task_manager.list_tasks() if t.goal_id == goal.goal_id]
                if goal.is_complete(goal_tasks) and goal.claim_bonus():
                    if hasattr(self.player, "addCoins"):
                        self.player.addCoins(self.GOAL_BONUS_COINS)
                    if hasattr(self.pet, "restoreHappiness"):
                        self.pet.restoreHappiness(self.GOAL_BONUS_HAPPINESS)
                    coins += self.GOAL_BONUS_COINS
                    happiness += self.GOAL_BONUS_HAPPINESS
                    bonus_msg = " Goal bonus awarded."

        return ActionResult(
            True,
            f"Task completed.{bonus_msg}",
            coins_delta=coins,
            happiness_delta=happiness,
            triggered_consequence=False,
        )

    def failTask(self, task_id: str, now: Optional[datetime] = None) -> ActionResult:
        """Workflow 3.2: detect expiry -> consequence -> penalty -> visual -> (save elsewhere)."""
        now = now or datetime.now()
        task = self.task_manager.get_task(task_id)
        if task is None:
            return ActionResult(False, "Task not found.")

        if task.status == TaskStatus.COMPLETED:
            return ActionResult(False, "Completed task cannot fail.")
        if task.status != TaskStatus.FAILED:
            # Only fail if expired or explicitly failed.
            if task.is_expired(now):
                task.mark_failed()
            else:
                return ActionResult(False, "Task is not expired; cannot fail an active task before deadline.")

        # Consequence/penalty triggers only once per task.
        happiness_delta = 0
        triggered = False
        if task.apply_penalty():
            triggered = True
            penalty = task.happiness_penalty()
            # Protective item check (placeholder for C08). If inventory provides mitigation, use it.
            mitigation = 1.0
            if hasattr(self.inventory, "mitigation_for_next_penalty"):
                try:
                    mitigation = float(self.inventory.mitigation_for_next_penalty())
                except Exception:
                    mitigation = 1.0
            applied = int(round(penalty * mitigation))
            if hasattr(self.pet, "applyPenalty"):
                self.pet.applyPenalty(applied)
            happiness_delta = -applied

        if hasattr(self.scientist, "on_task_failed"):
            self.scientist.on_task_failed(task)
        if triggered and hasattr(self.visual_system, "play_consequence"):
            # Member 2 names this playConsequence in shared methods; support both.
            self.visual_system.play_consequence(task.difficulty)
        if triggered and hasattr(self.visual_system, "playConsequence"):
            self.visual_system.playConsequence(task.difficulty)

        return ActionResult(
            True,
            "Task failed." if triggered else "Task already failed; no repeated penalty.",
            coins_delta=0,
            happiness_delta=happiness_delta,
            triggered_consequence=triggered,
        )

    # Convenience aliases matching PDF shared method names.
    def complete_task(self, task_id: str, now: Optional[datetime] = None) -> ActionResult:
        return self.completeTask(task_id, now=now)

    def fail_task(self, task_id: str, now: Optional[datetime] = None) -> ActionResult:
        return self.failTask(task_id, now=now)
