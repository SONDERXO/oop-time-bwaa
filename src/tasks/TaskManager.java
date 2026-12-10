package tasks;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public class TaskManager {
    public record SavedTask(String id, String difficulty, String name, String description,
                            LocalDateTime deadline, String goalId, TaskStatus status,
                            boolean rewardClaimed, boolean penaltyApplied,
                            LocalDateTime createdAt, LocalDateTime completedAt) {}

    private final Map<String, Task> tasks = new LinkedHashMap<String, Task>();
    private final Supplier<LocalDateTime> clock;

    public TaskManager() { this(LocalDateTime::now); }

    public TaskManager(Supplier<LocalDateTime> clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    public LocalDateTime now() { return clock.get(); }

    private String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Task name cannot be empty.");
        }
        return name.trim();
    }

    private LocalDateTime validateDeadline(LocalDateTime deadline) {
        if (deadline == null) {
            throw new IllegalArgumentException("Deadline is required.");
        }
        return deadline;
    }

    public Task createTask(String difficulty, String name, String description, LocalDateTime deadline, String goalId) {
        String n = validateName(name);
        LocalDateTime dl = validateDeadline(deadline);
        String diff = difficulty == null ? "" : difficulty.trim().toLowerCase();
        LocalDateTime createdAt = clock.get();
        Task task;
        switch (diff) {
            case "easy":
                task = new EasyTask(n, description, dl, goalId, createdAt);
                break;
            case "medium":
                task = new MediumTask(n, description, dl, goalId, createdAt);
                break;
            case "hard":
                task = new HardTask(n, description, dl, goalId, createdAt);
                break;
            default:
                throw new IllegalArgumentException("Difficulty must be easy, medium, or hard.");
        }
        tasks.put(task.getTaskId(), task);
        return task;
    }

    public Task createTask(String difficulty, String name, String description, LocalDateTime deadline) {
        return createTask(difficulty, name, description, deadline, null);
    }

    public Task getTask(String taskId) { return tasks.get(taskId); }

    public void restoreTask(SavedTask saved) {
        Task task = switch (saved.difficulty()) {
            case "easy" -> new EasyTask(saved);
            case "medium" -> new MediumTask(saved);
            case "hard" -> new HardTask(saved);
            default -> throw new IllegalArgumentException("Unknown saved task difficulty.");
        };
        if (tasks.putIfAbsent(task.getTaskId(), task) != null) {
            throw new IllegalArgumentException("Duplicate task ID.");
        }
    }

    public List<Task> listTasks() { return new ArrayList<Task>(tasks.values()); }

    public Task editTask(String taskId, String name, String description, LocalDateTime deadline) {
        Task task = tasks.get(taskId);
        if (task == null) throw new IllegalArgumentException("Task not found: " + taskId);
        if (name != null) task.setName(name);
        if (description != null) task.setDescription(description);
        if (deadline != null) task.setDeadline(deadline);
        return task;
    }

    public boolean deleteTask(String taskId) { return tasks.remove(taskId) != null; }

    public Task rescheduleTask(String taskId, LocalDateTime newDeadline) {
        Task task = tasks.get(taskId);
        if (task == null) throw new IllegalArgumentException("Task not found: " + taskId);
        if (task.isCompleted()) throw new IllegalStateException("Completed tasks cannot be rescheduled.");
        if (newDeadline == null) throw new IllegalArgumentException("Deadline must be provided.");
        if (task.isFailed() || task.isExpired(LocalDateTime.now())) {
            task.reopen(newDeadline);
        } else {
            task.setDeadline(newDeadline);
        }
        return task;
    }

    public List<Task> filterByStatus(String status) {
        TaskStatus wanted = TaskStatus.fromString(status);
        List<Task> result = new ArrayList<Task>();
        for (Task t : tasks.values()) {
            if (t.getStatus() == wanted) result.add(t);
        }
        return result;
    }

    public List<Task> listDueSoon(LocalDateTime now) {
        LocalDateTime cutoff = now.plusHours(1);
        return tasks.values().stream()
                .filter(task -> task.getStatus() == TaskStatus.ACTIVE && task.getDeadline() != null)
                .filter(task -> !task.getDeadline().isBefore(now) && !task.getDeadline().isAfter(cutoff))
                .sorted(Comparator.comparing(Task::getDeadline))
                .toList();
    }

    public TaskStatus getStatus(String taskId, LocalDateTime now) {
        Task task = tasks.get(taskId);
        if (task == null) throw new IllegalArgumentException("Task not found: " + taskId);
        if (task.getStatus() == TaskStatus.ACTIVE && task.isExpired(now)) {
            return TaskStatus.FAILED;
        }
        return task.getStatus();
    }

    public List<Task> checkExpirations(LocalDateTime now) {
        if (now == null) now = LocalDateTime.now();
        List<Task> newlyFailed = new ArrayList<Task>();
        for (Task task : tasks.values()) {
            if (task.getStatus() == TaskStatus.ACTIVE && task.isExpired(now)) {
                if (task.markFailed()) newlyFailed.add(task);
            }
        }
        return newlyFailed;
    }
}
