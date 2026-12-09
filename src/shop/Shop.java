package shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import core.ActionResult;
import core.Player;
import inventory.CosmeticItem;
import inventory.FoodItem;
import inventory.Inventory;
import inventory.Item;
import inventory.ProtectiveItem;

public class Shop {
    private final Map<String, Item> catalog = new LinkedHashMap<String, Item>();

    public Shop() {
        // Food
        add(new FoodItem("snack", "Snack", "Restores 15 happiness", 15, "snack", 15));
        add(new FoodItem("favorite_food", "Favorite Food", "Restores 35 happiness", 30, "favorite_food", 35));
        // Protection
        add(new ProtectiveItem("helmet", "Protective Helmet", "Halves next penalty", 50, "protective_helmet", ProtectiveItem.ProtectionKind.HALF_NEXT));
        add(new ProtectiveItem("distraction", "Scientist Distraction", "Blocks next penalty", 40, "scientist_distraction", ProtectiveItem.ProtectionKind.BLOCK_NEXT));
        // Cosmetic / decor
        add(new CosmeticItem("top_hat", "Top Hat", "Cosmetic hat", 50, "top_hat", CosmeticItem.Slot.HAT));
        add(new CosmeticItem("sunglasses", "Sunglasses", "Cosmetic accessory", 25, "sunglasses", CosmeticItem.Slot.GLASSES));
        add(new CosmeticItem("rubber_duck", "Rubber Duck", "Enclosure decoration", 50, "rubber_duck", CosmeticItem.Slot.DECOR));
        add(new CosmeticItem("pet_bed", "Pet Bed", "Enclosure furniture", 100, "pet_bed", CosmeticItem.Slot.DECOR));
    }

    private void add(Item item) { catalog.put(item.getId(), item); }

    public List<Item> listItems() { return new ArrayList<Item>(catalog.values()); }
    public Item getItem(String id) { return catalog.get(id); }
    public List<String> getIds() { return new ArrayList<String>(catalog.keySet()); }

    public ActionResult buy(String itemId, Player player, Inventory inventory) {
        Item item = catalog.get(itemId);
        if (item == null) return ActionResult.fail("Item not found.");
        if (player.getCoins() < item.getPrice()) return ActionResult.fail("Not enough coins.");
        // cosmetics are one-time owns in this simple model; food/protection can stack
        if (item instanceof CosmeticItem && inventory.owns(itemId)) {
            return ActionResult.fail("Already owned.");
        }
        if (!player.spendCoins(item.getPrice())) return ActionResult.fail("Not enough coins.");
        inventory.addItem(itemId, 1);
        return new ActionResult(true, "Purchased " + item.getName() + ".", -item.getPrice(), 0, false);
    }
}
