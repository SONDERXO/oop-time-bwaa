package ui;

import java.awt.Graphics;
import java.awt.Rectangle;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Briefly marks an attempted interaction when the hamster is already at full happiness. */
final class FullHappinessCue extends JComponent {
    private static final int DURATION_MS = 2200;
    private static final int SIDE_PAD = 22;
    private static final int TOP_PAD = 36;

    private final JLabel caption = new JLabel("MAX HAPPINESS", SwingConstants.CENTER);
    private long startedAt;
    private int sparkleFrame;

    FullHappinessCue() {
        setLayout(null);
        setVisible(false);
        caption.setFont(PixelAssets.FONT_11);
        caption.setForeground(PixelAssets.YELLOW);
        caption.setBackground(PixelAssets.DEEP);
        caption.setOpaque(true);
        caption.setBorder(PixelAssets.line(2, PixelAssets.YELLOW));
        add(caption);
    }

    void trigger(Rectangle pet, long now) {
        startedAt = now;
        setVisible(true);
        advance(pet, now);
    }

    void advance(Rectangle pet, long now) {
        if (!isVisible()) return;
        long elapsed = Math.max(0, now - startedAt);
        if (elapsed >= DURATION_MS) {
            setVisible(false);
            return;
        }
        setBounds(pet.x - SIDE_PAD, pet.y - TOP_PAD, pet.width + 2 * SIDE_PAD, pet.height + TOP_PAD);
        caption.setBounds(SIDE_PAD, 0, pet.width, 26);
        sparkleFrame = (int) (elapsed / 180) % 4;
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        graphics.setColor(PixelAssets.YELLOW);
        sparkle(graphics, 12, 75, sparkleFrame);
        sparkle(graphics, getWidth() - 13, 52, sparkleFrame + 1);
        sparkle(graphics, 18, 126, sparkleFrame + 2);
        sparkle(graphics, getWidth() - 17, 109, sparkleFrame + 3);
    }

    private void sparkle(Graphics graphics, int x, int y, int frame) {
        int arm = switch (frame % 4) {
            case 0 -> 7;
            case 1, 3 -> 4;
            default -> 1;
        };
        graphics.fillRect(x - arm, y - 1, 2 * arm + 1, 3);
        graphics.fillRect(x - 1, y - arm, 3, 2 * arm + 1);
    }

    @Override public boolean contains(int x, int y) {
        return false;
    }
}
