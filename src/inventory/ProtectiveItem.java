package inventory;

import core.ActionResult;
import core.PetApi;

public final class ProtectiveItem extends Item {
    private final double penaltyMultiplier;

    public ProtectiveItem(String id, String name, int price, String description, double penaltyMultiplier) {
        super(id, name, price, description);
        if (!Double.isFinite(penaltyMultiplier) || penaltyMultiplier < 0 || penaltyMultiplier >= 1) {
            throw new IllegalArgumentException("Protection must reduce the penalty.");
        }
        this.penaltyMultiplier = penaltyMultiplier;
    }

    public double getPenaltyMultiplier() { return penaltyMultiplier; }

    @Override protected ActionResult apply(Inventory inventory, PetApi pet) {
        return inventory.activate(this);
    }
}
