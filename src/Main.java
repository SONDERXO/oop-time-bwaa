import java.awt.*;
import javax.swing.*;

import core.GameManager;
import core.PlaceholderPet;
import core.PlaceholderPlayer;
import ui.GoalManagementPanel;
import ui.TaskManagementPanel;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                GameManager gm = new GameManager();
                JFrame frame = new JFrame("OOP Time Bwaa");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setSize(1100, 720);
                frame.setLocationRelativeTo(null);

                JLabel status = new JLabel();
                Runnable refreshStatus = new Runnable() {
                    @Override public void run() {
                        int coins = 0;
                        int happiness = 0;
                        if (gm.getPlayer() instanceof PlaceholderPlayer) coins = ((PlaceholderPlayer) gm.getPlayer()).getCoins();
                        if (gm.getPet() instanceof PlaceholderPet) happiness = ((PlaceholderPet) gm.getPet()).getHappiness();
                        status.setText("Coins: " + coins + "   |   Pet Happiness: " + happiness + "/100");
                    }
                };

                TaskManagementPanel taskPanel = new TaskManagementPanel(gm, refreshStatus);
                GoalManagementPanel goalPanel = new GoalManagementPanel(gm, refreshStatus);

                JTabbedPane tabs = new JTabbedPane();
                tabs.addTab("Tasks", taskPanel);
                tabs.addTab("Goals", goalPanel);
                tabs.addChangeListener(e -> { goalPanel.refresh(); refreshStatus.run(); });

                JPanel top = new JPanel(new BorderLayout());
                top.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));
                JLabel title = new JLabel("OOP Time Bwaa");
                title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
                top.add(title, BorderLayout.WEST);
                top.add(status, BorderLayout.EAST);

                frame.add(top, BorderLayout.NORTH);
                frame.add(tabs, BorderLayout.CENTER);

                // Periodic expiration check (A05 hook)
                new Timer(30000, e -> {
                    java.util.List<tasks.Task> newlyFailed = gm.getTaskManager().checkExpirations(java.time.LocalDateTime.now());
                    for (tasks.Task t : newlyFailed) {
                        gm.failTask(t.getTaskId());
                    }
                    if (!newlyFailed.isEmpty()) {
                        taskPanel.refreshList();
                        goalPanel.refresh();
                        refreshStatus.run();
                    }
                }).start();

                refreshStatus.run();
                frame.setVisible(true);
            }
        });
    }
}
