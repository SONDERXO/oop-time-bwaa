package inventory;

import core.ActionResult;
import core.PetApi;

public final class ConsumableItem extends Item {
    private final int happiness;

    public ConsumableItem(String id, String name, int price, int happiness) {
        super(id, name, price, "Restores " + happiness + " happiness.");
        if (happiness <= 0) throw new IllegalArgumentException("Happiness must be positive.");
        this.happiness = happiness;
    }

    @Override protected ActionResult apply(Inventory inventory, PetApi pet) {
        int before = pet.getHappiness();
        pet.restoreHappiness(happiness);
        inventory.removeItem(getId());
        return new ActionResult(true, "Used " + getName() + ".", 0, pet.getHappiness() - before, false);
    }
}
