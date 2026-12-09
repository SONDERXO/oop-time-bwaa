import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import pet.Consequence;
import pet.ConsequenceCatalog;
import pet.ConsequenceLevel;

public class ConsequenceTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void ok(boolean cond, String name) {
        if (cond) { passed++; System.out.println("PASS: " + name); }
        else { failed++; System.out.println("FAIL: " + name); }
    }

    public static void main(String[] args) {
        ok(ConsequenceLevel.fromDifficulty("easy") == ConsequenceLevel.EASY, "easy maps to EASY");
        ok(ConsequenceLevel.fromDifficulty("Medium") == ConsequenceLevel.MEDIUM, "case-insensitive medium");
        ok(ConsequenceLevel.fromDifficulty(" hard ") == ConsequenceLevel.HARD, "trimmed hard");
        ok(ConsequenceLevel.EASY.getHappinessPenalty() == 5, "easy penalty 5");
        ok(ConsequenceLevel.MEDIUM.getHappinessPenalty() == 10, "medium penalty 10");
        ok(ConsequenceLevel.HARD.getHappinessPenalty() == 15, "hard penalty 15");

        boolean bad = false;
        try { ConsequenceLevel.fromDifficulty("impossible"); } catch (IllegalArgumentException ex) { bad = true; }
        ok(bad, "unknown difficulty rejected");
        bad = false;
        try { ConsequenceLevel.fromDifficulty(null); } catch (IllegalArgumentException ex) { bad = true; }
        ok(bad, "null difficulty rejected");

        ConsequenceCatalog catalog = new ConsequenceCatalog(new Random(42));
        for (ConsequenceLevel level : ConsequenceLevel.values()) {
            ok(catalog.getConsequences(level).size() == 3, level + " has 3 consequences");
        }

        for (ConsequenceLevel level : ConsequenceLevel.values()) {
            boolean allMatch = true;
            Set<String> seen = new HashSet<String>();
            for (int i = 0; i < 200; i++) {
                Consequence c = catalog.pick(level);
                if (c.getLevel() != level) allMatch = false;
                seen.add(c.getName());
            }
            ok(allMatch, level + " picks only come from its own level");
            ok(seen.size() == 3, level + " eventually picks every consequence");
        }

        ok(catalog.pick("hard").getLevel() == ConsequenceLevel.HARD, "pick by difficulty string");

        // Determinism with the same seed
        ConsequenceCatalog a = new ConsequenceCatalog(new Random(7));
        ConsequenceCatalog b = new ConsequenceCatalog(new Random(7));
        boolean same = true;
        for (int i = 0; i < 20; i++) {
            if (!a.pick(ConsequenceLevel.MEDIUM).getName().equals(b.pick(ConsequenceLevel.MEDIUM).getName())) same = false;
        }
        ok(same, "same seed gives same sequence");

        boolean readOnly = false;
        try { catalog.getConsequences(ConsequenceLevel.EASY).clear(); } catch (UnsupportedOperationException ex) { readOnly = true; }
        ok(readOnly, "catalog view is read-only");

        boolean badName = false;
        try { new Consequence(" ", "d", ConsequenceLevel.EASY); } catch (IllegalArgumentException ex) { badName = true; }
        ok(badName, "reject blank consequence name");

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
