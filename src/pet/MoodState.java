package pet;

/**
 * Mood bands derived from a pet's happiness (0-100).
 * Other systems (consequences, animations, scientist dialogue) react to the mood
 * instead of re-implementing happiness thresholds themselves.
 */
public enum MoodState {
    HAPPY(70, 100),
    CONTENT(40, 69),
    UPSET(20, 39),
    MISERABLE(0, 19);

    private final int minHappiness;
    private final int maxHappiness;

    MoodState(int minHappiness, int maxHappiness) {
        this.minHappiness = minHappiness;
        this.maxHappiness = maxHappiness;
    }

    public int getMinHappiness() { return minHappiness; }
    public int getMaxHappiness() { return maxHappiness; }

    public static MoodState fromHappiness(int happiness) {
        for (MoodState mood : values()) {
            if (happiness >= mood.minHappiness && happiness <= mood.maxHappiness) return mood;
        }
        return happiness > 100 ? HAPPY : MISERABLE;
    }
}
