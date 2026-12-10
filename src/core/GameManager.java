package core;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import goals.Goal;
import inventory.Inventory;
import inventory.Item;
import pet.Pet;
import shop.Shop;
import tasks.Task;
import tasks.TaskManager;
import tasks.TaskStatus;

public class GameManager {
    public static final int GOAL_BONUS_COINS = 50;
    public static final int GOAL_BONUS_HAPPINESS = 20;
    public static final Duration NAP_COOLDOWN = Duration.ofMinutes(15);

    private final TaskManager taskManager;
    private final PlayerApi player;
    private final PetApi pet;
    private final ScientistApi scientist;
    private final InventoryApi inventory;
    private final VisualSystemApi visualSystem;
    private final Map<String, Goal> goals = new LinkedHashMap<String, Goal>();
    private Instant lastNapAt;

    public GameManager() {
        this(new TaskManager(), new PlaceholderPlayer(), new PlaceholderPet(), new PlaceholderScientist(), new PlaceholderInventory(), new PlaceholderVisualSystem());
    }

    public GameManager(TaskManager taskManager, PlayerApi player, PetApi pet, ScientistApi scientist, InventoryApi inventory, VisualSystemApi visualSystem) {
        this.taskManager = taskManager;
        this.player = player;
        this.pet = pet;
        this.scientist = scientist;
        this.inventory = inventory;
        this.visualSystem = visualSystem;
    }

    public TaskManager getTaskManager() { return taskManager; }
    public PlayerApi getPlayer() { return player; }
    public PetApi getPet() { return pet; }
    public ScientistApi getScientist() { return scientist; }
    public InventoryApi getInventory() { return inventory; }

    public ActionResult useItem(String itemId) {
        Item item = Shop.findItem(itemId);
        if (item == null) return ActionResult.fail("Item not found.");
        if (!(inventory instanceof Inventory owned)) return ActionResult.fail("Inventory not available.");
        return item.apply(owned, pet);
    }

    public int getNapHappiness() {
        if (!(inventory instanceof Inventory owned)) return 0;
        if (owned.isEquipped(Shop.SLEEPING_POD_ID)) return 8;
        return owned.isEquipped(Shop.PET_BED_ID) ? 5 : 0;
    }

    public Instant getLastNapAt() { return lastNapAt; }
    public void restoreLastNapAt(Instant time) { lastNapAt = time; }

    public Duration napCooldownRemaining(Instant now) {
        if (lastNapAt == null) return Duration.ZERO;
        Duration remaining = NAP_COOLDOWN.minus(Duration.between(lastNapAt, now));
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }

    public ActionResult nap(Instant now) {
        Objects.requireNonNull(now);
        int reward = getNapHappiness();
        if (reward == 0) return ActionResult.fail("Place the Pet Bed or Sleeping Pod before napping.");
        if (!napCooldownRemaining(now).isZero()) return ActionResult.fail("The nap is still on cooldown.");
        int before = pet.getHappiness();
        if (before >= Pet.MAX_HAPPINESS) return ActionResult.fail("The pet is already at full happiness.");

        pet.restoreHappiness(reward);
        lastNapAt = now;
        return new ActionResult(true, "The pet took a nap.", 0, pet.getHappiness() - before, false);
    }

    public void addGoal(Goal goal) { goals.put(goal.getGoalId(), goal); }
    public Goal getGoal(String goalId) { return goals.get(goalId); }
    public List<Goal> listGoals() { return new ArrayList<Goal>(goals.values()); }
    public void removeGoal(String goalId) { goals.remove(goalId); }
    public void clearGoals() { goals.clear(); }

