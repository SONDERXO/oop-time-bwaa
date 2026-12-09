package ui;

import storage.SettingsManager;
import java.awt.FlowLayout;
import javax.swing.JCheckBox;
import javax.swing.JPanel;

public final class SettingsPanel extends JPanel {
    public SettingsPanel(SettingsManager settings) {
        super(new FlowLayout(FlowLayout.LEFT));
        JCheckBox music = new JCheckBox("Music", settings.isMusicEnabled());
        JCheckBox soundEffects = new JCheckBox("Sound effects", settings.isSoundEffectsEnabled());
        music.addActionListener(event -> settings.setMusicEnabled(music.isSelected()));
        soundEffects.addActionListener(event -> settings.setSoundEffectsEnabled(soundEffects.isSelected()));
        add(music);
        add(soundEffects);
    }
}
