import core.PetApi;
import pet.Hamster;
import pet.MoodState;
import pet.Pet;

public class PetSystemTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void ok(boolean cond, String name) {
        if (cond) { passed++; System.out.println("PASS: " + name); }
        else { failed++; System.out.println("FAIL: " + name); }
    }
    private static void eq(int expected, int actual, String name) { ok(expected == actual, name + " (expected=" + expected + " actual=" + actual + ")"); }

    public static void main(String[] args) {
        Hamster h = new Hamster("Bwaa");
        eq(100, h.getHappiness(), "starts at full happiness");
        ok("Hamster".equals(h.getSpecies()), "species");
        ok("Bwaa".equals(h.getName()), "name");

        h.applyPenalty(30);
        eq(70, h.getHappiness(), "penalty lowers happiness");
        h.restoreHappiness(10);
        eq(80, h.getHappiness(), "restore raises happiness");

        h.restoreHappiness(999);
        eq(100, h.getHappiness(), "happiness capped at 100");
        h.applyPenalty(999);
        eq(0, h.getHappiness(), "happiness floored at 0");

        h.restoreHappiness(-5);
        eq(0, h.getHappiness(), "negative restore ignored");
        h.applyPenalty(-5);
        eq(0, h.getHappiness(), "negative penalty ignored");

        h.setHappiness(500);
        eq(100, h.getHappiness(), "setHappiness clamps high");
        h.setHappiness(-20);
        eq(0, h.getHappiness(), "setHappiness clamps low");

        eq(100, new Hamster("A", 250).getHappiness(), "constructor clamps high");
        eq(0, new Hamster("A", -1).getHappiness(), "constructor clamps low");

        ok(MoodState.fromHappiness(100) == MoodState.HAPPY, "mood 100 HAPPY");
        ok(MoodState.fromHappiness(70) == MoodState.HAPPY, "mood 70 HAPPY");
        ok(MoodState.fromHappiness(69) == MoodState.CONTENT, "mood 69 CONTENT");
        ok(MoodState.fromHappiness(40) == MoodState.CONTENT, "mood 40 CONTENT");
        ok(MoodState.fromHappiness(39) == MoodState.UPSET, "mood 39 UPSET");
        ok(MoodState.fromHappiness(20) == MoodState.UPSET, "mood 20 UPSET");
        ok(MoodState.fromHappiness(19) == MoodState.MISERABLE, "mood 19 MISERABLE");
        ok(MoodState.fromHappiness(0) == MoodState.MISERABLE, "mood 0 MISERABLE");

        h.setHappiness(55);
        ok(h.getMood() == MoodState.CONTENT, "pet mood follows happiness");
        ok(h.getCurrentReaction().equals(h.getReaction(MoodState.CONTENT)), "current reaction matches mood");
        for (MoodState m : MoodState.values()) {
            ok(h.getReaction(m) != null && !h.getReaction(m).isEmpty(), "reaction exists for " + m);
        }

        boolean badName = false;
        try { new Hamster("  "); } catch (IllegalArgumentException ex) { badName = true; }
        ok(badName, "reject blank name");
        boolean nullName = false;
        try { new Hamster(null); } catch (IllegalArgumentException ex) { nullName = true; }
        ok(nullName, "reject null name");

        // Polymorphism: usable wherever the PetApi contract is expected (what GameManager depends on).
        PetApi api = new Hamster("Poly", 50);
        api.restoreHappiness(20);
        eq(70, api.getHappiness(), "works through PetApi");
        Pet asBase = (Pet) api;
        ok(asBase.getMood() == MoodState.HAPPY, "works through Pet base type");

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
