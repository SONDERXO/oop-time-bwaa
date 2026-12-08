from .task import Task


class EasyTask(Task):
    @property
    def difficulty(self) -> str:
        return "easy"

    def coin_reward(self) -> int:
        return 10

    def happiness_reward(self) -> int:
        return 5

    def happiness_penalty(self) -> int:
        return 5


class MediumTask(Task):
    @property
    def difficulty(self) -> str:
        return "medium"

    def coin_reward(self) -> int:
        return 25

    def happiness_reward(self) -> int:
        return 10

    def happiness_penalty(self) -> int:
        return 10


class HardTask(Task):
    @property
    def difficulty(self) -> str:
        return "hard"

    def coin_reward(self) -> int:
        return 50

    def happiness_reward(self) -> int:
        return 15

    def happiness_penalty(self) -> int:
        return 15
