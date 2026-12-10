import java.time.LocalDateTime;

import core.ActionResult;
import pet.Hamster;
import pet.Interaction;
import pet.Petting;
import pet.Playing;

public class InteractionTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void ok(boolean cond, String name) {
        if (cond) { passed++; System.out.println("PASS: " + name); }
        else { failed++; System.out.println("FAIL: " + name); }
    }
    private static void eq(int expected, int actual, String name) { ok(expected == actual, name + " (expected=" + expected + " actual=" + actual + ")"); }

    public static void main(String[] args) {
        LocalDateTime t0 = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

        Hamster h = new Hamster("Bwaa", 50);
        Petting pet = new Petting();
        ActionResult r = pet.perform(h, t0);
        ok(r.success, "petting succeeds");
        eq(52, h.getHappiness(), "petting adds 2");
        eq(2, r.happinessDelta, "result reports delta");

        ActionResult again = pet.perform(h, t0.plusSeconds(30));
        ok(!again.success, "petting blocked during cooldown");
        eq(52, h.getHappiness(), "no gain during cooldown");
        ok(pet.isOnCooldown(t0.plusSeconds(30)), "reports on cooldown");
        ok(pet.secondsUntilReady(t0) == 60 && again.message.contains("0m 30s"),
                "pet cooldown starts at one minute and formats time remaining like Nap");

        ActionResult later = pet.perform(h, t0.plusSeconds(61));
        ok(later.success, "petting works after cooldown");
        eq(54, h.getHappiness(), "second petting adds 2");

        Playing play = new Playing();
        Interaction asBase = play; // polymorphism through the base type
        ok(asBase.perform(h, t0).success, "play succeeds via base type");
        eq(58, h.getHappiness(), "play adds 4");
        ActionResult earlyPlay = play.perform(h, t0.plusMinutes(4));
        ok(!earlyPlay.success && earlyPlay.message.contains("1m 00s"), "play cooldown displays whole minutes with padded seconds");
        ok(play.perform(h, t0.plusMinutes(6)).success, "play works after its cooldown");

        Hamster full = new Hamster("Full", 100);
        ActionResult fullResult = new Petting().perform(full, t0);
        ok(!fullResult.success, "no interaction at max happiness");
        ok(!new Petting().isOnCooldown(t0), "failed attempt does not start cooldown");

        Hamster near = new Hamster("Near", 99);
        Petting p2 = new Petting();
        ActionResult nearResult = p2.perform(near, t0);
        ok(nearResult.success, "interaction works near max");
        eq(100, near.getHappiness(), "happiness capped at 100");
        eq(1, nearResult.happinessDelta, "delta reflects actual gain");

        ok(!new Petting().perform(null, t0).success, "null pet rejected");

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
