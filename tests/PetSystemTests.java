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
        eq(0, new Hamster("Bwaa").getHappiness(), "default happiness starts at 0");
        ok(new Hamster("Bwaa").getMood() == MoodState.SULKING, "default mood is sulking");
        Hamster h = new Hamster("Bwaa", 100);
        eq(100, h.getHappiness(), "custom starting happiness is kept");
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

        ok("happy".equals(MoodState.HAPPY.key()) && "sulking".equals(MoodState.SULKING.key()), "mood keys match sprite names");
        ok(MoodState.fromHappiness(100) == MoodState.HAPPY, "mood 100 HAPPY");
        ok(MoodState.fromHappiness(75) == MoodState.HAPPY, "mood 75 HAPPY");
        ok(MoodState.fromHappiness(74) == MoodState.NORMAL, "mood 74 NORMAL");
        ok(MoodState.fromHappiness(50) == MoodState.NORMAL, "mood 50 NORMAL");
        ok(MoodState.fromHappiness(49) == MoodState.GRUMPY, "mood 49 GRUMPY");
        ok(MoodState.fromHappiness(25) == MoodState.GRUMPY, "mood 25 GRUMPY");
        ok(MoodState.fromHappiness(24) == MoodState.SULKING, "mood 24 SULKING");
        ok(MoodState.fromHappiness(0) == MoodState.SULKING, "mood 0 SULKING");

        h.setHappiness(55);
        ok(h.getMood() == MoodState.NORMAL, "pet mood follows happiness");
        ok(h.getCurrentReaction().equals(h.getReaction(MoodState.NORMAL)), "current reaction matches mood");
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
        ok(asBase.getMood() == MoodState.NORMAL, "works through Pet base type");

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
