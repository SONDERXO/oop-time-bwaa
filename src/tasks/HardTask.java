package tasks;

import java.time.LocalDateTime;

public class HardTask extends Task {
    public HardTask(String name, String description, LocalDateTime deadline, String goalId) {
        super(name, description, deadline, goalId);
    }
    HardTask(TaskManager.SavedTask saved) {
        super(saved.id(), saved.name(), saved.description(), saved.deadline(), saved.goalId(),
                saved.status(), saved.rewardClaimed(), saved.penaltyApplied());
    }
    @Override public String getDifficulty() { return "hard"; }
    @Override public int coinReward() { return 50; }
    @Override public int happinessReward() { return 15; }
    @Override public int happinessPenalty() { return 18; }
}
