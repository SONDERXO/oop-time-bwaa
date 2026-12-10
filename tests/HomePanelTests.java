import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.Arrays;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import core.GameManager;
import core.Player;
import core.PlaceholderVisualSystem;
import core.Scientist;
import inventory.Inventory;
import pet.Consequence;
import pet.ConsequenceCatalog;
import pet.ConsequenceLevel;
import pet.Hamster;
import pet.MoodState;
import ui.HomePanel;
import ui.HomeVisuals;
import ui.DamageFlash;
import ui.PixelAssets;

/** Run from the repository root so the relative assets/ paths resolve. Headless-safe. */
public class HomePanelTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void ok(boolean cond, String name) {
        if (cond) { passed++; System.out.println("PASS: " + name); }
        else { failed++; System.out.println("FAIL: " + name); }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        // every mood has a sprite, and every consequence has an overlay
        for (MoodState mood : MoodState.values()) {
            ok(PixelAssets.image(PixelAssets.hamsterSpriteFor(mood.key())) != null, "sprite exists for " + mood);
        }
        ConsequenceCatalog catalog = new ConsequenceCatalog();
        for (ConsequenceLevel level : ConsequenceLevel.values()) {
            for (Consequence c : catalog.getConsequences(level)) {
                String slug = c.getName().toLowerCase().replace(' ', '_');
                ok(PixelAssets.image("assets/pet/consequences/" + slug + "_overlay.png") != null, "overlay exists for " + c.getName());
            }
        }
        for (String f : new String[] {"lab_background", "power_machine_off", "power_machine_on", "enclosure_back", "enclosure_front"}) {
            ok(PixelAssets.image("assets/lab/" + f + ".png") != null, "lab asset exists: " + f);
        }
        for (String mood : new String[] {"happy", "normal", "grumpy"}) {
            ok(PixelAssets.image("assets/pet/hamster_" + mood + "_blink.png") != null, "blink frame exists for " + mood);
        }
        ok(PixelAssets.image("assets/pet/effects/reward_overlay.png") != null, "reward overlay exists");
        BufferedImage bg = PixelAssets.image("assets/lab/lab_background.png");
        ok(bg != null && bg.getWidth() == 320 && bg.getHeight() == 138, "lab background is 320x138 (1280x552 at 4x)");

        // The screen builds and renders in every mood and with a consequence.
        Hamster hamster = new Hamster("Bwaa", 100);
        Inventory inventory = new Inventory();
        GameManager gm = new GameManager(new tasks.TaskManager(), new Player(0), hamster, new Scientist(), inventory, new PlaceholderVisualSystem());
        HomePanel panel = new HomePanel(gm);
        panel.setSize(1280, 552);
        panel.addNotify();
        verifyConsequenceQueue(gm, catalog);
        verifyFailureFeedback();
        SwingUtilities.invokeAndWait(() -> {
            long initialIcons = visibleIcons(panel);
            inventory.addItem("top_hat");
            ok(gm.useItem("top_hat").success, "equip top hat");
            panel.refresh();
            ok(visibleIcons(panel) == initialIcons + 1, "equipped top hat is displayed on Home");
            gm.useItem("top_hat");
            panel.refresh();
            ok(visibleIcons(panel) == initialIcons, "removed top hat is hidden on Home");
        });
        boolean rendered = true;
        try {
            for (int happiness : new int[] {100, 60, 30, 5}) {
                hamster.setHappiness(happiness);
                panel.refresh();
                panel.validate();
                BufferedImage img = new BufferedImage(1280, 552, BufferedImage.TYPE_INT_ARGB);
                panel.paint(img.getGraphics());
            }
            SwingUtilities.invokeAndWait(() -> panel.showConsequence(
                    catalog.getConsequences(ConsequenceLevel.HARD).get(0), 18));
            BufferedImage img = new BufferedImage(1280, 552, BufferedImage.TYPE_INT_ARGB);
            panel.paint(img.getGraphics());
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            rendered = false;
        }
        ok(rendered, "HomePanel renders in every mood and with a consequence");

