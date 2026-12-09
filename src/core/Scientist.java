package core;

import java.util.Random;
import tasks.Task;

public class Scientist implements ScientistApi {
    private final Random random = new Random();
    private String lastMessage = "Welcome to the lab! Complete tasks to keep the hamster happy.";

    private static final String[] COMPLETE = {
        "Excellent! My machine lives another day!",
        "Brilliant work! The hamster approves!",
        "Success! Science marches on!",
        "Yes! Productivity powers the lab!"
    };
    private static final String[] FAILED = {
        "Oh no! The experiment is unstable!",
        "The hamster is NOT amused...",
        "Failure! But science learns from this.",
        "Yikes! Quick, finish the next task!"
    };

    @Override
    public void onTaskCompleted(Task task) {
        lastMessage = COMPLETE[random.nextInt(COMPLETE.length)];
    }

    @Override
    public void onTaskFailed(Task task) {
        lastMessage = FAILED[random.nextInt(FAILED.length)];
    }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String msg) { if (msg != null && !msg.trim().isEmpty()) lastMessage = msg.trim(); }
}
