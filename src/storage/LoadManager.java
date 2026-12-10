package storage;

import core.GameManager;
import goals.Goal;
import inventory.CosmeticItem;
import inventory.Inventory;
import inventory.ProtectiveItem;
import shop.Shop;
import tasks.Task;
import tasks.TaskManager.SavedTask;
import tasks.TaskStatus;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import core.Player;
import core.Scientist;
import pet.Pet;

public final class LoadManager {
    public enum Status { LOADED, MISSING, UNREADABLE }
    public record Result(GameManager game, SettingsManager settings, Status status) {}

    private final Path path;
    private final Path legacyPath;

    public LoadManager(Path path, Path legacyPath) {
        this.path = path;
        this.legacyPath = legacyPath;
    }

    /** The factory supplies a fresh game with the real player and an empty inventory. */
    public Result loadGame(Supplier<GameManager> newGame) {
        try {
            Map<?, ?> save;
            try {
                save = require(Json.read(Files.readString(path)), Map.class);
            } catch (NoSuchFileException exception) {
                if (legacyPath == null) throw exception;
                save = LegacySave.read(legacyPath);
            }
            int version = integer(save, "version");
            if (version < 1 || version > SaveManager.VERSION) throw new IllegalArgumentException("Unsupported save version.");
            GameManager game = newGame.get();
            SettingsManager settings = new SettingsManager();
            restore(save, version, game, settings);
            return new Result(game, settings, Status.LOADED);
        } catch (NoSuchFileException exception) {
            return new Result(newGame.get(), new SettingsManager(), Status.MISSING);
        } catch (IOException | IllegalArgumentException | DateTimeParseException | ArithmeticException exception) {
            return new Result(newGame.get(), new SettingsManager(), Status.UNREADABLE);
        }
    }

    private static void restore(Map<?, ?> save, int version, GameManager game, SettingsManager settings) {
        for (Object value : list(save, "tasks")) {
            Map<?, ?> task = require(value, Map.class);
            String deadline = nullableString(task, "deadline");
            LocalDateTime createdAt;
            LocalDateTime completedAt;
            if (version < 3) {
                // Older saves predate reward maturity; treat existing tasks as already mature.
                createdAt = LocalDateTime.now().minus(Task.MIN_REWARD_AGE);
                completedAt = null;
            } else {
                String created = nullableString(task, "createdAt");
                String completed = nullableString(task, "completedAt");
                createdAt = created == null ? LocalDateTime.now() : LocalDateTime.parse(created);
                completedAt = completed == null ? null : LocalDateTime.parse(completed);
            }
            game.getTaskManager().restoreTask(new SavedTask(
                    string(task, "id"), string(task, "difficulty"), string(task, "name"), string(task, "description"),
                    deadline == null ? null : LocalDateTime.parse(deadline), nullableString(task, "goalId"),
                    TaskStatus.valueOf(string(task, "status")), bool(task, "rewardClaimed"), bool(task, "penaltyApplied"),
                    createdAt, completedAt));
        }
        for (Object value : list(save, "goals")) {
            Map<?, ?> goal = require(value, Map.class);
            String id = string(goal, "id");
            if (game.getGoal(id) != null) throw new IllegalArgumentException("Duplicate goal ID.");
            List<String> tasks = list(goal, "taskIds").stream().map(idValue -> require(idValue, String.class)).toList();
            game.addGoal(new Goal(id, string(goal, "name"), string(goal, "description"), tasks, bool(goal, "bonusClaimed")));
        }

        int coins = integer(save, "coins");
        int happiness = integer(save, "happiness");
        if (coins < 0 || happiness < 0 || happiness > 100) throw new IllegalArgumentException("Invalid player values.");
        if (game.getPlayer() instanceof Player player) player.setCoins(coins);
        else if (coins > 0) game.getPlayer().addCoins(coins);
        if (version >= 3) {
            String coinDay = nullableString(save, "coinDay");
            game.restoreDailyCoins(optionalInteger(save, "coinsEarnedToday", 0),
                    coinDay == null ? null : LocalDate.parse(coinDay));
        }

        Inventory inventory = (Inventory) game.getInventory();
        for (Object value : list(save, "inventory")) {
            Map<?, ?> entry = require(value, Map.class);
            String id = itemId(string(entry, "id"));
            int quantity = integer(entry, "quantity");
            if (quantity <= 0) throw new IllegalArgumentException("Invalid item quantity.");
            inventory.addItem(id, quantity);
        }
        Map<?, ?> equipped = require(save.get("equipped"), Map.class);
        for (Map.Entry<?, ?> entry : equipped.entrySet()) {
            if (entry.getValue() == null) continue;
            String id = itemId(require(entry.getValue(), String.class));
            CosmeticItem item = require(Shop.findItem(id), CosmeticItem.class);
            if (!inventory.owns(id) || (version >= 2 && !item.getSlot().name().equals(entry.getKey()))) {
                throw new IllegalArgumentException("Invalid equipped item.");
            }
            inventory.equip(item);
        }
        String protection = nullableString(save, "activeProtection");
        if (protection != null) {
            protection = itemId(protection);
            require(Shop.findItem(protection), ProtectiveItem.class);
            // Version 1 consumed a protective item on activation. Version 2 consumes it on the penalty.
            if (version == 1) inventory.addItem(protection);
            if (!inventory.owns(protection)) throw new IllegalArgumentException("Invalid active protection.");
            inventory.activateProtection(protection);
        }

        Map<?, ?> audio = require(save.get("settings"), Map.class);
        settings.setMusicEnabled(bool(audio, "music"));
        settings.setSoundEffectsEnabled(bool(audio, "soundEffects"));
        if (version >= 2) {
            settings.setAutoSaveEnabled(bool(audio, "autoSave"));
            settings.setMusicVolume(integer(audio, "musicVolume"));
            settings.setEffectsVolume(integer(audio, "effectsVolume"));
        }
        if (save.get("petName") instanceof String name && game.getPet() instanceof Pet pet) pet.setName(name);
        if (save.get("scientistMessage") instanceof String message && game.getScientist() instanceof Scientist scientist) {
            scientist.setLastMessage(message);
        }
        int change = happiness - game.getPet().getHappiness();
        if (change > 0) game.getPet().restoreHappiness(change);
        if (change < 0) game.getPet().applyPenalty(-change);
        if (save.get("lastNapAt") != null) game.restoreLastNapAt(Instant.parse(string(save, "lastNapAt")));
    }

    private static String itemId(String id) {
        return switch (id) {
            case "favorite-food" -> "favorite_food";
            case "protective-helmet" -> "helmet";
            case "scientist-distraction" -> "distraction";
            default -> id;
        };
    }

    private static <T> T require(Object value, Class<T> type) {
        if (!type.isInstance(value)) throw new IllegalArgumentException("Invalid save value.");
        return type.cast(value);
    }

    private static String string(Map<?, ?> data, String key) { return require(data.get(key), String.class); }
    private static int integer(Map<?, ?> data, String key) { return require(data.get(key), Integer.class); }
    private static int optionalInteger(Map<?, ?> data, String key, int fallback) {
        Object value = data.get(key);
        return value instanceof Integer number ? number : fallback;
    }
    private static boolean bool(Map<?, ?> data, String key) { return require(data.get(key), Boolean.class); }
    private static List<?> list(Map<?, ?> data, String key) { return require(data.get(key), List.class); }

    private static String nullableString(Map<?, ?> data, String key) {
        Object value = data.get(key);
        if (value == null) return null;
        return require(value, String.class);
    }
}
