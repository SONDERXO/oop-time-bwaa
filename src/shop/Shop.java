package shop;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import core.ActionResult;
import core.Player;
import inventory.CosmeticItem;
import inventory.ConsumableItem;
import inventory.Inventory;
import inventory.Item;
import inventory.ProtectiveItem;

public class Shop {
    public static final String PET_BED_ID = "pet_bed";
    public static final String SLEEPING_POD_ID = "sleeping-pod";
    public static final String SNACK_ID = "snack";
    public static final String FAVORITE_FOOD_ID = "favorite_food";
    private static final Shop SHARED_CATALOG = new Shop();
    private final Map<String, Item> catalog = new LinkedHashMap<String, Item>();
    private final Map<String, Item> legacyCatalog = new LinkedHashMap<>();

    public Shop() {
        // Food
        add(new ConsumableItem(SNACK_ID, "Snack", "Restores 15 happiness", 15, SNACK_ID, 15));
        add(new ConsumableItem(FAVORITE_FOOD_ID, "Favorite Food", "Restores 35 happiness", 30, FAVORITE_FOOD_ID, 35));
        // Protection
        add(new ProtectiveItem("helmet", "Protective Helmet", "Halves next penalty", 50, "protective_helmet", ProtectiveItem.ProtectionKind.HALF_NEXT));
        add(new ProtectiveItem("distraction", "Scientist Distraction", "Blocks next penalty and consequence", 40, "scientist_distraction", ProtectiveItem.ProtectionKind.BLOCK_NEXT));
        // Cosmetic / decor
        add(new CosmeticItem("top_hat", "Top Hat", "Cosmetic hat", 50, "top_hat", CosmeticItem.Slot.HAT));
        add(new CosmeticItem("sunglasses", "Sunglasses", "Cosmetic accessory", 25, "sunglasses", CosmeticItem.Slot.GLASSES));
        add(new CosmeticItem("rubber_duck", "Rubber Duck", "Enclosure decoration", 50, "rubber_duck", CosmeticItem.Slot.DECOR));
        add(new CosmeticItem(PET_BED_ID, "Pet Bed", "Nap for +5 happiness", 100, PET_BED_ID, CosmeticItem.Slot.DECOR));
        add(new CosmeticItem("star-crown", "Star Crown", "Cosmetic hat", 70, "star-crown", CosmeticItem.Slot.HAT));
        add(new CosmeticItem("bow-tie", "Bow Tie", "Cosmetic accessory", 25, "bow-tie", CosmeticItem.Slot.HAT));
        add(new CosmeticItem(SLEEPING_POD_ID, "Sleeping Pod", "Nap for +8 happiness", 65, SLEEPING_POD_ID, CosmeticItem.Slot.DECOR));
        add(new CosmeticItem("potted-sprout", "Potted Sprout", "Enclosure decoration", 35, "potted-sprout", CosmeticItem.Slot.DECOR));
        addLegacyCosmetic("lab-goggles", "Lab Goggles", 45, CosmeticItem.Slot.GLASSES);
        addLegacyCosmetic("exercise-wheel", "Exercise Wheel", 50, CosmeticItem.Slot.DECOR);
        addLegacyCosmetic("greenhouse-lab", "Greenhouse Lab", 90, CosmeticItem.Slot.BACKGROUND);
        addLegacyCosmetic("midnight-lab", "Midnight Lab", 100, CosmeticItem.Slot.BACKGROUND);
    }

    private void add(Item item) { catalog.put(item.getId(), item); }

    private void addLegacyCosmetic(String id, String name, int price, CosmeticItem.Slot slot) {
        legacyCatalog.put(id, new CosmeticItem(id, name, "Cosmetic", price, id, slot));
    }

    public List<Item> listItems() { return new ArrayList<Item>(catalog.values()); }
    public Item getItem(String id) { return catalog.getOrDefault(id, legacyCatalog.get(id)); }
    public static Item findItem(String id) { return SHARED_CATALOG.getItem(id); }
    public List<String> getIds() { return new ArrayList<String>(catalog.keySet()); }

    public ActionResult purchaseItem(String itemId, Player player, Inventory inventory) {
        Item item = catalog.get(itemId);
        if (item == null) return ActionResult.fail("Item not found.");
        if (player.getCoins() < item.getPrice()) return ActionResult.fail("Not enough coins.");
        // cosmetics are one-time owns in this simple model; food/protection can stack
        if (item instanceof CosmeticItem && inventory.owns(itemId)) {
            return ActionResult.fail("Already owned.");
        }
        if (inventory.getCount(itemId) == Integer.MAX_VALUE) return ActionResult.fail("Inventory is full for this item.");
        if (!player.deductCoins(item.getPrice())) return ActionResult.fail("Not enough coins.");
        inventory.addItem(itemId, 1);
        return new ActionResult(true, "Purchased " + item.getName() + ".", -item.getPrice(), 0, false);
    }

    public ActionResult buy(String itemId, Player player, Inventory inventory) {
        return purchaseItem(itemId, player, inventory);
    }
}
