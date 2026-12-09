import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import javax.swing.*;

import core.GameManager;
import storage.LoadManager;
import storage.SaveManager;
import ui.GoalManagementPanel;
import ui.InventoryPanel;
import ui.SettingsPanel;
import ui.ShopPanel;
import ui.TaskManagementPanel;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                Path savePath = Path.of(System.getProperty("user.home"), ".task-or-trouble", "game.json");
                LoadManager.Result loaded = new LoadManager(savePath).loadGame();
                GameManager gm = loaded.game();
                SaveManager saves = new SaveManager(savePath);
                gm.processExpiredTasks(LocalDateTime.now());
                JFrame frame = new JFrame("OOP Time Bwaa");
                frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
                frame.setSize(1100, 720);
                frame.setLocationRelativeTo(null);

                JLabel status = new JLabel();
                Runnable refreshStatus = new Runnable() {
                    @Override public void run() {
                        int coins = gm.getPlayer().getCoins();
                        int happiness = gm.getPet().getHappiness();
                        status.setText("Coins: " + coins + "   |   Pet Happiness: " + happiness + "/100");
                    }
                };

                TaskManagementPanel taskPanel = new TaskManagementPanel(gm, refreshStatus);
                GoalManagementPanel goalPanel = new GoalManagementPanel(gm, refreshStatus);
                ShopPanel shopPanel = new ShopPanel(gm, refreshStatus);
                InventoryPanel inventoryPanel = new InventoryPanel(gm, refreshStatus);

                JTabbedPane tabs = new JTabbedPane();
                tabs.addTab("Tasks", taskPanel);
                tabs.addTab("Goals", goalPanel);
                tabs.addTab("Shop", shopPanel);
                tabs.addTab("Inventory", inventoryPanel);
                tabs.addTab("Settings", new SettingsPanel(loaded.settings()));
                tabs.addChangeListener(e -> {
                    if (tabs.getSelectedComponent() == goalPanel) goalPanel.refresh();
                    if (tabs.getSelectedComponent() == shopPanel) shopPanel.refresh();
                    if (tabs.getSelectedComponent() == inventoryPanel) inventoryPanel.refresh();
                    refreshStatus.run();
                });

                JPanel top = new JPanel(new BorderLayout());
                top.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));
                JLabel title = new JLabel("OOP Time Bwaa");
                title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
                top.add(title, BorderLayout.WEST);
                top.add(status, BorderLayout.EAST);

                frame.add(top, BorderLayout.NORTH);
                frame.add(tabs, BorderLayout.CENTER);

                Timer expirationTimer = new Timer(30000, e -> {
                    if (gm.processExpiredTasks(LocalDateTime.now())) {
                        taskPanel.refreshList();
                        goalPanel.refresh();
                        inventoryPanel.refresh();
                        refreshStatus.run();
                    }
                });
                expirationTimer.start();

                frame.addWindowListener(new WindowAdapter() {
                    private boolean backupNeeded = loaded.status() == LoadManager.Status.UNREADABLE;

                    @Override public void windowClosing(WindowEvent event) {
                        try {
                            if (backupNeeded) {
                                Path backup = Files.createTempFile(savePath.getParent(), "unreadable-game-", ".json");
                                Files.copy(savePath, backup, StandardCopyOption.REPLACE_EXISTING);
                                backupNeeded = false;
                            }
                            gm.processExpiredTasks(LocalDateTime.now());
                            saves.saveGame(gm, loaded.settings());
                        } catch (IOException exception) {
                            int choice = JOptionPane.showConfirmDialog(frame,
                                    "Could not save progress. Close without saving?\n" + exception.getMessage(),
                                    "Save failed", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
                            if (choice != JOptionPane.YES_OPTION) return;
                        }
                        expirationTimer.stop();
                        frame.dispose();
                    }
                });

                refreshStatus.run();
                frame.setVisible(true);
                if (loaded.status() == LoadManager.Status.UNREADABLE) {
                    JOptionPane.showMessageDialog(frame,
                            "The save could not be read. A new game has started. The original save will be backed up when you close.",
                            "Save could not be loaded", JOptionPane.WARNING_MESSAGE);
                }
            }
        });
    }
}
