package inventory;

public class ProtectiveItem extends Item {
    public enum ProtectionKind { HALF_NEXT, BLOCK_NEXT }

    private final ProtectionKind kind;

    public ProtectiveItem(String id, String name, String description, int price, String iconName, ProtectionKind kind) {
        super(id, name, description, price, ItemType.PROTECTION, iconName);
        this.kind = kind;
    }

    public ProtectionKind getKind() { return kind; }

    /** Returns mitigation multiplier for next penalty (1.0 none, 0.5 half, 0 block) and is consumed by inventory logic. */
    public double mitigationMultiplier() {
        return kind == ProtectionKind.BLOCK_NEXT ? 0.0 : 0.5;
    }
}
