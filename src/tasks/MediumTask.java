package tasks;

import java.time.LocalDateTime;

public class MediumTask extends Task {
    public MediumTask(String name, String description, LocalDateTime deadline, String goalId) {
        super(name, description, deadline, goalId);
    }
    MediumTask(TaskManager.SavedTask saved) {
        super(saved.id(), saved.name(), saved.description(), saved.deadline(), saved.goalId(),
                saved.status(), saved.rewardClaimed(), saved.penaltyApplied());
    }
    @Override public String getDifficulty() { return "medium"; }
    @Override public int coinReward() { return 25; }
    @Override public int happinessReward() { return 10; }
    @Override public int happinessPenalty() { return 10; }
}
