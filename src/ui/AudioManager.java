package ui;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.sound.sampled.*;

public final class AudioManager {
    private static boolean musicEnabled = true;
    private static boolean sfxEnabled = true;
    private static float musicVolume = 0.40f;
    private static float sfxVolume = 0.85f;
    private static Clip bgmClip;

    private AudioManager() {}

    public static synchronized void startMusic() {
        if (!musicEnabled) return;
        try {
            if (bgmClip != null && bgmClip.isOpen()) {
                if (!bgmClip.isRunning()) bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                applyVolume(bgmClip, musicVolume);
                return;
            }
            bgmClip = openClip("assets/audio/bgm.wav");
            if (bgmClip == null) return;
            applyVolume(bgmClip, musicVolume);
            bgmClip.setLoopPoints(0, -1);
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip.start();
        } catch (Exception ignored) {
            // no audio device / unsupported format / missing file
        }
    }

    public static synchronized void stopMusic() {
        try {
            if (bgmClip != null && bgmClip.isRunning()) bgmClip.stop();
        } catch (Exception ignored) {}
    }

    public static synchronized void closeMusic() {
        if (bgmClip != null) {
            bgmClip.close();
            bgmClip = null;
        }
    }

    public static synchronized void setMusicEnabled(boolean enabled) {
        musicEnabled = enabled;
        if (enabled) startMusic(); else stopMusic();
    }

    public static synchronized void setSfxEnabled(boolean enabled) {
        sfxEnabled = enabled;
    }

    public static synchronized void setMusicVolume(int percent) {
        musicVolume = clamp01(percent / 100f);
        if (bgmClip != null) applyVolume(bgmClip, musicVolume);
    }

    public static synchronized void setSfxVolume(int percent) {
        sfxVolume = clamp01(percent / 100f);
    }

    public static boolean isMusicEnabled() { return musicEnabled; }
    public static boolean isSfxEnabled() { return sfxEnabled; }
    public static int getMusicVolumePercent() { return Math.round(musicVolume * 100); }
    public static int getSfxVolumePercent() { return Math.round(sfxVolume * 100); }

    public static void playClick() { playSfx("click"); }
    public static void playComplete() { playSfx("complete"); }
    public static void playBuy() { playSfx("buy"); }
    public static void playFail() { playSfx("fail"); }
    public static void playPunish() { playSfx("punish"); }
    public static void playPet() { playSfx("pet"); }

    public static void playSfx(String name) {
        if (!sfxEnabled || name == null) return;
        try {
            final Clip clip = openClip("assets/audio/" + name + ".wav");
            if (clip == null) return;
            applyVolume(clip, sfxVolume);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    try { clip.close(); } catch (Exception ignored) {}
                }
            });
            clip.start();
        } catch (Exception ignored) {
            // no audio device / unsupported format / missing file
        }
    }

    private static Clip openClip(String path) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        try (InputStream asset = PixelAssets.openAsset(path)) {
            if (asset == null) return null;
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(asset))) {
                Clip clip = AudioSystem.getClip();
                try {
                    clip.open(audio);
                    return clip;
                } catch (IOException | LineUnavailableException | RuntimeException exception) {
                    clip.close();
                    throw exception;
                }
            }
        }
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    private static void applyVolume(Clip clip, float volume) {
        if (clip == null) return;
        try {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float min = gain.getMinimum();
            float max = gain.getMaximum();
            // Convert linear 0..1 to decibels; keep silent floor.
            float dB;
            if (volume <= 0.0001f) dB = min;
            else {
                dB = (float) (20.0 * Math.log10(volume));
                if (dB < min) dB = min;
                if (dB > max) dB = max;
            }
            gain.setValue(dB);
        } catch (Exception ignored) {
            // Some systems may not support MASTER_GAIN
        }
    }
}
