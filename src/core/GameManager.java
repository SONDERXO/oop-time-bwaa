package core;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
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
    public static final int DAILY_COIN_CAP = 200;
    public static final Duration NAP_COOLDOWN = Duration.ofMinutes(15);

    private final TaskManager taskManager;
    private final PlayerApi player;
    private final PetApi pet;
    private final ScientistApi scientist;
    private final InventoryApi inventory;
    private final VisualSystemApi visualSystem;
    private final Map<String, Goal> goals = new LinkedHashMap<String, Goal>();
    private Instant lastNapAt;
    private int coinsEarnedToday;
    private LocalDate coinDay;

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

    public int getCoinsEarnedToday() { return coinsEarnedToday; }
    public LocalDate getCoinDay() { return coinDay; }

    public void restoreDailyCoins(int earned, LocalDate day) {
        coinsEarnedToday = Math.max(0, Math.min(DAILY_COIN_CAP, earned));
        coinDay = day;
    }

    private int awardCoins(int requested, LocalDateTime now) {
        if (requested <= 0) return 0;
        LocalDate today = now.toLocalDate();
        if (coinDay == null || today.isAfter(coinDay)) {
            coinDay = today;
            coinsEarnedToday = 0;
        }
        int remaining = Math.max(0, DAILY_COIN_CAP - coinsEarnedToday);
        int awarded = Math.min(requested, remaining);
        if (awarded > 0) {
            player.addCoins(awarded);
            coinsEarnedToday = Math.min(DAILY_COIN_CAP, coinsEarnedToday + awarded);
        }
        return awarded;
    }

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

    public boolean canGoalAcceptTasks(String goalId) {
        Goal goal = goals.get(goalId);
        return goal != null && !goal.isBonusClaimed();
    }

    /** Links an active task to a goal that has not already claimed its bonus. */
    public void attachTaskToGoal(String taskId, String goalId) {
        Task task = taskManager.getTask(taskId);
        if (task == null) throw new IllegalArgumentException("Task not found.");
        Goal goal = goals.get(goalId);
        if (goal == null) throw new IllegalArgumentException("Goal not found.");
        if (task.getStatus() != TaskStatus.ACTIVE || task.isExpired(taskManager.now())) {
            throw new IllegalStateException("Only active tasks can join a goal.");
        }
        if (task.getGoalId() != null && !task.getGoalId().equals(goalId)) {
            throw new IllegalStateException("Task already belongs to another goal.");
        }
        if (!canGoalAcceptTasks(goalId)) {
            throw new IllegalStateException("This goal can no longer accept tasks.");
        }
        goal.addTask(taskId);
        task.setGoalId(goalId);
    }

    public void removeGoal(String goalId) {
        if (goals.remove(goalId) == null) return;
        for (Task task : taskManager.listTasks()) {
            if (goalId.equals(task.getGoalId())) task.setGoalId(null);
        }
    }

    public void clearGoals() { goals.clear(); }

    public boolean deleteTask(String taskId) {
        processExpirations(taskManager.now());
        return removeTask(taskId);
    }

    public int clearFailedTasks() {
        processExpirations(taskManager.now());
        List<Task> failed = taskManager.filterByStatus("failed");
        for (Task task : failed) {
            removeTask(task.getTaskId());
        }
        return failed.size();
    }

    private boolean removeTask(String taskId) {
        if (!taskManager.deleteTask(taskId)) return false;
        for (Goal goal : goals.values()) {
            goal.removeTask(taskId);
        }
        return true;
    }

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

        processExpirations(now);
        if (task.getStatus() == TaskStatus.COMPLETED) return ActionResult.fail("Task already completed.");
        if (task.isFailed()) return ActionResult.fail("The deadline passed. This task is in the Failed list.");
        if (!task.markCompleted(now)) return ActionResult.fail("Task could not be completed.");

        int coins = 0;
        int happiness = 0;
        boolean rewarded = false;
        // Rewards require the task to have existed for a while, so it cannot be farmed instantly.
        if (task.isRewardEligible() && task.claimReward()) {
            coins = awardCoins(task.coinReward(), now);
            happiness = task.happinessReward();
            pet.restoreHappiness(happiness);
            rewarded = true;
        }

        scientist.onTaskCompleted(task);
        if (rewarded) visualSystem.playRewardAnimation(task);

        String bonusMsg = "";
        if (task.getGoalId() != null) {
            Goal goal = goals.get(task.getGoalId());
            if (goal != null) {
                // Build the goal's task list from its recorded IDs, not whatever task points at it.
                List<Task> goalTasks = new ArrayList<Task>();
                for (String memberId : goal.getTaskIds()) {
                    Task member = taskManager.getTask(memberId);
                    if (member != null) goalTasks.add(member);
                }
                if (goal.isComplete(goalTasks) && goal.isBonusEligible(goalTasks) && goal.claimBonus()) {
                    coins += awardCoins(GOAL_BONUS_COINS, now);
                    pet.restoreHappiness(GOAL_BONUS_HAPPINESS);
                    happiness += GOAL_BONUS_HAPPINESS;
                    scientist.onGoalCompleted(goal);
                    bonusMsg = " Goal bonus awarded.";
                }
            }
        }

        return new ActionResult(true, rewarded
                ? "Task completed." + bonusMsg
                : "Completed early. No coins earned.", coins, happiness, false);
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
