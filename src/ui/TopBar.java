package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;

import core.GameManager;
import pet.Pet;
import core.Player;
import tasks.Task;

public class TopBar extends JPanel {
    private static final int FAILED_NOTICE_HOLD_MS = 3000;
    private static final long FAILED_NOTICE_FADE_NANOS = 1_000_000_000L;

    private final GameManager gm;
    private final JLabel coinLabel = new JLabel("0");
    private final JLabel happyLabel = new JLabel("100/100");
    private final JButton deadlineNotice = PixelAssets.primaryButton("", 204, 36);
    private final JButton failedNotice = new JButton() {
        @Override protected void paintComponent(Graphics graphics) {
            graphics.setColor(getBackground());
            graphics.fillRect(0, 0, getWidth(), getHeight());
            super.paintComponent(graphics);
        }

        @Override public void paint(Graphics graphics) {
            Graphics2D faded = (Graphics2D) graphics.create();
            faded.setComposite(AlphaComposite.SrcOver.derive(failedNoticeOpacity));
            super.paint(faded);
            faded.dispose();
        }
    };
    private final Timer failedNoticeTimer = new Timer(30, e -> updateFailedNoticeFade());
    private Set<String> failedTaskIds;
    private long failedNoticeStartedAt;
    private float failedNoticeOpacity = 1;
    private final HappinessBar bar = new HappinessBar();

