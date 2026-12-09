package storage;

public final class SettingsManager {
    static final int DEFAULT_MUSIC_VOLUME = 40;
    private boolean musicEnabled = true;
    private boolean soundEffectsEnabled = true;
    private boolean autoSaveEnabled = true;
    private int musicVolume = DEFAULT_MUSIC_VOLUME;
    private int effectsVolume = 85;

    public boolean isMusicEnabled() { return musicEnabled; }
    public void setMusicEnabled(boolean enabled) { musicEnabled = enabled; }

    public boolean isSoundEffectsEnabled() { return soundEffectsEnabled; }
    public void setSoundEffectsEnabled(boolean enabled) { soundEffectsEnabled = enabled; }

    public boolean isAutoSaveEnabled() { return autoSaveEnabled; }
    public void setAutoSaveEnabled(boolean enabled) { autoSaveEnabled = enabled; }
    public int getMusicVolume() { return musicVolume; }
    public void setMusicVolume(int volume) { musicVolume = validateVolume(volume); }
    public int getEffectsVolume() { return effectsVolume; }
    public void setEffectsVolume(int volume) { effectsVolume = validateVolume(volume); }

    private static int validateVolume(int volume) {
        if (volume < 0 || volume > 100) throw new IllegalArgumentException("Volume must be between 0 and 100.");
        return volume;
    }
}
