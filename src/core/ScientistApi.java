package core;
import tasks.Task;
public interface ScientistApi {
    void onTaskCompleted(Task task);
    void onTaskFailed(Task task);
}
