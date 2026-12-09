package storage;

import core.GameManager;
import goals.Goal;
import inventory.CosmeticItem;
import inventory.CosmeticItem.Slot;
import inventory.Inventory;
import inventory.Item;
import inventory.ProtectiveItem;
import shop.Shop;
import tasks.TaskManager.SavedTask;
import tasks.TaskStatus;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class LoadManager {
    public enum Status { LOADED, MISSING, UNREADABLE }
    public record Result(GameManager game, SettingsManager settings, Status status) {}

    private final Path path;

    public LoadManager(Path path) { this.path = path; }

    public Result loadGame() { return loadGame(GameManager::new); }

    /** The factory supplies a fresh game with the real player and an empty inventory. */
    public Result loadGame(Supplier<GameManager> newGame) {
        try {
            Map<?, ?> save = require(Json.read(Files.readString(path)), Map.class);
            if (integer(save, "version") != SaveManager.VERSION) {
                throw new IllegalArgumentException("Unsupported save version.");
            }
            GameManager game = newGame.get();
            SettingsManager settings = new SettingsManager();
            restore(save, game, settings);
            return new Result(game, settings, Status.LOADED);
        } catch (NoSuchFileException exception) {
            return new Result(newGame.get(), new SettingsManager(), Status.MISSING);
        } catch (IOException | IllegalArgumentException | DateTimeParseException | ArithmeticException exception) {
            return new Result(newGame.get(), new SettingsManager(), Status.UNREADABLE);
        }
    }

    private static void restore(Map<?, ?> save, GameManager game, SettingsManager settings) {
        for (Object value : list(save, "tasks")) {
            Map<?, ?> task = require(value, Map.class);
            String deadline = nullableString(task, "deadline");
            game.getTaskManager().restoreTask(new SavedTask(
                    string(task, "id"), string(task, "difficulty"), string(task, "name"), string(task, "description"),
                    deadline == null ? null : LocalDateTime.parse(deadline), nullableString(task, "goalId"),
                    TaskStatus.valueOf(string(task, "status")), bool(task, "rewardClaimed"), bool(task, "penaltyApplied")));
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
        if (coins > 0) game.getPlayer().addCoins(coins);

        Inventory inventory = (Inventory) game.getInventory();
        for (Object value : list(save, "inventory")) {
            Map<?, ?> entry = require(value, Map.class);
            inventory.addItem(require(Shop.findItem(string(entry, "id")), Item.class), integer(entry, "quantity"));
        }
        Map<?, ?> equipped = require(save.get("equipped"), Map.class);
        for (Map.Entry<?, ?> entry : equipped.entrySet()) {
            Slot slot = Slot.valueOf(require(entry.getKey(), String.class));
            String id = require(entry.getValue(), String.class);
            CosmeticItem item = require(Shop.findItem(id), CosmeticItem.class);
            if (item.getSlot() != slot || !inventory.equipItem(id).success) {
                throw new IllegalArgumentException("Invalid equipped item.");
            }
        }
        String protection = nullableString(save, "activeProtection");
        if (protection != null) {
            inventory.restoreActiveProtection(require(Shop.findItem(protection), ProtectiveItem.class));
        }

        Map<?, ?> audio = require(save.get("settings"), Map.class);
        settings.setMusicEnabled(bool(audio, "music"));
        settings.setSoundEffectsEnabled(bool(audio, "soundEffects"));
        int change = happiness - game.getPet().getHappiness();
        if (change > 0) game.getPet().restoreHappiness(change);
        if (change < 0) game.getPet().applyPenalty(-change);
    }

    private static <T> T require(Object value, Class<T> type) {
        if (!type.isInstance(value)) throw new IllegalArgumentException("Invalid save value.");
        return type.cast(value);
    }

    private static String string(Map<?, ?> data, String key) { return require(data.get(key), String.class); }
    private static int integer(Map<?, ?> data, String key) { return require(data.get(key), Integer.class); }
    private static boolean bool(Map<?, ?> data, String key) { return require(data.get(key), Boolean.class); }
    private static List<?> list(Map<?, ?> data, String key) { return require(data.get(key), List.class); }

    private static String nullableString(Map<?, ?> data, String key) {
        if (data.containsKey(key) && data.get(key) == null) return null;
        return string(data, key);
    }
}
