package pet;

import java.time.Duration;

/** A gentle pat: small happiness gain, short cooldown. */
public class Petting extends Interaction {
    @Override public String getName() { return "Pet"; }
    @Override public int getHappinessGain() { return 2; }
    @Override public Duration getCooldown() { return Duration.ofMinutes(1); }
    @Override protected String getSuccessMessage(Pet pet) { return pet.getName() + " leans into the pat and squeaks happily."; }
}
