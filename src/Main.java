import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import javax.swing.*;

import core.GameManager;
import pet.Hamster;
import core.Player;
import core.Scientist;
import inventory.Inventory;
import shop.Shop;
import storage.SaveManager;
import tasks.Task;
import ui.GoalsPanel;
import ui.HomePanel;
import ui.InventoryPanel;
import ui.NavBar;
import ui.PixelAssets;
import ui.SettingsPanel;
import ui.ShopPanel;
import ui.TasksPanel;
import ui.TopBar;
import ui.AudioManager;
import ui.CutsceneDialog;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                final File saveFile = new File("savegame.properties");

                final tasks.TaskManager taskManager = new tasks.TaskManager();
                final Player player = new Player(0);
                final Hamster hamster = new Hamster("Bwaa", 100);
                final Scientist scientist = new Scientist();
                final Inventory inventory = new Inventory();
                final Shop shop = new Shop();
                final ui.HomeVisuals visuals = new ui.HomeVisuals();

                final GameManager gm = new GameManager(taskManager, player, hamster, scientist, inventory, visuals);

                // load save if present
                try { SaveManager.load(gm, saveFile); } catch (Exception ignored) {}

                final JFrame frame = new JFrame("Task or Trouble");
                frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
                frame.setSize(1280, 760); // a bit extra for title bar; content is 1280x720
                frame.setResizable(false);
                frame.setLocationRelativeTo(null);
                frame.getContentPane().setBackground(PixelAssets.DEEP);
                frame.setLayout(new BorderLayout());

                final TopBar topBar = new TopBar(gm);
                final CardLayout cards = new CardLayout();
                final JPanel content = new JPanel(cards);
                content.setPreferredSize(new Dimension(1280, 552));
                content.setBackground(PixelAssets.SLATE);

                final HomePanel home = new HomePanel(gm);
                final Runnable onChange = new Runnable() {
                    @Override public void run() {
                        topBar.refresh();
                        home.refresh();
                        // auto save
                        try { SaveManager.save(gm, saveFile); } catch (Exception ignored) {}
                    }
                };

                home.setOnChange(onChange);
                visuals.setListener(home::showConsequence);
                visuals.setRewardListener(home::showReward);
                final TasksPanel tasksPanel = new TasksPanel(gm, onChange);
                final GoalsPanel goalsPanel = new GoalsPanel(gm, onChange);
                final ShopPanel shopPanel = new ShopPanel(gm, shop, onChange);
                final InventoryPanel invPanel = new InventoryPanel(gm, shop, onChange);
                final SettingsPanel settingsPanel = new SettingsPanel();

                content.add(home, "HOME");
                content.add(tasksPanel, "TASKS");
                content.add(goalsPanel, "GOALS");
                content.add(shopPanel, "SHOP");
                content.add(invPanel, "ITEMS");
                content.add(settingsPanel, "SETTINGS");

                final NavBar nav = new NavBar(new NavBar.NavListener() {
                    @Override public void onNavigate(String screen) {
                        if ("TASKS".equals(screen)) tasksPanel.refresh();
                        if ("GOALS".equals(screen)) goalsPanel.refresh();
                        if ("SHOP".equals(screen)) shopPanel.refresh();
                        if ("ITEMS".equals(screen)) invPanel.refresh();
                        home.refresh();
                        topBar.refresh();
                        cards.show(content, screen);
                    }
                });

                frame.add(topBar, BorderLayout.NORTH);
                frame.add(content, BorderLayout.CENTER);
                frame.add(nav, BorderLayout.SOUTH);

                // periodic expiration check (A05 hook) - also applies failure penalties via GameManager
                new Timer(5000, e -> {
                    java.util.List<Task> newlyFailed = gm.processExpirations(java.time.LocalDateTime.now());
                    if (!newlyFailed.isEmpty()) {
                        tasksPanel.refresh();
                        goalsPanel.refresh();
                        onChange.run();
                    } else {
                        // keep time-sensitive UI fresh
                        topBar.refresh();
                        home.repaint();
                    }
                }).start();

                frame.addWindowListener(new WindowAdapter() {
                    @Override public void windowClosing(WindowEvent e) {
                        try { SaveManager.save(gm, saveFile); } catch (Exception ignored) {}
                        AudioManager.stopMusic();
                        frame.dispose();
                        System.exit(0);
                    }
                });

                // seed a tiny bit of starter data if fresh save
                if (gm.getTaskManager().listTasks().isEmpty() && gm.listGoals().isEmpty() && player.getCoins() == 0) {
                    seedDemoData(gm);
                    onChange.run();
                }

                onChange.run();
                // apply any overdue punishments once on startup
                gm.processExpirations(java.time.LocalDateTime.now());
                onChange.run();
                frame.pack();
                frame.setSize(1296, 759); // account for window chrome; keep close
                frame.setLocationRelativeTo(null);
                CutsceneDialog.showOnOpen(frame, gm, saveFile);
                AudioManager.startMusic();
                frame.setVisible(true);
                // visibility handled after cutscene
            }
        });
    }

    private static void seedDemoData(GameManager gm) {
        try {
            goals.Goal goal = new goals.Goal("Prepare for OOP Final Exam", "");
            gm.addGoal(goal);
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            Task t1 = gm.getTaskManager().createTask("easy", "Review classes and objects", "", now.plusHours(2), goal.getGoalId());
            Task t2 = gm.getTaskManager().createTask("medium", "Study inheritance", "", now.plusDays(1).withHour(9).withMinute(0), goal.getGoalId());
            Task t3 = gm.getTaskManager().createTask("medium", "Practice polymorphism", "", now.plusDays(2).withHour(18).withMinute(0), goal.getGoalId());
            Task t4 = gm.getTaskManager().createTask("hard", "Create a practice program", "", now.plusDays(3).withHour(23).withMinute(59), goal.getGoalId());
            goal.addTask(t1.getTaskId()); goal.addTask(t2.getTaskId()); goal.addTask(t3.getTaskId()); goal.addTask(t4.getTaskId());
            // mark first as completed? leave active for demo
            if (gm.getPlayer() instanceof Player) ((Player) gm.getPlayer()).setCoins(185);
        } catch (Exception ignored) {}
    }
}

