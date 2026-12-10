package ui;

import java.awt.*;
import javax.swing.*;

public class NavBar extends JPanel {
    public interface NavListener { void onNavigate(String screen); }

    private final JButton[] buttons = new JButton[6];
    private final String[] names = {"HOME","TASKS","GOALS","SHOP","ITEMS","SETTINGS"};

    public NavBar(final NavListener listener) {
        setLayout(new FlowLayout(FlowLayout.CENTER, 16, 16));
        setBackground(PixelAssets.DEEP);
        setPreferredSize(new Dimension(1280, 96));
        setBorder(BorderFactory.createMatteBorder(4,0,0,0, PixelAssets.PURPLE));
        for (int i = 0; i < names.length; i++) {
            final String n = names[i];
            JButton b = PixelAssets.navButton(n, i == 0);
            b.addActionListener(e -> { AudioManager.playClick(); setActive(n); listener.onNavigate(n); });
            buttons[i] = b;
            add(b);
        }
    }

    public void setActive(String name) {
        if ("HOME".equals(name)) setHomeConsequencePending(false);
        for (int i = 0; i < names.length; i++) {
            boolean active = names[i].equals(name);
            buttons[i].setBackground(active ? PixelAssets.LIME : PixelAssets.SLATE);
            buttons[i].setForeground(active ? PixelAssets.NAVY : PixelAssets.CLOUD);
        }
    }

    public void setHomeConsequencePending(boolean pending) {
        buttons[0].setText(pending ? "HOME (!)" : "HOME");
        buttons[0].setToolTipText(pending ? "See the pet's punishment" : null);
    }
}
