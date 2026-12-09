package inventory;

public class CosmeticItem extends Item {
    public enum Slot { HAT, GLASSES, DECOR }

    private final Slot slot;

    public CosmeticItem(String id, String name, String description, int price, String iconName, Slot slot) {
        super(id, name, description, price, ItemType.COSMETIC, iconName);
        this.slot = slot;
    }

    public Slot getSlot() { return slot; }
}
