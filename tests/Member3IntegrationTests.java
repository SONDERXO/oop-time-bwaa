import core.GameManager;
import core.Player;
import core.Scientist;
import core.VisualSystemApi;
import goals.Goal;
import inventory.Inventory;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import javax.sound.sampled.AudioSystem;
import pet.Hamster;
import shop.Shop;
import storage.LoadManager;
import storage.SaveManager;
import storage.SettingsManager;
import tasks.Task;
import tasks.TaskManager;
import ui.PixelAssets;

public class Member3IntegrationTests {
    public static void main(String[] args) throws Exception {
        verifyAudioAssets();
        Path dir = Files.createTempDirectory("member3-integration-");
        try {
            run(dir);
            verifyNap(dir.resolve("game.json"));
        } finally {
            Files.deleteIfExists(dir.resolve("game.json"));
            Files.deleteIfExists(dir.resolve("savegame.properties"));
            Files.delete(dir);
        }
        System.out.println("Member 3 integration tests passed.");
    }

    private static void verifyAudioAssets() throws Exception {
        for (String name : new String[] {"bgm", "click", "complete", "buy", "fail", "pet", "punish"}) {
            String path = "assets/audio/" + name + ".wav";
            URL resource = Member3IntegrationTests.class.getResource("/" + path);
            if (resource == null) resource = Path.of(path).toUri().toURL();
            try (var audio = AudioSystem.getAudioInputStream(resource)) {
                check(audio.getFrameLength() > 0, "readable audio asset " + name);
            }
        }
    }

