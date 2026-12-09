import core.*;
import goals.Goal;
import inventory.CosmeticItem.Slot;
import inventory.Inventory;
import inventory.Item;
import shop.Shop;
import storage.*;
import tasks.Task;
import tasks.TaskStatus;
import ui.InventoryPanel;
import ui.SettingsPanel;
import ui.ShopPanel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Objects;
import javax.imageio.ImageIO;
import javax.swing.JCheckBox;
import javax.swing.SwingUtilities;

public class Member3Tests {
    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 12, 0);

    public static void main(String[] args) throws Exception {
        purchasesAndEquipment();
        effectsAndTaskRewards();
        persistence();
        swingPanelsAndIcons();
        System.out.println("Member 3 tests passed.");
    }

    private static void purchasesAndEquipment() {
        Player player = new Player();
        Shop shop = new Shop(player);
        Inventory inventory = player.getInventory();
        player.addCoins(20);
        check(!shop.purchaseItem("favorite-food").success, "cannot buy unaffordable items");
        check(!shop.purchaseItem("unknown").success, "cannot buy unknown items");
        equal(20, player.getCoins(), "rejected purchases leave coins");
        equal(0, inventory.listItems().size(), "rejected purchases leave inventory");
        illegal(() -> player.addCoins(0));
        illegal(() -> player.deductCoins(-10));

        buy(shop, "snack");
        equal(5, player.getCoins(), "cost deducted");
        equal(1, inventory.listItems().get(0).quantity(), "item added");
        player.addCoins(150);
        buy(shop, "bow-tie");
        buy(shop, "lab-goggles");
        buy(shop, "potted-sprout");
        check(inventory.equipItem("bow-tie").success, "equip accessory");
        check(inventory.equipItem("potted-sprout").success, "equip furniture");
        check(inventory.equipItem("lab-goggles").success, "replace accessory");
        equal("lab-goggles", inventory.getEquippedItems().get(Slot.ACCESSORY).getId(), "one item per slot");
        equal(2, inventory.getEquippedItems().size(), "different slots coexist");
        inventory.removeItem("lab-goggles");
        check(!inventory.getEquippedItems().containsKey(Slot.ACCESSORY), "removing last copy unequips it");
        check(inventory.unequipItem(Slot.FURNITURE).success, "unequip furniture");
        check(inventory.listItems().stream().anyMatch(entry -> entry.item().getId().equals("potted-sprout")),
                "unequipping retains the item");

        Item snack = Shop.findItem("snack");
        inventory.addItem(snack, Integer.MAX_VALUE - 1);
        int balance = player.getCoins();
        check(!shop.purchaseItem(snack.getId()).success, "quantity overflow rejects purchase");
        equal(balance, player.getCoins(), "rejected purchase refunds coins");
    }

    private static void effectsAndTaskRewards() {
        final int[] consequences = {0};
        VisualSystemApi visuals = new VisualSystemApi() {
            @Override public void playConsequence(String difficulty) { consequences[0]++; }
            @Override public void playRewardAnimation(Task task) {}
        };
        Player player = new Player();
        GameManager game = new GameManager(player, new PlaceholderPet(), new PlaceholderScientist(), visuals);
        Task reward = game.getTaskManager().createTask("hard", "Reward", "", NOW.plusHours(1));
        check(game.completeTask(reward.getTaskId(), NOW).success, "complete task");
        equal(50, player.getCoins(), "task reward reaches wallet");

        buy(game.getShop(), "protective-helmet");
        player.addCoins(100);
        buy(game.getShop(), "scientist-distraction");
        buy(game.getShop(), "favorite-food");
        game.getPet().applyPenalty(45);
        check(game.useItem("protective-helmet").success, "activate helmet");
        check(!game.useItem("scientist-distraction").success, "cannot overwrite active protection");
        Task first = game.getTaskManager().createTask("hard", "Missed", "", NOW.minusHours(1));
        check(game.processExpiredTasks(NOW), "process missed task");
        equal(47, game.getPet().getHappiness(), "helmet halves 15-point penalty with integer rounding");
        equal(1, consequences[0], "helmet keeps the consequence");
        equal(null, player.getInventory().getActiveProtection(), "helmet spent");
        check(!game.processExpiredTasks(NOW), "repeat processing leaves state alone");

        check(game.useItem("scientist-distraction").success, "activate distraction");
        Task second = game.getTaskManager().createTask("hard", "Missed again", "", NOW.minusHours(1));
        game.getTaskManager().checkExpirations(NOW);
        check(game.processExpiredTasks(NOW), "apply protection even if task was already marked failed");
        check(second.isPenaltyApplied(), "suppressed penalty stays handled");
        equal(47, game.getPet().getHappiness(), "distraction prevents penalty");
        equal(1, consequences[0], "distraction skips consequence");
        equal(null, player.getInventory().getActiveProtection(), "distraction spent");

        first.reopen(NOW.minusMinutes(1));
        check(game.processExpiredTasks(NOW), "reopened task can expire again");
        equal(TaskStatus.FAILED, first.getStatus(), "reopened task marked failed");
        equal(1, consequences[0], "reopened task does not repeat consequence");
        equal(35, game.useItem("favorite-food").happinessDelta, "favorite food restores happiness");
        check(!game.useItem("favorite-food").success, "favorite food consumed");
        buy(game.getShop(), "snack");
        equal(15, game.useItem("snack").happinessDelta, "snack restores happiness");
    }

    private static void persistence() throws Exception {
        Path directory = Files.createTempDirectory("member3-test-");
        Path path = directory.resolve("game.json");
        try {
            LoadManager load = new LoadManager(path);
            equal(LoadManager.Status.MISSING, load.loadGame().status(), "first launch");
            GameManager game = new GameManager();
            game.getPlayer().addCoins(150);
            buy(game.getShop(), "bow-tie");
            buy(game.getShop(), "snack");
            buy(game.getShop(), "scientist-distraction");
            game.useItem("bow-tie");
            game.useItem("scientist-distraction");
            String description = "Quotes \"slashes\\\", a newline\nand Unicode \u00e9\ud83d\udd2c.";
            Goal goal = new Goal("Lab work", description);
            game.addGoal(goal);
            Task task = game.getTaskManager().createTask("easy", "Experiment", description.repeat(300),
                    NOW.plusHours(1), goal.getGoalId());
            goal.addTask(task.getTaskId());
            check(game.completeTask(task.getTaskId(), NOW).success, "earn goal reward");
            Task missed = game.getTaskManager().createTask("hard", "Missed", "", NOW.minusHours(1));
            missed.markFailed();
            missed.applyPenalty();
            game.getPet().applyPenalty(23);
            SettingsManager settings = new SettingsManager();
            settings.setSoundEffectsEnabled(false);
            SaveManager save = new SaveManager(path);
            save.saveGame(game, settings);
            save.saveGame(game, settings);

            TestPet customPet = new TestPet();
            LoadManager.Result result = load.loadGame(
                    () -> new GameManager(new Player(), customPet, new PlaceholderScientist(), new PlaceholderVisualSystem()));
            equal(LoadManager.Status.LOADED, result.status(), "reopen from saved file");
            GameManager restored = result.game();
            Inventory inventory = (Inventory) restored.getInventory();
            equal(game.getPlayer().getCoins(), restored.getPlayer().getCoins(), "coins");
            equal(77, restored.getPet().getHappiness(), "happiness");
            equal(2, inventory.listItems().size(), "inventory stacks");
            equal("bow-tie", inventory.getEquippedItems().get(Slot.ACCESSORY).getId(), "equipped cosmetic");
            equal("scientist-distraction", inventory.getActiveProtection().getId(), "active protection");
            Goal restoredGoal = restored.getGoal(goal.getGoalId());
            equal(description, restoredGoal.getDescription(), "JSON text escapes");
            equal(goal.getTaskIds(), restoredGoal.getTaskIds(), "matching goal task IDs");
            check(restoredGoal.isBonusClaimed(), "goal bonus flag");
            Task restoredTask = restored.getTaskManager().getTask(task.getTaskId());
            equal(task.getDescription(), restoredTask.getDescription(), "long task description");
            equal(task.getDeadline(), restoredTask.getDeadline(), "deadline");
            check(restoredTask.isRewardClaimed(), "claimed reward flag");
            check(!restored.completeTask(task.getTaskId(), NOW).success, "cannot claim reward after reload");
            check(restored.getTaskManager().getTask(missed.getTaskId()).isPenaltyApplied(), "penalty flag");
            check(!restored.processExpiredTasks(NOW), "saved penalty does not repeat or consume protection");
            check(result.settings().isMusicEnabled() && !result.settings().isSoundEffectsEnabled(), "independent audio settings");
            check(restored.getPet() == customPet, "loaded game retains the supplied pet implementation");
            equal(15, restored.useItem("snack").happinessDelta, "consumable reaches the supplied pet after loading");
            equal(92, customPet.getHappiness(), "consumable updates the same pet object");

            Files.writeString(path, "{\"version\":1,\"coins\":");
            LoadManager.Result corrupted = load.loadGame();
            equal(LoadManager.Status.UNREADABLE, corrupted.status(), "malformed save");
            equal(0, corrupted.game().getPlayer().getCoins(), "fallback starts fresh");
            check(corrupted.settings().isSoundEffectsEnabled(), "fallback uses default settings");
            check(Files.readString(path).endsWith(":"), "loader keeps the original file");
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(directory);
        }
    }

    private static void swingPanelsAndIcons() throws Exception {
        GameManager game = new GameManager();
        equal(12, game.getShop().listItems().size(), "catalog size");
        for (Item item : game.getShop().listItems()) {
            var icon = ImageIO.read(Path.of("assets", "items", item.getId() + ".png").toFile());
            equal(32, icon.getWidth(), "icon width");
            equal(32, icon.getHeight(), "icon height");
            equal(0, icon.getRGB(0, 0) >>> 24, "transparent icon");
        }
        SwingUtilities.invokeAndWait(() -> {
            new ShopPanel(game, () -> {}).refresh();
            new InventoryPanel(game, () -> {}).refresh();
            SettingsManager settings = new SettingsManager();
            SettingsPanel panel = new SettingsPanel(settings);
            for (var component : panel.getComponents()) {
                if (component instanceof JCheckBox option && option.getText().equals("Sound effects")) option.doClick();
            }
            check(!settings.isSoundEffectsEnabled(), "settings checkbox updates shared model");
        });
    }

    private static void buy(Shop shop, String id) { check(shop.purchaseItem(id).success, "buy " + id); }

    private static final class TestPet implements PetApi {
        private int happiness = 50;

        @Override public int getHappiness() { return happiness; }
        @Override public void restoreHappiness(int amount) { happiness = Math.min(100, happiness + amount); }
        @Override public void applyPenalty(int amount) { happiness = Math.max(0, happiness - amount); }
    }

    private static void illegal(Runnable operation) {
        try {
            operation.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected invalid amount to be rejected.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static void equal(Object expected, Object actual, String label) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(label + " expected " + expected + ", got " + actual);
    }
}
