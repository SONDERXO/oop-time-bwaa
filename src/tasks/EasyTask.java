package tasks;

import java.time.LocalDateTime;

public class EasyTask extends Task {
    public EasyTask(String name, String description, LocalDateTime deadline, String goalId) {
        super(name, description, deadline, goalId);
    }
    public EasyTask(String name, String description, LocalDateTime deadline, String goalId, LocalDateTime createdAt) {
        super(name, description, deadline, goalId, createdAt);
    }
    EasyTask(TaskManager.SavedTask saved) {
        super(saved.id(), saved.name(), saved.description(), saved.deadline(), saved.goalId(),
                saved.status(), saved.rewardClaimed(), saved.penaltyApplied(),
                saved.createdAt(), saved.completedAt());
    }
    @Override public String getDifficulty() { return "easy"; }
    @Override public int coinReward() { return 10; }
    @Override public int happinessReward() { return 5; }
    @Override public int happinessPenalty() { return 8; }
}
