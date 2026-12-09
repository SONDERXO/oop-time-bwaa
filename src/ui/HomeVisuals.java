package ui;

import java.util.function.Consumer;
import javax.swing.SwingUtilities;

import core.VisualSystemApi;
import pet.Consequence;
import pet.ConsequenceCatalog;
import tasks.Task;

/**
 * The real visual system: when a task fails, picks a random comedic consequence for its difficulty
 * and hands it to the Home screen to draw over the pet.
 */
public class HomeVisuals implements VisualSystemApi {
    private final ConsequenceCatalog catalog = new ConsequenceCatalog();
    private Consumer<Consequence> listener;

    public void setListener(Consumer<Consequence> listener) { this.listener = listener; }

    @Override public void playRewardAnimation(Task task) { }

    @Override
    public void playConsequence(String difficulty) {
        final Consequence consequence = catalog.pick(difficulty);
        final Consumer<Consequence> target = listener;
        if (target != null) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override public void run() { target.accept(consequence); }
            });
        }
    }
}
