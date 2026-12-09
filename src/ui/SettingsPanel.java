package ui;

import java.awt.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.*;
import storage.SettingsManager;

public class SettingsPanel extends JPanel {
    public SettingsPanel(SettingsManager settings, Runnable onChange) {
        setLayout(null);
        setBackground(PixelAssets.SLATE);
        setPreferredSize(new Dimension(1280, 552));

        JPanel box = PixelAssets.panel(PixelAssets.NAVY, 4, 28);
        box.setLayout(null);
        box.setBounds(280, 40, 720, 420);
        add(box);

        JLabel title = new JLabel("SETTINGS");
        title.setFont(PixelAssets.FONT_18);
        title.setForeground(PixelAssets.YELLOW);
        title.setBounds(28, 24, 300, 24);
        box.add(title);

        int y = 70;
        addToggleRow(box, "MUSIC", settings.isMusicEnabled(), enabled -> {
            settings.setMusicEnabled(enabled);
            AudioManager.setMusicEnabled(enabled);
        }, onChange, y); y += 56;
        addSliderRow(box, "MUSIC VOLUME", settings.getMusicVolume(), volume -> {
            settings.setMusicVolume(volume);
            AudioManager.setMusicVolume(volume);
        }, onChange, y); y += 56;
        addToggleRow(box, "SOUND EFFECTS", settings.isSoundEffectsEnabled(), enabled -> {
            settings.setSoundEffectsEnabled(enabled);
            AudioManager.setSfxEnabled(enabled);
        }, onChange, y); y += 56;
        addSliderRow(box, "EFFECTS VOLUME", settings.getEffectsVolume(), volume -> {
            settings.setEffectsVolume(volume);
            AudioManager.setSfxVolume(volume);
        }, onChange, y); y += 56;
        addToggleRow(box, "AUTO-SAVE", settings.isAutoSaveEnabled(), settings::setAutoSaveEnabled, onChange, y); y += 56;

        JTextArea note = new JTextArea("Progress and settings are saved when you close the game. Auto-save also saves during play.");
        note.setFont(PixelAssets.FONT_9);
        note.setForeground(PixelAssets.MIST);
        note.setOpaque(false);
        note.setEditable(false);
        note.setFocusable(false);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setBorder(BorderFactory.createEmptyBorder());
        note.setBounds(28, y + 10, 640, 44);
        box.add(note);
    }

    private void addToggleRow(JPanel box, String label, boolean selected, Consumer<Boolean> update,
                              Runnable onChange, int y) {
        JPanel row = new JPanel(null);
        row.setOpaque(false);
        row.setBounds(28, y, 656, 56);
        row.setBorder(BorderFactory.createMatteBorder(0,0,3,0, PixelAssets.DEEP));

        JLabel l = new JLabel(label);
        l.setFont(PixelAssets.FONT_11); l.setForeground(PixelAssets.CLOUD);
        l.setBounds(0, 18, 300, 16); row.add(l);

        final JLabel onOff = new JLabel(selected ? "ON" : "OFF");
        onOff.setFont(PixelAssets.FONT_10);
        onOff.setForeground(selected ? PixelAssets.LIME : PixelAssets.MIST);
        onOff.setBounds(520, 20, 40, 14);
        row.add(onOff);

        final JToggleButton sw = new JToggleButton();
        sw.setSelected(selected);
        sw.getAccessibleContext().setAccessibleName(label);
        sw.setBounds(580, 12, 72, 32);
        sw.setFocusPainted(false);
        sw.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3));
        sw.setOpaque(true);
        sw.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        styleSwitch(sw);
        sw.addActionListener(e -> {
            boolean enabled = sw.isSelected();
            update.accept(enabled);
            styleSwitch(sw);
            onOff.setText(enabled ? "ON" : "OFF");
            onOff.setForeground(enabled ? PixelAssets.LIME : PixelAssets.MIST);
            if (enabled) AudioManager.playClick();
            onChange.run();
        });
        row.add(sw);
        box.add(row);
    }

    private void styleSwitch(JToggleButton sw) {
        boolean on = sw.isSelected();
        sw.setBackground(on ? PixelAssets.LIME : new Color(0x3B4160));
        sw.setLayout(new BorderLayout());
        sw.removeAll();
        JLabel knob = new JLabel();
        knob.setOpaque(true);
        knob.setBackground(PixelAssets.OUTLINE);
        knob.setPreferredSize(new Dimension(20,20));
        JPanel pad = new JPanel(new BorderLayout());
        pad.setOpaque(false);
        pad.setBorder(BorderFactory.createEmptyBorder(3,3,3,3));
        if (on) pad.add(knob, BorderLayout.EAST); else pad.add(knob, BorderLayout.WEST);
        sw.add(pad);
        sw.revalidate(); sw.repaint();
    }

    private void addSliderRow(JPanel box, String label, int value, IntConsumer update, Runnable onChange, int y) {
        JPanel row = new JPanel(null);
        row.setOpaque(false);
        row.setBounds(28, y, 656, 56);
        row.setBorder(BorderFactory.createMatteBorder(0,0,3,0, PixelAssets.DEEP));

        JLabel l = new JLabel(label);
        l.setFont(PixelAssets.FONT_11); l.setForeground(PixelAssets.CLOUD);
        l.setBounds(0, 18, 300, 16); row.add(l);

        final JLabel val = new JLabel(value + "%");
        val.setFont(PixelAssets.FONT_10); val.setForeground(PixelAssets.CLOUD);
        val.setBounds(600, 20, 52, 14); row.add(val);

        final JSlider slider = new JSlider(0, 100, value);
        slider.getAccessibleContext().setAccessibleName(label);
        slider.setBounds(340, 16, 240, 24);
        slider.setBackground(PixelAssets.NAVY);
        slider.setForeground(PixelAssets.LIME);
        slider.setOpaque(false);
        slider.addChangeListener(e -> {
            int volume = slider.getValue();
            val.setText(volume + "%");
            update.accept(volume);
            if (!slider.getValueIsAdjusting()) onChange.run();
        });
        row.add(slider);
        box.add(row);
    }

}
