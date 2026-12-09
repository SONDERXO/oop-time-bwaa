package inventory;

import core.ActionResult;
import core.PetApi;
import java.util.Objects;

public final class CosmeticItem extends Item {
    public enum Slot { ACCESSORY, FURNITURE, BACKGROUND }

    private final Slot slot;

    public CosmeticItem(String id, String name, int price, String description, Slot slot) {
        super(id, name, price, description);
        this.slot = Objects.requireNonNull(slot);
    }

    public Slot getSlot() { return slot; }

    @Override protected ActionResult apply(Inventory inventory, PetApi pet) {
        return inventory.equipItem(getId());
    }
}
