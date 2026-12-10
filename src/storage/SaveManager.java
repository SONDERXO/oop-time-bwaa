package storage;

import core.GameManager;
import core.Player;
import core.Scientist;
import goals.Goal;
import inventory.Inventory;
import pet.Pet;
import tasks.Task;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SaveManager {
    static final int VERSION = 3;
    private final Path path;

    public SaveManager(Path path) { this.path = path.toAbsolutePath(); }

    public void saveGame(GameManager game, SettingsManager settings) throws IOException {
        Inventory inventory = (Inventory) game.getInventory();
        Map<String, Object> equipped = new LinkedHashMap<>();
        equipped.put("HAT", inventory.getEquippedHat());
        equipped.put("GLASSES", inventory.getEquippedGlasses());
        equipped.put("DECOR", inventory.getEquippedDecor());
        equipped.put("BACKGROUND", inventory.getEquippedBackground());
        Instant lastNap = game.getLastNapAt();
        LocalDate coinDay = game.getCoinDay();
        Map<String, Object> save = fields(
            "version", VERSION,
            "coins", ((Player) game.getPlayer()).getCoins(),
            "coinsEarnedToday", game.getCoinsEarnedToday(),
            "coinDay", coinDay == null ? null : coinDay.toString(),
            "happiness", game.getPet().getHappiness(),
            "lastNapAt", lastNap == null ? null : lastNap.toString(),
            "petName", game.getPet() instanceof Pet pet ? pet.getName() : null,
            "scientistMessage", game.getScientist() instanceof Scientist scientist ? scientist.getLastMessage() : null,
            "tasks", game.getTaskManager().listTasks().stream().map(SaveManager::task).toList(),
            "goals", game.listGoals().stream().map(SaveManager::goal).toList(),
            "inventory", inventory.getOwnedCountsSnapshot().entrySet().stream()
                .map(entry -> fields("id", entry.getKey(), "quantity", entry.getValue())).toList(),
            "equipped", equipped,
            "activeProtection", inventory.getActiveProtectionId(),
            "settings", fields("music", settings.isMusicEnabled(), "soundEffects", settings.isSoundEffectsEnabled(),
                    "autoSave", settings.isAutoSaveEnabled(), "musicVolume", settings.getMusicVolume(),
                    "effectsVolume", settings.getEffectsVolume())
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
                "rewardClaimed", task.isRewardClaimed(), "penaltyApplied", task.isPenaltyApplied(),
                "createdAt", task.getCreatedAt() == null ? null : task.getCreatedAt().toString(),
                "completedAt", task.getCompletedAt() == null ? null : task.getCompletedAt().toString());
    }

    private static Map<String, Object> goal(Goal goal) {
        return fields("id", goal.getGoalId(), "name", goal.getName(), "description", goal.getDescription(),
                "taskIds", goal.getTaskIds(), "bonusClaimed", goal.isBonusClaimed());
    }

    static Map<String, Object> fields(Object... entries) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 2) result.put((String) entries[i], entries[i + 1]);
        return result;
    }
}
