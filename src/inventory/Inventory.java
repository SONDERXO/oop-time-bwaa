package inventory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import core.InventoryApi;
import shop.Shop;

public class Inventory implements InventoryApi {
    private final Map<String, Integer> ownedCounts = new LinkedHashMap<String, Integer>();
    private String activeProtectionId = null; // id of armed protective item
    private String equippedHat = null;
    private String equippedGlasses = null;
    private String equippedDecor = null;
    private String equippedBackground = null;

    public void addItem(String itemId) { addItem(itemId, 1); }
    public void addItem(String itemId, int count) {
        if (itemId == null || count <= 0) return;
        ownedCounts.put(itemId, Math.addExact(getCount(itemId), count));
    }

    public boolean removeOne(String itemId) {
        int c = getCount(itemId);
        if (c <= 0) return false;
        if (c == 1) {
            ownedCounts.remove(itemId);
            if (itemId.equals(activeProtectionId)) activeProtectionId = null;
            if (itemId.equals(equippedHat)) equippedHat = null;
            if (itemId.equals(equippedGlasses)) equippedGlasses = null;
            if (itemId.equals(equippedDecor)) equippedDecor = null;
            if (itemId.equals(equippedBackground)) equippedBackground = null;
        } else {
            ownedCounts.put(itemId, c - 1);
        }
        return true;
    }

    public int getCount(String itemId) {
        Integer v = ownedCounts.get(itemId);
        return v == null ? 0 : v.intValue();
    }

    public boolean owns(String itemId) { return getCount(itemId) > 0; }

    public List<String> getOwnedItemIds() { return new ArrayList<String>(ownedCounts.keySet()); }
    public Map<String,Integer> getOwnedCountsSnapshot() { return new LinkedHashMap<String,Integer>(ownedCounts); }

    public String getActiveProtectionId() { return activeProtectionId; }

    public String activateProtection(String itemId) {
        if (!owns(itemId)) return "You don't own this item.";
        if (!(Shop.findItem(itemId) instanceof ProtectiveItem)) return "This item does not provide protection.";
        activeProtectionId = itemId;
        return "Protection armed.";
    }

    public void clearActiveProtection() { activeProtectionId = null; }

    @Override
    public double mitigationForNextPenalty() {
        if (activeProtectionId == null) return 1.0;
        String id = activeProtectionId;
        // consume one
        activeProtectionId = null;
        removeOne(id);
        return Shop.findItem(id) instanceof ProtectiveItem item ? item.mitigationMultiplier() : 1.0;
    }

    // cosmetics / decor
    public String getEquippedHat() { return equippedHat; }
    public String getEquippedGlasses() { return equippedGlasses; }
    public String getEquippedDecor() { return equippedDecor; }
    public String getEquippedBackground() { return equippedBackground; }

    public void equip(CosmeticItem item) {
        if (item == null || !owns(item.getId())) return;
        switch (item.getSlot()) {
            case HAT: equippedHat = item.getId(); break;
            case GLASSES: equippedGlasses = item.getId(); break;
            case DECOR: equippedDecor = item.getId(); break;
            case BACKGROUND: equippedBackground = item.getId(); break;
        }
    }

    public boolean equipItem(String itemId) {
        if (!(Shop.findItem(itemId) instanceof CosmeticItem item) || !owns(itemId)) return false;
        equip(item);
        return true;
    }

    public void unequip(CosmeticItem.Slot slot) {
        if (slot == null) return;
        switch (slot) {
            case HAT: equippedHat = null; break;
            case GLASSES: equippedGlasses = null; break;
            case DECOR: equippedDecor = null; break;
            case BACKGROUND: equippedBackground = null; break;
        }
    }

    public boolean isEquipped(String itemId) {
        if (itemId == null) return false;
        return itemId.equals(equippedHat) || itemId.equals(equippedGlasses)
                || itemId.equals(equippedDecor) || itemId.equals(equippedBackground);
    }

    // for save/load
    public void setOwnedCounts(Map<String,Integer> counts) {
        ownedCounts.clear();
        if (counts == null) return;
        for (Map.Entry<String,Integer> e : counts.entrySet()) {
            if (e.getKey() != null && e.getValue() != null && e.getValue().intValue() > 0) {
                ownedCounts.put(e.getKey(), e.getValue());
            }
        }
    }
    public void setActiveProtectionId(String id) { this.activeProtectionId = id; }
    public void setEquippedHat(String v) { this.equippedHat = v; }
    public void setEquippedGlasses(String v) { this.equippedGlasses = v; }
    public void setEquippedDecor(String v) { this.equippedDecor = v; }
}
