import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import ui.AudioManager;

public class SwingPersistenceTests {
    public static void main(String[] args) throws Exception {
        String originalHome = System.getProperty("user.home");
        Path home = Files.createTempDirectory("task-or-trouble-swing-");
        System.setProperty("user.home", home.toString());
        Path save = home.resolve(".task-or-trouble/game.json");
        try {
            Main.main(new String[0]);
            finishCutscene("Bwaa", "Hopper");
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = gameWindow();
                openSettings(frame);
                JToggleButton music = setting(frame, "MUSIC");
                JToggleButton soundEffects = setting(frame, "SOUND EFFECTS");
                JToggleButton autoSave = setting(frame, "AUTO-SAVE");
                if (!music.isSelected() || !soundEffects.isSelected() || !autoSave.isSelected()) {
                    throw new AssertionError("Fresh game defaults");
                }
                autoSave.doClick();
                music.doClick();
                if (AudioManager.isMusicEnabled() || !AudioManager.isSfxEnabled()) {
                    throw new AssertionError("Switching music off should leave sound effects enabled");
                }
                soundEffects.doClick();
                if (AudioManager.isSfxEnabled()) throw new AssertionError("Sound effects should switch off immediately");
                close(frame);
            });
            if (!Files.isRegularFile(save)) throw new AssertionError("Close should write a save");
            Main.main(new String[0]);
            finishCutscene("Hopper", "Hopper");
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = gameWindow();
                openSettings(frame);
                if (setting(frame, "MUSIC").isSelected() || setting(frame, "SOUND EFFECTS").isSelected()
                        || setting(frame, "AUTO-SAVE").isSelected() || AudioManager.isMusicEnabled()
                        || AudioManager.isSfxEnabled()) {
                    throw new AssertionError("Reopened game should restore music, sound effects, and auto-save settings");
                }
                close(frame);
            });
            System.out.println("Swing window close and reopen test passed.");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing() && window instanceof JFrame frame) close(frame);
                    if (window.isShowing() && window instanceof JDialog dialog) dialog.dispose();
                }
            });
            System.setProperty("user.home", originalHome);
            Files.deleteIfExists(save);
            Files.deleteIfExists(save.getParent());
            Files.delete(home);
        }
    }

    private static void finishCutscene(String expectedName, String name) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                if (!(window instanceof JDialog dialog) || !dialog.isShowing()) continue;
                JButton next = find(dialog, JButton.class, button -> button.getText().startsWith("NEXT"));
                if (next == null) throw new AssertionError("Cutscene next button is missing");
                for (int scene = 0; scene < 3; scene++) next.doClick();
                JTextField petName = find(dialog, JTextField.class, Component::isShowing);
                if (petName == null || !expectedName.equals(petName.getText())) {
                    throw new AssertionError("Cutscene should show the current pet name");
                }
                petName.setText(name);
                if (!"START GAME".equals(next.getText())) throw new AssertionError("Cutscene did not reach the final scene");
                next.doClick();
                return;
            }
            throw new AssertionError("Opening cutscene is missing");
        });
    }

    private static JFrame gameWindow() {
        for (Window window : Window.getWindows()) {
            if (window instanceof JFrame frame && frame.isShowing()) return frame;
        }
        throw new AssertionError("Game window is missing");
    }

    private static void openSettings(JFrame frame) {
        JButton button = find(frame, JButton.class, candidate -> "SETTINGS".equals(candidate.getText()));
        if (button == null) throw new AssertionError("Settings navigation is missing");
        button.doClick();
    }

    private static JToggleButton setting(JFrame frame, String name) {
        JToggleButton toggle = find(frame, JToggleButton.class,
                candidate -> name.equals(candidate.getAccessibleContext().getAccessibleName()));
        if (toggle == null) throw new AssertionError("Missing setting " + name);
        return toggle;
    }

    private static <T extends Component> T find(Component root, Class<T> type, Predicate<T> matches) {
        if (type.isInstance(root) && matches.test(type.cast(root))) return type.cast(root);
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                T result = find(child, type, matches);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static void close(JFrame frame) {
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
        if (frame.isDisplayable()) throw new AssertionError("Game window did not close");
    }
}
