package core;
import tasks.Task;
public interface VisualSystemApi {
    void playRewardAnimation(Task task);
    void playConsequence(String difficulty, int happinessLost);
    default void playDamageFeedback() {}
}
