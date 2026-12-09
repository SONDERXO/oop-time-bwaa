package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

import core.ActionResult;
import core.GameManager;
import pet.Pet;
import core.Player;
import inventory.CosmeticItem;
import inventory.FoodItem;
import inventory.Inventory;
import inventory.Item;
import inventory.ItemType;
import inventory.ProtectiveItem;
import shop.Shop;

public class InventoryPanel extends JPanel {
    private final GameManager gm;
    private final Shop shop; // for catalog metadata
    private final Runnable onChange;
    private String filter = "all";
    private final JPanel grid = new JPanel(new GridLayout(0, 3, 16, 16));
    private final JPanel equippedPanel = new JPanel(null);

    public InventoryPanel(GameManager gm, Shop shop, Runnable onChange) {
        this.gm = gm; this.shop = shop; this.onChange = onChange;
        setLayout(null);
        setBackground(PixelAssets.SLATE);
        setPreferredSize(new Dimension(1280, 552));

        JLabel title = new JLabel("ITEMS");
        title.setFont(PixelAssets.FONT_18); title.setForeground(PixelAssets.YELLOW);
        title.setBounds(32, 28, 140, 24); add(title);

        add(tab("ALL", 192, 100)); add(tab("FOOD", 312, 100)); add(tab("PROTECTION", 432, 160)); add(tab("COSMETIC", 612, 140));

        grid.setBackground(PixelAssets.SLATE);
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBounds(32, 84, 800, 440);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(PixelAssets.SLATE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll);

        equippedPanel.setBackground(PixelAssets.NAVY);
        equippedPanel.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        equippedPanel.setBounds(856, 72, 392, 452);
        add(equippedPanel);

        refresh();
    }

    private JButton tab(String name, int x, int w) {
        JButton b = new JButton(name);
        b.setBounds(x, 20, w, 40);
        b.setFont(PixelAssets.FONT_10);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        b.setOpaque(true);
        b.putClientProperty("tabName", name.toLowerCase());
        b.addActionListener(e -> { filter = name.toLowerCase(); refreshTabs(); refresh(); });
        return b;
    }

    private void refreshTabs() {
        for (Component c : getComponents()) {
            if (c instanceof JButton && ((JButton)c).getClientProperty("tabName") != null) {
                boolean active = filter.equals(((JButton)c).getClientProperty("tabName"));
                c.setBackground(active ? PixelAssets.LIME : PixelAssets.NAVY);
                c.setForeground(active ? PixelAssets.NAVY : PixelAssets.CLOUD);
            }
        }
    }

    public void refresh() {
        refreshTabs();
        grid.removeAll();
        Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;
        List<Item> items = new ArrayList<Item>();
        for (Item it : shop.listItems()) {
            if (inv != null && inv.owns(it.getId())) {
                if ("all".equals(filter) || it.getType().name().toLowerCase().equals(filter)) items.add(it);
            }
        }
        for (final Item it : items) grid.add(card(it, inv));
        if (items.isEmpty()) {
            JPanel p = new JPanel(new BorderLayout());
            p.setBackground(PixelAssets.SLATE);
            JLabel empty = new JLabel("No items owned yet. Visit the shop!");
            empty.setFont(PixelAssets.FONT_10); empty.setForeground(PixelAssets.MIST);
            empty.setBorder(BorderFactory.createEmptyBorder(20,8,8,8));
            p.add(empty, BorderLayout.NORTH);
            grid.add(p);
        }
        int rem = (3 - (Math.max(1,items.size()) % 3)) % 3;
        // only pad when there are items to keep layout sane
        if (!items.isEmpty()) for (int i=0;i<rem;i++) { JPanel p=new JPanel(); p.setBackground(PixelAssets.SLATE); grid.add(p); }
        grid.revalidate(); grid.repaint();
        refreshEquipped();
    }

