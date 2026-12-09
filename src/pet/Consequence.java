package pet;

/** One comedic, temporary consequence the scientist can inflict on the pet. Immutable. */
public final class Consequence {
    private final String name;
    private final String description;
    private final ConsequenceLevel level;

    public Consequence(String name, String description, ConsequenceLevel level) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Consequence name cannot be empty.");
        if (level == null) throw new IllegalArgumentException("Consequence level is required.");
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        this.level = level;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public ConsequenceLevel getLevel() { return level; }

    @Override
    public String toString() { return name + " [" + level + "]"; }
}
