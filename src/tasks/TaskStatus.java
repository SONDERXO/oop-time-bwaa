package tasks;

public enum TaskStatus {
    ACTIVE,
    COMPLETED,
    FAILED;

    public static TaskStatus fromString(String value) {
        if (value == null) throw new IllegalArgumentException("Status cannot be null.");
        switch (value.trim().toLowerCase()) {
            case "active": return ACTIVE;
            case "completed": return COMPLETED;
            case "failed": return FAILED;
            default: throw new IllegalArgumentException("Status must be active, completed, or failed.");
        }
    }
}
