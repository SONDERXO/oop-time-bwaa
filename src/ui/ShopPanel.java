package ui;

import core.ActionResult;
import core.GameManager;
import inventory.Item;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

public final class ShopPanel extends JPanel {
    private final GameManager game;
    private final JLabel balance = new JLabel();
    private final JLabel message = new JLabel(" ");
    private final Map<Item, JButton> purchaseButtons = new LinkedHashMap<>();

    public ShopPanel(GameManager game, Runnable onChange) {
        super(new BorderLayout(8, 8));
        this.game = game;
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        add(balance, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(0, 3, 8, 8));
        for (Item item : game.getShop().listItems()) {
            JPanel card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder(item.getName()), BorderFactory.createEmptyBorder(4, 8, 8, 8)));
            JLabel icon = new JLabel(ItemIcons.forItem(item));
            icon.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(icon);
            card.add(new JLabel(item.getDescription()));
            JButton buy = new JButton("Buy for " + item.getPrice() + " coins");
            purchaseButtons.put(item, buy);
            buy.addActionListener(event -> {
                int answer = JOptionPane.showConfirmDialog(this,
                        "Buy " + item.getName() + " for " + item.getPrice() + " coins?",
                        "Confirm purchase", JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) return;
                ActionResult result = game.getShop().purchaseItem(item.getId());
                message.setText(result.message);
                if (result.success) onChange.run();
                refresh();
            });
            card.add(buy);
            cards.add(card);
        }
        JScrollPane scroll = new JScrollPane(cards);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        refresh();
    }

    public void refresh() {
        int coins = game.getPlayer().getCoins();
        balance.setText("Balance: " + coins + " coins");
        purchaseButtons.forEach((item, button) -> button.setEnabled(coins >= item.getPrice()));
    }
}