    private static void run(Path dir) throws Exception {
        Path save = dir.resolve("game.json");
        Path legacy = dir.resolve("savegame.properties");
        LoadManager loader = new LoadManager(save, legacy);
        RecordingVisuals visuals = new RecordingVisuals();
        GameManager game = newGame(visuals);
        Player player = (Player) game.getPlayer();
        Inventory inventory = (Inventory) game.getInventory();
        Shop shop = new Shop();
        check(shop.listItems().size() == 12, "12 shop catalog items");
        shop.listItems().forEach(item -> check(PixelAssets.image("assets/items/" + item.getIconName() + ".png") != null,
                "icon for " + item.getId()));
        check(loader.loadGame(() -> newGame(visuals)).status() == LoadManager.Status.MISSING, "missing save");
        check(!shop.purchaseItem("snack", player, inventory).success && inventory.getCount("snack") == 0
                && player.getCoins() == 0, "unaffordable purchase leaves coins and inventory intact");
        player.addCoins(Integer.MAX_VALUE);
        player.addCoins(10);
        check(player.getCoins() == Integer.MAX_VALUE && !player.deductCoins(0), "coin bounds and validation");
        player.setCoins(500);
        for (String id : new String[] {"snack", "favorite_food", "helmet", "distraction", "top_hat", "star-crown"}) {
            int previousCoins = player.getCoins();
            check(shop.purchaseItem(id, player, inventory).success && inventory.getCount(id) == 1
                    && player.getCoins() == previousCoins - shop.getItem(id).getPrice(), "buy " + id);
        }
        check(!shop.purchaseItem("top_hat", player, inventory).success, "duplicate cosmetic rejected");
        check(game.useItem("snack").happinessDelta == 15 && !inventory.owns("snack"), "snack affects real hamster");
        check(game.useItem("favorite_food").happinessDelta == 35 && !inventory.owns("favorite_food"), "favorite food consumed");
        game.useItem("top_hat");
        game.useItem("star-crown");
        check(!inventory.isEquipped("top_hat") && inventory.isEquipped("star-crown"), "one item per slot");
        game.useItem("star-crown");
        check(inventory.getEquippedHat() == null && inventory.owns("star-crown"), "removal keeps ownership");
        game.useItem("top_hat");

        LocalDateTime now = LocalDateTime.of(2026, 12, 9, 12, 0);
        Goal goal = new Goal("Course", "OOP");
        game.addGoal(goal);
        Task done = game.getTaskManager().createTask("easy", "Read notes", "Chapter 1", now.plusHours(1), goal.getGoalId());
        goal.addTask(done.getTaskId());
        check(game.completeTask(done.getTaskId(), now).coinsDelta == 60, "task and goal rewards");
        Task failed = game.getTaskManager().createTask("medium", "Quiz", "", now.minusMinutes(1));
        LocalDateTime activeDeadline = LocalDateTime.now().plusDays(1);
        Task active = game.getTaskManager().createTask("easy", "Practice", "", activeDeadline);
        LocalDateTime rescheduledDeadline = activeDeadline.plusHours(1);
        game.getTaskManager().rescheduleTask(active.getTaskId(), rescheduledDeadline);
        game.useItem("distraction");
        check(game.processExpirations(now).contains(failed) && failed.isPenaltyApplied() && visuals.consequences == 0
                && visuals.damageEvents == 0 && !inventory.owns("distraction"),
                "distraction prevents consequence, penalty and damage feedback");
        game.useItem("helmet");
        SettingsManager settings = new SettingsManager();
        settings.setMusicEnabled(false);
        settings.setSoundEffectsEnabled(false);
        settings.setMusicVolume(24);
        settings.setEffectsVolume(42);
        settings.setAutoSaveEnabled(false);
        new SaveManager(save).saveGame(game, settings);
        LoadManager.Result loaded = loader.loadGame(() -> newGame(visuals));
        GameManager reopened = loaded.game();
        Inventory restored = (Inventory) reopened.getInventory();
        check(loaded.status() == LoadManager.Status.LOADED && reopened.getPet() instanceof Hamster, "load real game");
        check(reopened.getPet().getHappiness() == game.getPet().getHappiness()
                && ((Player) reopened.getPlayer()).getCoins() == player.getCoins(), "happiness and coins restored");
        check(reopened.getGoal(goal.getGoalId()).isBonusClaimed()
                && reopened.getTaskManager().getTask(done.getTaskId()).isRewardClaimed()
                && reopened.getTaskManager().getTask(failed.getTaskId()).isPenaltyApplied()
                && !reopened.completeTask(done.getTaskId(), now).success, "goal and task state restored");
        check(reopened.getTaskManager().getTask(active.getTaskId()).getDeadline().equals(rescheduledDeadline),
                "rescheduled active task deadline restored");
        check(restored.owns("star-crown") && restored.isEquipped("top_hat")
                && "helmet".equals(restored.getActiveProtectionId()), "inventory, equipment and protection restored");
        check(!loaded.settings().isMusicEnabled() && !loaded.settings().isSoundEffectsEnabled()
                && !loaded.settings().isAutoSaveEnabled() && loaded.settings().getMusicVolume() == 24
                && loaded.settings().getEffectsVolume() == 42, "settings restored");
        Task next = reopened.getTaskManager().createTask("medium", "Review", "", now.minusMinutes(1));
        check(reopened.failTask(next.getTaskId(), now).happinessDelta == -6 && visuals.consequences == 1
                && visuals.happinessLost == 6 && visuals.damageEvents == 1 && !restored.owns("helmet"),
                "helmet halves the next penalty after reopening and damage feedback still plays");
        reopened.failTask(next.getTaskId(), now);
        check(visuals.damageEvents == 1, "already penalized tasks do not repeat damage feedback");

        reopened.getPet().applyPenalty(reopened.getPet().getHappiness() - 3);
        Task nearZero = reopened.getTaskManager().createTask("hard", "Practice more", "", now.minusMinutes(1));
        check(reopened.failTask(nearZero.getTaskId(), now).happinessDelta == -3 && visuals.happinessLost == 3
                && visuals.damageEvents == 2, "feedback shows the actual loss when happiness reaches zero");
        Task atZero = reopened.getTaskManager().createTask("easy", "Practice again", "", now.minusMinutes(1));
        check(reopened.failTask(atZero.getTaskId(), now).happinessDelta == 0
                && visuals.consequences == 3 && visuals.happinessLost == 0 && visuals.damageEvents == 2,
                "the consequence still plays at zero happiness without damage feedback");

        Files.writeString(save, "{broken");
        check(loader.loadGame(() -> newGame(visuals)).status() == LoadManager.Status.UNREADABLE, "corrupt save rejected");
        Files.writeString(save, """
                {"version":1,"coins":30,"happiness":44,"tasks":[],"goals":[],
                 "inventory":[{"id":"favorite-food","quantity":2},{"id":"greenhouse-lab","quantity":1}],
                 "equipped":{"BACKGROUND":"greenhouse-lab"},"activeProtection":"protective-helmet",
                 "settings":{"music":false,"soundEffects":true}}
                """);
        loaded = loader.loadGame(() -> newGame(visuals));
        restored = (Inventory) loaded.game().getInventory();
        check(loaded.status() == LoadManager.Status.LOADED && restored.getCount("favorite_food") == 2
                && "helmet".equals(restored.getActiveProtectionId()) && restored.getCount("helmet") == 1
                && restored.isEquipped("greenhouse-lab"), "version 1 equipment and protection migrated");
        Files.delete(save);
        Files.writeString(legacy, """
                coins=29
                happiness=47
                task.count=0
                goal.count=0
                owned=helmet=1;top_hat=1
                activeProtectionId=helmet
                equippedHat=top_hat
                """);
        loaded = loader.loadGame(() -> newGame(visuals));
        restored = (Inventory) loaded.game().getInventory();
        check(loaded.status() == LoadManager.Status.LOADED && loaded.game().getPet().getHappiness() == 47
                && restored.isEquipped("top_hat") && restored.getCount("helmet") == 1, "properties save migrated");
    }

