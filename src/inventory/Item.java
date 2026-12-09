package inventory;

import core.ActionResult;
import core.PetApi;
import java.util.Objects;

public abstract class Item {
    private final String id;
    private final String name;
    private final int price;
    private final String description;

    protected Item(String id, String name, int price, String description) {
        if (price <= 0) throw new IllegalArgumentException("Item price must be positive.");
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.price = price;
        this.description = Objects.requireNonNull(description);
    }

    public final String getId() { return id; }
    public final String getName() { return name; }
    public final int getPrice() { return price; }
    public final String getDescription() { return description; }

    protected abstract ActionResult apply(Inventory inventory, PetApi pet);
}
