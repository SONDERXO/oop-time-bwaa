package inventory;

import core.ActionResult;
import core.PetApi;

public abstract class Item {
    private final String id;
    private final String name;
    private final String description;
    private final int price;
    private final ItemType type;
    private final String iconName;

    protected Item(String id, String name, String description, int price, ItemType type, String iconName) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.type = type;
        this.iconName = iconName;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getPrice() { return price; }
    public ItemType getType() { return type; }
    public String getIconName() { return iconName; }
    public abstract ActionResult apply(Inventory inventory, PetApi pet);
}
