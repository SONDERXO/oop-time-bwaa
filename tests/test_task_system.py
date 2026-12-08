import unittest
from datetime import datetime, timedelta

from src.tasks import EasyTask, MediumTask, HardTask, TaskManager, TaskStatus
from src.goals import Goal
from src.core.game_manager import GameManager, PlaceholderPlayer, PlaceholderPet


class TestTaskTypes(unittest.TestCase):
    def test_easy_values(self):
        t = EasyTask(name="Easy", deadline=datetime.now() + timedelta(days=1))
        self.assertEqual(t.difficulty, "easy")
        self.assertEqual(t.coin_reward(), 10)
        self.assertEqual(t.happiness_reward(), 5)
        self.assertEqual(t.happiness_penalty(), 5)

    def test_medium_values(self):
        t = MediumTask(name="Med", deadline=datetime.now() + timedelta(days=1))
        self.assertEqual(t.difficulty, "medium")
        self.assertEqual(t.coin_reward(), 25)
        self.assertEqual(t.happiness_reward(), 10)
        self.assertEqual(t.happiness_penalty(), 10)

    def test_hard_values(self):
        t = HardTask(name="Hard", deadline=datetime.now() + timedelta(days=1))
        self.assertEqual(t.difficulty, "hard")
        self.assertEqual(t.coin_reward(), 50)
        self.assertEqual(t.happiness_reward(), 15)
        self.assertEqual(t.happiness_penalty(), 15)


class TestTaskManager(unittest.TestCase):
    def setUp(self):
        self.tm = TaskManager()
        self.future = datetime.now() + timedelta(days=1)

    def test_create_edit_delete(self):
        t = self.tm.create_task("easy", "Task 1", "desc", self.future)
        self.assertEqual(t.name, "Task 1")
        self.assertIs(self.tm.get_task(t.task_id), t)

        self.tm.edit_task(t.task_id, name="Renamed", description="new")
        self.assertEqual(t.name, "Renamed")
        self.assertEqual(t.description, "new")

        self.assertTrue(self.tm.delete_task(t.task_id))
        self.assertIsNone(self.tm.get_task(t.task_id))

    def test_reject_invalid_input(self):
        with self.assertRaises(ValueError):
            self.tm.create_task("easy", "", "d", self.future)
        with self.assertRaises(ValueError):
            self.tm.create_task("easy", "Name", "d", None)
        with self.assertRaises(ValueError):
            self.tm.create_task("impossible", "Name", "d", self.future)

    def test_reschedule_active_task(self):
        t = self.tm.create_task("medium", "Task", deadline=self.future)
        new_deadline = self.future + timedelta(days=2)
        self.tm.reschedule_task(t.task_id, new_deadline)
        self.assertEqual(t.deadline, new_deadline)


class TestExpirationAndStatus(unittest.TestCase):
    def test_expired_task_marked_failed(self):
        tm = TaskManager()
        past = datetime.now() - timedelta(hours=1)
        t = EasyTask(name="Old", deadline=past)  # direct to allow past deadline
        tm._tasks[t.task_id] = t  # inject
        newly = tm.check_expirations()
        self.assertEqual(len(newly), 1)
        self.assertEqual(t.status, TaskStatus.FAILED)

    def test_filter_by_status(self):
        tm = TaskManager()
        future = datetime.now() + timedelta(days=1)
        past = datetime.now() - timedelta(hours=1)
        active = tm.create_task("easy", "A", deadline=future)
        done = tm.create_task("easy", "B", deadline=future)
        done.mark_completed()
        expired = EasyTask(name="C", deadline=past)
        tm._tasks[expired.task_id] = expired

        self.assertEqual([t.task_id for t in tm.filter_by_status("active")], [active.task_id])
        self.assertEqual([t.task_id for t in tm.filter_by_status("completed")], [done.task_id])
        failed = tm.filter_by_status("failed")
        self.assertEqual([t.task_id for t in failed], [expired.task_id])