        // idle animation: step through ten simulated seconds in every mood, with a reward and a consequence mid-way
        boolean animated = true;
        try {
            long t = 1000000L;
            for (int happiness : new int[] {100, 60, 30, 5}) {
                hamster.setHappiness(happiness);
                panel.refresh();
                for (int i = 0; i < 170; i++) {
                    t += 60;
                    if (i == 40) panel.showReward();
                    panel.advanceAnimation(t);
                    BufferedImage img = new BufferedImage(1280, 552, BufferedImage.TYPE_INT_ARGB);
                    panel.paint(img.getGraphics());
                }
            }
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            animated = false;
        }
        ok(animated, "idle animation, reward and shake run without errors in every mood");

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        System.exit(failed > 0 ? 1 : 0);
    }

    private static void verifyConsequenceQueue(GameManager game, ConsequenceCatalog catalog) throws Exception {
        HomePanel panel = new HomePanel(game);
        Consequence first = catalog.getConsequences(ConsequenceLevel.MEDIUM).get(0);
        Consequence missingArt = new Consequence("Missing Art", "Fallback.", ConsequenceLevel.EASY);
        long idleIcons = visibleIcons(panel);
        SwingUtilities.invokeAndWait(() -> {
            panel.setVisible(false);
            panel.addNotify();
            panel.showConsequence(first, 6);
            panel.showConsequence(missingArt, 0);
            ok(!visibleLabel(panel, "-6 HAPPINESS"), "hidden Home keeps consequences queued");
            panel.setVisible(true);
            ok(visibleLabel(panel, "-6 HAPPINESS") && visibleIcons(panel) == idleIcons + 1,
                    "first consequence shows its art and actual happiness loss");
            panel.setVisible(false);
            ok(!visibleLabel(panel, "-6 HAPPINESS"), "leaving Home pauses the active consequence");
            panel.setVisible(true);
            ok(visibleLabel(panel, "-6 HAPPINESS"), "returning to Home replays the interrupted consequence");
        });
        try {
            Thread.sleep(3700);
            SwingUtilities.invokeAndWait(() -> {
                boolean fallbackPlayed = Arrays.stream(panel.getComponents())
                        .filter(javax.swing.JPanel.class::isInstance)
                        .map(javax.swing.JPanel.class::cast)
                        .flatMap(container -> Arrays.stream(container.getComponents()))
                        .anyMatch(component -> component instanceof javax.swing.JTextPane text
                                && text.getText().startsWith("MISSING ART!"));
                ok(fallbackPlayed && !visibleLabel(panel, "-0 HAPPINESS") && visibleIcons(panel) == idleIcons,
                        "next consequence plays without stale art or a zero-loss label");
            });
        } finally {
            SwingUtilities.invokeAndWait(panel::removeNotify);
        }
    }

    private static boolean visibleLabel(HomePanel panel, String text) {
        return Arrays.stream(panel.getComponents())
                .anyMatch(component -> component instanceof JLabel label && label.isVisible() && text.equals(label.getText()));
    }

    private static void verifyFailureFeedback() throws Exception {
        for (ConsequenceLevel level : ConsequenceLevel.values()) {
            HomeVisuals visuals = new HomeVisuals();
            Hamster pet = new Hamster("Bwaa", 100);
            GameManager game = new GameManager(new tasks.TaskManager(), new Player(), pet,
                    new Scientist(), new Inventory(), visuals);
            HomePanel[] panels = new HomePanel[1];
            DamageFlash flash = new DamageFlash();
            int loss = level.getHappinessPenalty();
            SwingUtilities.invokeAndWait(() -> {
                HomePanel home = new HomePanel(game);
                panels[0] = home;
                home.setVisible(false);
                home.addNotify();
                flash.addNotify();
                home.setConsequenceDamageListener(flash::trigger);
                visuals.setConsequenceListener(home::showConsequence);
                LocalDateTime now = LocalDateTime.now();
                game.getTaskManager().createTask(level.getDifficulty(), "Expired task", "", now.minusSeconds(1));
                ok(game.processExpirations(now).size() == 1 && pet.getHappiness() == 100 - loss,
                        level + " expiry applies its happiness penalty");
            });
            SwingUtilities.invokeAndWait(() -> {
                HomePanel home = panels[0];
                ok(!flash.isVisible(), level + " feedback waits until Home opens");
                home.setVisible(true);
                ok(flash.isVisible() && visibleLabel(home, "-" + loss + " HAPPINESS"),
                        level + " shows the red overlay with the actual happiness lost");
                home.removeNotify();
                flash.removeNotify();
            });
        }
    }

    private static long visibleIcons(HomePanel panel) {
        return Arrays.stream(panel.getComponents())
                .filter(component -> component instanceof JLabel label && label.isVisible() && label.getIcon() != null)
                .count();
    }
}
