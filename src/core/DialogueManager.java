package core;

import java.util.Random;

public final class DialogueManager {
    private static final Random RANDOM = new Random();

    private static final String[] TASK_SUCCESS = {
        "Excellent! My machine lives another day!",
        "Brilliant work! The hamster approves!",
        "Success! Science marches on!",
        "Yes! Productivity powers the lab!"
    };
    private static final String[] TASK_FAILURE = {
        "Oh no! The experiment is unstable!",
        "The hamster is NOT amused...",
        "Failure! But science learns from this.",
        "Yikes! Quick, finish the next task!"
    };
    private static final String[] GOAL_COMPLETE = {
        "A full goal complete! My calculations were perfect!",
        "Outstanding! The whole experiment is a success!",
        "Goal achieved! The hamster spins with joy!",
        "Marvelous! Productivity levels are off the charts!"
    };

    private DialogueManager() {}

    public static String randomTaskSuccess() { return TASK_SUCCESS[RANDOM.nextInt(TASK_SUCCESS.length)]; }
    public static String randomTaskFailure() { return TASK_FAILURE[RANDOM.nextInt(TASK_FAILURE.length)]; }
    public static String randomGoalComplete() { return GOAL_COMPLETE[RANDOM.nextInt(GOAL_COMPLETE.length)]; }
}
