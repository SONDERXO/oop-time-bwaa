package pet;

import java.time.Duration;
import java.time.LocalDateTime;

import core.ActionResult;

/**
 * A basic way for the player to care for the pet (petting, playing, ...).
 * Each interaction restores a little happiness and has a cooldown, so spamming it
 * cannot cancel out the consequences of failed tasks.
 *
 * Abstraction:   the template method {@link #perform} owns the rules (cooldown, full-happiness check).
 * Polymorphism:  subclasses supply their own name, gain, cooldown and message.
 * Encapsulation: the last-used time is private and only updated by {@link #perform}.
 */
public abstract class Interaction {
    private LocalDateTime lastUsed;

    public abstract String getName();
    public abstract int getHappinessGain();
    public abstract Duration getCooldown();
    protected abstract String getSuccessMessage(Pet pet);

    public boolean isOnCooldown(LocalDateTime now) {
        if (lastUsed == null) return false;
        if (now == null) now = LocalDateTime.now();
        return now.isBefore(lastUsed.plus(getCooldown()));
    }

    /** Seconds left before this interaction can be used again (0 if ready). */
    public long secondsUntilReady(LocalDateTime now) {
        if (!isOnCooldown(now)) return 0;
        if (now == null) now = LocalDateTime.now();
        return Duration.between(now, lastUsed.plus(getCooldown())).getSeconds() + 1;
    }

    public ActionResult perform(Pet pet) { return perform(pet, LocalDateTime.now()); }

    public ActionResult perform(Pet pet, LocalDateTime now) {
        if (pet == null) return ActionResult.fail("No pet to interact with.");
        if (now == null) now = LocalDateTime.now();
        if (pet.getHappiness() >= Pet.MAX_HAPPINESS) {
            return ActionResult.fail(pet.getName() + " is already as happy as can be!");
        }
        if (isOnCooldown(now)) {
            return ActionResult.fail(getName() + " is on cooldown (" + secondsUntilReady(now) + "s left).");
        }
        int before = pet.getHappiness();
        pet.restoreHappiness(getHappinessGain());
        lastUsed = now;
        return new ActionResult(true, getSuccessMessage(pet), 0, pet.getHappiness() - before, false);
    }
}
