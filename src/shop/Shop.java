package shop;

import core.ActionResult;
import core.Player;
import inventory.ConsumableItem;
import inventory.CosmeticItem;
import inventory.CosmeticItem.Slot;
import inventory.Item;
import inventory.ProtectiveItem;
import java.util.List;

public final class Shop {
    private static final List<Item> CATALOG = List.of(
        new ConsumableItem("snack", "Snack", 15, 15),
        new ConsumableItem("favorite-food", "Favorite Food", 30, 35),
        new ProtectiveItem("protective-helmet", "Protective Helmet", 50, "Halves the next task penalty.", 0.5),
        new ProtectiveItem("scientist-distraction", "Scientist Distraction", 40, "Skips the next consequence and penalty.", 0.0),
        new CosmeticItem("bow-tie", "Bow Tie", 25, "A purple bow tie for your pet.", Slot.ACCESSORY),
        new CosmeticItem("lab-goggles", "Lab Goggles", 45, "Teal goggles for your pet.", Slot.ACCESSORY),
        new CosmeticItem("star-crown", "Star Crown", 70, "A gold crown for your pet.", Slot.ACCESSORY),
        new CosmeticItem("exercise-wheel", "Exercise Wheel", 50, "Adds a wheel to the enclosure.", Slot.FURNITURE),
        new CosmeticItem("sleeping-pod", "Sleeping Pod", 65, "Adds a cozy pod to the enclosure.", Slot.FURNITURE),
        new CosmeticItem("potted-sprout", "Potted Sprout", 35, "Adds a small plant to the enclosure.", Slot.FURNITURE),
        new CosmeticItem("midnight-lab", "Midnight Lab", 100, "Changes the lab to a nighttime theme.", Slot.BACKGROUND),
        new CosmeticItem("greenhouse-lab", "Greenhouse Lab", 90, "Changes the lab to a greenhouse theme.", Slot.BACKGROUND)
    );

    private final Player player;

    public Shop(Player player) { this.player = player; }

    public List<Item> listItems() { return CATALOG; }

    public static Item findItem(String itemId) {
        for (Item item : CATALOG) {
            if (item.getId().equals(itemId)) return item;
        }
        return null;
    }

    public ActionResult purchaseItem(String itemId) {
        Item item = findItem(itemId);
        if (item == null) return ActionResult.fail("Item not found.");
        synchronized (player) {
            if (!player.deductCoins(item.getPrice())) return ActionResult.fail("You need more coins.");
            try {
                player.getInventory().addItem(item, 1);
            } catch (ArithmeticException fullQuantity) {
                player.addCoins(item.getPrice());
                return ActionResult.fail("You cannot carry any more of this item.");
            }
        }
        return new ActionResult(true, "Bought " + item.getName() + ".", -item.getPrice(), 0, false);
    }
}
