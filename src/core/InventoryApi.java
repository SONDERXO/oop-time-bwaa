package core;
public interface InventoryApi {
    /**
     * Consumes any active protection and returns the fraction of the penalty to apply.
     * Zero also skips the consequence.
     */
    double mitigationForNextPenalty();
}