    public TopBar(GameManager gm) {
        this.gm = gm;
        setLayout(null);
        setBackground(PixelAssets.DEEP);
        setPreferredSize(new Dimension(1280, 72));
        setBorder(BorderFactory.createMatteBorder(0,0,4,0, PixelAssets.PURPLE));

        JLabel title = new JLabel("TASK OR TROUBLE");
        title.setFont(PixelAssets.FONT_16);
        title.setForeground(PixelAssets.YELLOW);
        title.setBounds(32, 24, 270, 24);
        add(title);

        failedNotice.setBounds(310, 18, 112, 36);
        failedNotice.setFont(PixelAssets.FONT_9);
        failedNotice.setBackground(PixelAssets.ORANGE);
        failedNotice.setForeground(PixelAssets.NAVY);
        failedNotice.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3));
        failedNotice.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        failedNotice.setFocusPainted(false);
        failedNotice.setOpaque(false);
        failedNotice.setToolTipText("View tasks that missed their deadline");
        failedNotice.setVisible(false);
        failedNoticeTimer.setInitialDelay(FAILED_NOTICE_HOLD_MS);
        add(failedNotice);

        JLabel hapTitle = new JLabel("HAPPINESS");
        hapTitle.setFont(PixelAssets.FONT_10);
        hapTitle.setForeground(PixelAssets.CLOUD);
        hapTitle.setBounds(430, 30, 100, 14);
        add(hapTitle);

        bar.setBounds(540, 24, 260, 24);
        add(bar);

        happyLabel.setFont(PixelAssets.FONT_10);
        happyLabel.setForeground(PixelAssets.CLOUD);
        happyLabel.setBounds(810, 30, 80, 14);
        add(happyLabel);

        deadlineNotice.setBounds(900, 18, 204, 36);
        deadlineNotice.setFont(PixelAssets.FONT_9);
        deadlineNotice.setBackground(PixelAssets.ORANGE);
        deadlineNotice.setToolTipText("View active tasks due within the next hour");
        add(deadlineNotice);

        JLabel coinIcon = new JLabel();
        BufferedImage coin = PixelAssets.image("assets/items/coin.png");
        if (coin != null) coinIcon.setIcon(new ImageIcon(PixelAssets.scaleNearest(coin, 24, 24)));
        coinIcon.setBounds(1120, 24, 24, 24);
        add(coinIcon);

        coinLabel.setFont(PixelAssets.FONT_16);
        coinLabel.setForeground(PixelAssets.YELLOW);
        coinLabel.setBounds(1152, 24, 100, 24);
        add(coinLabel);

        failedTaskIds = currentFailedTaskIds();
        refresh();
    }

    public void setDeadlineNoticeAction(Runnable action) {
        deadlineNotice.addActionListener(e -> {
            AudioManager.playClick();
            action.run();
        });
    }

    public void setFailedNoticeAction(Runnable action) {
        failedNotice.addActionListener(e -> {
            AudioManager.playClick();
            action.run();
        });
    }

    public void refresh() {
        int coins = 0;
        int happiness = 100;
        if (gm.getPlayer() instanceof Player) coins = ((Player) gm.getPlayer()).getCoins();
        else if (gm.getPlayer() instanceof core.PlaceholderPlayer) coins = ((core.PlaceholderPlayer) gm.getPlayer()).getCoins();
        if (gm.getPet() instanceof Pet) happiness = ((Pet) gm.getPet()).getHappiness();
        else if (gm.getPet() instanceof core.PlaceholderPet) happiness = ((core.PlaceholderPet) gm.getPet()).getHappiness();
        coinLabel.setText(String.valueOf(coins));
        happyLabel.setText(happiness + "/100");
        bar.setValue(happiness);
        Set<String> currentFailed = currentFailedTaskIds();
        int newFailures = 0;
        for (String taskId : currentFailed) {
            if (!failedTaskIds.contains(taskId)) newFailures++;
        }
        failedTaskIds = currentFailed;
        if (newFailures > 0) showFailedNotice(newFailures);
        int dueSoon = gm.getTaskManager().listDueSoon(LocalDateTime.now()).size();
        deadlineNotice.setVisible(dueSoon > 0);
        deadlineNotice.setText(dueSoon == 1 ? "1 TASK DUE SOON" : dueSoon + " TASKS DUE SOON");
        repaint();
    }

    private Set<String> currentFailedTaskIds() {
        Set<String> ids = new HashSet<>();
        for (Task task : gm.getTaskManager().filterByStatus("failed")) {
            ids.add(task.getTaskId());
        }
        return ids;
    }

    private void showFailedNotice(int count) {
        failedNotice.setText("FAILED (" + count + ")");
        failedNoticeStartedAt = System.nanoTime();
        failedNoticeOpacity = 1;
        failedNotice.setVisible(true);
        failedNoticeTimer.restart();
    }

    private void updateFailedNoticeFade() {
        long fadingFor = System.nanoTime() - failedNoticeStartedAt - FAILED_NOTICE_HOLD_MS * 1_000_000L;
        if (fadingFor >= FAILED_NOTICE_FADE_NANOS) {
            failedNoticeTimer.stop();
            failedNotice.setVisible(false);
        } else if (fadingFor > 0) {
            failedNoticeOpacity = 1 - (float) fadingFor / FAILED_NOTICE_FADE_NANOS;
            failedNotice.repaint();
        }
    }

    @Override public void removeNotify() {
        failedNoticeTimer.stop();
        failedNotice.setVisible(false);
        super.removeNotify();
    }

    static class HappinessBar extends JPanel {
        private int value = 100;
        public HappinessBar() { setOpaque(false); }
        public void setValue(int v) { value = Math.max(0, Math.min(100, v)); repaint(); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setColor(PixelAssets.NAVY);
            g2.fillRect(0,0,getWidth(),getHeight());
            int innerW = getWidth() - 8;
            int innerH = getHeight() - 8;
            int fillW = innerW * value / 100;
            // striped fill
            for (int x = 0; x < fillW; x++) {
                int stripe = ((x / 12) % 2 == 0) ? 0xA6D854 : 0x8FC03F;
                g2.setColor(new Color(stripe));
                g2.fillRect(4 + x, 4, 1, innerH);
            }
            g2.setColor(PixelAssets.OUTLINE);
            g2.setStroke(new BasicStroke(4));
            g2.drawRect(2,2,getWidth()-4,getHeight()-4);
        }
    }
}
