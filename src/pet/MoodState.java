package pet;

/**
 * Mood bands derived from a pet's happiness (0-100), per the game design
 * (Happy 75-100, Normal 50-74, Grumpy 25-49, Sulking 0-24).
 * Other systems (consequences, animations, scientist dialogue) react to the mood
 * instead of re-implementing happiness thresholds themselves.
 */
public enum MoodState {
    HAPPY(75, 100),
    NORMAL(50, 74),
    GRUMPY(25, 49),
    SULKING(0, 24);

    private final int minHappiness;
    private final int maxHappiness;

    MoodState(int minHappiness, int maxHappiness) {
        this.minHappiness = minHappiness;
        this.maxHappiness = maxHappiness;
    }

    /** Lowercase name used in sprite file names, e.g. "happy" for hamster_happy.png. */
    public String key() { return name().toLowerCase(); }

    public int getMinHappiness() { return minHappiness; }
    public int getMaxHappiness() { return maxHappiness; }

    public static MoodState fromHappiness(int happiness) {
        for (MoodState mood : values()) {
            if (happiness >= mood.minHappiness && happiness <= mood.maxHappiness) return mood;
        }
        return happiness > 100 ? HAPPY : SULKING;
    }
}
