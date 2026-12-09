package pet;

import core.PetApi;

/**
 * Base class for every pet.
 *
 * Abstraction:   species-specific behaviour is declared abstract and left to subclasses.
 * Encapsulation: happiness and name are private; they only change through validated methods.
 * Inheritance:   concrete pets (e.g. {@link Hamster}) extend this class.
 * Polymorphism:  GameManager uses the {@link PetApi} interface; mood reactions are resolved
 *                by whichever subclass is actually in play.
 */
public abstract class Pet implements PetApi {
    public static final int MIN_HAPPINESS = 0;
    public static final int MAX_HAPPINESS = 100;
    public static final int DEFAULT_HAPPINESS = 100;

    private String name;
    private int happiness;

    protected Pet(String name) {
        this(name, DEFAULT_HAPPINESS);
    }

    protected Pet(String name, int startingHappiness) {
        setName(name);
        this.happiness = clamp(startingHappiness);
    }

    public String getName() { return name; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Pet name cannot be empty.");
        }
        this.name = name.trim();
    }

    @Override public int getHappiness() { return happiness; }

    @Override
    public void restoreHappiness(int amount) {
        if (amount <= 0) return;
        happiness = clamp(happiness + amount);
    }

    @Override
    public void applyPenalty(int amount) {
        if (amount <= 0) return;
        happiness = clamp(happiness - amount);
    }

    /** Sets happiness directly (used by loading saved games). Values are clamped to 0-100. */
    public void setHappiness(int value) { happiness = clamp(value); }

    public MoodState getMood() { return MoodState.fromHappiness(happiness); }

    /** The species name shown in the UI, e.g. "Hamster". */
    public abstract String getSpecies();

    /** A short line describing how this pet reacts while in the given mood. */
    public abstract String getReaction(MoodState mood);

    /** Convenience: the reaction for the pet's current mood. */
    public String getCurrentReaction() { return getReaction(getMood()); }

    private static int clamp(int value) {
        return Math.max(MIN_HAPPINESS, Math.min(MAX_HAPPINESS, value));
    }

    @Override
    public String toString() {
        return getSpecies() + " " + name + " (happiness=" + happiness + ", mood=" + getMood() + ")";
    }
}
