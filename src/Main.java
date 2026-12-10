import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import javax.swing.*;

import core.GameManager;
import pet.Hamster;
import core.Player;
import core.Scientist;
import inventory.Inventory;
import shop.Shop;
import storage.SaveManager;
import storage.LoadManager;
import storage.SettingsManager;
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
import ui.DamageFlash;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                final Path savePath = Path.of(System.getProperty("user.home"), ".task-or-trouble", "game.json");
                final LoadManager loader = new LoadManager(savePath, Path.of("savegame.properties"));
                final Shop shop = new Shop();
                final ui.HomeVisuals visuals = new ui.HomeVisuals();
                final LoadManager.Result loaded = loader.loadGame(() -> new GameManager(
                        new tasks.TaskManager(), new Player(), new Hamster("Bwaa"),
                        new Scientist(), new Inventory(), visuals));
                final GameManager gm = loaded.game();
                final SettingsManager settings = loaded.settings();
                final SaveManager saver = new SaveManager(savePath);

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
                final DamageFlash damageFlash = new DamageFlash();
                frame.setGlassPane(damageFlash);
                home.setConsequenceDamageListener(damageFlash::trigger);
                final Runnable save = new Runnable() {
                    private boolean backupNeeded = loaded.status() == LoadManager.Status.UNREADABLE && Files.exists(savePath);
                    private boolean errorShown;

                    @Override public void run() {
                        try {
                            if (backupNeeded) {
                                Path backup = Files.createTempFile(savePath.getParent(), "game-unreadable-", ".json");
                                Files.copy(savePath, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                                backupNeeded = false;
                            }
                            saver.saveGame(gm, settings);
                            errorShown = false;
                        } catch (IOException exception) {
                            if (!errorShown) {
                                errorShown = true;
                                JOptionPane.showMessageDialog(frame, "Could not save progress. " + exception.getMessage(),
                                        "Save error", JOptionPane.ERROR_MESSAGE);
                            }
                        }
                    }
                };
                final Runnable onChange = new Runnable() {
                    @Override public void run() {
                        topBar.refresh();
                        home.refresh();
                        if (settings.isAutoSaveEnabled()) save.run();
                    }
                };

                home.setOnChange(onChange);
                visuals.setRewardListener(home::showReward);
                visuals.setDamageListener(() -> {
                    if (!home.isShowing()) damageFlash.trigger();
                });
                final TasksPanel tasksPanel = new TasksPanel(gm, onChange);
                final GoalsPanel goalsPanel = new GoalsPanel(gm, onChange);
                final ShopPanel shopPanel = new ShopPanel(gm, shop, onChange);
                final InventoryPanel invPanel = new InventoryPanel(gm, shop, onChange);
                final SettingsPanel settingsPanel = new SettingsPanel(settings, onChange);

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
                topBar.setDeadlineNoticeAction(() -> {
                    tasksPanel.showDueSoon();
                    nav.setActive("TASKS");
                    cards.show(content, "TASKS");
                });
                topBar.setFailedNoticeAction(() -> {
                    tasksPanel.showFailed();
                    nav.setActive("TASKS");
                    cards.show(content, "TASKS");
                });
                visuals.setConsequenceListener((consequence, happinessLost) -> {
                    if (!home.isShowing()) nav.setHomeConsequencePending(true);
                    if (happinessLost == 0) damageFlash.triggerFailure();
                    home.showConsequence(consequence, happinessLost);
                });

                frame.add(topBar, BorderLayout.NORTH);
                frame.add(content, BorderLayout.CENTER);
                frame.add(nav, BorderLayout.SOUTH);

                // periodic expiration check (A05 hook) - also applies failure penalties via GameManager
                final Timer expirationTimer = new Timer(5000, e -> {
                    LocalDateTime now = LocalDateTime.now();
                    if (!gm.processExpirations(now).isEmpty()) {
                        tasksPanel.refresh();
                        goalsPanel.refresh();
                        onChange.run();
                    } else {
                        // keep time-sensitive UI fresh
                        topBar.refresh();
                        tasksPanel.refreshDueSoon(now);
                        home.repaint();
                    }
                });
                frame.addWindowListener(new WindowAdapter() {
                    @Override public void windowClosing(WindowEvent e) {
                        save.run();
                        expirationTimer.stop();
                        AudioManager.closeMusic();
                        frame.dispose();
                    }
                });

                // seed a tiny bit of starter data if fresh save
                if (loaded.status() != LoadManager.Status.LOADED) {
                    seedDemoData(gm);
                }

                frame.pack();
                frame.setSize(1296, 759); // account for window chrome; keep close
                frame.setLocationRelativeTo(null);
                AudioManager.setMusicVolume(settings.getMusicVolume());
                AudioManager.setSfxVolume(settings.getEffectsVolume());
                AudioManager.setSfxEnabled(settings.isSoundEffectsEnabled());
                AudioManager.setMusicEnabled(settings.isMusicEnabled());
                CutsceneDialog.showOnOpen(frame, gm);
                frame.setVisible(true);
                if (!gm.processExpirations(LocalDateTime.now()).isEmpty()) {
                    tasksPanel.refresh();
                    goalsPanel.refresh();
                }
                onChange.run();
                expirationTimer.start();
            }
        });
    }

    private static void seedDemoData(GameManager gm) {
        try {
            goals.Goal goal = new goals.Goal("Prepare for OOP Final Exam", "");
            gm.addGoal(goal);
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            Task t1 = gm.getTaskManager().createTask("easy", "Review classes and objects", "", now.plusHours(2));
            Task t2 = gm.getTaskManager().createTask("medium", "Study inheritance", "", now.plusDays(1).withHour(9).withMinute(0));
            Task t3 = gm.getTaskManager().createTask("medium", "Practice polymorphism", "", now.plusDays(2).withHour(18).withMinute(0));
            Task t4 = gm.getTaskManager().createTask("hard", "Create a practice program", "", now.plusDays(3).withHour(23).withMinute(59));
            gm.attachTaskToGoal(t1.getTaskId(), goal.getGoalId());
            gm.attachTaskToGoal(t2.getTaskId(), goal.getGoalId());
            gm.attachTaskToGoal(t3.getTaskId(), goal.getGoalId());
            gm.attachTaskToGoal(t4.getTaskId(), goal.getGoalId());
        } catch (Exception ignored) {}
    }
}

