package inventory;

import core.ActionResult;
import core.PetApi;

public class ConsumableItem extends Item {
    private final int happinessRestore;

    public ConsumableItem(String id, String name, String description, int price, String iconName, int happinessRestore) {
        super(id, name, description, price, ItemType.FOOD, iconName);
        this.happinessRestore = happinessRestore;
    }

    public int getHappinessRestore() { return happinessRestore; }

    @Override public ActionResult apply(Inventory inventory, PetApi pet) {
        if (!inventory.removeOne(getId())) return ActionResult.fail("You don't own this item.");
        int previousHappiness = pet.getHappiness();
        pet.restoreHappiness(happinessRestore);
        int restored = pet.getHappiness() - previousHappiness;
        return new ActionResult(true, "Used " + getName() + ". +" + restored + " happiness.", 0, restored, false);
    }
}
