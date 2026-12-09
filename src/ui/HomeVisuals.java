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
    private Runnable rewardListener;
    private Runnable damageListener;

    public void setListener(Consumer<Consequence> listener) { this.listener = listener; }

    public void setRewardListener(Runnable rewardListener) { this.rewardListener = rewardListener; }
    public void setDamageListener(Runnable damageListener) { this.damageListener = damageListener; }

    @Override
    public void playDamageFeedback() {
        final Runnable target = damageListener;
        if (target != null) SwingUtilities.invokeLater(target);
    }

    @Override
    public void playRewardAnimation(Task task) {
        final Runnable target = rewardListener;
        if (target != null) SwingUtilities.invokeLater(target);
    }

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
