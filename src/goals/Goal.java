package goals;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import tasks.Task;
import tasks.TaskStatus;

public class Goal {
    public static final int MIN_TASKS_FOR_BONUS = 2;

    private final String goalId;
    private String name;
    private String description;
    private final List<String> taskIds = new ArrayList<String>();
    private boolean bonusClaimed;

    public Goal(String name, String description) {
        this(UUID.randomUUID().toString(), name, description, List.of(), false);
    }

    public Goal(String goalId, String name, String description, List<String> taskIds, boolean bonusClaimed) {
        if (goalId == null || goalId.isBlank()) throw new IllegalArgumentException("Goal ID is required.");
        this.goalId = goalId;
        setName(name);
        setDescription(description);
        taskIds.forEach(this::addTask);
        this.bonusClaimed = bonusClaimed;
    }

    public String getGoalId() { return goalId; }
    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Goal name cannot be empty.");
        this.name = name.trim();
    }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = (description == null) ? "" : description.trim(); }
    public List<String> getTaskIds() { return new ArrayList<String>(taskIds); }
    public boolean isBonusClaimed() { return bonusClaimed; }

    public void addTask(String taskId) {
        if (taskId == null || taskId.trim().isEmpty()) throw new IllegalArgumentException("taskId cannot be empty.");
        if (!taskIds.contains(taskId)) taskIds.add(taskId);
    }

    public void removeTask(String taskId) { taskIds.remove(taskId); }

    public int[] progress(List<Task> tasks) {
        int total = 0; int completed = 0;
        for (Task t : tasks) {
            if (taskIds.contains(t.getTaskId())) {
                total++;
                if (t.getStatus() == TaskStatus.COMPLETED) completed++;
            }
        }
        return new int[] { completed, total };
    }

    public boolean isComplete(List<Task> tasks) {
        int[] p = progress(tasks);
        return p[1] > 0 && p[0] == p[1];
    }

    /** A goal bonus requires enough tasks, all completed, each after the minimum reward age. */
    public boolean isBonusEligible(List<Task> tasks) {
        if (taskIds.size() < MIN_TASKS_FOR_BONUS) return false;
        int found = 0;
        for (String taskId : taskIds) {
            Task match = null;
            for (Task task : tasks) {
                if (taskId.equals(task.getTaskId())) {
                    match = task;
                    break;
                }
            }
            if (match == null) continue;
            found++;
            if (match.getStatus() != TaskStatus.COMPLETED || !match.isRewardEligible()) return false;
        }
        return found >= MIN_TASKS_FOR_BONUS;
    }

    public boolean claimBonus() {
        if (bonusClaimed) return false;
        bonusClaimed = true;
        return true;
    }
}
