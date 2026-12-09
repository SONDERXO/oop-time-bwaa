package ui;

import inventory.Item;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

final class ItemIcons {
    private static final Map<String, ImageIcon> ICONS = new HashMap<>();

    private ItemIcons() {}

    static ImageIcon forItem(Item item) {
        return ICONS.computeIfAbsent(item.getId(), ItemIcons::load);
    }

    private static ImageIcon load(String id) {
        String resource = "assets/items/" + id + ".png";
        try {
            URL bundledIcon = ItemIcons.class.getResource("/" + resource);
            BufferedImage source = bundledIcon == null
                    ? ImageIO.read(Path.of(resource).toFile())
                    : ImageIO.read(bundledIcon);
            if (source == null) return null;
            BufferedImage scaled = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = scaled.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                graphics.drawImage(source, 0, 0, 64, 64, null);
            } finally {
                graphics.dispose();
            }
            return new ImageIcon(scaled);
        } catch (IOException exception) {
            return null;
        }
    }
}