    private JPanel card(final Item it, final Inventory inv) {
        boolean equipped = inv != null && inv.isEquipped(it.getId());
        JPanel c = new JPanel(null);
        c.setBackground(PixelAssets.NAVY);
        c.setBorder(BorderFactory.createLineBorder(equipped ? PixelAssets.LIME : PixelAssets.DEEP, 4));
        c.setPreferredSize(new Dimension(240, 220));

        JPanel iconTile = new JPanel(new GridBagLayout());
        iconTile.setBackground(PixelAssets.SLATE);
        iconTile.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 3));
        iconTile.setBounds(80, 16, 72, 72);
        BufferedImage img = PixelAssets.image("assets/items/" + it.getIconName() + ".png");
        if (img != null) iconTile.add(new JLabel(new ImageIcon(PixelAssets.scaleNearest(img, 56, 56))));
        c.add(iconTile);

        JLabel name = new JLabel(it.getName(), SwingConstants.CENTER);
        name.setFont(PixelAssets.FONT_10); name.setForeground(PixelAssets.CLOUD);
        name.setBounds(10, 100, 216, 16); c.add(name);

        String status = equipped ? "EQUIPPED" : ("OWNED x" + (inv == null ? 0 : inv.getCount(it.getId())));
        JLabel own = new JLabel(status, SwingConstants.CENTER);
        own.setFont(PixelAssets.FONT_8); own.setForeground(PixelAssets.MIST);
        own.setBounds(10, 122, 216, 14); c.add(own);

        String action = actionLabel(it, inv);
        JButton btn = PixelAssets.primaryButton(action, 200, 36);
        btn.setBounds(16, 160, 204, 36);
        btn.addActionListener(e -> { AudioManager.playClick(); doAction(it); });
        c.add(btn);
        return c;
    }

    private String actionLabel(Item it, Inventory inv) {
        if (it.getType() == ItemType.FOOD) return "USE";
        if (it.getType() == ItemType.PROTECTION) return "ACTIVATE";
        if (it instanceof CosmeticItem) {
            CosmeticItem c = (CosmeticItem) it;
            boolean equipped = inv != null && inv.isEquipped(it.getId());
            if (equipped) return "REMOVE";
            return c.getSlot() == CosmeticItem.Slot.DECOR ? "PLACE" : "EQUIP";
        }
        return "USE";
    }

    private void doAction(Item it) {
        Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;
        Pet pet = (gm.getPet() instanceof Pet) ? (Pet) gm.getPet() : null;
        if (inv == null) return;

        if (it instanceof FoodItem) {
            if (!inv.owns(it.getId())) return;
            inv.removeOne(it.getId());
            if (pet != null) pet.restoreHappiness(((FoodItem) it).getHappinessRestore());
            JOptionPane.showMessageDialog(this, "Used " + it.getName() + "! +" + ((FoodItem)it).getHappinessRestore() + " happiness.");
        } else if (it instanceof ProtectiveItem) {
            String msg = inv.activateProtection(it.getId());
            JOptionPane.showMessageDialog(this, msg + " (" + it.getName() + " will apply on next penalty.)");
        } else if (it instanceof CosmeticItem) {
            CosmeticItem c = (CosmeticItem) it;
            if (inv.isEquipped(it.getId())) {
                inv.unequip(c.getSlot());
            } else {
                inv.equip(c);
            }
        }
        if (onChange != null) onChange.run();
        refresh();
    }

    private void refreshEquipped() {
        equippedPanel.removeAll();
        Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;

        JLabel t = new JLabel("EQUIPPED");
        t.setFont(PixelAssets.FONT_12); t.setForeground(PixelAssets.LIME);
        t.setBounds(20, 20, 200, 16);
        equippedPanel.add(t);

        // hamster preview
        JLabel preview = new JLabel();
        preview.setBounds(98, 57, 196, 210);
        BufferedImage ham = PixelAssets.image("assets/pet/hamster_happy.png");
        Pet pet = (gm.getPet() instanceof Pet) ? (Pet) gm.getPet() : null;
        if (pet != null) ham = PixelAssets.image(PixelAssets.hamsterSpriteFor(pet.getMood().key()));
        if (ham != null) preview.setIcon(new ImageIcon(PixelAssets.scaleNearest(ham, ham.getWidth() * 14, ham.getHeight() * 14)));
        equippedPanel.add(preview);

        // overlay hat/glasses on preview
        if (inv != null && inv.getEquippedHat() != null) {
            JLabel hat = new JLabel();
            BufferedImage img = PixelAssets.image("assets/items/" + ("top_hat".equals(inv.getEquippedHat()) ? "top_hat.png" : "sunglasses.png"));
            boolean topHat = "top_hat".equals(inv.getEquippedHat());
            int size = topHat ? 80 : 96; // sprite is 14x15 at 14x; hat sits on the head, glasses over the eyes
            if (img != null) { hat.setIcon(new ImageIcon(PixelAssets.scaleNearest(img, size, size))); hat.setBounds(topHat ? 156 : 142, topHat ? 49 : 87, size, size); equippedPanel.add(hat); equippedPanel.setComponentZOrder(hat, 1); }
        }
        if (inv != null && inv.getEquippedGlasses() != null) {
            JLabel gl = new JLabel();
            BufferedImage img = PixelAssets.image("assets/items/sunglasses.png");
            if (img != null) { gl.setIcon(new ImageIcon(PixelAssets.scaleNearest(img, 96, 96))); gl.setBounds(142, 87, 96, 96); equippedPanel.add(gl); equippedPanel.setComponentZOrder(gl, 1); }
        }

        // slots
        int slotY = 320;
        addSlot("HAT", inv == null ? null : inv.getEquippedHat(), 60, slotY);
        addSlot("GLASSES", inv == null ? null : inv.getEquippedGlasses(), 160, slotY);
        addSlot("DECOR", inv == null ? null : inv.getEquippedDecor(), 260, slotY);

        equippedPanel.revalidate(); equippedPanel.repaint();
    }

    private void addSlot(String label, String itemId, int x, int y) {
        JPanel slot = new JPanel(new GridBagLayout());
        slot.setBackground(PixelAssets.SLATE);
        boolean equipped = itemId != null;
        slot.setBorder(BorderFactory.createLineBorder(equipped ? PixelAssets.LIME : PixelAssets.DEEP, 3));
        slot.setBounds(x, y, 72, 72);
        if (equipped) {
            Item it = shop.getItem(itemId);
            if (it != null) {
                BufferedImage img = PixelAssets.image("assets/items/" + it.getIconName() + ".png");
                if (img != null) slot.add(new JLabel(new ImageIcon(PixelAssets.scaleNearest(img, 56, 56))));
            }
        } else {
            // empty marker
            JLabel dot = new JLabel(" "); dot.setForeground(PixelAssets.MIST); slot.add(dot);
        }
        equippedPanel.add(slot);
        JLabel l = new JLabel(label, SwingConstants.CENTER);
        l.setFont(PixelAssets.FONT_8); l.setForeground(PixelAssets.MIST);
        l.setBounds(x - 10, y + 78, 92, 14);
        equippedPanel.add(l);
    }
}