    private static GameManager newGame(VisualSystemApi visuals) {
        return new GameManager(new TaskManager(), new Player(), new Hamster("Bwaa", 20),
                new Scientist(), new Inventory(), visuals);
    }

    private static void verifyNap(Path save) throws Exception {
        RecordingVisuals visuals = new RecordingVisuals();
        GameManager game = newGame(visuals);
        Instant now = Instant.parse("2026-12-10T02:00:00Z");
        Instant readyAt = now.plus(GameManager.NAP_COOLDOWN);
        Inventory inventory = (Inventory) game.getInventory();
        inventory.addItem(Shop.PET_BED_ID);
        inventory.addItem(Shop.SLEEPING_POD_ID);
        check(!game.nap(now).success, "owning the bed alone does not unlock a nap");
        game.useItem(Shop.PET_BED_ID);
        game.getPet().restoreHappiness(80);
        check(!game.nap(now).success && game.getLastNapAt() == null, "full happiness does not start the nap cooldown");
        game.getPet().applyPenalty(10);
        check(game.nap(now).happinessDelta == 5 && game.getPet().getHappiness() == 95, "nap restores five happiness");
        game.useItem(Shop.SLEEPING_POD_ID);
        check(game.getNapHappiness() == 8 && !game.nap(now.plusSeconds(1)).success,
                "the pod offers eight happiness and shares the bed's cooldown");

        new SaveManager(save).saveGame(game, new SettingsManager());
        LoadManager.Result loaded = new LoadManager(save, null).loadGame(() -> newGame(visuals));
        check(loaded.status() == LoadManager.Status.LOADED, "nap save loads");
        GameManager reopened = loaded.game();
        check(reopened.getNapHappiness() == 8 && !reopened.nap(readyAt.minusSeconds(1)).success,
                "nap remains on cooldown after restarting");
        reopened.getPet().restoreHappiness(3);
        check(reopened.nap(readyAt).happinessDelta == 2 && reopened.getPet().getHappiness() == 100,
                "nap becomes available when the cooldown ends and caps the gain at full happiness");
        reopened.getPet().applyPenalty(20);
        check(reopened.nap(readyAt.plus(GameManager.NAP_COOLDOWN)).happinessDelta == 8, "the sleeping pod restores eight happiness");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class RecordingVisuals implements VisualSystemApi {
        int consequences;
        int damageEvents;
        int happinessLost;
        @Override public void playConsequence(String difficulty, int happinessLost) {
            consequences++;
            this.happinessLost = happinessLost;
        }
        @Override public void playDamageFeedback() { damageEvents++; }
        @Override public void playRewardAnimation(Task task) {}
    }
}
