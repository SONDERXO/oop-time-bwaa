package storage;

import core.GameManager;
import goals.Goal;
import inventory.Inventory;
import inventory.Item;
import tasks.Task;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SaveManager {
    static final int VERSION = 1;
    private final Path path;

    public SaveManager(Path path) { this.path = path.toAbsolutePath(); }

    public void saveGame(GameManager game, SettingsManager settings) throws IOException {
        Inventory inventory = (Inventory) game.getInventory();
        Map<String, Object> equipped = new LinkedHashMap<>();
        inventory.getEquippedItems().forEach((slot, item) -> equipped.put(slot.name(), item.getId()));
        Item active = inventory.getActiveProtection();
        Map<String, Object> save = fields(
            "version", VERSION,
            "coins", game.getPlayer().getCoins(),
            "happiness", game.getPet().getHappiness(),
            "tasks", game.getTaskManager().listTasks().stream().map(SaveManager::task).toList(),
            "goals", game.listGoals().stream().map(SaveManager::goal).toList(),
            "inventory", inventory.listItems().stream()
                .map(entry -> fields("id", entry.item().getId(), "quantity", entry.quantity())).toList(),
            "equipped", equipped,
            "activeProtection", active == null ? null : active.getId(),
            "settings", fields("music", settings.isMusicEnabled(), "soundEffects", settings.isSoundEffectsEnabled())
        );

        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "task-or-trouble-", ".tmp");
        try {
            Files.writeString(temporary, Json.write(save));
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static Map<String, Object> task(Task task) {
        return fields("id", task.getTaskId(), "difficulty", task.getDifficulty(), "name", task.getName(),
                "description", task.getDescription(), "deadline", task.getDeadline() == null ? null : task.getDeadline().toString(),
                "goalId", task.getGoalId(), "status", task.getStatus().name(),
                "rewardClaimed", task.isRewardClaimed(), "penaltyApplied", task.isPenaltyApplied());
    }

    private static Map<String, Object> goal(Goal goal) {
        return fields("id", goal.getGoalId(), "name", goal.getName(), "description", goal.getDescription(),
                "taskIds", goal.getTaskIds(), "bonusClaimed", goal.isBonusClaimed());
    }

    private static Map<String, Object> fields(Object... entries) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 2) result.put((String) entries[i], entries[i + 1]);
        return result;
    }
}
