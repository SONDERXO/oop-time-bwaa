package inventory;

import core.ActionResult;
import core.PetApi;

public class CosmeticItem extends Item {
    public enum Slot { HAT, GLASSES, DECOR, BACKGROUND }

    private final Slot slot;

    public CosmeticItem(String id, String name, String description, int price, String iconName, Slot slot) {
        super(id, name, description, price, ItemType.COSMETIC, iconName);
        this.slot = slot;
    }

    public Slot getSlot() { return slot; }

    @Override public ActionResult apply(Inventory inventory, PetApi pet) {
        if (!inventory.owns(getId())) return ActionResult.fail("You don't own this item.");
        boolean equipped = inventory.isEquipped(getId());
        if (equipped) inventory.unequip(slot);
        else if (!inventory.equipItem(getId())) return ActionResult.fail("This cosmetic is unavailable.");
        return new ActionResult(true, (equipped ? "Removed " : "Equipped ") + getName() + ".", 0, 0, false);
    }
}
