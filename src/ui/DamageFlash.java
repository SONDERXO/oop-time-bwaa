package ui;

import java.awt.Color;
import java.awt.Graphics;
import javax.swing.JComponent;
import javax.swing.Timer;

/** A brief, click-through tint for damage or a consequence at zero happiness. */
public final class DamageFlash extends JComponent {
    private static final int PEAK_ALPHA = 64;
    private static final long DURATION_NANOS = 650_000_000L;

    private final Timer fadeTimer = new Timer(16, event -> updateFade());
    private long startedAt;
    private int alpha;
    private Color tint = PixelAssets.ORANGE;

    public DamageFlash() {
        setVisible(false);
    }

    public void trigger() {
        showFlash(new Color(220, 40, 40), AudioManager::playPunish);
    }

    public void triggerFailure() {
        if (!fadeTimer.isRunning()) showFlash(PixelAssets.ORANGE, AudioManager::playFail);
    }

    private void showFlash(Color color, Runnable sound) {
        if (!isDisplayable()) return;
        boolean playSound = !fadeTimer.isRunning() || !tint.equals(color);
        tint = color;
        startedAt = System.nanoTime();
        alpha = PEAK_ALPHA;
        setVisible(true);
        repaint();
        fadeTimer.start();
        if (playSound) sound.run();
    }

    private void updateFade() {
        double progress = (System.nanoTime() - startedAt) / (double) DURATION_NANOS;
        if (progress >= 1) {
            fadeTimer.stop();
            setVisible(false);
        } else {
            alpha = (int) Math.round(PEAK_ALPHA * (1 - progress));
            repaint();
        }
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), alpha));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    @Override public boolean contains(int x, int y) {
        return false;
    }

    @Override public void removeNotify() {
        fadeTimer.stop();
        setVisible(false);
        super.removeNotify();
    }
}
