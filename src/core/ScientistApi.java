package core;
import goals.Goal;
import tasks.Task;
public interface ScientistApi {
    void onTaskCompleted(Task task);
    void onTaskFailed(Task task);
    void onGoalCompleted(Goal goal);
}
