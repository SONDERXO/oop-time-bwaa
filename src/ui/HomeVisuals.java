package ui;

import java.util.function.BiConsumer;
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
    private BiConsumer<Consequence, Integer> consequenceListener;
    private Runnable rewardListener;
    private Runnable damageListener;

    public void setConsequenceListener(BiConsumer<Consequence, Integer> listener) {
        this.consequenceListener = listener;
    }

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
    public void playConsequence(String difficulty, int happinessLost) {
        final Consequence consequence = catalog.pick(difficulty);
        final BiConsumer<Consequence, Integer> target = consequenceListener;
        if (target != null) SwingUtilities.invokeLater(() -> target.accept(consequence, happinessLost));
    }
}
