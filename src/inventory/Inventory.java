package inventory;

import core.ActionResult;
import core.InventoryApi;
import core.PetApi;
import inventory.CosmeticItem.Slot;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Inventory implements InventoryApi {
    public record Entry(Item item, int quantity) {}

    private final Map<String, Entry> owned = new LinkedHashMap<>();
    private final Map<Slot, CosmeticItem> equipped = new EnumMap<>(Slot.class);
    private ProtectiveItem activeProtection;

    public synchronized List<Entry> listItems() { return List.copyOf(owned.values()); }
    public synchronized Map<Slot, CosmeticItem> getEquippedItems() { return Map.copyOf(equipped); }
    public synchronized ProtectiveItem getActiveProtection() { return activeProtection; }

    public synchronized void addItem(Item item, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Item quantity must be positive.");
        Entry entry = owned.get(item.getId());
        int total = entry == null ? quantity : Math.addExact(entry.quantity(), quantity);
        owned.put(item.getId(), new Entry(entry == null ? item : entry.item(), total));
    }

    public synchronized boolean removeItem(String itemId) {
        Entry entry = owned.get(itemId);
        if (entry == null) return false;
        if (entry.quantity() > 1) {
            owned.put(itemId, new Entry(entry.item(), entry.quantity() - 1));
        } else {
            owned.remove(itemId);
            equipped.values().removeIf(item -> item.getId().equals(itemId));
        }
        return true;
    }

    public synchronized ActionResult useItem(String itemId, PetApi pet) {
        Entry entry = owned.get(itemId);
        if (entry == null) return ActionResult.fail("You do not own that item.");
        return entry.item().apply(this, pet);
    }

    public synchronized ActionResult equipItem(String itemId) {
        Entry entry = owned.get(itemId);
        if (entry == null || !(entry.item() instanceof CosmeticItem cosmetic)) {
            return ActionResult.fail("Choose a cosmetic you own.");
        }
        equipped.put(cosmetic.getSlot(), cosmetic);
        return success("Equipped " + cosmetic.getName() + ".");
    }

    public synchronized ActionResult unequipItem(Slot slot) {
        CosmeticItem item = equipped.remove(slot);
        if (item == null) return ActionResult.fail("That slot is empty.");
        return success("Unequipped " + item.getName() + ".");
    }

    synchronized ActionResult activate(ProtectiveItem protection) {
        if (activeProtection != null) return ActionResult.fail("Protection is already active.");
        removeItem(protection.getId());
        activeProtection = protection;
        return success("Activated " + protection.getName() + " for the next missed task.");
    }

    public synchronized void restoreActiveProtection(ProtectiveItem protection) {
        activeProtection = protection;
    }

    @Override public synchronized double mitigationForNextPenalty() {
        if (activeProtection == null) return 1.0;
        double multiplier = activeProtection.getPenaltyMultiplier();
        activeProtection = null;
        return multiplier;
    }

    private static ActionResult success(String message) {
        return new ActionResult(true, message, 0, 0, false);
    }
}