    /** Marks expired tasks as failed and applies their penalties/consequences once. */
    public List<Task> processExpirations(LocalDateTime now) {
        if (now == null) now = LocalDateTime.now();
        List<Task> newlyFailed = taskManager.checkExpirations(now);
        for (Task t : newlyFailed) {
            failTask(t.getTaskId(), now);
        }
        // Also catch any tasks that were marked failed elsewhere but never penalized.
        for (Task t : taskManager.listTasks()) {
            if (t.getStatus() == TaskStatus.FAILED && !t.isPenaltyApplied()) {
                failTask(t.getTaskId(), now);
                if (!newlyFailed.contains(t)) newlyFailed.add(t);
            }
        }
        return newlyFailed;
    }

    public ActionResult completeTask(String taskId) { return completeTask(taskId, LocalDateTime.now()); }

    public ActionResult completeTask(String taskId, LocalDateTime now) {
        if (now == null) now = LocalDateTime.now();
        Task task = taskManager.getTask(taskId);
        if (task == null) return ActionResult.fail("Task not found.");

        taskManager.checkExpirations(now);
        if (task.getStatus() == TaskStatus.COMPLETED) return ActionResult.fail("Task already completed.");
        if (task.getStatus() == TaskStatus.FAILED || task.isExpired(now)) return ActionResult.fail("Task is expired/failed and cannot award completion.");
        if (!task.markCompleted(now)) return ActionResult.fail("Task could not be completed.");

        int coins = 0;
        int happiness = 0;
        if (task.claimReward()) {
            coins = task.coinReward();
            happiness = task.happinessReward();
            player.addCoins(coins);
            pet.restoreHappiness(happiness);
        }

        scientist.onTaskCompleted(task);
        visualSystem.playRewardAnimation(task);

        String bonusMsg = "";
        if (task.getGoalId() != null) {
            Goal goal = goals.get(task.getGoalId());
            if (goal != null) {
                List<Task> goalTasks = new ArrayList<Task>();
                for (Task t : taskManager.listTasks()) {
                    if (goal.getGoalId().equals(t.getGoalId())) goalTasks.add(t);
                }
                if (goal.isComplete(goalTasks) && goal.claimBonus()) {
                    player.addCoins(GOAL_BONUS_COINS);
                    pet.restoreHappiness(GOAL_BONUS_HAPPINESS);
                    coins += GOAL_BONUS_COINS;
                    happiness += GOAL_BONUS_HAPPINESS;
                    scientist.onGoalCompleted(goal);
                    bonusMsg = " Goal bonus awarded.";
                }
            }
        }

        return new ActionResult(true, "Task completed." + bonusMsg, coins, happiness, false);
    }

    public ActionResult failTask(String taskId) { return failTask(taskId, LocalDateTime.now()); }

    public ActionResult failTask(String taskId, LocalDateTime now) {
        if (now == null) now = LocalDateTime.now();
        Task task = taskManager.getTask(taskId);
        if (task == null) return ActionResult.fail("Task not found.");

        if (task.getStatus() == TaskStatus.COMPLETED) return ActionResult.fail("Completed task cannot fail.");
        if (task.getStatus() != TaskStatus.FAILED) {
            if (task.isExpired(now)) {
                task.markFailed();
            } else {
                return ActionResult.fail("Task is not expired; cannot fail an active task before deadline.");
            }
        }

        if (!task.applyPenalty()) return new ActionResult(true, "Task already failed; no repeated penalty.", 0, 0, false);
        double mitigation = inventory.mitigationForNextPenalty();
        if (mitigation == 0) {
            return new ActionResult(true, "Scientist Distraction blocked the penalty and consequence.", 0, 0, false);
        }
        int previousHappiness = pet.getHappiness();
        pet.applyPenalty((int) Math.round(task.happinessPenalty() * mitigation));
        int happinessDelta = pet.getHappiness() - previousHappiness;
        scientist.onTaskFailed(task);
        visualSystem.playConsequence(task.getDifficulty(), -happinessDelta);
        if (happinessDelta < 0) visualSystem.playDamageFeedback();
        return new ActionResult(true, "Task failed.", 0, happinessDelta, true);
    }
}
