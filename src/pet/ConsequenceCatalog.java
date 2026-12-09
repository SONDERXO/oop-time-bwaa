package pet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Predefined collection of consequences, grouped by severity.
 * A failed task picks one at random from the group matching its difficulty.
 * All consequences are cartoon-style and temporary; the pet is never permanently harmed.
 */
public class ConsequenceCatalog {
    private final Map<ConsequenceLevel, List<Consequence>> byLevel = new EnumMap<ConsequenceLevel, List<Consequence>>(ConsequenceLevel.class);
    private final Random random;

    public ConsequenceCatalog() { this(new Random()); }

    /** A seeded Random can be injected so tests (and replays) are deterministic. */
    public ConsequenceCatalog(Random random) {
        this.random = random == null ? new Random() : random;
        for (ConsequenceLevel level : ConsequenceLevel.values()) {
            byLevel.put(level, new ArrayList<Consequence>());
        }
        loadDefaults();
    }

    private void loadDefaults() {
        add("Water Spray", "A squirt of cold water out of nowhere!", ConsequenceLevel.EASY);
        add("Cream Pie", "A cream pie to the face. Classic.", ConsequenceLevel.EASY);
        add("Loud Buzzer", "A deafening buzzer goes off right next to the hamster.", ConsequenceLevel.EASY);

        add("Spinning Machine", "The hamster is spun around until its eyes swirl.", ConsequenceLevel.MEDIUM);
        add("Spring Launcher", "Boing! Launched into the glass ceiling.", ConsequenceLevel.MEDIUM);
        add("Slime Shower", "A bucket of green slime lands on the hamster.", ConsequenceLevel.MEDIUM);

        add("Temporary Transformation", "The hamster is zapped into something ridiculous for a moment.", ConsequenceLevel.HARD);
        add("Malfunctioning Invention", "The invention goes haywire and sparks fly everywhere.", ConsequenceLevel.HARD);
        add("Soot Explosion", "KABOOM! The hamster is covered in soot, fur sticking up.", ConsequenceLevel.HARD);
    }

    private void add(String name, String description, ConsequenceLevel level) {
        byLevel.get(level).add(new Consequence(name, description, level));
    }

    /** Read-only view of every consequence available at a level. */
    public List<Consequence> getConsequences(ConsequenceLevel level) {
        return Collections.unmodifiableList(byLevel.get(level));
    }

    public Consequence pick(ConsequenceLevel level) {
        List<Consequence> options = byLevel.get(level);
        return options.get(random.nextInt(options.size()));
    }

    /** Picks a consequence for a task difficulty string, matching what {@code Task.getDifficulty()} returns. */
    public Consequence pick(String difficulty) {
        return pick(ConsequenceLevel.fromDifficulty(difficulty));
    }
}
