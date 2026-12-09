package pet;

/** The three severity levels of comedic consequences; each maps to a task difficulty. */
public enum ConsequenceLevel {
    EASY("easy", 8),
    MEDIUM("medium", 12),
    HARD("hard", 18);

    private final String difficulty;
    private final int happinessPenalty;

    ConsequenceLevel(String difficulty, int happinessPenalty) {
        this.difficulty = difficulty;
        this.happinessPenalty = happinessPenalty;
    }

    public String getDifficulty() { return difficulty; }

    /** Base happiness lost when a task of this level is failed. */
    public int getHappinessPenalty() { return happinessPenalty; }

    /** Maps a task difficulty string ("easy", "medium", "hard") to its level. */
    public static ConsequenceLevel fromDifficulty(String difficulty) {
        if (difficulty != null) {
            for (ConsequenceLevel level : values()) {
                if (level.difficulty.equalsIgnoreCase(difficulty.trim())) return level;
            }
        }
        throw new IllegalArgumentException("Unknown task difficulty: " + difficulty);
    }
}
