import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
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
import shop.Shop;
import ui.HomePanel;
import ui.HomeVisuals;
import ui.InventoryPanel;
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
            verifyNapAnimation(Shop.PET_BED_ID, 5, 224);
            verifyNapAnimation(Shop.SLEEPING_POD_ID, 8, 252);
            verifyFoodDrag();
            verifyFullHappinessCue();
        });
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
            SwingUtilities.invokeAndWait(() -> {
                for (int happiness : new int[] {100, 60, 30, 5}) {
                    hamster.setHappiness(happiness);
                    panel.refresh();
                    panel.validate();
                    BufferedImage img = new BufferedImage(1280, 552, BufferedImage.TYPE_INT_ARGB);
                    panel.paint(img.getGraphics());
                }
                panel.showConsequence(catalog.getConsequences(ConsequenceLevel.HARD).get(0), 18);
                BufferedImage img = new BufferedImage(1280, 552, BufferedImage.TYPE_INT_ARGB);
                panel.paint(img.getGraphics());
            });
        } catch (Exception ex) {
            ex.printStackTrace();
            rendered = false;
        }
        ok(rendered, "HomePanel renders in every mood and with a consequence");

        // idle animation: step through ten simulated seconds in every mood, with a reward and a consequence mid-way
        boolean animated = true;
        try {
            SwingUtilities.invokeAndWait(() -> {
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
            });
        } catch (Exception ex) {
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
        SwingUtilities.invokeAndWait(() -> {
            DamageFlash flash = new DamageFlash();
            flash.addNotify();
            flash.triggerFailure();
            ok(flash.isVisible(), "zero-happiness failure can show a window-wide cue");
            flash.removeNotify();
        });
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

    private static void verifyNapAnimation(String itemId, int gain, int furnitureWidth) {
        Inventory inventory = new Inventory();
        inventory.addItem(itemId);
        inventory.equipItem(itemId);
        GameManager game = new GameManager(new tasks.TaskManager(), new Player(), new Hamster("Bwaa", 80),
                new Scientist(), inventory, new PlaceholderVisualSystem());
        HomePanel home = new HomePanel(game);
        JButton nap = Arrays.stream(home.getComponents()).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(button -> ("NAP +" + gain).equals(button.getText())).findFirst().orElseThrow();
        JLabel hamster = Arrays.stream(home.getComponents()).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(label -> "Click to pet Bwaa".equals(label.getToolTipText())).findFirst().orElseThrow();
        JLabel furniture = Arrays.stream(home.getComponents()).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(label -> label.isVisible() && label.getIcon() != null && label.getIcon().getIconWidth() == furnitureWidth)
                .findFirst().orElseThrow();
        Rectangle idle = hamster.getBounds();
        long beforeClick = System.currentTimeMillis();
        nap.doClick(0);
        long afterClick = System.currentTimeMillis();

        home.advanceAnimation(afterClick + 800);
        Icon firstPose = hamster.getIcon();
        Rectangle sleeping = hamster.getBounds();
        ok(firstPose != null && firstPose.getIconWidth() == idle.width && firstPose.getIconHeight() == idle.height
                && sleeping.getCenterX() == furniture.getBounds().getCenterX()
                && sleeping.getMaxY() == furniture.getBounds().getMaxY() - 56,
                itemId + " nap keeps the normal sprite scale and rests on the mattress");
        if (Shop.SLEEPING_POD_ID.equals(itemId)) {
            ok(Arrays.stream(home.getComponents()).anyMatch(component -> component instanceof JLabel label
                    && label != furniture && label.isVisible() && label.getBounds().equals(furniture.getBounds())
                    && home.getComponentZOrder(label) < home.getComponentZOrder(hamster)), "pod canopy closes in front of the hamster");
        }
        home.advanceAnimation(afterClick + 1520);
        ok(hamster.getIcon() != firstPose && hamster.getBounds().equals(sleeping),
                "breathing switches pose while the hamster stays anchored to the bed");
        home.advanceAnimation(beforeClick + 4900);
        ok("NAPPING...".equals(nap.getText()), "nap animation is still running just before five seconds");
        home.advanceAnimation(afterClick + 5010);
        ok(nap.getText().matches("NAP \\d+m \\d+s") && !nap.isEnabled()
                        && hamster.getX() == idle.x && game.getPet().getHappiness() == 80 + gain,
                "hamster returns after five seconds and the nap button shows its cooldown");
    }

    private static void verifyFoodDrag() {
        Inventory inventory = new Inventory();
        inventory.addItem("helmet");
        Player player = new Player(100);
        Shop shop = new Shop();
        Hamster pet = new Hamster("Bwaa", 30);
        GameManager game = new GameManager(new tasks.TaskManager(), player, pet,
                new Scientist(), inventory, new PlaceholderVisualSystem());
        HomePanel home = new HomePanel(game);
        shop.purchaseItem(Shop.SNACK_ID, player, inventory);
        shop.purchaseItem(Shop.FAVORITE_FOOD_ID, player, inventory);
        home.refresh();
        JLabel snack = foodSlot(home, "Snack x1");
        JLabel favorite = foodSlot(home, "Favorite Food x1");
        InventoryPanel items = new InventoryPanel(game, shop, null);
        JScrollPane itemsScroll = Arrays.stream(items.getComponents()).filter(JScrollPane.class::isInstance)
                .map(JScrollPane.class::cast).findFirst().orElseThrow();
        JPanel itemsGrid = (JPanel) itemsScroll.getViewport().getView();
        List<String> itemNames = Arrays.stream(itemsGrid.getComponents()).filter(JPanel.class::isInstance).map(JPanel.class::cast)
                .flatMap(card -> Arrays.stream(card.getComponents())).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .map(JLabel::getText).toList();
        ok(itemNames.contains("Protective Helmet") && !itemNames.contains("Snack") && !itemNames.contains("Favorite Food"),
                "purchased food appears in the Home tray and only gear appears in Items");
        JLabel hamster = Arrays.stream(home.getComponents()).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(label -> "Click to pet Bwaa".equals(label.getToolTipText())).findFirst().orElseThrow();
        Point mouth = new Point(hamster.getX() + 98, hamster.getY() + 112);
        dragFood(home, snack, new Point(hamster.getX() + 98, hamster.getY() + 175));
        ok(pet.getHappiness() == 30 && inventory.owns(Shop.SNACK_ID), "dropping food away from the mouth keeps the item");
        dragFood(home, snack, mouth);
        ok(pet.getHappiness() == 45 && !inventory.owns(Shop.SNACK_ID) && "Snack x0".equals(snack.getText()),
                "dragging a Snack to the mouth consumes it and restores its usual happiness");
        dragFood(home, favorite, mouth);
        ok(pet.getHappiness() == 80 && !inventory.owns(Shop.FAVORITE_FOOD_ID) && "Favorite Food x0".equals(favorite.getText()),
                "dragging Favorite Food to the mouth consumes it and updates the tray");
        shop.purchaseItem(Shop.SNACK_ID, player, inventory);
        home.refresh();
        Object feed = snack.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke("released ENTER"));
        snack.getActionMap().get(feed).actionPerformed(new ActionEvent(snack, ActionEvent.ACTION_PERFORMED, "feed"));
        ok(pet.getHappiness() == 95 && "Snack x0".equals(snack.getText()), "a focused food slot supports keyboard feeding");
    }

    private static JLabel foodSlot(HomePanel home, String text) {
        return Arrays.stream(home.getComponents()).filter(JPanel.class::isInstance).map(JPanel.class::cast)
                .flatMap(panel -> Arrays.stream(panel.getComponents())).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(label -> text.equals(label.getText())).findFirst().orElseThrow();
    }

    private static void dragFood(HomePanel home, JLabel slot, Point drop) {
        Point point = SwingUtilities.convertPoint(home, drop, slot);
        long now = System.currentTimeMillis();
        slot.dispatchEvent(new MouseEvent(slot, MouseEvent.MOUSE_PRESSED, now, MouseEvent.BUTTON1_DOWN_MASK,
                10, 10, 1, false, MouseEvent.BUTTON1));
        slot.dispatchEvent(new MouseEvent(slot, MouseEvent.MOUSE_DRAGGED, now, MouseEvent.BUTTON1_DOWN_MASK,
                point.x, point.y, 0, false, MouseEvent.NOBUTTON));
        slot.dispatchEvent(new MouseEvent(slot, MouseEvent.MOUSE_RELEASED, now, 0,
                point.x, point.y, 1, false, MouseEvent.BUTTON1));
    }

    private static void verifyFullHappinessCue() {
        Inventory inventory = new Inventory();
        inventory.addItem(Shop.SLEEPING_POD_ID);
        inventory.equipItem(Shop.SLEEPING_POD_ID);
        inventory.addItem(Shop.SNACK_ID);
        Hamster pet = new Hamster("Bwaa", 100);
        GameManager game = new GameManager(new tasks.TaskManager(), new Player(), pet,
                new Scientist(), inventory, new PlaceholderVisualSystem());
        HomePanel home = new HomePanel(game);
        JLabel hamster = Arrays.stream(home.getComponents()).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(label -> "Click to pet Bwaa".equals(label.getToolTipText())).findFirst().orElseThrow();
        JLabel snack = foodSlot(home, "Snack x1");
        JComponent cue = Arrays.stream(home.getComponents()).filter(JComponent.class::isInstance).map(JComponent.class::cast)
                .filter(component -> Arrays.stream(component.getComponents()).anyMatch(child -> child instanceof JLabel label
                        && "MAX HAPPINESS".equals(label.getText()))).findFirst().orElseThrow();
        List<Runnable> attempts = List.of(
                () -> hamster.dispatchEvent(new MouseEvent(hamster, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
                        0, 10, 10, 1, false, MouseEvent.BUTTON1)),
                () -> clickButton(home, "PET FULL"),
                () -> clickButton(home, "PLAY FULL"),
                () -> clickButton(home, "NAP FULL"),
                () -> dragFood(home, snack, new Point(hamster.getX() + 98, hamster.getY() + 112)));
        for (Runnable attempt : attempts) {
            attempt.run();
            ok(cue.isVisible() && cue.getY() < hamster.getY(), "full interaction shows a cue above the hamster");
            home.advanceAnimation(System.currentTimeMillis() + 2300);
            ok(!cue.isVisible(), "full happiness cue clears after the animation");
        }
        ok(pet.getHappiness() == 100 && inventory.owns(Shop.SNACK_ID) && game.getLastNapAt() == null,
                "full happiness cue consumes no food and starts no nap cooldown");
        pet.applyPenalty(10);
        home.refresh();
        clickButton(home, "PET +2");
        ok(pet.getHappiness() == 92, "petting at full happiness does not start a cooldown");
    }

    private static void clickButton(HomePanel home, String text) {
        Arrays.stream(home.getComponents()).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(button -> text.equals(button.getText())).findFirst().orElseThrow().doClick(0);
    }

    private static long visibleIcons(HomePanel panel) {
        return Arrays.stream(panel.getComponents())
                .filter(component -> component instanceof JLabel label && label.isVisible() && label.getIcon() != null)
                .count();
    }
}
