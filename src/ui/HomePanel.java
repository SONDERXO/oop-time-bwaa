package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

import core.GameManager;
import pet.Pet;
import core.Scientist;
import inventory.Inventory;

public class HomePanel extends JPanel {
    private final GameManager gm;
    private final JLabel hamsterLabel = new JLabel();
    private final JLabel scientistLabel = new JLabel();
    private final JLabel bubbleText = new JLabel();
    private final JPanel bubble;
    private final JLabel decorLabel = new JLabel();
    private final JLabel hatLabel = new JLabel();

    public HomePanel(GameManager gm) {
        this.gm = gm;
        setLayout(null);
        setBackground(PixelAssets.SLATE);
        setPreferredSize(new Dimension(1280, 552));

        // floor
        JPanel floor = new JPanel();
        floor.setBackground(PixelAssets.DEEP);
        floor.setBorder(BorderFactory.createMatteBorder(4, 0, 0, 0, PixelAssets.OUTLINE));
        floor.setBounds(0, 468, 1280, 84);
        add(floor);

        // machine
        JPanel machine = new JPanel(null);
        machine.setBackground(PixelAssets.PURPLE);
        machine.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 6));
        machine.setBounds(64, 186, 220, 282);
        JPanel window = new JPanel();
        window.setBackground(PixelAssets.LIME);
        window.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 6));
        window.setBounds(55, 36, 110, 64);
        JPanel bar = new JPanel();
        bar.setBackground(PixelAssets.OUTLINE);
        bar.setBounds(40, 128, 140, 20);
        JLabel power = new JLabel("POWER", SwingConstants.CENTER);
        power.setFont(PixelAssets.FONT_10);
        power.setForeground(PixelAssets.CLOUD);
        power.setBounds(0, 168, 220, 20);
        machine.add(window); machine.add(bar); machine.add(power);
        add(machine);

        // enclosure
        JPanel enclosure = new JPanel(null);
        enclosure.setBackground(new Color(127, 208, 240, 40));
        enclosure.setBorder(BorderFactory.createLineBorder(PixelAssets.GLASS, 8));
        enclosure.setBounds(340, 48, 540, 420);
        JPanel shine = new JPanel();
        shine.setBackground(new Color(255,255,255, 50));
        shine.setBounds(28, 32, 16, 120);
        enclosure.add(shine);
        JPanel bedding = new JPanel();
        bedding.setBackground(new Color(0xC9A66B));
        bedding.setBounds(0, 356, 524, 56);
        enclosure.add(bedding);
        JPanel bed = new JPanel();
        bed.setBackground(new Color(0xF29AA8));
        bed.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4));
        bed.setBounds(36, 316, 120, 40);
        enclosure.add(bed);
        JPanel bowl = new JPanel();
        bowl.setBackground(PixelAssets.ORANGE);
        bowl.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4));
        bowl.setBounds(420, 332, 64, 24);
        enclosure.add(bowl);

        decorLabel.setBounds(420, 300, 80, 80);
        enclosure.add(decorLabel);

        hamsterLabel.setBounds(150, 140, 224, 224);
        enclosure.add(hamsterLabel);
        hatLabel.setBounds(215, 120, 84, 84); // overlay on hamster head (scaled 8x8*10.5ish -> 84)
        enclosure.add(hatLabel);
        add(enclosure);

        // scientist
        scientistLabel.setBounds(1000, 276, 128, 192);
        add(scientistLabel);

        // speech bubble
        bubble = new JPanel(new BorderLayout());
        bubble.setBackground(new Color(0xF4F4FA));
        bubble.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4), BorderFactory.createEmptyBorder(12,12,12,12)));
        bubble.setBounds(920, 96, 300, 90);
        bubbleText.setForeground(PixelAssets.NAVY);
        bubbleText.setFont(PixelAssets.FONT_10);
        bubbleText.setText("<html>Excellent! My machine lives another day!</html>");
        bubble.add(bubbleText, BorderLayout.CENTER);
        add(bubble);

        refresh();
    }

    public void refresh() {
        Pet pet = (gm.getPet() instanceof Pet) ? (Pet) gm.getPet() : null;
        String mood = pet == null ? "happy" : pet.getMood().key();
        setScaledIcon(hamsterLabel, PixelAssets.hamsterSpriteFor(mood), 14);

        Scientist sci = (gm.getScientist() instanceof Scientist) ? (Scientist) gm.getScientist() : null;
        String smood = "neutral";
        // choose scientist mood based on last message heuristic
        if (sci != null) {
            String msg = sci.getLastMessage().toLowerCase();
            if (msg.contains("excellent") || msg.contains("brilliant") || msg.contains("success") || msg.contains("productivity")) smood = "excited";
            else if (msg.contains("no") || msg.contains("failure") || msg.contains("yikes") || msg.contains("not amused")) smood = "frustrated";
        }
        setScaledIcon(scientistLabel, PixelAssets.scientistSpriteFor(smood), 8);
        if (sci != null) bubbleText.setText("<html>" + escape(sci.getLastMessage()) + "</html>");

        // decor & hat overlay from inventory
        Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;
        hatLabel.setIcon(null);
        decorLabel.setIcon(null);
        if (inv != null) {
            if (inv.getEquippedDecor() != null) {
                String d = inv.getEquippedDecor();
                String path = "assets/items/" + ("pet_bed".equals(d) ? "pet_bed.png" : "rubber_duck.png");
                setScaledIcon(decorLabel, path, 10);
            }
            if (inv.getEquippedHat() != null) {
                String h = inv.getEquippedHat();
                String path = "assets/items/" + ("top_hat".equals(h) ? "top_hat.png" : "sunglasses.png");
                // position differs slightly
                if ("sunglasses".equals(h)) { hatLabel.setBounds(230, 175, 84, 84); }
                else { hatLabel.setBounds(215, 110, 84, 84); }
                setScaledIcon(hatLabel, path, 10);
            }
        }
        revalidate();
        repaint();
    }

    private void setScaledIcon(JLabel label, String path, int scale) {
        BufferedImage img = PixelAssets.image(path);
        if (img == null) { label.setIcon(null); return; }
        label.setIcon(new ImageIcon(PixelAssets.scaleNearest(img, img.getWidth() * scale, img.getHeight() * scale)));
    }

    private String escape(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
}