class TestGameManagerWorkflow(unittest.TestCase):
    def setUp(self):
        self.tm = TaskManager()
        self.player = PlaceholderPlayer()
        self.pet = PlaceholderPet()
        self.gm = GameManager(task_manager=self.tm, player=self.player, pet=self.pet)
        self.future = datetime.now() + timedelta(days=1)
        self.past = datetime.now() - timedelta(hours=1)

    def test_complete_easy_medium_hard(self):
        e = self.tm.create_task("easy", "e", deadline=self.future)
        m = self.tm.create_task("medium", "m", deadline=self.future)
        h = self.tm.create_task("hard", "h", deadline=self.future)

        r1 = self.gm.completeTask(e.task_id)
        r2 = self.gm.completeTask(m.task_id)
        r3 = self.gm.completeTask(h.task_id)
        self.assertTrue(r1.success and r2.success and r3.success)
        self.assertEqual(self.player.coins, 10 + 25 + 50)
        self.assertEqual(self.pet.happiness, 100)  # 100 cap
        # verify individual deltas
        self.assertEqual(r1.coins_delta, 10)
        self.assertEqual(r2.coins_delta, 25)
        self.assertEqual(r3.coins_delta, 50)

    def test_fail_task_applies_penalty_once(self):
        t = EasyTask(name="late", deadline=self.past)
        self.tm._tasks[t.task_id] = t
        # trigger failure
        r = self.gm.failTask(t.task_id)
        self.assertTrue(r.success)
        self.assertEqual(self.pet.happiness, 95)
        # second time no penalty
        r2 = self.gm.failTask(t.task_id)
        self.assertTrue(r2.success)
        self.assertEqual(self.pet.happiness, 95)
        self.assertIn("no repeated penalty", r2.message.lower())

    def test_reopen_expired_task_no_repeated_penalty(self):
        t = EasyTask(name="late", deadline=self.past)
        self.tm._tasks[t.task_id] = t
        self.gm.failTask(t.task_id)
        self.assertEqual(self.pet.happiness, 95)
        # reopen / reschedule
        self.tm.reschedule_task(t.task_id, self.future)
        self.assertEqual(t.status, TaskStatus.ACTIVE)
        # expire again
        t.deadline = self.past
        self.gm.failTask(t.task_id)
        # penalty must NOT apply again
        self.assertEqual(self.pet.happiness, 95)

    def test_complete_after_deadline_no_reward(self):
        t = HardTask(name="late", deadline=self.past)
        self.tm._tasks[t.task_id] = t
        r = self.gm.completeTask(t.task_id)
        self.assertFalse(r.success)
        self.assertEqual(self.player.coins, 0)
        self.assertEqual(self.pet.happiness, 100)
        self.assertEqual(t.status, TaskStatus.FAILED)  # expired -> marked failed by check

    def test_goal_completion_bonus_once(self):
        # PDF example: 10+25+25+50+25 = 135 from tasks, +50 bonus = 185
        goal = Goal(name="Prepare for OOP Final Examination")
        self.gm.add_goal(goal)
        tasks = [
            self.tm.create_task("easy", "Review classes and objects", deadline=self.future, goal_id=goal.goal_id),
            self.tm.create_task("medium", "Study inheritance", deadline=self.future, goal_id=goal.goal_id),
            self.tm.create_task("medium", "Practice polymorphism", deadline=self.future, goal_id=goal.goal_id),
            self.tm.create_task("hard", "Create a practice program", deadline=self.future, goal_id=goal.goal_id),
            self.tm.create_task("medium", "Complete a mock examination", deadline=self.future, goal_id=goal.goal_id),
        ]
        for t in tasks:
            goal.add_task(t.task_id)

        total = 0
        for t in tasks:
            res = self.gm.completeTask(t.task_id)
            self.assertTrue(res.success)
            total += res.coins_delta
        self.assertEqual(total, 185)
        self.assertEqual(self.player.coins, 185)
        # happiness: 5+10+10+15+10 + 20 bonus = 70, so 100+70 capped to 100
        self.assertEqual(self.pet.happiness, 100)

        # bonus only once - simulate by checking goal flag and trying to claim again
        self.assertTrue(goal.bonus_claimed)
        self.assertFalse(goal.claim_bonus())

    def test_goal_bonus_happiness_value(self):
        # use pet starting lower so we can observe +20
        self.pet.happiness = 0
        goal = Goal(name="G")
        self.gm.add_goal(goal)
        t = self.tm.create_task("easy", "only", deadline=self.future, goal_id=goal.goal_id)
        goal.add_task(t.task_id)
        res = self.gm.completeTask(t.task_id)
        self.assertTrue(res.success)
        # +5 task +20 goal bonus
        self.assertEqual(self.pet.happiness, 25)
        self.assertEqual(res.happiness_delta, 25)


if __name__ == "__main__":
    unittest.main()
