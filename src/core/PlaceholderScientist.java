package core;
import goals.Goal;
import tasks.Task;
public class PlaceholderScientist implements ScientistApi {
    @Override public void onTaskCompleted(Task task) { }
    @Override public void onTaskFailed(Task task) { }
    @Override public void onGoalCompleted(Goal goal) { }
}
