package core;
import tasks.Task;
public interface VisualSystemApi {
    void playRewardAnimation(Task task);
    void playConsequence(String difficulty);
    default void playDamageFeedback() {}
}
