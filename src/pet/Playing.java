package pet;

import java.time.Duration;

/** Playtime: bigger happiness gain, longer cooldown. */
public class Playing extends Interaction {
    @Override public String getName() { return "Play"; }
    @Override public int getHappinessGain() { return 4; }
    @Override public Duration getCooldown() { return Duration.ofMinutes(5); }
    @Override protected String getSuccessMessage(Pet pet) { return pet.getName() + " races around the enclosure having the time of its life!"; }
}
