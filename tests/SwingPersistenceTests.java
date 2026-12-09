import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import storage.LoadManager;

public class SwingPersistenceTests {
    public static void main(String[] args) throws Exception {
        String originalHome = System.getProperty("user.home");
        Path home = Files.createTempDirectory("task-or-trouble-swing-");
        Path save = home.resolve(".task-or-trouble").resolve("game.json");
        System.setProperty("user.home", home.toString());

        try {
            Main.main(new String[0]);
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = findGameWindow();
                JTabbedPane tabs = find(frame, JTabbedPane.class);
                if (tabs == null || tabs.indexOfTab("Shop") < 0
                        || countIcons(tabs.getComponentAt(tabs.indexOfTab("Shop"))) != 12) {
                    throw new AssertionError("All twelve shop icons should load.");
                }
                JCheckBox setting = soundEffects(frame);
                if (!setting.isSelected()) throw new AssertionError("A new game should enable sound effects.");
                setting.doClick();
                close(frame);
            });

            LoadManager.Result result = new LoadManager(save).loadGame();
            if (result.status() != LoadManager.Status.LOADED || result.settings().isSoundEffectsEnabled()) {
                throw new AssertionError("Closing the window should save the changed setting.");
            }

            Main.main(new String[0]);
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = findGameWindow();
                if (soundEffects(frame).isSelected()) {
                    throw new AssertionError("Reopening the window should restore the saved setting.");
                }
                close(frame);
            });
            System.out.println("Swing window close and reopen test passed.");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing()) window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
                }
            });
            System.setProperty("user.home", originalHome);
            Files.deleteIfExists(save);
            Files.deleteIfExists(save.getParent());
            Files.deleteIfExists(home);
        }
    }

    private static JFrame findGameWindow() {
        for (Window window : Window.getWindows()) {
            if (window instanceof JFrame frame && frame.isShowing()) return frame;
        }
        throw new AssertionError("The application window did not open.");
    }

    private static JCheckBox soundEffects(JFrame frame) {
        JTabbedPane tabs = find(frame, JTabbedPane.class);
        int settingsIndex = tabs.indexOfTab("Settings");
        JCheckBox setting = findSoundEffects(tabs.getComponentAt(settingsIndex));
        if (setting == null) throw new AssertionError("The sound effects setting is missing.");
        return setting;
    }

    private static <T extends Component> T find(Component component, Class<T> type) {
        if (type.isInstance(component)) return type.cast(component);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                T found = find(child, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countIcons(Component component) {
        if (component instanceof JLabel label && label.getIcon() != null) return 1;
        int count = 0;
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) count += countIcons(child);
        }
        return count;
    }

    private static JCheckBox findSoundEffects(Component component) {
        if (component instanceof JCheckBox setting && setting.getText().equals("Sound effects")) return setting;
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JCheckBox found = findSoundEffects(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void close(JFrame frame) {
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
        if (frame.isDisplayable()) throw new AssertionError("The application window did not close.");
    }
}
