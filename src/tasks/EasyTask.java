package tasks;

import java.time.LocalDateTime;

public class EasyTask extends Task {
    public EasyTask(String name, String description, LocalDateTime deadline, String goalId) {
        super(name, description, deadline, goalId);
    }
    @Override public String getDifficulty() { return "easy"; }
    @Override public int coinReward() { return 10; }
    @Override public int happinessReward() { return 5; }
    @Override public int happinessPenalty() { return 8; }
}
