package storage;

public final class SettingsManager {
    private boolean musicEnabled = true;
    private boolean soundEffectsEnabled = true;

    public boolean isMusicEnabled() { return musicEnabled; }
    public void setMusicEnabled(boolean enabled) { musicEnabled = enabled; }

    public boolean isSoundEffectsEnabled() { return soundEffectsEnabled; }
    public void setSoundEffectsEnabled(boolean enabled) { soundEffectsEnabled = enabled; }
}
