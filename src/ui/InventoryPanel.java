package ui;

import core.ActionResult;
import core.GameManager;
import inventory.CosmeticItem;
import inventory.Inventory;
import inventory.Inventory.Entry;
import inventory.Item;
import inventory.ProtectiveItem;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.*;

public final class InventoryPanel extends JPanel {
    private final Inventory inventory;
    private final DefaultListModel<Entry> items = new DefaultListModel<>();
    private final JList<Entry> list = new JList<>(items);
    private final JLabel protection = new JLabel();
    private final JLabel message = new JLabel(" ");
    private final JButton use = new JButton("Use");
    private final JButton equip = new JButton("Equip");
    private final JButton unequip = new JButton("Unequip");
    private final JButton remove = new JButton("Remove one");

    public InventoryPanel(GameManager game, Runnable onChange) {
        super(new BorderLayout(8, 8));
        inventory = (Inventory) game.getInventory();
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        add(protection, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                     boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                Entry entry = (Entry) value;
                Item item = entry.item();
                setIcon(ItemIcons.forItem(item));
                setText(item.getName() + " ×" + entry.quantity() + (isEquipped(item) ? " (equipped)" : "")
                        + "   " + item.getDescription());
                return this;
            }
        });
        add(new JScrollPane(list), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton button : new JButton[] {use, equip, unequip, remove}) buttons.add(button);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(message, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        list.addListSelectionListener(event -> updateButtons());
        use.addActionListener(event -> report(game.useItem(selectedItem().getId()), onChange));
        equip.addActionListener(event -> report(inventory.equipItem(selectedItem().getId()), onChange));
        unequip.addActionListener(event -> report(inventory.unequipItem(((CosmeticItem) selectedItem()).getSlot()), onChange));
        remove.addActionListener(event -> {
            Item item = selectedItem();
            if (JOptionPane.showConfirmDialog(this, "Remove one " + item.getName() + " from inventory?",
                    "Remove item", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                inventory.removeItem(item.getId());
                report(new ActionResult(true, "Removed " + item.getName() + ".", 0, 0, false), onChange);
            }
        });
        refresh();
    }

    public void refresh() {
        Item selected = selectedItem();
        items.clear();
        inventory.listItems().forEach(entry -> {
            items.addElement(entry);
            if (entry.item() == selected) list.setSelectedIndex(items.size() - 1);
        });
        ProtectiveItem active = inventory.getActiveProtection();
        protection.setText(active == null ? "No active protection" : "Active protection: " + active.getName());
        updateButtons();
    }

    private void report(ActionResult result, Runnable onChange) {
        message.setText(result.message);
        if (result.success) onChange.run();
        refresh();
    }

    private Item selectedItem() {
        Entry entry = list.getSelectedValue();
        return entry == null ? null : entry.item();
    }

    private boolean isEquipped(Item item) {
        return item instanceof CosmeticItem cosmetic && inventory.getEquippedItems().get(cosmetic.getSlot()) == item;
    }

    private void updateButtons() {
        Item selected = selectedItem();
        use.setEnabled(selected != null && !(selected instanceof CosmeticItem));
        equip.setEnabled(selected instanceof CosmeticItem && !isEquipped(selected));
        unequip.setEnabled(isEquipped(selected));
        remove.setEnabled(selected != null);
    }
}
