package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import javax.swing.*;

import core.GameManager;
import pet.Pet;
import core.Player;

public class TopBar extends JPanel {
    private final GameManager gm;
    private final JLabel coinLabel = new JLabel("0");
    private final JLabel happyLabel = new JLabel("100/100");
    private final JButton deadlineNotice = PixelAssets.primaryButton("", 204, 36);
    private final JButton failedNotice = PixelAssets.primaryButton("", 112, 36);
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
        failedNotice.setToolTipText("View tasks that missed their deadline");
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
        int failed = gm.getTaskManager().filterByStatus("failed").size();
        failedNotice.setVisible(failed > 0);
        failedNotice.setText("FAILED (" + failed + ")");
        int dueSoon = gm.getTaskManager().listDueSoon(LocalDateTime.now()).size();
        deadlineNotice.setVisible(dueSoon > 0);
        deadlineNotice.setText(dueSoon == 1 ? "1 TASK DUE SOON" : dueSoon + " TASKS DUE SOON");
        repaint();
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
