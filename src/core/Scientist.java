package core;

import goals.Goal;
import tasks.Task;

public class Scientist implements ScientistApi {
    private String lastMessage = "Welcome to the lab! Complete tasks to keep the hamster happy.";

    @Override
    public void onTaskCompleted(Task task) {
        lastMessage = DialogueManager.randomTaskSuccess();
    }

    @Override
    public void onTaskFailed(Task task) {
        lastMessage = DialogueManager.randomTaskFailure();
    }

    @Override
    public void onGoalCompleted(Goal goal) {
        lastMessage = DialogueManager.randomGoalComplete();
    }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String msg) { if (msg != null && !msg.trim().isEmpty()) lastMessage = msg.trim(); }
}
