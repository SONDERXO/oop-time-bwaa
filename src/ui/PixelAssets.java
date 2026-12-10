package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import inventory.Item;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;

public final class PixelAssets {
    public static final Color NAVY = new Color(0x292D3E);
    public static final Color SLATE = new Color(0x353A52);
    public static final Color DEEP = new Color(0x1D2030);
    public static final Color OUTLINE = new Color(0x2A2238);
    public static final Color PURPLE = new Color(0x7952CC);
    public static final Color LIME = new Color(0xA6D854);
    public static final Color YELLOW = new Color(0xFFD166);
    public static final Color ORANGE = new Color(0xEF8354);
    public static final Color CLOUD = new Color(0xF4F1E8);
    public static final Color MIST = new Color(0xC8CCE0);
    public static final Color GLASS = new Color(0x7FD0F0);

    public static final Font FONT_18 = loadFont(18f);
    public static final Font FONT_16 = loadFont(16f);
    public static final Font FONT_12 = loadFont(12f);
    public static final Font FONT_11 = loadFont(11f);
    public static final Font FONT_10 = loadFont(10f);
    public static final Font FONT_9  = loadFont(9f);
    public static final Font FONT_8  = loadFont(8f);

    private static final Map<String, BufferedImage> CACHE = new HashMap<String, BufferedImage>();

    private PixelAssets() {}

    public static Font loadFont(float size) {
        // Try bundled font first
        String[] candidates = {
            "assets/fonts/PressStart2P.ttf",
            "assets/fonts/PressStart2P-Regular.ttf"
        };
        for (int i = 0; i < candidates.length; i++) {
            try (InputStream input = openAsset(candidates[i])) {
                if (input != null) {
                    Font base = Font.createFont(Font.TRUETYPE_FONT, input);
                    return base.deriveFont(size);
                }
            } catch (Exception ignored) {}
        }
        // Fallback to a monospaced font to preserve layout feel
        return new Font("Monospaced", Font.BOLD, Math.max(10, Math.round(size)));
    }

    public static BufferedImage image(String path) {
        if (path == null) return null;
        BufferedImage cached = CACHE.get(path);
        if (cached != null) return cached;
        try (InputStream input = openAsset(path)) {
            if (input == null) return null;
            BufferedImage img = ImageIO.read(input);
            if (img != null) CACHE.put(path, img);
            return img;
        } catch (IOException e) {
            return null;
        }
    }

    static InputStream openAsset(String path) throws IOException {
        InputStream bundled = PixelAssets.class.getResourceAsStream("/" + path);
        if (bundled != null) return bundled;
        Path file = Path.of(path);
        return Files.isRegularFile(file) ? Files.newInputStream(file) : null;
    }

    static String itemPath(Item item) {
        return item == null ? null : "assets/items/" + item.getIconName() + ".png";
    }

    public static ImageIcon icon(String path, int scale) {
        BufferedImage img = image(path);
        if (img == null) return null;
        return new ImageIcon(scaleNearest(img, img.getWidth() * scale, img.getHeight() * scale));
    }

    public static BufferedImage scaleNearest(BufferedImage src, int w, int h) {
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int sw = src.getWidth();
        int sh = src.getHeight();
        for (int y = 0; y < h; y++) {
            int sy = y * sh / h;
            for (int x = 0; x < w; x++) {
                int sx = x * sw / w;
                dst.setRGB(x, y, src.getRGB(sx, sy));
            }
        }
        return dst;
    }

    public static JButton navButton(String text, boolean active) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setFont(FONT_11);
        b.setBackground(active ? LIME : SLATE);
        b.setForeground(active ? NAVY : CLOUD);
        b.setBorder(BorderFactory.createLineBorder(DEEP, 4));
        b.setPreferredSize(new Dimension(180, 56));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        return b;
    }

    public static JButton primaryButton(String text, int w, int h) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setFont(FONT_10);
        b.setBackground(LIME);
        b.setForeground(NAVY);
        b.setBorder(BorderFactory.createLineBorder(OUTLINE, 3));
        b.setPreferredSize(new Dimension(w, h));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        return b;
    }

    static JButton managementButton(String text, boolean destructive) {
        JButton button = new JButton(text);
        button.setFont(FONT_9);
        button.setFocusPainted(false);
        button.setBackground(SLATE);
        button.setForeground(destructive ? ORANGE : CLOUD);
        button.setBorder(BorderFactory.createLineBorder(OUTLINE, 2));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        return button;
    }

    public static JPanel panel(Color bg, int border, int pad) {
        JPanel p = new JPanel();
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(DEEP, border), BorderFactory.createEmptyBorder(pad,pad,pad,pad)));
        return p;
    }

    public static Border line(int thickness, Color c) { return BorderFactory.createLineBorder(c, thickness); }

    public static String hamsterSpriteFor(String mood) {
        if ("happy".equals(mood)) return "assets/pet/hamster_happy.png";
        if ("normal".equals(mood)) return "assets/pet/hamster_normal.png";
        if ("grumpy".equals(mood)) return "assets/pet/hamster_grumpy.png";
        return "assets/pet/hamster_sulking.png";
    }

    public static String scientistSpriteFor(String mood) {
        if ("excited".equals(mood)) return "assets/sprites/scientist_excited.png";
        if ("frustrated".equals(mood)) return "assets/sprites/scientist_frustrated.png";
        if ("laughing".equals(mood)) return "assets/sprites/scientist_laughing.png";
        return "assets/sprites/scientist_neutral.png";
    }
}
