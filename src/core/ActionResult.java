package core;

public class ActionResult {
    public final boolean success;
    public final String message;
    public final int coinsDelta;
    public final int happinessDelta;
    public final boolean triggeredConsequence;

    public ActionResult(boolean success, String message, int coinsDelta, int happinessDelta, boolean triggeredConsequence) {
        this.success = success;
        this.message = message;
        this.coinsDelta = coinsDelta;
        this.happinessDelta = happinessDelta;
        this.triggeredConsequence = triggeredConsequence;
    }

    public static ActionResult fail(String message) {
        return new ActionResult(false, message, 0, 0, false);
    }
}
