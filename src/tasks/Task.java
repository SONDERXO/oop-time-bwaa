package tasks;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Objects;

public abstract class Task {
    /** A task must exist for this long before completing it can earn coins. */
    public static final Duration MIN_REWARD_AGE = Duration.ofMinutes(10);

    private final String taskId;
    private String name;
    private String description;
    private LocalDateTime deadline;
    private String goalId;
    private boolean completed;
    private boolean failed;
    private boolean rewardClaimed;
    private boolean penaltyApplied;
    private final LocalDateTime createdAt;
    private LocalDateTime completedAt;

    protected Task(String name, String description, LocalDateTime deadline, String goalId) {
        this(name, description, deadline, goalId, LocalDateTime.now());
    }

    protected Task(String name, String description, LocalDateTime deadline, String goalId, LocalDateTime createdAt) {
        this(UUID.randomUUID().toString(), name, description, deadline, goalId, TaskStatus.ACTIVE, false, false,
                createdAt, null);
    }

    protected Task(String taskId, String name, String description, LocalDateTime deadline, String goalId,
                   TaskStatus status, boolean rewardClaimed, boolean penaltyApplied,
                   LocalDateTime createdAt, LocalDateTime completedAt) {
        if (taskId == null || taskId.isBlank()) throw new IllegalArgumentException("Task ID is required.");
        Objects.requireNonNull(status);
        this.taskId = taskId;
        setName(name);
        setDescription(description);
        setDeadline(deadline);
        this.goalId = goalId;
        this.completed = status == TaskStatus.COMPLETED;
        this.failed = status == TaskStatus.FAILED;
        this.rewardClaimed = rewardClaimed;
        this.penaltyApplied = penaltyApplied;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
        this.completedAt = completedAt;
    }

    public String getTaskId() { return taskId; }

    public String getName() { return name; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Task name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getDescription() { return description; }

    public void setDescription(String description) {
        this.description = (description == null) ? "" : description.trim();
    }

    public LocalDateTime getDeadline() { return deadline; }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline; // null allowed only for internal use; manager validates
    }

    public String getGoalId() { return goalId; }
    public void setGoalId(String goalId) { this.goalId = goalId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }

    public boolean isCompleted() { return completed; }
    public boolean isFailed() { return failed; }
    public boolean isRewardClaimed() { return rewardClaimed; }
    public boolean isPenaltyApplied() { return penaltyApplied; }

    public TaskStatus getStatus() {
        if (completed) return TaskStatus.COMPLETED;
        if (failed) return TaskStatus.FAILED;
        return TaskStatus.ACTIVE;
    }

    public abstract String getDifficulty();
    public abstract int coinReward();
    public abstract int happinessReward();
    public abstract int happinessPenalty();

    public boolean isExpired(LocalDateTime now) {
        if (now == null) now = LocalDateTime.now();
        return deadline != null && now.isAfter(deadline) && !completed;
    }

    public boolean markCompleted(LocalDateTime now) {
        if (completed || failed) return false;
        if (now == null) now = LocalDateTime.now();
        if (deadline != null && now.isAfter(deadline)) {
            return false; // past deadline: cannot complete for reward
        }
        completed = true;
        completedAt = now;
        return true;
    }

    public boolean markFailed() {
        if (completed || failed) return false;
        failed = true;
        return true;
    }

    public void reopen(LocalDateTime newDeadline) {
        if (completed) {
            throw new IllegalStateException("Completed tasks cannot be reopened.");
        }
        this.failed = false;
        this.completed = false;
        this.completedAt = null;
        if (newDeadline != null) {
            this.deadline = newDeadline;
        }
    }

    /** True when this task existed long enough before completion to earn coins. */
    public boolean isRewardEligible() {
        if (createdAt == null || completedAt == null) return true;
        return rewardWait(completedAt).isZero();
    }

    public Duration rewardWait(LocalDateTime now) {
        Duration remaining = Duration.between(now, createdAt.plus(MIN_REWARD_AGE));
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }

    public boolean claimReward() {
        if (rewardClaimed) return false;
        rewardClaimed = true;
        return true;
    }

    public boolean applyPenalty() {
        if (penaltyApplied) return false;
        penaltyApplied = true;
        return true;
    }
}
