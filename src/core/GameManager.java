package core;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import goals.Goal;
import inventory.Inventory;
import shop.Shop;
import tasks.Task;
import tasks.TaskManager;
import tasks.TaskStatus;

public class GameManager {
    public static final int GOAL_BONUS_COINS = 50;
    public static final int GOAL_BONUS_HAPPINESS = 20;

    private final TaskManager taskManager;
    private final PlayerApi player;
    private final PetApi pet;
    private final ScientistApi scientist;
    private final InventoryApi inventory;
    private final VisualSystemApi visualSystem;
    private final Shop shop;
    private final Map<String, Goal> goals = new LinkedHashMap<String, Goal>();

    public GameManager() {
        this(new Player(), new PlaceholderPet(), new PlaceholderScientist(), new PlaceholderVisualSystem());
    }

    public GameManager(Player player, PetApi pet, ScientistApi scientist, VisualSystemApi visualSystem) {
        this(new TaskManager(), player, pet, scientist, player.getInventory(), visualSystem);
    }

    public GameManager(TaskManager taskManager, PlayerApi player, PetApi pet, ScientistApi scientist, InventoryApi inventory, VisualSystemApi visualSystem) {
        this.taskManager = taskManager;
        this.player = player;
        this.pet = pet;
        this.scientist = scientist;
        this.inventory = inventory;
        this.visualSystem = visualSystem;
        this.shop = player instanceof Player realPlayer && inventory == realPlayer.getInventory()
                ? new Shop(realPlayer) : null;
    }

    public TaskManager getTaskManager() { return taskManager; }
    public PlayerApi getPlayer() { return player; }
    public PetApi getPet() { return pet; }
    public InventoryApi getInventory() { return inventory; }
    public Shop getShop() { return shop; }

    public ActionResult useItem(String itemId) {
        if (inventory instanceof Inventory items) return items.useItem(itemId, pet);
        return ActionResult.fail("Inventory is unavailable.");
    }

    public boolean processExpiredTasks(LocalDateTime now) {
        boolean changed = false;
        for (Task task : taskManager.listTasks()) {
            if ((task.getStatus() == TaskStatus.ACTIVE && task.isExpired(now))
                    || (task.isFailed() && !task.isPenaltyApplied())) {
                changed |= failTask(task.getTaskId(), now).success;
            }
        }
        return changed;
    }

    public void addGoal(Goal goal) { goals.put(goal.getGoalId(), goal); }
    public Goal getGoal(String goalId) { return goals.get(goalId); }
    public List<Goal> listGoals() { return new ArrayList<Goal>(goals.values()); }
    public void removeGoal(String goalId) { goals.remove(goalId); }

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

        int happinessDelta = 0;
        boolean triggered = false;
        String msg = "Task already failed; no repeated penalty.";
        if (task.applyPenalty()) {
            int penalty = task.happinessPenalty();
            double mitigation = 1.0;
            try { mitigation = inventory.mitigationForNextPenalty(); } catch (Exception ignored) { mitigation = 1.0; }
            int applied = (int) Math.round(penalty * mitigation);
            if (mitigation == 0.0) {
                msg = "Task failed. Scientist Distraction prevented the consequence.";
            } else {
                pet.applyPenalty(applied);
                happinessDelta = -applied;
                scientist.onTaskFailed(task);
                visualSystem.playConsequence(task.getDifficulty());
                triggered = true;
                msg = "Task failed.";
            }
        }
        return new ActionResult(true, msg, 0, happinessDelta, triggered);
    }
}
