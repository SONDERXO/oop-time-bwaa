package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

import core.ActionResult;
import core.GameManager;
import core.Player;
import inventory.Inventory;
import inventory.Item;
import inventory.ItemType;
import shop.Shop;

public class ShopPanel extends JPanel {
    private final GameManager gm;
    private final Shop shop;
    private final Runnable onChange;
    private String filter = "all";
    private final JPanel grid = new JPanel(new GridLayout(0, 4, 20, 16));

    public ShopPanel(GameManager gm, Shop shop, Runnable onChange) {
        this.gm = gm; this.shop = shop; this.onChange = onChange;
        setLayout(null);
        setBackground(PixelAssets.SLATE);
        setPreferredSize(new Dimension(1280, 552));

        JLabel title = new JLabel("SHOP");
        title.setFont(PixelAssets.FONT_18); title.setForeground(PixelAssets.YELLOW);
        title.setBounds(32, 28, 140, 24); add(title);

        add(tab("ALL", 192, 120)); add(tab("FOOD", 332, 120)); add(tab("PROTECTION", 472, 160)); add(tab("COSMETIC", 652, 140));

        grid.setBackground(PixelAssets.SLATE);
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBounds(32, 84, 1216, 440);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(PixelAssets.SLATE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll);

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
        add(b);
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
        List<Item> items = new ArrayList<Item>();
        for (Item it : shop.listItems()) {
            if ("all".equals(filter) || it.getType().name().toLowerCase().equals(filter)) items.add(it);
        }
        // keep 4 columns layout stable
        grid.setLayout(new GridLayout(0, 4, 20, 16));
        for (final Item it : items) {
            grid.add(card(it));
        }
        // pad empty cells so grid doesn't stretch weirdly
        int rem = (4 - (items.size() % 4)) % 4;
        for (int i=0;i<rem;i++) { JPanel p=new JPanel(); p.setBackground(PixelAssets.SLATE); grid.add(p); }
        grid.revalidate(); grid.repaint();
    }

    private JPanel card(final Item it) {
        JPanel c = new JPanel(null);
        c.setBackground(PixelAssets.NAVY);
        c.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        c.setPreferredSize(new Dimension(280, 220));

        JPanel iconTile = new JPanel(new GridBagLayout());
        iconTile.setBackground(PixelAssets.SLATE);
        iconTile.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 3));
        iconTile.setBounds(100, 16, 72, 72);
        BufferedImage img = PixelAssets.image("assets/items/" + it.getIconName() + ".png");
        if (img != null) iconTile.add(new JLabel(new ImageIcon(PixelAssets.scaleNearest(img, 56, 56))));
        c.add(iconTile);

        JLabel name = new JLabel(it.getName(), SwingConstants.CENTER);
        name.setFont(PixelAssets.FONT_11); name.setForeground(PixelAssets.CLOUD);
        name.setBounds(10, 100, 260, 16); c.add(name);

        JLabel desc = new JLabel(it.getDescription(), SwingConstants.CENTER);
        desc.setFont(PixelAssets.FONT_8); desc.setForeground(PixelAssets.MIST);
        desc.setBounds(10, 124, 260, 14); c.add(desc);

        JLabel price = new JLabel(String.valueOf(it.getPrice()));
        price.setFont(PixelAssets.FONT_12); price.setForeground(PixelAssets.YELLOW);
        price.setBounds(44, 170, 80, 20); c.add(price);
        BufferedImage coin = PixelAssets.image("assets/items/coin.png");
        if (coin != null) { JLabel ic=new JLabel(new ImageIcon(PixelAssets.scaleNearest(coin,20,20))); ic.setBounds(16,168,20,20); c.add(ic); }

        final Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;
        boolean ownedCosmetic = (it.getType() == ItemType.COSMETIC && inv != null && inv.owns(it.getId()));
        JButton buy = new JButton(ownedCosmetic ? "OWNED" : "BUY");
        buy.setFont(PixelAssets.FONT_10);
        buy.setFocusPainted(false);
        buy.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3));
        buy.setBounds(160, 160, 96, 36);
        buy.setOpaque(true);
        if (ownedCosmetic) { buy.setBackground(new Color(0x3B4160)); buy.setForeground(PixelAssets.MIST); buy.setEnabled(false); }
        else { buy.setBackground(PixelAssets.LIME); buy.setForeground(PixelAssets.NAVY); buy.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
        buy.addActionListener(e -> {
            if (!(gm.getPlayer() instanceof Player) || inv == null) {
                JOptionPane.showMessageDialog(this, "Shop not available.", "Shop", JOptionPane.WARNING_MESSAGE); return;
            }
            String prompt = "Buy " + it.getName() + " for " + it.getPrice() + " coins?";
            if (it.getType() == ItemType.FOOD) prompt += "\nFood goes to the tray on Home.";
            int answer = JOptionPane.showConfirmDialog(this, prompt,
                    "Confirm purchase", JOptionPane.OK_CANCEL_OPTION);
            if (answer != JOptionPane.OK_OPTION) return;
            ActionResult r = shop.purchaseItem(it.getId(), (Player) gm.getPlayer(), inv);
            if (!r.success) {
                AudioManager.playFail();
                JOptionPane.showMessageDialog(this, r.message, "Shop", JOptionPane.WARNING_MESSAGE);
                return;
            }
            AudioManager.playBuy();
            if (onChange != null) onChange.run();
            refresh();
        });
        c.add(buy);
        return c;
    }
}
